import { useEffect, useMemo, useState } from "react";
import { MotionConfig, motion, AnimatePresence } from "framer-motion";
import {
  LayoutDashboard,
  CalendarDays,
  BookOpen,
  Sparkles,
  GraduationCap,
  Mic,
  ArrowUpRight,
  Flag,
  Clock3,
  Cloud,
  Smartphone,
  Layers,
  Settings,
} from "lucide-react";
import {
  INITIAL_COURSES,
  INITIAL_EXAM_PACK,
  INITIAL_LESSONS,
  INITIAL_SLOTS,
  daysUntil,
  getTodayDayOfWeek,
  grade10To4,
  isFlashcardDue,
} from "./data/seed";
import { toast } from "sonner";
import type {
  ApiHealth,
  Course,
  ExamPack,
  LessonRecord,
  NavTab,
  OtaReleaseInfo,
  ScheduleSlot,
  StudyAppState,
  StudyPlan,
  SyncSession,
  ThemeMode,
} from "./types";
import { StudioRecorder } from "./components/StudioRecorder";
import { GpaPlanner } from "./components/GpaPlanner";
import { CoursesView, ReviewView, TimetableView } from "./components/StudyViews";
import { AmbientInkBackdrop } from "./components/AmbientInkBackdrop";
import { CloudSyncDrawer } from "./components/CloudSyncPanel";
import { ExamSprintPlannerCard } from "./components/AiStudioWidgets";
import { OtaUpdateModal, PrivacyConsentGate, StartupSplash } from "./components/LaunchGates";
import { SettingsView } from "./components/SettingsView";
import { PomodoroCard } from "./components/PomodoroCard";
import { fetchLatestOtaRelease } from "./lib/sync";

const STORAGE_KEY = "studyflow_v2_state";
const SYNC_SESSION_KEY = "studyflow_v2_sync_session";
const STUDY_PLAN_KEY = "studyflow_v2_study_plan";
const POLICY_KEY = "studyflow_v2_policy";
const THEME_KEY = "studyflow_v2_theme";
const CURRENT_APP_VERSION_CODE = 4;

const NAV_ITEMS: Array<{
  id: NavTab;
  label: string;
  icon: React.ComponentType<{ className?: string }>;
}> = [
  { id: "overview", label: "Tổng quan", icon: LayoutDashboard },
  { id: "timetable", label: "TKB", icon: CalendarDays },
  { id: "courses", label: "Môn học", icon: BookOpen },
  { id: "review", label: "Ôn tập", icon: Sparkles },
  { id: "gpa", label: "GPA", icon: GraduationCap },
  { id: "settings", label: "Cài đặt", icon: Settings },
];

const springEase = { type: "spring" as const, stiffness: 300, damping: 28 };

