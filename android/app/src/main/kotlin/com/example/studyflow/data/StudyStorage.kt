package com.example.studyflow.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class PersistedStudyData(
  val courses: List<Course>,
  val slots: List<ScheduleSlot>,
  val lessons: List<LessonRecord>,
  val examPack: ExamPack,
  val apiUrl: String,
  val targetGpa: Float,
  val totalCreditsGoal: Int,
  val lastQuizScore: Int = 0,
  val lastQuizTotal: Int = 0,
  val studyPlan: StudyPlan? = null,
  val focusMinutesByCourse: Map<String, Int> = emptyMap(),
  val streakDays: Int = 0,
  val lastFocusDate: String? = null,
)

class StudyStorage(context: Context) {
  private val prefs = context.applicationContext.getSharedPreferences("studyflow_v2_prefs", Context.MODE_PRIVATE)

  fun load(): PersistedStudyData? {
    val raw = prefs.getString("state_json", null) ?: return null
    return try {
      val root = JSONObject(raw)
      val rawApiUrl = root.optString("apiUrl", PRODUCTION_API_URL)
      val cleanApiUrl = if (rawApiUrl.isBlank() || rawApiUrl.contains("10.0.2.2")) PRODUCTION_API_URL else rawApiUrl
      PersistedStudyData(
        courses = parseCourses(root.optJSONArray("courses")),
        slots = parseSlots(root.optJSONArray("slots")),
        lessons = parseLessons(root.optJSONArray("lessons")),
        examPack = parseExamPack(root.optJSONObject("examPack")),
        apiUrl = cleanApiUrl,
        targetGpa = root.optDouble("targetGpa", 3.4).toFloat(),
        totalCreditsGoal = root.optInt("totalCreditsGoal", 120),
        lastQuizScore = root.optInt("lastQuizScore", 0),
        lastQuizTotal = root.optInt("lastQuizTotal", 0),
        studyPlan = parseStudyPlan(root.optJSONObject("studyPlan")),
        focusMinutesByCourse = parseFocusMap(root.optJSONObject("focusMinutesByCourse")),
        streakDays = root.optInt("streakDays", 0),
        lastFocusDate = if (root.isNull("lastFocusDate")) null else root.optString("lastFocusDate").takeIf { it.isNotBlank() },
      )
    } catch (_: Exception) {
      null
    }
  }

  fun getRawJsonObject(): JSONObject {
    val raw = prefs.getString("state_json", null)
    return if (raw.isNullOrBlank()) JSONObject() else try { JSONObject(raw) } catch (_: Exception) { JSONObject() }
  }

  fun saveRawJsonObject(obj: JSONObject) {
    prefs.edit().putString("state_json", obj.toString()).apply()
  }

  fun saveSyncSession(token: String?, username: String?) {
    prefs.edit()
      .putString("sync_token", token)
      .putString("sync_username", username)
      .apply()
  }

  fun loadSyncToken(): String? = prefs.getString("sync_token", null)

  fun loadSyncUsername(): String? = prefs.getString("sync_username", null)

  fun loadPolicyAccepted(): Boolean = prefs.getBoolean("has_accepted_policy", false)

  fun loadPolicyAcceptedAt(): Long? {
    val ts = prefs.getLong("policy_accepted_at", 0L)
    return if (ts > 0L) ts else null
  }

  fun savePolicyAccepted(timestampMs: Long) {
    prefs.edit()
      .putBoolean("has_accepted_policy", true)
      .putLong("policy_accepted_at", timestampMs)
      .apply()
  }

  fun loadThemeMode(): ThemeMode = ThemeMode.fromKey(prefs.getString("theme_mode", ThemeMode.System.key))

  fun saveThemeMode(mode: ThemeMode) {
    prefs.edit().putString("theme_mode", mode.key).apply()
  }

