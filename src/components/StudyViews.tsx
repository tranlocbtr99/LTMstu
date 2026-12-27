import { useMemo, useState } from "react";
import { motion, AnimatePresence } from "framer-motion";
import {
  Camera,
  Loader2,
  MapPin,
  Clock,
  Flag,
  Sparkles,
  RotateCw,
  Mic,
  CheckSquare,
  Lightbulb,
  BookMarked,
  Bell,
  Plus,
  Pencil,
  Trash2,
  Search,
  Calendar,
  Copy,
  Check,
  X,
  Trophy,
  HelpCircle,
  Eye,
  CheckCircle2,
  XCircle,
  RefreshCcw,
  Layers,
  GraduationCap,
  ImagePlus,
  Download,
  FileText,
} from "lucide-react";
import { toast } from "sonner";
import type { Course, ExamPack, LessonRecord, ScheduleSlot } from "../types";
import {
  COURSE_COLOR_PALETTE,
  daysUntil,
  formatNextReviewLabel,
  getTodayDayOfWeek,
  isFlashcardDue,
} from "../data/seed";
import { ClassShareBar, CourseTutorPanel } from "./AiStudioWidgets";
import { TranscriptStudio } from "./TranscriptStudio";
import {
  downloadTextFile,
  exportFlashcardsAnkiCsv,
  exportScheduleIcs,
  slugifyFilename,
} from "../lib/exporters";

const DAY_LABELS: Record<number, string> = {
  2: "Thứ 2",
  3: "Thứ 3",
  4: "Thứ 4",
  5: "Thứ 5",
  6: "Thứ 6",
  7: "Thứ 7",
  8: "Chủ nhật",
};

const springTransition = { type: "spring" as const, stiffness: 320, damping: 28 };

// ============================================================================
// 1. TIMETABLE VIEW — Real CRUD + Day 2..8 + Today Highlight + AI OCR
// ============================================================================
interface TimetableViewProps {
  slots: ScheduleSlot[];
  courses: Course[];
  onAddSlots: (newSlots: ScheduleSlot[]) => void;
  onUpdateSlot: (slot: ScheduleSlot) => void;
  onDeleteSlot: (slotId: string) => void;
}

