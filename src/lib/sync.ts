import { daysUntil } from "../data/seed";
import type {
  Course,
  ExamPack,
  FlashcardItem,
  LessonRecord,
  OtaReleaseInfo,
  PracticeQuestion,
  ScheduleSlot,
  StudyAppState,
  StudyPlan,
} from "../types";

export interface SyncAuthResponse {
  token: string;
  user: { id: string; username: string };
}

export interface SyncPullResponse {
  exists: boolean;
  updatedAt: number;
  state: unknown;
}

export async function registerSyncAccount(
  username: string,
  password: string,
): Promise<SyncAuthResponse> {
  const res = await fetch("/api/sync/register", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ username: username.trim(), password }),
  });
  const data = (await res.json()) as Partial<SyncAuthResponse> & { error?: string };
  if (!res.ok || !data.token || !data.user) {
    throw new Error(data.error || "Đăng ký tài khoản đồng bộ thất bại.");
  }
  return { token: data.token, user: data.user };
}

export async function loginSyncAccount(
  username: string,
  password: string,
): Promise<SyncAuthResponse> {
  const res = await fetch("/api/sync/login", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ username: username.trim(), password }),
  });
  const data = (await res.json()) as Partial<SyncAuthResponse> & { error?: string };
  if (!res.ok || !data.token || !data.user) {
    throw new Error(data.error || "Sai tên đăng nhập hoặc mật khẩu.");
  }
  return { token: data.token, user: data.user };
}

export async function logoutSyncAccount(token: string): Promise<void> {
  try {
    await fetch("/api/sync/logout", {
      method: "POST",
      headers: { Authorization: `Bearer ${token}` },
    });
  } catch {
    // Ignore network errors on logout
  }
}

export async function pushSyncState(token: string, state: StudyAppState): Promise<number> {
  const payload = serializeStateForCrossPlatformSync(state);
  const res = await fetch("/api/sync/state", {
    method: "PUT",
    headers: {
      "Content-Type": "application/json",
      Authorization: `Bearer ${token}`,
    },
    body: JSON.stringify({ state: payload }),
  });
  const data = (await res.json()) as { ok?: boolean; updatedAt?: number; error?: string };
  if (!res.ok) {
    throw new Error(data.error || "Không thể đẩy dữ liệu lên Cloud.");
  }
  return data.updatedAt ?? Date.now();
}

export async function pullSyncState(
  token: string,
  fallback: StudyAppState,
): Promise<{ exists: boolean; updatedAt: number; state: StudyAppState | null }> {
  const res = await fetch("/api/sync/state", {
    method: "GET",
    headers: { Authorization: `Bearer ${token}` },
  });
  const data = (await res.json()) as Partial<SyncPullResponse> & { error?: string };
  if (!res.ok) {
    throw new Error(data.error || "Không thể tải dữ liệu từ Cloud.");
  }
  if (!data.exists || !data.state) {
    return { exists: false, updatedAt: 0, state: null };
  }
  return {
    exists: true,
    updatedAt: data.updatedAt ?? Date.now(),
    state: normalizePulledState(data.state, fallback),
  };
}

export async function fetchLatestOtaRelease(): Promise<OtaReleaseInfo> {
  const res = await fetch("/api/ota/latest");
  if (!res.ok) {
    throw new Error("Không thể kiểm tra phiên bản OTA mới nhất.");
  }
  return (await res.json()) as OtaReleaseInfo;
}

/**
 * Serializes Web state into a canonical JSON payload compatible with both Web
 * and the Android Compose app (StudyStorage.kt).
 */
