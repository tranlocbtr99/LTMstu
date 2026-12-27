package com.example.studyflow.ui.study

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyflow.data.BatchAudioItem
import com.example.studyflow.data.BilingualTranslation
import com.example.studyflow.data.Course
import com.example.studyflow.data.ExamPack
import com.example.studyflow.data.LectureAudioRecorder
import com.example.studyflow.data.LessonRecord
import com.example.studyflow.data.NavTab
import com.example.studyflow.data.OtaUpdateInfo
import com.example.studyflow.data.OtaUpdateManager
import com.example.studyflow.data.PRODUCTION_API_URL
import com.example.studyflow.data.PersistedStudyData
import com.example.studyflow.data.QueueItemStatus
import com.example.studyflow.data.ScheduleSlot
import com.example.studyflow.data.StudyApiClient
import com.example.studyflow.data.StudyPlan
import com.example.studyflow.data.StudySeed
import com.example.studyflow.data.StudyStorage
import com.example.studyflow.data.ThemeMode
import com.example.studyflow.data.TranscriptionMode
import com.example.studyflow.data.TutorResponse
import com.example.studyflow.data.formatDuration
import com.example.studyflow.data.todayIsoDateUtc
import com.example.studyflow.data.utcDateDiffDays
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class StudyUiState(
  val tab: NavTab = NavTab.Overview,
  val courses: List<Course> = StudySeed.courses,
  val slots: List<ScheduleSlot> = StudySeed.slots,
  val lessons: List<LessonRecord> = StudySeed.lessons,
  val examPack: ExamPack = StudySeed.examPack,
  val selectedLessonId: String = StudySeed.lessons.firstOrNull()?.id ?: "",
  val recorderCourseId: String? = null,
  val apiUrl: String = PRODUCTION_API_URL,
  val targetGpa: Float = 3.4f,
  val totalCreditsGoal: Int = 120,
  val lastQuizScore: Int = 0,
  val lastQuizTotal: Int = 0,
  val aiConfigured: Boolean = false,
  val d1Configured: Boolean = false,
  val r2Configured: Boolean = false,
  val serverOnline: Boolean = false,
  val showRecorderSheet: Boolean = false,
  val isRecording: Boolean = false,
  val recordingSeconds: Int = 0,
  val recordedFile: File? = null,
  val recorderMode: TranscriptionMode = TranscriptionMode.Speakers,
  val customVocab: String = "WACC, NPV, IRR, EBITDA",
  val examFocusMarkers: List<String> = emptyList(),
  val isProcessingAi: Boolean = false,
  val statusMessage: String? = null,
  val syncToken: String? = null,
  val syncUsername: String? = null,
  val isSyncing: Boolean = false,
  val otaInfo: OtaUpdateInfo? = null,
  val otaChecking: Boolean = false,
  val otaDownloading: Boolean = false,
  val otaProgressPercent: Int = 0,
  val otaReadyFile: File? = null,
  val otaDialogDismissed: Boolean = false,
  // 5 New Features state
  val tutorHistory: List<TutorResponse> = emptyList(),
  val isTutorThinking: Boolean = false,
  val isRemediating: Boolean = false,
  val studyPlan: StudyPlan? = null,
  val isGeneratingPlan: Boolean = false,
  val boardPhotoName: String? = null,
  val boardPhotoSizeKb: Int = 0,
  val sharedPackCode: String? = null,
  val isSharingPack: Boolean = false,
  val hasAcceptedPolicy: Boolean = false,
  val policyAcceptedAt: Long? = null,
  // 4 Buzz-inspired features state
  val bilingualTranslations: Map<String, BilingualTranslation> = emptyMap(),
  val isTranslatingLesson: Boolean = false,
  val batchQueue: List<BatchAudioItem> = emptyList(),
  val isBatchRunning: Boolean = false,
  // 4 Next-Wave features state
  val focusMinutesByCourse: Map<String, Int> = emptyMap(),
  val streakDays: Int = 0,
  val lastFocusDate: String? = null,
  val themeMode: ThemeMode = ThemeMode.System,
)

class StudyFlowViewModel(application: Application) : AndroidViewModel(application) {
  private val storage = StudyStorage(application)
  private val apiClient = StudyApiClient()
  private var recorder: LectureAudioRecorder? = null
  private var timerJob: Job? = null
  private var boardPhotoBytes: ByteArray? = null
  private var boardPhotoMime: String? = null

  private val _state = MutableStateFlow(StudyUiState())
  val state: StateFlow<StudyUiState> = _state.asStateFlow()

  init {
    storage.load()?.let { saved ->
      apiClient.baseUrl = saved.apiUrl
      _state.update {
        it.copy(
          courses = saved.courses,
          slots = saved.slots,
          lessons = saved.lessons,
          examPack = saved.examPack,
          selectedLessonId = saved.lessons.firstOrNull()?.id ?: "",
          apiUrl = saved.apiUrl,
          targetGpa = saved.targetGpa,
          totalCreditsGoal = saved.totalCreditsGoal,
          lastQuizScore = saved.lastQuizScore,
          lastQuizTotal = saved.lastQuizTotal,
          studyPlan = saved.studyPlan,
          focusMinutesByCourse = saved.focusMinutesByCourse,
          streakDays = saved.streakDays,
          lastFocusDate = saved.lastFocusDate,
        )
      }
    }
    val savedToken = storage.loadSyncToken()
    val savedUser = storage.loadSyncUsername()
    val acceptedPolicy = storage.loadPolicyAccepted()
    val acceptedAt = storage.loadPolicyAcceptedAt()
    val savedTheme = storage.loadThemeMode()
    _state.update {
      it.copy(
        syncToken = savedToken?.takeIf { t -> t.isNotBlank() },
        syncUsername = savedUser,
        hasAcceptedPolicy = acceptedPolicy,
        policyAcceptedAt = acceptedAt,
        themeMode = savedTheme,
      )
    }
    refreshHealth()
  }

