package com.example.studyflow.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedOutputStream
import java.io.DataOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

data class HealthResponse(
  val ok: Boolean,
  val aiConfigured: Boolean,
  val d1Configured: Boolean = false,
  val r2Configured: Boolean = false,
)

const val PRODUCTION_API_URL = "https://studyflow-v2.tranlocbtr99.workers.dev"

class StudyApiClient(
  var baseUrl: String = PRODUCTION_API_URL,
) {
  private fun normalizedBase(): String = baseUrl.trimEnd('/')

  suspend fun checkHealth(): HealthResponse = withContext(Dispatchers.IO) {
    val conn = (URL("${normalizedBase()}/api/health").openConnection() as HttpURLConnection).apply {
      requestMethod = "GET"
      connectTimeout = 4000
      readTimeout = 4000
    }
    try {
      val code = conn.responseCode
      if (code !in 200..299) return@withContext HealthResponse(false, false)
      val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
      HealthResponse(
        ok = json.optBoolean("ok", false),
        aiConfigured = json.optBoolean("aiConfigured", false),
        d1Configured = json.optBoolean("d1Configured", false),
        r2Configured = json.optBoolean("r2Configured", false),
      )
    } catch (_: Exception) {
      HealthResponse(false, false)
    } finally {
      conn.disconnect()
    }
  }

  suspend fun transcribeLecture(
    audioFile: File,
    courseId: String,
    courseName: String,
    mode: TranscriptionMode,
    examFocusMarkers: List<String>,
    customVocabulary: List<String>,
    boardPhotoBytes: ByteArray? = null,
    boardPhotoName: String? = null,
    boardPhotoMime: String? = null,
  ): LessonRecord = withContext(Dispatchers.IO) {
    val boundary = "----StudyFlow${UUID.randomUUID()}"
    val conn = (URL("${normalizedBase()}/api/ai/transcribe-lecture").openConnection() as HttpURLConnection).apply {
      requestMethod = "POST"
      doOutput = true
      connectTimeout = 15_000
      readTimeout = 120_000
      setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
    }

    try {
      DataOutputStream(BufferedOutputStream(conn.outputStream)).use { out ->
        fun writeField(name: String, value: String) {
          out.writeBytes("--$boundary\r\n")
          out.writeBytes("Content-Disposition: form-data; name=\"$name\"\r\n\r\n")
          out.write(value.toByteArray(Charsets.UTF_8))
          out.writeBytes("\r\n")
        }

        writeField("courseId", courseId)
        writeField("courseName", courseName)
        writeField("mode", mode.apiValue)
        writeField("examFocusMarkers", JSONArray(examFocusMarkers).toString())
        writeField("customVocabulary", JSONArray(customVocabulary).toString())

        out.writeBytes("--$boundary\r\n")
        out.writeBytes("Content-Disposition: form-data; name=\"audio\"; filename=\"${audioFile.name}\"\r\n")
        out.writeBytes("Content-Type: audio/mp4\r\n\r\n")
        audioFile.inputStream().use { input -> input.copyTo(out) }
        out.writeBytes("\r\n")

        if (boardPhotoBytes != null && boardPhotoBytes.isNotEmpty()) {
          val safeName = boardPhotoName?.ifBlank { "board.jpg" } ?: "board.jpg"
          val safeMime = boardPhotoMime?.ifBlank { "image/jpeg" } ?: "image/jpeg"
          out.writeBytes("--$boundary\r\n")
          out.writeBytes("Content-Disposition: form-data; name=\"boardPhoto\"; filename=\"$safeName\"\r\n")
          out.writeBytes("Content-Type: $safeMime\r\n\r\n")
          out.write(boardPhotoBytes)
          out.writeBytes("\r\n")
        }

        out.writeBytes("--$boundary--\r\n")
        out.flush()
      }

      val body = readResponse(conn)
      val json = JSONObject(body)
      if (conn.responseCode !in 200..299) {
        val hint = json.optString("hint", "")
        val msg = json.optString("error", "Không thể xử lý audio")
        throw IllegalStateException(if (hint.isNotBlank()) "$msg $hint" else msg)
      }

      val note = parseStructuredNote(json.optJSONObject("structuredNote"), courseName)
      val rawAudioUrl = if (json.isNull("audioUrl")) null else json.optString("audioUrl").takeIf { it.isNotBlank() }
      LessonRecord(
        id = json.optString("lessonId", "lesson-${System.currentTimeMillis()}"),
        courseId = courseId,
        title = note.title,
        recordedAt = currentIsoTimestamp(),
        durationSec = 0,
        modeUsed = if (json.optString("modeUsed") == "vocab") TranscriptionMode.Vocab else TranscriptionMode.Speakers,
        transcript = json.optString("transcript", ""),
        examFocusMarkers = examFocusMarkers,
        structuredNote = note,
        audioUrl = rawAudioUrl,
      )
    } finally {
      conn.disconnect()
    }
  }

  suspend fun summarizeLesson(
    courseId: String,
    courseName: String,
    rawText: String,
    examFocusMarkers: List<String>,
  ): LessonRecord = withContext(Dispatchers.IO) {
    val payload = JSONObject().apply {
      put("courseName", courseName)
      put("transcript", rawText)
      put("examFocusMarkers", JSONArray(examFocusMarkers))
    }

    val json = postJson("/api/ai/summarize-lesson", payload)
    val note = parseStructuredNote(json.optJSONObject("structuredNote"), courseName)
    LessonRecord(
      id = "lesson-${System.currentTimeMillis()}",
      courseId = courseId,
      title = note.title,
      recordedAt = currentIsoTimestamp(),
      durationSec = 0,
      modeUsed = TranscriptionMode.Speakers,
      transcript = rawText,
      examFocusMarkers = examFocusMarkers,
      structuredNote = note,
    )
  }

  suspend fun generateExamPack(
    courseId: String,
    courseName: String,
    notesSummary: String,
    lecturerHint: String,
  ): ExamPack = withContext(Dispatchers.IO) {
    val payload = JSONObject().apply {
      put("courseName", courseName)
      put("notesSummary", notesSummary)
      put("lecturerHint", lecturerHint)
    }

    val json = postJson("/api/ai/generate-exam-pack", payload)
    val packJson = json.optJSONObject("examPack") ?: JSONObject()

    val concepts = buildList {
      val arr = packJson.optJSONArray("must_know_concepts") ?: JSONArray()
      for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        add(
          MustKnowConcept(
            topic = o.optString("topic"),
            explanation = o.optString("explanation"),
            citation = o.optString("citation"),
          ),
        )
      }
    }

    val questions = buildList {
      val arr = packJson.optJSONArray("practice_questions") ?: JSONArray()
      for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        add(
          PracticeQuestion(
            question = o.optString("question"),
            hint = o.optString("hint"),
            answer = o.optString("answer"),
            difficulty = o.optString("difficulty", "Trung bình"),
          ),
        )
      }
    }

    val cards = buildList {
      val arr = packJson.optJSONArray("flashcards") ?: JSONArray()
      val baseTs = System.currentTimeMillis()
      for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        add(
          FlashcardItem(
            id = "fc-$baseTs-$i",
            front = o.optString("front"),
            back = o.optString("back"),
            citation = o.optString("citation"),
            nextReviewAt = 0L,
            intervalDays = 0,
            reviewCount = 0,
          ),
        )
      }
    }

    ExamPack(
      courseId = courseId,
      title = packJson.optString("title", "Đề cương — $courseName"),
      overview = packJson.optString("overview", ""),
      mustKnowConcepts = concepts,
      practiceQuestions = questions,
      flashcards = cards,
    )
  }

  suspend fun ocrTimetable(
    imageBytes: ByteArray,
    fileName: String,
    mimeType: String,
  ): List<ScheduleSlot> = withContext(Dispatchers.IO) {
    val boundary = "----StudyFlowOcr${UUID.randomUUID()}"
    val conn = (URL("${normalizedBase()}/api/ai/ocr-timetable").openConnection() as HttpURLConnection).apply {
      requestMethod = "POST"
      doOutput = true
      connectTimeout = 15_000
      readTimeout = 90_000
      setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
    }
    try {
      DataOutputStream(BufferedOutputStream(conn.outputStream)).use { out ->
        out.writeBytes("--$boundary\r\n")
        out.writeBytes("Content-Disposition: form-data; name=\"image\"; filename=\"$fileName\"\r\n")
        out.writeBytes("Content-Type: $mimeType\r\n\r\n")
        out.write(imageBytes)
        out.writeBytes("\r\n--$boundary--\r\n")
        out.flush()
      }
      val body = readResponse(conn)
      val json = JSONObject(body)
      if (conn.responseCode !in 200..299) {
        val hint = json.optString("hint", "")
        val msg = json.optString("error", "OCR thời khoá biểu thất bại")
        throw IllegalStateException(if (hint.isNotBlank()) "$msg $hint" else msg)
      }
      buildList {
        val arr = json.optJSONArray("slots") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val s = arr.optJSONObject(i) ?: continue
          add(
            ScheduleSlot(
              id = "ocr-${System.currentTimeMillis()}-$i",
              courseName = s.optString("course_name", "Môn học"),
              dayOfWeek = s.optInt("day_of_week", 2).coerceIn(2, 8),
              startTime = s.optString("start_time", "07:30"),
              endTime = s.optString("end_time", "09:50"),
              room = s.optString("room", ""),
              lecturer = s.optString("lecturer", ""),
            ),
          )
        }
      }
    } finally {
      conn.disconnect()
    }
  }

  suspend fun fuseBoardPhoto(
    courseName: String,
    existingTranscript: String,
    imageBytes: ByteArray,
    fileName: String,
    mimeType: String,
  ): StructuredLessonNote = withContext(Dispatchers.IO) {
    val boundary = "----StudyFlowBoard${UUID.randomUUID()}"
    val conn = (URL("${normalizedBase()}/api/ai/fuse-board-photo").openConnection() as HttpURLConnection).apply {
      requestMethod = "POST"
      doOutput = true
      connectTimeout = 15_000
      readTimeout = 90_000
      setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
    }
    try {
      DataOutputStream(BufferedOutputStream(conn.outputStream)).use { out ->
        fun writeField(name: String, value: String) {
          out.writeBytes("--$boundary\r\n")
          out.writeBytes("Content-Disposition: form-data; name=\"$name\"\r\n\r\n")
          out.write(value.toByteArray(Charsets.UTF_8))
          out.writeBytes("\r\n")
        }
        writeField("courseName", courseName)
        writeField("existingTranscript", existingTranscript)

        out.writeBytes("--$boundary\r\n")
        out.writeBytes("Content-Disposition: form-data; name=\"image\"; filename=\"$fileName\"\r\n")
        out.writeBytes("Content-Type: $mimeType\r\n\r\n")
        out.write(imageBytes)
        out.writeBytes("\r\n--$boundary--\r\n")
        out.flush()
      }
      val body = readResponse(conn)
      val json = JSONObject(body)
      if (conn.responseCode !in 200..299) {
        val hint = json.optString("hint", "")
        val msg = json.optString("error", "Ghép ảnh bảng/slide thất bại")
        throw IllegalStateException(if (hint.isNotBlank()) "$msg $hint" else msg)
      }
      parseStructuredNote(json.optJSONObject("structuredNote"), courseName)
    } finally {
      conn.disconnect()
    }
  }

  suspend fun askCourseTutor(
    courseName: String,
    question: String,
    lessonsContext: String,
  ): TutorResponse = withContext(Dispatchers.IO) {
    val payload = JSONObject().apply {
      put("courseName", courseName)
      put("question", question)
      put("lessonsContext", lessonsContext)
    }
    val json = postJson("/api/ai/ask-course", payload)
    fun strList(key: String): List<String> = buildList {
      val arr = json.optJSONArray(key) ?: JSONArray()
      for (i in 0 until arr.length()) add(arr.optString(i))
    }
    TutorResponse(
      question = question,
      answer = json.optString("answer", ""),
      citations = strList("citations"),
      followUpQuestions = strList("follow_up_questions"),
    )
  }

  suspend fun remediateMistake(
    courseName: String,
    question: String,
    correctAnswer: String,
    studentAnswer: String?,
  ): List<FlashcardItem> = withContext(Dispatchers.IO) {
    val payload = JSONObject().apply {
      put("courseName", courseName)
      put("question", question)
      put("correctAnswer", correctAnswer)
      if (!studentAnswer.isNullOrBlank()) put("studentAnswer", studentAnswer)
    }
    val json = postJson("/api/ai/remediate-mistake", payload)
    val baseTs = System.currentTimeMillis()
    buildList {
      val arr = json.optJSONArray("flashcards") ?: JSONArray()
      for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        add(
          FlashcardItem(
            id = "rem-$baseTs-$i",
            front = o.optString("front"),
            back = o.optString("back"),
            citation = o.optString("citation", "[Chữa lỗi Quiz]"),
            nextReviewAt = 0L,
            intervalDays = 0,
            reviewCount = 0,
          ),
        )
      }
    }
  }

  suspend fun generateStudyPlan(
    courses: List<Course>,
    overdueFlashcards: Int,
    dailyHours: Int,
  ): StudyPlan = withContext(Dispatchers.IO) {
    val coursesArr = JSONArray().apply {
      courses.forEach { c ->
        put(
          JSONObject().apply {
            put("code", c.code)
            put("name", c.name)
            put("credits", c.credits)
            put("grade10", c.grade10.toDouble())
            put("examDate", c.examDate ?: JSONObject.NULL)
            put("daysLeft", c.daysLeft ?: JSONObject.NULL)
          },
        )
      }
    }
    val payload = JSONObject().apply {
      put("courses", coursesArr)
      put("overdueFlashcards", overdueFlashcards)
      put("dailyHours", dailyHours)
    }
    val json = postJson("/api/ai/study-plan", payload)
    val days = buildList {
      val arr = json.optJSONArray("days") ?: JSONArray()
      for (i in 0 until arr.length()) {
        val d = arr.optJSONObject(i) ?: continue
        add(
          StudyPlanDay(
            dayLabel = d.optString("day_label"),
            focusCourse = d.optString("focus_course"),
            morningTask = d.optString("morning_task"),
            eveningTask = d.optString("evening_task"),
            priority = d.optString("priority", "Trung bình"),
          ),
        )
      }
    }
    StudyPlan(
      title = json.optString("title", "Lộ trình ôn thi nước rút"),
      strategySummary = json.optString("strategy_summary", ""),
      days = days,
    )
  }

  suspend fun translateLesson(
    courseName: String,
    transcript: String,
    targetLang: String,
  ): BilingualTranslation = withContext(Dispatchers.IO) {
    val payload = JSONObject().apply {
      put("courseName", courseName)
      put("transcript", transcript)
      put("targetLang", targetLang)
    }
    val json = postJson("/api/ai/translate-lesson", payload)
    val segments = buildList {
      val arr = json.optJSONArray("segments") ?: JSONArray()
      for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        add(
          BilingualSegment(
            timestamp = o.optString("timestamp"),
            original = o.optString("original"),
            translated = o.optString("translated"),
          ),
        )
      }
    }
    BilingualTranslation(
      targetLang = json.optString("target_lang", targetLang),
      segments = segments,
    )
  }

  suspend fun ingestPdf(
    pdfBytes: ByteArray,
    fileName: String,
    courseId: String,
    courseName: String,
    title: String? = null,
  ): LessonRecord = withContext(Dispatchers.IO) {
    val boundary = "----StudyFlowPdf${UUID.randomUUID()}"
    val conn = (URL("${normalizedBase()}/api/ai/ingest-pdf").openConnection() as HttpURLConnection).apply {
      requestMethod = "POST"
      doOutput = true
      connectTimeout = 15_000
      readTimeout = 120_000
      setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
    }
    try {
      DataOutputStream(BufferedOutputStream(conn.outputStream)).use { out ->
        fun writeField(name: String, value: String) {
          out.writeBytes("--$boundary\r\n")
          out.writeBytes("Content-Disposition: form-data; name=\"$name\"\r\n\r\n")
          out.write(value.toByteArray(Charsets.UTF_8))
          out.writeBytes("\r\n")
        }
        writeField("courseId", courseId)
        writeField("courseName", courseName)
        if (!title.isNullOrBlank()) writeField("title", title)

        out.writeBytes("--$boundary\r\n")
        out.writeBytes("Content-Disposition: form-data; name=\"pdf\"; filename=\"$fileName\"\r\n")
        out.writeBytes("Content-Type: application/pdf\r\n\r\n")
        out.write(pdfBytes)
        out.writeBytes("\r\n--$boundary--\r\n")
        out.flush()
      }
      val body = readResponse(conn)
      val json = JSONObject(body)
      if (conn.responseCode !in 200..299) {
        val hint = json.optString("hint", "")
        val msg = json.optString("error", "Nhập slide PDF thất bại")
        throw IllegalStateException(if (hint.isNotBlank()) "$msg $hint" else msg)
      }
      val note = parseStructuredNote(json.optJSONObject("structuredNote"), courseName)
      LessonRecord(
        id = json.optString("lessonId", "pdf-${System.currentTimeMillis()}"),
        courseId = courseId,
        title = note.title,
        recordedAt = currentIsoTimestamp(),
        durationSec = 0,
        modeUsed = TranscriptionMode.Speakers,
        transcript = json.optString("summaryText", ""),
        examFocusMarkers = emptyList(),
        structuredNote = note,
      )
    } finally {
      conn.disconnect()
    }
  }

  suspend fun shareExamPack(
    courseName: String,
    examPackJson: JSONObject,
  ): Pair<String, String> = withContext(Dispatchers.IO) {
    val payload = JSONObject().apply {
      put("courseName", courseName)
      put("examPack", examPackJson)
    }
    val json = postJson("/api/share/pack", payload)
    val code = json.optString("code")
    val url = json.optString("shareUrl")
    if (code.isBlank()) throw IllegalStateException("Không tạo được mã chia sẻ lớp.")
    code to url
  }

  suspend fun importSharedPack(code: String): Pair<String, ExamPack> = withContext(Dispatchers.IO) {
    val cleanCode = code.trim().uppercase()
    val conn = (URL("${normalizedBase()}/api/share/$cleanCode").openConnection() as HttpURLConnection).apply {
      requestMethod = "GET"
      connectTimeout = 12_000
      readTimeout = 20_000
    }
    try {
      val body = readResponse(conn)
      val json = JSONObject(body)
      if (conn.responseCode !in 200..299) {
        throw IllegalStateException(json.optString("error", "Không tìm thấy mã chia sẻ $cleanCode."))
      }
      val courseName = json.optString("courseName", "Môn học chia sẻ")
      val packJson = json.optJSONObject("examPack") ?: JSONObject()
      val concepts = buildList {
        val arr = packJson.optJSONArray("must_know_concepts") ?: packJson.optJSONArray("mustKnowConcepts") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val m = arr.optJSONObject(i) ?: continue
          add(MustKnowConcept(m.optString("topic"), m.optString("explanation"), m.optString("citation")))
        }
      }
      val questions = buildList {
        val arr = packJson.optJSONArray("practice_questions") ?: packJson.optJSONArray("practiceQuestions") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val q = arr.optJSONObject(i) ?: continue
          add(
            PracticeQuestion(
              question = q.optString("question"),
              hint = q.optString("hint"),
              answer = q.optString("answer"),
              difficulty = q.optString("difficulty", "Trung bình"),
            ),
          )
        }
      }
      val baseTs = System.currentTimeMillis()
      val cards = buildList {
        val arr = packJson.optJSONArray("flashcards") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val f = arr.optJSONObject(i) ?: continue
          add(
            FlashcardItem(
              id = "share-$baseTs-$i",
              front = f.optString("front"),
              back = f.optString("back"),
              citation = f.optString("citation"),
              nextReviewAt = 0L,
              intervalDays = 0,
              reviewCount = 0,
            ),
          )
        }
      }
      val pack = ExamPack(
        courseId = packJson.optString("courseId", "shared-$cleanCode"),
        title = packJson.optString("title", "Đề cương chia sẻ — $courseName"),
        overview = packJson.optString("overview", ""),
        mustKnowConcepts = concepts,
        practiceQuestions = questions,
        flashcards = cards,
      )
      courseName to pack
    } finally {
      conn.disconnect()
    }
  }

  suspend fun registerCloudSync(username: String, password: String): Pair<String, String> =
    authRequest("/api/sync/register", username, password)

  suspend fun loginCloudSync(username: String, password: String): Pair<String, String> =
    authRequest("/api/sync/login", username, password)

  suspend fun logoutCloudSync(token: String) = withContext(Dispatchers.IO) {
    val conn = (URL("${normalizedBase()}/api/sync/logout").openConnection() as HttpURLConnection).apply {
      requestMethod = "POST"
      connectTimeout = 6_000
      readTimeout = 6_000
      setRequestProperty("Authorization", "Bearer $token")
    }
    try {
      conn.responseCode
    } catch (_: Exception) {
      // Best-effort server logout
    } finally {
      conn.disconnect()
    }
  }

  private suspend fun authRequest(path: String, username: String, password: String): Pair<String, String> =
    withContext(Dispatchers.IO) {
      val payload = JSONObject().apply {
        put("username", username.trim())
        put("password", password)
      }
      val json = postJson(path, payload)
      val token = json.optString("token")
      val userObj = json.optJSONObject("user")
      val name = userObj?.optString("username") ?: username.trim()
      if (token.isBlank()) throw IllegalStateException("Không nhận được token đồng bộ.")
      token to name
    }

  suspend fun pushSyncState(token: String, stateJson: JSONObject): Long = withContext(Dispatchers.IO) {
    val conn = (URL("${normalizedBase()}/api/sync/state").openConnection() as HttpURLConnection).apply {
      requestMethod = "PUT"
      doOutput = true
      connectTimeout = 12_000
      readTimeout = 20_000
      setRequestProperty("Content-Type", "application/json; charset=UTF-8")
      setRequestProperty("Authorization", "Bearer $token")
    }
    try {
      val body = JSONObject().apply {
        put("state", stateJson)
        put("updatedAt", System.currentTimeMillis())
      }
      conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
      val resp = JSONObject(readResponse(conn))
      if (conn.responseCode !in 200..299) {
        throw IllegalStateException(resp.optString("error", "Đẩy dữ liệu lên cloud thất bại."))
      }
      resp.optLong("updatedAt", System.currentTimeMillis())
    } finally {
      conn.disconnect()
    }
  }

  suspend fun pullSyncState(token: String): JSONObject? = withContext(Dispatchers.IO) {
    val conn = (URL("${normalizedBase()}/api/sync/state").openConnection() as HttpURLConnection).apply {
      requestMethod = "GET"
      connectTimeout = 12_000
      readTimeout = 20_000
      setRequestProperty("Authorization", "Bearer $token")
    }
    try {
      val resp = JSONObject(readResponse(conn))
      if (conn.responseCode !in 200..299) {
        throw IllegalStateException(resp.optString("error", "Tải dữ liệu từ cloud thất bại."))
      }
      if (!resp.optBoolean("exists", false)) null else resp.optJSONObject("state")
    } finally {
      conn.disconnect()
    }
  }

  private fun postJson(path: String, payload: JSONObject): JSONObject {
    val conn = (URL("${normalizedBase()}$path").openConnection() as HttpURLConnection).apply {
      requestMethod = "POST"
      doOutput = true
      connectTimeout = 15_000
      readTimeout = 90_000
      setRequestProperty("Content-Type", "application/json; charset=UTF-8")
    }
    try {
      conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
      val body = readResponse(conn)
      val json = JSONObject(body)
      if (conn.responseCode !in 200..299) {
        val hint = json.optString("hint", "")
        val msg = json.optString("error", "Yêu cầu Gemini API thất bại")
        throw IllegalStateException(if (hint.isNotBlank()) "$msg $hint" else msg)
      }
      return json
    } finally {
      conn.disconnect()
    }
  }

  private fun readResponse(conn: HttpURLConnection): String {
    val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
    return stream?.bufferedReader()?.use { it.readText() } ?: "{}"
  }

  private fun parseStructuredNote(obj: JSONObject?, courseName: String): StructuredLessonNote {
    if (obj == null) {
      return StructuredLessonNote("Ghi chú — $courseName", emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
    }
    fun stringList(key: String): List<String> = buildList {
      val arr = obj.optJSONArray(key) ?: JSONArray()
      for (i in 0 until arr.length()) add(arr.optString(i))
    }
    val clips = buildList {
      val arr = obj.optJSONArray("exam_focus_clips") ?: JSONArray()
      for (i in 0 until arr.length()) {
        val c = arr.optJSONObject(i) ?: continue
        add(ExamFocusClip(c.optString("timestamp"), c.optString("summary"), c.optString("citation")))
      }
    }
    return StructuredLessonNote(
      title = obj.optString("title", "Ghi chú — $courseName"),
      keyPoints = stringList("key_points"),
      formulasAndExamples = stringList("formulas_and_examples"),
      lecturerReminders = stringList("lecturer_reminders"),
      assignments = stringList("assignments"),
      examFocusClips = clips,
    )
  }
}
