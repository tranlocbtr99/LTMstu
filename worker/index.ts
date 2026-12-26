import { Hono, type Context } from "hono";
import { cors } from "hono/cors";
import {
  arrayBufferToBase64,
  askCourseTutor,
  extractTimetableFromImage,
  generateExamPack,
  generateExamStudyPlan,
  generateRemedialFlashcards,
  ingestPdfToLessonNotes,
  structureLessonNotes,
  transcribeLectureAudio,
  translateLessonTranscript,
  type TranscriptionModeOption,
} from "./ai/gemini.ts";

export interface Env {
  GEMINI_API_KEY?: string;
  DB?: D1Database;
  MEDIA?: R2Bucket;
  ASSETS?: Fetcher;
  LATEST_APK_VERSION?: string;
  LATEST_APK_VERSION_CODE?: string;
  LATEST_APK_URL?: string;
  LATEST_APK_NOTES?: string;
}

const app = new Hono<{ Bindings: Env }>();

// In-memory fallback for shared packs when local dev runs without D1 bound
const memorySharedPacks = new Map<
  string,
  { code: string; courseName: string; examPack: unknown; createdAt: number }
>();

function generateShareCode(): string {
  const alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  const bytes = crypto.getRandomValues(new Uint8Array(6));
  return [...bytes].map((b) => alphabet[b % alphabet.length]).join("");
}

app.use("/api/*", cors());

// ---- Crypto helpers (Web Crypto API, compatible with 10ms Worker CPU limit) ----
function toHex(bytes: Uint8Array): string {
  return [...bytes].map((b) => b.toString(16).padStart(2, "0")).join("");
}

function randomHex(byteLength = 16): string {
  return toHex(crypto.getRandomValues(new Uint8Array(byteLength)));
}

async function sha256Hex(text: string): Promise<string> {
  const buf = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(text));
  return toHex(new Uint8Array(buf));
}

async function hashSecret(secret: string, saltHex: string): Promise<string> {
  const saltBytes = new Uint8Array(saltHex.match(/.{2}/g)!.map((h) => parseInt(h, 16)));
  const key = await crypto.subtle.importKey(
    "raw",
    new TextEncoder().encode(secret),
    "PBKDF2",
    false,
    ["deriveBits"],
  );
  const bits = await crypto.subtle.deriveBits(
    { name: "PBKDF2", salt: saltBytes, iterations: 100_000, hash: "SHA-256" },
    key,
    256,
  );
  return toHex(new Uint8Array(bits));
}

async function getAuthUser(c: Context<{ Bindings: Env }>): Promise<{ id: string; username: string } | null> {
  if (!c.env.DB) return null;
  const auth = c.req.header("Authorization") ?? "";
  if (!auth.startsWith("Bearer ")) return null;
  const rawToken = auth.slice(7).trim();
  if (!rawToken) return null;
  const tokenHash = await sha256Hex(rawToken);
  const now = Date.now();
  const row = await c.env.DB.prepare(
    `SELECT u.id, u.username FROM sessions s
     JOIN users u ON u.id = s.user_id
     WHERE s.token_hash = ? AND s.expires_at > ?`,
  )
    .bind(tokenHash, now)
    .first<{ id: string; username: string }>();
  return row ?? null;
}

// ---- Health & OTA ----
app.get("/api/health", (c) => {
  return c.json({
    ok: true,
    service: "studyflow-v2",
    aiConfigured: Boolean(c.env.GEMINI_API_KEY),
    d1Configured: Boolean(c.env.DB),
    r2Configured: Boolean(c.env.MEDIA),
  });
});

app.get("/api/ota/latest", async (c) => {
  if (c.env.DB) {
    try {
      const row = await c.env.DB.prepare(
        `SELECT version_name, version_code, apk_url, release_notes, size_bytes, published_at
         FROM app_releases ORDER BY version_code DESC, id DESC LIMIT 1`,
      ).first<{
        version_name: string;
        version_code: number;
        apk_url: string;
        release_notes: string;
        size_bytes: number;
        published_at: string;
      }>();
      if (row) {
        return c.json({
          version: row.version_name,
          versionCode: row.version_code,
          apkUrl: row.apk_url,
          releaseNotes: row.release_notes,
          sizeBytes: row.size_bytes,
          publishedAt: row.published_at,
        });
      }
    } catch {
      // Fall back to env vars if app_releases table is not migrated yet
    }
  }

  return c.json({
    version: c.env.LATEST_APK_VERSION ?? "1.0",
    versionCode: Number(c.env.LATEST_APK_VERSION_CODE ?? "1"),
    apkUrl: c.env.LATEST_APK_URL ?? "",
    releaseNotes:
      c.env.LATEST_APK_NOTES ??
      "Phiên bản StudyFlow v2 hiện tại đã là bản mới nhất.",
    sizeBytes: 0,
    publishedAt: new Date().toISOString(),
  });
});

