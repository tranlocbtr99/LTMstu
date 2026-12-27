import { useEffect, useState } from "react";
import { motion } from "framer-motion";
import { Play, Pause, RotateCcw, CheckCircle2, Flame, Timer } from "lucide-react";
import { toast } from "sonner";
import type { Course } from "../types";
import { formatDuration } from "../data/seed";

const PRESETS = [
  { minutes: 25, label: "25p", sub: "Pomodoro" },
  { minutes: 50, label: "50p", sub: "Sâu" },
  { minutes: 90, label: "90p", sub: "Thi thử" },
] as const;

interface PomodoroCardProps {
  courses: Course[];
  focusMinutesByCourse: Record<string, number>;
  streakDays: number;
  onLogSession: (courseId: string, minutes: number) => void;
}

export function PomodoroCard({
  courses,
  focusMinutesByCourse,
  streakDays,
  onLogSession,
}: PomodoroCardProps) {
  const [selectedCourseId, setSelectedCourseId] = useState<string>(courses[0]?.id ?? "general");
  const [presetMinutes, setPresetMinutes] = useState<number>(25);
  const [remainingSec, setRemainingSec] = useState<number>(25 * 60);
  const [running, setRunning] = useState<boolean>(false);

  // Keep selectedCourseId valid if courses list changes
  useEffect(() => {
    if (courses.length > 0 && !courses.some((c) => c.id === selectedCourseId)) {
      setSelectedCourseId(courses[0].id);
    }
  }, [courses, selectedCourseId]);

  useEffect(() => {
    if (!running) return;
    const id = window.setInterval(() => {
      setRemainingSec((prev) => {
        if (prev <= 1) {
          window.clearInterval(id);
          setRunning(false);
          onLogSession(selectedCourseId, presetMinutes);
          toast.success(`Hoàn thành phiên tập trung ${presetMinutes} phút! Đã cập nhật chuỗi học.`);
          return presetMinutes * 60;
        }
        return prev - 1;
      });
    }, 1000);
    return () => window.clearInterval(id);
  }, [running, presetMinutes, selectedCourseId, onLogSession]);

  function selectPreset(mins: number) {
    setRunning(false);
    setPresetMinutes(mins);
    setRemainingSec(mins * 60);
  }

  function handleReset() {
    setRunning(false);
    setRemainingSec(presetMinutes * 60);
  }

  function handleLogNow() {
    const totalSec = presetMinutes * 60;
    const elapsedMin = Math.max(1, Math.round((totalSec - remainingSec) / 60));
    const loggedMin = remainingSec === totalSec ? presetMinutes : elapsedMin;
    setRunning(false);
    setRemainingSec(totalSec);
    onLogSession(selectedCourseId, loggedMin);
    const courseName = courses.find((c) => c.id === selectedCourseId)?.code ?? "Học tập";
    toast.success(`Đã ghi nhận +${loggedMin} phút tập trung cho ${courseName}!`);
  }

  const totalSec = presetMinutes * 60;
  const progress = Math.min(1, Math.max(0, (totalSec - remainingSec) / totalSec));
  const ringRadius = 40;
  const ringCircumference = 2 * Math.PI * ringRadius;
  const courseMinutes = focusMinutesByCourse[selectedCourseId] ?? 0;

  return (
    <section className="porcelain rounded-3xl p-6">
      <div className="flex flex-wrap items-center justify-between gap-3 border-b hairline pb-4">
        <div className="flex items-center gap-2.5">
          <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-2xl bg-cinnabar-soft text-cinnabar">
            <Timer className="h-5 w-5" />
          </div>
          <div>
            <p className="font-mono text-[10px] uppercase tracking-[0.16em] text-cinnabar">
              Deep-Focus Pomodoro · Offline & D1 Sync
            </p>
            <h3 className="font-serif text-xl font-semibold text-ink">Pomodoro Tập Trung</h3>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <span className="inline-flex items-center gap-1.5 rounded-full bg-cinnabar-soft px-3 py-1 font-mono text-xs font-semibold text-cinnabar">
            <Flame className="h-3.5 w-3.5" />
            Chuỗi {streakDays} ngày
          </span>
          <span className="rounded-full bg-jade-soft px-3 py-1 font-mono text-xs font-semibold text-jade tabular-nums">
            {courseMinutes} phút môn này
          </span>
        </div>
      </div>

      <div className="mt-5 grid items-center gap-5 lg:grid-cols-12">
        {/* Left: Desk artwork + Circular precision progress ring */}
        <div className="flex flex-wrap items-center justify-center gap-4 lg:col-span-6">
          <img
            src="/art/art_pomodoro_desk.jpg"
            alt="Góc bàn học tập trung Pomodoro"
            className="hidden h-28 w-28 shrink-0 rounded-2xl border hairline object-cover shadow-sm sm:block"
          />
          <div className="relative flex h-28 w-28 shrink-0 items-center justify-center">
            <svg className="h-28 w-28 -rotate-90" viewBox="0 0 100 100">
              <circle
                cx="50"
                cy="50"
                r={ringRadius}
                fill="none"
                stroke="rgba(128,128,128,0.16)"
                strokeWidth="7"
              />
              <motion.circle
                cx="50"
                cy="50"
                r={ringRadius}
                fill="none"
                stroke="var(--color-cinnabar)"
                strokeWidth="7"
                strokeLinecap="round"
                strokeDasharray={ringCircumference}
                animate={{ strokeDashoffset: ringCircumference * (1 - progress) }}
                transition={{ duration: 0.4, ease: "easeOut" }}
              />
            </svg>
            <div className="absolute inset-0 flex flex-col items-center justify-center">
              <span className="font-mono text-xl font-bold text-ink tabular-nums">
                {formatDuration(remainingSec)}
              </span>
              <span className="font-mono text-[10px] uppercase text-ink-soft">
                {running ? "Đang tập trung" : `${presetMinutes} phút`}
              </span>
            </div>
          </div>

          <div className="flex flex-col gap-1.5">
            {PRESETS.map((p) => (
              <button
                key={p.minutes}
                type="button"
                onClick={() => selectPreset(p.minutes)}
                className={`flex items-center justify-between gap-3 rounded-xl px-3 py-1.5 text-xs font-semibold transition ${
                  presetMinutes === p.minutes
                    ? "bg-ink text-white"
                    : "border hairline bg-paper/75 text-ink-soft hover:text-ink"
                }`}
              >
                <span className="font-mono">{p.label}</span>
                <span className="text-[10px] opacity-80">{p.sub}</span>
              </button>
            ))}
          </div>
        </div>

        {/* Right: Course selector + Controls */}
        <div className="space-y-3.5 lg:col-span-6">
          <label className="block">
            <span className="mb-1 block text-xs font-medium text-ink-soft">
              Gắn phiên học vào học phần
            </span>
            <select
              value={selectedCourseId}
              onChange={(e) => setSelectedCourseId(e.target.value)}
              className="w-full rounded-xl border hairline bg-paper/75 px-3.5 py-2.5 text-sm font-medium text-ink outline-none focus:border-cinnabar"
            >
              {courses.length === 0 ? (
                <option value="general">Tự học chung</option>
              ) : (
                courses.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.code} — {c.name} ({focusMinutesByCourse[c.id] ?? 0}p)
                  </option>
                ))
              )}
            </select>
          </label>

          <div className="flex flex-wrap items-center gap-2">
            <motion.button
              whileTap={{ scale: 0.96 }}
              type="button"
              onClick={() => setRunning((r) => !r)}
              className="ink-seal inline-flex items-center gap-1.5 rounded-full px-5 py-2.5 text-xs font-semibold text-white hover:brightness-110"
            >
              {running ? <Pause className="h-3.5 w-3.5" /> : <Play className="h-3.5 w-3.5" />}
              {running ? "Tạm dừng" : "Bắt đầu tập trung"}
            </motion.button>

            <button
              type="button"
              onClick={handleReset}
              className="inline-flex items-center gap-1.5 rounded-full border hairline bg-white px-4 py-2.5 text-xs font-semibold text-ink hover:bg-paper"
            >
              <RotateCcw className="h-3.5 w-3.5" />
              Đặt lại
            </button>

            <motion.button
              whileTap={{ scale: 0.96 }}
              type="button"
              onClick={handleLogNow}
              className="inline-flex items-center gap-1.5 rounded-full border border-jade/35 bg-jade-soft px-4 py-2.5 text-xs font-semibold text-jade hover:bg-jade/15"
            >
              <CheckCircle2 className="h-3.5 w-3.5" />
              Ghi nhận phiên
            </motion.button>
          </div>
        </div>
      </div>
    </section>
  );
}
