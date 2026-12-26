import type { Course, ExamPack, LessonRecord, ScheduleSlot } from "../types";

export interface TranscriptSegment {
  index: number;
  speaker: string;
  timestamp: string;
  startSec: number;
  text: string;
}

/**
 * Converts "MM:SS" or "HH:MM:SS" into seconds.
 */
export function parseTimestampToSeconds(ts: string): number {
  const parts = ts
    .trim()
    .split(":")
    .map((p) => Number(p));
  if (parts.some((n) => Number.isNaN(n))) return 0;
  if (parts.length === 2) return parts[0] * 60 + parts[1];
  if (parts.length === 3) return parts[0] * 3600 + parts[1] * 60 + parts[2];
  return 0;
}

/**
 * Parses lines like "[spk:0 08:14] Text..." or "[08:14] Text..." into structured segments.
 */
export function parseTranscriptSegments(transcript: string): TranscriptSegment[] {
  const lines = transcript
    .split(/\r?\n/)
    .map((l) => l.trim())
    .filter(Boolean);

  if (lines.length === 0) return [];

  return lines.map((line, index) => {
    const spkMatch = /^\[([^\]]+?)\s+(\d{1,2}:\d{2}(?::\d{2})?)\]\s*(.*)$/.exec(line);
    if (spkMatch) {
      const [, speaker, timestamp, text] = spkMatch;
      return {
        index,
        speaker: speaker.trim(),
        timestamp: timestamp.trim(),
        startSec: parseTimestampToSeconds(timestamp),
        text: text.trim(),
      };
    }

    const tsOnlyMatch = /^\[(\d{1,2}:\d{2}(?::\d{2})?)\]\s*(.*)$/.exec(line);
    if (tsOnlyMatch) {
      const [, timestamp, text] = tsOnlyMatch;
      return {
        index,
        speaker: "",
        timestamp: timestamp.trim(),
        startSec: parseTimestampToSeconds(timestamp),
        text: text.trim(),
      };
    }

    const fallbackSec = index * 15;
    const m = Math.floor(fallbackSec / 60);
    const s = fallbackSec % 60;
    return {
      index,
      speaker: "",
      timestamp: `${String(m).padStart(2, "0")}:${String(s).padStart(2, "0")}`,
      startSec: fallbackSec,
      text: line,
    };
  });
}

/**
 * Re-serializes edited segments back into canonical transcript text.
 */
export function serializeTranscriptSegments(segments: TranscriptSegment[]): string {
  return segments
    .map((seg) => {
      const prefix = seg.speaker
        ? `[${seg.speaker} ${seg.timestamp}]`
        : `[${seg.timestamp}]`;
      return `${prefix} ${seg.text}`;
    })
    .join("\n");
}

function formatSubtitleTime(totalSeconds: number, separator: "," | "."): string {
  const safe = Math.max(0, Math.floor(totalSeconds));
  const h = Math.floor(safe / 3600);
  const m = Math.floor((safe % 3600) / 60);
  const s = safe % 60;
  return `${String(h).padStart(2, "0")}:${String(m).padStart(2, "0")}:${String(s).padStart(2, "0")}${separator}000`;
}

export function exportLessonMarkdown(lesson: LessonRecord, courseName: string): string {
  const note = lesson.structuredNote;
  const sections: string[] = [
    `# ${note.title || lesson.title}`,
    `- **Môn học**: ${courseName}`,
    `- **Ghi nhận lúc**: ${lesson.recordedAt ? new Date(lesson.recordedAt).toLocaleString("vi-VN") : "—"}`,
    lesson.examFocusMarkers.length
      ? `- **Mốc Trọng tâm thi**: ${lesson.examFocusMarkers.join(", ")}`
      : "",
    "",
    "## Ý chính",
    ...(note.key_points.length ? note.key_points.map((p) => `- ${p}`) : ["- (Chưa có)"]),
    "",
    "## Công thức & Ví dụ",
    ...(note.formulas_and_examples.length
      ? note.formulas_and_examples.map((f) => `- \`${f}\``)
      : ["- (Chưa có)"]),
    "",
    "## Dặn dò giảng viên",
    ...(note.lecturer_reminders.length
      ? note.lecturer_reminders.map((r) => `- ${r}`)
      : ["- (Chưa có)"]),
    "",
    "## Bài tập & Hạn nộp",
    ...(note.assignments.length ? note.assignments.map((a) => `- [ ] ${a}`) : ["- (Chưa có)"]),
    "",
    "## Bản chép lời gốc (Transcript)",
    "```",
    lesson.transcript || "",
    "```",
  ];
  return sections.filter((line) => line !== undefined).join("\n");
}