// ---- Cloud Sync Auth + D1 State ----
app.post("/api/sync/register", async (c) => {
  if (!c.env.DB) {
    return c.json(
      { error: "Chưa gắn D1 database (DB) trên Cloudflare Worker." },
      503,
    );
  }
  const body = await c.req.json<{ username?: string; password?: string; displayName?: string }>();
  const username = (body.username ?? "").trim().toLowerCase();
  const password = body.password ?? "";
  if (username.length < 3 || password.length < 6) {
    return c.json(
      { error: "Tên đăng nhập tối thiểu 3 ký tự và mật khẩu tối thiểu 6 ký tự." },
      400,
    );
  }

  const existing = await c.env.DB.prepare("SELECT id FROM users WHERE username = ?")
    .bind(username)
    .first();
  if (existing) {
    return c.json({ error: "Tên đăng nhập đã tồn tại." }, 409);
  }

  const userId = `u-${randomHex(8)}`;
  const salt = randomHex(16);
  const passwordHash = await hashSecret(password, salt);
  const now = Date.now();

  await c.env.DB.prepare(
    `INSERT INTO users (id, username, password_hash, password_salt, display_name, created_at)
     VALUES (?, ?, ?, ?, ?, ?)`,
  )
    .bind(userId, username, passwordHash, salt, (body.displayName ?? username).trim(), now)
    .run();

  const rawToken = randomHex(24);
  const tokenHash = await sha256Hex(rawToken);
  const expiresAt = now + 30 * 24 * 60 * 60 * 1000;
  await c.env.DB.prepare(
    "INSERT INTO sessions (token_hash, user_id, expires_at) VALUES (?, ?, ?)",
  )
    .bind(tokenHash, userId, expiresAt)
    .run();

  return c.json({ token: rawToken, user: { id: userId, username } }, 201);
});

app.post("/api/sync/login", async (c) => {
  if (!c.env.DB) {
    return c.json({ error: "Chưa gắn D1 database (DB) trên Cloudflare Worker." }, 503);
  }
  const body = await c.req.json<{ username?: string; password?: string }>();
  const username = (body.username ?? "").trim().toLowerCase();
  const password = body.password ?? "";
  const user = await c.env.DB.prepare(
    "SELECT id, username, password_hash, password_salt FROM users WHERE username = ?",
  )
    .bind(username)
    .first<{ id: string; username: string; password_hash: string; password_salt: string }>();

  if (!user) {
    return c.json({ error: "Sai tên đăng nhập hoặc mật khẩu." }, 401);
  }
  const computed = await hashSecret(password, user.password_salt);
  if (computed !== user.password_hash) {
    return c.json({ error: "Sai tên đăng nhập hoặc mật khẩu." }, 401);
  }

  const rawToken = randomHex(24);
  const tokenHash = await sha256Hex(rawToken);
  const expiresAt = Date.now() + 30 * 24 * 60 * 60 * 1000;
  await c.env.DB.prepare(
    "INSERT INTO sessions (token_hash, user_id, expires_at) VALUES (?, ?, ?)",
  )
    .bind(tokenHash, user.id, expiresAt)
    .run();

  return c.json({ token: rawToken, user: { id: user.id, username: user.username } });
});

app.post("/api/sync/logout", async (c) => {
  if (!c.env.DB) return c.json({ ok: true });
  const auth = c.req.header("Authorization") ?? "";
  if (auth.startsWith("Bearer ")) {
    const rawToken = auth.slice(7).trim();
    if (rawToken) {
      const tokenHash = await sha256Hex(rawToken);
      await c.env.DB.prepare("DELETE FROM sessions WHERE token_hash = ?")
        .bind(tokenHash)
        .run();
    }
  }
  return c.json({ ok: true });
});