  fun save(data: PersistedStudyData) {
    val root = JSONObject().apply {
      put("apiUrl", data.apiUrl)
      put("targetGpa", data.targetGpa.toDouble())
      put("totalCreditsGoal", data.totalCreditsGoal)
      put("lastQuizScore", data.lastQuizScore)
      put("lastQuizTotal", data.lastQuizTotal)
      put("courses", serializeCourses(data.courses))
      put("slots", serializeSlots(data.slots))
      put("lessons", serializeLessons(data.lessons))
      put("examPack", serializeExamPack(data.examPack))
      if (data.studyPlan != null) {
        put("studyPlan", serializeStudyPlan(data.studyPlan))
      }
      put(
        "focusMinutesByCourse",
        JSONObject().apply {
          data.focusMinutesByCourse.forEach { (k, v) -> put(k, v) }
        },
      )
      put("streakDays", data.streakDays)
      put("lastFocusDate", data.lastFocusDate ?: JSONObject.NULL)
    }
    prefs.edit().putString("state_json", root.toString()).apply()
  }

  fun serializeExamPackJson(pack: ExamPack): JSONObject = serializeExamPack(pack)

  private fun serializeCourses(list: List<Course>): JSONArray = JSONArray().apply {
    list.forEach { c ->
      put(
        JSONObject().apply {
          put("id", c.id)
          put("code", c.code)
          put("name", c.name)
          put("credits", c.credits)
          put("lecturer", c.lecturer)
          put("room", c.room)
          put("color", c.color)
          put("grade10", c.grade10.toDouble())
          put("examDate", c.examDate ?: JSONObject.NULL)
        },
      )
    }
  }