  fun setThemeMode(mode: ThemeMode) {
    storage.saveThemeMode(mode)
    _state.update { it.copy(themeMode = mode) }
  }

  fun recordFocusSession(courseId: String, minutes: Int) {
    val safeMin = minutes.coerceIn(1, 300)
    val today = todayIsoDateUtc()
    _state.update { st ->
      val prevDate = st.lastFocusDate
      val newStreak = when {
        prevDate == null -> 1
        else -> when (utcDateDiffDays(prevDate, today)) {
          0 -> st.streakDays.coerceAtLeast(1)
          1 -> st.streakDays + 1
          else -> 1
        }
      }
      val updatedMap = st.focusMinutesByCourse.toMutableMap().apply {
        this[courseId] = (this[courseId] ?: 0) + safeMin
      }
      val courseCode = st.courses.find { it.id == courseId }?.code ?: "Môn học"
      st.copy(
        focusMinutesByCourse = updatedMap,
        streakDays = newStreak,
        lastFocusDate = today,
        statusMessage = "Đã ghi nhận +${safeMin}p tập trung cho $courseCode · Chuỗi $newStreak ngày!",
      )
    }
    persist()
  }

  fun ingestPdfUri(context: Context, uri: Uri, courseId: String) {
    val targetCourseId = courseId.ifBlank { _state.value.courses.firstOrNull()?.id ?: "general" }
    val courseName = _state.value.courses.find { it.id == targetCourseId }?.name ?: "Môn học"
    viewModelScope.launch {
      _state.update { it.copy(isProcessingAi = true, statusMessage = "Đang đọc Slide PDF bằng gemini-helium...") }
      try {
        val bytes = withContext(Dispatchers.IO) {
          context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        } ?: throw IllegalStateException("Không thể đọc tệp PDF.")
        if (bytes.size > 15 * 1024 * 1024) {
          throw IllegalStateException("Tệp PDF vượt giới hạn 15MB.")
        }
        val fileName = uri.lastPathSegment?.substringAfterLast('/')?.take(48) ?: "slides.pdf"
        val lesson = apiClient.ingestPdf(
          pdfBytes = bytes,
          fileName = fileName,
          courseId = targetCourseId,
          courseName = courseName,
          title = fileName.removeSuffix(".pdf"),
        )
        _state.update {
          it.copy(
            lessons = listOf(lesson) + it.lessons,
            selectedLessonId = lesson.id,
            isProcessingAi = false,
            showRecorderSheet = false,
            tab = NavTab.Courses,
            statusMessage = "Đã tạo ghi chú thông minh từ Slide PDF!",
          )
        }
        persist()
      } catch (e: Exception) {
        _state.update { it.copy(isProcessingAi = false, statusMessage = e.message ?: "Lỗi nhập Slide PDF.") }
      }
    }
  }

  fun acceptPolicy() {
    val now = System.currentTimeMillis()
    storage.savePolicyAccepted(now)
    _state.update {
      it.copy(
        hasAcceptedPolicy = true,
        policyAcceptedAt = now,
      )
    }
  }

  private fun persist() {
    val s = _state.value
    storage.save(
      PersistedStudyData(
        courses = s.courses,
        slots = s.slots,
        lessons = s.lessons,
        examPack = s.examPack,
        apiUrl = s.apiUrl,
        targetGpa = s.targetGpa,
        totalCreditsGoal = s.totalCreditsGoal,
        lastQuizScore = s.lastQuizScore,
        lastQuizTotal = s.lastQuizTotal,
        studyPlan = s.studyPlan,
        focusMinutesByCourse = s.focusMinutesByCourse,
        streakDays = s.streakDays,
        lastFocusDate = s.lastFocusDate,
      ),
    )
  }

  fun selectTab(tab: NavTab) {
    _state.update { it.copy(tab = tab) }
  }

  fun selectLesson(id: String) {
    _state.update { it.copy(selectedLessonId = id) }
  }

  fun openRecorder(courseId: String? = null) {
    boardPhotoBytes = null
    boardPhotoMime = null
    _state.update {
      it.copy(
        showRecorderSheet = true,
        recorderCourseId = courseId ?: it.courses.firstOrNull()?.id,
        recordingSeconds = 0,
        recordedFile = null,
        examFocusMarkers = emptyList(),
        boardPhotoName = null,
        boardPhotoSizeKb = 0,
      )
    }
  }

  fun closeRecorder() {
    if (_state.value.isRecording) {
      recorder?.cancel()
      timerJob?.cancel()
    }
    boardPhotoBytes = null
    boardPhotoMime = null
    _state.update {
      it.copy(
        showRecorderSheet = false,
        isRecording = false,
        recordingSeconds = 0,
        recordedFile = null,
        examFocusMarkers = emptyList(),
        boardPhotoName = null,
        boardPhotoSizeKb = 0,
      )
    }
  }

  fun attachBoardPhoto(context: Context, uri: Uri) {
    viewModelScope.launch {
      try {
        val bytes = withContext(Dispatchers.IO) {
          context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        } ?: throw IllegalStateException("Không đọc được ảnh bảng/slide.")
        val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
        boardPhotoBytes = bytes
        boardPhotoMime = mime
        _state.update {
          it.copy(
            boardPhotoName = "board-${System.currentTimeMillis() % 10000}.jpg",
            boardPhotoSizeKb = (bytes.size / 1024).coerceAtLeast(1),
            statusMessage = "Đã đính kèm ảnh bảng/slide (${(bytes.size / 1024).coerceAtLeast(1)} KB)",
          )
        }
      } catch (e: Exception) {
        _state.update { it.copy(statusMessage = e.message ?: "Lỗi chọn ảnh bảng/slide.") }
      }
    }
  }

  fun clearBoardPhoto() {
    boardPhotoBytes = null
    boardPhotoMime = null
    _state.update { it.copy(boardPhotoName = null, boardPhotoSizeKb = 0) }
  }