app.get("/api/sync/state", async (c) => {
  const user = await getAuthUser(c);
  if (!user) return c.json({ error: "Chưa đăng nhập đồng bộ." }, 401);

  const row = await c.env.DB!.prepare(
    "SELECT state_json, updated_at FROM user_sync_state WHERE user_id = ?",
  )
    .bind(user.id)
    .first<{ state_json: string; updated_at: number }>();

  if (!row) {
    return c.json({ exists: false, updatedAt: 0, state: null });
  }
  return c.json({
    exists: true,
    updatedAt: row.updated_at,
    state: JSON.parse(row.state_json),
  });
});

app.put("/api/sync/state", async (c) => {
  const user = await getAuthUser(c);
  if (!user) return c.json({ error: "Chưa đăng nhập đồng bộ." }, 401);

  const body = await c.req.json<{ state?: unknown; updatedAt?: number }>();
  if (!body.state) {
    return c.json({ error: "Thiếu dữ liệu state cần đồng bộ." }, 400);
  }

  const updatedAt = Date.now();
  const serialized = JSON.stringify(body.state);
  if (serialized.length > 2_000_000) {
    return c.json({ error: "Bản đồng bộ vượt quá 2MB." }, 413);
  }

  await c.env.DB!.prepare(
    `INSERT INTO user_sync_state (user_id, state_json, updated_at)
     VALUES (?, ?, ?)
     ON CONFLICT(user_id) DO UPDATE SET state_json = excluded.state_json, updated_at = excluded.updated_at`,
  )
    .bind(user.id, serialized, updatedAt)
    .run();

  return c.json({ ok: true, updatedAt });
});

// ---- AI Endpoints (Gemini Interactions API) ----
function handleAiError(c: Context<{ Bindings: Env }>, error: unknown) {
  const message = error instanceof Error ? error.message : "Unknown AI error";
  if (message === "MISSING_GEMINI_API_KEY") {
    return c.json(
      {
        error: "Chưa cấu hình GEMINI_API_KEY trên Worker.",
        hint: "Tạo file .dev.vars (local) hoặc chạy: npx wrangler secret put GEMINI_API_KEY",
      },
      503,
    );
  }
  console.error("[StudyFlow AI Error]", error);
  return c.json({ error: "Không thể xử lý yêu cầu Gemini API.", detail: message }, 502);
}