export function TimetableView({
  slots,
  courses,
  onAddSlots,
  onUpdateSlot,
  onDeleteSlot,
}: TimetableViewProps) {
  const [ocrLoading, setOcrLoading] = useState(false);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingSlot, setEditingSlot] = useState<ScheduleSlot | null>(null);

  // Form state
  const [courseName, setCourseName] = useState("");
  const [dayOfWeek, setDayOfWeek] = useState<number>(getTodayDayOfWeek());
  const [startTime, setStartTime] = useState("07:30");
  const [endTime, setEndTime] = useState("09:50");
  const [room, setRoom] = useState("");
  const [lecturer, setLecturer] = useState("");

  const todayDay = getTodayDayOfWeek();
  const days = [2, 3, 4, 5, 6, 7, 8];

  function openAddModal(presetDay?: number) {
    setEditingSlot(null);
    setCourseName(courses[0]?.name ?? "");
    setDayOfWeek(presetDay ?? todayDay);
    setStartTime("07:30");
    setEndTime("09:50");
    setRoom(courses[0]?.room ?? "");
    setLecturer(courses[0]?.lecturer ?? "");
    setModalOpen(true);
  }

  function openEditModal(slot: ScheduleSlot) {
    setEditingSlot(slot);
    setCourseName(slot.courseName);
    setDayOfWeek(slot.dayOfWeek);
    setStartTime(slot.startTime);
    setEndTime(slot.endTime);
    setRoom(slot.room);
    setLecturer(slot.lecturer);
    setModalOpen(true);
  }

  function handleSaveSlot(e: React.FormEvent) {
    e.preventDefault();
    if (!courseName.trim()) {
      toast.error("Vui lòng nhập tên môn học cho ca học.");
      return;
    }
    if (editingSlot) {
      onUpdateSlot({
        ...editingSlot,
        courseName: courseName.trim(),
        dayOfWeek,
        startTime,
        endTime,
        room: room.trim(),
        lecturer: lecturer.trim(),
      });
      toast.success("Đã cập nhật ca học trong thời khoá biểu.");
    } else {
      const matchedCourse = courses.find(
        (c) => c.name.toLowerCase() === courseName.trim().toLowerCase(),
      );
      onAddSlots([
        {
          id: `slot-${Date.now()}`,
          courseId: matchedCourse?.id,
          courseName: courseName.trim(),
          dayOfWeek,
          startTime,
          endTime,
          room: room.trim(),
          lecturer: lecturer.trim(),
        },
      ]);
      toast.success(`Đã thêm ca học vào ${DAY_LABELS[dayOfWeek]}.`);
    }
    setModalOpen(false);
  }

  async function handleOcrUpload(file: File) {
    setOcrLoading(true);
    try {
      const formData = new FormData();
      formData.append("image", file);
      const res = await fetch("/api/ai/ocr-timetable", {
        method: "POST",
        body: formData,
      });
      const data = (await res.json()) as {
        error?: string;
        hint?: string;
        slots?: Array<{
          course_name: string;
          day_of_week: number;
          start_time: string;
          end_time: string;
          room: string;
          lecturer: string;
        }>;
      };
      if (!res.ok) {
        throw new Error(data.hint ? `${data.error} ${data.hint}` : data.error || "OCR thất bại");
      }
      const parsed: ScheduleSlot[] = (data.slots ?? []).map((s) => ({
        id: `ocr-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
        courseName: s.course_name,
        dayOfWeek: Math.min(8, Math.max(2, Number(s.day_of_week) || 2)),
        startTime: s.start_time,
        endTime: s.end_time,
        room: s.room,
        lecturer: s.lecturer,
      }));
      if (parsed.length === 0) {
        toast.info("Không tìm thấy lịch học rõ ràng trong ảnh.");
      } else {
        onAddSlots(parsed);
        toast.success(`Đã trích xuất ${parsed.length} buổi học từ ảnh TKB!`);
      }
    } catch (err) {
      toast.error(err instanceof Error ? err.message : "Không thể gọi API OCR.");
    } finally {
      setOcrLoading(false);
    }
  }

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="font-mono text-[11px] uppercase tracking-[0.16em] text-ink-soft">
            Thời khoá biểu học kỳ · Hôm nay là {DAY_LABELS[todayDay]}
          </p>
          <h2 className="mt-1 font-serif text-3xl font-semibold text-ink">Lịch học trong tuần</h2>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          <motion.button
            whileTap={{ scale: 0.97 }}
            type="button"
            onClick={() => {
              const ics = exportScheduleIcs(slots, courses);
              downloadTextFile("studyflow-tkb-lichthi.ics", ics, "text/calendar");
              toast.success("Đã xuất TKB & Lịch thi ra tệp .ics (Google / Apple Calendar)!");
            }}
            className="inline-flex items-center gap-1.5 rounded-full border border-jade/35 bg-jade-soft px-4 py-2.5 text-sm font-semibold text-jade shadow-xs transition hover:bg-jade/15"
          >
            <Download className="h-4 w-4" />
            Xuất lịch .ics
          </motion.button>

          <motion.button
            whileTap={{ scale: 0.97 }}
            type="button"
            onClick={() => openAddModal()}
            className="inline-flex items-center gap-1.5 rounded-full border hairline bg-white/90 px-4 py-2.5 text-sm font-semibold text-ink shadow-xs transition hover:border-cinnabar/40 hover:bg-white"
          >
            <Plus className="h-4 w-4 text-cinnabar" />
            Thêm ca học
          </motion.button>

          <label className="inline-flex cursor-pointer items-center gap-2 rounded-full bg-ink px-4 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-ink/90">
            {ocrLoading ? (
              <Loader2 className="h-4 w-4 animate-spin" />
            ) : (
              <Camera className="h-4 w-4" />
            )}
            Quét ảnh TKB bằng AI
            <input
              type="file"
              accept="image/*"
              className="hidden"
              disabled={ocrLoading}
              onChange={(e) => {
                const f = e.target.files?.[0];
                if (f) void handleOcrUpload(f);
                e.currentTarget.value = "";
              }}
            />
          </label>
        </div>
      </div>

      <div className="grid gap-3.5 md:grid-cols-2 lg:grid-cols-3">
        {days.map((day, idx) => {
          const isToday = day === todayDay;
          const daySlots = slots
            .filter((s) => s.dayOfWeek === day)
            .sort((a, b) => a.startTime.localeCompare(b.startTime));

          return (
            <motion.div
              key={day}
              initial={{ opacity: 0, y: 12 }}
              animate={{ opacity: 1, y: 0 }}
              transition={{ delay: idx * 0.04, ...springTransition }}
              className={`relative overflow-hidden rounded-3xl p-4 transition ${
                isToday
                  ? "porcelain-solid border-cinnabar/45 ring-1 ring-cinnabar/20"
                  : "porcelain"
              }`}
            >
              {isToday && (
                <div className="pointer-events-none absolute inset-x-0 top-0 h-1 bg-gradient-to-r from-cinnabar via-cinnabar/70 to-transparent" />
              )}
              <div className="mb-3 flex items-center justify-between border-b hairline pb-2.5">
                <div className="flex items-center gap-2">
                  <h3 className="font-serif text-lg font-semibold text-ink">{DAY_LABELS[day]}</h3>
                  {isToday && (
                    <span className="rounded-full bg-cinnabar px-2 py-0.5 font-mono text-[10px] font-semibold uppercase tracking-wider text-white">
                      Hôm nay
                    </span>
                  )}
                </div>
                <div className="flex items-center gap-1.5">
                  <span className="font-mono text-xs text-ink-soft">{daySlots.length} ca</span>
                  <button
                    type="button"
                    onClick={() => openAddModal(day)}
                    title={`Thêm ca vào ${DAY_LABELS[day]}`}
                    className="rounded-full p-1 text-ink-soft transition hover:bg-paper-deep hover:text-ink"
                  >
                    <Plus className="h-3.5 w-3.5" />
                  </button>
                </div>
              </div>

              {daySlots.length === 0 ? (
                <div className="flex flex-col items-center py-4 text-center">
                  <img
                    src="/art/art_empty_zen.jpg"
                    alt="Ngày trống lịch thư thái"
                    className="h-20 w-28 rounded-2xl border hairline object-cover opacity-90"
                  />
                  <p className="mt-2.5 text-xs text-ink-soft">
                    {isToday ? "Hôm nay trống lịch — tuyệt vời để ôn tập!" : "Không có lịch học"}
                  </p>
                </div>
              ) : (
                <div className="space-y-2.5">
                  {daySlots.map((slot) => (
                    <motion.div
                      layout
                      key={slot.id}
                      className="group relative rounded-2xl border hairline bg-paper/75 p-3.5 transition hover:border-cinnabar/35 hover:bg-white/90"
                    >
                      <div className="flex items-start justify-between gap-2">
                        <p className="text-sm font-semibold text-ink">{slot.courseName}</p>
                        <div className="flex shrink-0 items-center gap-1 opacity-80 transition group-hover:opacity-100">
                          <button
                            type="button"
                            onClick={() => openEditModal(slot)}
                            aria-label="Sửa ca học"
                            className="rounded-lg p-1 text-ink-soft transition hover:bg-paper-deep hover:text-ink"
                          >
                            <Pencil className="h-3.5 w-3.5" />
                          </button>
                          <button
                            type="button"
                            onClick={() => {
                              onDeleteSlot(slot.id);
                              toast.success("Đã xoá ca học.");
                            }}
                            aria-label="Xoá ca học"
                            className="rounded-lg p-1 text-ink-soft transition hover:bg-cinnabar-soft hover:text-cinnabar"
                          >
                            <Trash2 className="h-3.5 w-3.5" />
                          </button>
                        </div>
                      </div>
                      <div className="mt-2 flex flex-wrap gap-x-3 gap-y-1 text-xs text-ink-soft">
                        <span className="inline-flex items-center gap-1 font-mono tabular-nums">
                          <Clock className="h-3.5 w-3.5 text-cinnabar" />
                          {slot.startTime}–{slot.endTime}
                        </span>
                        <span className="inline-flex items-center gap-1">
                          <MapPin className="h-3.5 w-3.5 text-jade" />
                          {slot.room || "Chưa cập nhật"}
                        </span>
                      </div>
                      {slot.lecturer && (
                        <p className="mt-1.5 text-xs text-ink-soft">{slot.lecturer}</p>
                      )}
                    </motion.div>
                  ))}
                </div>
              )}
            </motion.div>
          );
        })}
      </div>

      {/* Add / Edit Slot Modal */}
      <AnimatePresence>
        {modalOpen && (
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            className="fixed inset-0 z-50 flex items-center justify-center bg-[#1B2127]/35 p-4 backdrop-blur-sm"
            onClick={() => setModalOpen(false)}
          >
            <motion.form
              initial={{ opacity: 0, y: 20, scale: 0.97 }}
              animate={{ opacity: 1, y: 0, scale: 1 }}
              exit={{ opacity: 0, y: 12, scale: 0.97 }}
              transition={springTransition}
              onClick={(e) => e.stopPropagation()}
              onSubmit={handleSaveSlot}
              className="porcelain-solid w-full max-w-md space-y-4 rounded-3xl p-6"
            >
              <div className="flex items-center justify-between border-b hairline pb-3">
                <h3 className="font-serif text-xl font-semibold text-ink">
                  {editingSlot ? "Chỉnh sửa ca học" : "Thêm ca học mới"}
                </h3>
                <button
                  type="button"
                  onClick={() => setModalOpen(false)}
                  className="rounded-full p-1.5 text-ink-soft hover:bg-paper-deep"
                >
                  <X className="h-4 w-4" />
                </button>
              </div>

              <label className="block">
                <span className="mb-1 block text-xs font-medium text-ink-soft">Tên môn học</span>
                <input
                  value={courseName}
                  onChange={(e) => setCourseName(e.target.value)}
                  list="course-suggestions"
                  placeholder="vd: Quản trị tài chính"
                  className="w-full rounded-xl border hairline bg-paper/70 px-3.5 py-2.5 text-sm text-ink outline-none focus:border-cinnabar"
                />
                <datalist id="course-suggestions">
                  {courses.map((c) => (
                    <option key={c.id} value={c.name} />
                  ))}
                </datalist>
              </label>

              <div className="grid grid-cols-3 gap-2.5">
                <label className="block">
                  <span className="mb-1 block text-xs font-medium text-ink-soft">Thứ</span>
                  <select
                    value={dayOfWeek}
                    onChange={(e) => setDayOfWeek(Number(e.target.value))}
                    className="w-full rounded-xl border hairline bg-paper/70 px-3 py-2.5 text-sm text-ink outline-none focus:border-cinnabar"
                  >
                    {days.map((d) => (
                      <option key={d} value={d}>
                        {DAY_LABELS[d]}
                      </option>
                    ))}
                  </select>
                </label>
                <label className="block">
                  <span className="mb-1 block text-xs font-medium text-ink-soft">Bắt đầu</span>
                  <input
                    type="time"
                    value={startTime}
                    onChange={(e) => setStartTime(e.target.value)}
                    className="w-full rounded-xl border hairline bg-paper/70 px-3 py-2.5 font-mono text-sm text-ink outline-none focus:border-cinnabar"
                  />
                </label>
                <label className="block">
                  <span className="mb-1 block text-xs font-medium text-ink-soft">Kết thúc</span>
                  <input
                    type="time"
                    value={endTime}
                    onChange={(e) => setEndTime(e.target.value)}
                    className="w-full rounded-xl border hairline bg-paper/70 px-3 py-2.5 font-mono text-sm text-ink outline-none focus:border-cinnabar"
                  />
                </label>
              </div>

              <div className="grid grid-cols-2 gap-2.5">
                <label className="block">
                  <span className="mb-1 block text-xs font-medium text-ink-soft">Phòng học</span>
                  <input
                    value={room}
                    onChange={(e) => setRoom(e.target.value)}
                    placeholder="B2-405"
                    className="w-full rounded-xl border hairline bg-paper/70 px-3.5 py-2.5 text-sm text-ink outline-none focus:border-cinnabar"
                  />
                </label>
                <label className="block">
                  <span className="mb-1 block text-xs font-medium text-ink-soft">Giảng viên</span>
                  <input
                    value={lecturer}
                    onChange={(e) => setLecturer(e.target.value)}
                    placeholder="TS. Nguyễn Minh Khôi"
                    className="w-full rounded-xl border hairline bg-paper/70 px-3.5 py-2.5 text-sm text-ink outline-none focus:border-cinnabar"
                  />
                </label>
              </div>

              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setModalOpen(false)}
                  className="rounded-full border hairline px-4 py-2 text-xs font-semibold text-ink-soft hover:bg-paper"
                >
                  Huỷ
                </button>
                <button
                  type="submit"
                  className="rounded-full bg-ink px-5 py-2 text-xs font-semibold text-white hover:bg-ink/90"
                >
                  {editingSlot ? "Lưu thay đổi" : "Thêm vào TKB"}
                </button>
              </div>
            </motion.form>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
}

// ============================================================================
// 2. COURSES & LESSONS VIEW — Real Course CRUD + ExamDate Picker + Lesson Search/Delete
// ============================================================================
interface CoursesViewProps {
  courses: Course[];
  lessons: LessonRecord[];
  onOpenRecorder: (courseId: string) => void;
  onAddCourse: (course: Course) => void;
  onUpdateCourse: (course: Course) => void;
  onDeleteCourse: (courseId: string) => void;
  onLessonCreated: (lesson: LessonRecord) => void;
  onUpdateLesson: (lesson: LessonRecord) => void;
  onDeleteLesson: (lessonId: string) => void;
}

export function CoursesView({
  courses,
  lessons,
  onOpenRecorder,
  onAddCourse,
  onUpdateCourse,
  onDeleteCourse,
  onLessonCreated,
  onUpdateLesson,
  onDeleteLesson,
}: CoursesViewProps) {
  const [filterCourseId, setFilterCourseId] = useState<string>("all");
  const [searchQuery, setSearchQuery] = useState("");
  const [selectedLessonId, setSelectedLessonId] = useState<string>(lessons[0]?.id ?? "");
  const [copiedId, setCopiedId] = useState<string | null>(null);
  const [fusingLessonId, setFusingLessonId] = useState<string | null>(null);
  const [ingestingPdf, setIngestingPdf] = useState(false);
  const [seekSignal, setSeekSignal] = useState<{ timestamp: string; nonce: number } | null>(null);

  // Course CRUD modal state
  const [courseModalOpen, setCourseModalOpen] = useState(false);
  const [editingCourse, setEditingCourse] = useState<Course | null>(null);
  const [cCode, setCCode] = useState("");
  const [cName, setCName] = useState("");
  const [cCredits, setCCredits] = useState(3);
  const [cLecturer, setCLecturer] = useState("");
  const [cRoom, setCRoom] = useState("");
  const [cExamDate, setCExamDate] = useState("");
  const [cGrade10, setCGrade10] = useState("");
  const [cColor, setCColor] = useState(COURSE_COLOR_PALETTE[0]);

  function openAddCourseModal() {
    setEditingCourse(null);
    setCCode("");
    setCName("");
    setCCredits(3);
    setCLecturer("");
    setCRoom("");
    setCExamDate("");
    setCGrade10("");
    setCColor(COURSE_COLOR_PALETTE[courses.length % COURSE_COLOR_PALETTE.length]);
    setCourseModalOpen(true);
  }

  function openEditCourseModal(course: Course) {
    setEditingCourse(course);
    setCCode(course.code);
    setCName(course.name);
    setCCredits(course.credits);
    setCLecturer(course.lecturer);
    setCRoom(course.room);
    setCExamDate(course.examDate ?? "");
    setCGrade10(course.grade10 !== null ? String(course.grade10) : "");
    setCColor(course.color || COURSE_COLOR_PALETTE[0]);
    setCourseModalOpen(true);
  }

  function handleSaveCourse(e: React.FormEvent) {
    e.preventDefault();
    if (!cCode.trim() || !cName.trim()) {
      toast.error("Vui lòng nhập mã môn và tên môn học.");
      return;
    }
    const parsedGrade =
      cGrade10.trim() === "" ? null : Math.min(10, Math.max(0, Number(cGrade10)));
    const payload: Course = {
      id: editingCourse?.id ?? `course-${Date.now()}`,
      code: cCode.trim().toUpperCase(),
      name: cName.trim(),
      credits: Math.max(1, Math.min(12, Number(cCredits) || 3)),
      lecturer: cLecturer.trim(),
      room: cRoom.trim(),
      color: cColor,
      grade10: Number.isNaN(parsedGrade as number) ? null : parsedGrade,
      examDate: cExamDate.trim() || null,
      completed: editingCourse?.completed ?? false,
    };

    if (editingCourse) {
      onUpdateCourse(payload);
      toast.success(`Đã cập nhật môn ${payload.code} — ${payload.name}.`);
    } else {
      onAddCourse(payload);
      toast.success(`Đã thêm môn ${payload.code} — ${payload.name}.`);
    }
    setCourseModalOpen(false);
  }

  const filteredLessons = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return lessons.filter((lesson) => {
      if (filterCourseId !== "all" && lesson.courseId !== filterCourseId) return false;
      if (!q) return true;
      return (
        lesson.title.toLowerCase().includes(q) ||
        lesson.transcript.toLowerCase().includes(q) ||
        lesson.structuredNote.title.toLowerCase().includes(q) ||
        lesson.structuredNote.key_points.some((k) => k.toLowerCase().includes(q)) ||
        lesson.structuredNote.formulas_and_examples.some((f) => f.toLowerCase().includes(q))
      );
    });
  }, [lessons, filterCourseId, searchQuery]);

  const activeLesson =
    filteredLessons.find((l) => l.id === selectedLessonId) ?? filteredLessons[0] ?? null;

  function handleCopyTranscript(lesson: LessonRecord) {
    void navigator.clipboard.writeText(lesson.transcript);
    setCopiedId(lesson.id);
    toast.success("Đã sao chép bản chép lời gốc.");
    setTimeout(() => setCopiedId(null), 2000);
  }

  async function handleFuseBoardPhotoForLesson(lesson: LessonRecord, file: File) {
    const course = courses.find((c) => c.id === lesson.courseId);
    setFusingLessonId(lesson.id);
    try {
      const fd = new FormData();
      fd.append("image", file, file.name);
      fd.append("courseName", course?.name ?? "Môn học");
      fd.append("existingTranscript", lesson.transcript);
      fd.append("examFocusMarkers", JSON.stringify(lesson.examFocusMarkers));
      const res = await fetch("/api/ai/fuse-board-photo", {
        method: "POST",
        body: fd,
      });
      const data = (await res.json()) as {
        error?: string;
        hint?: string;
        structuredNote?: LessonRecord["structuredNote"];
      };
      if (!res.ok || !data.structuredNote) {
        throw new Error(data.hint ? `${data.error} ${data.hint}` : data.error || "Không thể ghép ảnh bảng.");
      }
      onUpdateLesson({
        ...lesson,
        structuredNote: data.structuredNote,
      });
      toast.success("Đã ghép công thức & nội dung từ ảnh bảng vào ghi chú!");
    } catch (err) {
      toast.error(err instanceof Error ? err.message : "Lỗi ghép ảnh bảng.");
    } finally {
      setFusingLessonId(null);
    }
  }

  async function handleIngestPdf(file: File) {
    const targetCourseId =
      filterCourseId !== "all" ? filterCourseId : courses[0]?.id || "general";
    const course = courses.find((c) => c.id === targetCourseId);
    setIngestingPdf(true);
    try {
      const fd = new FormData();
      fd.append("pdf", file, file.name);
      fd.append("courseId", targetCourseId);
      fd.append("courseName", course?.name ?? "Môn học");
      fd.append("title", file.name.replace(/\.pdf$/i, ""));

      const res = await fetch("/api/ai/ingest-pdf", {
        method: "POST",
        body: fd,
      });
      const data = (await res.json()) as {
        error?: string;
        hint?: string;
        lessonId?: string;
        structuredNote?: LessonRecord["structuredNote"];
        summaryText?: string;
      };
      if (!res.ok || !data.structuredNote) {
        throw new Error(data.hint ? `${data.error} ${data.hint}` : data.error || "Không thể đọc tệp PDF.");
      }
      const newLesson: LessonRecord = {
        id: data.lessonId || `lesson-pdf-${Date.now()}`,
        courseId: targetCourseId,
        title: data.structuredNote.title || file.name.replace(/\.pdf$/i, ""),
        recordedAt: new Date().toISOString(),
        durationSec: 0,
        modeUsed: "vocab",
        transcript: data.summaryText || "",
        examFocusMarkers: [],
        structuredNote: data.structuredNote,
      };
      onLessonCreated(newLesson);
      setSelectedLessonId(newLesson.id);
      toast.success(`Đã trích xuất ghi chú từ PDF "${file.name}" bằng Gemini!`);
    } catch (err) {
      toast.error(err instanceof Error ? err.message : "Lỗi xử lý PDF.");
    } finally {
      setIngestingPdf(false);
    }
  }

  return (
    <div className="space-y-6">
      {/* Course Deck Section */}
      <section className="space-y-3.5">
        <div className="flex flex-wrap items-end justify-between gap-3">
          <div>
            <p className="font-mono text-[11px] uppercase tracking-[0.16em] text-ink-soft">
              Danh mục môn học & Ngày thi thực tế
            </p>
            <h2 className="mt-0.5 font-serif text-3xl font-semibold text-ink">
              Học phần của bạn ({courses.length})
            </h2>
          </div>
          <motion.button
            whileTap={{ scale: 0.97 }}
            type="button"
            onClick={openAddCourseModal}
            className="inline-flex items-center gap-1.5 rounded-full bg-ink px-4 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-ink/90"
          >
            <Plus className="h-4 w-4" />
            Thêm môn học
          </motion.button>
        </div>

        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          {courses.map((course, idx) => {
            const left = daysUntil(course.examDate);
            const lessonCount = lessons.filter((l) => l.courseId === course.id).length;
            const isSelected = filterCourseId === course.id;
            const lower = `${course.code} ${course.name}`.toLowerCase();
            const coverSrc =
              lower.includes("fin") || lower.includes("tài chính") || lower.includes("kinh tế") || lower.includes("eco")
                ? "/art/art_course_finance.jpg"
                : lower.includes("des") || lower.includes("ux") || lower.includes("thiết kế") || lower.includes("anh")
                  ? "/art/art_course_design.jpg"
                  : "/art/art_course_tech.jpg";

            return (
              <motion.div
                key={course.id}
                initial={{ opacity: 0, y: 12 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{ delay: idx * 0.035, ...springTransition }}
                onClick={() =>
                  setFilterCourseId((prev) => (prev === course.id ? "all" : course.id))
                }
                className={`group relative cursor-pointer overflow-hidden rounded-3xl transition ${
                  isSelected
                    ? "porcelain-solid border-cinnabar/50 ring-1 ring-cinnabar/20"
                    : "porcelain hover:border-ink/20"
                }`}
              >
                <div className="relative h-24 w-full overflow-hidden border-b hairline">
                  <img
                    src={coverSrc}
                    alt={course.name}
                    className="h-full w-full object-cover transition duration-500 group-hover:scale-105"
                  />
                  <div className="absolute inset-0 bg-gradient-to-t from-black/55 via-black/10 to-transparent" />
                  <div className="absolute bottom-2.5 left-3.5 flex items-center gap-2">
                    <span
                      className="rounded-md px-2 py-0.5 font-mono text-[11px] font-semibold text-white shadow-xs"
                      style={{ backgroundColor: course.color || "#C2412D" }}
                    >
                      {course.code}
                    </span>
                    <span className="rounded-md bg-black/45 px-2 py-0.5 font-mono text-[10px] font-medium text-white backdrop-blur-xs">
                      {course.credits} TC
                    </span>
                  </div>
                </div>
                <div className="p-4">
                  <div className="flex items-start justify-between gap-2">
                    <h3 className="font-serif text-lg font-semibold leading-snug text-ink">
                      {course.name}
                    </h3>
                    <div
                      className="flex shrink-0 items-center gap-1"
                      onClick={(e) => e.stopPropagation()}
                    >
                      <button
                        type="button"
                        onClick={() => onOpenRecorder(course.id)}
                        title="Ghi âm môn này"
                        className="rounded-lg p-1.5 text-cinnabar transition hover:bg-cinnabar-soft"
                      >
                        <Mic className="h-3.5 w-3.5" />
                      </button>
                      <button
                        type="button"
                        onClick={() => openEditCourseModal(course)}
                        title="Chỉnh sửa môn"
                        className="rounded-lg p-1.5 text-ink-soft transition hover:bg-paper-deep hover:text-ink"
                      >
                        <Pencil className="h-3.5 w-3.5" />
                      </button>
                      <button
                        type="button"
                        onClick={() => {
                          onDeleteCourse(course.id);
                          if (filterCourseId === course.id) setFilterCourseId("all");
                          toast.success(`Đã xoá môn ${course.code}.`);
                        }}
                        title="Xoá môn"
                        className="rounded-lg p-1.5 text-ink-soft transition hover:bg-cinnabar-soft hover:text-cinnabar"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  </div>
                  <p className="mt-1 text-xs text-ink-soft">
                    {course.lecturer || "Chưa cập nhật GV"}
                    {course.room ? ` · ${course.room}` : ""}
                  </p>

                  <div className="mt-3 flex flex-wrap items-center justify-between gap-2 border-t hairline pt-2.5 text-xs">
                    {course.examDate ? (
                      <span
                        className={`inline-flex items-center gap-1 font-mono text-[11px] font-medium ${
                          left !== null && left >= 0 && left <= 7
                            ? "text-cinnabar"
                            : "text-jade"
                        }`}
                      >
                        <Calendar className="h-3 w-3" />
                        {left === null
                          ? course.examDate
                          : left < 0
                            ? `Đã thi (${course.examDate})`
                            : left === 0
                              ? "Thi hôm nay!"
                              : `Còn ${left} ngày (${course.examDate})`}
                      </span>
                    ) : (
                      <span className="font-mono text-[11px] text-ink-soft">Chưa có ngày thi</span>
                    )}
                    <span className="font-mono text-[11px] text-ink-soft">
                      {lessonCount} buổi ghi chú
                    </span>
                  </div>
                </div>
              </motion.div>
            );
          })}
        </div>
      </section>

      {/* Lesson Vault Section */}
      <section className="grid gap-5 lg:grid-cols-12">
        {/* Left: Search + Lesson List */}
        <div className="space-y-3 lg:col-span-5">
          <div className="flex items-center justify-between gap-2">
            <div>
              <p className="font-mono text-[11px] uppercase tracking-[0.16em] text-ink-soft">
                Kho ghi âm & Ghi chú AI
              </p>
              <h3 className="mt-0.5 font-serif text-2xl font-semibold text-ink">
                Buổi học ({filteredLessons.length})
              </h3>
            </div>
            <div className="flex flex-wrap items-center gap-1.5">
              <label className="inline-flex cursor-pointer items-center gap-1.5 rounded-full border border-jade/35 bg-jade-soft px-3 py-2 text-xs font-semibold text-jade transition hover:bg-jade/15">
                {ingestingPdf ? (
                  <Loader2 className="h-3.5 w-3.5 animate-spin" />
                ) : (
                  <FileText className="h-3.5 w-3.5" />
                )}
                Nhập Slide PDF
                <input
                  type="file"
                  accept="application/pdf,.pdf"
                  className="hidden"
                  disabled={ingestingPdf}
                  onChange={(e) => {
                    const f = e.target.files?.[0];
                    if (f) void handleIngestPdf(f);
                    e.currentTarget.value = "";
                  }}
                />
              </label>
              <button
                type="button"
                onClick={() =>
                  onOpenRecorder(
                    filterCourseId !== "all" ? filterCourseId : courses[0]?.id || "general",
                  )
                }
                className="inline-flex items-center gap-1.5 rounded-full bg-cinnabar px-3.5 py-2 text-xs font-semibold text-white transition hover:brightness-110"
              >
                <Mic className="h-3.5 w-3.5" />
                Ghi buổi mới
              </button>
            </div>
          </div>

          {/* Search & course filter bar */}
          <div className="flex gap-2">
            <div className="relative flex-1">
              <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-ink-soft" />
              <input
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Tìm tiêu đề, công thức, transcript..."
                className="w-full rounded-xl border hairline bg-white/85 py-2 pl-9 pr-3 text-sm text-ink outline-none focus:border-cinnabar"
              />
            </div>
            {filterCourseId !== "all" && (
              <button
                type="button"
                onClick={() => setFilterCourseId("all")}
                className="inline-flex items-center gap-1 rounded-xl border border-cinnabar/35 bg-cinnabar-soft px-3 py-2 text-xs font-semibold text-cinnabar"
              >
                Tất cả môn
                <X className="h-3 w-3" />
              </button>
            )}
          </div>

          <div className="space-y-2.5">
            {filteredLessons.length === 0 ? (
              <div className="porcelain rounded-2xl p-6 text-center text-xs text-ink-soft">
                Không tìm thấy buổi học nào khớp bộ lọc.
              </div>
            ) : (
              filteredLessons.map((lesson) => {
                const course = courses.find((c) => c.id === lesson.courseId);
                const active = activeLesson?.id === lesson.id;
                return (
                  <motion.div
                    layout
                    key={lesson.id}
                    onClick={() => setSelectedLessonId(lesson.id)}
                    className={`group cursor-pointer rounded-2xl border p-4 text-left transition ${
                      active
                        ? "porcelain-solid border-cinnabar/45"
                        : "porcelain hover:border-ink/20"
                    }`}
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="font-mono text-[11px] uppercase tracking-wider text-cinnabar">
                        {course?.code ?? "AI"} ·{" "}
                        {lesson.modeUsed === "speakers" ? "Người nói" : "Thuật ngữ"}
                      </span>
                      <div className="flex items-center gap-2">
                        <span className="font-mono text-[11px] text-ink-soft">
                          {lesson.examFocusMarkers.length} mốc thi
                        </span>
                        <button
                          type="button"
                          onClick={(e) => {
                            e.stopPropagation();
                            onDeleteLesson(lesson.id);
                            toast.success("Đã xoá buổi học.");
                          }}
                          aria-label="Xoá buổi học"
                          className="rounded-lg p-1 text-ink-soft opacity-70 transition hover:bg-cinnabar-soft hover:text-cinnabar hover:opacity-100"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                        </button>
                      </div>
                    </div>
                    <p className="mt-1.5 text-sm font-semibold text-ink">{lesson.title}</p>
                    <p className="mt-1 line-clamp-2 text-xs text-ink-soft">
                      {lesson.structuredNote.key_points[0] || lesson.transcript}
                    </p>
                  </motion.div>
                );
              })
            )}
          </div>
        </div>

        {/* Right: Active Structured Note Viewer */}
        <div className="lg:col-span-7">
          {activeLesson ? (
            <motion.div
              key={activeLesson.id}
              initial={{ opacity: 0, y: 8 }}
              animate={{ opacity: 1, y: 0 }}
              transition={springTransition}
              className="porcelain rounded-3xl p-6"
            >
              <div className="flex flex-wrap items-start justify-between gap-3 border-b hairline pb-4">
                <div>
                  <p className="font-mono text-[11px] uppercase tracking-[0.16em] text-jade">
                    Ghi chú cấu trúc bởi Gemini
                  </p>
                  <h3 className="mt-1 font-serif text-2xl font-semibold text-ink">
                    {activeLesson.structuredNote.title}
                  </h3>
                </div>
                <div className="flex flex-wrap items-center gap-2">
                  <label className="inline-flex cursor-pointer items-center gap-1.5 rounded-full border border-jade/35 bg-jade-soft px-3 py-1.5 text-xs font-semibold text-jade transition hover:bg-jade/15">
                    {fusingLessonId === activeLesson.id ? (
                      <Loader2 className="h-3.5 w-3.5 animate-spin" />
                    ) : (
                      <ImagePlus className="h-3.5 w-3.5" />
                    )}
                    Ghép ảnh bảng
                    <input
                      type="file"
                      accept="image/*"
                      className="hidden"
                      disabled={fusingLessonId !== null}
                      onChange={(e) => {
                        const f = e.target.files?.[0];
                        if (f) void handleFuseBoardPhotoForLesson(activeLesson, f);
                        e.currentTarget.value = "";
                      }}
                    />
                  </label>
                  <button
                    type="button"
                    onClick={() => handleCopyTranscript(activeLesson)}
                    className="inline-flex items-center gap-1.5 rounded-full border hairline bg-white px-3 py-1.5 text-xs font-semibold text-ink-soft transition hover:text-ink"
                  >
                    {copiedId === activeLesson.id ? (
                      <Check className="h-3.5 w-3.5 text-jade" />
                    ) : (
                      <Copy className="h-3.5 w-3.5" />
                    )}
                    {copiedId === activeLesson.id ? "Đã chép" : "Chép transcript"}
                  </button>
                </div>
              </div>

              {activeLesson.examFocusMarkers.length > 0 && (
                <div className="mt-3.5 flex flex-wrap gap-1.5">
                  {activeLesson.examFocusMarkers.map((m) => (
                    <span
                      key={m}
                      className="inline-flex items-center gap-1 rounded-full bg-cinnabar-soft px-2.5 py-1 font-mono text-[11px] font-medium text-cinnabar"
                    >
                      <Flag className="h-3 w-3" />
                      Trọng tâm {m}
                    </span>
                  ))}
                </div>
              )}

              <div className="mt-5 grid gap-4 sm:grid-cols-2">
                <NoteSection
                  icon={<Lightbulb className="h-4 w-4 text-jade" />}
                  title="Ý chính"
                  items={activeLesson.structuredNote.key_points}
                />
                <NoteSection
                  icon={<BookMarked className="h-4 w-4 text-slate-accent" />}
                  title="Công thức & Ví dụ"
                  items={activeLesson.structuredNote.formulas_and_examples}
                  mono
                />
                <NoteSection
                  icon={<Bell className="h-4 w-4 text-cinnabar" />}
                  title="Dặn dò giảng viên"
                  items={activeLesson.structuredNote.lecturer_reminders}
                />
                <NoteSection
                  icon={<CheckSquare className="h-4 w-4 text-ink-soft" />}
                  title="Bài tập & Hạn nộp"
                  items={activeLesson.structuredNote.assignments}
                />
              </div>

              {activeLesson.structuredNote.exam_focus_clips.length > 0 && (
                <div className="mt-5 rounded-2xl border border-cinnabar/20 bg-cinnabar-soft/50 p-4">
                  <p className="mb-2.5 text-xs font-semibold uppercase tracking-wider text-cinnabar">
                    Trích đoạn gắn mốc Trọng tâm thi (chạm mốc giờ để nhảy audio)
                  </p>
                  <div className="space-y-2">
                    {activeLesson.structuredNote.exam_focus_clips.map((clip, i) => (
                      <div key={i} className="flex items-start gap-2.5 text-sm">
                        <button
                          type="button"
                          onClick={() =>
                            setSeekSignal({ timestamp: clip.timestamp, nonce: Date.now() })
                          }
                          className="shrink-0 rounded-md bg-white px-2 py-0.5 font-mono text-[11px] font-semibold text-cinnabar transition hover:bg-cinnabar hover:text-white"
                        >
                          {clip.timestamp}
                        </button>
                        <span className="text-ink">{clip.summary}</span>
                      </div>
                    ))}
                  </div>
                </div>
              )}

              <TranscriptStudio
                lesson={activeLesson}
                courseName={
                  courses.find((c) => c.id === activeLesson.courseId)?.name ?? "Môn học"
                }
                onUpdateLesson={onUpdateLesson}
                externalSeekSignal={seekSignal}
              />
            </motion.div>
          ) : (
            <div className="porcelain rounded-3xl p-10 text-center text-sm text-ink-soft">
              Chưa có buổi học nào. Hãy bấm “Ghi buổi mới” để bắt đầu.
            </div>
          )}
        </div>
      </section>

      {/* Feature 1: AI Socratic Course Tutor */}
      <CourseTutorPanel
        course={
          filterCourseId !== "all"
            ? courses.find((c) => c.id === filterCourseId)
            : courses.find((c) => c.id === activeLesson?.courseId) ?? courses[0]
        }
        lessons={lessons}
      />

      {/* Course Add / Edit Modal */}
      <AnimatePresence>
        {courseModalOpen && (
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            className="fixed inset-0 z-50 flex items-center justify-center bg-[#1B2127]/35 p-4 backdrop-blur-sm"
            onClick={() => setCourseModalOpen(false)}
          >
            <motion.form
              initial={{ opacity: 0, y: 20, scale: 0.97 }}
              animate={{ opacity: 1, y: 0, scale: 1 }}
              exit={{ opacity: 0, y: 12, scale: 0.97 }}
              transition={springTransition}
              onClick={(e) => e.stopPropagation()}
              onSubmit={handleSaveCourse}
              className="porcelain-solid w-full max-w-lg space-y-4 rounded-3xl p-6"
            >
              <div className="flex items-center justify-between border-b hairline pb-3">
                <h3 className="font-serif text-xl font-semibold text-ink">
                  {editingCourse ? "Chỉnh sửa học phần" : "Thêm học phần mới"}
                </h3>
                <button
                  type="button"
                  onClick={() => setCourseModalOpen(false)}
                  className="rounded-full p-1.5 text-ink-soft hover:bg-paper-deep"
                >
                  <X className="h-4 w-4" />
                </button>
              </div>

              <div className="grid grid-cols-3 gap-2.5">
                <label className="block">
                  <span className="mb-1 block text-xs font-medium text-ink-soft">Mã môn</span>
                  <input
                    value={cCode}
                    onChange={(e) => setCCode(e.target.value)}
                    placeholder="FIN301"
                    className="w-full rounded-xl border hairline bg-paper/70 px-3 py-2.5 font-mono text-sm uppercase text-ink outline-none focus:border-cinnabar"
                  />
                </label>
                <label className="col-span-2 block">
                  <span className="mb-1 block text-xs font-medium text-ink-soft">Tên môn học</span>
                  <input
                    value={cName}
                    onChange={(e) => setCName(e.target.value)}
                    placeholder="Quản trị tài chính"
                    className="w-full rounded-xl border hairline bg-paper/70 px-3.5 py-2.5 text-sm text-ink outline-none focus:border-cinnabar"
                  />
                </label>
              </div>

              <div className="grid grid-cols-3 gap-2.5">
                <label className="block">
                  <span className="mb-1 block text-xs font-medium text-ink-soft">Số tín chỉ</span>
                  <input
                    type="number"
                    min={1}
                    max={12}
                    value={cCredits}
                    onChange={(e) => setCCredits(Number(e.target.value))}
                    className="w-full rounded-xl border hairline bg-paper/70 px-3 py-2.5 font-mono text-sm text-ink outline-none focus:border-cinnabar"
                  />
                </label>
                <label className="block">
                  <span className="mb-1 block text-xs font-medium text-ink-soft">
                    Điểm hệ 10 (tuỳ chọn)
                  </span>
                  <input
                    type="number"
                    step="0.1"
                    min={0}
                    max={10}
                    value={cGrade10}
                    onChange={(e) => setCGrade10(e.target.value)}
                    placeholder="8.5"
                    className="w-full rounded-xl border hairline bg-paper/70 px-3 py-2.5 font-mono text-sm text-ink outline-none focus:border-cinnabar"
                  />
                </label>
                <label className="block">
                  <span className="mb-1 block text-xs font-medium text-ink-soft">Ngày thi</span>
                  <input
                    type="date"
                    value={cExamDate}
                    onChange={(e) => setCExamDate(e.target.value)}
                    className="w-full rounded-xl border hairline bg-paper/70 px-2.5 py-2.5 font-mono text-xs text-ink outline-none focus:border-cinnabar"
                  />
                </label>
              </div>

              <div className="grid grid-cols-2 gap-2.5">
                <label className="block">
                  <span className="mb-1 block text-xs font-medium text-ink-soft">Giảng viên</span>
                  <input
                    value={cLecturer}
                    onChange={(e) => setCLecturer(e.target.value)}
                    placeholder="TS. Nguyễn Minh Khôi"
                    className="w-full rounded-xl border hairline bg-paper/70 px-3.5 py-2.5 text-sm text-ink outline-none focus:border-cinnabar"
                  />
                </label>
                <label className="block">
                  <span className="mb-1 block text-xs font-medium text-ink-soft">Phòng học</span>
                  <input
                    value={cRoom}
                    onChange={(e) => setCRoom(e.target.value)}
                    placeholder="B2-405"
                    className="w-full rounded-xl border hairline bg-paper/70 px-3.5 py-2.5 text-sm text-ink outline-none focus:border-cinnabar"
                  />
                </label>
              </div>

              <div>
                <span className="mb-1.5 block text-xs font-medium text-ink-soft">
                  Sắc mực đại diện
                </span>
                <div className="flex items-center gap-2">
                  {COURSE_COLOR_PALETTE.map((swatch) => (
                    <button
                      key={swatch}
                      type="button"
                      onClick={() => setCColor(swatch)}
                      className={`h-7 w-7 rounded-full transition ${
                        cColor === swatch ? "scale-110 ring-2 ring-ink ring-offset-2" : "opacity-80"
                      }`}
                      style={{ backgroundColor: swatch }}
                      aria-label={`Chọn màu ${swatch}`}
                    />
                  ))}
                </div>
              </div>

              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setCourseModalOpen(false)}
                  className="rounded-full border hairline px-4 py-2 text-xs font-semibold text-ink-soft hover:bg-paper"
                >
                  Huỷ
                </button>
                <button
                  type="submit"
                  className="rounded-full bg-ink px-5 py-2 text-xs font-semibold text-white hover:bg-ink/90"
                >
                  {editingCourse ? "Lưu môn học" : "Tạo môn học"}
                </button>
              </div>
            </motion.form>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
}

function NoteSection({
  icon,
  title,
  items,
  mono,
}: {
  icon: React.ReactNode;
  title: string;
  items: string[];
  mono?: boolean;
}) {
  return (
    <div className="rounded-2xl border hairline bg-paper/60 p-4">
      <div className="mb-2 flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-ink-soft">
        {icon}
        {title}
      </div>
      {items.length === 0 ? (
        <p className="text-xs text-ink-soft">Chưa có mục nào.</p>
      ) : (
        <ul
          className={`space-y-1.5 text-sm leading-relaxed text-ink ${mono ? "font-mono text-xs" : ""}`}
        >
          {items.map((item, idx) => (
            <li key={idx} className="flex gap-2">
              <span className="mt-1.5 h-1.5 w-1.5 shrink-0 rounded-full bg-ink/30" />
              <span>{item}</span>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}

// ============================================================================
// 3. REVIEW VIEW — 3D Perspective Flashcards + Real 1-3-7 SRS + Interactive Quiz + Must-Know Concepts
// ============================================================================
interface ReviewViewProps {
  courses: Course[];
  lessons: LessonRecord[];
  examPack: ExamPack;
  lastQuizScore: number;
  lastQuizTotal: number;
  onUpdateExamPack: (pack: ExamPack) => void;
  onRateFlashcard: (cardIndex: number, intervalDays: 1 | 3 | 7) => void;
  onResetFlashcardSchedule: () => void;
  onQuizFinished: (score: number, total: number) => void;
}

export function ReviewView({
  courses,
  lessons,
  examPack,
  lastQuizScore,
  lastQuizTotal,
  onUpdateExamPack,
  onRateFlashcard,
  onResetFlashcardSchedule,
  onQuizFinished,
}: ReviewViewProps) {
  const [courseId, setCourseId] = useState(examPack.courseId || courses[0]?.id || "fin-301");
  const [hint, setHint] = useState("");
  const [loading, setLoading] = useState(false);
  const [reviewMode, setReviewMode] = useState<"flashcards" | "quiz" | "concepts">("flashcards");

  // Flashcard state
  const [dueOnly, setDueOnly] = useState(false);
  const [cardCursor, setCardCursor] = useState(0);
  const [flipped, setFlipped] = useState(false);

  // Interactive Quiz state
  const [quizIndex, setQuizIndex] = useState(0);
  const [draftAnswer, setDraftAnswer] = useState("");
  const [showHint, setShowHint] = useState(false);
  const [showAnswer, setShowAnswer] = useState(false);
  const [quizResults, setQuizResults] = useState<Record<number, "correct" | "wrong">>({});
  const [quizAnswers, setQuizAnswers] = useState<Record<number, string>>({});
  const [remediatingIdx, setRemediationIdx] = useState<number | null>(null);
  const [quizFinished, setQuizFinished] = useState(false);

  const indexedCards = useMemo(
    () => examPack.flashcards.map((card, originalIndex) => ({ card, originalIndex })),
    [examPack.flashcards],
  );
  const dueCount = useMemo(
    () => indexedCards.filter(({ card }) => isFlashcardDue(card.nextReviewAt)).length,
    [indexedCards],
  );
  const visibleCards = useMemo(
    () =>
      dueOnly
        ? indexedCards.filter(({ card }) => isFlashcardDue(card.nextReviewAt))
        : indexedCards,
    [indexedCards, dueOnly],
  );

  const safeCardEntry =
    visibleCards.length > 0 ? visibleCards[cardCursor % visibleCards.length] : null;

  const questions = examPack.practice_questions;
  const currentQuestion = questions[quizIndex] ?? null;
  const correctCount = Object.values(quizResults).filter((r) => r === "correct").length;
  const answeredCount = Object.keys(quizResults).length;

  async function handleGeneratePack() {
    const course = courses.find((c) => c.id === courseId);
    const relatedLessons = lessons.filter((l) => l.courseId === courseId);
    const notesSummary = relatedLessons
      .map((l) => `${l.title}:\n- ${l.structuredNote.key_points.join("\n- ")}\n${l.transcript}`)
      .join("\n\n");

    if (!notesSummary.trim()) {
      toast.error("Môn này chưa có ghi chú bài giảng để đóng gói đề cương.");
      return;
    }

    setLoading(true);
    try {
      const res = await fetch("/api/ai/generate-exam-pack", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          courseName: course?.name || "Môn học",
          notesSummary,
          lecturerHint: hint,
        }),
      });
      const data = (await res.json()) as {
        error?: string;
        hint?: string;
        examPack: ExamPack;
      };
      if (!res.ok) {
        throw new Error(data.hint ? `${data.error} ${data.hint}` : data.error || "Lỗi tạo đề cương");
      }
      onUpdateExamPack({
        ...data.examPack,
        courseId,
        flashcards: (data.examPack.flashcards ?? []).map((f) => ({
          ...f,
          nextReviewAt: null,
          intervalDays: 0,
          reviewCount: 0,
        })),
      });
      setCardCursor(0);
      setFlipped(false);
      resetQuiz();
      toast.success("Đã tạo Bộ ôn thi có trích dẫn nguồn!");
    } catch (err) {
      toast.error(err instanceof Error ? err.message : "Không thể tạo đề cương ôn thi.");
    } finally {
      setLoading(false);
    }
  }

  function handleRate(days: 1 | 3 | 7) {
    if (!safeCardEntry) return;
    onRateFlashcard(safeCardEntry.originalIndex, days);
    toast.success(`Đã lên lịch ôn lại thẻ sau ${days} ngày (lưu & đồng bộ).`);
    setFlipped(false);
    if (dueOnly) {
      // Rating removes the current card from `visibleCards`, so keep cursor clamped instead of skipping the next card
      setCardCursor((c) => {
        const remaining = Math.max(0, visibleCards.length - 1);
        return remaining === 0 ? 0 : c % remaining;
      });
    } else if (visibleCards.length > 1) {
      setCardCursor((c) => (c + 1) % visibleCards.length);
    }
  }

  function handleGradeQuiz(result: "correct" | "wrong") {
    const nextResults = { ...quizResults, [quizIndex]: result };
    setQuizResults(nextResults);
    setQuizAnswers((prev) => ({ ...prev, [quizIndex]: draftAnswer }));
    if (quizIndex + 1 >= questions.length) {
      const finalScore = Object.values(nextResults).filter((r) => r === "correct").length;
      onQuizFinished(finalScore, questions.length);
      setQuizFinished(true);
    } else {
      setQuizIndex((i) => i + 1);
      setDraftAnswer("");
      setShowHint(false);
      setShowAnswer(false);
    }
  }

  async function handleRemediateMistake(qIdx: number) {
    const q = questions[qIdx];
    if (!q) return;
    const course = courses.find((c) => c.id === courseId);
    setRemediationIdx(qIdx);
    try {
      const res = await fetch("/api/ai/remediate-mistake", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          courseName: course?.name || examPack.title,
          question: q.question,
          correctAnswer: q.answer,
          studentAnswer: quizAnswers[qIdx] || draftAnswer || undefined,
        }),
      });
      const data = (await res.json()) as {
        error?: string;
        hint?: string;
        flashcards?: Array<{ front: string; back: string; citation: string }>;
      };
      if (!res.ok) {
        throw new Error(data.hint ? `${data.error} ${data.hint}` : data.error || "Không thể tạo flashcard chữa lỗi");
      }
      const newCards = (data.flashcards ?? []).map((f) => ({
        front: f.front,
        back: f.back,
        citation: f.citation || "[Chữa lỗi Quiz]",
        nextReviewAt: null,
        intervalDays: 0,
        reviewCount: 0,
      }));
      if (newCards.length === 0) {
        toast.info("AI chưa trả về flashcard chữa lỗi nào.");
        return;
      }
      onUpdateExamPack({
        ...examPack,
        flashcards: [...newCards, ...examPack.flashcards],
      });
      setCardCursor(0);
      setFlipped(false);
      toast.success(`Đã thêm ${newCards.length} flashcard chữa lỗi vào đầu danh sách cần ôn hôm nay!`);
    } catch (err) {
      toast.error(err instanceof Error ? err.message : "Lỗi tạo flashcard chữa lỗi.");
    } finally {
      setRemediationIdx(null);
    }
  }

  function resetQuiz() {
    setQuizIndex(0);
    setDraftAnswer("");
    setShowHint(false);
    setShowAnswer(false);
    setQuizResults({});
    setQuizAnswers({});
    setQuizFinished(false);
  }

  return (
    <div className="space-y-6">
      {/* Generator Card */}
      <div className="porcelain rounded-3xl p-6">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-center gap-4">
            <img
              src="/art/art_flashcard_brain.jpg"
              alt="Ôn tập chủ động Flashcard SRS"
              className="hidden h-20 w-24 shrink-0 rounded-2xl border hairline object-cover shadow-xs sm:block"
            />
            <div>
              <p className="font-mono text-[11px] uppercase tracking-[0.16em] text-cinnabar">
                Đóng gói ôn thi có trích dẫn · Spaced Repetition 1–3–7
              </p>
              <h2 className="mt-1 font-serif text-2xl font-semibold text-ink">{examPack.title}</h2>
              <p className="mt-1 max-w-2xl text-sm text-ink-soft">{examPack.overview}</p>
            </div>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            {lastQuizTotal > 0 && (
              <span className="rounded-full border hairline bg-white/85 px-3 py-1 font-mono text-xs font-semibold text-ink">
                Quiz gần nhất: {lastQuizScore}/{lastQuizTotal}
              </span>
            )}
            <span
              className={`rounded-full px-3 py-1 font-mono text-xs font-semibold ${
                dueCount > 0 ? "bg-cinnabar-soft text-cinnabar" : "bg-jade-soft text-jade"
              }`}
            >
              {dueCount > 0 ? `${dueCount} thẻ cần ôn hôm nay` : "Đã hoàn thành ôn hôm nay!"}
            </span>
          </div>
        </div>

        <div className="mt-5 grid gap-3 sm:grid-cols-12">
          <select
            value={courseId}
            onChange={(e) => setCourseId(e.target.value)}
            className="rounded-xl border hairline bg-paper/70 px-3.5 py-2.5 text-sm font-medium text-ink outline-none sm:col-span-4"
          >
            {courses.map((c) => (
              <option key={c.id} value={c.id}>
                {c.code} — {c.name}
              </option>
            ))}
          </select>
          <input
            value={hint}
            onChange={(e) => setHint(e.target.value)}
            placeholder="Dặn dò của giảng viên (vd: tập trung chương 6, không thi phần X)..."
            className="rounded-xl border hairline bg-paper/70 px-3.5 py-2.5 text-sm text-ink outline-none sm:col-span-5"
          />
          <button
            type="button"
            disabled={loading}
            onClick={handleGeneratePack}
            className="inline-flex items-center justify-center gap-2 rounded-xl bg-ink px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-ink/90 disabled:opacity-50 sm:col-span-3"
          >
            {loading ? (
              <Loader2 className="h-4 w-4 animate-spin" />
            ) : (
              <Sparkles className="h-4 w-4" />
            )}
            Tạo bộ ôn thi AI
          </button>
        </div>

        {/* Feature 5: One-Tap Class Study Pack Sharing */}
        <div className="mt-4">
          <ClassShareBar
            courseName={courses.find((c) => c.id === courseId)?.name || examPack.title}
            examPack={examPack}
            onImportPack={(importedPack) => {
              onUpdateExamPack({
                ...importedPack,
                flashcards: (importedPack.flashcards ?? []).map((f, idx) => ({
                  ...f,
                  id: f.id ?? `shared-${Date.now()}-${idx}`,
                  nextReviewAt: null,
                  intervalDays: 0,
                  reviewCount: 0,
                })),
              });
              setCardCursor(0);
              setFlipped(false);
              resetQuiz();
            }}
          />
        </div>

        {/* Sub-mode pills */}
        <div className="mt-5 flex flex-wrap items-center gap-2 border-t hairline pt-4">
          {[
            {
              id: "flashcards" as const,
              label: `Flashcard 3D (${examPack.flashcards.length})`,
              icon: Layers,
            },
            {
              id: "quiz" as const,
              label: `Tự kiểm tra Quiz (${questions.length})`,
              icon: Trophy,
            },
            {
              id: "concepts" as const,
              label: `Kiến thức cốt lõi (${examPack.must_know_concepts.length})`,
              icon: GraduationCap,
            },
          ].map(({ id, label, icon: Icon }) => {
            const active = reviewMode === id;
            return (
              <button
                key={id}
                type="button"
                onClick={() => setReviewMode(id)}
                className={`relative inline-flex items-center gap-1.5 rounded-full px-4 py-2 text-xs font-semibold transition ${
                  active ? "text-white" : "border hairline bg-white/80 text-ink-soft hover:text-ink"
                }`}
              >
                {active && (
                  <motion.span
                    layoutId="reviewModePill"
                    transition={springTransition}
                    className="absolute inset-0 -z-10 rounded-full bg-ink"
                  />
                )}
                <Icon className="h-3.5 w-3.5" />
                {label}
              </button>
            );
          })}
        </div>
      </div>

      {/* MODE 1: 3D FLASHCARDS + SPACED REPETITION */}
      {reviewMode === "flashcards" && (
        <div className="grid gap-5 lg:grid-cols-12">
          <div className="lg:col-span-7">
            <div className="mb-3 flex items-center justify-between">
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() => {
                    setDueOnly(false);
                    setCardCursor(0);
                    setFlipped(false);
                  }}
                  className={`rounded-full px-3 py-1 text-xs font-semibold transition ${
                    !dueOnly ? "bg-ink text-white" : "border hairline bg-white text-ink-soft"
                  }`}
                >
                  Tất cả ({indexedCards.length})
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setDueOnly(true);
                    setCardCursor(0);
                    setFlipped(false);
                  }}
                  className={`rounded-full px-3 py-1 text-xs font-semibold transition ${
                    dueOnly ? "bg-cinnabar text-white" : "border hairline bg-white text-ink-soft"
                  }`}
                >
                  Đến hạn ({dueCount})
                </button>
                <button
                  type="button"
                  onClick={() => {
                    onResetFlashcardSchedule();
                    setCardCursor(0);
                    setFlipped(false);
                    toast.success("Đã đặt lại toàn bộ thẻ về trạng thái cần ôn ngay.");
                  }}
                  className="inline-flex items-center gap-1 rounded-full border hairline bg-white px-3 py-1 text-xs font-semibold text-ink-soft transition hover:border-jade/40 hover:text-jade"
                >
                  <RefreshCcw className="h-3 w-3" />
                  Ôn sớm lại
                </button>
                <button
                  type="button"
                  onClick={() => {
                    const csv = exportFlashcardsAnkiCsv(examPack);
                    const file = `${slugifyFilename(examPack.title)}-anki.csv`;
                    downloadTextFile(file, csv, "text/csv");
                    toast.success(`Đã xuất ${examPack.flashcards.length} thẻ sang Anki (${file})!`);
                  }}
                  className="inline-flex items-center gap-1 rounded-full border hairline bg-white px-3 py-1 text-xs font-semibold text-ink-soft transition hover:border-cinnabar/40 hover:text-cinnabar"
                >
                  <Download className="h-3 w-3" />
                  Anki (.csv)
                </button>
              </div>
              {safeCardEntry && (
                <span className="font-mono text-xs text-ink-soft tabular-nums">
                  Thẻ {(cardCursor % visibleCards.length) + 1} / {visibleCards.length}
                </span>
              )}
            </div>

            {safeCardEntry ? (
              <>
                {/* True 3D Perspective Flip Container */}
                <div className="perspective-1200">
                  <motion.div
                    onClick={() => setFlipped((f) => !f)}
                    animate={{ rotateY: flipped ? 180 : 0 }}
                    transition={{ type: "spring", stiffness: 260, damping: 24 }}
                    className="preserve-3d relative min-h-68 w-full cursor-pointer"
                  >
                    {/* Front Face */}
                    <div className="backface-hidden porcelain-solid absolute inset-0 flex flex-col justify-between rounded-3xl p-7">
                      <div className="flex items-center justify-between gap-2 text-xs">
                        <span className="font-mono uppercase tracking-wider text-cinnabar">
                          Câu hỏi · Mặt trước
                        </span>
                        <span
                          className={`rounded-full px-2.5 py-0.5 font-mono text-[10px] font-medium ${
                            isFlashcardDue(safeCardEntry.card.nextReviewAt)
                              ? "bg-cinnabar-soft text-cinnabar"
                              : "bg-jade-soft text-jade"
                          }`}
                        >
                          {formatNextReviewLabel(safeCardEntry.card.nextReviewAt)}
                        </span>
                      </div>

                      <p className="my-6 font-serif text-2xl font-medium leading-snug text-ink">
                        {safeCardEntry.card.front}
                      </p>

                      <div className="flex items-center justify-between border-t hairline pt-3.5 text-xs">
                        <span className="font-mono text-jade">{safeCardEntry.card.citation}</span>
                        <span className="inline-flex items-center gap-1.5 font-medium text-ink-soft">
                          <RotateCw className="h-3.5 w-3.5 text-cinnabar" />
                          Chạm để lật 3D
                        </span>
                      </div>
                    </div>

                    {/* Back Face */}
                    <div className="backface-hidden rotate-y-180 porcelain-solid flashcard-back absolute inset-0 flex flex-col justify-between rounded-3xl border-jade/35 p-7">
                      <div className="flex items-center justify-between gap-2 text-xs">
                        <span className="font-mono uppercase tracking-wider text-jade">
                          Đáp án · Mặt sau
                        </span>
                        <span className="font-mono text-[11px] text-ink-soft">
                          Đã ôn {safeCardEntry.card.reviewCount ?? 0} lần
                        </span>
                      </div>

                      <p className="my-6 font-serif text-xl font-medium leading-relaxed text-ink">
                        {safeCardEntry.card.back}
                      </p>

                      <div className="flex items-center justify-between border-t hairline pt-3.5 text-xs">
                        <span className="font-mono text-jade">{safeCardEntry.card.citation}</span>
                        <span className="text-ink-soft">Chọn mức nhớ bên dưới (1–3–7 ngày)</span>
                      </div>
                    </div>
                  </motion.div>
                </div>

                {/* Spaced Repetition 1-3-7 Rating Buttons */}
                <div className="mt-4 grid grid-cols-3 gap-2.5">
                  <motion.button
                    whileTap={{ scale: 0.96 }}
                    type="button"
                    onClick={() => handleRate(1)}
                    className="rounded-2xl border border-cinnabar/35 bg-cinnabar-soft px-3 py-3 text-center transition hover:bg-cinnabar hover:text-white"
                  >
                    <p className="text-xs font-bold">Quên / Khó</p>
                    <p className="mt-0.5 font-mono text-[11px] opacity-85">+1 ngày</p>
                  </motion.button>
                  <motion.button
                    whileTap={{ scale: 0.96 }}
                    type="button"
                    onClick={() => handleRate(3)}
                    className="rounded-2xl border hairline bg-white px-3 py-3 text-center text-ink transition hover:border-ink/40 hover:bg-paper-deep"
                  >
                    <p className="text-xs font-bold">Tạm nhớ</p>
                    <p className="mt-0.5 font-mono text-[11px] text-ink-soft">+3 ngày</p>
                  </motion.button>
                  <motion.button
                    whileTap={{ scale: 0.96 }}
                    type="button"
                    onClick={() => handleRate(7)}
                    className="rounded-2xl border border-jade/35 bg-jade-soft px-3 py-3 text-center text-jade transition hover:bg-jade hover:text-white"
                  >
                    <p className="text-xs font-bold">Thuộc lòng</p>
                    <p className="mt-0.5 font-mono text-[11px] opacity-85">+7 ngày</p>
                  </motion.button>
                </div>

                <div className="mt-3 flex justify-center gap-2">
                  <button
                    type="button"
                    onClick={() => {
                      setFlipped(false);
                      setCardCursor((i) => (i - 1 + visibleCards.length) % visibleCards.length);
                    }}
                    className="rounded-full border hairline bg-white px-4 py-1.5 text-xs font-semibold text-ink hover:bg-paper"
                  >
                    Thẻ trước
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      setFlipped(false);
                      setCardCursor((i) => (i + 1) % visibleCards.length);
                    }}
                    className="rounded-full bg-ink px-4 py-1.5 text-xs font-semibold text-white hover:bg-ink/90"
                  >
                    Thẻ tiếp theo
                  </button>
                </div>
              </>
            ) : (
              <div className="porcelain rounded-3xl p-10 text-center">
                <CheckCircle2 className="mx-auto h-10 w-10 text-jade" />
                <p className="mt-3 font-serif text-xl font-semibold text-ink">
                  Tuyệt vời! Không còn thẻ nào đến hạn hôm nay.
                </p>
                <button
                  type="button"
                  onClick={() => setDueOnly(false)}
                  className="mt-4 rounded-full bg-ink px-4 py-2 text-xs font-semibold text-white"
                >
                  Xem lại tất cả thẻ
                </button>
              </div>
            )}
          </div>

          {/* Right: SRS Schedule Overview */}
          <div className="space-y-3 lg:col-span-5">
            <div className="porcelain rounded-3xl p-5">
              <p className="font-mono text-[11px] uppercase tracking-[0.16em] text-ink-soft">
                Lịch lặp lại ngắt quãng
              </p>
              <h3 className="mt-1 font-serif text-xl font-semibold text-ink">
                Trạng thái từng thẻ
              </h3>
              <div className="mt-4 space-y-2">
                {indexedCards.map(({ card, originalIndex }) => {
                  const due = isFlashcardDue(card.nextReviewAt);
                  return (
                    <button
                      key={originalIndex}
                      type="button"
                      onClick={() => {
                        setDueOnly(false);
                        setCardCursor(originalIndex);
                        setFlipped(false);
                      }}
                      className="flex w-full items-center justify-between gap-3 rounded-2xl border hairline bg-paper/65 px-3.5 py-2.5 text-left transition hover:bg-white"
                    >
                      <span className="line-clamp-1 text-xs font-medium text-ink">
                        {originalIndex + 1}. {card.front}
                      </span>
                      <span
                        className={`shrink-0 rounded-full px-2 py-0.5 font-mono text-[10px] font-semibold ${
                          due ? "bg-cinnabar-soft text-cinnabar" : "bg-jade-soft text-jade"
                        }`}
                      >
                        {due ? "Đến hạn" : `+${card.intervalDays ?? 1}d`}
                      </span>
                    </button>
                  );
                })}
              </div>
            </div>
          </div>
        </div>
      )}

      {/* MODE 2: INTERACTIVE SELF-TEST QUIZ */}
      {reviewMode === "quiz" && (
        <div className="porcelain rounded-3xl p-6">
          {questions.length === 0 ? (
            <p className="py-8 text-center text-sm text-ink-soft">
              Chưa có câu hỏi luyện tập. Hãy bấm “Tạo bộ ôn thi AI”.
            </p>
          ) : quizFinished ? (
            <motion.div
              initial={{ opacity: 0, scale: 0.96 }}
              animate={{ opacity: 1, scale: 1 }}
              className="mx-auto max-w-lg py-6 text-center"
            >
              <div className="mx-auto flex h-16 w-16 items-center justify-center rounded-full bg-jade-soft text-jade">
                <Trophy className="h-8 w-8" />
              </div>
              <p className="mt-4 font-mono text-xs uppercase tracking-[0.16em] text-jade">
                Hoàn thành phiên tự kiểm tra
              </p>
              <h3 className="mt-1 font-serif text-4xl font-semibold text-ink tabular-nums">
                {correctCount} / {questions.length}{" "}
                <span className="text-xl text-ink-soft">
                  ({Math.round((correctCount / questions.length) * 100)}%)
                </span>
              </h3>
              <p className="mt-2 text-sm text-ink-soft">
                {correctCount === questions.length
                  ? "Xuất sắc! Bạn đã nắm vững toàn bộ câu hỏi trọng tâm của đề cương."
                  : "Hãy xem lại các câu chưa vững và ôn thêm bằng Flashcard 3D nhé."}
              </p>

              <div className="mt-5 space-y-2 text-left">
                {questions.map((q, idx) => {
                  const ok = quizResults[idx] === "correct";
                  return (
                    <div
                      key={idx}
                      className="flex items-center justify-between gap-3 rounded-2xl border hairline bg-paper/70 px-4 py-2.5 text-xs"
                    >
                      <span className="line-clamp-1 font-medium text-ink">
                        Câu {idx + 1}: {q.question}
                      </span>
                      {ok ? (
                        <span className="inline-flex shrink-0 items-center gap-1 font-semibold text-jade">
                          <CheckCircle2 className="h-3.5 w-3.5" /> Đúng
                        </span>
                      ) : (
                        <div className="flex shrink-0 items-center gap-2">
                          <button
                            type="button"
                            disabled={remediatingIdx !== null}
                            onClick={() => void handleRemediateMistake(idx)}
                            className="inline-flex items-center gap-1 rounded-full bg-cinnabar px-2.5 py-1 text-[11px] font-semibold text-white transition hover:brightness-110 disabled:opacity-50"
                          >
                            {remediatingIdx === idx ? (
                              <Loader2 className="h-3 w-3 animate-spin" />
                            ) : (
                              <Sparkles className="h-3 w-3" />
                            )}
                            Tạo flashcard chữa lỗi
                          </button>
                          <span className="inline-flex items-center gap-1 font-semibold text-cinnabar">
                            <XCircle className="h-3.5 w-3.5" /> Chưa vững
                          </span>
                        </div>
                      )}
                    </div>
                  );
                })}
              </div>

              <button
                type="button"
                onClick={resetQuiz}
                className="mt-6 inline-flex items-center gap-2 rounded-full bg-ink px-5 py-2.5 text-sm font-semibold text-white hover:bg-ink/90"
              >
                <RefreshCcw className="h-4 w-4" />
                Làm lại bài tự kiểm tra
              </button>
            </motion.div>
          ) : (
            currentQuestion && (
              <div className="space-y-5">
                {/* Progress & Score Bar */}
                <div className="flex flex-wrap items-center justify-between gap-3">
                  <div className="flex items-center gap-2">
                    <span className="font-mono text-xs font-semibold text-ink tabular-nums">
                      Câu {quizIndex + 1} / {questions.length}
                    </span>
                    <span className="rounded-full bg-paper-deep px-2.5 py-0.5 text-[11px] font-semibold text-ink">
                      {currentQuestion.difficulty}
                    </span>
                  </div>
                  <div className="font-mono text-xs text-jade tabular-nums">
                    Điểm hiện tại: {correctCount}/{answeredCount} đúng
                  </div>
                </div>

                <div className="h-2 w-full overflow-hidden rounded-full bg-paper-deep">
                  <motion.div
                    className="h-full rounded-full bg-cinnabar"
                    initial={false}
                    animate={{ width: `${((quizIndex + 1) / questions.length) * 100}%` }}
                    transition={springTransition}
                  />
                </div>

                <h3 className="font-serif text-xl font-semibold leading-snug text-ink">
                  {currentQuestion.question}
                </h3>

                <textarea
                  rows={3}
                  value={draftAnswer}
                  onChange={(e) => setDraftAnswer(e.target.value)}
                  placeholder="Viết nhanh ý trả lời của bạn để tự đối chiếu với đáp án chuẩn..."
                  className="w-full rounded-2xl border hairline bg-paper/65 p-4 text-sm text-ink outline-none focus:border-cinnabar"
                />

                <div className="flex flex-wrap gap-2">
                  <button
                    type="button"
                    onClick={() => setShowHint((h) => !h)}
                    className="inline-flex items-center gap-1.5 rounded-full border hairline bg-white px-3.5 py-2 text-xs font-semibold text-ink hover:bg-paper"
                  >
                    <HelpCircle className="h-3.5 w-3.5 text-cinnabar" />
                    {showHint ? "Ẩn gợi ý" : "Xem gợi ý"}
                  </button>
                  <button
                    type="button"
                    onClick={() => setShowAnswer((a) => !a)}
                    className="inline-flex items-center gap-1.5 rounded-full bg-ink px-4 py-2 text-xs font-semibold text-white hover:bg-ink/90"
                  >
                    <Eye className="h-3.5 w-3.5" />
                    {showAnswer ? "Ẩn đáp án chuẩn" : "Đối chiếu đáp án chuẩn"}
                  </button>
                </div>

                <AnimatePresence>
                  {showHint && (
                    <motion.div
                      initial={{ opacity: 0, y: -4 }}
                      animate={{ opacity: 1, y: 0 }}
                      exit={{ opacity: 0, y: -4 }}
                      className="rounded-2xl border border-cinnabar/25 bg-cinnabar-soft/55 p-4 text-sm text-ink"
                    >
                      <strong className="text-cinnabar">Gợi ý:</strong> {currentQuestion.hint}
                    </motion.div>
                  )}
                </AnimatePresence>

                <AnimatePresence>
                  {showAnswer && (
                    <motion.div
                      initial={{ opacity: 0, y: 6 }}
                      animate={{ opacity: 1, y: 0 }}
                      exit={{ opacity: 0, y: 6 }}
                      className="space-y-4 rounded-2xl border border-jade/30 bg-jade-soft/65 p-5"
                    >
                      <p className="text-sm leading-relaxed text-ink">
                        <strong className="text-jade">Đáp án chuẩn:</strong>{" "}
                        {currentQuestion.answer}
                      </p>
                      <div className="flex flex-wrap items-center justify-between gap-2 border-t border-jade/20 pt-3">
                        <span className="text-xs font-medium text-ink-soft">
                          Tự chấm câu này của bạn:
                        </span>
                        <div className="flex flex-wrap gap-2">
                          <motion.button
                            whileTap={{ scale: 0.96 }}
                            type="button"
                            disabled={remediatingIdx !== null}
                            onClick={() => void handleRemediateMistake(quizIndex)}
                            className="inline-flex items-center gap-1.5 rounded-full border border-cinnabar/40 bg-cinnabar-soft px-3.5 py-2 text-xs font-semibold text-cinnabar hover:bg-cinnabar hover:text-white disabled:opacity-50"
                          >
                            {remediatingIdx === quizIndex ? (
                              <Loader2 className="h-3.5 w-3.5 animate-spin" />
                            ) : (
                              <Sparkles className="h-3.5 w-3.5" />
                            )}
                            Tạo flashcard chữa lỗi
                          </motion.button>
                          <motion.button
                            whileTap={{ scale: 0.96 }}
                            type="button"
                            onClick={() => handleGradeQuiz("wrong")}
                            className="inline-flex items-center gap-1.5 rounded-full border border-cinnabar/40 bg-white px-4 py-2 text-xs font-semibold text-cinnabar hover:bg-cinnabar-soft"
                          >
                            <XCircle className="h-3.5 w-3.5" />
                            Chưa vững
                          </motion.button>
                          <motion.button
                            whileTap={{ scale: 0.96 }}
                            type="button"
                            onClick={() => handleGradeQuiz("correct")}
                            className="inline-flex items-center gap-1.5 rounded-full bg-jade px-4 py-2 text-xs font-semibold text-white hover:brightness-110"
                          >
                            <CheckCircle2 className="h-3.5 w-3.5" />
                            Đã nắm vững
                          </motion.button>
                        </div>
                      </div>
                    </motion.div>
                  )}
                </AnimatePresence>
              </div>
            )
          )}
        </div>
      )}

      {/* MODE 3: MUST-KNOW CONCEPTS */}
      {reviewMode === "concepts" && (
        <div className="grid gap-3.5 md:grid-cols-2">
          {examPack.must_know_concepts.length === 0 ? (
            <div className="porcelain col-span-2 rounded-3xl p-8 text-center text-sm text-ink-soft">
              Chưa có mục kiến thức cốt lõi nào trong bộ ôn thi này.
            </div>
          ) : (
            examPack.must_know_concepts.map((concept, i) => (
              <motion.div
                key={i}
                initial={{ opacity: 0, y: 10 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{ delay: i * 0.05, ...springTransition }}
                className="porcelain rounded-3xl p-5"
              >
                <div className="flex items-center justify-between gap-2">
                  <span className="font-mono text-[11px] uppercase tracking-wider text-cinnabar">
                    Trọng tâm #{i + 1}
                  </span>
                  <span className="rounded-full bg-jade-soft px-2.5 py-0.5 font-mono text-[10px] font-medium text-jade">
                    {concept.citation}
                  </span>
                </div>
                <h3 className="mt-2 font-serif text-lg font-semibold text-ink">{concept.topic}</h3>
                <p className="mt-1.5 text-sm leading-relaxed text-ink-soft">
                  {concept.explanation}
                </p>
              </motion.div>
            ))
          )}
        </div>
      )}
    </div>
  );
}
