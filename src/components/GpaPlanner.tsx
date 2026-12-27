import { useMemo } from "react";
import { motion } from "framer-motion";
import {
  Area,
  AreaChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import {
  AlertTriangle,
  CheckCircle2,
  SlidersHorizontal,
  Target,
  Award,
  TrendingUp,
} from "lucide-react";
import type { Course } from "../types";
import { grade10To4, grade10ToLetter } from "../data/seed";

interface GpaPlannerProps {
  courses: Course[];
  targetGpa: number;
  totalCreditsGoal: number;
  onTargetGpaChange: (val: number) => void;
  onTotalCreditsGoalChange: (val: number) => void;
  onUpdateGrade: (courseId: string, grade10: number) => void;
}

function getStandingLabel(gpa4: number): { label: string; tone: string } {
  if (gpa4 >= 3.6) return { label: "Xuất sắc", tone: "bg-jade-soft text-jade" };
  if (gpa4 >= 3.2) return { label: "Giỏi", tone: "bg-jade-soft text-jade" };
  if (gpa4 >= 2.5) return { label: "Khá", tone: "bg-paper-deep text-ink" };
  if (gpa4 >= 2.0) return { label: "Trung bình", tone: "bg-cinnabar-soft text-cinnabar" };
  return { label: "Cần cải thiện", tone: "bg-cinnabar-soft text-cinnabar" };
}

export function GpaPlanner({
  courses,
  targetGpa,
  totalCreditsGoal,
  onTargetGpaChange,
  onTotalCreditsGoalChange,
  onUpdateGrade,
}: GpaPlannerProps) {
  const stats = useMemo(() => {
    const graded = courses.filter((c) => c.grade10 !== null);
    const totalCred = graded.reduce((sum, c) => sum + c.credits, 0);
    const weighted4 = graded.reduce((sum, c) => sum + grade10To4(c.grade10 ?? 0) * c.credits, 0);
    const weighted10 = graded.reduce((sum, c) => sum + (c.grade10 ?? 0) * c.credits, 0);

    const gpa4 = totalCred > 0 ? weighted4 / totalCred : 0;
    const gpa10 = totalCred > 0 ? weighted10 / totalCred : 0;

    const remainingCred = Math.max(0, totalCreditsGoal - totalCred);
    const neededGpa4 =
      remainingCred > 0
        ? (targetGpa * totalCreditsGoal - gpa4 * totalCred) / remainingCred
        : gpa4;

    return { totalCred, gpa4, gpa10, remainingCred, neededGpa4 };
  }, [courses, targetGpa, totalCreditsGoal]);

  const chartData = useMemo(() => {
    let runningCred = 0;
    let runningSum = 0;
    return courses
      .filter((c) => c.grade10 !== null)
      .map((c, idx) => {
        runningCred += c.credits;
        runningSum += grade10To4(c.grade10 ?? 0) * c.credits;
        return {
          name: c.code,
          step: idx + 1,
          gpa: Number((runningSum / runningCred).toFixed(2)),
          target: targetGpa,
        };
      });
  }, [courses, targetGpa]);

  const feasible = stats.neededGpa4 <= 4.0;
  const standing = getStandingLabel(stats.gpa4);
  const ringRadius = 42;
  const ringCircumference = 2 * Math.PI * ringRadius;
  const ringProgress = Math.min(1, Math.max(0, stats.gpa4 / 4));

  // Feature 4: Vietnamese Scholarship Tiers & Retake ROI Optimizer
  const retakeCandidates = useMemo(() => {
    const totalCred = Math.max(1, stats.totalCred);
    return courses
      .filter((c) => c.grade10 !== null && c.grade10 < 8.5)
      .map((c) => {
        const current4 = grade10To4(c.grade10 ?? 0);
        const gain = ((4.0 - current4) * c.credits) / totalCred;
        return {
          course: c,
          current4,
          gain,
          projectedGpa: Math.min(4.0, stats.gpa4 + gain),
        };
      })
      .sort((a, b) => b.gain - a.gain);
  }, [courses, stats.totalCred, stats.gpa4]);

  const scholarshipTiers = [
    { label: "Khá", min: 2.5 },
    { label: "Giỏi (HB)", min: 3.2 },
    { label: "Xuất sắc", min: 3.6 },
  ];
  const nextTier = scholarshipTiers.find((t) => stats.gpa4 < t.min) ?? null;

  return (
    <div className="space-y-6">
      <div className="grid gap-4 lg:grid-cols-12">
        {/* Left: Target summary + Animated SVG GPA Ring */}
        <div className="porcelain rounded-3xl p-6 lg:col-span-5">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-3">
              <img
                src="/art/art_gpa_trophy.jpg"
                alt="Mục tiêu học bổng GPA"
                className="h-11 w-11 shrink-0 rounded-2xl border hairline object-cover shadow-xs"
              />
              <p className="font-mono text-[11px] uppercase tracking-[0.16em] text-ink-soft">
                Hoạch định ngược GPA
              </p>
            </div>
            <span
              className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-[11px] font-semibold ${standing.tone}`}
            >
              <Award className="h-3 w-3" />
              {standing.label}
            </span>
          </div>

          <div className="mt-4 flex items-center gap-5">
            {/* Animated SVG Ring */}
            <div className="relative flex h-24 w-24 shrink-0 items-center justify-center">
              <svg className="h-24 w-24 -rotate-90" viewBox="0 0 100 100">
                <circle
                  cx="50"
                  cy="50"
                  r={ringRadius}
                  fill="none"
                  stroke="rgba(27,33,39,0.08)"
                  strokeWidth="7"
                />
                <motion.circle
                  cx="50"
                  cy="50"
                  r={ringRadius}
                  fill="none"
                  stroke={feasible ? "#1F6E5C" : "#C2412D"}
                  strokeWidth="7"
                  strokeLinecap="round"
                  strokeDasharray={ringCircumference}
                  initial={{ strokeDashoffset: ringCircumference }}
                  animate={{ strokeDashoffset: ringCircumference * (1 - ringProgress) }}
                  transition={{ type: "spring", stiffness: 120, damping: 20 }}
                />
              </svg>
              <div className="absolute inset-0 flex flex-col items-center justify-center">
                <span className="font-serif text-2xl font-semibold text-ink tabular-nums">
                  {stats.gpa4.toFixed(2)}
                </span>
                <span className="font-mono text-[9px] text-ink-soft">/ 4.00</span>
              </div>
            </div>

            <div>
              <p className="font-mono text-xs text-ink-soft tabular-nums">
                Hệ 10: <strong className="text-ink">{stats.gpa10.toFixed(2)}</strong>
              </p>
              <p className="mt-1 font-mono text-xs text-ink-soft tabular-nums">
                Tích luỹ:{" "}
                <strong className="text-ink">
                  {stats.totalCred} / {totalCreditsGoal} TC
                </strong>
              </p>
              <p className="mt-1 text-xs text-jade">
                Đã lưu mục tiêu vào bộ nhớ & Cloud Sync
              </p>
            </div>
          </div>

          <div className="mt-5 grid gap-3 sm:grid-cols-2">
            <label className="block rounded-2xl border hairline bg-paper/65 p-3">
              <span className="text-xs font-medium text-ink-soft">GPA mục tiêu</span>
              <input
                type="number"
                step="0.05"
                min="1"
                max="4"
                value={targetGpa}
                onChange={(e) =>
                  onTargetGpaChange(Math.min(4, Math.max(0, Number(e.target.value) || 0)))
                }
                className="mt-1 w-full bg-transparent font-mono text-lg font-semibold text-ink outline-none tabular-nums"
              />
            </label>
            <label className="block rounded-2xl border hairline bg-paper/65 p-3">
              <span className="text-xs font-medium text-ink-soft">Tổng tín chỉ</span>
              <input
                type="number"
                min="15"
                max="220"
                value={totalCreditsGoal}
                onChange={(e) =>
                  onTotalCreditsGoalChange(Math.max(15, Number(e.target.value) || 120))
                }
                className="mt-1 w-full bg-transparent font-mono text-lg font-semibold text-ink outline-none tabular-nums"
              />
            </label>
          </div>

          <div
            className={`mt-4 flex items-start gap-3 rounded-2xl p-4 ${
              feasible ? "bg-jade-soft text-jade" : "bg-cinnabar-soft text-cinnabar"
            }`}
          >
            {feasible ? (
              <CheckCircle2 className="mt-0.5 h-5 w-5 shrink-0" />
            ) : (
              <AlertTriangle className="mt-0.5 h-5 w-5 shrink-0" />
            )}
            <div className="text-sm leading-relaxed">
              {feasible ? (
                <>
                  Cần duy trì trung bình{" "}
                  <strong className="font-mono tabular-nums">
                    {Math.max(0, stats.neededGpa4).toFixed(2)}/4.0
                  </strong>{" "}
                  cho <strong className="font-mono">{stats.remainingCred}</strong> tín chỉ còn lại
                  để cán mốc mục tiêu.
                </>
              ) : (
                <>
                  Mục tiêu yêu cầu{" "}
                  <strong className="font-mono tabular-nums">
                    {stats.neededGpa4.toFixed(2)}/4.0
                  </strong>{" "}
                  (vượt trần 4.0). Hãy cân nhắc học cải thiện môn điểm thấp.
                </>
              )}
            </div>
          </div>
        </div>

        {/* Right: Recharts trajectory */}
        <div className="porcelain rounded-3xl p-6 lg:col-span-7">
          <div className="mb-4 flex items-center justify-between">
            <div>
              <p className="font-mono text-[11px] uppercase tracking-[0.16em] text-ink-soft">
                Quỹ đạo tích luỹ
              </p>
              <h3 className="mt-0.5 font-serif text-xl font-semibold text-ink">
                Biến động GPA so với mục tiêu
              </h3>
            </div>
            <span className="inline-flex items-center gap-1.5 rounded-full bg-paper-deep px-3 py-1 font-mono text-xs text-ink-soft">
              <Target className="h-3.5 w-3.5 text-cinnabar" />
              Mốc {targetGpa.toFixed(2)}
            </span>
          </div>

          <div className="h-60 w-full">
            {chartData.length === 0 ? (
              <div className="flex h-full flex-col items-center justify-center rounded-2xl border border-dashed hairline bg-paper/50 p-6 text-center">
                <Target className="h-7 w-7 text-ink-soft/60" />
                <p className="mt-2 text-sm font-medium text-ink">
                  Chưa có học phần nào có điểm để vẽ quỹ đạo GPA
                </p>
                <p className="mt-1 text-xs text-ink-soft">
                  Hãy thêm môn học hoặc kéo thanh mô phỏng điểm bên dưới.
                </p>
              </div>
            ) : (
              <ResponsiveContainer width="100%" height="100%">
                <AreaChart data={chartData} margin={{ top: 8, right: 12, left: -18, bottom: 0 }}>
                  <defs>
                    <linearGradient id="jadeWash" x1="0" y1="0" x2="0" y2="1">
                      <stop offset="5%" stopColor="#1F6E5C" stopOpacity={0.28} />
                      <stop offset="95%" stopColor="#1F6E5C" stopOpacity={0.02} />
                    </linearGradient>
                  </defs>
                  <CartesianGrid strokeDasharray="3 3" stroke="rgba(27,33,39,0.08)" />
                  <XAxis
                    dataKey="name"
                    tick={{ fill: "#525D68", fontSize: 11, fontFamily: "JetBrains Mono" }}
                    axisLine={false}
                    tickLine={false}
                  />
                  <YAxis
                    domain={[0, 4]}
                    tick={{ fill: "#525D68", fontSize: 11, fontFamily: "JetBrains Mono" }}
                    axisLine={false}
                    tickLine={false}
                  />
                  <Tooltip
                    contentStyle={{
                      borderRadius: 14,
                      border: "1px solid rgba(27,33,39,0.1)",
                      background: "#FFFDF9",
                      fontSize: 12,
                    }}
                  />
                  <Area
                    type="monotone"
                    dataKey="gpa"
                    name="GPA tích luỹ"
                    stroke="#1F6E5C"
                    strokeWidth={2.5}
                    fill="url(#jadeWash)"
                  />
                  <Area
                    type="monotone"
                    dataKey="target"
                    name="Mục tiêu"
                    stroke="#C2412D"
                    strokeWidth={1.75}
                    strokeDasharray="5 5"
                    fill="none"
                  />
                </AreaChart>
              </ResponsiveContainer>
            )}
          </div>
        </div>
      </div>

      {/* Feature 4: Vietnamese Scholarship Tiers & Retake ROI Optimizer */}
      <div className="grid gap-4 lg:grid-cols-12">
        <div className="porcelain rounded-3xl p-6 lg:col-span-5">
          <p className="font-mono text-[11px] uppercase tracking-[0.16em] text-jade">
            Học bổng Khuyến khích học tập
          </p>
          <h3 className="mt-0.5 font-serif text-xl font-semibold text-ink">
            Thang xếp loại tín chỉ Việt Nam
          </h3>

          <div className="mt-5">
            <div className="relative h-3 w-full overflow-hidden rounded-full bg-paper-deep">
              <motion.div
                className="h-full rounded-full bg-gradient-to-r from-cinnabar via-slate-accent to-jade"
                initial={false}
                animate={{ width: `${Math.min(100, (stats.gpa4 / 4) * 100)}%` }}
                transition={{ type: "spring", stiffness: 160, damping: 24 }}
              />
            </div>
            <div className="mt-3 grid grid-cols-3 gap-2">
              {scholarshipTiers.map((tier) => {
                const reached = stats.gpa4 >= tier.min;
                return (
                  <div
                    key={tier.label}
                    className={`rounded-xl border p-2.5 text-center ${
                      reached
                        ? "border-jade/35 bg-jade-soft/75 text-jade"
                        : "hairline bg-paper/60 text-ink-soft"
                    }`}
                  >
                    <p className="text-xs font-semibold">{tier.label}</p>
                    <p className="mt-0.5 font-mono text-[11px] tabular-nums">≥ {tier.min.toFixed(1)}</p>
                  </div>
                );
              })}
            </div>
            <p className="mt-3 text-xs leading-relaxed text-ink-soft">
              {nextTier ? (
                <>
                  Còn thiếu{" "}
                  <strong className="font-mono text-cinnabar tabular-nums">
                    +{(nextTier.min - stats.gpa4).toFixed(2)} GPA
                  </strong>{" "}
                  để chạm ngưỡng <strong className="text-ink">{nextTier.label}</strong> ({nextTier.min.toFixed(1)}).
                </>
              ) : (
                <span className="font-medium text-jade">
                  Xuất sắc! Bạn đã vượt toàn bộ ngưỡng học bổng Xuất sắc (≥ 3.60).
                </span>
              )}
            </p>
          </div>
        </div>

        <div className="porcelain rounded-3xl p-6 lg:col-span-7">
          <div className="mb-3 flex items-center justify-between gap-2">
            <div className="flex items-center gap-2">
              <TrendingUp className="h-4 w-4 text-cinnabar" />
              <h3 className="font-serif text-xl font-semibold text-ink">
                Tối ưu học cải thiện (Retake ROI)
              </h3>
            </div>
            <span className="font-mono text-[11px] text-ink-soft">Xếp hạng theo mức tăng GPA</span>
          </div>

          {retakeCandidates.length === 0 ? (
            <p className="py-5 text-center text-sm text-jade">
              Tất cả môn có điểm của bạn đều đã đạt A (≥ 8.5)!
            </p>
          ) : (
            <div className="space-y-2.5">
              {retakeCandidates.slice(0, 4).map(({ course, current4, gain, projectedGpa }, idx) => (
                <div
                  key={course.id}
                  className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border hairline bg-paper/65 px-4 py-3"
                >
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="rounded-md bg-cinnabar-soft px-2 py-0.5 font-mono text-[10px] font-bold text-cinnabar">
                        Top #{idx + 1}
                      </span>
                      <span className="font-mono text-xs font-semibold text-ink">
                        {course.code}
                      </span>
                      <span className="text-xs font-medium text-ink">{course.name}</span>
                    </div>
                    <p className="mt-1 font-mono text-[11px] text-ink-soft tabular-nums">
                      Hiện tại: {(course.grade10 ?? 0).toFixed(1)} ({current4.toFixed(1)}/4.0 ·{" "}
                      {course.credits} TC) → Nếu cải thiện lên A: GPA{" "}
                      <strong className="text-jade">{projectedGpa.toFixed(2)}</strong>
                    </p>
                  </div>

                  <div className="flex items-center gap-2">
                    <span className="rounded-full bg-jade-soft px-2.5 py-1 font-mono text-xs font-bold text-jade tabular-nums">
                      +{gain.toFixed(2)} GPA
                    </span>
                    <button
                      type="button"
                      onClick={() => onUpdateGrade(course.id, 8.5)}
                      className="rounded-full border hairline bg-white px-3 py-1 text-[11px] font-semibold text-ink transition hover:border-jade/40 hover:text-jade"
                    >
                      Mô phỏng A
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      {/* What-if Simulator */}
      <div className="porcelain rounded-3xl p-6">
        <div className="mb-4 flex items-center gap-2">
          <SlidersHorizontal className="h-4 w-4 text-cinnabar" />
          <h3 className="font-serif text-xl font-semibold text-ink">
            Mô phỏng điểm “What-if” theo thời gian thực
          </h3>
        </div>
        {courses.length === 0 ? (
          <div className="rounded-2xl border border-dashed hairline bg-paper/50 py-8 text-center text-sm text-ink-soft">
            Chưa có môn học nào. Hãy sang mục <strong>Môn học</strong> để thêm học phần.
          </div>
        ) : (
          <div className="grid gap-3 md:grid-cols-2">
            {courses.map((course) => {
              const g10 = course.grade10 ?? 0;
              return (
                <div
                  key={course.id}
                  className="rounded-2xl border hairline bg-paper/55 p-4 transition hover:bg-white/80"
                >
                  <div className="flex items-start justify-between gap-3">
                    <div>
                      <p className="font-mono text-[11px] uppercase tracking-wider text-ink-soft">
                        {course.code} · {course.credits} TC
                      </p>
                      <p className="mt-0.5 text-sm font-semibold text-ink">{course.name}</p>
                    </div>
                    <div className="text-right font-mono tabular-nums">
                      <span className="text-lg font-semibold text-ink">{g10.toFixed(1)}</span>
                      <span className="ml-1.5 rounded-full bg-paper-deep px-2 py-0.5 text-[11px] font-semibold text-ink-soft">
                        {grade10ToLetter(g10)} · {grade10To4(g10).toFixed(1)}
                      </span>
                    </div>
                  </div>
                  <input
                    type="range"
                    min="0"
                    max="10"
                    step="0.1"
                    value={g10}
                    onChange={(e) => onUpdateGrade(course.id, Number(e.target.value))}
                    className="mt-3 w-full accent-[#C2412D]"
                  />
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
}
