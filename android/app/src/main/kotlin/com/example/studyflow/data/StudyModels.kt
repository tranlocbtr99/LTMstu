package com.example.studyflow.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.ceil
import kotlin.math.round

enum class NavTab(val label: String) {
  Overview("Tổng quan"),
  Timetable("TKB"),
  Courses("Môn học"),
  Review("Ôn tập"),
  Gpa("GPA"),
  Settings("Cài đặt"),
}

enum class ThemeMode(val key: String, val label: String) {
  System("system", "Hệ thống"),
  Light("light", "Giấy ấm"),
  Dark("dark", "Mực đêm"),
  ;

  companion object {
    fun fromKey(raw: String?): ThemeMode = entries.firstOrNull { it.key == raw } ?: System
  }
}

enum class TranscriptionMode(val apiValue: String, val label: String) {
  Speakers("speakers", "Người nói + Mốc giờ"),
  Vocab("vocab", "Từ vựng chuyên ngành"),
}

data class ExamFocusClip(
  val timestamp: String,
  val summary: String,
  val citation: String,
)

data class StructuredLessonNote(
  val title: String,
  val keyPoints: List<String>,
  val formulasAndExamples: List<String>,
  val lecturerReminders: List<String>,
  val assignments: List<String>,
  val examFocusClips: List<ExamFocusClip>,
)

data class Course(
  val id: String,
  val code: String,
  val name: String,
  val credits: Int,
  val lecturer: String,
  val room: String,
  val grade10: Float,
  val examDate: String?,
  val color: String = "#C2412D",
) {
  val daysLeft: Int?
    get() = computeDaysLeft(examDate)
}

data class LessonRecord(
  val id: String,
  val courseId: String,
  val title: String,
  val recordedAt: String = currentIsoTimestamp(),
  val durationSec: Int,
  val modeUsed: TranscriptionMode,
  val transcript: String,
  val examFocusMarkers: List<String>,
  val structuredNote: StructuredLessonNote,
  val localAudioPath: String? = null,
  val audioUrl: String? = null,
)

data class TranscriptSegment(
  val index: Int,
  val speaker: String?,
  val timestamp: String,
  val startSec: Int,
  val text: String,
)

data class BilingualSegment(
  val timestamp: String,
  val original: String,
  val translated: String,
)

data class BilingualTranslation(
  val targetLang: String,
  val segments: List<BilingualSegment>,
)

enum class QueueItemStatus {
  Pending,
  Processing,
  Done,
  Error,
}

data class BatchAudioItem(
  val id: String,
  val fileName: String,
  val filePath: String,
  val sizeKb: Int,
  val courseId: String,
  val status: QueueItemStatus = QueueItemStatus.Pending,
  val errorMessage: String? = null,
)

data class ScheduleSlot(
  val id: String,
  val courseName: String,
  val dayOfWeek: Int, // 2 = Thứ 2 .. 7 = Thứ 7, 8 = Chủ nhật
  val startTime: String,
  val endTime: String,
  val room: String,
  val lecturer: String,
)

data class MustKnowConcept(
  val topic: String,
  val explanation: String,
  val citation: String,
)

data class PracticeQuestion(
  val question: String,
  val hint: String,
  val answer: String,
  val difficulty: String,
)

data class FlashcardItem(
  val id: String = "",
  val front: String,
  val back: String,
  val citation: String,
  val nextReviewAt: Long = 0L,
  val intervalDays: Int = 0,
  val reviewCount: Int = 0,
) {
  fun isDue(nowMs: Long = System.currentTimeMillis()): Boolean = nextReviewAt <= nowMs
}

data class ExamPack(
  val courseId: String,
  val title: String,
  val overview: String,
  val mustKnowConcepts: List<MustKnowConcept> = emptyList(),
  val practiceQuestions: List<PracticeQuestion>,
  val flashcards: List<FlashcardItem>,
)

data class TutorResponse(
  val question: String,
  val answer: String,
  val citations: List<String>,
  val followUpQuestions: List<String>,
)

data class StudyPlanDay(
  val dayLabel: String,
  val focusCourse: String,
  val morningTask: String,
  val eveningTask: String,
  val priority: String,
)

data class StudyPlan(
  val title: String,
  val strategySummary: String,
  val days: List<StudyPlanDay>,
)

