import { GoogleGenAI } from "@google/genai";

export interface GeminiEnv {
  GEMINI_API_KEY?: string;
}

export type TranscriptionModeOption = "speakers" | "vocab";

export interface StructuredLessonNote {
  title: string;
  key_points: string[];
  formulas_and_examples: string[];
  lecturer_reminders: string[];
  assignments: string[];
  exam_focus_clips: Array<{
    timestamp: string;
    summary: string;
    citation: string;
  }>;
}

export interface TimetableSlotParsed {
  course_name: string;
  day_of_week: number;
  start_time: string;
  end_time: string;
  room: string;
  lecturer: string;
}

export interface ExamPackResult {
  title: string;
  overview: string;
  must_know_concepts: Array<{
    topic: string;
    explanation: string;
    citation: string;
  }>;
  practice_questions: Array<{
    question: string;
    hint: string;
    answer: string;
    difficulty: "Dễ" | "Trung bình" | "Khó";
  }>;
  flashcards: Array<{
    front: string;
    back: string;
    citation: string;
  }>;
}

export interface CourseTutorResponse {
  answer: string;
  citations: string[];
  follow_up_questions: string[];
}

export interface RemedialFlashcardsResponse {
  flashcards: Array<{
    front: string;
    back: string;
    citation: string;
  }>;
}

export interface StudyPlanResponse {
  title: string;
  strategy_summary: string;
  days: Array<{
    day_label: string;
    focus_course: string;
    morning_task: string;
    evening_task: string;
    priority: "Cao" | "Trung bình" | "Ôn nhẹ";
  }>;
}

export interface TranslateLessonResponse {
  target_lang: "en" | "vi";
  segments: Array<{
    timestamp: string;
    original: string;
    translated: string;
  }>;
}

export const LESSON_NOTE_SCHEMA = {
  type: "object",
  properties: {
    title: { type: "string", description: "Tiêu đề ngắn gọn của buổi học" },
    key_points: {
      type: "array",
      items: { type: "string" },
      description: "Các ý chính quan trọng nhất bám sát bản chép lời và ảnh bảng/slide (nếu có)",
    },
    formulas_and_examples: {
      type: "array",
      items: { type: "string" },
      description: "Công thức, định lý, sơ đồ hoặc ví dụ minh hoạ trong bài giảng và ảnh bảng/slide",
    },
    lecturer_reminders: {
      type: "array",
      items: { type: "string" },
      description: "Lưu ý, dặn dò của giảng viên về bài kiểm tra hoặc thi cử",
    },
    assignments: {
      type: "array",
      items: { type: "string" },
      description: "Bài tập về nhà hoặc deadline được nhắc tới",
    },
    exam_focus_clips: {
      type: "array",
      items: {
        type: "object",
        properties: {
          timestamp: { type: "string" },
          summary: { type: "string" },
          citation: { type: "string" },
        },
        required: ["timestamp", "summary", "citation"],
      },
      description: "Các đoạn gắn với mốc Trọng tâm thi của sinh viên",
    },
  },
  required: [
    "title",
    "key_points",
    "formulas_and_examples",
    "lecturer_reminders",
    "assignments",
    "exam_focus_clips",
  ],
};

export const TIMETABLE_OCR_SCHEMA = {
  type: "object",
  properties: {
    slots: {
      type: "array",
      items: {
        type: "object",
        properties: {
          course_name: { type: "string" },
          day_of_week: {
            type: "integer",
            description: "2 = Thứ 2, ..., 7 = Thứ 7, 8 = Chủ nhật",
          },
          start_time: { type: "string", description: "HH:mm" },
          end_time: { type: "string", description: "HH:mm" },
          room: { type: "string" },
          lecturer: { type: "string" },
        },
        required: ["course_name", "day_of_week", "start_time", "end_time", "room", "lecturer"],
      },
    },
  },
  required: ["slots"],
};

export const EXAM_PACK_SCHEMA = {
  type: "object",
  properties: {
    title: { type: "string" },
    overview: { type: "string" },
    must_know_concepts: {
      type: "array",
      items: {
        type: "object",
        properties: {
          topic: { type: "string" },
          explanation: { type: "string" },
          citation: { type: "string" },
        },
        required: ["topic", "explanation", "citation"],
      },
    },
    practice_questions: {
      type: "array",
      items: {
        type: "object",
        properties: {
          question: { type: "string" },
          hint: { type: "string" },
          answer: { type: "string" },
          difficulty: { type: "string", enum: ["Dễ", "Trung bình", "Khó"] },
        },
        required: ["question", "hint", "answer", "difficulty"],
      },
    },
    flashcards: {
      type: "array",
      items: {
        type: "object",
        properties: {
          front: { type: "string" },
          back: { type: "string" },
          citation: { type: "string" },
        },
        required: ["front", "back", "citation"],
      },
    },
  },
  required: ["title", "overview", "must_know_concepts", "practice_questions", "flashcards"],
};