app.post("/api/ai/transcribe-lecture", async (c) => {
  try {
    const formData = await c.req.formData();
    const audio = formData.get("audio");
    const boardPhoto = formData.get("boardPhoto");
    const courseId = String(formData.get("courseId") ?? "general");
    const courseName = String(formData.get("courseName") ?? "Bài giảng");
    const modeRaw = String(formData.get("mode") ?? "speakers");
    const mode: TranscriptionModeOption = modeRaw === "vocab" ? "vocab" : "speakers";
    const markersRaw = String(formData.get("examFocusMarkers") ?? "[]");
    const vocabRaw = String(formData.get("customVocabulary") ?? "[]");

    if (!(audio instanceof File)) {
      return c.json({ error: "Thiếu tệp ghi âm (trường audio)." }, 400);
    }

    const maxBytes = 20 * 1024 * 1024;
    if (audio.size > maxBytes) {
      return c.json({ error: "Tệp ghi âm vượt giới hạn 20MB." }, 413);
    }

    let examFocusMarkers: string[] = [];
    let customVocabulary: string[] = [];
    try {
      examFocusMarkers = JSON.parse(markersRaw);
    } catch {
      examFocusMarkers = [];
    }
    try {
      customVocabulary = JSON.parse(vocabRaw);
    } catch {
      customVocabulary = [];
    }

    const buffer = await audio.arrayBuffer();
    const mimeType = audio.type || "audio/webm";
    const lowerMime = mimeType.toLowerCase();
    const audioExt =
      lowerMime.includes("mp4") || lowerMime.includes("m4a")
        ? "m4a"
        : lowerMime.includes("mpeg") || lowerMime.includes("mp3")
          ? "mp3"
          : lowerMime.includes("wav")
            ? "wav"
            : lowerMime.includes("ogg")
              ? "ogg"
              : "webm";
    const audioKey = `lectures/${courseId}/${Date.now()}-${Math.random().toString(36).slice(2, 8)}.${audioExt}`;

    if (c.env.MEDIA) {
      await c.env.MEDIA.put(audioKey, buffer, {
        httpMetadata: { contentType: mimeType },
      });
    }

    const audioBase64 = arrayBufferToBase64(buffer);
    const { transcript, modeUsed } = await transcribeLectureAudio(c.env, {
      audioBase64,
      mimeType,
      mode,
      languageCodes: ["vi"],
      customVocabulary,
    });

    let boardPhotoBase64: string | undefined;
    let boardPhotoMimeType: string | undefined;
    if (boardPhoto instanceof File && boardPhoto.size > 0) {
      if (boardPhoto.size > 10 * 1024 * 1024) {
        return c.json({ error: "Ảnh bảng/slide vượt giới hạn 10MB." }, 413);
      }
      boardPhotoBase64 = arrayBufferToBase64(await boardPhoto.arrayBuffer());
      boardPhotoMimeType = boardPhoto.type || "image/jpeg";
    }

    const structuredNote = await structureLessonNotes(c.env, {
      courseName,
      transcript,
      examFocusMarkers,
      boardPhotoBase64,
      boardPhotoMimeType,
    });

    const lessonId = `lesson-${Date.now()}`;
    if (c.env.DB) {
      try {
        await c.env.DB.prepare(
          `INSERT INTO lessons (id, course_id, title, audio_key, mode, transcript, structured_note_json, exam_focus_markers_json)
           VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
        )
          .bind(
            lessonId,
            courseId,
            structuredNote.title,
            c.env.MEDIA ? audioKey : null,
            modeUsed,
            transcript,
            JSON.stringify(structuredNote),
            JSON.stringify(examFocusMarkers),
          )
          .run();
      } catch (dbErr) {
        console.warn("[StudyFlow D1] Skipped lessons table insert:", dbErr);
      }
    }

    return c.json({
      lessonId,
      audioKey: c.env.MEDIA ? audioKey : null,
      audioUrl: c.env.MEDIA ? `/api/media/${audioKey}` : null,
      modeUsed,
      transcript,
      structuredNote,
      examFocusMarkers,
    });
  } catch (error) {
    return handleAiError(c, error);
  }
});

app.post("/api/ai/summarize-lesson", async (c) => {
  try {
    const body = await c.req.json<{
      courseName?: string;
      transcript?: string;
      examFocusMarkers?: string[];
    }>();

    if (!body.transcript?.trim()) {
      return c.json({ error: "Vui lòng cung cấp nội dung ghi chú hoặc bản chép lời." }, 400);
    }

    const structuredNote = await structureLessonNotes(c.env, {
      courseName: body.courseName || "Môn học",
      transcript: body.transcript,
      examFocusMarkers: body.examFocusMarkers ?? [],
    });

    return c.json({ structuredNote });
  } catch (error) {
    return handleAiError(c, error);
  }
});

// ---- Buzz Upgrade 1: R2 Media Streaming ----
app.get("/api/media/:key{.+}", async (c) => {
  if (!c.env.MEDIA) {
    return c.json({ error: "Chưa gắn R2 bucket (MEDIA) trên Cloudflare Worker." }, 503);
  }
  const key = c.req.param("key");
  if (!key || key.includes("..")) {
    return c.json({ error: "Khoá tệp không hợp lệ." }, 400);
  }
  const object = await c.env.MEDIA.get(key);
  if (!object) {
    return c.json({ error: "Không tìm thấy tệp âm thanh." }, 404);
  }

  const headers = new Headers();
  object.writeHttpMetadata(headers);
  if (!headers.has("Content-Type")) {
    headers.set("Content-Type", "audio/webm");
  }
  headers.set("Accept-Ranges", "bytes");
  headers.set("Cache-Control", "public, max-age=86400");
  return new Response(object.body, { status: 200, headers });
});

// ---- Buzz Upgrade 3: Bilingual Lecture Translation ----
app.post("/api/ai/translate-lesson", async (c) => {
  try {
    const body = await c.req.json<{
      courseName?: string;
      transcript?: string;
      targetLang?: "en" | "vi";
    }>();

    if (!body.transcript?.trim()) {
      return c.json({ error: "Thiếu bản chép lời cần dịch song ngữ." }, 400);
    }

    const targetLang = body.targetLang === "vi" ? "vi" : "en";
    const result = await translateLessonTranscript(c.env, {
      courseName: body.courseName || "Môn học",
      transcript: body.transcript.trim(),
      targetLang,
    });
    return c.json(result);
  } catch (error) {
    return handleAiError(c, error);
  }
});

// ---- Next-Wave Feature 1: Direct PDF Slide & Handout Ingestion ----
app.post("/api/ai/ingest-pdf", async (c) => {
  try {
    const formData = await c.req.formData();
    const pdf = formData.get("pdf");
    const courseId = String(formData.get("courseId") ?? "general");
    const courseName = String(formData.get("courseName") ?? "Môn học");
    const titleRaw = formData.get("title");
    const title = titleRaw ? String(titleRaw).trim() : undefined;

    if (!(pdf instanceof File)) {
      return c.json({ error: "Thiếu tệp PDF bài giảng (trường pdf)." }, 400);
    }
    const maxBytes = 15 * 1024 * 1024;
    if (pdf.size > maxBytes) {
      return c.json({ error: "Tệp PDF vượt giới hạn 15MB." }, 413);
    }

    const pdfBase64 = arrayBufferToBase64(await pdf.arrayBuffer());
    const { structuredNote, summaryText } = await ingestPdfToLessonNotes(c.env, {
      courseName,
      title: title || pdf.name.replace(/\.pdf$/i, ""),
      pdfBase64,
    });

    const lessonId = `lesson-pdf-${Date.now()}`;
    if (c.env.DB) {
      try {
        await c.env.DB.prepare(
          `INSERT INTO lessons (id, course_id, title, audio_key, mode, transcript, structured_note_json, exam_focus_markers_json)
           VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
        )
          .bind(
            lessonId,
            courseId,
            structuredNote.title,
            null,
            "vocab",
            summaryText,
            JSON.stringify(structuredNote),
            "[]",
          )
          .run();
      } catch (dbErr) {
        console.warn("[StudyFlow D1] Skipped PDF lessons table insert:", dbErr);
      }
    }

    return c.json({ lessonId, structuredNote, summaryText });
  } catch (error) {
    return handleAiError(c, error);
  }
});

