import { useEffect, useState } from "react";
import { motion } from "framer-motion";
import {
  Cloud,
  CloudUpload,
  CloudDownload,
  LogOut,
  LogIn,
  UserPlus,
  Loader2,
  CheckCircle2,
  ShieldCheck,
  Smartphone,
  RefreshCw,
  ExternalLink,
  Mic,
  HardDrive,
  Wifi,
  ChevronDown,
  ChevronUp,
  Copyright,
  Heart,
  Copy,
  Check,
  Server,
  Sun,
  Moon,
  Monitor,
} from "lucide-react";
import { toast } from "sonner";
import type { ApiHealth, OtaReleaseInfo, StudyAppState, SyncSession, ThemeMode } from "../types";
import {
  fetchLatestOtaRelease,
  loginSyncAccount,
  logoutSyncAccount,
  pullSyncState,
  pushSyncState,
  registerSyncAccount,
} from "../lib/sync";
import { PRIVACY_POLICY_SECTIONS } from "./LaunchGates";

interface SettingsViewProps {
  session: SyncSession | null;
  onSessionChange: (session: SyncSession | null) => void;
  currentState: StudyAppState;
  onApplyPulledState: (state: StudyAppState) => void;
  health: ApiHealth | null;
  onRefreshHealth: () => Promise<void>;
  otaRelease: OtaReleaseInfo | null;
  onOtaRefresh: (release: OtaReleaseInfo) => void;
  policyAcceptedAt: number | null;
  themeMode: ThemeMode;
  onThemeModeChange: (mode: ThemeMode) => void;
}

type MicPermissionState = "granted" | "denied" | "prompt" | "unknown";

const SUPPORT_CHANNELS = [
  {
    id: "momo",
    label: "Ví MoMo (Tác giả StudyFlow)",
    value: "09XX-XXX-XXX (Cập nhật số MoMo tác giả)",
    note: "Lời nhắn: Ung ho StudyFlow v2",
  },
  {
    id: "bank",
    label: "Chuyển khoản Ngân hàng / VietQR",
    value: "MB Bank · 0000-1234-5678-9 (Cập nhật STK tác giả)",
    note: "Hỗ trợ duy trì server Cloudflare & Gemini API",
  },
  {
    id: "bmc",
    label: "Buy Me a Coffee",
    value: "https://buymeacoffee.com/studyflow-v2",
    note: "Mời tác giả một ly cà phê sữa đá",
  },
];