  fun fuseBoardPhotoIntoLesson(context: Context, lessonId: String, uri: Uri) {
    val lesson = _state.value.lessons.find { it.id == lessonId } ?: return
    val courseName = _state.value.courses.find { it.id == lesson.courseId }?.name ?: "Môn học"
    viewModelScope.launch {
      _state.update { it.copy(isProcessingAi = true, statusMessage = "Đang ghép ảnh bảng/slide vào bài giảng bằng gemini-helium...") }
      try {
        val bytes = withContext(Dispatchers.IO) {
          context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        } ?: throw IllegalStateException("Không đọc được ảnh bảng.")
        val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
        val updatedNote = apiClient.fuseBoardPhoto(
          courseName = courseName,
          existingTranscript = lesson.transcript,
          imageBytes = bytes,
          fileName = "board.jpg",
          mimeType = mime,
        )
        _state.update { st ->
          st.copy(
            lessons = st.lessons.map { l ->
              if (l.id == lessonId) l.copy(structuredNote = updatedNote, title = updatedNote.title) else l
            },
            isProcessingAi = false,
            statusMessage = "Đã ghép công thức & nội dung từ ảnh bảng vào ghi chú!",
          )
        }
        persist()
      } catch (e: Exception) {
        _state.update { it.copy(isProcessingAi = false, statusMessage = e.message ?: "Lỗi ghép ảnh bảng.") }
      }
    }
  }

  fun setRecorderMode(mode: TranscriptionMode) {
    _state.update { it.copy(recorderMode = mode) }
  }

  fun setCustomVocab(vocab: String) {
    _state.update { it.copy(customVocab = vocab) }
  }

  fun updateApiUrl(url: String) {
    val clean = url.trim()
    apiClient.baseUrl = clean
    _state.update { it.copy(apiUrl = clean) }
    persist()
    refreshHealth()
  }

  fun refreshHealth() {
    viewModelScope.launch {
      apiClient.baseUrl = _state.value.apiUrl
      val health = apiClient.checkHealth()
      _state.update {
        it.copy(
          serverOnline = health.ok,
          aiConfigured = health.aiConfigured,
          d1Configured = health.d1Configured,
          r2Configured = health.r2Configured,
        )
      }
    }
  }

  // ---- Courses CRUD (Real examDate YYYY-MM-DD + dynamic daysLeft) ----
  fun addCourse(
    code: String,
    name: String,
    credits: Int,
    lecturer: String,
    room: String,
    examDate: String?,
  ) {
    if (name.isBlank() || code.isBlank()) {
      _state.update { it.copy(statusMessage = "Vui lòng nhập mã môn và tên môn học.") }
      return
    }
    val palette = listOf("#C2412D", "#1E6B5A", "#34495E", "#B58027", "#55606C")
    val course = Course(
      id = "course-${System.currentTimeMillis()}",
      code = code.trim().uppercase(),
      name = name.trim(),
      credits = credits.coerceIn(1, 10),
      lecturer = lecturer.trim(),
      room = room.trim(),
      grade10 = 7.5f,
      examDate = examDate?.trim()?.takeIf { it.isNotBlank() },
      color = palette[_state.value.courses.size % palette.size],
    )
    _state.update {
      it.copy(
        courses = listOf(course) + it.courses,
        statusMessage = "Đã thêm môn ${course.code}",
      )
    }
    persist()
  }

  fun updateCourse(
    courseId: String,
    code: String,
    name: String,
    credits: Int,
    lecturer: String,
    room: String,
    examDate: String?,
  ) {
    if (name.isBlank() || code.isBlank()) {
      _state.update { it.copy(statusMessage = "Mã môn và tên môn không được để trống.") }
      return
    }
    val cleanDate = examDate?.trim()?.takeIf { it.isNotBlank() }
    _state.update { st ->
      st.copy(
        courses = st.courses.map { c ->
          if (c.id == courseId) {
            c.copy(
              code = code.trim().uppercase(),
              name = name.trim(),
              credits = credits.coerceIn(1, 10),
              lecturer = lecturer.trim(),
              room = room.trim(),
              examDate = cleanDate,
            )
          } else {
            c
          }
        },
        statusMessage = "Đã cập nhật môn ${code.trim().uppercase()}",
      )
    }
    persist()
  }

  fun deleteCourse(courseId: String) {
    val target = _state.value.courses.find { it.id == courseId }
    _state.update {
      it.copy(
        courses = it.courses.filterNot { c -> c.id == courseId },
        statusMessage = "Đã xoá môn ${target?.code ?: ""}".trim(),
      )
    }
    persist()
  }

  fun updateCourseGrade(courseId: String, grade10: Float) {
    _state.update { st ->
      st.copy(courses = st.courses.map { c -> if (c.id == courseId) c.copy(grade10 = grade10) else c })
    }
    persist()
  }

  fun updateGpaGoals(targetGpa: Float, totalCredits: Int) {
    _state.update {
      it.copy(
        targetGpa = targetGpa.coerceIn(1f, 4f),
        totalCreditsGoal = totalCredits.coerceIn(30, 200),
      )
    }
    persist()
  }

  // ---- Timetable CRUD + AI OCR (dayOfWeek 2..8) ----
  fun addSlot(
    courseName: String,
    dayOfWeek: Int,
    startTime: String,
    endTime: String,
    room: String,
    lecturer: String,
  ) {
    if (courseName.isBlank()) {
      _state.update { it.copy(statusMessage = "Vui lòng nhập tên môn học.") }
      return
    }
    val slot = ScheduleSlot(
      id = "slot-${System.currentTimeMillis()}",
      courseName = courseName.trim(),
      dayOfWeek = dayOfWeek.coerceIn(2, 8),
      startTime = startTime.trim().ifBlank { "07:30" },
      endTime = endTime.trim().ifBlank { "09:50" },
      room = room.trim(),
      lecturer = lecturer.trim(),
    )
    _state.update { it.copy(slots = it.slots + slot, statusMessage = "Đã thêm ca học ${slot.courseName}") }
    persist()
  }