app.post("/api/ai/ocr-timetable", async (c) => {
  try {
    const formData = await c.req.formData();
    const image = formData.get("image");
    if (!(image instanceof File)) {
      return c.json({ error: "Thiếu ảnh thời khoá biểu (trường image)." }, 400);
    }
    if (image.size > 10 * 1024 * 1024) {
      return c.json({ error: "Ảnh thời khoá biểu vượt giới hạn 10MB." }, 413);
    }

    const buffer = await image.arrayBuffer();
    const imageBase64 = arrayBufferToBase64(buffer);
    const slots = await extractTimetableFromImage(c.env, imageBase64, image.type || "image/png");
    return c.json({ slots });
  } catch (error) {
    return handleAiError(c, error);
  }
});

app.post("/api/ai/generate-exam-pack", async (c) => {
  try {
    const body = await c.req.json<{
      courseName?: string;
      notesSummary?: string;
      lecturerHint?: string;
    }>();

    if (!body.notesSummary?.trim()) {
      return c.json({ error: "Thiếu nội dung ghi chú để đóng gói đề cương ôn thi." }, 400);
    }

    const examPack = await generateExamPack(c.env, {
      courseName: body.courseName || "Môn học",
      notesSummary: body.notesSummary,
      lecturerHint: body.lecturerHint ?? "",
    });

    return c.json({ examPack });
  } catch (error) {
    return handleAiError(c, error);
  }
});

// ---- Feature 1: AI Socratic Course Tutor & Mistake Clinic ----
app.post("/api/ai/ask-course", async (c) => {
  try {
    const body = await c.req.json<{
      courseName?: string;
      question?: string;
      lessonsContext?: string;
    }>();

    if (!body.question?.trim()) {
      return c.json({ error: "Vui lòng nhập câu hỏi cần gia sư AI giải đáp." }, 400);
    }

    const result = await askCourseTutor(c.env, {
      courseName: body.courseName || "Môn học",
      question: body.question.trim(),
      lessonsContext: body.lessonsContext?.trim() || "Chưa có ghi chú bài giảng chi tiết.",
    });

    return c.json(result);
  } catch (error) {
    return handleAiError(c, error);
  }
});

