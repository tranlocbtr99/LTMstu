import { useState } from "react";
import { motion, AnimatePresence } from "framer-motion";
import {
  MessageSquareText,
  Send,
  Loader2,
  Sparkles,
  CalendarClock,
  Sun,
  Moon,
  Share2,
  Download,
  Copy,
  Check,
  Quote,
} from "lucide-react";
import { toast } from "sonner";
import type { Course, ExamPack, LessonRecord, StudyPlan, TutorMessage } from "../types";
import { daysUntil } from "../data/seed";

const springEase = { type: "spring" as const, stiffness: 300, damping: 28 };

// ============================================================================
// FEATURE 1: AI Socratic Course Tutor Panel
// ============================================================================
interface CourseTutorPanelProps {
  course: Course | undefined;
  lessons: LessonRecord[];
}

export function CourseTutorPanel({ course, lessons }: CourseTutorPanelProps) {
  const [question, setQuestion] = useState("");
  const [loading, setLoading] = useState(false);
  const [history, setHistory] = useState<TutorMessage[]>([]);

  async function askQuestion(qText: string) {
    const trimmed = qText.trim();
    if (!trimmed) return;
    setLoading(true);
    try {
      const courseLessons = course
        ? lessons.filter((l) => l.courseId === course.id)
        : lessons;
      const lessonsContext = courseLessons
        .map((l) =>
          [
            `### ${l.title}`,
            `Ý chính: ${l.structuredNote.key_points.join(" | ")}`,
            `Công thức: ${l.structuredNote.formulas_and_examples.join(" | ")}`,
            `Trọng tâm thi: ${l.structuredNote.exam_focus_clips.map((c) => `${c.citation} ${c.summary}`).join(" | ")}`,
            `Transcript: ${l.transcript}`,
          ].join("\n"),
        )
        .join("\n\n");

      const res = await fetch("/api/ai/ask-course", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          courseName: course?.name || "Tất cả môn học",
          question: trimmed,
          lessonsContext: lessonsContext || "Chưa có ghi chú chi tiết.",
        }),
      });
      const data = (await res.json()) as {
        error?: string;
        hint?: string;
        answer?: string;
        citations?: string[];
        follow_up_questions?: string[];
      };
      if (!res.ok) {
        throw new Error(data.hint ? `${data.error} ${data.hint}` : data.error || "Gia sư AI gặp lỗi");
      }

      setHistory((prev) => [
        {
          id: `tutor-${Date.now()}`,
          question: trimmed,
          answer: data.answer || "Chưa có câu trả lời.",
          citations: data.citations ?? [],
          followUpQuestions: data.follow_up_questions ?? [],
          createdAt: Date.now(),
        },
        ...prev,
      ]);
      setQuestion("");
    } catch (err) {
      toast.error(err instanceof Error ? err.message : "Không thể gọi Gia sư AI.");
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="porcelain rounded-3xl p-6">
      <div className="flex flex-wrap items-center justify-between gap-2 border-b hairline pb-3.5">
        <div className="flex items-center gap-2.5">
          <div className="flex h-9 w-9 items-center justify-center rounded-2xl bg-jade-soft text-jade">
            <MessageSquareText className="h-4.5 w-4.5" />
          </div>
          <div>
            <p className="font-mono text-[10px] uppercase tracking-[0.16em] text-jade">
              Gia sư Socratic · Bám sát bài giảng
            </p>
            <h3 className="font-serif text-lg font-semibold text-ink">
              Hỏi đáp môn {course ? `${course.code} — ${course.name}` : "học hiện tại"}
            </h3>
          </div>
        </div>
        <span className="font-mono text-[11px] text-ink-soft">
          {course ? lessons.filter((l) => l.courseId === course.id).length : lessons.length} buổi làm nguồn
        </span>
      </div>

      <form
        onSubmit={(e) => {
          e.preventDefault();
          void askQuestion(question);
        }}
        className="mt-4 flex gap-2"
      >
        <input
          value={question}
          onChange={(e) => setQuestion(e.target.value)}
          placeholder="Hỏi về công thức, khái niệm hoặc phần giảng viên nhấn mạnh..."
          className="flex-1 rounded-xl border hairline bg-paper/75 px-3.5 py-2.5 text-sm text-ink outline-none focus:border-jade"
        />
        <motion.button
          whileTap={{ scale: 0.96 }}
          type="submit"
          disabled={loading || !question.trim()}
          className="inline-flex items-center gap-1.5 rounded-xl bg-jade px-4 py-2.5 text-xs font-semibold text-white transition hover:brightness-110 disabled:opacity-50"
        >
          {loading ? <Loader2 className="h-4 w-4 animate-spin" /> : <Send className="h-3.5 w-3.5" />}
          Hỏi gia sư
        </motion.button>
      </form>

      {history.length === 0 ? (
        <div className="mt-3 flex flex-wrap gap-1.5">
          {[
            "Tóm tắt phần giảng viên nhấn mạnh sẽ ra thi?",
            "Giải thích nhanh công thức trọng tâm trong bài giảng",
          ].map((suggestion) => (
            <button
              key={suggestion}
              type="button"
              disabled={loading}
              onClick={() => void askQuestion(suggestion)}
              className="rounded-full border hairline bg-white/80 px-3 py-1.5 text-xs text-ink-soft transition hover:border-jade/40 hover:text-ink"
            >
              “{suggestion}”
            </button>
          ))}
        </div>
      ) : (
        <div className="mt-4 space-y-3">
          <AnimatePresence>
            {history.map((item) => (
              <motion.div
                key={item.id}
                initial={{ opacity: 0, y: 8 }}
                animate={{ opacity: 1, y: 0 }}
                transition={springEase}
                className="rounded-2xl border hairline bg-paper/65 p-4"
              >
                <p className="text-xs font-semibold text-ink-soft">Bạn hỏi: {item.question}</p>
                <p className="mt-2 whitespace-pre-wrap text-sm leading-relaxed text-ink">
                  {item.answer}
                </p>

                {item.citations.length > 0 && (
                  <div className="mt-3 flex flex-wrap gap-1.5">
                    {item.citations.map((c, idx) => (
                      <span
                        key={idx}
                        className="inline-flex items-center gap-1 rounded-full bg-jade-soft px-2.5 py-0.5 font-mono text-[10px] font-medium text-jade"
                      >
                        <Quote className="h-2.5 w-2.5" />
                        {c}
                      </span>
                    ))}
                  </div>
                )}

                {item.followUpQuestions.length > 0 && (
                  <div className="mt-3 border-t hairline pt-2.5">
                    <p className="mb-1.5 font-mono text-[10px] uppercase tracking-wider text-ink-soft">
                      Câu hỏi gợi mở tiếp theo
                    </p>
                    <div className="flex flex-wrap gap-1.5">
                      {item.followUpQuestions.map((fq, idx) => (
                        <button
                          key={idx}
                          type="button"
                          disabled={loading}
                          onClick={() => void askQuestion(fq)}
                          className="rounded-full border hairline bg-white px-3 py-1 text-xs text-ink transition hover:border-cinnabar/40 hover:text-cinnabar"
                        >
                          {fq}
                        </button>
                      ))}
                    </div>
                  </div>
                )}
              </motion.div>
            ))}
          </AnimatePresence>
        </div>
      )}
    </div>
  );
}