export const COURSE_TUTOR_SCHEMA = {
  type: "object",
  properties: {
    answer: {
      type: "string",
      description: "Câu trả lời sư phạm súc tích, bám sát ghi chú bài giảng của sinh viên",
    },
    citations: {
      type: "array",
      items: { type: "string" },
      description: "Danh sách trích dẫn nguồn từ bài giảng (vd: [Buổi 7, 08:14])",
    },
    follow_up_questions: {
      type: "array",
      items: { type: "string" },
      description: "2-3 câu hỏi gợi mở Socratic để sinh viên tự kiểm tra hiểu sâu",
    },
  },
  required: ["answer", "citations", "follow_up_questions"],
};

export const REMEDIAL_FLASHCARDS_SCHEMA = {
  type: "object",
  properties: {
    flashcards: {
      type: "array",
      items: {
        type: "object",
        properties: {
          front: { type: "string" },
          back: { type: "string" },
          citation: { type: "string" },
        },
        required: ["front", "back", "citation"],
      },
      description: "Đúng 2 flashcard chữa lỗi tập trung vào lỗ hổng kiến thức vừa sai",
    },
  },
  required: ["flashcards"],
};

export const STUDY_PLAN_SCHEMA = {
  type: "object",
  properties: {
    title: { type: "string" },
    strategy_summary: { type: "string" },
    days: {
      type: "array",
      items: {
        type: "object",
        properties: {
          day_label: { type: "string" },
          focus_course: { type: "string" },
          morning_task: { type: "string" },
          evening_task: { type: "string" },
          priority: { type: "string", enum: ["Cao", "Trung bình", "Ôn nhẹ"] },
        },
        required: ["day_label", "focus_course", "morning_task", "evening_task", "priority"],
      },
    },
  },
  required: ["title", "strategy_summary", "days"],
};

export const TRANSLATE_LESSON_SCHEMA = {
  type: "object",
  properties: {
    target_lang: { type: "string", enum: ["en", "vi"] },
    segments: {
      type: "array",
      items: {
        type: "object",
        properties: {
          timestamp: { type: "string", description: "Mốc thời gian giữ nguyên (vd: 08:14)" },
          original: { type: "string", description: "Đoạn gốc" },
          translated: { type: "string", description: "Bản dịch chuẩn thuật ngữ chuyên ngành" },
        },
        required: ["timestamp", "original", "translated"],
      },
    },
  },
  required: ["target_lang", "segments"],
};

export function createGeminiClient(env: GeminiEnv, apiVersion: "v1" | "v1beta" = "v1") {
  if (!env.GEMINI_API_KEY) {
    throw new Error("MISSING_GEMINI_API_KEY");
  }
  return new GoogleGenAI({
    apiKey: env.GEMINI_API_KEY,
    httpOptions: { apiVersion },
  });
}

export function arrayBufferToBase64(buffer: ArrayBuffer): string {
  const bytes = new Uint8Array(buffer);
  const chunkSize = 0x8000;
  let binary = "";
  for (let i = 0; i < bytes.length; i += chunkSize) {
    const chunk = bytes.subarray(i, i + chunkSize);
    binary += String.fromCharCode(...chunk);
  }
  return btoa(binary);
}

function safeParseJson<T>(raw: string | null | undefined, fallback: T): T {
  if (!raw) return fallback;
  try {
    return JSON.parse(raw) as T;
  } catch {
    return fallback;
  }
}

export interface TranscribeLectureInput {
  audioBase64: string;
  mimeType: string;
  mode: TranscriptionModeOption;
  languageCodes?: string[];
  customVocabulary?: string[];
}