export function exportLessonText(lesson: LessonRecord): string {
  return `${lesson.title}\n${"=".repeat(40)}\n\n${lesson.transcript}\n`;
}

export function exportLessonSrt(lesson: LessonRecord): string {
  const segments = parseTranscriptSegments(lesson.transcript);
  return segments
    .map((seg, idx) => {
      const next = segments[idx + 1];
      const endSec = next && next.startSec > seg.startSec ? next.startSec : seg.startSec + 10;
      const body = seg.speaker ? `${seg.speaker}: ${seg.text}` : seg.text;
      return `${idx + 1}\n${formatSubtitleTime(seg.startSec, ",")} --> ${formatSubtitleTime(endSec, ",")}\n${body}\n`;
    })
    .join("\n");
}

export function exportLessonVtt(lesson: LessonRecord): string {
  const segments = parseTranscriptSegments(lesson.transcript);
  const cues = segments
    .map((seg, idx) => {
      const next = segments[idx + 1];
      const endSec = next && next.startSec > seg.startSec ? next.startSec : seg.startSec + 10;
      const body = seg.speaker ? `${seg.speaker}: ${seg.text}` : seg.text;
      return `${formatSubtitleTime(seg.startSec, ".")} --> ${formatSubtitleTime(endSec, ".")}\n${body}\n`;
    })
    .join("\n");
  return `WEBVTT\n\n${cues}`;
}

function escapeCsvCell(value: string): string {
  return `"${String(value ?? "").replace(/"/g, '""')}"`;
}

export function exportFlashcardsAnkiCsv(examPack: ExamPack): string {
  const header = `"front","back","citation"`;
  const rows = examPack.flashcards.map((f) =>
    [escapeCsvCell(f.front), escapeCsvCell(f.back), escapeCsvCell(f.citation)].join(","),
  );
  return `${header}\n${rows.join("\n")}\n`;
}

export function slugifyFilename(name: string): string {
  return (
    name
      .normalize("NFD")
      .replace(/[\u0300-\u036f]/g, "")
      .replace(/[^a-zA-Z0-9]+/g, "-")
      .replace(/^-+|-+$/g, "")
      .toLowerCase()
      .slice(0, 48) || "studyflow-export"
  );
}