// ---- Next-Wave Feature 1: Direct PDF Slide & Handout Ingestion ----
app.post("/api/ai/ingest-pdf", async (c) => {
  try {
    const formData = await c.req.formData();
    const pdf = formData.get("pdf");
    const courseId = String(formData.get("courseId") ?? "general");
    const courseName = String(formData.get("courseName") ?? "Môn học");
    const titleRaw = formData.get("title");
    const title = titleRaw ? String(titleRaw).trim() : undefined;

    if (!(pdf instanceof File)) {
      return c.json({ error: "Thiếu tệp PDF bài giảng (trường pdf)." }, 400);
    }
    const maxBytes = 15 * 1024 * 1024;
    if (pdf.size > maxBytes) {
      return c.json({ error: "Tệp PDF vượt giới hạn 15MB." }, 413);
    }

    const pdfBase64 = arrayBufferToBase64(await pdf.arrayBuffer());
    const { structuredNote, summaryText } = await ingestPdfToLessonNotes(c.env, {
      courseName,
      title: title || pdf.name.replace(/\.pdf$/i, ""),
      pdfBase64,
    });

    const lessonId = `lesson-pdf-${Date.now()}`;
    if (c.env.DB) {
      try {
        await c.env.DB.prepare(
          `INSERT INTO lessons (id, course_id, title, audio_key, mode, transcript, structured_note_json, exam_focus_markers_json)
           VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
        )
          .bind(
            lessonId,
            courseId,
            structuredNote.title,
            null,
            "vocab",
            summaryText,
            JSON.stringify(structuredNote),
            "[]",
          )
          .run();
      } catch (dbErr) {
        console.warn("[StudyFlow D1] Skipped PDF lessons table insert:", dbErr);
      }
    }

    return c.json({ lessonId, structuredNote, summaryText });
  } catch (error) {
    return handleAiError(c, error);
  }
});

app.post("/api/ai/remediate-mistake", async (c) => {
  try {
    const body = await c.req.json<{
      courseName?: string;
      question?: string;
      correctAnswer?: string;
      studentAnswer?: string;
    }>();

    if (!body.question?.trim() || !body.correctAnswer?.trim()) {
      return c.json({ error: "Thiếu câu hỏi hoặc đáp án chuẩn để tạo flashcard chữa lỗi." }, 400);
    }

    const result = await generateRemedialFlashcards(c.env, {
      courseName: body.courseName || "Môn học",
      question: body.question.trim(),
      correctAnswer: body.correctAnswer.trim(),
      studentAnswer: body.studentAnswer?.trim(),
    });

    return c.json(result);
  } catch (error) {
    return handleAiError(c, error);
  }
});

// ---- Next-Wave Feature 1: Direct PDF Slide & Handout Ingestion ----
app.post("/api/ai/ingest-pdf", async (c) => {
  try {
    const formData = await c.req.formData();
    const pdf = formData.get("pdf");
    const courseId = String(formData.get("courseId") ?? "general");
    const courseName = String(formData.get("courseName") ?? "Môn học");
    const titleRaw = formData.get("title");
    const title = titleRaw ? String(titleRaw).trim() : undefined;

    if (!(pdf instanceof File)) {
      return c.json({ error: "Thiếu tệp PDF bài giảng (trường pdf)." }, 400);
    }
    const maxBytes = 15 * 1024 * 1024;
    if (pdf.size > maxBytes) {
      return c.json({ error: "Tệp PDF vượt giới hạn 15MB." }, 413);
    }

    const pdfBase64 = arrayBufferToBase64(await pdf.arrayBuffer());
    const { structuredNote, summaryText } = await ingestPdfToLessonNotes(c.env, {
      courseName,
      title: title || pdf.name.replace(/\.pdf$/i, ""),
      pdfBase64,
    });

    const lessonId = `lesson-pdf-${Date.now()}`;
    if (c.env.DB) {
      try {
        await c.env.DB.prepare(
          `INSERT INTO lessons (id, course_id, title, audio_key, mode, transcript, structured_note_json, exam_focus_markers_json)
           VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
        )
          .bind(
            lessonId,
            courseId,
            structuredNote.title,
            null,
            "vocab",
            summaryText,
            JSON.stringify(structuredNote),
            "[]",
          )
          .run();
      } catch (dbErr) {
        console.warn("[StudyFlow D1] Skipped PDF lessons table insert:", dbErr);
      }
    }

    return c.json({ lessonId, structuredNote, summaryText });
  } catch (error) {
    return handleAiError(c, error);
  }
});

// ---- Feature 2: Smart Exam Sprint Planner ----
app.post("/api/ai/study-plan", async (c) => {
  try {
    const body = await c.req.json<{
      courses?: Array<{
        code: string;
        name: string;
        credits: number;
        grade10: number | null;
        examDate: string | null;
        daysLeft: number | null;
      }>;
      overdueFlashcards?: number;
      dailyHours?: number;
    }>();

    if (!Array.isArray(body.courses) || body.courses.length === 0) {
      return c.json({ error: "Cần ít nhất 1 môn học để lập lộ trình ôn thi." }, 400);
    }

    const plan = await generateExamStudyPlan(c.env, {
      courses: body.courses,
      overdueFlashcards: Number(body.overdueFlashcards ?? 0) || 0,
      dailyHours: Math.min(12, Math.max(1, Number(body.dailyHours ?? 3) || 3)),
    });

    return c.json(plan);
  } catch (error) {
    return handleAiError(c, error);
  }
});