export async function transcribeLectureAudio(env: GeminiEnv, input: TranscribeLectureInput) {
  const ai = createGeminiClient(env, "v1beta");
  const cleanVocab = (input.customVocabulary ?? [])
    .map((term) => term.trim())
    .filter(Boolean)
    .slice(0, 100);

  // Per gemini-transcribe-1 rules: custom_vocabulary MUST NOT be combined with
  // speaker diarization or word-level timestamps in the same request.
  const transcriptionConfig =
    input.mode === "vocab" && cleanVocab.length > 0
      ? {
          language_codes: input.languageCodes ?? ["vi"],
          custom_vocabulary: cleanVocab,
        }
      : {
          language_codes: input.languageCodes ?? ["vi"],
          mode: {
            type: "verbatim" as const,
            diarization_mode: "speaker",
            timestamp_granularities: ["word"],
          },
        };

  const interaction = await ai.interactions.create({
    model: "gemini-transcribe-1",
    input: [
      {
        type: "audio",
        data: input.audioBase64,
        mime_type: input.mimeType || "audio/webm",
      },
    ],
    generation_config: {
      transcription_config: transcriptionConfig,
    },
  });

  return {
    transcript: interaction.output_text ?? "",
    modeUsed: input.mode === "vocab" && cleanVocab.length > 0 ? "vocab" : "speakers",
  };
}

export async function structureLessonNotes(
  env: GeminiEnv,
  params: {
    courseName: string;
    transcript: string;
    examFocusMarkers: string[];
    boardPhotoBase64?: string;
    boardPhotoMimeType?: string;
  },
): Promise<StructuredLessonNote> {
  const ai = createGeminiClient(env, "v1");
  const textPrompt = [
    `Môn học: ${params.courseName}`,
    `Các mốc 'Trọng tâm thi' sinh viên đã đánh dấu: ${
      params.examFocusMarkers.length ? params.examFocusMarkers.join(", ") : "Không có"
    }`,
    params.boardPhotoBase64
      ? "Sinh viên có đính kèm ảnh bảng/slide: hãy đọc kỹ mọi công thức toán, biểu đồ, bảng biểu trên ảnh và tích hợp chính xác vào `formulas_and_examples` và `key_points`."
      : "",
    `Nội dung bản chép lời / ghi chú:\n${params.transcript}`,
  ]
    .filter(Boolean)
    .join("\n\n");

  const input = params.boardPhotoBase64
    ? [
        { type: "text" as const, text: textPrompt },
        {
          type: "image" as const,
          data: params.boardPhotoBase64,
          mime_type: params.boardPhotoMimeType || "image/jpeg",
        },
      ]
    : textPrompt;

  const interaction = await ai.interactions.create({
    model: "gemini-helium",
    system_instruction:
      "Bạn là trợ giảng đại học xuất sắc. Hãy chuyển bản chép lời/ghi chú (kèm ảnh bảng/slide nếu có) thành bộ ghi chú ôn thi tiếng Việt súc tích, có cấu trúc, tuyệt đối bám sát nội dung nguồn và không bịa đặt. Giữ nguyên thuật ngữ chuyên ngành và gắn mốc thời gian tương ứng với các dấu 'Trọng tâm thi' nếu có.",
    input,
    response_format: {
      type: "text",
      mime_type: "application/json",
      schema: LESSON_NOTE_SCHEMA,
    },
  });

  return safeParseJson<StructuredLessonNote>(interaction.output_text, {
    title: `Ghi chú — ${params.courseName}`,
    key_points: [],
    formulas_and_examples: [],
    lecturer_reminders: [],
    assignments: [],
    exam_focus_clips: [],
  });
}

export async function extractTimetableFromImage(
  env: GeminiEnv,
  imageBase64: string,
  mimeType: string,
): Promise<TimetableSlotParsed[]> {
  const ai = createGeminiClient(env, "v1");
  const interaction = await ai.interactions.create({
    model: "gemini-helium",
    system_instruction:
      "Bạn là công cụ OCR thời khoá biểu đại học Việt Nam. Trích xuất chính xác từng buổi học thành JSON. day_of_week: 2..7 cho Thứ 2..Thứ 7, 8 cho Chủ nhật.",
    input: [
      {
        type: "text",
        text: "Hãy đọc ảnh thời khoá biểu sau và trả về toàn bộ các lớp học theo đúng schema JSON.",
      },
      {
        type: "image",
        data: imageBase64,
        mime_type: mimeType || "image/png",
      },
    ],
    response_format: {
      type: "text",
      mime_type: "application/json",
      schema: TIMETABLE_OCR_SCHEMA,
    },
  });

  const parsed = safeParseJson<{ slots: TimetableSlotParsed[] }>(interaction.output_text, {
    slots: [],
  });
  return parsed.slots ?? [];
}