export function serializeStateForCrossPlatformSync(state: StudyAppState): Record<string, unknown> {
  return {
    targetGpa: state.targetGpa,
    totalCreditsGoal: state.totalCreditsGoal,
    lastQuizScore: state.lastQuizScore ?? 0,
    lastQuizTotal: state.lastQuizTotal ?? 0,
    focusMinutesByCourse: state.focusMinutesByCourse ?? {},
    streakDays: state.streakDays ?? 0,
    lastFocusDate: state.lastFocusDate ?? null,
    studyPlan: state.studyPlan
      ? {
          title: state.studyPlan.title,
          strategy_summary: state.studyPlan.strategy_summary,
          days: state.studyPlan.days.map((d) => ({
            day_label: d.day_label,
            focus_course: d.focus_course,
            morning_task: d.morning_task,
            evening_task: d.evening_task,
            priority: d.priority,
          })),
          generatedAt: state.studyPlan.generatedAt ?? null,
        }
      : null,
    courses: state.courses.map((c) => ({
      id: c.id,
      code: c.code,
      name: c.name,
      credits: c.credits,
      lecturer: c.lecturer,
      room: c.room,
      color: c.color,
      grade10: c.grade10 ?? 0,
      examDate: c.examDate,
      daysLeft: daysUntil(c.examDate),
      completed: Boolean(c.completed),
    })),
    slots: state.slots.map((s) => ({
      id: s.id,
      courseId: s.courseId ?? null,
      courseName: s.courseName,
      dayOfWeek: s.dayOfWeek,
      startTime: s.startTime,
      endTime: s.endTime,
      room: s.room,
      lecturer: s.lecturer,
    })),
    lessons: state.lessons.map((l) => ({
      id: l.id,
      courseId: l.courseId,
      title: l.title,
      recordedAt: l.recordedAt,
      durationSec: l.durationSec,
      modeUsed: l.modeUsed,
      transcript: l.transcript,
      audioUrl: l.audioUrl && !l.audioUrl.startsWith("blob:") ? l.audioUrl : null,
      examFocusMarkers: l.examFocusMarkers,
      structuredNote: {
        title: l.structuredNote.title,
        // snake_case (Web & Gemini)
        key_points: l.structuredNote.key_points,
        formulas_and_examples: l.structuredNote.formulas_and_examples,
        lecturer_reminders: l.structuredNote.lecturer_reminders,
        assignments: l.structuredNote.assignments,
        exam_focus_clips: l.structuredNote.exam_focus_clips,
        // camelCase (Android StudyStorage)
        keyPoints: l.structuredNote.key_points,
        formulasAndExamples: l.structuredNote.formulas_and_examples,
        lecturerReminders: l.structuredNote.lecturer_reminders,
        examFocusClips: l.structuredNote.exam_focus_clips,
      },
    })),
    examPack: {
      courseId: state.examPack.courseId,
      title: state.examPack.title,
      overview: state.examPack.overview,
      must_know_concepts: state.examPack.must_know_concepts,
      practice_questions: state.examPack.practice_questions,
      practiceQuestions: state.examPack.practice_questions,
      flashcards: state.examPack.flashcards.map((f, idx) => ({
        id: f.id ?? `fc-${idx + 1}`,
        front: f.front,
        back: f.back,
        citation: f.citation,
        nextReviewAt: f.nextReviewAt ?? null,
        intervalDays: f.intervalDays ?? 0,
        reviewCount: f.reviewCount ?? 0,
      })),
    },
  };
}

function asArray(v: unknown): unknown[] {
  return Array.isArray(v) ? v : [];
}

function asStringArray(v: unknown): string[] {
  return asArray(v).map((item) => String(item ?? "")).filter(Boolean);
}

/**
 * Accepts state synced from either Web (snake_case) or Android (camelCase).
 */