export default function App() {
  const [showSplash, setShowSplash] = useState(true);
  const [policyState, setPolicyState] = useState<{
    hasAcceptedPolicy: boolean;
    policyAcceptedAt: number | null;
  }>(() => loadPolicyState());
  const [tab, setTab] = useState<NavTab>("overview");
  const [recorderOpen, setRecorderOpen] = useState(false);
  const [recorderCourseId, setRecorderCourseId] = useState<string | undefined>(undefined);
  const [syncDrawerOpen, setSyncDrawerOpen] = useState(false);

  const [health, setHealth] = useState<ApiHealth | null>(null);
  const [otaRelease, setOtaRelease] = useState<OtaReleaseInfo | null>(null);
  const [otaDismissed, setOtaDismissed] = useState(false);

  const [courses, setCourses] = useState<Course[]>(() => loadState("courses", INITIAL_COURSES));
  const [lessons, setLessons] = useState<LessonRecord[]>(() =>
    loadState("lessons", INITIAL_LESSONS),
  );
  const [slots, setSlots] = useState<ScheduleSlot[]>(() => loadState("slots", INITIAL_SLOTS));
  const [examPack, setExamPack] = useState<ExamPack>(() =>
    loadState("examPack", INITIAL_EXAM_PACK),
  );
  const [targetGpa, setTargetGpa] = useState<number>(() => loadState("targetGpa", 3.4));
  const [totalCreditsGoal, setTotalCreditsGoal] = useState<number>(() =>
    loadState("totalCreditsGoal", 120),
  );

  const [syncSession, setSyncSession] = useState<SyncSession | null>(() => loadSyncSession());
  const [studyPlan, setStudyPlan] = useState<StudyPlan | null>(() => loadStudyPlan());
  const [lastQuizScore, setLastQuizScore] = useState<number>(() => loadState("lastQuizScore", 0));
  const [lastQuizTotal, setLastQuizTotal] = useState<number>(() => loadState("lastQuizTotal", 0));
  const [focusMinutesByCourse, setFocusMinutesByCourse] = useState<Record<string, number>>(() =>
    loadState("focusMinutesByCourse", {}),
  );
  const [streakDays, setStreakDays] = useState<number>(() => loadState("streakDays", 0));
  const [lastFocusDate, setLastFocusDate] = useState<string | null>(() =>
    loadState("lastFocusDate", null),
  );
  const [themeMode, setThemeMode] = useState<ThemeMode>(() => loadThemeMode());

  useEffect(() => {
    try {
      localStorage.setItem(THEME_KEY, themeMode);
    } catch {
      // Ignore
    }
    const mq = window.matchMedia("(prefers-color-scheme: dark)");
    const apply = () => {
      const dark = themeMode === "dark" || (themeMode === "system" && mq.matches);
      document.documentElement.classList.toggle("dark", dark);
    };
    apply();
    mq.addEventListener("change", apply);
    return () => mq.removeEventListener("change", apply);
  }, [themeMode]);

  useEffect(() => {
    try {
      const payload: StudyAppState = {
        courses,
        lessons,
        slots,
        examPack,
        targetGpa,
        totalCreditsGoal,
        studyPlan,
        lastQuizScore,
        lastQuizTotal,
        focusMinutesByCourse,
        streakDays,
        lastFocusDate,
      };
      localStorage.setItem(STORAGE_KEY, JSON.stringify(payload));
    } catch {
      // Ignore storage quota errors
    }
  }, [
    courses,
    lessons,
    slots,
    examPack,
    targetGpa,
    totalCreditsGoal,
    studyPlan,
    lastQuizScore,
    lastQuizTotal,
    focusMinutesByCourse,
    streakDays,
    lastFocusDate,
  ]);

  useEffect(() => {
    try {
      if (syncSession) {
        localStorage.setItem(SYNC_SESSION_KEY, JSON.stringify(syncSession));
      } else {
        localStorage.removeItem(SYNC_SESSION_KEY);
      }
    } catch {
      // Ignore storage quota errors
    }
  }, [syncSession]);

  useEffect(() => {
    try {
      if (studyPlan) {
        localStorage.setItem(STUDY_PLAN_KEY, JSON.stringify(studyPlan));
      }
    } catch {
      // Ignore storage quota errors
    }
  }, [studyPlan]);

  useEffect(() => {
    fetch("/api/health")
      .then((r) => (r.ok ? (r.json() as Promise<ApiHealth>) : null))
      .then((d) => d && setHealth(d))
      .catch(() => setHealth(null));

    fetchLatestOtaRelease()
      .then((info) => setOtaRelease(info))
      .catch(() => setOtaRelease(null));

    // Auto-import shared class study pack if ?share=CODE is present in URL
    const shareCode = new URLSearchParams(window.location.search).get("share")?.trim().toUpperCase();
    if (shareCode) {
      fetch(`/api/share/${encodeURIComponent(shareCode)}`)
        .then((r) =>
          r.ok ? (r.json() as Promise<{ examPack?: ExamPack; courseName?: string }>) : null,
        )
        .then((data) => {
          if (data?.examPack) {
            setExamPack({
              ...data.examPack,
              flashcards: (data.examPack.flashcards ?? []).map((f, idx) => ({
                ...f,
                id: f.id ?? `shared-${Date.now()}-${idx}`,
                nextReviewAt: null,
                intervalDays: 0,
                reviewCount: 0,
              })),
            });
            setTab("review");
            toast.success(`Đã nhập bộ đề cương lớp (${shareCode}) từ liên kết chia sẻ!`);
            window.history.replaceState({}, "", window.location.pathname);
          }
        })
        .catch(() => {});
    }
  }, []);

  const currentAppState: StudyAppState = useMemo(
    () => ({
      courses,
      lessons,
      slots,
      examPack,
      targetGpa,
      totalCreditsGoal,
      studyPlan,
      lastQuizScore,
      lastQuizTotal,
      focusMinutesByCourse,
      streakDays,
      lastFocusDate,
    }),
    [
      courses,
      lessons,
      slots,
      examPack,
      targetGpa,
      totalCreditsGoal,
      studyPlan,
      lastQuizScore,
      lastQuizTotal,
      focusMinutesByCourse,
      streakDays,
      lastFocusDate,
    ],
  );

  const summary = useMemo(() => {
    const graded = courses.filter((c) => c.grade10 !== null);
    const credits = graded.reduce((sum, c) => sum + c.credits, 0);
    const gpa4 =
      credits > 0
        ? graded.reduce((sum, c) => sum + grade10To4(c.grade10 ?? 0) * c.credits, 0) / credits
        : 0;
    const upcomingExams = courses
      .filter((c) => c.examDate && (daysUntil(c.examDate) ?? -1) >= 0)
      .sort((a, b) => (daysUntil(a.examDate) ?? 999) - (daysUntil(b.examDate) ?? 999));
    const nextExam = upcomingExams[0] ?? null;
    const dueCards = examPack.flashcards.filter((f) => isFlashcardDue(f.nextReviewAt)).length;
    const todaySlots = slots.filter((s) => s.dayOfWeek === getTodayDayOfWeek()).length;

    return {
      credits,
      gpa4,
      nextExam,
      nextExamDays: nextExam ? daysUntil(nextExam.examDate) : null,
      upcomingExams: upcomingExams.slice(0, 3),
      dueCards,
      todaySlots,
    };
  }, [courses, examPack.flashcards, slots]);

  async function refreshHealth() {
    try {
      const r = await fetch("/api/health");
      if (r.ok) {
        setHealth((await r.json()) as ApiHealth);
      } else {
        setHealth(null);
      }
    } catch {
      setHealth(null);
    }
  }

  function handleAcceptPolicy() {
    const next = { hasAcceptedPolicy: true, policyAcceptedAt: Date.now() };
    setPolicyState(next);
    try {
      localStorage.setItem(POLICY_KEY, JSON.stringify(next));
    } catch {
      // Ignore storage quota errors
    }
    toast.success("Chào mừng bạn đến với StudyFlow v2!");
  }

  function openRecorder(courseId?: string) {
    setRecorderCourseId(courseId);
    setRecorderOpen(true);
  }

  function handleApplyPulledState(pulled: StudyAppState) {
    setCourses(pulled.courses);
    setLessons(pulled.lessons);
    setSlots(pulled.slots);
    setExamPack(pulled.examPack);
    setTargetGpa(pulled.targetGpa);
    setTotalCreditsGoal(pulled.totalCreditsGoal);
    if (pulled.studyPlan !== undefined) {
      setStudyPlan(pulled.studyPlan);
    }
    if (pulled.lastQuizScore !== undefined) {
      setLastQuizScore(pulled.lastQuizScore);
    }
    if (pulled.lastQuizTotal !== undefined) {
      setLastQuizTotal(pulled.lastQuizTotal);
    }
    if (pulled.focusMinutesByCourse !== undefined) {
      setFocusMinutesByCourse(pulled.focusMinutesByCourse);
    }
    if (pulled.streakDays !== undefined) {
      setStreakDays(pulled.streakDays);
    }
    if (pulled.lastFocusDate !== undefined) {
      setLastFocusDate(pulled.lastFocusDate);
    }
  }

  function handleLogFocusSession(courseId: string, minutes: number) {
    setFocusMinutesByCourse((prev) => ({
      ...prev,
      [courseId]: (prev[courseId] ?? 0) + minutes,
    }));

    const now = new Date();
    const todayStr = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, "0")}-${String(now.getDate()).padStart(2, "0")}`;
    const todayUtc = Date.UTC(now.getFullYear(), now.getMonth(), now.getDate());

    if (!lastFocusDate) {
      setStreakDays(1);
    } else if (lastFocusDate === todayStr) {
      setStreakDays((s) => Math.max(1, s));
    } else {
      const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(lastFocusDate);
      if (m) {
        const lastUtc = Date.UTC(Number(m[1]), Number(m[2]) - 1, Number(m[3]));
        const diffDays = Math.round((todayUtc - lastUtc) / 86_400_000);
        if (diffDays === 1) {
          setStreakDays((s) => s + 1);
        } else if (diffDays > 1) {
          setStreakDays(1);
        }
      } else {
        setStreakDays(1);
      }
    }
    setLastFocusDate(todayStr);
  }

  function handleResetFlashcardSchedule() {
    setExamPack((prev) => ({
      ...prev,
      flashcards: prev.flashcards.map((card) => ({
        ...card,
        nextReviewAt: null,
        intervalDays: 0,
      })),
    }));
  }

  function handleRateFlashcard(cardIndex: number, intervalDays: 1 | 3 | 7) {
    const nextReviewAt = Date.now() + intervalDays * 24 * 60 * 60 * 1000;
    setExamPack((prev) => ({
      ...prev,
      flashcards: prev.flashcards.map((card, idx) =>
        idx === cardIndex
          ? {
              ...card,
              nextReviewAt,
              intervalDays,
              reviewCount: (card.reviewCount ?? 0) + 1,
            }
          : card,
      ),
    }));
  }

  return (
    <MotionConfig reducedMotion="user">
      <AmbientInkBackdrop />

      {/* 1. Startup Splash Screen (~1.1s auto-dismiss) */}
      <AnimatePresence>
        {showSplash && <StartupSplash onComplete={() => setShowSplash(false)} />}
      </AnimatePresence>

      {/* 2. Mandatory First-Run Privacy & Policy Consent Gate */}
      <AnimatePresence>
        {!showSplash && !policyState.hasAcceptedPolicy && (
          <PrivacyConsentGate onAccept={handleAcceptPolicy} />
        )}
      </AnimatePresence>

      {/* 3. Automatic Startup OTA Update Popup Modal */}
      <AnimatePresence>
        {!showSplash &&
          policyState.hasAcceptedPolicy &&
          !otaDismissed &&
          otaRelease &&
          otaRelease.versionCode > CURRENT_APP_VERSION_CODE && (
            <OtaUpdateModal release={otaRelease} onDismiss={() => setOtaDismissed(true)} />
          )}
      </AnimatePresence>

      <div className="mx-auto min-h-screen max-w-6xl px-4 pb-28 pt-5 sm:px-6 lg:px-8">
        {/* Top bar */}
        <header className="mb-7 flex flex-wrap items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <motion.img
              src="/art/ic_studyflow_logo.jpg"
              alt="StudyFlow Logo"
              whileHover={{ scale: 1.05 }}
              transition={springEase}
              className="h-10 w-10 rounded-2xl border hairline object-cover shadow-sm"
            />
            <div>
              <h1 className="font-serif text-xl font-semibold tracking-tight text-ink">
                StudyFlow <span className="text-cinnabar">v2</span>
              </h1>
              <p className="font-mono text-[10px] uppercase tracking-[0.16em] text-ink-soft">
                Học kỳ 2026–2027 · Editorial AI Studio
              </p>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              onClick={() => setTab("settings")}
              title="Mở Cài đặt & trạng thái API"
              className={`hidden items-center gap-1.5 rounded-full border px-3 py-1.5 font-mono text-[11px] transition hover:brightness-95 md:inline-flex ${
                health?.aiConfigured
                  ? "border-jade/30 bg-jade-soft text-jade"
                  : "hairline bg-white/70 text-ink-soft"
              }`}
            >
              <span
                className={`h-1.5 w-1.5 rounded-full ${
                  health?.aiConfigured ? "bg-jade" : "bg-cinnabar/70"
                }`}
              />
              {health?.aiConfigured ? "Gemini API sẵn sàng" : "Chế độ cục bộ"}
            </button>

            <motion.button
              whileTap={{ scale: 0.97 }}
              type="button"
              onClick={() => setSyncDrawerOpen(true)}
              className={`inline-flex items-center gap-1.5 rounded-full border px-3.5 py-2 text-xs font-semibold transition ${
                syncSession
                  ? "border-jade/35 bg-jade-soft text-jade hover:bg-jade/15"
                  : "hairline bg-white/85 text-ink hover:border-ink/25"
              }`}
            >
              <Cloud className="h-3.5 w-3.5" />
              <span>{syncSession ? `@${syncSession.username}` : "Cloud Sync"}</span>
            </motion.button>

            <motion.button
              whileTap={{ scale: 0.97 }}
              type="button"
              onClick={() => openRecorder()}
              className="ink-seal inline-flex items-center gap-2 rounded-full px-4 py-2 text-xs font-semibold text-white transition hover:brightness-110 sm:text-sm"
            >
              <Mic className="h-4 w-4" />
              Ghi âm bài giảng
            </motion.button>
          </div>
        </header>

        {/* Main view with crisp spring transition */}
        <main>
          <AnimatePresence mode="wait">
            <motion.div
              key={tab}
              initial={{ opacity: 0, y: 12 }}
              animate={{ opacity: 1, y: 0 }}
              exit={{ opacity: 0, y: -8 }}
              transition={{ duration: 0.22, ease: "easeOut" }}
            >
              {tab === "overview" && (
                <div className="space-y-6">
                  {/* Asymmetric Editorial Hero */}
                  <section className="grid gap-4 lg:grid-cols-12">
                    <motion.div
                      initial={{ opacity: 0, y: 14 }}
                      animate={{ opacity: 1, y: 0 }}
                      transition={springEase}
                      className="porcelain grid items-center gap-6 overflow-hidden rounded-4xl p-6 sm:grid-cols-12 sm:p-7 lg:col-span-8"
                    >
                      <div className="sm:col-span-7">
                        <p className="font-mono text-[11px] uppercase tracking-[0.18em] text-cinnabar">
                          Ghi âm thông minh · gemini-transcribe-1
                        </p>
                        <h2 className="mt-2 font-serif text-3xl font-semibold leading-tight tracking-tight text-ink sm:text-4xl">
                          Biến mỗi buổi giảng thành ghi chú ôn thi có trích dẫn.
                        </h2>
                        <p className="mt-3 text-sm leading-relaxed text-ink-soft">
                          Phân biệt giọng giảng viên, đánh dấu{" "}
                          <strong className="text-ink">Trọng tâm thi</strong> ngay lúc nghe, và tự
                          động cấu trúc Ý chính — Công thức — Dặn dò GV bằng{" "}
                          <span className="font-mono text-xs">gemini-helium</span>.
                        </p>
                        <div className="mt-6 flex flex-wrap gap-2.5">
                          <motion.button
                            whileTap={{ scale: 0.97 }}
                            type="button"
                            onClick={() => openRecorder()}
                            className="inline-flex items-center gap-2 rounded-full bg-ink px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-ink/90"
                          >
                            <Mic className="h-4 w-4" />
                            Mở phòng ghi âm
                          </motion.button>
                          <motion.button
                            whileTap={{ scale: 0.97 }}
                            type="button"
                            onClick={() => setTab("courses")}
                            className="inline-flex items-center gap-1.5 rounded-full border hairline bg-white/80 px-5 py-2.5 text-sm font-semibold text-ink transition hover:bg-white"
                          >
                            Xem ghi chú & môn học
                            <ArrowUpRight className="h-4 w-4" />
                          </motion.button>
                        </div>
                      </div>
                      <motion.div
                        animate={{ y: [0, -4, 0] }}
                        transition={{ duration: 6, repeat: Infinity, ease: "easeInOut" }}
                        className="sm:col-span-5"
                      >
                        <img
                          src="/art/art_hero_studio.jpg"
                          alt="Không gian học tập StudyFlow AI Studio"
                          className="h-48 w-full rounded-3xl border hairline object-cover shadow-md sm:h-56"
                        />
                      </motion.div>
                    </motion.div>

                    {/* Dynamic Exam Countdown Card */}
                    <motion.div
                      initial={{ opacity: 0, y: 14 }}
                      animate={{ opacity: 1, y: 0 }}
                      transition={{ delay: 0.06, ...springEase }}
                      className="porcelain-solid flex flex-col justify-between rounded-4xl p-6 lg:col-span-4"
                    >
                      <div>
                        <p className="font-mono text-[11px] uppercase tracking-[0.16em] text-ink-soft">
                          Kỳ thi gần nhất (tính động)
                        </p>
                        <h3 className="mt-2 font-serif text-2xl font-semibold text-ink">
                          {summary.nextExam?.name ?? "Chưa có lịch thi"}
                        </h3>
                        {summary.nextExam && (
                          <p className="mt-1 flex items-center gap-1.5 text-xs text-ink-soft">
                            <Clock3 className="h-3.5 w-3.5 text-cinnabar" />
                            Ngày {summary.nextExam.examDate} · Phòng {summary.nextExam.room}
                          </p>
                        )}
                      </div>
                      <div className="mt-6 flex items-baseline gap-2 border-t hairline pt-4">
                        <span className="font-serif text-5xl font-semibold text-cinnabar tabular-nums">
                          {summary.nextExamDays ?? "—"}
                        </span>
                        <span className="text-sm font-medium text-ink-soft">
                          {summary.nextExamDays === 0 ? "hôm nay thi!" : "ngày nữa đến giờ thi"}
                        </span>
                      </div>
                    </motion.div>
                  </section>

                  {/* Staggered KPI strip */}
                  <section className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
                    {[
                      {
                        label: "GPA tích luỹ hiện tại",
                        value: summary.gpa4.toFixed(2),
                        suffix: `/ 4.0`,
                        sub: `${summary.credits} TC · Mục tiêu ${targetGpa.toFixed(2)}`,
                        tone: "text-jade",
                        onClick: () => setTab("gpa"),
                      },
                      {
                        label: "Thẻ Flashcard đến hạn",
                        value: String(summary.dueCards),
                        suffix: `/ ${examPack.flashcards.length}`,
                        sub: "Lặp lại ngắt quãng 1–3–7 ngày",
                        tone: summary.dueCards > 0 ? "text-cinnabar" : "text-jade",
                        onClick: () => setTab("review"),
                      },
                      {
                        label: "Buổi học đã số hoá AI",
                        value: String(lessons.length),
                        suffix: "buổi",
                        sub: `${lessons.reduce((sum, l) => sum + l.examFocusMarkers.length, 0)} mốc Trọng tâm thi`,
                        tone: "text-ink-soft",
                        onClick: () => setTab("courses"),
                      },
                      {
                        label: "Lịch học hôm nay",
                        value: String(summary.todaySlots),
                        suffix: `/ ${slots.length} ca`,
                        sub: "Hỗ trợ OCR ảnh TKB bằng AI",
                        tone: "text-ink-soft",
                        onClick: () => setTab("timetable"),
                      },
                    ].map((kpi, i) => (
                      <motion.button
                        key={kpi.label}
                        type="button"
                        onClick={kpi.onClick}
                        initial={{ opacity: 0, y: 12 }}
                        animate={{ opacity: 1, y: 0 }}
                        transition={{ delay: 0.08 + i * 0.04, ...springEase }}
                        whileHover={{ y: -2 }}
                        whileTap={{ scale: 0.985 }}
                        className="porcelain rounded-3xl p-5 text-left transition hover:border-ink/20"
                      >
                        <p className="text-xs font-medium text-ink-soft">{kpi.label}</p>
                        <p className="mt-2 font-serif text-3xl font-semibold text-ink tabular-nums">
                          {kpi.value}{" "}
                          <span className="font-mono text-xs font-normal text-ink-soft">
                            {kpi.suffix}
                          </span>
                        </p>
                        <p className={`mt-1 text-xs ${kpi.tone}`}>{kpi.sub}</p>
                      </motion.button>
                    ))}
                  </section>

                  {/* Next-Wave Feature 3: Course-Linked Pomodoro Deep-Focus Timer */}
                  <PomodoroCard
                    courses={courses}
                    focusMinutesByCourse={focusMinutesByCourse}
                    streakDays={streakDays}
                    onLogSession={handleLogFocusSession}
                  />

                  {/* Feature 2: Smart Exam Sprint Planner */}
                  <ExamSprintPlannerCard
                    courses={courses}
                    overdueFlashcards={summary.dueCards}
                    studyPlan={studyPlan}
                    onPlanGenerated={setStudyPlan}
                  />

                  {/* Cloud Sync & OTA Quick Status Strip */}
                  <section className="grid gap-3 md:grid-cols-2">
                    <div className="porcelain flex items-center justify-between gap-4 rounded-3xl p-5">
                      <div className="flex items-start gap-3">
                        <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-2xl bg-jade-soft text-jade">
                          <Cloud className="h-5 w-5" />
                        </div>
                        <div>
                          <p className="font-mono text-[10px] uppercase tracking-[0.16em] text-jade">
                            Cloudflare D1 Sync
                          </p>
                          <p className="mt-0.5 text-sm font-semibold text-ink">
                            {syncSession
                              ? `Đang kết nối @${syncSession.username}`
                              : "Đồng bộ Web ↔ Android miễn phí"}
                          </p>
                          <p className="mt-0.5 text-xs text-ink-soft">
                            {syncSession?.lastSyncedAt
                              ? `Cập nhật lúc ${new Date(syncSession.lastSyncedAt).toLocaleTimeString("vi-VN")}`
                              : "Đăng nhập để đẩy / tải toàn bộ dữ liệu học tập"}
                          </p>
                        </div>
                      </div>
                      <button
                        type="button"
                        onClick={() => setSyncDrawerOpen(true)}
                        className="shrink-0 rounded-full bg-ink px-4 py-2 text-xs font-semibold text-white transition hover:bg-ink/90"
                      >
                        {syncSession ? "Đồng bộ ngay" : "Mở Cloud Sync"}
                      </button>
                    </div>

                    <div className="porcelain flex items-center justify-between gap-4 rounded-3xl p-5">
                      <div className="flex items-start gap-3">
                        <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-2xl bg-cinnabar-soft text-cinnabar">
                          <Smartphone className="h-5 w-5" />
                        </div>
                        <div>
                          <p className="font-mono text-[10px] uppercase tracking-[0.16em] text-cinnabar">
                            Android OTA Release
                          </p>
                          <p className="mt-0.5 text-sm font-semibold text-ink">
                            {otaRelease
                              ? `StudyFlow Android v${otaRelease.version} (build #${otaRelease.versionCode})`
                              : "Kiểm tra bản phát hành Android mới nhất"}
                          </p>
                          <p className="mt-0.5 line-clamp-1 text-xs text-ink-soft">
                            {otaRelease?.releaseNotes ?? "Hỗ trợ cập nhật trực tiếp qua /api/ota/latest"}
                          </p>
                        </div>
                      </div>
                      <button
                        type="button"
                        onClick={() => setSyncDrawerOpen(true)}
                        className="shrink-0 rounded-full border hairline bg-white px-4 py-2 text-xs font-semibold text-ink transition hover:bg-paper"
                      >
                        Chi tiết OTA
                      </button>
                    </div>
                  </section>

                  {/* Recent lesson highlight */}
                  {lessons[0] && (
                    <section className="porcelain rounded-3xl p-6">
                      <div className="flex flex-wrap items-center justify-between gap-3">
                        <div>
                          <p className="font-mono text-[11px] uppercase tracking-[0.16em] text-jade">
                            Bản ghi mới nhất
                          </p>
                          <h3 className="mt-0.5 font-serif text-xl font-semibold text-ink">
                            {lessons[0].title}
                          </h3>
                        </div>
                        <div className="flex items-center gap-2">
                          <button
                            type="button"
                            onClick={() => setTab("review")}
                            className="inline-flex items-center gap-1.5 rounded-full bg-jade-soft px-3.5 py-1.5 text-xs font-semibold text-jade hover:bg-jade/15"
                          >
                            <Layers className="h-3.5 w-3.5" />
                            Ôn Flashcard 3D
                          </button>
                          <button
                            type="button"
                            onClick={() => setTab("courses")}
                            className="rounded-full border hairline bg-white px-3.5 py-1.5 text-xs font-semibold text-ink hover:bg-paper"
                          >
                            Mở chi tiết
                          </button>
                        </div>
                      </div>
                      <div className="mt-4 grid gap-3 md:grid-cols-3">
                        {lessons[0].structuredNote.key_points.slice(0, 3).map((pt, i) => (
                          <div
                            key={i}
                            className="rounded-2xl border hairline bg-paper/65 p-3.5 text-sm text-ink"
                          >
                            <span className="mb-1.5 inline-flex items-center gap-1 font-mono text-[10px] uppercase text-cinnabar">
                              <Flag className="h-3 w-3" /> Điểm {i + 1}
                            </span>
                            <p className="leading-relaxed">{pt}</p>
                          </div>
                        ))}
                      </div>
                    </section>
                  )}
                </div>
              )}

              {tab === "timetable" && (
                <TimetableView
                  slots={slots}
                  courses={courses}
                  onAddSlots={(added) => setSlots((prev) => [...prev, ...added])}
                  onUpdateSlot={(updated) =>
                    setSlots((prev) => prev.map((s) => (s.id === updated.id ? updated : s)))
                  }
                  onDeleteSlot={(slotId) =>
                    setSlots((prev) => prev.filter((s) => s.id !== slotId))
                  }
                />
              )}

              {tab === "courses" && (
                <CoursesView
                  courses={courses}
                  lessons={lessons}
                  onOpenRecorder={(id) => openRecorder(id)}
                  onAddCourse={(course) => setCourses((prev) => [course, ...prev])}
                  onUpdateCourse={(updated) =>
                    setCourses((prev) => prev.map((c) => (c.id === updated.id ? updated : c)))
                  }
                  onDeleteCourse={(courseId) =>
                    setCourses((prev) => prev.filter((c) => c.id !== courseId))
                  }
                  onLessonCreated={(newLesson) =>
                    setLessons((prev) => [newLesson, ...prev])
                  }
                  onUpdateLesson={(updated) =>
                    setLessons((prev) => prev.map((l) => (l.id === updated.id ? updated : l)))
                  }
                  onDeleteLesson={(lessonId) =>
                    setLessons((prev) => prev.filter((l) => l.id !== lessonId))
                  }
                />
              )}

              {tab === "review" && (
                <ReviewView
                  courses={courses}
                  lessons={lessons}
                  examPack={examPack}
                  lastQuizScore={lastQuizScore}
                  lastQuizTotal={lastQuizTotal}
                  onUpdateExamPack={setExamPack}
                  onRateFlashcard={handleRateFlashcard}
                  onResetFlashcardSchedule={handleResetFlashcardSchedule}
                  onQuizFinished={(score, total) => {
                    setLastQuizScore(score);
                    setLastQuizTotal(total);
                  }}
                />
              )}

              {tab === "gpa" && (
                <GpaPlanner
                  courses={courses}
                  targetGpa={targetGpa}
                  totalCreditsGoal={totalCreditsGoal}
                  onTargetGpaChange={setTargetGpa}
                  onTotalCreditsGoalChange={setTotalCreditsGoal}
                  onUpdateGrade={(courseId, grade10) =>
                    setCourses((prev) =>
                      prev.map((c) => (c.id === courseId ? { ...c, grade10 } : c)),
                    )
                  }
                />
              )}

              {tab === "settings" && (
                <SettingsView
                  session={syncSession}
                  onSessionChange={setSyncSession}
                  currentState={currentAppState}
                  onApplyPulledState={handleApplyPulledState}
                  health={health}
                  onRefreshHealth={refreshHealth}
                  otaRelease={otaRelease}
                  onOtaRefresh={setOtaRelease}
                  policyAcceptedAt={policyState.policyAcceptedAt}
                  themeMode={themeMode}
                  onThemeModeChange={setThemeMode}
                />
              )}
            </motion.div>
          </AnimatePresence>
        </main>

        {/* Floating pill navigation dock — compact 6-tab responsive layout */}
        <nav
          aria-label="Điều hướng chính"
          className="fixed bottom-4 left-1/2 z-30 max-w-[96vw] -translate-x-1/2"
        >
          <div className="porcelain flex items-center gap-0.5 rounded-full p-1.5 shadow-lg sm:gap-1">
            {NAV_ITEMS.map(({ id, label, icon: Icon }) => {
              const active = tab === id;
              return (
                <motion.button
                  key={id}
                  type="button"
                  whileTap={{ scale: 0.94 }}
                  onClick={() => setTab(id)}
                  className={`relative flex items-center gap-1.5 whitespace-nowrap rounded-full px-2.5 py-2 text-xs font-semibold transition sm:px-3.5 ${
                    active ? "text-white" : "text-ink-soft hover:text-ink"
                  }`}
                >
                  {active && (
                    <motion.span
                      layoutId="activeNavPill"
                      transition={{ type: "spring", stiffness: 380, damping: 30 }}
                      className="absolute inset-0 -z-10 rounded-full bg-ink"
                    />
                  )}
                  <Icon className="h-4 w-4" />
                  <span className="hidden sm:inline">{label}</span>
                </motion.button>
              );
            })}
          </div>
        </nav>

        <StudioRecorder
          open={recorderOpen}
          onClose={() => setRecorderOpen(false)}
          courses={courses}
          defaultCourseId={recorderCourseId}
          onLessonCreated={(newLesson) => {
            setLessons((prev) => [newLesson, ...prev]);
            setTab("courses");
          }}
        />

        <CloudSyncDrawer
          open={syncDrawerOpen}
          onClose={() => setSyncDrawerOpen(false)}
          session={syncSession}
          onSessionChange={setSyncSession}
          currentState={currentAppState}
          onApplyPulledState={handleApplyPulledState}
          otaRelease={otaRelease}
          onOtaRefresh={setOtaRelease}
          d1Configured={health?.d1Configured}
        />
      </div>
    </MotionConfig>
  );
}