export async function generateExamPack(
  env: GeminiEnv,
  params: {
    courseName: string;
    notesSummary: string;
    lecturerHint: string;
  },
): Promise<ExamPackResult> {
  const ai = createGeminiClient(env, "v1");
  const interaction = await ai.interactions.create({
    model: "gemini-helium",
    system_instruction:
      "Bạn là chuyên gia soạn đề cương ôn thi đại học. Chỉ sử dụng thông tin có trong ghi chú sinh viên cung cấp, gắn trích dẫn nguồn rõ ràng (ví dụ [Buổi 1] hoặc [Trọng tâm 04:12]) để tránh ảo giác. Tạo bộ kiến thức cốt lõi, câu hỏi luyện tập và flashcard súc tích.",
    input: [
      `Môn học: ${params.courseName}`,
      `Gợi ý / đề cương giảng viên: ${params.lecturerHint || "Ôn tập toàn bộ nội dung trọng tâm"}`,
      `Tổng hợp ghi chú:\n${params.notesSummary}`,
    ].join("\n\n"),
    response_format: {
      type: "text",
      mime_type: "application/json",
      schema: EXAM_PACK_SCHEMA,
    },
  });

  return safeParseJson<ExamPackResult>(interaction.output_text, {
    title: `Bộ ôn thi — ${params.courseName}`,
    overview: "",
    must_know_concepts: [],
    practice_questions: [],
    flashcards: [],
  });
}

export async function askCourseTutor(
  env: GeminiEnv,
  params: {
    courseName: string;
    question: string;
    lessonsContext: string;
  },
): Promise<CourseTutorResponse> {
  const ai = createGeminiClient(env, "v1");
  const interaction = await ai.interactions.create({
    model: "gemini-helium",
    system_instruction:
      "Bạn là gia sư đại học theo phương pháp Socratic. Trả lời câu hỏi sinh viên rõ ràng, súc tích bằng tiếng Việt, CHỈ bám sát nội dung ghi chú bài giảng được cung cấp và trích dẫn nguồn cụ thể (ví dụ [Buổi 7, 08:14]). Nếu ghi chú không đề cập, hãy nói rõ. Đề xuất 2-3 câu hỏi gợi mở tiếp theo.",
    input: [
      `Môn học: ${params.courseName}`,
      `Câu hỏi của sinh viên: ${params.question}`,
      `Ngữ cảnh bài giảng đã ghi:\n${params.lessonsContext}`,
    ].join("\n\n"),
    response_format: {
      type: "text",
      mime_type: "application/json",
      schema: COURSE_TUTOR_SCHEMA,
    },
  });

  return safeParseJson<CourseTutorResponse>(interaction.output_text, {
    answer: "Chưa đủ dữ liệu trong bài giảng để trả lời câu hỏi này.",
    citations: [],
    follow_up_questions: [],
  });
}

export async function generateRemedialFlashcards(
  env: GeminiEnv,
  params: {
    courseName: string;
    question: string;
    correctAnswer: string;
    studentAnswer?: string;
  },
): Promise<RemedialFlashcardsResponse> {
  const ai = createGeminiClient(env, "v1");
  const interaction = await ai.interactions.create({
    model: "gemini-helium",
    system_instruction:
      "Bạn là chuyên gia sư phạm đại học. Sinh viên vừa trả lời chưa vững một câu luyện tập. Hãy tạo ĐÚNG 2 flashcard ngắn gọn, sắc bén để lấp đúng lỗ hổng kiến thức đó (gắn citation như [Chữa lỗi Quiz]).",
    input: [
      `Môn học: ${params.courseName}`,
      `Câu hỏi bị sai: ${params.question}`,
      `Đáp án chuẩn: ${params.correctAnswer}`,
      params.studentAnswer ? `Bài làm của sinh viên: ${params.studentAnswer}` : "",
    ]
      .filter(Boolean)
      .join("\n\n"),
    response_format: {
      type: "text",
      mime_type: "application/json",
      schema: REMEDIAL_FLASHCARDS_SCHEMA,
    },
  });

  const parsed = safeParseJson<RemedialFlashcardsResponse>(interaction.output_text, {
    flashcards: [],
  });
  return { flashcards: (parsed.flashcards ?? []).slice(0, 2) };
}