object StudySeed {
  val courses: List<Course>
    get() = listOf(
      Course("fin-301", "FIN301", "Quản trị tài chính", 3, "TS. Nguyễn Minh Khôi", "B2-405", 8.2f, formatOffsetDate(4), "#C2412D"),
      Course("eco-204", "ECO204", "Kinh tế lượng", 3, "PGS. Trần Thu Hà", "A1-208", 7.4f, formatOffsetDate(9), "#1E6B5A"),
      Course("mis-210", "MIS210", "Cơ sở dữ liệu", 3, "ThS. Lê Quốc Bảo", "C3-301", 8.8f, formatOffsetDate(14), "#34495E"),
      Course("ux-115", "DES115", "Tư duy thiết kế UI/UX", 3, "ThS. Phạm Ngọc Anh", "Studio D2", 9.0f, null, "#B58027"),
      Course("eng-102", "ENG102", "Tiếng Anh học thuật", 3, "Cô Lan Phương", "B1-102", 6.8f, null, "#55606C"),
    )

  val slots = listOf(
    ScheduleSlot("s1", "Quản trị tài chính", 2, "07:30", "09:50", "B2-405", "TS. Nguyễn Minh Khôi"),
    ScheduleSlot("s2", "Kinh tế lượng", 3, "09:55", "12:15", "A1-208", "PGS. Trần Thu Hà"),
    ScheduleSlot("s3", "Cơ sở dữ liệu", 4, "13:00", "15:20", "C3-301", "ThS. Lê Quốc Bảo"),
    ScheduleSlot("s4", "Quản trị tài chính (BT)", 5, "09:55", "11:30", "B2-405", "TS. Nguyễn Minh Khôi"),
    ScheduleSlot("s5", "Thực hành SQL", 6, "07:30", "09:50", "Lab C1-04", "ThS. Lê Quốc Bảo"),
  )

  val lessons = listOf(
    LessonRecord(
      id = "lesson-seed-1",
      courseId = "fin-301",
      title = "Buổi 7 — Chi phí vốn WACC & NPV/IRR",
      recordedAt = currentIsoTimestamp(),
      durationSec = 2860,
      modeUsed = TranscriptionMode.Speakers,
      examFocusMarkers = listOf("08:14", "21:40", "39:05"),
      transcript = "[spk:0 08:14] Phần này chắc chắn có câu bài tập trong đề thi cuối kỳ. Khi tính WACC, dùng tỷ trọng giá trị thị trường.\n[spk:0 21:40] Lưu ý lá chắn thuế của nợ vay là (1 - T). Với dòng tiền đổi dấu nhiều lần, ưu tiên NPV thay vì IRR.",
      structuredNote = StructuredLessonNote(
        title = "Chi phí vốn WACC & Tiêu chuẩn NPV/IRR",
        keyPoints = listOf(
          "Luôn ưu tiên tỷ trọng nguồn vốn theo giá trị thị trường khi tính WACC.",
          "NPV là tiêu chuẩn tin cậy nhất khi dòng tiền đổi dấu nhiều lần.",
          "Chi phí nợ vay sau thuế đã phản ánh lá chắn thuế (1 − T).",
        ),
        formulasAndExamples = listOf(
          "WACC = (E / V) · Re + (D / V) · Rd · (1 − T)",
          "NPV = Σ [CFt / (1 + r)^t] − CF0",
        ),
        lecturerReminders = listOf(
          "Đề thi cuối kỳ chắc chắn có 1 bài tập WACC kèm lá chắn thuế.",
        ),
        assignments = listOf(
          "Nộp bài tập nhóm chương 6 trước 23:59 thứ Sáu tuần sau.",
        ),
        examFocusClips = listOf(
          ExamFocusClip("08:14", "Bắt buộc dùng tỷ trọng theo giá trị thị trường trong WACC.", "[Buổi 7, 08:14]"),
          ExamFocusClip("21:40", "Lá chắn thuế (1 − T) và ưu tiên NPV thay vì IRR.", "[Buổi 7, 21:40]"),
        ),
      ),
    ),
  )