// ---- Feature 3: Slide & Whiteboard Photo-to-Note Fusion ----
app.post("/api/ai/fuse-board-photo", async (c) => {
  try {
    const formData = await c.req.formData();
    const image = formData.get("image");
    const courseName = String(formData.get("courseName") ?? "Môn học");
    const existingTranscript = String(formData.get("existingTranscript") ?? "");
    const markersRaw = String(formData.get("examFocusMarkers") ?? "[]");

    if (!(image instanceof File)) {
      return c.json({ error: "Thiếu ảnh bảng/slide (trường image)." }, 400);
    }
    if (image.size > 10 * 1024 * 1024) {
      return c.json({ error: "Ảnh bảng/slide vượt giới hạn 10MB." }, 413);
    }

    let examFocusMarkers: string[] = [];
    try {
      examFocusMarkers = JSON.parse(markersRaw);
    } catch {
      examFocusMarkers = [];
    }

    const boardPhotoBase64 = arrayBufferToBase64(await image.arrayBuffer());
    const structuredNote = await structureLessonNotes(c.env, {
      courseName,
      transcript: existingTranscript || "Sinh viên chụp ảnh bảng/slide trên lớp.",
      examFocusMarkers,
      boardPhotoBase64,
      boardPhotoMimeType: image.type || "image/jpeg",
    });

    return c.json({ structuredNote });
  } catch (error) {
    return handleAiError(c, error);
  }
});

// ---- Buzz Upgrade 1: R2 Media Streaming ----
app.get("/api/media/:key{.+}", async (c) => {
  if (!c.env.MEDIA) {
    return c.json({ error: "Chưa gắn R2 bucket (MEDIA) trên Cloudflare Worker." }, 503);
  }
  const key = c.req.param("key");
  if (!key || key.includes("..")) {
    return c.json({ error: "Khoá tệp không hợp lệ." }, 400);
  }
  const object = await c.env.MEDIA.get(key);
  if (!object) {
    return c.json({ error: "Không tìm thấy tệp âm thanh." }, 404);
  }

  const headers = new Headers();
  object.writeHttpMetadata(headers);
  if (!headers.has("Content-Type")) {
    headers.set("Content-Type", "audio/webm");
  }
  headers.set("Accept-Ranges", "bytes");
  headers.set("Cache-Control", "public, max-age=86400");
  return new Response(object.body, { status: 200, headers });
});

// ---- Buzz Upgrade 3: Bilingual Lecture Translation ----
app.post("/api/ai/translate-lesson", async (c) => {
  try {
    const body = await c.req.json<{
      courseName?: string;
      transcript?: string;
      targetLang?: "en" | "vi";
    }>();

    if (!body.transcript?.trim()) {
      return c.json({ error: "Thiếu bản chép lời cần dịch song ngữ." }, 400);
    }

    const targetLang = body.targetLang === "vi" ? "vi" : "en";
    const result = await translateLessonTranscript(c.env, {
      courseName: body.courseName || "Môn học",
      transcript: body.transcript.trim(),
      targetLang,
    });
    return c.json(result);
  } catch (error) {
    return handleAiError(c, error);
  }
});