export async function generateExamStudyPlan(
  env: GeminiEnv,
  params: {
    courses: Array<{
      code: string;
      name: string;
      credits: number;
      grade10: number | null;
      examDate: string | null;
      daysLeft: number | null;
    }>;
    overdueFlashcards: number;
    dailyHours: number;
  },
): Promise<StudyPlanResponse> {
  const ai = createGeminiClient(env, "v1");
  const interaction = await ai.interactions.create({
    model: "gemini-helium",
    system_instruction:
      "Bạn là cố vấn học tập đại học Việt Nam. Hãy lập lộ trình ôn thi nước rút 5–7 ngày thực tế, ưu tiên môn thi sớm nhất (daysLeft nhỏ nhất), nhiều tín chỉ và điểm hiện tại thấp hơn. Lồng ghép ôn thẻ Flashcard đến hạn vào khung giờ sáng/tối.",
    input: [
      `Quỹ thời gian mỗi ngày: ${params.dailyHours} giờ`,
      `Số thẻ Flashcard đang đến hạn ôn: ${params.overdueFlashcards}`,
      `Danh sách học phần:\n${JSON.stringify(params.courses, null, 2)}`,
    ].join("\n\n"),
    response_format: {
      type: "text",
      mime_type: "application/json",
      schema: STUDY_PLAN_SCHEMA,
    },
  });

  return safeParseJson<StudyPlanResponse>(interaction.output_text, {
    title: "Lộ trình ôn thi nước rút",
    strategy_summary: "Ưu tiên các môn thi gần nhất và có trọng số tín chỉ cao.",
    days: [],
  });
}

export async function translateLessonTranscript(
  env: GeminiEnv,
  params: {
    courseName: string;
    transcript: string;
    targetLang: "en" | "vi";
  },
): Promise<TranslateLessonResponse> {
  const ai = createGeminiClient(env, "v1");
  const targetLabel = params.targetLang === "en" ? "Tiếng Anh học thuật (English)" : "Tiếng Việt học thuật (Vietnamese)";
  const interaction = await ai.interactions.create({
    model: "gemini-helium",
    system_instruction:
      "Bạn là biên dịch viên học thuật đại học song ngữ Anh–Việt. Tách bản chép lời theo từng mốc thời gian (giữ nguyên timestamp như 08:14 nếu có, hoặc 00:00 nếu không có) và dịch chuẩn xác thuật ngữ chuyên ngành sang ngôn ngữ đích, tuyệt đối không bỏ sót ý.",
    input: [
      `Môn học: ${params.courseName}`,
      `Ngôn ngữ đích: ${targetLabel} (${params.targetLang})`,
      `Bản chép lời gốc:\n${params.transcript}`,
    ].join("\n\n"),
    response_format: {
      type: "text",
      mime_type: "application/json",
      schema: TRANSLATE_LESSON_SCHEMA,
    },
  });

  const parsed = safeParseJson<TranslateLessonResponse>(interaction.output_text, {
    target_lang: params.targetLang,
    segments: [],
  });
  return {
    target_lang: params.targetLang,
    segments: parsed.segments ?? [],
  };
}

export async function ingestPdfToLessonNotes(
  env: GeminiEnv,
  params: {
    courseName: string;
    title?: string;
    pdfBase64: string;
  },
): Promise<{ structuredNote: StructuredLessonNote; summaryText: string }> {
  const ai = createGeminiClient(env, "v1");
  const interaction = await ai.interactions.create({
    model: "gemini-helium",
    system_instruction:
      "Bạn là trợ giảng đại học Việt Nam xuất sắc. Hãy đọc kỹ tài liệu PDF (slide bài giảng, đề cương hoặc handout) và trích xuất bộ ghi chú ôn thi tiếng Việt có cấu trúc, giữ nguyên chính xác các công thức toán, định lý, ví dụ và bài tập quan trọng, tuyệt đối không bịa đặt.",
    input: [
      {
        type: "text",
        text: [
          `Môn học: ${params.courseName}`,
          params.title ? `Tên tài liệu: ${params.title}` : "",
          "Hãy phân tích toàn bộ nội dung PDF đính kèm và trả về đúng schema JSON StructuredLessonNote.",
        ]
          .filter(Boolean)
          .join("\n"),
      },
      {
        type: "document",
        data: params.pdfBase64,
        mime_type: "application/pdf",
      },
    ],
    response_format: {
      type: "text",
      mime_type: "application/json",
      schema: LESSON_NOTE_SCHEMA,
    },
  });

  const structuredNote = safeParseJson<StructuredLessonNote>(interaction.output_text, {
    title: params.title || `Tài liệu PDF — ${params.courseName}`,
    key_points: [],
    formulas_and_examples: [],
    lecturer_reminders: [],
    assignments: [],
    exam_focus_clips: [],
  });

  const summaryText = [
    `[PDF] ${structuredNote.title}`,
    ...structuredNote.key_points.map((k, i) => `[00:${String(i * 10).padStart(2, "0")}] ${k}`),
    ...structuredNote.formulas_and_examples.map((f) => `[Công thức] ${f}`),
  ].join("\n");

  return { structuredNote, summaryText };
}