export function downloadTextFile(filename: string, content: string, mimeType: string) {
  const blob = new Blob([content], { type: `${mimeType};charset=utf-8` });
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

// ============================================================================
// RFC 5545 .ics Calendar Export (Timetable weekly RRULE + Exam Countdowns)
// ============================================================================
const ICS_BYDAY: Record<number, string> = {
  2: "MO",
  3: "TU",
  4: "WE",
  5: "TH",
  6: "FR",
  7: "SA",
  8: "SU",
};

function escapeIcsText(text: string): string {
  return text
    .replace(/\\/g, "\\\\")
    .replace(/\n/g, "\\n")
    .replace(/,/g, "\\,")
    .replace(/;/g, "\\;");
}

function formatIcsDate(d: Date): string {
  return `${d.getFullYear()}${String(d.getMonth() + 1).padStart(2, "0")}${String(d.getDate()).padStart(2, "0")}`;
}

function formatIcsUtcStamp(d: Date): string {
  return (
    `${d.getUTCFullYear()}${String(d.getUTCMonth() + 1).padStart(2, "0")}${String(d.getUTCDate()).padStart(2, "0")}T` +
    `${String(d.getUTCHours()).padStart(2, "0")}${String(d.getUTCMinutes()).padStart(2, "0")}${String(d.getUTCSeconds()).padStart(2, "0")}Z`
  );
}

function nextOccurrenceForDayOfWeek(dayOfWeek: number): Date {
  // dayOfWeek: 2=Mon..7=Sat, 8=Sun -> JS getDay: 0=Sun, 1=Mon..6=Sat
  const targetJsDay = dayOfWeek === 8 ? 0 : dayOfWeek - 1;
  const now = new Date();
  const base = new Date(now.getFullYear(), now.getMonth(), now.getDate());
  const diff = (targetJsDay - base.getDay() + 7) % 7;
  base.setDate(base.getDate() + diff);
  return base;
}

function toIcsTimePart(hhmm: string, fallback: string): string {
  const match = /^(\d{1,2}):(\d{2})$/.exec(hhmm.trim());
  if (!match) return fallback;
  return `${match[1].padStart(2, "0")}${match[2]}00`;
}

export function exportScheduleIcs(slots: ScheduleSlot[], courses: Course[]): string {
  const dtStamp = formatIcsUtcStamp(new Date());
  const lines: string[] = [
    "BEGIN:VCALENDAR",
    "VERSION:2.0",
    "PRODID:-//StudyFlow v2//Vietnamese University Planner//VI",
    "CALSCALE:GREGORIAN",
    "METHOD:PUBLISH",
    "X-WR-CALNAME:StudyFlow v2 — TKB & Lịch thi",
  ];

  slots.forEach((slot) => {
    const startDate = nextOccurrenceForDayOfWeek(slot.dayOfWeek);
    const datePart = formatIcsDate(startDate);
    const startTime = toIcsTimePart(slot.startTime, "073000");
    const endTime = toIcsTimePart(slot.endTime, "095000");
    const byDay = ICS_BYDAY[slot.dayOfWeek] ?? "MO";

    lines.push(
      "BEGIN:VEVENT",
      `UID:slot-${slot.id}@studyflow.v2`,
      `DTSTAMP:${dtStamp}`,
      `DTSTART:${datePart}T${startTime}`,
      `DTEND:${datePart}T${endTime}`,
      `RRULE:FREQ=WEEKLY;COUNT=15;BYDAY=${byDay}`,
      `SUMMARY:${escapeIcsText(slot.courseName)}`,
      ...(slot.room ? [`LOCATION:${escapeIcsText(slot.room)}`] : []),
      ...(slot.lecturer ? [`DESCRIPTION:${escapeIcsText(`Giảng viên: ${slot.lecturer}`)}`] : []),
      "END:VEVENT",
    );
  });

  courses.forEach((course) => {
    if (!course.examDate) return;
    const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(course.examDate.trim());
    if (!match) return;
    const datePart = `${match[1]}${match[2]}${match[3]}`;
    lines.push(
      "BEGIN:VEVENT",
      `UID:exam-${course.id}@studyflow.v2`,
      `DTSTAMP:${dtStamp}`,
      `DTSTART:${datePart}T073000`,
      `DTEND:${datePart}T093000`,
      `SUMMARY:${escapeIcsText(`[Thi] ${course.code} — ${course.name}`)}`,
      ...(course.room ? [`LOCATION:${escapeIcsText(course.room)}`] : []),
      `DESCRIPTION:${escapeIcsText(`Kỳ thi môn ${course.name} (${course.credits} TC). Giảng viên: ${course.lecturer || "—"}`)}`,
      "BEGIN:VALARM",
      "ACTION:DISPLAY",
      `DESCRIPTION:${escapeIcsText(`Còn 24 giờ tới kỳ thi ${course.name}`)}`,
      "TRIGGER:-P1D",
      "END:VALARM",
      "BEGIN:VALARM",
      "ACTION:DISPLAY",
      `DESCRIPTION:${escapeIcsText(`Còn 2 giờ tới kỳ thi ${course.name}`)}`,
      "TRIGGER:-PT2H",
      "END:VALARM",
      "END:VEVENT",
    );
  });

  lines.push("END:VCALENDAR");
  return `${lines.join("\r\n")}\r\n`;
}