  fun updateSlot(
    slotId: String,
    courseName: String,
    dayOfWeek: Int,
    startTime: String,
    endTime: String,
    room: String,
    lecturer: String,
  ) {
    if (courseName.isBlank()) {
      _state.update { it.copy(statusMessage = "Tên môn học không được để trống.") }
      return
    }
    _state.update { st ->
      st.copy(
        slots = st.slots.map { s ->
          if (s.id == slotId) {
            s.copy(
              courseName = courseName.trim(),
              dayOfWeek = dayOfWeek.coerceIn(2, 8),
              startTime = startTime.trim().ifBlank { "07:30" },
              endTime = endTime.trim().ifBlank { "09:50" },
              room = room.trim(),
              lecturer = lecturer.trim(),
            )
          } else {
            s
          }
        },
        statusMessage = "Đã cập nhật ca học ${courseName.trim()}",
      )
    }
    persist()
  }

  fun deleteSlot(slotId: String) {
    _state.update { it.copy(slots = it.slots.filterNot { s -> s.id == slotId }, statusMessage = "Đã xoá ca học") }
    persist()
  }

  fun scanTimetableImage(context: Context, uri: Uri) {
    viewModelScope.launch {
      _state.update { it.copy(isProcessingAi = true, statusMessage = "Đang quét ảnh TKB bằng gemini-helium...") }
      try {
        val bytes = withContext(Dispatchers.IO) {
          context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        } ?: throw IllegalStateException("Không đọc được ảnh đã chọn.")
        val mime = context.contentResolver.getType(uri) ?: "image/png"
        val scanned = apiClient.ocrTimetable(bytes, "timetable.png", mime)
        if (scanned.isEmpty()) {
          _state.update { it.copy(isProcessingAi = false, statusMessage = "Không tìm thấy lịch học rõ ràng trong ảnh.") }
        } else {
          _state.update {
            it.copy(
              slots = it.slots + scanned,
              isProcessingAi = false,
              statusMessage = "Đã nhập ${scanned.size} ca học từ ảnh TKB!",
            )
          }
          persist()
        }
      } catch (e: Exception) {
        _state.update { it.copy(isProcessingAi = false, statusMessage = e.message ?: "Lỗi OCR ảnh TKB.") }
      }
    }
  }

  // ---- Audio Recorder + Import ----
  fun startRecording(context: Context) {
    try {
      if (recorder == null) recorder = LectureAudioRecorder(context.applicationContext)
      val file = recorder!!.start()
      _state.update {
        it.copy(
          isRecording = true,
          recordingSeconds = 0,
          recordedFile = file,
          examFocusMarkers = emptyList(),
          statusMessage = "Đang ghi âm bài giảng...",
        )
      }
      timerJob?.cancel()
      timerJob = viewModelScope.launch {
        while (true) {
          delay(1000)
          _state.update { st -> st.copy(recordingSeconds = st.recordingSeconds + 1) }
        }
      }
    } catch (e: Exception) {
      _state.update { it.copy(statusMessage = "Lỗi micro: ${e.message}") }
    }
  }

  fun stopRecording() {
    timerJob?.cancel()
    val file = recorder?.stop()
    _state.update {
      it.copy(
        isRecording = false,
        recordedFile = file,
        statusMessage = if (file != null) "Đã lưu bản ghi (${formatDuration(it.recordingSeconds)})" else "Không lưu được tệp ghi âm.",
      )
    }
  }

  fun importAudioUri(context: Context, uri: Uri) {
    viewModelScope.launch {
      try {
        val file = withContext(Dispatchers.IO) {
          val dest = File(context.cacheDir, "imported-${System.currentTimeMillis()}.m4a")
          context.contentResolver.openInputStream(uri)?.use { input ->
            dest.outputStream().use { output -> input.copyTo(output) }
          } ?: throw IllegalStateException("Không thể mở tệp âm thanh.")
          dest
        }
        _state.update {
          it.copy(
            recordedFile = file,
            statusMessage = "Đã chọn tệp audio (${file.length() / 1024} KB)",
          )
        }
      } catch (e: Exception) {
        _state.update { it.copy(statusMessage = e.message ?: "Lỗi nhập tệp audio.") }
      }
    }
  }

  fun addExamFocusMarker() {
    val stamp = formatDuration(_state.value.recordingSeconds)
    _state.update {
      val updated = if (it.examFocusMarkers.contains(stamp)) it.examFocusMarkers else it.examFocusMarkers + stamp
      it.copy(examFocusMarkers = updated, statusMessage = "Đã đánh dấu Trọng tâm thi tại $stamp")
    }
  }

  private fun persistAudioFileLocally(source: File): String? {
    return try {
      val dir = File(getApplication<Application>().filesDir, "lectures").apply { mkdirs() }
      val ext = source.extension.ifBlank { "m4a" }
      val dest = File(dir, "lecture-${System.currentTimeMillis()}-${(1000..9999).random()}.$ext")
      source.copyTo(dest, overwrite = true)
      dest.absolutePath
    } catch (_: Exception) {
      null
    }
  }

  fun submitAudioToGemini(courseId: String) {
    val file = _state.value.recordedFile
    if (file == null || !file.exists()) {
      _state.update { it.copy(statusMessage = "Hãy ghi âm hoặc chọn một tệp âm thanh trước.") }
      return
    }
    val courseName = _state.value.courses.find { it.id == courseId }?.name ?: "Bài giảng"
    val vocabList = _state.value.customVocab.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    viewModelScope.launch {
      _state.update { it.copy(isProcessingAi = true, statusMessage = "Đang gửi tới gemini-transcribe-1...") }
      try {
        val localPath = withContext(Dispatchers.IO) { persistAudioFileLocally(file) }
        val lesson = apiClient.transcribeLecture(
          audioFile = file,
          courseId = courseId,
          courseName = courseName,
          mode = _state.value.recorderMode,
          examFocusMarkers = _state.value.examFocusMarkers,
          customVocabulary = vocabList,
          boardPhotoBytes = boardPhotoBytes,
          boardPhotoName = _state.value.boardPhotoName,
          boardPhotoMime = boardPhotoMime,
        ).copy(
          durationSec = _state.value.recordingSeconds,
          localAudioPath = localPath,
        )

        boardPhotoBytes = null
        boardPhotoMime = null
        _state.update {
          it.copy(
            lessons = listOf(lesson) + it.lessons,
            selectedLessonId = lesson.id,
            isProcessingAi = false,
            showRecorderSheet = false,
            recordedFile = null,
            recordingSeconds = 0,
            examFocusMarkers = emptyList(),
            boardPhotoName = null,
            boardPhotoSizeKb = 0,
            tab = NavTab.Courses,
            statusMessage = "Đã tạo ghi chú thông minh bằng Gemini!",
          )
        }
        persist()
      } catch (e: Exception) {
        _state.update { it.copy(isProcessingAi = false, statusMessage = e.message ?: "Lỗi gọi Gemini API.") }
      }
    }
  }