  private fun parseCourses(arr: JSONArray?): List<Course> {
    if (arr == null) return StudySeed.courses
    return buildList {
      for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        val examDate = if (o.isNull("examDate")) null else o.optString("examDate").takeIf { it.isNotBlank() }
        val grade10 = if (o.isNull("grade10")) 0f else o.optDouble("grade10", 0.0).toFloat()
        add(
          Course(
            id = o.optString("id"),
            code = o.optString("code"),
            name = o.optString("name"),
            credits = o.optInt("credits", 3),
            lecturer = o.optString("lecturer"),
            room = o.optString("room"),
            grade10 = grade10,
            examDate = examDate,
            color = o.optString("color", "#C2412D"),
          ),
        )
      }
    }
  }

  private fun serializeSlots(list: List<ScheduleSlot>): JSONArray = JSONArray().apply {
    list.forEach { s ->
      put(
        JSONObject().apply {
          put("id", s.id)
          put("courseName", s.courseName)
          put("dayOfWeek", s.dayOfWeek)
          put("startTime", s.startTime)
          put("endTime", s.endTime)
          put("room", s.room)
          put("lecturer", s.lecturer)
        },
      )
    }
  }

  private fun parseSlots(arr: JSONArray?): List<ScheduleSlot> {
    if (arr == null) return StudySeed.slots
    return buildList {
      for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        add(
          ScheduleSlot(
            id = o.optString("id"),
            courseName = o.optString("courseName"),
            dayOfWeek = o.optInt("dayOfWeek", 2).coerceIn(2, 8),
            startTime = o.optString("startTime"),
            endTime = o.optString("endTime"),
            room = o.optString("room"),
            lecturer = o.optString("lecturer"),
          ),
        )
      }
    }
  }

  // Serializes in canonical Web/Worker snake_case for 100% D1 sync parity
  private fun serializeLessons(list: List<LessonRecord>): JSONArray = JSONArray().apply {
    list.forEach { l ->
      put(
        JSONObject().apply {
          put("id", l.id)
          put("courseId", l.courseId)
          put("title", l.title)
          put("recordedAt", l.recordedAt)
          put("durationSec", l.durationSec)
          put("modeUsed", l.modeUsed.apiValue)
          put("transcript", l.transcript)
          put("examFocusMarkers", JSONArray(l.examFocusMarkers))
          if (!l.localAudioPath.isNullOrBlank()) put("localAudioPath", l.localAudioPath)
          if (!l.audioUrl.isNullOrBlank()) put("audioUrl", l.audioUrl)
          put(
            "structuredNote",
            JSONObject().apply {
              put("title", l.structuredNote.title)
              put("key_points", JSONArray(l.structuredNote.keyPoints))
              put("formulas_and_examples", JSONArray(l.structuredNote.formulasAndExamples))
              put("lecturer_reminders", JSONArray(l.structuredNote.lecturerReminders))
              put("assignments", JSONArray(l.structuredNote.assignments))
              put(
                "exam_focus_clips",
                JSONArray().apply {
                  l.structuredNote.examFocusClips.forEach { c ->
                    put(
                      JSONObject().apply {
                        put("timestamp", c.timestamp)
                        put("summary", c.summary)
                        put("citation", c.citation)
                      },
                    )
                  }
                },
              )
            },
          )
        },
      )
    }
  }

  // Parses both snake_case (Web/Worker) and camelCase (legacy Android) seamlessly
  private fun parseLessons(arr: JSONArray?): List<LessonRecord> {
    if (arr == null) return StudySeed.lessons
    fun strList(a: JSONArray?): List<String> = buildList {
      if (a != null) for (i in 0 until a.length()) add(a.optString(i))
    }
    return buildList {
      for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        val n = o.optJSONObject("structuredNote") ?: JSONObject()
        val clips = buildList {
          val ca = n.optJSONArray("exam_focus_clips") ?: n.optJSONArray("examFocusClips") ?: JSONArray()
          for (j in 0 until ca.length()) {
            val c = ca.optJSONObject(j) ?: continue
            add(ExamFocusClip(c.optString("timestamp"), c.optString("summary"), c.optString("citation")))
          }
        }
        add(
          LessonRecord(
            id = o.optString("id"),
            courseId = o.optString("courseId"),
            title = o.optString("title"),
            recordedAt = o.optString("recordedAt", currentIsoTimestamp()),
            durationSec = o.optInt("durationSec", 0),
            modeUsed = if (o.optString("modeUsed") == "vocab") TranscriptionMode.Vocab else TranscriptionMode.Speakers,
            transcript = o.optString("transcript"),
            examFocusMarkers = strList(o.optJSONArray("examFocusMarkers")),
            localAudioPath = if (o.isNull("localAudioPath")) null else o.optString("localAudioPath").takeIf { it.isNotBlank() },
            audioUrl = if (o.isNull("audioUrl")) null else o.optString("audioUrl").takeIf { it.isNotBlank() },
            structuredNote = StructuredLessonNote(
              title = n.optString("title", o.optString("title")),
              keyPoints = strList(n.optJSONArray("key_points") ?: n.optJSONArray("keyPoints")),
              formulasAndExamples = strList(n.optJSONArray("formulas_and_examples") ?: n.optJSONArray("formulasAndExamples")),
              lecturerReminders = strList(n.optJSONArray("lecturer_reminders") ?: n.optJSONArray("lecturerReminders")),
              assignments = strList(n.optJSONArray("assignments")),
              examFocusClips = clips,
            ),
          ),
        )
      }
    }
  }

  private fun serializeExamPack(pack: ExamPack): JSONObject = JSONObject().apply {
    put("courseId", pack.courseId)
    put("title", pack.title)
    put("overview", pack.overview)
    put(
      "must_know_concepts",
      JSONArray().apply {
        pack.mustKnowConcepts.forEach { m ->
          put(
            JSONObject().apply {
              put("topic", m.topic)
              put("explanation", m.explanation)
              put("citation", m.citation)
            },
          )
        }
      },
    )
    put(
      "practice_questions",
      JSONArray().apply {
        pack.practiceQuestions.forEach { q ->
          put(
            JSONObject().apply {
              put("question", q.question)
              put("hint", q.hint)
              put("answer", q.answer)
              put("difficulty", q.difficulty)
            },
          )
        }
      },
    )
    put(
      "flashcards",
      JSONArray().apply {
        pack.flashcards.forEach { f ->
          put(
            JSONObject().apply {
              put("id", f.id)
              put("front", f.front)
              put("back", f.back)
              put("citation", f.citation)
              put("nextReviewAt", if (f.nextReviewAt > 0L) f.nextReviewAt else JSONObject.NULL)
              put("intervalDays", f.intervalDays)
              put("reviewCount", f.reviewCount)
            },
          )
        }
      },
    )
  }

  private fun parseExamPack(o: JSONObject?): ExamPack {
    if (o == null) return StudySeed.examPack
    val concepts = buildList {
      val arr = o.optJSONArray("must_know_concepts") ?: o.optJSONArray("mustKnowConcepts") ?: JSONArray()
      for (i in 0 until arr.length()) {
        val m = arr.optJSONObject(i) ?: continue
        add(MustKnowConcept(m.optString("topic"), m.optString("explanation"), m.optString("citation")))
      }
    }
    val rawQs = o.optJSONArray("practice_questions") ?: o.optJSONArray("practiceQuestions")
    val qs = if (rawQs == null) {
      StudySeed.examPack.practiceQuestions
    } else {
      buildList {
        for (i in 0 until rawQs.length()) {
          val q = rawQs.optJSONObject(i) ?: continue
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
    }
    val rawCards = o.optJSONArray("flashcards")
    val cards = if (rawCards == null) {
      StudySeed.examPack.flashcards
    } else {
      buildList {
        for (i in 0 until rawCards.length()) {
          val f = rawCards.optJSONObject(i) ?: continue
          add(
            FlashcardItem(
              id = f.optString("id", "fc-$i"),
              front = f.optString("front"),
              back = f.optString("back"),
              citation = f.optString("citation"),
              nextReviewAt = f.optLong("nextReviewAt", 0L),
              intervalDays = f.optInt("intervalDays", 0),
              reviewCount = f.optInt("reviewCount", 0),
            ),
          )
        }
      }
    }
    return ExamPack(
      courseId = o.optString("courseId", StudySeed.examPack.courseId),
      title = o.optString("title", StudySeed.examPack.title),
      overview = o.optString("overview", StudySeed.examPack.overview),
      mustKnowConcepts = concepts,
      practiceQuestions = qs,
      flashcards = cards,
    )
  }

  private fun serializeStudyPlan(plan: StudyPlan): JSONObject = JSONObject().apply {
    put("title", plan.title)
    put("strategy_summary", plan.strategySummary)
    put(
      "days",
      JSONArray().apply {
        plan.days.forEach { d ->
          put(
            JSONObject().apply {
              put("day_label", d.dayLabel)
              put("focus_course", d.focusCourse)
              put("morning_task", d.morningTask)
              put("evening_task", d.eveningTask)
              put("priority", d.priority)
            },
          )
        }
      },
    )
  }

  private fun parseStudyPlan(o: JSONObject?): StudyPlan? {
    if (o == null) return null
    val days = buildList {
      val arr = o.optJSONArray("days") ?: JSONArray()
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
    if (days.isEmpty()) return null
    return StudyPlan(
      title = o.optString("title", "Lộ trình ôn thi nước rút"),
      strategySummary = o.optString("strategy_summary"),
      days = days,
    )
  }

  private fun parseFocusMap(o: JSONObject?): Map<String, Int> {
    if (o == null) return emptyMap()
    val result = mutableMapOf<String, Int>()
    val keys = o.keys()
    while (keys.hasNext()) {
      val k = keys.next()
      val v = o.optInt(k, 0)
      if (v > 0) result[k] = v
    }
    return result
  }
}
