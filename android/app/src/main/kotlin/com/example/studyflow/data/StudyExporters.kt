package com.example.studyflow.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object StudyExporters {
  fun exportLessonToMarkdown(lesson: LessonRecord): String = buildString {
    appendLine("# ${lesson.structuredNote.title.ifBlank { lesson.title }}")
    appendLine()
    appendLine("- **Môn học ID**: `${lesson.courseId}`")
    appendLine("- **Ghi nhận**: ${lesson.recordedAt}")
    if (lesson.examFocusMarkers.isNotEmpty()) {
      appendLine("- **Mốc Trọng tâm thi**: ${lesson.examFocusMarkers.joinToString(", ")}")
    }
    appendLine()

    if (lesson.structuredNote.keyPoints.isNotEmpty()) {
      appendLine("## Ý chính")
      lesson.structuredNote.keyPoints.forEach { appendLine("- $it") }
      appendLine()
    }
    if (lesson.structuredNote.formulasAndExamples.isNotEmpty()) {
      appendLine("## Công thức & Ví dụ")
      lesson.structuredNote.formulasAndExamples.forEach { appendLine("- `$it`") }
      appendLine()
    }
    if (lesson.structuredNote.lecturerReminders.isNotEmpty()) {
      appendLine("## Dặn dò giảng viên")
      lesson.structuredNote.lecturerReminders.forEach { appendLine("- $it") }
      appendLine()
    }
    if (lesson.structuredNote.assignments.isNotEmpty()) {
      appendLine("## Bài tập")
      lesson.structuredNote.assignments.forEach { appendLine("- [ ] $it") }
      appendLine()
    }
    if (lesson.structuredNote.examFocusClips.isNotEmpty()) {
      appendLine("## Trích đoạn Trọng tâm thi")
      lesson.structuredNote.examFocusClips.forEach { clip ->
        appendLine("- **[${clip.timestamp}]** ${clip.summary} _${clip.citation}_")
      }
      appendLine()
    }
    appendLine("## Bản chép lời (Transcript)")
    appendLine(lesson.transcript)
  }

  fun exportLessonToTxt(lesson: LessonRecord): String = buildString {
    appendLine(lesson.structuredNote.title.ifBlank { lesson.title })
    appendLine("=".repeat(40))
    if (lesson.structuredNote.keyPoints.isNotEmpty()) {
      appendLine("Y CHINH:")
      lesson.structuredNote.keyPoints.forEach { appendLine("- $it") }
      appendLine()
    }
    if (lesson.structuredNote.formulasAndExamples.isNotEmpty()) {
      appendLine("CONG THUC & VI DU:")
      lesson.structuredNote.formulasAndExamples.forEach { appendLine("- $it") }
      appendLine()
    }
    appendLine("TRANSCRIPT:")
    appendLine(lesson.transcript)
  }

  private fun formatCueTime(totalSec: Int, commaMillis: Boolean): String {
    val safe = totalSec.coerceAtLeast(0)
    val h = safe / 3600
    val m = (safe % 3600) / 60
    val s = safe % 60
    val sep = if (commaMillis) "," else "."
    return "%02d:%02d:%02d%s000".format(h, m, s, sep)
  }

  fun exportLessonToSrt(lesson: LessonRecord): String {
    val segments = parseTranscriptSegments(lesson.transcript)
    if (segments.isEmpty()) return ""
    return buildString {
      segments.forEachIndexed { idx, seg ->
        val start = seg.startSec
        val nextStart = segments.getOrNull(idx + 1)?.startSec
        val end = if (nextStart != null && nextStart > start) nextStart else start + 10
        appendLine(idx + 1)
        appendLine("${formatCueTime(start, commaMillis = true)} --> ${formatCueTime(end, commaMillis = true)}")
        val prefix = if (!seg.speaker.isNullOrBlank()) "[${seg.speaker}] " else ""
        appendLine("$prefix${seg.text}")
        appendLine()
      }
    }
  }

  fun exportLessonToVtt(lesson: LessonRecord): String {
    val segments = parseTranscriptSegments(lesson.transcript)
    return buildString {
      appendLine("WEBVTT")
      appendLine()
      segments.forEachIndexed { idx, seg ->
        val start = seg.startSec
        val nextStart = segments.getOrNull(idx + 1)?.startSec
        val end = if (nextStart != null && nextStart > start) nextStart else start + 10
        appendLine("${formatCueTime(start, commaMillis = false)} --> ${formatCueTime(end, commaMillis = false)}")
        val prefix = if (!seg.speaker.isNullOrBlank()) "<v ${seg.speaker}>" else ""
        appendLine("$prefix${seg.text}")
        appendLine()
      }
    }
  }

  private fun csvEscape(value: String): String {
    val escaped = value.replace("\"", "\"\"")
    return "\"$escaped\""
  }

  fun exportFlashcardsToAnkiCsv(cards: List<FlashcardItem>): String = buildString {
    appendLine("\"front\",\"back\",\"citation\"")
    cards.forEach { c ->
      appendLine("${csvEscape(c.front)},${csvEscape(c.back)},${csvEscape(c.citation)}")
    }
  }

  private fun icsEscape(raw: String): String =
    raw.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\n", "\\n")

  fun exportScheduleToIcs(slots: List<ScheduleSlot>, courses: List<Course>): String = buildString {
    appendLine("BEGIN:VCALENDAR")
    appendLine("VERSION:2.0")
    appendLine("PRODID:-//StudyFlow v2//Vietnamese University Companion//VI")
    appendLine("CALSCALE:GREGORIAN")

    val dateFmt = SimpleDateFormat("yyyyMMdd", Locale.US)
    val stampFmt = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US)
    val nowStamp = stampFmt.format(Calendar.getInstance().time)

    val byDayMap = mapOf(2 to "MO", 3 to "TU", 4 to "WE", 5 to "TH", 6 to "FR", 7 to "SA", 8 to "SU")
    val calDowMap = mapOf(
      2 to Calendar.MONDAY,
      3 to Calendar.TUESDAY,
      4 to Calendar.WEDNESDAY,
      5 to Calendar.THURSDAY,
      6 to Calendar.FRIDAY,
      7 to Calendar.SATURDAY,
      8 to Calendar.SUNDAY,
    )

    slots.forEach { slot ->
      val targetCalDow = calDowMap[slot.dayOfWeek] ?: Calendar.MONDAY
      val cal = Calendar.getInstance()
      while (cal.get(Calendar.DAY_OF_WEEK) != targetCalDow) {
        cal.add(Calendar.DAY_OF_YEAR, 1)
      }
      val dayStr = dateFmt.format(cal.time)
      val startDigits = slot.startTime.replace(":", "").padEnd(4, '0').take(4) + "00"
      val endDigits = slot.endTime.replace(":", "").padEnd(4, '0').take(4) + "00"
      val byDay = byDayMap[slot.dayOfWeek] ?: "MO"

      appendLine("BEGIN:VEVENT")
      appendLine("UID:slot-${slot.id}@studyflow.vn")
      appendLine("DTSTAMP:$nowStamp")
      appendLine("DTSTART:${dayStr}T$startDigits")
      appendLine("DTEND:${dayStr}T$endDigits")
      appendLine("RRULE:FREQ=WEEKLY;COUNT=15;BYDAY=$byDay")
      appendLine("SUMMARY:${icsEscape(slot.courseName)}")
      if (slot.room.isNotBlank()) appendLine("LOCATION:${icsEscape(slot.room)}")
      if (slot.lecturer.isNotBlank()) appendLine("DESCRIPTION:${icsEscape("Giảng viên: ${slot.lecturer}")}")
      appendLine("END:VEVENT")
    }

    courses.forEach { course ->
      val examDate = course.examDate?.trim() ?: return@forEach
      val parts = examDate.split("-")
      if (parts.size != 3) return@forEach
      val compactDate = "${parts[0]}${parts[1]}${parts[2]}"
      appendLine("BEGIN:VEVENT")
      appendLine("UID:exam-${course.id}@studyflow.vn")
      appendLine("DTSTAMP:$nowStamp")
      appendLine("DTSTART;VALUE=DATE:$compactDate")
      appendLine("DTEND;VALUE=DATE:$compactDate")
      appendLine("SUMMARY:${icsEscape("Thi cuối kỳ: ${course.code} — ${course.name}")}")
      if (course.room.isNotBlank()) appendLine("LOCATION:${icsEscape(course.room)}")
      appendLine("DESCRIPTION:${icsEscape("Số tín chỉ: ${course.credits} TC · GV: ${course.lecturer}")}")
      appendLine("BEGIN:VALARM")
      appendLine("ACTION:DISPLAY")
      appendLine("DESCRIPTION:${icsEscape("Ngày mai thi môn ${course.name}")}")
      appendLine("TRIGGER:-P1D")
      appendLine("END:VALARM")
      appendLine("BEGIN:VALARM")
      appendLine("ACTION:DISPLAY")
      appendLine("DESCRIPTION:${icsEscape("Còn 2 giờ nữa thi môn ${course.name}")}")
      appendLine("TRIGGER:-PT2H")
      appendLine("END:VALARM")
      appendLine("END:VEVENT")
    }

    appendLine("END:VCALENDAR")
  }

  fun exportScheduleIcs(context: Context, slots: List<ScheduleSlot>, courses: List<Course>) {
    val content = exportScheduleToIcs(slots, courses)
    shareExportedFile(context, "studyflow-schedule.ics", content, "text/calendar")
  }

  fun shareExportedFile(
    context: Context,
    fileName: String,
    content: String,
    mimeType: String,
  ) {
    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val safeName = fileName.replace(Regex("""[^a-zA-Z0-9._-]"""), "_")
    val target = File(exportDir, safeName)
    target.writeText(content, Charsets.UTF_8)

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
      type = mimeType
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_SUBJECT, safeName)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(sendIntent, "Xuất tệp StudyFlow ($safeName)").apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
  }
}