  fun summarizeManualText(courseId: String, rawText: String) {
    if (rawText.isBlank() && boardPhotoBytes == null) {
      _state.update { it.copy(statusMessage = "Hãy nhập nội dung ghi chú hoặc chọn ảnh bảng cần tóm tắt.") }
      return
    }
    val courseName = _state.value.courses.find { it.id == courseId }?.name ?: "Môn học"
    val photo = boardPhotoBytes
    val photoName = _state.value.boardPhotoName ?: "board.jpg"
    val photoMime = boardPhotoMime ?: "image/jpeg"
    viewModelScope.launch {
      _state.update { it.copy(isProcessingAi = true, statusMessage = "Đang cấu trúc hoá bằng gemini-helium...") }
      try {
        val lesson = if (photo != null && photo.isNotEmpty()) {
          val note = apiClient.fuseBoardPhoto(
            courseName = courseName,
            existingTranscript = rawText,
            imageBytes = photo,
            fileName = photoName,
            mimeType = photoMime,
          )
          LessonRecord(
            id = "lesson-${System.currentTimeMillis()}",
            courseId = courseId,
            title = note.title,
            durationSec = 0,
            modeUsed = TranscriptionMode.Speakers,
            transcript = rawText.ifBlank { "[Ghi chú tạo từ ảnh bảng/slide]" },
            examFocusMarkers = _state.value.examFocusMarkers,
            structuredNote = note,
          )
        } else {
          apiClient.summarizeLesson(
            courseId = courseId,
            courseName = courseName,
            rawText = rawText,
            examFocusMarkers = _state.value.examFocusMarkers,
          )
        }
        boardPhotoBytes = null
        boardPhotoMime = null
        _state.update {
          it.copy(
            lessons = listOf(lesson) + it.lessons,
            selectedLessonId = lesson.id,
            isProcessingAi = false,
            showRecorderSheet = false,
            examFocusMarkers = emptyList(),
            boardPhotoName = null,
            boardPhotoSizeKb = 0,
            tab = NavTab.Courses,
            statusMessage = "Đã cấu trúc hoá ghi chú!",
          )
        }
        persist()
      } catch (e: Exception) {
        _state.update { it.copy(isProcessingAi = false, statusMessage = e.message ?: "Lỗi tóm tắt ghi chú.") }
      }
    }
  }

  fun deleteLesson(lessonId: String) {
    _state.update { st ->
      val remaining = st.lessons.filterNot { it.id == lessonId }
      st.copy(
        lessons = remaining,
        selectedLessonId = remaining.firstOrNull()?.id ?: "",
        statusMessage = "Đã xoá ghi chú bài giảng.",
      )
    }
    persist()
  }

  // ---- Buzz Upgrade 1: Inline Transcript Proofreading ----
  fun updateLessonTranscript(lessonId: String, newTranscript: String) {
    _state.update { st ->
      st.copy(
        lessons = st.lessons.map { l -> if (l.id == lessonId) l.copy(transcript = newTranscript) else l },
        statusMessage = "Đã lưu chỉnh sửa bản chép lời!",
      )
    }
    persist()
  }

  // ---- Buzz Upgrade 3: Bilingual Lecture Translation ----
  fun translateLesson(lessonId: String, targetLang: String) {
    val lesson = _state.value.lessons.find { it.id == lessonId } ?: return
    if (lesson.transcript.isBlank()) {
      _state.update { it.copy(statusMessage = "Bài giảng chưa có bản chép lời để dịch.") }
      return
    }
    val courseName = _state.value.courses.find { it.id == lesson.courseId }?.name ?: "Môn học"
    viewModelScope.launch {
      _state.update {
        it.copy(
          isTranslatingLesson = true,
          statusMessage = if (targetLang == "en") "Đang dịch song ngữ sang tiếng Anh..." else "Đang dịch song ngữ sang tiếng Việt...",
        )
      }
      try {
        val translation = apiClient.translateLesson(courseName, lesson.transcript, targetLang)
        _state.update { st ->
          st.copy(
            bilingualTranslations = st.bilingualTranslations + (lessonId to translation),
            isTranslatingLesson = false,
            statusMessage = "Đã dịch song ngữ ${translation.segments.size} đoạn!",
          )
        }
      } catch (e: Exception) {
        _state.update { it.copy(isTranslatingLesson = false, statusMessage = e.message ?: "Lỗi dịch song ngữ.") }
      }
    }
  }

