export type NavTab = "overview" | "timetable" | "courses" | "review" | "gpa" | "settings";

export type ThemeMode = "system" | "light" | "dark";

export type TranscriptionMode = "speakers" | "vocab";

export interface ExamFocusClip {
  timestamp: string;
  summary: string;
  citation: string;
}

export interface StructuredLessonNote {
  title: string;
  key_points: string[];
  formulas_and_examples: string[];
  lecturer_reminders: string[];
  assignments: string[];
  exam_focus_clips: ExamFocusClip[];
}

export interface Course {
  id: string;
  code: string;
  name: string;
  credits: number;
  lecturer: string;
  room: string;
  color: string;
  grade10: number | null;
  examDate: string | null;
  completed?: boolean;
}

export interface LessonRecord {
  id: string;
  courseId: string;
  title: string;
  recordedAt: string;
  durationSec: number;
  modeUsed: TranscriptionMode;
  transcript: string;
  audioUrl?: string | null;
  examFocusMarkers: string[];
  structuredNote: StructuredLessonNote;
}

export interface BilingualSegment {
  timestamp: string;
  original: string;
  translated: string;
}

export interface ScheduleSlot {
  id: string;
  courseId?: string;
  courseName: string;
  dayOfWeek: number; // 2..8 (2 = Thứ 2, ..., 8 = Chủ nhật)
  startTime: string;
  endTime: string;
  room: string;
  lecturer: string;
}

export interface PracticeQuestion {
  question: string;
  hint: string;
  answer: string;
  difficulty: "Dễ" | "Trung bình" | "Khó";
}

export interface FlashcardItem {
  id?: string;
  front: string;
  back: string;
  citation: string;
  nextReviewAt?: number | null; // epoch ms for 1-3-7 spaced repetition
  intervalDays?: number | null; // 0, 1, 3, or 7
  reviewCount?: number;
}

export interface ExamPack {
  courseId: string;
  title: string;
  overview: string;
  must_know_concepts: Array<{
    topic: string;
    explanation: string;
    citation: string;
  }>;
  practice_questions: PracticeQuestion[];
  flashcards: FlashcardItem[];
}

export interface StudyAppState {
  courses: Course[];
  lessons: LessonRecord[];
  slots: ScheduleSlot[];
  examPack: ExamPack;
  targetGpa: number;
  totalCreditsGoal: number;
  studyPlan?: StudyPlan | null;
  lastQuizScore?: number;
  lastQuizTotal?: number;
  focusMinutesByCourse?: Record<string, number>;
  streakDays?: number;
  lastFocusDate?: string | null;
}

export interface SyncSession {
  token: string;
  username: string;
  lastSyncedAt: number | null;
}

export interface OtaReleaseInfo {
  version: string;
  versionCode: number;
  apkUrl: string;
  releaseNotes: string;
  sizeBytes: number;
  publishedAt: string;
}

export interface TutorMessage {
  id: string;
  question: string;
  answer: string;
  citations: string[];
  followUpQuestions: string[];
  createdAt: number;
}

export interface StudyPlanDay {
  day_label: string;
  focus_course: string;
  morning_task: string;
  evening_task: string;
  priority: "Cao" | "Trung bình" | "Ôn nhẹ";
}

export interface StudyPlan {
  title: string;
  strategy_summary: string;
  days: StudyPlanDay[];
  generatedAt?: number;
}

export interface ApiHealth {
  ok: boolean;
  aiConfigured: boolean;
  d1Configured: boolean;
  r2Configured: boolean;
}