  val examPack = ExamPack(
    courseId = "fin-301",
    title = "Đề cương nhanh — Quản trị tài chính",
    overview = "Tổng hợp từ ghi chú buổi học có trích dẫn thời gian, tập trung vào định giá dự án và chi phí vốn.",
    mustKnowConcepts = listOf(
      MustKnowConcept(
        topic = "Lá chắn thuế của nợ vay",
        explanation = "Lãi vay được khấu trừ thuế thu nhập doanh nghiệp nên chi phí nợ thực tế giảm còn Rd × (1 − T).",
        citation = "[Buổi 7, 21:40]",
      ),
      MustKnowConcept(
        topic = "Tỷ trọng thị trường trong WACC",
        explanation = "Dùng vốn hoá thị trường của cổ phiếu và giá trị thị trường của nợ thay vì giá trị sổ sách.",
        citation = "[Buổi 7, 08:14]",
      ),
    ),
    practiceQuestions = listOf(
      PracticeQuestion(
        question = "Vì sao NPV thường được ưu tiên hơn IRR khi dòng tiền đổi dấu nhiều lần?",
        hint = "Xét số nghiệm của phương trình IRR.",
        answer = "Phương trình IRR có thể có nhiều nghiệm, trong khi NPV luôn cho một giá trị duy nhất phản ánh giá trị gia tăng cho cổ đông.",
        difficulty = "Trung bình",
      ),
      PracticeQuestion(
        question = "Rd = 10%, thuế suất T = 20%. Chi phí nợ vay sau thuế là bao nhiêu?",
        hint = "Dùng Rd × (1 − T).",
        answer = "10% × (1 − 0.20) = 8%.",
        difficulty = "Dễ",
      ),
      PracticeQuestion(
        question = "Khi tính WACC, nên dùng tỷ trọng theo giá trị sổ sách hay giá trị thị trường? Vì sao?",
        hint = "Liên hệ đến chi phí cơ hội hiện tại của nhà đầu tư.",
        answer = "Dùng giá trị thị trường vì phản ánh đúng chi phí huy động vốn ở thời điểm hiện tại thay vì giá trị lịch sử.",
        difficulty = "Trung bình",
      ),
    ),
    flashcards = listOf(
      FlashcardItem(
        id = "fc-seed-1",
        front = "Công thức WACC có thuế?",
        back = "WACC = (E/V)·Re + (D/V)·Rd·(1 − T)",
        citation = "[Buổi 7, 21:40]",
      ),
      FlashcardItem(
        id = "fc-seed-2",
        front = "Dùng tỷ trọng sổ sách hay thị trường khi tính WACC?",
        back = "Luôn ưu tiên giá trị thị trường nếu đề bài cho đủ dữ liệu.",
        citation = "[Buổi 7, 08:14]",
      ),
      FlashcardItem(
        id = "fc-seed-3",
        front = "Khi nào IRR không còn đáng tin cậy so với NPV?",
        back = "Khi dòng tiền dự án đổi dấu nhiều lần (tạo nhiều nghiệm IRR) hoặc khi so sánh dự án loại trừ nhau khác quy mô.",
        citation = "[Buổi 7, 21:40]",
      ),
    ),
  )
}

fun computeDaysLeft(examDate: String?): Int? {
  if (examDate.isNullOrBlank()) return null
  val parts = examDate.trim().split("-")
  if (parts.size != 3) return null
  val y = parts[0].toIntOrNull() ?: return null
  val m = parts[1].toIntOrNull() ?: return null
  val d = parts[2].toIntOrNull() ?: return null
  if (m !in 1..12 || d !in 1..31) return null
  return try {
    val utc = TimeZone.getTimeZone("UTC")
    val localNow = Calendar.getInstance()
    val todayUtc = Calendar.getInstance(utc).apply {
      clear()
      set(localNow.get(Calendar.YEAR), localNow.get(Calendar.MONTH), localNow.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
    }
    val targetUtc = Calendar.getInstance(utc).apply {
      clear()
      set(y, m - 1, d, 0, 0, 0)
    }
    val diffMs = targetUtc.timeInMillis - todayUtc.timeInMillis
    round(diffMs / 86_400_000.0).toInt()
  } catch (_: Exception) {
    null
  }
}

fun formatOffsetDate(daysFromToday: Int): String {
  val cal = Calendar.getInstance().apply {
    add(Calendar.DAY_OF_YEAR, daysFromToday)
  }
  return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
}

fun todayVietnameseDayOfWeek(): Int {
  return when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
    Calendar.MONDAY -> 2
    Calendar.TUESDAY -> 3
    Calendar.WEDNESDAY -> 4
    Calendar.THURSDAY -> 5
    Calendar.FRIDAY -> 6
    Calendar.SATURDAY -> 7
    Calendar.SUNDAY -> 8
    else -> 2
  }
}

fun currentIsoTimestamp(): String {
  return SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
}