export function normalizePulledState(raw: unknown, fallback: StudyAppState): StudyAppState {
  if (!raw || typeof raw !== "object") return fallback;
  const obj = raw as Record<string, unknown>;

  const courses: Course[] = Array.isArray(obj.courses)
    ? obj.courses.map((item, idx) => {
        const c = (item ?? {}) as Record<string, unknown>;
        return {
          id: String(c.id ?? `course-${idx}`),
          code: String(c.code ?? "SUBJ"),
          name: String(c.name ?? "Môn học"),
          credits: Number(c.credits ?? 3) || 3,
          lecturer: String(c.lecturer ?? ""),
          room: String(c.room ?? ""),
          color: String(c.color ?? "#C2412D"),
          grade10: c.grade10 === null || c.grade10 === undefined ? null : Number(c.grade10),
          examDate: c.examDate ? String(c.examDate) : null,
          completed: Boolean(c.completed),
        };
      })
    : fallback.courses;

  const rawSlots = asArray(obj.slots);
  const slots: ScheduleSlot[] =
    obj.slots !== undefined
      ? rawSlots.map((item, idx) => {
          const s = (item ?? {}) as Record<string, unknown>;
          return {
            id: String(s.id ?? `slot-${idx}`),
            courseId: s.courseId ? String(s.courseId) : undefined,
            courseName: String(s.courseName ?? "Buổi học"),
            dayOfWeek: Math.min(8, Math.max(2, Number(s.dayOfWeek ?? 2) || 2)),
            startTime: String(s.startTime ?? "07:30"),
            endTime: String(s.endTime ?? "09:50"),
            room: String(s.room ?? ""),
            lecturer: String(s.lecturer ?? ""),
          };
        })
      : fallback.slots;

  const rawLessons = asArray(obj.lessons);
  const lessons: LessonRecord[] =
    obj.lessons !== undefined
      ? rawLessons.map((item, idx) => {
          const l = (item ?? {}) as Record<string, unknown>;
          const note = (l.structuredNote ?? {}) as Record<string, unknown>;
          const clipsRaw = asArray(note.exam_focus_clips ?? note.examFocusClips);
          return {
            id: String(l.id ?? `lesson-${idx}`),
            courseId: String(l.courseId ?? courses[0]?.id ?? "general"),
            title: String(l.title ?? "Buổi học"),
            recordedAt: String(l.recordedAt ?? new Date().toISOString()),
            durationSec: Number(l.durationSec ?? 0) || 0,
            modeUsed: l.modeUsed === "vocab" ? "vocab" : "speakers",
            transcript: String(l.transcript ?? ""),
            audioUrl: l.audioUrl ? String(l.audioUrl) : null,
            examFocusMarkers: asStringArray(l.examFocusMarkers),
            structuredNote: {
              title: String(note.title ?? l.title ?? "Ghi chú"),
              key_points: asStringArray(note.key_points ?? note.keyPoints),
              formulas_and_examples: asStringArray(
                note.formulas_and_examples ?? note.formulasAndExamples,
              ),
              lecturer_reminders: asStringArray(note.lecturer_reminders ?? note.lecturerReminders),
              assignments: asStringArray(note.assignments),
              exam_focus_clips: clipsRaw.map((clip) => {
                const cl = (clip ?? {}) as Record<string, unknown>;
                return {
                  timestamp: String(cl.timestamp ?? "00:00"),
                  summary: String(cl.summary ?? ""),
                  citation: String(cl.citation ?? ""),
                };
              }),
            },
          };
        })
      : fallback.lessons;

  const rawPack = (obj.examPack ?? null) as Record<string, unknown> | null;
  let examPack: ExamPack = fallback.examPack;
  if (rawPack) {
    const pqRaw = asArray(rawPack.practice_questions ?? rawPack.practiceQuestions);
    const practice_questions: PracticeQuestion[] = pqRaw.map((q) => {
      const qo = (q ?? {}) as Record<string, unknown>;
      const diff = String(qo.difficulty ?? "Trung bình");
      const difficulty: PracticeQuestion["difficulty"] =
        diff === "Dễ" || diff === "Khó" ? diff : "Trung bình";
      return {
        question: String(qo.question ?? ""),
        hint: String(qo.hint ?? ""),
        answer: String(qo.answer ?? ""),
        difficulty,
      };
    });

    const fcRaw = Array.isArray(rawPack.flashcards) ? rawPack.flashcards : null;
    const flashcards: FlashcardItem[] = (fcRaw ?? []).map((f, idx) => {
      const fo = (f ?? {}) as Record<string, unknown>;
      return {
        id: fo.id ? String(fo.id) : `fc-${idx + 1}`,
        front: String(fo.front ?? ""),
        back: String(fo.back ?? ""),
        citation: String(fo.citation ?? ""),
        nextReviewAt:
          fo.nextReviewAt === null || fo.nextReviewAt === undefined
            ? null
            : Number(fo.nextReviewAt),
        intervalDays:
          fo.intervalDays === null || fo.intervalDays === undefined
            ? 0
            : Number(fo.intervalDays) || 0,
        reviewCount: Number(fo.reviewCount ?? 0) || 0,
      };
    });

    const hasPq =
      Array.isArray(rawPack.practice_questions) || Array.isArray(rawPack.practiceQuestions);
    const hasConcepts =
      Array.isArray(rawPack.must_know_concepts) || Array.isArray(rawPack.mustKnowConcepts);
    const conceptsRaw = asArray(rawPack.must_know_concepts ?? rawPack.mustKnowConcepts);
    examPack = {
      courseId: String(rawPack.courseId ?? fallback.examPack.courseId),
      title: String(rawPack.title ?? fallback.examPack.title),
      overview: String(rawPack.overview ?? fallback.examPack.overview),
      must_know_concepts: hasConcepts
        ? conceptsRaw.map((mc) => {
            const mo = (mc ?? {}) as Record<string, unknown>;
            return {
              topic: String(mo.topic ?? ""),
              explanation: String(mo.explanation ?? ""),
              citation: String(mo.citation ?? ""),
            };
          })
        : fallback.examPack.must_know_concepts,
      practice_questions: hasPq ? practice_questions : fallback.examPack.practice_questions,
      flashcards: fcRaw !== null ? flashcards : fallback.examPack.flashcards,
    };
  }

  let studyPlan: StudyPlan | null = fallback.studyPlan ?? null;
  if (obj.studyPlan === null) {
    studyPlan = null;
  } else if (obj.studyPlan && typeof obj.studyPlan === "object") {
    const sp = obj.studyPlan as Record<string, unknown>;
    const daysArr = asArray(sp.days).map((d) => {
      const dobj = (d ?? {}) as Record<string, unknown>;
      const prio = String(dobj.priority ?? "Trung bình");
      const priority: StudyPlan["days"][number]["priority"] =
        prio === "Cao" || prio === "Ôn nhẹ" ? prio : "Trung bình";
      return {
        day_label: String(dobj.day_label ?? dobj.dayLabel ?? ""),
        focus_course: String(dobj.focus_course ?? dobj.focusCourse ?? ""),
        morning_task: String(dobj.morning_task ?? dobj.morningTask ?? ""),
        evening_task: String(dobj.evening_task ?? dobj.eveningTask ?? ""),
        priority,
      };
    });
    studyPlan = {
      title: String(sp.title ?? "Lộ trình ôn thi nước rút"),
      strategy_summary: String(sp.strategy_summary ?? sp.strategySummary ?? ""),
      days: daysArr,
      generatedAt: sp.generatedAt ? Number(sp.generatedAt) : undefined,
    };
  }

  return {
    courses,
    slots,
    lessons,
    examPack,
    targetGpa: Number(obj.targetGpa ?? fallback.targetGpa) || fallback.targetGpa,
    totalCreditsGoal:
      Number(obj.totalCreditsGoal ?? fallback.totalCreditsGoal) || fallback.totalCreditsGoal,
    studyPlan,
    lastQuizScore:
      obj.lastQuizScore !== undefined ? Number(obj.lastQuizScore) || 0 : fallback.lastQuizScore ?? 0,
    lastQuizTotal:
      obj.lastQuizTotal !== undefined ? Number(obj.lastQuizTotal) || 0 : fallback.lastQuizTotal ?? 0,
    focusMinutesByCourse:
      obj.focusMinutesByCourse && typeof obj.focusMinutesByCourse === "object"
        ? Object.fromEntries(
            Object.entries(obj.focusMinutesByCourse as Record<string, unknown>).map(([k, v]) => [
              k,
              Number(v) || 0,
            ]),
          )
        : fallback.focusMinutesByCourse ?? {},
    streakDays:
      obj.streakDays !== undefined ? Number(obj.streakDays) || 0 : fallback.streakDays ?? 0,
    lastFocusDate:
      obj.lastFocusDate === null
        ? null
        : typeof obj.lastFocusDate === "string"
          ? obj.lastFocusDate
          : fallback.lastFocusDate ?? null,
  };
}