function loadState<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return fallback;
    const parsed = JSON.parse(raw);
    return parsed[key] ?? fallback;
  } catch {
    return fallback;
  }
}

function loadSyncSession(): SyncSession | null {
  try {
    const raw = localStorage.getItem(SYNC_SESSION_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as Partial<SyncSession>;
    if (typeof parsed.token === "string" && typeof parsed.username === "string") {
      return {
        token: parsed.token,
        username: parsed.username,
        lastSyncedAt: typeof parsed.lastSyncedAt === "number" ? parsed.lastSyncedAt : null,
      };
    }
    return null;
  } catch {
    return null;
  }
}

function loadStudyPlan(): StudyPlan | null {
  try {
    const raw = localStorage.getItem(STUDY_PLAN_KEY);
    if (!raw) return null;
    return JSON.parse(raw) as StudyPlan;
  } catch {
    return null;
  }
}

function loadPolicyState(): { hasAcceptedPolicy: boolean; policyAcceptedAt: number | null } {
  try {
    const raw = localStorage.getItem(POLICY_KEY);
    if (!raw) return { hasAcceptedPolicy: false, policyAcceptedAt: null };
    const parsed = JSON.parse(raw) as {
      hasAcceptedPolicy?: boolean;
      policyAcceptedAt?: number | null;
    };
    return {
      hasAcceptedPolicy: Boolean(parsed.hasAcceptedPolicy),
      policyAcceptedAt:
        typeof parsed.policyAcceptedAt === "number" ? parsed.policyAcceptedAt : null,
    };
  } catch {
    return { hasAcceptedPolicy: false, policyAcceptedAt: null };
  }
}

function loadThemeMode(): ThemeMode {
  try {
    const raw = localStorage.getItem(THEME_KEY);
    if (raw === "light" || raw === "dark" || raw === "system") return raw;
    return "system";
  } catch {
    return "system";
  }
}
