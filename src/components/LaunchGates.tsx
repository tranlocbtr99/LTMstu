import { useEffect, useState } from "react";
import { motion } from "framer-motion";
import {
  ShieldCheck,
  Database,
  Sparkles,
  EyeOff,
  ChevronDown,
  ChevronUp,
  ArrowRight,
  Lock,
  Download,
  X,
} from "lucide-react";
import type { OtaReleaseInfo } from "../types";

export const PRIVACY_POLICY_SECTIONS = [
  {
    title: "1. Lưu trữ ưu tiên cục bộ (Offline-First)",
    body: "Mọi dữ liệu học tập (môn học, lịch thi, thời khoá biểu, ghi chú bài giảng, flashcard SRS và mục tiêu GPA) được lưu trực tiếp trên thiết bị của bạn (localStorage trên Web / SharedPreferences trên Android). Bạn có toàn quyền chỉnh sửa hoặc xoá bất kỳ lúc nào.",
  },
  {
    title: "2. Đồng bộ Cloud Cloudflare D1 (Hoàn toàn tuỳ chọn)",
    body: "Chỉ khi bạn chủ động đăng ký hoặc đăng nhập tài khoản Cloud Sync, dữ liệu học tập mới được mã hoá đường truyền (HTTPS) và đồng bộ lên cơ sở dữ liệu Cloudflare D1 để dùng chung giữa Web và ứng dụng Android. Mật khẩu được băm bằng PBKDF2-SHA256 kèm salt ngẫu nhiên.",
  },
  {
    title: "3. Xử lý AI theo yêu cầu (Google Gemini API)",
    body: "Tệp ghi âm bài giảng, ảnh thời khoá biểu, ảnh bảng/slide hoặc câu hỏi gia sư chỉ được gửi tới máy chủ Cloudflare Worker và Google Gemini API khi bạn bấm nút xử lý. Ứng dụng không ghi âm ngầm và không tự động tải tệp lên khi chưa có thao tác của bạn.",
  },
  {
    title: "4. Không quảng cáo & Không theo dõi bên thứ ba",
    body: "StudyFlow v2 không chèn SDK quảng cáo, không bán dữ liệu sinh viên và không theo dõi hành vi duyệt web ngoài phạm vi vận hành các tính năng học tập của ứng dụng.",
  },
  {
    title: "5. Quyền sở hữu & Điều khoản bản quyền",
    body: "Toàn bộ nội dung ghi chú, bản ghi âm và đề cương do bạn tạo ra thuộc quyền sở hữu của bạn. Mã nguồn giao diện và thiết kế StudyFlow v2 © 2026 thuộc quyền tác giả dự án StudyFlow v2.",
  },
];

// ============================================================================
// 1. ANIMATED STARTUP SPLASH SCREEN (~1.1s, smooth auto-dismiss)
// ============================================================================
interface StartupSplashProps {
  onComplete: () => void;
}

export function StartupSplash({ onComplete }: StartupSplashProps) {
  useEffect(() => {
    const timer = window.setTimeout(onComplete, 1150);
    return () => clearTimeout(timer);
  }, [onComplete]);

  return (
    <motion.div
      initial={{ opacity: 1 }}
      exit={{ opacity: 0, scale: 1.02 }}
      transition={{ duration: 0.35, ease: "easeOut" }}
      className="fixed inset-0 z-50 flex flex-col items-center justify-center bg-paper px-6 text-center"
    >
      <motion.img
        src="/art/ic_studyflow_logo.jpg"
        alt="StudyFlow Logo"
        initial={{ scale: 0.82, opacity: 0 }}
        animate={{ scale: 1, opacity: 1 }}
        transition={{ type: "spring", stiffness: 260, damping: 20 }}
        className="h-24 w-24 rounded-3xl border hairline object-cover shadow-lg"
      />

      <motion.h1
        initial={{ opacity: 0, y: 12 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ delay: 0.14, duration: 0.35 }}
        className="mt-5 font-serif text-4xl font-semibold tracking-tight text-ink"
      >
        StudyFlow <span className="text-cinnabar">v2</span>
      </motion.h1>

      <motion.p
        initial={{ opacity: 0, y: 8 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ delay: 0.26, duration: 0.35 }}
        className="mt-2 font-mono text-xs uppercase tracking-[0.18em] text-ink-soft"
      >
        Không gian Học tập & Ghi âm AI
      </motion.p>

      {/* Clean ink-brush progress bar */}
      <div className="mt-8 h-1.5 w-48 overflow-hidden rounded-full bg-paper-deep">
        <motion.div
          className="h-full rounded-full bg-gradient-to-r from-cinnabar via-ink to-jade"
          initial={{ width: "0%" }}
          animate={{ width: "100%" }}
          transition={{ duration: 1.0, ease: "easeInOut" }}
        />
      </div>
    </motion.div>
  );
}

// ============================================================================
// 2. MANDATORY FIRST-RUN PRIVACY & POLICY CONSENT GATE
// ============================================================================
interface PrivacyConsentGateProps {
  onAccept: () => void;
}

