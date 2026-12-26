import { useEffect, useMemo, useRef, useState } from "react";
import { motion } from "framer-motion";
import {
  Play,
  Pause,
  Search,
  Pencil,
  Check,
  X,
  Download,
  Languages,
  Loader2,
  Volume2,
} from "lucide-react";
import { toast } from "sonner";
import type { BilingualSegment, LessonRecord } from "../types";
import {
  downloadTextFile,
  exportLessonMarkdown,
  exportLessonSrt,
  exportLessonText,
  exportLessonVtt,
  parseTimestampToSeconds,
  parseTranscriptSegments,
  serializeTranscriptSegments,
  slugifyFilename,
} from "../lib/exporters";
import { formatDuration } from "../data/seed";

const PLAYBACK_SPEEDS = [0.75, 1, 1.25, 1.5, 2] as const;

interface TranscriptStudioProps {
  lesson: LessonRecord;
  courseName: string;
  onUpdateLesson: (lesson: LessonRecord) => void;
  externalSeekSignal?: { timestamp: string; nonce: number } | null;
}

export function TranscriptStudio({
  lesson,
  courseName,
  onUpdateLesson,
  externalSeekSignal,
}: TranscriptStudioProps) {
  const audioRef = useRef<HTMLAudioElement | null>(null);
  const [playing, setPlaying] = useState(false);
  const [currentTime, setCurrentTime] = useState(0);
  const [duration, setDuration] = useState(0);
  const [speed, setSpeed] = useState<number>(1);

  // Search & inline proofreading
  const [query, setQuery] = useState("");
  const [editingIndex, setEditingIndex] = useState<number | null>(null);
  const [editDraft, setEditDraft] = useState("");

  // Bilingual translation
  const [targetLang, setTargetLang] = useState<"en" | "vi">("en");
  const [translating, setTranslating] = useState(false);
  const [bilingualSegments, setBilingualSegments] = useState<BilingualSegment[] | null>(null);
  const [showBilingual, setShowBilingual] = useState(false);

  const segments = useMemo(() => parseTranscriptSegments(lesson.transcript), [lesson.transcript]);

  const filteredSegments = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return segments;
    return segments.filter(
      (seg) =>
        seg.text.toLowerCase().includes(q) ||
        seg.timestamp.toLowerCase().includes(q) ||
        seg.speaker.toLowerCase().includes(q),
    );
  }, [segments, query]);

  // Reset bilingual cache when switching lessons
  useEffect(() => {
    setBilingualSegments(null);
    setShowBilingual(false);
    setEditingIndex(null);
    setPlaying(false);
    setCurrentTime(0);
  }, [lesson.id]);

  useEffect(() => {
    if (audioRef.current) {
      audioRef.current.playbackRate = speed;
    }
  }, [speed]);

  useEffect(() => {
    if (!externalSeekSignal) return;
    seekToSeconds(parseTimestampToSeconds(externalSeekSignal.timestamp));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [externalSeekSignal]);

  function seekToSeconds(sec: number) {
    const audio = audioRef.current;
    if (!audio || !lesson.audioUrl) {
      toast.info(`Mốc ${formatDuration(sec)} — Ghi âm mới hoặc kết nối R2 để nghe trực tiếp.`);
      return;
    }
    audio.currentTime = Math.max(0, sec);
    void audio.play().then(() => setPlaying(true)).catch(() => {});
  }

  function togglePlay() {
    const audio = audioRef.current;
    if (!audio) return;
    if (playing) {
      audio.pause();
      setPlaying(false);
    } else {
      void audio.play().then(() => setPlaying(true)).catch(() => {
        toast.error("Không thể phát tệp âm thanh này.");
      });
    }
  }

  function handleSaveSegmentEdit(segIndex: number) {
    const updated = segments.map((s) =>
      s.index === segIndex ? { ...s, text: editDraft.trim() || s.text } : s,
    );
    const nextTranscript = serializeTranscriptSegments(updated);
    onUpdateLesson({ ...lesson, transcript: nextTranscript });
    setEditingIndex(null);
    toast.success("Đã lưu chỉnh sửa bản chép lời (tự động đồng bộ).");
  }

  function handleExport(format: "md" | "txt" | "srt" | "vtt") {
    const base = slugifyFilename(lesson.title);
    if (format === "md") {
      downloadTextFile(`${base}.md`, exportLessonMarkdown(lesson, courseName), "text/markdown");
    } else if (format === "txt") {
      downloadTextFile(`${base}.txt`, exportLessonText(lesson), "text/plain");
    } else if (format === "srt") {
      downloadTextFile(`${base}.srt`, exportLessonSrt(lesson), "application/x-subrip");
    } else {
      downloadTextFile(`${base}.vtt`, exportLessonVtt(lesson), "text/vtt");
    }
    toast.success(`Đã xuất tệp ${base}.${format}`);
  }

  async function handleTranslate(lang: "en" | "vi") {
    setTargetLang(lang);
    setTranslating(true);
    try {
      const res = await fetch("/api/ai/translate-lesson", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          courseName,
          transcript: lesson.transcript,
          targetLang: lang,
        }),
      });
      const data = (await res.json()) as {
        error?: string;
        hint?: string;
        target_lang?: "en" | "vi";
        segments?: BilingualSegment[];
      };
      if (!res.ok) {
        throw new Error(data.hint ? `${data.error} ${data.hint}` : data.error || "Dịch song ngữ thất bại");
      }
      setBilingualSegments(data.segments ?? []);
      setShowBilingual(true);
      toast.success(
        lang === "en" ? "Đã dịch song ngữ Việt → Anh!" : "Đã dịch song ngữ Anh → Việt!",
      );
    } catch (err) {
      toast.error(err instanceof Error ? err.message : "Không thể dịch song ngữ.");
    } finally {
      setTranslating(false);
    }
  }

  return (
    <div className="mt-5 space-y-4 rounded-2xl border hairline bg-paper/65 p-4">
      {/* Header + 1-Tap Multi-Format Export */}
      <div className="flex flex-wrap items-center justify-between gap-2 border-b hairline pb-3">
        <div>
          <p className="font-mono text-[10px] uppercase tracking-[0.16em] text-jade">
            Trình biên tập Transcript & Xuất tệp
          </p>
          <p className="text-xs font-semibold text-ink">
            {segments.length} phân đoạn có mốc thời gian
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-1.5">
          {(["md", "txt", "srt", "vtt"] as const).map((fmt) => (
            <button
              key={fmt}
              type="button"
              onClick={() => handleExport(fmt)}
              className="inline-flex items-center gap-1 rounded-full border hairline bg-white px-2.5 py-1 font-mono text-[11px] font-semibold uppercase text-ink transition hover:border-jade/40 hover:text-jade"
            >
              <Download className="h-3 w-3" />.{fmt}
            </button>
          ))}
        </div>
      </div>

      {/* Audio Playback Sync Bar (when audioUrl is available) */}
      {lesson.audioUrl && (
        <div className="rounded-2xl border hairline bg-white/90 p-3.5">
          <audio
            ref={audioRef}
            src={lesson.audioUrl}
            onTimeUpdate={(e) => setCurrentTime(e.currentTarget.currentTime)}
            onLoadedMetadata={(e) => setDuration(e.currentTarget.duration || 0)}
            onEnded={() => setPlaying(false)}
          />
          <div className="flex flex-wrap items-center gap-3">
            <motion.button
              whileTap={{ scale: 0.94 }}
              type="button"
              onClick={togglePlay}
              className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-cinnabar text-white shadow-xs hover:brightness-110"
              aria-label={playing ? "Tạm dừng" : "Phát ghi âm"}
            >
              {playing ? <Pause className="h-4 w-4" /> : <Play className="ml-0.5 h-4 w-4" />}
            </motion.button>

            <div className="min-w-0 flex-1">
              <input
                type="range"
                min={0}
                max={duration || Math.max(1, lesson.durationSec)}
                step={0.5}
                value={currentTime}
                onChange={(e) => {
                  const val = Number(e.target.value);
                  setCurrentTime(val);
                  if (audioRef.current) audioRef.current.currentTime = val;
                }}
                className="w-full accent-[#C2412D]"
              />
              <div className="mt-0.5 flex justify-between font-mono text-[10px] text-ink-soft tabular-nums">
                <span>{formatDuration(Math.floor(currentTime))}</span>
                <span>{formatDuration(Math.floor(duration || lesson.durationSec))}</span>
              </div>
            </div>

            <div className="flex items-center gap-1">
              <Volume2 className="mr-0.5 h-3.5 w-3.5 text-ink-soft" />
              {PLAYBACK_SPEEDS.map((s) => (
                <button
                  key={s}
                  type="button"
                  onClick={() => setSpeed(s)}
                  className={`rounded-full px-2 py-0.5 font-mono text-[10px] font-semibold transition ${
                    speed === s
                      ? "bg-ink text-white"
                      : "border hairline bg-paper text-ink-soft hover:text-ink"
                  }`}
                >
                  {s}x
                </button>
              ))}
            </div>
          </div>
        </div>
      )}

      {/* Search + Bilingual Translation Toggle */}
      <div className="flex flex-wrap items-center gap-2">
        <div className="relative min-w-48 flex-1">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-3.5 w-3.5 -translate-y-1/2 text-ink-soft" />
          <input
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Tìm từ khoá hoặc mốc giờ trong transcript..."
            className="w-full rounded-xl border hairline bg-white/90 py-1.5 pl-8 pr-3 text-xs text-ink outline-none focus:border-jade"
          />
        </div>

        <div className="flex flex-wrap items-center gap-1.5">
          <button
            type="button"
            disabled={translating}
            onClick={() => void handleTranslate(targetLang === "en" ? "en" : "en")}
            className={`inline-flex items-center gap-1.5 rounded-full px-3 py-1.5 text-xs font-semibold transition ${
              showBilingual && targetLang === "en"
                ? "bg-jade text-white"
                : "border hairline bg-white text-ink hover:border-jade/40"
            }`}
          >
            {translating && targetLang === "en" ? (
              <Loader2 className="h-3.5 w-3.5 animate-spin" />
            ) : (
              <Languages className="h-3.5 w-3.5" />
            )}
            Dịch → Anh
          </button>
          <button
            type="button"
            disabled={translating}
            onClick={() => void handleTranslate("vi")}
            className={`inline-flex items-center gap-1.5 rounded-full px-3 py-1.5 text-xs font-semibold transition ${
              showBilingual && targetLang === "vi"
                ? "bg-jade text-white"
                : "border hairline bg-white text-ink hover:border-jade/40"
            }`}
          >
            {translating && targetLang === "vi" ? (
              <Loader2 className="h-3.5 w-3.5 animate-spin" />
            ) : (
              <Languages className="h-3.5 w-3.5" />
            )}
            Dịch → Việt
          </button>
          {showBilingual && (
            <button
              type="button"
              onClick={() => setShowBilingual(false)}
              className="rounded-full border hairline bg-paper px-2.5 py-1.5 text-xs font-medium text-ink-soft hover:text-ink"
            >
              Xem gốc
            </button>
          )}
        </div>
      </div>

      {/* Bilingual Side-by-Side View OR Interactive Segment Editor */}
      {showBilingual && bilingualSegments ? (
        <div className="max-h-80 space-y-2.5 overflow-y-auto pr-1">
          {bilingualSegments.length === 0 ? (
            <p className="py-4 text-center text-xs text-ink-soft">Chưa có phân đoạn dịch nào.</p>
          ) : (
            bilingualSegments.map((seg, idx) => (
              <div
                key={idx}
                className="rounded-2xl border hairline bg-white/90 p-3 text-xs leading-relaxed"
              >
                <div className="mb-1.5 flex items-center justify-between">
                  <button
                    type="button"
                    onClick={() => seekToSeconds(parseTimestampToSeconds(seg.timestamp))}
                    className="rounded-md bg-cinnabar-soft px-2 py-0.5 font-mono text-[10px] font-semibold text-cinnabar hover:bg-cinnabar hover:text-white"
                  >
                    {seg.timestamp}
                  </button>
                  <span className="font-mono text-[10px] uppercase text-jade">
                    Song ngữ ({targetLang.toUpperCase()})
                  </span>
                </div>
                <div className="grid gap-2 sm:grid-cols-2">
                  <p className="rounded-xl bg-paper/65 p-2.5 text-ink-soft">{seg.original}</p>
                  <p className="rounded-xl bg-jade-soft/55 p-2.5 font-medium text-ink">
                    {seg.translated}
                  </p>
                </div>
              </div>
            ))
          )}
        </div>
      ) : (
        <div className="max-h-80 space-y-2 overflow-y-auto pr-1">
          {filteredSegments.length === 0 ? (
            <p className="py-4 text-center text-xs text-ink-soft">
              Không tìm thấy đoạn transcript nào khớp từ khoá.
            </p>
          ) : (
            filteredSegments.map((seg) => {
              const isEditing = editingIndex === seg.index;
              return (
                <div
                  key={seg.index}
                  className="group rounded-2xl border hairline bg-white/85 p-3 transition hover:border-jade/35"
                >
                  <div className="flex items-start justify-between gap-2">
                    <div className="flex flex-wrap items-center gap-1.5">
                      <button
                        type="button"
                        onClick={() => seekToSeconds(seg.startSec)}
                        title="Nhảy tới mốc này"
                        className="rounded-md bg-cinnabar-soft px-2 py-0.5 font-mono text-[11px] font-semibold text-cinnabar transition hover:bg-cinnabar hover:text-white"
                      >
                        {seg.timestamp}
                      </button>
                      {seg.speaker && (
                        <span className="rounded-md bg-paper-deep px-2 py-0.5 font-mono text-[10px] text-ink-soft">
                          {seg.speaker}
                        </span>
                      )}
                    </div>

                    {!isEditing && (
                      <button
                        type="button"
                        onClick={() => {
                          setEditingIndex(seg.index);
                          setEditDraft(seg.text);
                        }}
                        title="Hiệu đính đoạn này"
                        className="rounded-lg p-1 text-ink-soft opacity-70 transition hover:bg-paper-deep hover:text-ink group-hover:opacity-100"
                      >
                        <Pencil className="h-3.5 w-3.5" />
                      </button>
                    )}
                  </div>

                  {isEditing ? (
                    <div className="mt-2 space-y-2">
                      <textarea
                        rows={2}
                        value={editDraft}
                        onChange={(e) => setEditDraft(e.target.value)}
                        className="w-full rounded-xl border hairline bg-paper/70 p-2.5 text-xs leading-relaxed text-ink outline-none focus:border-jade"
                      />
                      <div className="flex justify-end gap-1.5">
                        <button
                          type="button"
                          onClick={() => setEditingIndex(null)}
                          className="inline-flex items-center gap-1 rounded-full border hairline bg-white px-2.5 py-1 text-[11px] font-semibold text-ink-soft"
                        >
                          <X className="h-3 w-3" /> Huỷ
                        </button>
                        <button
                          type="button"
                          onClick={() => handleSaveSegmentEdit(seg.index)}
                          className="inline-flex items-center gap-1 rounded-full bg-jade px-3 py-1 text-[11px] font-semibold text-white"
                        >
                          <Check className="h-3 w-3" /> Lưu
                        </button>
                      </div>
                    </div>
                  ) : (
                    <p className="mt-1.5 text-xs leading-relaxed text-ink">{seg.text}</p>
                  )}
                </div>
              );
            })
          )}
        </div>
      )}
    </div>
  );
}