export function SettingsView({
  session,
  onSessionChange,
  currentState,
  onApplyPulledState,
  health,
  onRefreshHealth,
  otaRelease,
  onOtaRefresh,
  policyAcceptedAt,
  themeMode,
  onThemeModeChange,
}: SettingsViewProps) {
  const [authMode, setAuthMode] = useState<"login" | "register">("login");
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [busy, setBusy] = useState<"auth" | "push" | "pull" | "ota" | "health" | "mic" | null>(null);
  const [workerOrigin] = useState(() =>
    typeof window !== "undefined" ? window.location.origin : "",
  );
  const [micStatus, setMicStatus] = useState<MicPermissionState>("unknown");
  const [online, setOnline] = useState(() =>
    typeof navigator !== "undefined" ? navigator.onLine : true,
  );
  const [policyExpanded, setPolicyExpanded] = useState(false);
  const [copiedId, setCopiedId] = useState<string | null>(null);

  const storageKb = (() => {
    try {
      const raw = localStorage.getItem("studyflow_v2_state") ?? "";
      return (new Blob([raw]).size / 1024).toFixed(1);
    } catch {
      return "0.0";
    }
  })();

  useEffect(() => {
    const onOnline = () => setOnline(true);
    const onOffline = () => setOnline(false);
    window.addEventListener("online", onOnline);
    window.addEventListener("offline", onOffline);

    if (navigator.permissions?.query) {
      navigator.permissions
        .query({ name: "microphone" as PermissionName })
        .then((res) => {
          setMicStatus(res.state as MicPermissionState);
          res.onchange = () => setMicStatus(res.state as MicPermissionState);
        })
        .catch(() => setMicStatus("prompt"));
    } else {
      setMicStatus("prompt");
    }

    return () => {
      window.removeEventListener("online", onOnline);
      window.removeEventListener("offline", onOffline);
    };
  }, []);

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
        toast.info("Tài khoản này chưa có bản sao lưu trên Cloud.");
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
    if (session) await logoutSyncAccount(session.token);
    onSessionChange(null);
    toast.info("Đã đăng xuất khỏi Cloud Sync.");
  }

  async function handleCheckHealth() {
    setBusy("health");
    try {
      await onRefreshHealth();
      toast.success("Đã làm mới trạng thái máy chủ Cloudflare Worker.");
    } finally {
      setBusy(null);
    }
  }

  async function handleRefreshOta() {
    setBusy("ota");
    try {
      const info = await fetchLatestOtaRelease();
      onOtaRefresh(info);
      toast.success(`Phiên bản Android mới nhất: v${info.version} (build #${info.versionCode})`);
    } catch (err) {
      toast.error(err instanceof Error ? err.message : "Không thể kiểm tra OTA.");
    } finally {
      setBusy(null);
    }
  }

  async function handleRequestMic() {
    setBusy("mic");
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      stream.getTracks().forEach((t) => t.stop());
      setMicStatus("granted");
      toast.success("Đã cấp quyền Micro ghi âm bài giảng!");
    } catch {
      setMicStatus("denied");
      toast.error("Quyền Micro bị từ chối. Hãy mở biểu tượng ổ khoá trên thanh địa chỉ trình duyệt.");
    } finally {
      setBusy(null);
    }
  }

  function handleCopySupport(id: string, text: string) {
    void navigator.clipboard.writeText(text);
    setCopiedId(id);
    toast.success("Đã sao chép thông tin ủng hộ — cảm ơn bạn rất nhiều!");
    setTimeout(() => setCopiedId(null), 2200);
  }

  return (
    <div className="space-y-6">
      <div>
        <p className="font-mono text-[11px] uppercase tracking-[0.16em] text-ink-soft">
          Hệ thống · Tài khoản · Quyền riêng tư
        </p>
        <h2 className="mt-1 font-serif text-3xl font-semibold text-ink">Cài đặt StudyFlow v2</h2>
      </div>

      <div className="grid gap-5 lg:grid-cols-12">
        {/* Theme Selector — Mực Đêm (Sumi Night) / Giấy ấm / Hệ thống */}
        <section className="porcelain flex flex-wrap items-center justify-between gap-4 rounded-3xl p-5 lg:col-span-12">
          <div>
            <p className="font-mono text-[10px] uppercase tracking-[0.16em] text-cinnabar">
              Giao diện đọc ban đêm · Mực Đêm (Sumi Night)
            </p>
            <h3 className="mt-0.5 font-serif text-lg font-semibold text-ink">
              Chế độ hiển thị Giấy ấm & Mực đêm
            </h3>
            <p className="mt-0.5 text-xs text-ink-soft">
              Bảo vệ mắt khi ôn thi khuya với bảng màu mực tàu ấm áp, giữ nguyên sắc son & ngọc bích.
            </p>
          </div>
          <div className="grid grid-cols-3 gap-1 rounded-2xl border hairline bg-paper p-1">
            {[
              { id: "system" as const, label: "Hệ thống", icon: Monitor },
              { id: "light" as const, label: "Giấy ấm", icon: Sun },
              { id: "dark" as const, label: "Mực đêm", icon: Moon },
            ].map(({ id, label, icon: Icon }) => {
              const active = themeMode === id;
              return (
                <button
                  key={id}
                  type="button"
                  onClick={() => onThemeModeChange(id)}
                  className={`inline-flex items-center justify-center gap-1.5 rounded-xl px-3.5 py-2 text-xs font-semibold transition ${
                    active ? "bg-ink text-white shadow-xs" : "text-ink-soft hover:text-ink"
                  }`}
                >
                  <Icon className="h-3.5 w-3.5" />
                  {label}
                </button>
              );
            })}
          </div>
        </section>

        {/* (a) Tài khoản & Đồng bộ Cloud D1 */}
        <section className="porcelain rounded-3xl p-6 lg:col-span-7">
          <div className="flex flex-wrap items-center justify-between gap-2 border-b hairline pb-3.5">
            <div className="flex items-center gap-2.5">
              <div className="flex h-9 w-9 items-center justify-center rounded-2xl bg-jade-soft text-jade">
                <Cloud className="h-4.5 w-4.5" />
              </div>
              <div>
                <p className="font-mono text-[10px] uppercase tracking-[0.16em] text-jade">
                  Cloudflare D1 Sync
                </p>
                <h3 className="font-serif text-lg font-semibold text-ink">
                  Tài khoản & Đồng bộ Cloud
                </h3>
              </div>
            </div>
            <button
              type="button"
              disabled={busy !== null}
              onClick={handleCheckHealth}
              className="inline-flex items-center gap-1 rounded-full border hairline bg-white px-3 py-1 text-[11px] font-semibold text-ink-soft hover:text-ink"
            >
              <RefreshCw className={`h-3 w-3 ${busy === "health" ? "animate-spin" : ""}`} />
              Kiểm tra API
            </button>
          </div>

          {/* Worker URL & Live Health Badges */}
          <div className="mt-4 rounded-2xl border hairline bg-paper/65 p-3.5">
            <div className="flex items-center justify-between gap-2 text-xs">
              <span className="inline-flex items-center gap-1.5 font-medium text-ink-soft">
                <Server className="h-3.5 w-3.5 text-ink" />
                Cloudflare Worker Endpoint
              </span>
              <span className="font-mono text-[11px] text-ink">{workerOrigin || "/api"}</span>
            </div>
            <div className="mt-2.5 flex flex-wrap gap-1.5">
              {[
                { label: "Gemini AI", ok: Boolean(health?.aiConfigured) },
                { label: "D1 Database", ok: Boolean(health?.d1Configured) },
                { label: "R2 Audio", ok: Boolean(health?.r2Configured) },
              ].map((b) => (
                <span
                  key={b.label}
                  className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 font-mono text-[10px] font-semibold ${
                    b.ok ? "bg-jade-soft text-jade" : "bg-cinnabar-soft text-cinnabar"
                  }`}
                >
                  <span className={`h-1.5 w-1.5 rounded-full ${b.ok ? "bg-jade" : "bg-cinnabar"}`} />
                  {b.label}: {b.ok ? "Sẵn sàng" : "Chưa gắn"}
                </span>
              ))}
            </div>
          </div>

          {session ? (
            <div className="mt-4 space-y-3.5">
              <div className="flex items-center justify-between rounded-2xl border hairline bg-white/90 px-4 py-3">
                <div className="flex items-center gap-3">
                  <div className="flex h-10 w-10 items-center justify-center rounded-full bg-jade-soft font-mono text-sm font-bold text-jade">
                    {session.username.slice(0, 2).toUpperCase()}
                  </div>
                  <div>
                    <p className="text-sm font-semibold text-ink">@{session.username}</p>
                    <p className="font-mono text-[11px] text-ink-soft">
                      {session.lastSyncedAt
                        ? `Đồng bộ gần nhất: ${new Date(session.lastSyncedAt).toLocaleString("vi-VN")}`
                        : "Đã đăng nhập · Sẵn sàng đồng bộ Web ↔ Android"}
                    </p>
                  </div>
                </div>
                <CheckCircle2 className="h-5 w-5 text-jade" />
              </div>

              <div className="grid grid-cols-2 gap-2.5">
                <motion.button
                  whileTap={{ scale: 0.97 }}
                  type="button"
                  disabled={busy !== null}
                  onClick={handlePush}
                  className="inline-flex items-center justify-center gap-2 rounded-xl bg-ink px-4 py-2.5 text-xs font-semibold text-white hover:bg-ink/90 disabled:opacity-50"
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
                  className="inline-flex items-center justify-center gap-2 rounded-xl border border-jade/35 bg-jade-soft px-4 py-2.5 text-xs font-semibold text-jade hover:bg-jade/15 disabled:opacity-50"
                >
                  {busy === "pull" ? (
                    <Loader2 className="h-4 w-4 animate-spin" />
                  ) : (
                    <CloudDownload className="h-4 w-4" />
                  )}
                  Tải từ Cloud
                </motion.button>
              </div>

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
              <div className="grid grid-cols-2 rounded-xl border hairline bg-paper p-1">
                <button
                  type="button"
                  onClick={() => setAuthMode("login")}
                  className={`inline-flex items-center justify-center gap-1.5 rounded-lg py-1.5 text-xs font-semibold transition ${
                    authMode === "login" ? "bg-ink text-white" : "text-ink-soft hover:text-ink"
                  }`}
                >
                  <LogIn className="h-3.5 w-3.5" />
                  Đăng nhập
                </button>
                <button
                  type="button"
                  onClick={() => setAuthMode("register")}
                  className={`inline-flex items-center justify-center gap-1.5 rounded-lg py-1.5 text-xs font-semibold transition ${
                    authMode === "register" ? "bg-ink text-white" : "text-ink-soft hover:text-ink"
                  }`}
                >
                  <UserPlus className="h-3.5 w-3.5" />
                  Đăng ký mới
                </button>
              </div>

              <div className="grid gap-2.5 sm:grid-cols-2">
                <input
                  value={username}
                  onChange={(e) => setUsername(e.target.value)}
                  placeholder="Tên đăng nhập (≥ 3 ký tự)"
                  autoComplete="username"
                  className="rounded-xl border hairline bg-white px-3.5 py-2.5 text-sm text-ink outline-none focus:border-jade"
                />
                <input
                  type="password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="Mật khẩu (≥ 6 ký tự)"
                  autoComplete={authMode === "register" ? "new-password" : "current-password"}
                  className="rounded-xl border hairline bg-white px-3.5 py-2.5 text-sm text-ink outline-none focus:border-jade"
                />
              </div>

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
        </section>

        {/* (b) Cập nhật OTA trong app */}
        <section className="porcelain flex flex-col justify-between rounded-3xl p-6 lg:col-span-5">
          <div>
            <div className="flex items-center justify-between gap-2 border-b hairline pb-3.5">
              <div className="flex items-center gap-2.5">
                <div className="flex h-9 w-9 items-center justify-center rounded-2xl bg-cinnabar-soft text-cinnabar">
                  <Smartphone className="h-4.5 w-4.5" />
                </div>
                <div>
                  <p className="font-mono text-[10px] uppercase tracking-[0.16em] text-cinnabar">
                    OTA Release · /api/ota/latest
                  </p>
                  <h3 className="font-serif text-lg font-semibold text-ink">Cập nhật ứng dụng</h3>
                </div>
              </div>
              <button
                type="button"
                disabled={busy !== null}
                onClick={handleRefreshOta}
                className="inline-flex items-center gap-1 rounded-full border hairline bg-white px-3 py-1 text-[11px] font-semibold text-ink-soft hover:text-ink"
              >
                <RefreshCw className={`h-3 w-3 ${busy === "ota" ? "animate-spin" : ""}`} />
                Kiểm tra
              </button>
            </div>

            <div className="mt-4 space-y-3">
              <div className="flex items-baseline justify-between rounded-2xl border hairline bg-paper/65 px-4 py-3">
                <span className="text-xs font-medium text-ink-soft">Phiên bản Web hiện tại</span>
                <span className="font-mono text-sm font-semibold text-ink">v2.0.0</span>
              </div>

              {otaRelease ? (
                <div className="rounded-2xl border hairline bg-paper/65 p-4">
                  <div className="flex items-baseline justify-between">
                    <span className="font-serif text-xl font-semibold text-ink">
                      Android v{otaRelease.version}
                    </span>
                    <span className="font-mono text-[11px] text-ink-soft">
                      Build #{otaRelease.versionCode}
                    </span>
                  </div>
                  <p className="mt-1.5 text-xs leading-relaxed text-ink-soft">
                    {otaRelease.releaseNotes}
                  </p>
                  <div className="mt-3 flex items-center justify-between">
                    <span className="font-mono text-[10px] text-ink-soft">
                      {new Date(otaRelease.publishedAt).toLocaleDateString("vi-VN")}
                    </span>
                    {otaRelease.apkUrl ? (
                      <a
                        href={otaRelease.apkUrl}
                        target="_blank"
                        rel="noreferrer"
                        className="inline-flex items-center gap-1.5 rounded-full bg-cinnabar px-3.5 py-1.5 text-xs font-semibold text-white hover:brightness-110"
                      >
                        Tải APK mới nhất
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
                <p className="text-xs text-ink-soft">
                  Bấm “Kiểm tra” để tải thông tin bản phát hành Android mới nhất.
                </p>
              )}
            </div>
          </div>
        </section>

        {/* (c) Quản lý Quyền ứng dụng */}
        <section className="porcelain rounded-3xl p-6 lg:col-span-6">
          <p className="font-mono text-[10px] uppercase tracking-[0.16em] text-ink-soft">
            Quyền trình duyệt & Thiết bị
          </p>
          <h3 className="mt-0.5 font-serif text-xl font-semibold text-ink">
            Quản lý Quyền ứng dụng
          </h3>

          <div className="mt-4 space-y-2.5">
            {/* Microphone */}
            <div className="flex items-center justify-between gap-3 rounded-2xl border hairline bg-paper/65 p-3.5">
              <div className="flex items-center gap-3">
                <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-cinnabar-soft text-cinnabar">
                  <Mic className="h-4 w-4" />
                </div>
                <div>
                  <p className="text-sm font-semibold text-ink">Micro ghi âm bài giảng</p>
                  <p className="text-xs text-ink-soft">
                    {micStatus === "granted"
                      ? "Đã cấp quyền — sẵn sàng ghi âm AI"
                      : micStatus === "denied"
                        ? "Đang bị chặn trong cài đặt trình duyệt"
                        : "Chưa cấp quyền ghi âm"}
                  </p>
                </div>
              </div>
              {micStatus === "granted" ? (
                <span className="rounded-full bg-jade-soft px-3 py-1 font-mono text-[11px] font-semibold text-jade">
                  Đã bật
                </span>
              ) : (
                <button
                  type="button"
                  disabled={busy === "mic"}
                  onClick={handleRequestMic}
                  className="rounded-full bg-ink px-3.5 py-1.5 text-xs font-semibold text-white hover:bg-ink/90 disabled:opacity-50"
                >
                  {busy === "mic" ? "Đang xin..." : "Cấp quyền"}
                </button>
              )}
            </div>

            {/* Local Storage */}
            <div className="flex items-center justify-between gap-3 rounded-2xl border hairline bg-paper/65 p-3.5">
              <div className="flex items-center gap-3">
                <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-jade-soft text-jade">
                  <HardDrive className="h-4 w-4" />
                </div>
                <div>
                  <p className="text-sm font-semibold text-ink">Bộ nhớ cục bộ (Offline)</p>
                  <p className="text-xs text-ink-soft">Đang sử dụng {storageKb} KB dữ liệu học tập</p>
                </div>
              </div>
              <span className="rounded-full bg-jade-soft px-3 py-1 font-mono text-[11px] font-semibold text-jade">
                Hoạt động
              </span>
            </div>

            {/* Network / API */}
            <div className="flex items-center justify-between gap-3 rounded-2xl border hairline bg-paper/65 p-3.5">
              <div className="flex items-center gap-3">
                <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-paper-deep text-ink">
                  <Wifi className="h-4 w-4" />
                </div>
                <div>
                  <p className="text-sm font-semibold text-ink">Mạng & Gemini API</p>
                  <p className="text-xs text-ink-soft">
                    {online ? "Kết nối Internet ổn định" : "Đang ở chế độ ngoại tuyến (Offline)"}
                  </p>
                </div>
              </div>
              <span
                className={`rounded-full px-3 py-1 font-mono text-[11px] font-semibold ${
                  online ? "bg-jade-soft text-jade" : "bg-cinnabar-soft text-cinnabar"
                }`}
              >
                {online ? "Trực tuyến" : "Offline"}
              </span>
            </div>
          </div>
        </section>

        {/* (d) Chính sách & Quyền riêng tư + (e) Bản quyền */}
        <section className="space-y-4 lg:col-span-6">
          <div className="porcelain rounded-3xl p-6">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <ShieldCheck className="h-4.5 w-4.5 text-jade" />
                <h3 className="font-serif text-xl font-semibold text-ink">
                  Chính sách & Bảo mật
                </h3>
              </div>
              <span className="rounded-full bg-jade-soft px-2.5 py-1 font-mono text-[10px] font-semibold text-jade">
                {policyAcceptedAt
                  ? `Đã đồng ý · ${new Date(policyAcceptedAt).toLocaleDateString("vi-VN")}`
                  : "Đã đồng ý"}
              </span>
            </div>

            <button
              type="button"
              onClick={() => setPolicyExpanded((e) => !e)}
              className="mt-3 flex w-full items-center justify-between rounded-2xl border hairline bg-paper/65 px-4 py-2.5 text-xs font-semibold text-ink hover:bg-white"
            >
              <span>Xem toàn văn Chính sách quyền riêng tư</span>
              {policyExpanded ? (
                <ChevronUp className="h-4 w-4 text-ink-soft" />
              ) : (
                <ChevronDown className="h-4 w-4 text-ink-soft" />
              )}
            </button>

            {policyExpanded && (
              <div className="mt-3 max-h-56 space-y-2.5 overflow-y-auto rounded-2xl border hairline bg-paper/50 p-4 text-xs leading-relaxed text-ink-soft">
                {PRIVACY_POLICY_SECTIONS.map((sec) => (
                  <div key={sec.title}>
                    <p className="font-semibold text-ink">{sec.title}</p>
                    <p className="mt-0.5">{sec.body}</p>
                  </div>
                ))}
              </div>
            )}
          </div>

          {/* (e) Bản quyền */}
          <div className="porcelain rounded-3xl p-6">
            <div className="flex items-center gap-2">
              <Copyright className="h-4.5 w-4.5 text-ink" />
              <h3 className="font-serif text-xl font-semibold text-ink">Bản quyền & Công nghệ</h3>
            </div>
            <p className="mt-2 text-xs leading-relaxed text-ink-soft">
              <strong className="text-ink">StudyFlow v2 © 2026</strong> — Không gian học tập thông
              minh dành cho sinh viên đại học Việt Nam. Bảo lưu mọi quyền đối với thiết kế giao diện
              Editorial Ink-Wash & mã nguồn ứng dụng.
            </p>
            <div className="mt-3 flex flex-wrap gap-1.5">
              {[
                "React 19",
                "Framer Motion",
                "Cloudflare Workers & D1",
                "Google Gemini API",
                "Kotlin Jetpack Compose",
              ].map((tech) => (
                <span
                  key={tech}
                  className="rounded-full border hairline bg-paper/75 px-2.5 py-1 font-mono text-[10px] font-medium text-ink"
                >
                  {tech}
                </span>
              ))}
            </div>
          </div>
        </section>

        {/* (f) Ủng hộ tác giả */}
        <section className="porcelain relative overflow-hidden rounded-3xl p-6 lg:col-span-12">
          <div className="pointer-events-none absolute -right-10 -top-10 h-40 w-40 rounded-full bg-cinnabar/10 blur-3xl" />
          <div className="flex flex-wrap items-start justify-between gap-3">
            <div className="flex items-start gap-3">
              <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-2xl bg-cinnabar-soft text-cinnabar">
                <Heart className="h-5 w-5" />
              </div>
              <div>
                <p className="font-mono text-[10px] uppercase tracking-[0.16em] text-cinnabar">
                  Ủng hộ tác giả · Cộng đồng sinh viên
                </p>
                <h3 className="mt-0.5 font-serif text-xl font-semibold text-ink">
                  Tiếp thêm động lực phát triển StudyFlow v2
                </h3>
                <p className="mt-1 max-w-2xl text-xs leading-relaxed text-ink-soft">
                  StudyFlow v2 được xây dựng miễn phí và không quảng cáo. Nếu ứng dụng giúp bạn ôn
                  thi hiệu quả hơn, bạn có thể mời tác giả một ly cà phê để duy trì máy chủ và ra
                  mắt thêm tính năng mới.
                </p>
              </div>
            </div>
          </div>

          <div className="mt-4 grid gap-3 md:grid-cols-3">
            {SUPPORT_CHANNELS.map((ch) => (
              <div
                key={ch.id}
                className="flex flex-col justify-between rounded-2xl border hairline bg-paper/70 p-4"
              >
                <div>
                  <p className="text-xs font-semibold text-ink">{ch.label}</p>
                  <p className="mt-1 break-all font-mono text-xs text-cinnabar">{ch.value}</p>
                  <p className="mt-1 text-[11px] text-ink-soft">{ch.note}</p>
                </div>
                <button
                  type="button"
                  onClick={() => handleCopySupport(ch.id, ch.value)}
                  className="mt-3 inline-flex items-center justify-center gap-1.5 rounded-full border hairline bg-white px-3 py-1.5 text-xs font-semibold text-ink transition hover:border-cinnabar/40 hover:text-cinnabar"
                >
                  {copiedId === ch.id ? (
                    <>
                      <Check className="h-3.5 w-3.5 text-jade" />
                      Đã sao chép
                    </>
                  ) : (
                    <>
                      <Copy className="h-3.5 w-3.5" />
                      Sao chép thông tin
                    </>
                  )}
                </button>
              </div>
            ))}
          </div>
        </section>
      </div>
    </div>
  );
}