// ============================================================================
// FEATURE 2: Smart Exam Sprint Planner Card
// ============================================================================
interface ExamSprintPlannerCardProps {
  courses: Course[];
  overdueFlashcards: number;
  studyPlan: StudyPlan | null;
  onPlanGenerated: (plan: StudyPlan) => void;
}

export function ExamSprintPlannerCard({
  courses,
  overdueFlashcards,
  studyPlan,
  onPlanGenerated,
}: ExamSprintPlannerCardProps) {
  const [dailyHours, setDailyHours] = useState(3);
  const [loading, setLoading] = useState(false);

  async function handleGeneratePlan() {
    setLoading(true);
    try {
      const payload = {
        courses: courses.map((c) => ({
          code: c.code,
          name: c.name,
          credits: c.credits,
          grade10: c.grade10,
          examDate: c.examDate,
          daysLeft: daysUntil(c.examDate),
        })),
        overdueFlashcards,
        dailyHours,
      };
      const res = await fetch("/api/ai/study-plan", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload),
      });
      const data = (await res.json()) as StudyPlan & { error?: string; hint?: string };
      if (!res.ok) {
        throw new Error(data.hint ? `${data.error} ${data.hint}` : data.error || "Không thể lập lộ trình");
      }
      onPlanGenerated({ ...data, generatedAt: Date.now() });
      toast.success("Đã tạo Lộ trình ôn thi nước rút cá nhân hoá!");
    } catch (err) {
      toast.error(err instanceof Error ? err.message : "Không thể lập lộ trình ôn thi.");
    } finally {
      setLoading(false);
    }
  }

  return (
    <section className="porcelain rounded-3xl p-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-start gap-3">
          <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-2xl bg-cinnabar-soft text-cinnabar">
            <CalendarClock className="h-5 w-5" />
          </div>
          <div>
            <p className="font-mono text-[10px] uppercase tracking-[0.16em] text-cinnabar">
              Smart Exam Sprint Planner · Gemini AI
            </p>
            <h3 className="mt-0.5 font-serif text-xl font-semibold text-ink">
              {studyPlan?.title || "Lộ trình ôn thi nước rút theo ngày thi & GPA"}
            </h3>
            <p className="mt-0.5 text-xs text-ink-soft">
              {studyPlan?.strategy_summary ||
                `Kết hợp lịch thi thực tế, trọng số tín chỉ, điểm hiện tại và ${overdueFlashcards} thẻ Flashcard đến hạn.`}
            </p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <label className="inline-flex items-center gap-1.5 rounded-full border hairline bg-white/85 px-3 py-1.5 text-xs font-medium text-ink">
            <span>Quỹ giờ/ngày:</span>
            <select
              value={dailyHours}
              onChange={(e) => setDailyHours(Number(e.target.value))}
              className="bg-transparent font-mono font-semibold text-cinnabar outline-none"
            >
              {[2, 3, 4, 5, 6].map((h) => (
                <option key={h} value={h}>
                  {h}h
                </option>
              ))}
            </select>
          </label>
          <motion.button
            whileTap={{ scale: 0.96 }}
            type="button"
            disabled={loading || courses.length === 0}
            title={courses.length === 0 ? "Hãy thêm ít nhất 1 môn học trước" : undefined}
            onClick={handleGeneratePlan}
            className="inline-flex items-center gap-1.5 rounded-full bg-ink px-4 py-2 text-xs font-semibold text-white transition hover:bg-ink/90 disabled:cursor-not-allowed disabled:opacity-50"
          >
            {loading ? (
              <Loader2 className="h-3.5 w-3.5 animate-spin" />
            ) : (
              <Sparkles className="h-3.5 w-3.5" />
            )}
            {studyPlan ? "Tạo lại lộ trình" : "Lập lộ trình AI"}
          </motion.button>
        </div>
      </div>

      {studyPlan && studyPlan.days.length > 0 && (
        <div className="mt-5 grid gap-3 md:grid-cols-2 lg:grid-cols-3">
          {studyPlan.days.map((day, idx) => {
            const badgeStyle =
              day.priority === "Cao"
                ? "bg-cinnabar-soft text-cinnabar"
                : day.priority === "Trung bình"
                  ? "bg-paper-deep text-ink"
                  : "bg-jade-soft text-jade";
            return (
              <motion.div
                key={idx}
                initial={{ opacity: 0, y: 10 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{ delay: idx * 0.04, ...springEase }}
                className="rounded-2xl border hairline bg-paper/70 p-4"
              >
                <div className="flex items-center justify-between gap-2">
                  <span className="font-mono text-xs font-semibold text-ink">
                    {day.day_label}
                  </span>
                  <span className={`rounded-full px-2 py-0.5 font-mono text-[10px] font-semibold ${badgeStyle}`}>
                    {day.priority}
                  </span>
                </div>
                <p className="mt-1.5 font-serif text-base font-semibold text-ink">
                  {day.focus_course}
                </p>
                <div className="mt-2.5 space-y-1.5 text-xs leading-relaxed text-ink-soft">
                  <p className="flex items-start gap-1.5">
                    <Sun className="mt-0.5 h-3.5 w-3.5 shrink-0 text-cinnabar" />
                    <span>
                      <strong className="text-ink">Sáng:</strong> {day.morning_task}
                    </span>
                  </p>
                  <p className="flex items-start gap-1.5">
                    <Moon className="mt-0.5 h-3.5 w-3.5 shrink-0 text-slate-accent" />
                    <span>
                      <strong className="text-ink">Tối:</strong> {day.evening_task}
                    </span>
                  </p>
                </div>
              </motion.div>
            );
          })}
        </div>
      )}
    </section>
  );
}