export function PrivacyConsentGate({ onAccept }: PrivacyConsentGateProps) {
  const [agreed, setAgreed] = useState(false);
  const [showFullPolicy, setShowFullPolicy] = useState(false);

  return (
    <motion.div
      initial={{ opacity: 0 }}
      animate={{ opacity: 1 }}
      exit={{ opacity: 0, y: -12 }}
      transition={{ duration: 0.3 }}
      className="fixed inset-0 z-40 flex items-center justify-center overflow-y-auto bg-paper/95 p-4 backdrop-blur-md sm:p-6"
    >
      <motion.div
        initial={{ opacity: 0, y: 20, scale: 0.98 }}
        animate={{ opacity: 1, y: 0, scale: 1 }}
        transition={{ type: "spring", stiffness: 280, damping: 28 }}
        className="porcelain-solid my-auto w-full max-w-2xl overflow-hidden rounded-4xl"
      >
        {/* Editorial Welcome Artwork Banner */}
        <div className="relative h-36 w-full overflow-hidden border-b hairline sm:h-44">
          <img
            src="/art/art_onboarding_welcome.jpg"
            alt="Chào mừng đến với StudyFlow v2"
            className="h-full w-full object-cover"
          />
          <div className="absolute inset-0 bg-gradient-to-t from-black/65 via-black/20 to-transparent" />
          <div className="absolute bottom-4 left-6 flex items-center gap-3">
            <img
              src="/art/ic_studyflow_logo.jpg"
              alt="StudyFlow"
              className="h-11 w-11 rounded-2xl border border-white/30 object-cover shadow-md"
            />
            <div>
              <p className="font-mono text-[10px] uppercase tracking-[0.18em] text-white/85">
                Chào mừng đến với StudyFlow v2.1.2
              </p>
              <h2 className="font-serif text-xl font-semibold text-white sm:text-2xl">
                Chính sách & Quyền riêng tư
              </h2>
            </div>
          </div>
        </div>

        <div className="p-6 sm:p-8">
          <p className="text-sm leading-relaxed text-ink-soft">
            Trước khi bắt đầu sử dụng không gian học tập AI, vui lòng xem nhanh cách StudyFlow v2
            bảo vệ dữ liệu và quyền riêng tư của bạn:
          </p>

          {/* 4 Summary Pillars */}
          <div className="mt-4 grid gap-3 sm:grid-cols-2">
            {[
              {
                icon: Lock,
                color: "bg-jade-soft text-jade",
                title: "Lưu trữ offline-first",
                desc: "Dữ liệu học tập lưu cục bộ ngay trên thiết bị của bạn.",
              },
              {
                icon: Database,
                color: "bg-paper-deep text-ink",
                title: "Cloud D1 tuỳ chọn",
                desc: "Chỉ đồng bộ lên Cloudflare D1 khi bạn đăng nhập tài khoản.",
              },
              {
                icon: Sparkles,
                color: "bg-cinnabar-soft text-cinnabar",
                title: "Gemini AI theo yêu cầu",
                desc: "Âm thanh & ảnh chỉ gửi khi bạn chủ động bấm xử lý AI.",
              },
              {
                icon: EyeOff,
                color: "bg-jade-soft text-jade",
                title: "Không quảng cáo & tracking",
                desc: "Tuyệt đối không theo dõi hay chia sẻ dữ liệu cho bên thứ ba.",
              },
            ].map(({ icon: Icon, color, title, desc }) => (
              <div key={title} className="rounded-2xl border hairline bg-paper/70 p-3.5">
                <div className="flex items-center gap-2">
                  <span className={`flex h-7 w-7 items-center justify-center rounded-lg ${color}`}>
                    <Icon className="h-4 w-4" />
                  </span>
                  <p className="text-xs font-semibold text-ink">{title}</p>
                </div>
                <p className="mt-1.5 text-xs leading-relaxed text-ink-soft">{desc}</p>
              </div>
            ))}
          </div>

          {/* Expandable Full Policy & Copyright */}
          <div className="mt-4 rounded-2xl border hairline bg-paper/55">
            <button
              type="button"
              onClick={() => setShowFullPolicy((s) => !s)}
              className="flex w-full items-center justify-between px-4 py-3 text-left text-xs font-semibold text-ink transition hover:bg-paper/90"
            >
              <span className="inline-flex items-center gap-1.5">
                <ShieldCheck className="h-4 w-4 text-jade" />
                Đọc toàn văn Chính sách quyền riêng tư & Điều khoản bản quyền
              </span>
              {showFullPolicy ? (
                <ChevronUp className="h-4 w-4 text-ink-soft" />
              ) : (
                <ChevronDown className="h-4 w-4 text-ink-soft" />
              )}
            </button>

            {showFullPolicy && (
              <div className="max-h-48 space-y-3 overflow-y-auto border-t hairline px-4 py-3.5 text-xs leading-relaxed text-ink-soft">
                {PRIVACY_POLICY_SECTIONS.map((sec) => (
                  <div key={sec.title}>
                    <p className="font-semibold text-ink">{sec.title}</p>
                    <p className="mt-0.5">{sec.body}</p>
                  </div>
                ))}
              </div>
            )}
          </div>

          {/* Mandatory Consent Checkbox */}
          <label className="mt-5 flex cursor-pointer items-start gap-3 rounded-2xl border border-cinnabar/25 bg-cinnabar-soft/45 p-3.5">
            <input
              type="checkbox"
              checked={agreed}
              onChange={(e) => setAgreed(e.target.checked)}
              className="mt-0.5 h-4 w-4 shrink-0 accent-[#C2412D]"
            />
            <span className="text-xs font-medium leading-relaxed text-ink">
              Tôi đã đọc và đồng ý với{" "}
              <strong>Chính sách bảo mật & Quyền riêng tư</strong> của StudyFlow v2.
            </span>
          </label>

          {/* Primary CTA — disabled until checked */}
          <motion.button
            whileTap={agreed ? { scale: 0.98 } : undefined}
            type="button"
            disabled={!agreed}
            onClick={onAccept}
            className="mt-5 inline-flex w-full items-center justify-center gap-2 rounded-full bg-ink px-6 py-3.5 text-sm font-semibold text-white shadow-sm transition hover:bg-ink/90 disabled:cursor-not-allowed disabled:opacity-40"
          >
            Bắt đầu sử dụng StudyFlow
            <ArrowRight className="h-4 w-4" />
          </motion.button>
        </div>
      </motion.div>
    </motion.div>
  );
}

