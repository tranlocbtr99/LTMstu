import { useEffect, useRef, useState } from "react";
import { motion, AnimatePresence } from "framer-motion";
import {
  Mic,
  Square,
  Upload,
  Flag,
  Sparkles,
  FileAudio,
  X,
  Loader2,
  Users,
  BookOpenText,
  ImagePlus,
  RefreshCw,
  CheckCircle2,
  AlertCircle,
} from "lucide-react";
import { toast } from "sonner";
import type { Course, LessonRecord, TranscriptionMode } from "../types";
import { formatDuration } from "../data/seed";

interface QueueItem {
  id: string;
  file: File;
  status: "pending" | "processing" | "done" | "error";
  errorMsg?: string;
}

interface StudioRecorderProps {
  open: boolean;
  onClose: () => void;
  courses: Course[];
  defaultCourseId?: string;
  onLessonCreated: (lesson: LessonRecord) => void;
}

export function StudioRecorder({
  open,
  onClose,
  courses,
  defaultCourseId,
  onLessonCreated,
}: StudioRecorderProps) {
  const [courseId, setCourseId] = useState(defaultCourseId || courses[0]?.id || "general");
  const [mode, setMode] = useState<TranscriptionMode>("speakers");
  const [vocabInput, setVocabInput] = useState("WACC, NPV, IRR, EBITDA");
  const [recording, setRecording] = useState(false);
  const [elapsedSec, setElapsedSec] = useState(0);
  const [markers, setMarkers] = useState<string[]>([]);
  const [audioBlob, setAudioBlob] = useState<Blob | null>(null);
  const [audioName, setAudioName] = useState<string>("");
  const [batchQueue, setBatchQueue] = useState<QueueItem[]>([]);
  const [manualText, setManualText] = useState("");
  const [boardPhoto, setBoardPhoto] = useState<File | null>(null);
  const [boardPreviewUrl, setBoardPreviewUrl] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [inputTab, setInputTab] = useState<"audio" | "text">("audio");

  const mediaRecorderRef = useRef<MediaRecorder | null>(null);
  const chunksRef = useRef<Blob[]>([]);
  const timerRef = useRef<number | null>(null);

  useEffect(() => {
    if (open) {
      setCourseId(defaultCourseId || courses[0]?.id || "general");
      setElapsedSec(0);
      setMarkers([]);
      setAudioBlob(null);
      setAudioName("");
      setBatchQueue([]);
      setManualText("");
      setBoardPhoto(null);
      setBoardPreviewUrl(null);
      setRecording(false);
    }
    // Intentionally omit `courses` so background sync/edits never wipe an active recording modal.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open, defaultCourseId]);

  useEffect(() => {
    return () => {
      if (boardPreviewUrl) URL.revokeObjectURL(boardPreviewUrl);
    };
  }, [boardPreviewUrl]);

  function handleSelectBoardPhoto(file: File | null) {
    if (boardPreviewUrl) URL.revokeObjectURL(boardPreviewUrl);
    if (!file) {
      setBoardPhoto(null);
      setBoardPreviewUrl(null);
      return;
    }
    setBoardPhoto(file);
    setBoardPreviewUrl(URL.createObjectURL(file));
    toast.success(`Đã đính kèm ảnh bảng/slide: ${file.name}`);
  }

  useEffect(() => {
    if (recording) {
      timerRef.current = window.setInterval(() => {
        setElapsedSec((prev) => prev + 1);
      }, 1000);
    } else if (timerRef.current) {
      clearInterval(timerRef.current);
      timerRef.current = null;
    }
    return () => {
      if (timerRef.current) clearInterval(timerRef.current);
    };
  }, [recording]);

  async function startRecording() {
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      const mimeType = MediaRecorder.isTypeSupported("audio/webm;codecs=opus")
        ? "audio/webm;codecs=opus"
        : "audio/webm";
      const recorder = new MediaRecorder(stream, { mimeType });
      chunksRef.current = [];

      recorder.ondataavailable = (ev) => {
        if (ev.data.size > 0) chunksRef.current.push(ev.data);
      };

      recorder.onstop = () => {
        const blob = new Blob(chunksRef.current, { type: "audio/webm" });
        setAudioBlob(blob);
        setAudioName(`ghi-am-${formatDuration(elapsedSec).replace(":", "-")}.webm`);
        stream.getTracks().forEach((t) => t.stop());
      };

      mediaRecorderRef.current = recorder;
      recorder.start(250);
      setElapsedSec(0);
      setMarkers([]);
      setAudioBlob(null);
      setRecording(true);
    } catch {
      toast.error("Không thể truy cập micro. Hãy cấp quyền hoặc tải lên tệp ghi âm có sẵn.");
    }
  }

  function stopRecording() {
    if (mediaRecorderRef.current && recording) {
      mediaRecorderRef.current.stop();
      setRecording(false);
    }
  }

  function addExamFocusMarker() {
    const stamp = formatDuration(elapsedSec);
    setMarkers((prev) => (prev.includes(stamp) ? prev : [...prev, stamp]));
    toast.success(`Đã đánh dấu Trọng tâm thi tại ${stamp}`);
  }

  async function transcribeSingleBlob(
    blob: Blob,
    filename: string,
    courseName: string,
    durationSec: number,
  ): Promise<LessonRecord> {
    const formData = new FormData();
    formData.append("audio", blob, filename || "lecture.webm");
    formData.append("courseId", courseId);
    formData.append("courseName", courseName);
    formData.append("mode", mode);
    formData.append("examFocusMarkers", JSON.stringify(markers));
    const vocabList = vocabInput
      .split(",")
      .map((s) => s.trim())
      .filter(Boolean);
    formData.append("customVocabulary", JSON.stringify(vocabList));
    if (boardPhoto) {
      formData.append("boardPhoto", boardPhoto, boardPhoto.name);
    }

    const res = await fetch("/api/ai/transcribe-lecture", {
      method: "POST",
      body: formData,
    });
    const data = (await res.json()) as {
      error?: string;
      hint?: string;
      lessonId?: string;
      audioUrl?: string | null;
      modeUsed?: TranscriptionMode;
      transcript?: string;
      structuredNote: LessonRecord["structuredNote"];
    };

    if (!res.ok) {
      throw new Error(data.hint ? `${data.error} ${data.hint}` : data.error || "Lỗi xử lý audio");
    }

    return {
      id: data.lessonId || `lesson-${Date.now()}-${Math.random().toString(36).slice(2, 5)}`,
      courseId,
      title: data.structuredNote?.title || `Bài giảng ${courseName}`,
      recordedAt: new Date().toISOString(),
      durationSec,
      modeUsed: data.modeUsed || mode,
      transcript: data.transcript || "",
      audioUrl: data.audioUrl || URL.createObjectURL(blob),
      examFocusMarkers: markers,
      structuredNote: data.structuredNote,
    };
  }

  async function processBatchQueue(onlyItemId?: string) {
    const course = courses.find((c) => c.id === courseId);
    const courseName = course?.name ?? "Bài giảng";
    const targets = batchQueue.filter((item) =>
      onlyItemId ? item.id === onlyItemId : item.status === "pending" || item.status === "error",
    );
    if (targets.length === 0) return;

    setSubmitting(true);
    let successCount = 0;
    for (const item of targets) {
      setBatchQueue((prev) =>
        prev.map((q) => (q.id === item.id ? { ...q, status: "processing", errorMsg: undefined } : q)),
      );
      try {
        const lesson = await transcribeSingleBlob(item.file, item.file.name, courseName, 0);
        onLessonCreated(lesson);
        successCount += 1;
        setBatchQueue((prev) =>
          prev.map((q) => (q.id === item.id ? { ...q, status: "done" } : q)),
        );
      } catch (err) {
        const msg = err instanceof Error ? err.message : "Lỗi kết nối Worker";
        setBatchQueue((prev) =>
          prev.map((q) => (q.id === item.id ? { ...q, status: "error", errorMsg: msg } : q)),
        );
      }
    }
    setSubmitting(false);
    if (successCount > 0) {
      toast.success(`Đã xử lý xong ${successCount}/${targets.length} tệp ghi âm trong hàng đợi!`);
    }
  }

  async function handleSubmit() {
    const course = courses.find((c) => c.id === courseId);
    const courseName = course?.name ?? "Bài giảng";

    if (inputTab === "audio" && batchQueue.length > 0) {
      await processBatchQueue();
      return;
    }

    setSubmitting(true);

    try {
      if (inputTab === "audio") {
        if (!audioBlob) {
          toast.error("Hãy ghi âm hoặc chọn một hoặc nhiều tệp âm thanh trước.");
          return;
        }

        const lesson = await transcribeSingleBlob(
          audioBlob,
          audioName || "lecture.webm",
          courseName,
          elapsedSec,
        );
        onLessonCreated(lesson);
        toast.success(
          boardPhoto
            ? "Đã chép lời và ghép ảnh bảng/slide bằng Gemini!"
            : "Đã chép lời và tạo ghi chú ôn thi bằng Gemini!",
        );
        setAudioBlob(null);
        setAudioName("");
        setMarkers([]);
        setElapsedSec(0);
        handleSelectBoardPhoto(null);
        onClose();
      } else {
        if (!manualText.trim() && !boardPhoto) {
          toast.error("Vui lòng nhập ghi chú hoặc chọn ảnh bảng/slide.");
          return;
        }
        let data: {
          error?: string;
          hint?: string;
          structuredNote: LessonRecord["structuredNote"];
        };
        if (boardPhoto) {
          const fd = new FormData();
          fd.append("image", boardPhoto, boardPhoto.name);
          fd.append("courseName", courseName);
          fd.append("existingTranscript", manualText);
          fd.append("examFocusMarkers", JSON.stringify(markers));
          const res = await fetch("/api/ai/fuse-board-photo", {
            method: "POST",
            body: fd,
          });
          data = (await res.json()) as typeof data;
          if (!res.ok) {
            throw new Error(data.hint ? `${data.error} ${data.hint}` : data.error || "Lỗi ghép ảnh bảng");
          }
        } else {
          const res = await fetch("/api/ai/summarize-lesson", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({
              courseName,
              transcript: manualText,
              examFocusMarkers: markers,
            }),
          });
          data = (await res.json()) as typeof data;
          if (!res.ok) {
            throw new Error(data.hint ? `${data.error} ${data.hint}` : data.error || "Lỗi tóm tắt");
          }
        }
        onLessonCreated({
          id: `lesson-${Date.now()}`,
          courseId,
          title: data.structuredNote?.title || `Ghi chú ${courseName}`,
          recordedAt: new Date().toISOString(),
          durationSec: 0,
          modeUsed: mode,
          transcript: manualText || `[Ảnh bảng/slide: ${boardPhoto?.name ?? "board"}]`,
          examFocusMarkers: markers,
          structuredNote: data.structuredNote,
        });
        toast.success(
          boardPhoto
            ? "Đã ghép ảnh bảng/slide vào ghi chú bằng gemini-helium!"
            : "Đã cấu trúc hoá ghi chú bằng gemini-helium!",
        );
        setManualText("");
        handleSelectBoardPhoto(null);
        onClose();
      }
    } catch (err) {
      toast.error(err instanceof Error ? err.message : "Không thể kết nối Worker API.");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <AnimatePresence>
      {open && (
        <motion.div
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          exit={{ opacity: 0 }}
          className="fixed inset-0 z-50 flex items-end justify-center bg-[#1B2127]/35 p-3 backdrop-blur-sm sm:items-center sm:p-6"
          onClick={onClose}
        >
          <motion.div
            initial={{ opacity: 0, y: 28, scale: 0.98 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: 20, scale: 0.98 }}
            transition={{ type: "spring", stiffness: 320, damping: 30 }}
            onClick={(e) => e.stopPropagation()}
            className="porcelain-solid w-full max-w-2xl overflow-hidden rounded-3xl"
          >
            {/* Header */}
            <div className="flex items-start justify-between border-b hairline px-6 py-5">
              <div>
                <p className="font-mono text-[11px] uppercase tracking-[0.16em] text-cinnabar">
                  Gemini Transcribe 1 · Interactions API
                </p>
                <h2 className="mt-1 font-serif text-2xl font-semibold tracking-tight text-ink">
                  Phòng ghi âm bài giảng AI
                </h2>
              </div>
              <button
                onClick={onClose}
                className="rounded-full p-2 text-ink-soft transition hover:bg-paper-deep hover:text-ink"
                aria-label="Đóng"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="space-y-5 p-6">
              {/* Course + source toggle */}
              <div className="grid gap-3 sm:grid-cols-2">
                <label className="block">
                  <span className="mb-1.5 block text-xs font-medium text-ink-soft">Môn học</span>
                  <select
                    value={courseId}
                    onChange={(e) => setCourseId(e.target.value)}
                    className="w-full rounded-xl border hairline bg-paper/70 px-3.5 py-2.5 text-sm font-medium text-ink outline-none focus:border-cinnabar"
                  >
                    {courses.map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.code} — {c.name}
                      </option>
                    ))}
                  </select>
                </label>

                <div>
                  <span className="mb-1.5 block text-xs font-medium text-ink-soft">Nguồn đầu vào</span>
                  <div className="grid grid-cols-2 rounded-xl border hairline bg-paper p-1">
                    <button
                      type="button"
                      onClick={() => setInputTab("audio")}
                      className={`rounded-lg py-1.5 text-xs font-semibold transition ${
                        inputTab === "audio"
                          ? "bg-white text-ink shadow-sm"
                          : "text-ink-soft hover:text-ink"
                      }`}
                    >
                      Âm thanh / Ghi âm
                    </button>
                    <button
                      type="button"
                      onClick={() => setInputTab("text")}
                      className={`rounded-lg py-1.5 text-xs font-semibold transition ${
                        inputTab === "text"
                          ? "bg-white text-ink shadow-sm"
                          : "text-ink-soft hover:text-ink"
                      }`}
                    >
                      Dán ghi chú thô
                    </button>
                  </div>
                </div>
              </div>

              {inputTab === "audio" ? (
                <>
                  {/* Mode selector — mutually exclusive per gemini-transcribe-1 */}
                  <div className="grid gap-2 sm:grid-cols-2">
                    <button
                      type="button"
                      onClick={() => setMode("speakers")}
                      className={`flex items-start gap-3 rounded-2xl border p-3.5 text-left transition ${
                        mode === "speakers"
                          ? "border-cinnabar/50 bg-cinnabar-soft/65"
                          : "hairline bg-paper/45 hover:bg-paper"
                      }`}
                    >
                      <Users className={`mt-0.5 h-4 w-4 shrink-0 ${mode === "speakers" ? "text-cinnabar" : "text-ink-soft"}`} />
                      <div>
                        <p className="text-sm font-semibold text-ink">Người nói + Mốc giờ</p>
                        <p className="mt-0.5 text-xs text-ink-soft">
                          Phân biệt giảng viên/SV, mốc từng từ (≤ 15 phút)
                        </p>
                      </div>
                    </button>

                    <button
                      type="button"
                      onClick={() => setMode("vocab")}
                      className={`flex items-start gap-3 rounded-2xl border p-3.5 text-left transition ${
                        mode === "vocab"
                          ? "border-jade/50 bg-jade-soft/70"
                          : "hairline bg-paper/45 hover:bg-paper"
                      }`}
                    >
                      <BookOpenText className={`mt-0.5 h-4 w-4 shrink-0 ${mode === "vocab" ? "text-jade" : "text-ink-soft"}`} />
                      <div>
                        <p className="text-sm font-semibold text-ink">Từ vựng chuyên ngành</p>
                        <p className="mt-0.5 text-xs text-ink-soft">
                          Ưu tiên thuật ngữ môn học (song ngữ Anh–Việt)
                        </p>
                      </div>
                    </button>
                  </div>

                  {mode === "vocab" && (
                    <label className="block">
                      <span className="mb-1.5 block text-xs font-medium text-ink-soft">
                        Thuật ngữ ưu tiên (cách nhau bởi dấu phẩy)
                      </span>
                      <input
                        value={vocabInput}
                        onChange={(e) => setVocabInput(e.target.value)}
                        placeholder="WACC, NPV, IRR, heteroskedasticity..."
                        className="w-full rounded-xl border hairline bg-paper/70 px-3.5 py-2.5 text-sm text-ink outline-none focus:border-jade"
                      />
                    </label>
                  )}

                  {/* Recorder stage */}
                  <div className="flex flex-col items-center rounded-2xl border hairline bg-paper/65 px-5 py-5">
                    <div className="mb-4 flex items-center gap-4">
                      <img
                        src="/art/art_recorder_mic.jpg"
                        alt="Micro phòng thu bài giảng"
                        className="h-16 w-16 shrink-0 rounded-2xl border hairline object-cover shadow-sm"
                      />
                      <div className="flex flex-col items-start">
                        <div className="mb-2 flex h-9 items-center gap-1">
                          {Array.from({ length: 18 }).map((_, i) => (
                            <motion.span
                              key={i}
                              className={`w-1 rounded-full ${recording ? "bg-cinnabar" : "bg-ink/20"}`}
                              animate={
                                recording
                                  ? {
                                      height: [8, 12 + ((i * 11) % 24), 10],
                                      opacity: [0.55, 1, 0.55],
                                    }
                                  : { height: 6 + (i % 3) * 4, opacity: 0.45 }
                              }
                              transition={{
                                repeat: recording ? Infinity : 0,
                                duration: 0.65 + (i % 4) * 0.14,
                                ease: "easeInOut",
                              }}
                            />
                          ))}
                        </div>
                        <div className="font-mono text-2xl font-semibold tracking-tight text-ink tabular-nums">
                          {formatDuration(elapsedSec)}
                        </div>
                      </div>
                    </div>

                    <div className="mt-5 flex flex-wrap items-center justify-center gap-2.5">
                      {!recording ? (
                        <button
                          type="button"
                          onClick={startRecording}
                          className="inline-flex items-center gap-2 rounded-full bg-cinnabar px-5 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:brightness-110"
                        >
                          <Mic className="h-4 w-4" />
                          Bắt đầu ghi âm
                        </button>
                      ) : (
                        <>
                          <button
                            type="button"
                            onClick={addExamFocusMarker}
                            className="inline-flex items-center gap-2 rounded-full border border-cinnabar/40 bg-cinnabar-soft px-4 py-2.5 text-sm font-semibold text-cinnabar transition hover:bg-cinnabar/15"
                          >
                            <Flag className="h-4 w-4" />
                            Đánh dấu Trọng tâm thi
                          </button>
                          <button
                            type="button"
                            onClick={stopRecording}
                            className="inline-flex items-center gap-2 rounded-full bg-ink px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-ink/90"
                          >
                            <Square className="h-3.5 w-3.5 fill-current" />
                            Dừng ghi
                          </button>
                        </>
                      )}

                      <label className="inline-flex cursor-pointer items-center gap-2 rounded-full border hairline bg-white px-4 py-2.5 text-sm font-medium text-ink transition hover:bg-paper">
                        <Upload className="h-4 w-4 text-ink-soft" />
                        Tải tệp audio (nhiều tệp)
                        <input
                          type="file"
                          accept="audio/*"
                          multiple
                          className="hidden"
                          onChange={(e) => {
                            const files = Array.from(e.target.files ?? []);
                            if (files.length === 1 && batchQueue.length === 0) {
                              setAudioBlob(files[0]);
                              setAudioName(files[0].name);
                              toast.success(`Đã chọn ${files[0].name}`);
                            } else if (files.length > 0) {
                              setAudioBlob(null);
                              setAudioName("");
                              setBatchQueue((prev) => [
                                ...prev,
                                ...files.map((f, idx) => ({
                                  id: `q-${Date.now()}-${idx}-${f.name}`,
                                  file: f,
                                  status: "pending" as const,
                                })),
                              ]);
                              toast.success(`Đã thêm ${files.length} tệp vào hàng đợi chép lời.`);
                            }
                            e.currentTarget.value = "";
                          }}
                        />
                      </label>
                    </div>

                    {audioBlob && !recording && batchQueue.length === 0 && (
                      <div className="mt-4 inline-flex items-center gap-2 rounded-full bg-jade-soft px-3.5 py-1.5 text-xs font-medium text-jade">
                        <FileAudio className="h-3.5 w-3.5" />
                        <span>{audioName}</span>
                        <span className="font-mono">({Math.round(audioBlob.size / 1024)} KB)</span>
                      </div>
                    )}

                    {/* Buzz Upgrade 4: Resilient Multi-File Batch Transcription Queue */}
                    {batchQueue.length > 0 && (
                      <div className="mt-4 w-full space-y-2 rounded-2xl border hairline bg-white/90 p-3 text-left">
                        <div className="flex items-center justify-between text-xs">
                          <span className="font-semibold text-ink">
                            Hàng đợi chép lời ({batchQueue.length} tệp)
                          </span>
                          <button
                            type="button"
                            disabled={submitting}
                            onClick={() => setBatchQueue([])}
                            className="text-[11px] font-medium text-ink-soft hover:text-cinnabar"
                          >
                            Xoá hàng đợi
                          </button>
                        </div>
                        <div className="max-h-36 space-y-1.5 overflow-y-auto">
                          {batchQueue.map((item) => (
                            <div
                              key={item.id}
                              className="flex items-center justify-between gap-2 rounded-xl border hairline bg-paper/65 px-3 py-2 text-xs"
                            >
                              <div className="min-w-0 flex-1">
                                <p className="truncate font-medium text-ink">{item.file.name}</p>
                                {item.errorMsg && (
                                  <p className="truncate text-[10px] text-cinnabar">
                                    {item.errorMsg}
                                  </p>
                                )}
                              </div>
                              <div className="flex shrink-0 items-center gap-1.5">
                                {item.status === "pending" && (
                                  <span className="rounded-full bg-paper-deep px-2 py-0.5 font-mono text-[10px] text-ink-soft">
                                    Chờ
                                  </span>
                                )}
                                {item.status === "processing" && (
                                  <span className="inline-flex items-center gap-1 rounded-full bg-cinnabar-soft px-2 py-0.5 font-mono text-[10px] text-cinnabar">
                                    <Loader2 className="h-3 w-3 animate-spin" /> Đang xử lý
                                  </span>
                                )}
                                {item.status === "done" && (
                                  <span className="inline-flex items-center gap-1 rounded-full bg-jade-soft px-2 py-0.5 font-mono text-[10px] text-jade">
                                    <CheckCircle2 className="h-3 w-3" /> Hoàn tất
                                  </span>
                                )}
                                {item.status === "error" && (
                                  <>
                                    <span className="inline-flex items-center gap-1 rounded-full bg-cinnabar-soft px-2 py-0.5 font-mono text-[10px] text-cinnabar">
                                      <AlertCircle className="h-3 w-3" /> Lỗi
                                    </span>
                                    <button
                                      type="button"
                                      disabled={submitting}
                                      onClick={() => void processBatchQueue(item.id)}
                                      className="inline-flex items-center gap-1 rounded-full bg-ink px-2 py-0.5 text-[10px] font-semibold text-white"
                                    >
                                      <RefreshCw className="h-2.5 w-2.5" /> Thử lại
                                    </button>
                                  </>
                                )}
                                {!submitting && (
                                  <button
                                    type="button"
                                    onClick={() =>
                                      setBatchQueue((prev) => prev.filter((q) => q.id !== item.id))
                                    }
                                    className="rounded p-0.5 text-ink-soft hover:text-cinnabar"
                                    aria-label="Gỡ tệp"
                                  >
                                    <X className="h-3.5 w-3.5" />
                                  </button>
                                )}
                              </div>
                            </div>
                          ))}
                        </div>
                      </div>
                    )}

                    {markers.length > 0 && (
                      <div className="mt-4 flex flex-wrap items-center justify-center gap-1.5">
                        {markers.map((m) => (
                          <span
                            key={m}
                            className="inline-flex items-center gap-1 rounded-full bg-cinnabar-soft px-2.5 py-1 font-mono text-[11px] font-medium text-cinnabar"
                          >
                            <Flag className="h-3 w-3" />
                            {m}
                          </span>
                        ))}
                      </div>
                    )}
                  </div>
                </>
              ) : (
                <label className="block">
                  <span className="mb-1.5 block text-xs font-medium text-ink-soft">
                    Bản ghi chú thô / lời giảng muốn AI cấu trúc lại
                  </span>
                  <textarea
                    rows={6}
                    value={manualText}
                    onChange={(e) => setManualText(e.target.value)}
                    placeholder="Dán nội dung bài giảng tại đây để gemini-helium trích xuất Ý chính, Công thức, Dặn dò GV và Bài tập..."
                    className="w-full rounded-2xl border hairline bg-paper/70 p-4 text-sm leading-relaxed text-ink outline-none focus:border-cinnabar"
                  />
                </label>
              )}

              {/* Feature 3: Optional Slide & Whiteboard Photo-to-Note Fusion */}
              <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border hairline bg-paper/55 px-4 py-3">
                <div className="flex items-center gap-3">
                  {boardPreviewUrl ? (
                    <img
                      src={boardPreviewUrl}
                      alt="Ảnh bảng đính kèm"
                      className="h-11 w-14 rounded-lg border hairline object-cover"
                    />
                  ) : (
                    <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-jade-soft text-jade">
                      <ImagePlus className="h-4.5 w-4.5" />
                    </div>
                  )}
                  <div>
                    <p className="text-xs font-semibold text-ink">
                      {boardPhoto ? boardPhoto.name : "Chụp / chọn ảnh bảng & slide (tuỳ chọn)"}
                    </p>
                    <p className="text-[11px] text-ink-soft">
                      Gemini multimodal tự trích công thức & sơ đồ ghép vào bài giảng
                    </p>
                  </div>
                </div>
                <div className="flex items-center gap-1.5">
                  {boardPhoto && (
                    <button
                      type="button"
                      onClick={() => handleSelectBoardPhoto(null)}
                      className="rounded-full border hairline bg-white px-2.5 py-1 text-[11px] font-medium text-cinnabar hover:bg-cinnabar-soft"
                    >
                      Gỡ ảnh
                    </button>
                  )}
                  <label className="inline-flex cursor-pointer items-center gap-1.5 rounded-full border hairline bg-white px-3 py-1.5 text-xs font-semibold text-ink transition hover:border-jade/40 hover:text-jade">
                    <ImagePlus className="h-3.5 w-3.5" />
                    {boardPhoto ? "Đổi ảnh" : "Chọn ảnh"}
                    <input
                      type="file"
                      accept="image/*"
                      className="hidden"
                      onChange={(e) => {
                        const f = e.target.files?.[0] ?? null;
                        if (f) handleSelectBoardPhoto(f);
                        e.currentTarget.value = "";
                      }}
                    />
                  </label>
                </div>
              </div>

              {/* Footer submit */}
              <div className="flex items-center justify-between gap-3 border-t hairline pt-4">
                <p className="text-xs text-ink-soft">
                  {inputTab === "audio"
                    ? "Luồng: gemini-transcribe-1 (v1beta) → gemini-helium (v1)"
                    : "Luồng: gemini-helium (v1 JSON schema)"}
                </p>
                <button
                  type="button"
                  disabled={submitting || recording}
                  onClick={handleSubmit}
                  className="inline-flex items-center gap-2 rounded-full bg-ink px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-ink/90 disabled:cursor-not-allowed disabled:opacity-50"
                >
                  {submitting ? (
                    <>
                      <Loader2 className="h-4 w-4 animate-spin" />
                      Đang xử lý AI...
                    </>
                  ) : (
                    <>
                      <Sparkles className="h-4 w-4" />
                      Tạo ghi chú thông minh
                    </>
                  )}
                </button>
              </div>
            </div>
          </motion.div>
        </motion.div>
      )}
    </AnimatePresence>
  );
}