// ---- Next-Wave Feature 1: Direct PDF Slide & Handout Ingestion ----
app.post("/api/ai/ingest-pdf", async (c) => {
  try {
    const formData = await c.req.formData();
    const pdf = formData.get("pdf");
    const courseId = String(formData.get("courseId") ?? "general");
    const courseName = String(formData.get("courseName") ?? "Môn học");
    const titleRaw = formData.get("title");
    const title = titleRaw ? String(titleRaw).trim() : undefined;

    if (!(pdf instanceof File)) {
      return c.json({ error: "Thiếu tệp PDF bài giảng (trường pdf)." }, 400);
    }
    const maxBytes = 15 * 1024 * 1024;
    if (pdf.size > maxBytes) {
      return c.json({ error: "Tệp PDF vượt giới hạn 15MB." }, 413);
    }

    const pdfBase64 = arrayBufferToBase64(await pdf.arrayBuffer());
    const { structuredNote, summaryText } = await ingestPdfToLessonNotes(c.env, {
      courseName,
      title: title || pdf.name.replace(/\.pdf$/i, ""),
      pdfBase64,
    });

    const lessonId = `lesson-pdf-${Date.now()}`;
    if (c.env.DB) {
      try {
        await c.env.DB.prepare(
          `INSERT INTO lessons (id, course_id, title, audio_key, mode, transcript, structured_note_json, exam_focus_markers_json)
           VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
        )
          .bind(
            lessonId,
            courseId,
            structuredNote.title,
            null,
            "vocab",
            summaryText,
            JSON.stringify(structuredNote),
            "[]",
          )
          .run();
      } catch (dbErr) {
        console.warn("[StudyFlow D1] Skipped PDF lessons table insert:", dbErr);
      }
    }

    return c.json({ lessonId, structuredNote, summaryText });
  } catch (error) {
    return handleAiError(c, error);
  }
});

// ---- Feature 5: One-Tap Class Study Pack Sharing ----
app.post("/api/share/pack", async (c) => {
  try {
    const body = await c.req.json<{ courseName?: string; examPack?: unknown }>();
    if (!body.examPack || typeof body.examPack !== "object") {
      return c.json({ error: "Thiếu dữ liệu đề cương cần chia sẻ." }, 400);
    }

    const serialized = JSON.stringify(body.examPack);
    if (serialized.length > 500_000) {
      return c.json({ error: "Bộ đề cương vượt quá giới hạn 500KB." }, 413);
    }

    const courseName = (body.courseName || "Bộ ôn thi StudyFlow").trim();
    const createdAt = Date.now();
    let code = generateShareCode();

    if (c.env.DB) {
      let inserted = false;
      for (let attempt = 0; attempt < 3; attempt++) {
        code = generateShareCode();
        try {
          await c.env.DB.prepare(
            `INSERT INTO shared_packs (code, course_name, pack_json, created_at)
             VALUES (?, ?, ?, ?)`,
          )
            .bind(code, courseName, serialized, createdAt)
            .run();
          inserted = true;
          break;
        } catch (dbErr) {
          const msg = dbErr instanceof Error ? dbErr.message : String(dbErr);
          if (msg.includes("UNIQUE") || msg.includes("PRIMARY KEY")) {
            continue;
          }
          console.warn("[StudyFlow D1] shared_packs insert fallback to memory:", dbErr);
          break;
        }
      }
      if (!inserted) {
        memorySharedPacks.set(code, { code, courseName, examPack: body.examPack, createdAt });
      }
    } else {
      while (memorySharedPacks.has(code)) {
        code = generateShareCode();
      }
      memorySharedPacks.set(code, { code, courseName, examPack: body.examPack, createdAt });
    }

    const origin = new URL(c.req.url).origin;
    return c.json({ code, shareUrl: `${origin}/?share=${code}` }, 201);
  } catch (error) {
    return c.json(
      {
        error: "Không thể tạo mã chia sẻ đề cương.",
        detail: error instanceof Error ? error.message : String(error),
      },
      500,
    );
  }
});

app.get("/api/share/:code", async (c) => {
  const code = (c.req.param("code") ?? "").trim().toUpperCase();
  if (!code) return c.json({ error: "Mã chia sẻ không hợp lệ." }, 400);

  if (c.env.DB) {
    try {
      const row = await c.env.DB.prepare(
        "SELECT code, course_name, pack_json, created_at FROM shared_packs WHERE code = ?",
      )
        .bind(code)
        .first<{ code: string; course_name: string; pack_json: string; created_at: number }>();
      if (row) {
        return c.json({
          code: row.code,
          courseName: row.course_name,
          examPack: JSON.parse(row.pack_json),
          createdAt: row.created_at,
        });
      }
    } catch {
      // Fall through to memory map if table not yet migrated
    }
  }

  const mem = memorySharedPacks.get(code);
  if (mem) {
    return c.json(mem);
  }
  return c.json({ error: `Không tìm thấy bộ đề cương với mã ${code}.` }, 404);
});

app.all("*", async (c) => {
  if (c.env.ASSETS) {
    return c.env.ASSETS.fetch(c.req.raw);
  }
  return c.text("StudyFlow v2 API is running. Run `npm run build` for static assets.", 200);
});

export default app;