// ============================================================================
// 3. AUTOMATIC STARTUP OTA UPDATE POPUP MODAL
// ============================================================================
interface OtaUpdateModalProps {
  release: OtaReleaseInfo;
  onDismiss: () => void;
}

export function OtaUpdateModal({ release, onDismiss }: OtaUpdateModalProps) {
  return (
    <motion.div
      initial={{ opacity: 0 }}
      animate={{ opacity: 1 }}
      exit={{ opacity: 0 }}
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/45 p-4 backdrop-blur-sm"
      onClick={onDismiss}
    >
      <motion.div
        initial={{ opacity: 0, y: 18, scale: 0.96 }}
        animate={{ opacity: 1, y: 0, scale: 1 }}
        exit={{ opacity: 0, y: 12, scale: 0.96 }}
        transition={{ type: "spring", stiffness: 300, damping: 28 }}
        onClick={(e) => e.stopPropagation()}
        className="porcelain-solid w-full max-w-md rounded-3xl p-6"
      >
        <div className="flex items-start justify-between gap-3">
          <div className="flex items-center gap-3">
            <img
              src="/art/ic_studyflow_logo.jpg"
              alt="StudyFlow Logo"
              className="h-12 w-12 rounded-2xl border hairline object-cover shadow-sm"
            />
            <div>
              <span className="inline-block rounded-full bg-cinnabar-soft px-2.5 py-0.5 font-mono text-[10px] font-bold uppercase tracking-wider text-cinnabar">
                BẢN CẬP NHẬT MỚI v{release.version}
              </span>
              <h3 className="mt-1 font-serif text-xl font-semibold text-ink">
                StudyFlow Android đã sẵn sàng
              </h3>
            </div>
          </div>
          <button
            type="button"
            onClick={onDismiss}
            aria-label="Đóng thông báo cập nhật"
            className="rounded-full p-1.5 text-ink-soft hover:bg-paper-deep"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="mt-4 rounded-2xl border hairline bg-paper/70 p-4">
          <p className="font-mono text-[10px] uppercase tracking-wider text-ink-soft">
            Build #{release.versionCode}
            {release.sizeBytes > 0
              ? ` · ${(release.sizeBytes / (1024 * 1024)).toFixed(1)} MB`
              : ""}
          </p>
          <p className="mt-1.5 whitespace-pre-wrap text-xs leading-relaxed text-ink">
            {release.releaseNotes}
          </p>
        </div>

        <div className="mt-5 flex items-center justify-end gap-2">
          <button
            type="button"
            onClick={onDismiss}
            className="rounded-full border hairline bg-white px-4 py-2 text-xs font-semibold text-ink-soft transition hover:text-ink"
          >
            Để sau
          </button>
          {release.apkUrl ? (
            <a
              href={release.apkUrl}
              target="_blank"
              rel="noreferrer"
              onClick={onDismiss}
              className="ink-seal inline-flex items-center gap-1.5 rounded-full px-5 py-2 text-xs font-semibold text-white transition hover:brightness-110"
            >
              <Download className="h-3.5 w-3.5" />
              Cập nhật ngay
            </a>
          ) : (
            <button
              type="button"
              onClick={onDismiss}
              className="rounded-full bg-ink px-5 py-2 text-xs font-semibold text-white"
            >
              Đã hiểu
            </button>
          )}
        </div>
      </motion.div>
    </motion.div>
  );
}