fun todayIsoDateUtc(): String {
  val utc = TimeZone.getTimeZone("UTC")
  val local = Calendar.getInstance()
  val cal = Calendar.getInstance(utc).apply {
    clear()
    set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
  }
  return SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = utc }.format(cal.time)
}

fun utcDateDiffDays(fromIso: String, toIso: String): Int? {
  val p1 = fromIso.trim().split("-")
  val p2 = toIso.trim().split("-")
  if (p1.size != 3 || p2.size != 3) return null
  val y1 = p1[0].toIntOrNull() ?: return null
  val m1 = p1[1].toIntOrNull() ?: return null
  val d1 = p1[2].toIntOrNull() ?: return null
  val y2 = p2[0].toIntOrNull() ?: return null
  val m2 = p2[1].toIntOrNull() ?: return null
  val d2 = p2[2].toIntOrNull() ?: return null
  val utc = TimeZone.getTimeZone("UTC")
  val c1 = Calendar.getInstance(utc).apply { clear(); set(y1, m1 - 1, d1, 0, 0, 0) }
  val c2 = Calendar.getInstance(utc).apply { clear(); set(y2, m2 - 1, d2, 0, 0, 0) }
  return round((c2.timeInMillis - c1.timeInMillis) / 86_400_000.0).toInt()
}

fun formatNextReviewLabel(nextReviewAt: Long, nowMs: Long = System.currentTimeMillis()): String {
  if (nextReviewAt <= nowMs) return "Đến hạn ôn"
  val diffHours = ((nextReviewAt - nowMs) / 3_600_000L).toInt()
  if (diffHours < 24) return "Sau ${diffHours.coerceAtLeast(1)} giờ"
  val diffDays = ceil((nextReviewAt - nowMs) / 86_400_000.0).toInt()
  return "Sau $diffDays ngày"
}

fun grade10To4(grade10: Float): Float = when {
  grade10 >= 8.5f -> 4.0f
  grade10 >= 8.0f -> 3.5f
  grade10 >= 7.0f -> 3.0f
  grade10 >= 6.5f -> 2.5f
  grade10 >= 5.5f -> 2.0f
  grade10 >= 5.0f -> 1.5f
  grade10 >= 4.0f -> 1.0f
  else -> 0.0f
}

fun grade10ToLetter(grade10: Float): String = when {
  grade10 >= 8.5f -> "A"
  grade10 >= 8.0f -> "B+"
  grade10 >= 7.0f -> "B"
  grade10 >= 6.5f -> "C+"
  grade10 >= 5.5f -> "C"
  grade10 >= 5.0f -> "D+"
  grade10 >= 4.0f -> "D"
  else -> "F"
}

fun formatDuration(seconds: Int): String {
  val m = seconds / 60
  val s = seconds % 60
  return "%02d:%02d".format(m, s)
}

fun parseTimestampToSeconds(ts: String): Int {
  val parts = ts.trim().split(":").mapNotNull { it.toIntOrNull() }
  return when (parts.size) {
    2 -> parts[0] * 60 + parts[1]
    3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
    else -> 0
  }
}

private val TRANSCRIPT_LINE_REGEX = Regex("""^\[(?:(spk:\d+)\s+)?(\d{1,2}:\d{2}(?::\d{2})?)]\s*(.*)$""")

fun parseTranscriptSegments(transcript: String): List<TranscriptSegment> {
  val lines = transcript.lines().map { it.trim() }.filter { it.isNotEmpty() }
  if (lines.isEmpty()) return emptyList()
  return lines.mapIndexed { idx, line ->
    val match = TRANSCRIPT_LINE_REGEX.matchEntire(line)
    if (match != null) {
      val spk = match.groupValues[1].takeIf { it.isNotBlank() }
      val ts = match.groupValues[2]
      val txt = match.groupValues[3]
      TranscriptSegment(
        index = idx,
        speaker = spk,
        timestamp = ts,
        startSec = parseTimestampToSeconds(ts),
        text = txt,
      )
    } else {
      val fallbackSec = idx * 10
      TranscriptSegment(
        index = idx,
        speaker = null,
        timestamp = formatDuration(fallbackSec),
        startSec = fallbackSec,
        text = line,
      )
    }
  }
}

fun rebuildTranscriptFromSegments(segments: List<TranscriptSegment>): String {
  return segments.joinToString("\n") { seg ->
    if (!seg.speaker.isNullOrBlank()) {
      "[${seg.speaker} ${seg.timestamp}] ${seg.text}"
    } else {
      "[${seg.timestamp}] ${seg.text}"
    }
  }
}