// ============================================================================
// FEATURE 5: One-Tap Class Study Pack Sharing (6-char code)
// ============================================================================
interface ClassShareBarProps {
  courseName: string;
  examPack: ExamPack;
  onImportPack: (pack: ExamPack, courseName: string) => void;
}

export function ClassShareBar({ courseName, examPack, onImportPack }: ClassShareBarProps) {
  const [shareCode, setShareCode] = useState<string | null>(null);
  const [copied, setCopied] = useState(false);
  const [importInput, setImportInput] = useState("");
  const [busy, setBusy] = useState<"share" | "import" | null>(null);

  async function handleSharePack() {
    setBusy("share");
    try {
      const res = await fetch("/api/share/pack", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ courseName, examPack }),
      });
      const data = (await res.json()) as { code?: string; shareUrl?: string; error?: string };
      if (!res.ok || !data.code) {
        throw new Error(data.error || "Không thể tạo mã chia sẻ.");
      }
      setShareCode(data.code);
      try {
        await navigator.clipboard.writeText(data.code);
        setCopied(true);
        setTimeout(() => setCopied(false), 2500);
      } catch {
        // Clipboard permission might be denied
      }
      toast.success(`Đã tạo & sao chép mã lớp: ${data.code}`);
    } catch (err) {
      toast.error(err instanceof Error ? err.message : "Chia sẻ thất bại.");
    } finally {
      setBusy(null);
    }
  }

  async function handleImportPack(e: React.FormEvent) {
    e.preventDefault();
    const code = importInput.trim().toUpperCase();
    if (code.length < 4) {
      toast.error("Vui lòng nhập mã lớp 6 ký tự (vd: SF7K2M).");
      return;
    }
    setBusy("import");
    try {
      const res = await fetch(`/api/share/${encodeURIComponent(code)}`);
      const data = (await res.json()) as {
        code?: string;
        courseName?: string;
        examPack?: ExamPack;
        error?: string;
      };
      if (!res.ok || !data.examPack) {
        throw new Error(data.error || `Không tìm thấy bộ đề cương mã ${code}.`);
      }
      onImportPack(data.examPack, data.courseName || "Đề cương chia sẻ");
      setImportInput("");
      toast.success(`Đã nhập bộ đề cương lớp (${code}) thành công!`);
    } catch (err) {
      toast.error(err instanceof Error ? err.message : "Không thể nhập mã lớp.");
    } finally {
      setBusy(null);
    }
  }

  return (
    <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border hairline bg-paper/70 px-4 py-3">
      <div className="flex flex-wrap items-center gap-2">
        <motion.button
          whileTap={{ scale: 0.96 }}
          type="button"
          disabled={busy !== null}
          onClick={handleSharePack}
          className="inline-flex items-center gap-1.5 rounded-full bg-jade px-3.5 py-1.5 text-xs font-semibold text-white transition hover:brightness-110 disabled:opacity-50"
        >
          {busy === "share" ? (
            <Loader2 className="h-3.5 w-3.5 animate-spin" />
          ) : (
            <Share2 className="h-3.5 w-3.5" />
          )}
          Chia sẻ mã lớp
        </motion.button>

        {shareCode && (
          <button
            type="button"
            onClick={() => {
              void navigator.clipboard.writeText(shareCode);
              setCopied(true);
              setTimeout(() => setCopied(false), 2000);
              toast.success(`Đã sao chép mã ${shareCode}`);
            }}
            className="inline-flex items-center gap-1.5 rounded-full border border-jade/35 bg-jade-soft px-3 py-1 font-mono text-xs font-bold tracking-wider text-jade"
          >
            {shareCode}
            {copied ? <Check className="h-3 w-3" /> : <Copy className="h-3 w-3" />}
          </button>
        )}
      </div>

      <form onSubmit={handleImportPack} className="flex items-center gap-1.5">
        <input
          value={importInput}
          onChange={(e) => setImportInput(e.target.value.toUpperCase())}
          maxLength={8}
          placeholder="Nhập mã lớp (vd: SF7K2M)"
          className="w-44 rounded-full border hairline bg-white px-3 py-1.5 font-mono text-xs uppercase text-ink outline-none focus:border-cinnabar"
        />
        <motion.button
          whileTap={{ scale: 0.96 }}
          type="submit"
          disabled={busy !== null}
          className="inline-flex items-center gap-1 rounded-full border hairline bg-white px-3 py-1.5 text-xs font-semibold text-ink transition hover:border-cinnabar/40 hover:text-cinnabar disabled:opacity-50"
        >
          {busy === "import" ? (
            <Loader2 className="h-3.5 w-3.5 animate-spin" />
          ) : (
            <Download className="h-3.5 w-3.5" />
          )}
          Nhập mã
        </motion.button>
      </form>
    </div>
  );
}
