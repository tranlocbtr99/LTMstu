import { useState } from "react";
import { motion, AnimatePresence } from "framer-motion";
import {
  Cloud,
  CloudUpload,
  CloudDownload,
  LogOut,
  X,
  Loader2,
  CheckCircle2,
  Smartphone,
  RefreshCw,
  ExternalLink,
  ShieldCheck,
  UserPlus,
  LogIn,
} from "lucide-react";
import { toast } from "sonner";
import type { OtaReleaseInfo, StudyAppState, SyncSession } from "../types";
import {
  fetchLatestOtaRelease,
  loginSyncAccount,
  logoutSyncAccount,
  pullSyncState,
  pushSyncState,
  registerSyncAccount,
} from "../lib/sync";

interface CloudSyncDrawerProps {
  open: boolean;
  onClose: () => void;
  session: SyncSession | null;
  onSessionChange: (session: SyncSession | null) => void;
  currentState: StudyAppState;
  onApplyPulledState: (state: StudyAppState) => void;
  otaRelease: OtaReleaseInfo | null;
  onOtaRefresh: (release: OtaReleaseInfo) => void;
  d1Configured?: boolean;
}

export function CloudSyncDrawer({
  open,
  onClose,
  session,
  onSessionChange,
  currentState,
  onApplyPulledState,
  otaRelease,
  onOtaRefresh,
  d1Configured,
}: CloudSyncDrawerProps) {
  const [authMode, setAuthMode] = useState<"login" | "register">("login");
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [busy, setBusy] = useState<"auth" | "push" | "pull" | "ota" | null>(null);

  async function handleAuth(e: React.FormEvent) {
    e.preventDefault();
    if (username.trim().length < 3 || password.length < 6) {
      toast.error("Tên đăng nhập tối thiểu 3 ký tự và mật khẩu tối thiểu 6 ký tự.");
      return;
    }
    setBusy("auth");
    try {
      const resp =
        authMode === "register"
          ? await registerSyncAccount(username, password)
          : await loginSyncAccount(username, password);
      onSessionChange({
        token: resp.token,
        username: resp.user.username,
        lastSyncedAt: null,
      });
      setPassword("");
      toast.success(
        authMode === "register"
          ? `Đã tạo tài khoản @${resp.user.username} trên Cloudflare D1!`
          : `Đã đăng nhập @${resp.user.username}!`,
      );
    } catch (err) {
      toast.error(err instanceof Error ? err.message : "Lỗi xác thực Cloud Sync.");
    } finally {
      setBusy(null);
    }
  }

  async function handlePush() {
    if (!session) return;
    setBusy("push");
    try {
      const updatedAt = await pushSyncState(session.token, currentState);
      onSessionChange({ ...session, lastSyncedAt: updatedAt });
      toast.success("Đã đẩy toàn bộ dữ liệu lên Cloudflare D1!");
    } catch (err) {
      toast.error(err instanceof Error ? err.message : "Đẩy dữ liệu thất bại.");
    } finally {
      setBusy(null);
    }
  }

  async function handlePull() {
    if (!session) return;
    setBusy("pull");
    try {
      const result = await pullSyncState(session.token, currentState);
      if (!result.exists || !result.state) {
        toast.info("Tài khoản này chưa có bản sao lưu trên Cloud. Hãy bấm Đẩy lên Cloud trước.");
      } else {
        onApplyPulledState(result.state);
        onSessionChange({ ...session, lastSyncedAt: result.updatedAt });
        toast.success("Đã đồng bộ dữ liệu từ Cloud về Web!");
      }
    } catch (err) {
      toast.error(err instanceof Error ? err.message : "Tải dữ liệu từ Cloud thất bại.");
    } finally {
      setBusy(null);
    }
  }

  async function handleLogout() {
    if (session) {
      await logoutSyncAccount(session.token);
    }
    onSessionChange(null);
    toast.info("Đã đăng xuất khỏi Cloud Sync.");
  }

  async function handleRefreshOta() {
    setBusy("ota");
    try {
      const info = await fetchLatestOtaRelease();
      onOtaRefresh(info);
      toast.success(`Phiên bản Android mới nhất: v${info.version} (build ${info.versionCode})`);
    } catch (err) {
      toast.error(err instanceof Error ? err.message : "Không thể kiểm tra OTA.");
    } finally {
      setBusy(null);
    }
  }

  return (
    <AnimatePresence>
      {open && (
        <motion.div
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          exit={{ opacity: 0 }}
          className="fixed inset-0 z-50 flex justify-end bg-[#1B2127]/35 backdrop-blur-sm"
          onClick={onClose}
        >
          <motion.aside
            initial={{ x: "100%" }}
            animate={{ x: 0 }}
            exit={{ x: "100%" }}
            transition={{ type: "spring", stiffness: 320, damping: 32 }}
            onClick={(e) => e.stopPropagation()}
            className="porcelain-solid flex h-full w-full max-w-md flex-col overflow-y-auto border-l hairline p-6"
          >
            {/* Header */}
            <div className="flex items-start justify-between border-b hairline pb-4">
              <div>
                <p className="font-mono text-[11px] uppercase tracking-[0.16em] text-jade">
                  Cloudflare D1 · Web ↔ Android
                </p>
                <h2 className="mt-1 font-serif text-2xl font-semibold text-ink">
                  Đồng bộ & Cập nhật OTA
                </h2>
              </div>
              <button
                type="button"
                onClick={onClose}
                aria-label="Đóng bảng đồng bộ"
                className="rounded-full p-2 text-ink-soft transition hover:bg-paper-deep hover:text-ink"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            {/* Cloud Sync Section */}
            <div className="mt-5 space-y-4">
              <div className="rounded-2xl border hairline bg-paper/65 p-4">
                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <Cloud className="h-4 w-4 text-jade" />
                    <span className="text-sm font-semibold text-ink">Cloud Sync (D1)</span>
                  </div>
                  <span
                    className={`rounded-full px-2.5 py-0.5 font-mono text-[10px] font-medium ${
                      d1Configured
                        ? "bg-jade-soft text-jade"
                        : "bg-cinnabar-soft text-cinnabar"
                    }`}
                  >
                    {d1Configured ? "D1 trực tuyến" : "Chưa gắn D1"}
                  </span>
                </div>

                {session ? (
                  <div className="mt-4 space-y-4">
                    <div className="flex items-center justify-between rounded-xl border hairline bg-white/90 px-3.5 py-3">
                      <div className="flex items-center gap-2.5">
                        <div className="flex h-9 w-9 items-center justify-center rounded-full bg-jade-soft font-mono text-sm font-bold text-jade">
                          {session.username.slice(0, 2).toUpperCase()}
                        </div>
                        <div>
                          <p className="text-sm font-semibold text-ink">@{session.username}</p>
                          <p className="font-mono text-[11px] text-ink-soft">
                            {session.lastSyncedAt
                              ? `Đồng bộ lúc ${new Date(session.lastSyncedAt).toLocaleTimeString("vi-VN")}`
                              : "Đã đăng nhập · Sẵn sàng đồng bộ"}
                          </p>
                        </div>
                      </div>
                      <CheckCircle2 className="h-4 w-4 text-jade" />
                    </div>

                    <div className="grid grid-cols-2 gap-2.5">
                      <motion.button
                        whileTap={{ scale: 0.97 }}
                        type="button"
                        disabled={busy !== null}
                        onClick={handlePush}
                        className="inline-flex items-center justify-center gap-2 rounded-xl bg-ink px-3.5 py-2.5 text-xs font-semibold text-white transition hover:bg-ink/90 disabled:opacity-50"
                      >
                        {busy === "push" ? (
                          <Loader2 className="h-4 w-4 animate-spin" />
                        ) : (
                          <CloudUpload className="h-4 w-4" />
                        )}
                        Đẩy lên Cloud
                      </motion.button>

                      <motion.button
                        whileTap={{ scale: 0.97 }}
                        type="button"
                        disabled={busy !== null}
                        onClick={handlePull}
                        className="inline-flex items-center justify-center gap-2 rounded-xl border border-jade/35 bg-jade-soft px-3.5 py-2.5 text-xs font-semibold text-jade transition hover:bg-jade/15 disabled:opacity-50"
                      >
                        {busy === "pull" ? (
                          <Loader2 className="h-4 w-4 animate-spin" />
                        ) : (
                          <CloudDownload className="h-4 w-4" />
                        )}
                        Tải từ Cloud
                      </motion.button>
                    </div>

                    <p className="text-[11px] leading-relaxed text-ink-soft">
                      Dữ liệu đồng bộ gồm: Môn học, Lịch thi, Thời khoá biểu, Ghi chú AI, Bộ ôn thi
                      (kèm lịch lặp ngắt quãng 1–3–7 ngày) và Mục tiêu GPA — tương thích 100% với app
                      Android StudyFlow v2.
                    </p>

                    <button
                      type="button"
                      onClick={handleLogout}
                      className="inline-flex w-full items-center justify-center gap-1.5 rounded-xl border hairline bg-white py-2 text-xs font-medium text-ink-soft transition hover:border-cinnabar/40 hover:text-cinnabar"
                    >
                      <LogOut className="h-3.5 w-3.5" />
                      Đăng xuất tài khoản
                    </button>
                  </div>
                ) : (
                  <form onSubmit={handleAuth} className="mt-4 space-y-3">
                    <div className="grid grid-cols-2 rounded-xl border hairline bg-white p-1">
                      <button
                        type="button"
                        onClick={() => setAuthMode("login")}
                        className={`inline-flex items-center justify-center gap-1.5 rounded-lg py-1.5 text-xs font-semibold transition ${
                          authMode === "login"
                            ? "bg-ink text-white"
                            : "text-ink-soft hover:text-ink"
                        }`}
                      >
                        <LogIn className="h-3.5 w-3.5" />
                        Đăng nhập
                      </button>
                      <button
                        type="button"
                        onClick={() => setAuthMode("register")}
                        className={`inline-flex items-center justify-center gap-1.5 rounded-lg py-1.5 text-xs font-semibold transition ${
                          authMode === "register"
                            ? "bg-ink text-white"
                            : "text-ink-soft hover:text-ink"
                        }`}
                      >
                        <UserPlus className="h-3.5 w-3.5" />
                        Đăng ký mới
                      </button>
                    </div>

                    <label className="block">
                      <span className="mb-1 block text-xs font-medium text-ink-soft">
                        Tên đăng nhập
                      </span>
                      <input
                        value={username}
                        onChange={(e) => setUsername(e.target.value)}
                        placeholder="vd: sinhvien_k68"
                        autoComplete="username"
                        className="w-full rounded-xl border hairline bg-white px-3.5 py-2.5 text-sm text-ink outline-none focus:border-jade"
                      />
                    </label>

                    <label className="block">
                      <span className="mb-1 block text-xs font-medium text-ink-soft">
                        Mật khẩu (tối thiểu 6 ký tự)
                      </span>
                      <input
                        type="password"
                        value={password}
                        onChange={(e) => setPassword(e.target.value)}
                        placeholder="••••••"
                        autoComplete={authMode === "register" ? "new-password" : "current-password"}
                        className="w-full rounded-xl border hairline bg-white px-3.5 py-2.5 text-sm text-ink outline-none focus:border-jade"
                      />
                    </label>

                    <button
                      type="submit"
                      disabled={busy !== null}
                      className="inline-flex w-full items-center justify-center gap-2 rounded-xl bg-jade px-4 py-2.5 text-sm font-semibold text-white transition hover:brightness-110 disabled:opacity-50"
                    >
                      {busy === "auth" ? (
                        <Loader2 className="h-4 w-4 animate-spin" />
                      ) : (
                        <ShieldCheck className="h-4 w-4" />
                      )}
                      {authMode === "register" ? "Tạo tài khoản Cloud Sync" : "Đăng nhập đồng bộ"}
                    </button>
                  </form>
                )}
              </div>

              {/* OTA Release Status Card */}
              <div className="rounded-2xl border hairline bg-paper/65 p-4">
                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <Smartphone className="h-4 w-4 text-cinnabar" />
                    <span className="text-sm font-semibold text-ink">Android App · OTA Release</span>
                  </div>
                  <button
                    type="button"
                    disabled={busy !== null}
                    onClick={handleRefreshOta}
                    className="inline-flex items-center gap-1 rounded-full border hairline bg-white px-2.5 py-1 text-[11px] font-medium text-ink-soft transition hover:text-ink"
                  >
                    <RefreshCw className={`h-3 w-3 ${busy === "ota" ? "animate-spin" : ""}`} />
                    Kiểm tra
                  </button>
                </div>

                {otaRelease ? (
                  <div className="mt-3 space-y-2.5">
                    <div className="flex items-baseline justify-between">
                      <span className="font-serif text-xl font-semibold text-ink">
                        v{otaRelease.version}
                      </span>
                      <span className="font-mono text-[11px] text-ink-soft">
                        Build #{otaRelease.versionCode}
                        {otaRelease.sizeBytes > 0
                          ? ` · ${(otaRelease.sizeBytes / (1024 * 1024)).toFixed(1)} MB`
                          : ""}
                      </span>
                    </div>
                    <p className="text-xs leading-relaxed text-ink-soft">
                      {otaRelease.releaseNotes}
                    </p>
                    <div className="flex items-center justify-between pt-1">
                      <span className="font-mono text-[10px] text-ink-soft">
                        {new Date(otaRelease.publishedAt).toLocaleDateString("vi-VN")}
                      </span>
                      {otaRelease.apkUrl ? (
                        <a
                          href={otaRelease.apkUrl}
                          target="_blank"
                          rel="noreferrer"
                          className="inline-flex items-center gap-1.5 rounded-full bg-cinnabar px-3 py-1.5 text-xs font-semibold text-white transition hover:brightness-110"
                        >
                          Tải APK
                          <ExternalLink className="h-3 w-3" />
                        </a>
                      ) : (
                        <span className="rounded-full bg-paper-deep px-2.5 py-1 font-mono text-[10px] text-ink-soft">
                          Chưa gắn link APK
                        </span>
                      )}
                    </div>
                  </div>
                ) : (
                  <p className="mt-3 text-xs text-ink-soft">
                    Bấm “Kiểm tra” để lấy thông tin bản phát hành mới nhất từ <code>/api/ota/latest</code>.
                  </p>
                )}
              </div>
            </div>
          </motion.aside>
        </motion.div>
      )}
    </AnimatePresence>
  );
}