  // ---- Buzz Upgrade 4: Resilient Multi-File Batch Transcription Queue ----
  fun enqueueBatchAudioUris(context: Context, uris: List<Uri>, courseId: String) {
    if (uris.isEmpty()) return
    viewModelScope.launch {
      val added = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "lectures").apply { mkdirs() }
        uris.mapIndexedNotNull { idx, uri ->
          try {
            val dest = File(dir, "batch-${System.currentTimeMillis()}-$idx.m4a")
            context.contentResolver.openInputStream(uri)?.use { input ->
              dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return@mapIndexedNotNull null
            val displayName = uri.lastPathSegment?.substringAfterLast('/')?.take(36) ?: "Audio #${idx + 1}"
            BatchAudioItem(
              id = "q-${System.currentTimeMillis()}-$idx",
              fileName = displayName,
              filePath = dest.absolutePath,
              sizeKb = (dest.length() / 1024).toInt().coerceAtLeast(1),
              courseId = courseId,
              status = QueueItemStatus.Pending,
            )
          } catch (_: Exception) {
            null
          }
        }
      }
      if (added.isNotEmpty()) {
        _state.update {
          it.copy(
            batchQueue = it.batchQueue + added,
            statusMessage = "Đã thêm ${added.size} tệp vào hàng đợi ghi âm.",
          )
        }
      }
    }
  }

  fun processBatchQueue() {
    if (_state.value.isBatchRunning) return
    val hasPending = _state.value.batchQueue.any { it.status == QueueItemStatus.Pending }
    if (!hasPending) {
      _state.update { it.copy(statusMessage = "Không có tệp nào đang chờ trong hàng đợi.") }
      return
    }
    val vocabList = _state.value.customVocab.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    val mode = _state.value.recorderMode

    viewModelScope.launch {
      _state.update { it.copy(isBatchRunning = true) }
      try {
        while (true) {
          val nextItem = _state.value.batchQueue.firstOrNull { it.status == QueueItemStatus.Pending } ?: break
          _state.update { st ->
            st.copy(
              batchQueue = st.batchQueue.map {
                if (it.id == nextItem.id) it.copy(status = QueueItemStatus.Processing, errorMessage = null) else it
              },
            )
          }
          try {
            val file = File(nextItem.filePath)
            val courseName = _state.value.courses.find { it.id == nextItem.courseId }?.name ?: "Bài giảng"
            val lesson = apiClient.transcribeLecture(
              audioFile = file,
              courseId = nextItem.courseId,
              courseName = courseName,
              mode = mode,
              examFocusMarkers = emptyList(),
              customVocabulary = vocabList,
            ).copy(localAudioPath = nextItem.filePath)

            _state.update { st ->
              st.copy(
                lessons = listOf(lesson) + st.lessons,
                selectedLessonId = lesson.id,
                batchQueue = st.batchQueue.map {
                  if (it.id == nextItem.id) it.copy(status = QueueItemStatus.Done, errorMessage = null) else it
                },
              )
            }
            persist()
          } catch (e: Exception) {
            _state.update { st ->
              st.copy(
                batchQueue = st.batchQueue.map {
                  if (it.id == nextItem.id) it.copy(status = QueueItemStatus.Error, errorMessage = e.message ?: "Lỗi xử lý") else it
                },
              )
            }
          }
        }
        val doneCount = _state.value.batchQueue.count { it.status == QueueItemStatus.Done }
        _state.update { it.copy(isBatchRunning = false, statusMessage = "Hàng đợi hoàn tất ($doneCount tệp thành công).") }
      } finally {
        _state.update { it.copy(isBatchRunning = false) }
      }
    }
  }

  fun retryBatchItem(itemId: String) {
    _state.update { st ->
      st.copy(
        batchQueue = st.batchQueue.map {
          if (it.id == itemId) it.copy(status = QueueItemStatus.Pending, errorMessage = null) else it
        },
      )
    }
    processBatchQueue()
  }

  fun clearCompletedBatchItems() {
    _state.update { st ->
      st.copy(batchQueue = st.batchQueue.filterNot { it.status == QueueItemStatus.Done })
    }
  }

  // ---- Real Spaced Repetition & Exam Pack ----
  fun rateFlashcard(cardIndex: Int, intervalDays: Int) {
    val currentCards = _state.value.examPack.flashcards
    if (cardIndex !in currentCards.indices) return
    val nextReviewAt = System.currentTimeMillis() + intervalDays.toLong() * 86_400_000L
    val updatedCards = currentCards.mapIndexed { idx, card ->
      if (idx == cardIndex) {
        card.copy(
          nextReviewAt = nextReviewAt,
          intervalDays = intervalDays,
          reviewCount = card.reviewCount + 1,
        )
      } else {
        card
      }
    }
    val label = when (intervalDays) {
      1 -> "Quên · hẹn ôn lại sau 1 ngày"
      3 -> "Khó · hẹn ôn lại sau 3 ngày"
      else -> "Thuộc · hẹn ôn lại sau ${intervalDays} ngày"
    }
    _state.update {
      it.copy(
        examPack = it.examPack.copy(flashcards = updatedCards),
        statusMessage = "Đã lưu lịch SRS: $label",
      )
    }
    persist()
  }

  fun resetFlashcardSchedule() {
    val updatedCards = _state.value.examPack.flashcards.map {
      it.copy(nextReviewAt = 0L, intervalDays = 0)
    }
    _state.update {
      it.copy(
        examPack = it.examPack.copy(flashcards = updatedCards),
        statusMessage = "Đã đặt lại tất cả thẻ về trạng thái cần ôn ngay.",
      )
    }
    persist()
  }

  fun recordQuizResult(score: Int, total: Int) {
    _state.update {
      it.copy(
        lastQuizScore = score,
        lastQuizTotal = total,
        statusMessage = "Hoàn thành bài kiểm tra: $score/$total câu đúng!",
      )
    }
    persist()
  }

  fun generateExamPack(courseId: String, hint: String) {
    val course = _state.value.courses.find { it.id == courseId } ?: return
    val notes = _state.value.lessons
      .filter { it.courseId == courseId }
      .joinToString("\n\n") { "${it.title}\n${it.structuredNote.keyPoints.joinToString("\n- ")}\n${it.transcript}" }

    if (notes.isBlank()) {
      _state.update { it.copy(statusMessage = "Môn ${course.code} chưa có ghi chú bài giảng.") }
      return
    }

    viewModelScope.launch {
      _state.update { it.copy(isProcessingAi = true, statusMessage = "Đang tạo Bộ ôn thi có trích dẫn...") }
      try {
        val pack = apiClient.generateExamPack(courseId, course.name, notes, hint)
        _state.update { it.copy(examPack = pack, isProcessingAi = false, statusMessage = "Đã cập nhật Bộ ôn thi AI!") }
        persist()
      } catch (e: Exception) {
        _state.update { it.copy(isProcessingAi = false, statusMessage = e.message ?: "Lỗi tạo đề cương.") }
      }
    }
  }

  fun notifyMessage(msg: String) {
    _state.update { it.copy(statusMessage = msg) }
  }

  // ---- Feature 1: AI Socratic Course Tutor & Mistake Clinic ----
  fun askCourseTutor(courseId: String, question: String) {
    if (question.isBlank()) {
      _state.update { it.copy(statusMessage = "Hãy nhập câu hỏi cho Gia sư AI.") }
      return
    }
    val course = _state.value.courses.find { it.id == courseId }
    val courseName = course?.name ?: "Môn học"
    val lessonsContext = _state.value.lessons
      .filter { it.courseId == courseId }
      .ifEmpty { _state.value.lessons }
      .joinToString("\n\n") { l ->
        val clips = l.structuredNote.examFocusClips.joinToString("\n") { "[${it.timestamp}] ${it.summary} ${it.citation}" }
        "${l.title}\nÝ chính: ${l.structuredNote.keyPoints.joinToString("; ")}\nTrọng tâm thi: $clips\nTranscript: ${l.transcript}"
      }
    viewModelScope.launch {
      _state.update { it.copy(isTutorThinking = true) }
      try {
        val resp = apiClient.askCourseTutor(courseName, question.trim(), lessonsContext)
        _state.update {
          it.copy(
            tutorHistory = listOf(resp) + it.tutorHistory,
            isTutorThinking = false,
          )
        }
      } catch (e: Exception) {
        _state.update { it.copy(isTutorThinking = false, statusMessage = e.message ?: "Lỗi gọi Gia sư AI.") }
      }
    }
  }

  fun remediateQuizMistake(question: String, correctAnswer: String, studentAnswer: String?) {
    val courseName = _state.value.courses.find { it.id == _state.value.examPack.courseId }?.name
      ?: _state.value.examPack.title
    viewModelScope.launch {
      _state.update { it.copy(isRemediating = true, statusMessage = "Đang tạo 2 flashcard chữa lỗi...") }
      try {
        val newCards = apiClient.remediateMistake(courseName, question, correctAnswer, studentAnswer)
        if (newCards.isEmpty()) {
          _state.update { it.copy(isRemediating = false, statusMessage = "Không tạo được flashcard chữa lỗi.") }
        } else {
          _state.update { st ->
            st.copy(
              examPack = st.examPack.copy(flashcards = newCards + st.examPack.flashcards),
              isRemediating = false,
              statusMessage = "Đã thêm ${newCards.size} flashcard chữa lỗi vào đầu hàng đợi SRS!",
            )
          }
          persist()
        }
      } catch (e: Exception) {
        _state.update { it.copy(isRemediating = false, statusMessage = e.message ?: "Lỗi tạo flashcard chữa lỗi.") }
      }
    }
  }

  // ---- Feature 2: Smart Exam Sprint Planner ----
  fun generateExamSprintPlan(dailyHours: Int = 3) {
    val overdue = _state.value.examPack.flashcards.count { it.isDue() }
    viewModelScope.launch {
      _state.update { it.copy(isGeneratingPlan = true, statusMessage = "Đang lập lộ trình ôn thi nước rút...") }
      try {
        val plan = apiClient.generateStudyPlan(_state.value.courses, overdue, dailyHours)
        _state.update {
          it.copy(
            studyPlan = plan,
            isGeneratingPlan = false,
            statusMessage = "Đã tạo lộ trình ôn thi ${plan.days.size} ngày!",
          )
        }
        persist()
      } catch (e: Exception) {
        _state.update { it.copy(isGeneratingPlan = false, statusMessage = e.message ?: "Lỗi tạo lộ trình ôn thi.") }
      }
    }
  }

  // ---- Feature 5: One-Tap Class Study Pack Sharing ----
  fun shareCurrentExamPack(context: Context) {
    val pack = _state.value.examPack
    val courseName = _state.value.courses.find { it.id == pack.courseId }?.name ?: pack.title
    viewModelScope.launch {
      _state.update { it.copy(isSharingPack = true) }
      try {
        val packJson = storage.serializeExamPackJson(pack)
        val (code, _) = apiClient.shareExamPack(courseName, packJson)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("StudyFlow Share Code", code))
        _state.update {
          it.copy(
            sharedPackCode = code,
            isSharingPack = false,
            statusMessage = "Đã tạo & sao chép mã chia sẻ lớp: $code",
          )
        }
      } catch (e: Exception) {
        _state.update { it.copy(isSharingPack = false, statusMessage = e.message ?: "Chia sẻ đề cương thất bại.") }
      }
    }
  }

  fun importSharedPackByCode(code: String) {
    val clean = code.trim().uppercase()
    if (clean.length < 4) {
      _state.update { it.copy(statusMessage = "Vui lòng nhập mã lớp hợp lệ (6 ký tự).") }
      return
    }
    viewModelScope.launch {
      _state.update { it.copy(isSharingPack = true) }
      try {
        val (courseName, importedPack) = apiClient.importSharedPack(clean)
        _state.update {
          it.copy(
            examPack = importedPack,
            isSharingPack = false,
            statusMessage = "Đã nhập đề cương '$courseName' (${importedPack.flashcards.size} thẻ)!",
          )
        }
        persist()
      } catch (e: Exception) {
        _state.update { it.copy(isSharingPack = false, statusMessage = e.message ?: "Không thể nhập mã lớp.") }
      }
    }
  }

  // ---- Cloud Sync (Cloudflare D1) ----
  fun registerSync(username: String, password: String) {
    viewModelScope.launch {
      _state.update { it.copy(isSyncing = true) }
      try {
        val (token, user) = apiClient.registerCloudSync(username, password)
        storage.saveSyncSession(token, user)
        _state.update { it.copy(syncToken = token, syncUsername = user, isSyncing = false, statusMessage = "Đã tạo tài khoản cloud: $user") }
      } catch (e: Exception) {
        _state.update { it.copy(isSyncing = false, statusMessage = e.message ?: "Đăng ký thất bại.") }
      }
    }
  }

  fun loginSync(username: String, password: String) {
    viewModelScope.launch {
      _state.update { it.copy(isSyncing = true) }
      try {
        val (token, user) = apiClient.loginCloudSync(username, password)
        storage.saveSyncSession(token, user)
        _state.update { it.copy(syncToken = token, syncUsername = user, isSyncing = false, statusMessage = "Đã đăng nhập cloud: $user") }
      } catch (e: Exception) {
        _state.update { it.copy(isSyncing = false, statusMessage = e.message ?: "Đăng nhập thất bại.") }
      }
    }
  }

  fun logoutSync() {
    val token = _state.value.syncToken
    storage.saveSyncSession(null, null)
    _state.update { it.copy(syncToken = null, syncUsername = null, statusMessage = "Đã đăng xuất cloud.") }
    if (!token.isNullOrBlank()) {
      viewModelScope.launch {
        apiClient.logoutCloudSync(token)
      }
    }
  }

  fun pushToCloud() {
    val token = _state.value.syncToken ?: return
    persist()
    viewModelScope.launch {
      _state.update { it.copy(isSyncing = true) }
      try {
        apiClient.pushSyncState(token, storage.getRawJsonObject())
        _state.update { it.copy(isSyncing = false, statusMessage = "Đã sao lưu dữ liệu lên Cloudflare D1!") }
      } catch (e: Exception) {
        _state.update { it.copy(isSyncing = false, statusMessage = e.message ?: "Đẩy dữ liệu thất bại.") }
      }
    }
  }

  fun pullFromCloud() {
    val token = _state.value.syncToken ?: return
    viewModelScope.launch {
      _state.update { it.copy(isSyncing = true) }
      try {
        val remote = apiClient.pullSyncState(token)
        if (remote == null) {
          _state.update { it.copy(isSyncing = false, statusMessage = "Cloud chưa có bản sao lưu nào.") }
          return@launch
        }
        storage.saveRawJsonObject(remote)
        storage.load()?.let { saved ->
          _state.update {
            it.copy(
              courses = saved.courses,
              slots = saved.slots,
              lessons = saved.lessons,
              examPack = saved.examPack,
              selectedLessonId = saved.lessons.firstOrNull()?.id ?: "",
              targetGpa = saved.targetGpa,
              totalCreditsGoal = saved.totalCreditsGoal,
              lastQuizScore = saved.lastQuizScore,
              lastQuizTotal = saved.lastQuizTotal,
              studyPlan = saved.studyPlan,
              focusMinutesByCourse = saved.focusMinutesByCourse,
              streakDays = saved.streakDays,
              lastFocusDate = saved.lastFocusDate,
              isSyncing = false,
              statusMessage = "Đã tải dữ liệu mới nhất từ Cloudflare D1!",
            )
          }
        } ?: _state.update { it.copy(isSyncing = false, statusMessage = "Đã tải bản sao lưu.") }
      } catch (e: Exception) {
        _state.update { it.copy(isSyncing = false, statusMessage = e.message ?: "Tải dữ liệu thất bại.") }
      }
    }
  }

  // ---- In-App OTA Update ----
  fun dismissOtaDialog() {
    _state.update { it.copy(otaDialogDismissed = true) }
  }

  fun checkOtaSilently(context: Context) {
    if (_state.value.otaChecking || _state.value.otaInfo != null) return
    viewModelScope.launch {
      try {
        val info = OtaUpdateManager.checkLatestUpdate(_state.value.apiUrl, context)
        _state.update { it.copy(otaInfo = info) }
      } catch (_: Exception) {
        // Silent background check; never spam errors on offline startup
      }
    }
  }

  fun checkOtaUpdate(context: Context) {
    viewModelScope.launch {
      _state.update { it.copy(otaChecking = true) }
      try {
        val info = OtaUpdateManager.checkLatestUpdate(_state.value.apiUrl, context)
        _state.update {
          it.copy(
            otaInfo = info,
            otaChecking = false,
            statusMessage = if (info.isUpdateAvailable) {
              "Có bản mới v${info.latestVersion}!"
            } else {
              "Bạn đang dùng bản mới nhất (v${info.currentVersion})."
            },
          )
        }
      } catch (e: Exception) {
        _state.update { it.copy(otaChecking = false, statusMessage = e.message ?: "Không thể kiểm tra OTA.") }
      }
    }
  }

  fun downloadAndInstallOta(context: Context) {
    val info = _state.value.otaInfo ?: return
    if (info.apkUrl.isBlank()) return
    viewModelScope.launch {
      _state.update { it.copy(otaDownloading = true, otaProgressPercent = 0) }
      try {
        val file = OtaUpdateManager.downloadApk(
          context = context,
          apkUrl = info.apkUrl,
          version = info.latestVersion,
        ) { p ->
          _state.update { it.copy(otaProgressPercent = p.percent) }
        }
        val launched = OtaUpdateManager.installApk(context, file)
        _state.update {
          it.copy(
            otaDownloading = false,
            otaProgressPercent = 100,
            otaReadyFile = file,
            statusMessage = if (launched) {
              "Đã tải xong APK v${info.latestVersion}, mở trình cài đặt..."
            } else {
              "Vui lòng bật quyền 'Cài đặt ứng dụng không xác định' cho StudyFlow rồi bấm tải lại."
            },
          )
        }
      } catch (e: Exception) {
        _state.update { it.copy(otaDownloading = false, statusMessage = e.message ?: "Tải APK OTA thất bại.") }
      }
    }
  }

  fun clearMessage() {
    _state.update { it.copy(statusMessage = null) }
  }

  override fun onCleared() {
    timerJob?.cancel()
    recorder?.cancel()
    super.onCleared()
  }
}
