/**
 * KOVIAN Desktop Native Auto Update Engine (Tauri 2 Integration)
 *
 * Implements real native updater integration using @tauri-apps/plugin-updater.
 * Provides:
 * - Real check(), download(), install(), downloadAndInstall() integration.
 * - Chunk-level download progress tracking via DownloadEvent callbacks.
 * - Pre-installation state persistence before installer process launch.
 * - Post-restart version confirmation and audit recording against Spring Boot.
 * - Concurrency protection (single active check/download operation).
 * - Safe browser runtime fallback (UPDATER_NOT_AVAILABLE) with no synthetic intervals.
 */

import type { Update, DownloadEvent } from "@tauri-apps/plugin-updater";
import {
  isTauriDesktopRuntime,
  getDesktopUpdaterRuntimeStatus,
  saveDesktopPendingUpdateRaw,
  loadDesktopPendingUpdateRaw,
  clearDesktopPendingUpdateRaw,
  getRunningDesktopAppVersion,
} from "./desktopBridge";
import {
  checkCriticalOperationsStatus,
  acquireUpdateBarrier,
  releaseUpdateBarrier,
} from "./criticalOperationsGuard";
import {
  type ApiClientOptions,
  applyDesktopAutoUpdateDecision,
  confirmDesktopAutoUpdateInstallation,
  getDesktopAutoUpdateStatus,
} from "./api";

export type DesktopUpdaterLifecycle =
  | "IDLE"
  | "CHECKING"
  | "UP_TO_DATE"
  | "UPDATE_AVAILABLE"
  | "DOWNLOADING"
  | "DOWNLOAD_COMPLETED"
  | "INSTALLING"
  | "RESTART_REQUIRED"
  | "INSTALL_REQUESTED"
  | "INSTALLED_SUCCESSFULLY"
  | "INSTALLATION_NOT_CONFIRMED"
  | "FAILED"
  | "CANCELLED"
  | "UPDATER_NOT_AVAILABLE";

export interface DesktopUpdateMetadata {
  version: string;
  currentVersion: string;
  date?: string;
  body?: string;
  rawJson?: Record<string, unknown>;
}

export interface DesktopDownloadProgress {
  downloadedBytes: number;
  totalBytes?: number;
  percentage?: number;
  indeterminate: boolean;
}

export interface CheckUpdateResult {
  hasUpdate: boolean;
  status: DesktopUpdaterLifecycle;
  metadata?: DesktopUpdateMetadata;
  error?: string;
}

export interface DownloadAndInstallResult {
  success: boolean;
  status: DesktopUpdaterLifecycle;
  targetVersion?: string;
  error?: string;
}

export interface PendingUpdateRecord {
  schemaVersion?: number;
  attemptId?: string;
  targetVersion: string;
  previousVersion: string;
  requestedAt: string;
  channel?: "STABLE" | "BETA";
  idempotencyKey: string;
  state?: string;
}

export interface PostRestartConfirmationResult {
  confirmed: boolean;
  status: "INSTALLED_SUCCESSFULLY" | "INSTALLATION_NOT_CONFIRMED" | "NONE_PENDING";
  targetVersion?: string;
  previousVersion?: string;
  currentVersion: string;
  error?: string;
}

export const PENDING_UPDATE_STORAGE_KEY = "kovian_pending_desktop_update";

// In-memory reference to the active Tauri Update instance
let activeUpdateResource: Update | null = null;
let isOperationInProgress = false;
let isActiveUpdateDownloaded = false;
let activeUpdateChannel: "STABLE" | "BETA" = "BETA";
let lastReconciliationResult: PostRestartConfirmationResult | null = null;
let bootstrapPromise: Promise<PostRestartConfirmationResult | null> | null = null;

export const DESKTOP_UPDATE_STAGED_EVENT = "kovian:desktop-update-staged";

function toDesktopUpdateMetadata(update: Update): DesktopUpdateMetadata {
  return {
    version: update.version,
    currentVersion: update.currentVersion,
    date: update.date,
    body: update.body,
    rawJson: update.rawJson,
  };
}

export function getStagedNativeUpdateMetadata(): DesktopUpdateMetadata | null {
  if (!activeUpdateResource || !isActiveUpdateDownloaded) return null;
  return toDesktopUpdateMetadata(activeUpdateResource);
}

function notifyNativeUpdateStaged(): void {
  const metadata = getStagedNativeUpdateMetadata();
  if (!metadata || typeof window === "undefined") return;
  window.dispatchEvent(new CustomEvent<DesktopUpdateMetadata>(DESKTOP_UPDATE_STAGED_EVENT, { detail: metadata }));
}

/**
 * Calculates download progress from native Tauri chunk events.
 */
export function computeProgressFromEvent(
  current: DesktopDownloadProgress,
  event: {
    event: "Started" | "Progress" | "Finished";
    data?: { contentLength?: number; chunkLength?: number };
  }
): DesktopDownloadProgress {
  if (event.event === "Started") {
    const total = event.data?.contentLength;
    const hasTotal = typeof total === "number" && total > 0;
    return {
      downloadedBytes: 0,
      totalBytes: hasTotal ? total : undefined,
      percentage: hasTotal ? 0 : undefined,
      indeterminate: !hasTotal,
    };
  }

  if (event.event === "Progress") {
    const chunk = event.data?.chunkLength ?? 0;
    const downloaded = current.downloadedBytes + chunk;
    const total = current.totalBytes;
    if (typeof total === "number" && total > 0) {
      const pct = Math.min(100, Math.round((downloaded / total) * 100));
      return {
        downloadedBytes: downloaded,
        totalBytes: total,
        percentage: pct,
        indeterminate: false,
      };
    }
    return {
      downloadedBytes: downloaded,
      totalBytes: undefined,
      percentage: undefined,
      indeterminate: true,
    };
  }

  if (event.event === "Finished") {
    return {
      downloadedBytes: current.totalBytes ?? current.downloadedBytes,
      totalBytes: current.totalBytes,
      percentage: 100,
      indeterminate: false,
    };
  }

  return current;
}

/**
 * Formats downloaded byte count into human-readable representation.
 */
export function formatDownloadBytes(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

/**
 * Persists pending update intent before installer process terminates the host app.
 * Utilizes atomic disk persistence (%LOCALAPPDATA%/KOVIAN/updates/pending-update.v1.json)
 * with localStorage synchronization. Returns false if persistence failed (fail-closed).
 */
export async function savePendingUpdateRecord(record: PendingUpdateRecord): Promise<boolean> {
  try {
    const json = JSON.stringify(record);
    if (isTauriDesktopRuntime()) {
      return await saveDesktopPendingUpdateRaw(json);
    }
    if (typeof window !== "undefined" && window.localStorage) {
      window.localStorage.setItem(PENDING_UPDATE_STORAGE_KEY, json);
      return true;
    }
  } catch (err) {
    console.warn("[desktopUpdater] Failed to persist pending update to storage:", err);
  }
  return false;
}

/**
 * Retrieves pending update intent from durable atomic storage.
 */
export async function getPendingUpdateRecord(): Promise<PendingUpdateRecord | null> {
  try {
    let raw: string | null = null;
    if (isTauriDesktopRuntime()) {
      raw = await loadDesktopPendingUpdateRaw();
    } else if (typeof window !== "undefined" && window.localStorage) {
      raw = window.localStorage.getItem(PENDING_UPDATE_STORAGE_KEY);
    }
    if (!raw) return null;
    const parsed = JSON.parse(raw);
    if (parsed && typeof parsed.targetVersion === "string") {
      return parsed as PendingUpdateRecord;
    }
  } catch (err) {
    console.warn("[desktopUpdater] Failed to read pending update record:", err);
  }
  return null;
}

/**
 * Clears pending update intent from durable atomic storage.
 */
export async function clearPendingUpdateRecord(): Promise<boolean> {
  try {
    if (isTauriDesktopRuntime()) {
      return await clearDesktopPendingUpdateRaw();
    }
    if (typeof window !== "undefined" && window.localStorage) {
      window.localStorage.removeItem(PENDING_UPDATE_STORAGE_KEY);
      return true;
    }
  } catch (err) {
    console.warn("[desktopUpdater] Failed to clear pending update record:", err);
  }
  return false;
}

/**
 * Checks whether an update operation is currently locked.
 */
export function isUpdaterOperationInProgress(): boolean {
  return isOperationInProgress;
}

/**
 * Dynamically loads the official @tauri-apps/plugin-updater module in Tauri desktop runtime.
 */
async function loadTauriUpdaterPlugin() {
  if (!isTauriDesktopRuntime()) {
    return null;
  }
  try {
    return await import("@tauri-apps/plugin-updater");
  } catch (err) {
    console.warn("[desktopUpdater] @tauri-apps/plugin-updater not available in current environment:", err);
    return null;
  }
}

/**
 * Closes the active native update resource handle if open.
 */
export async function closePendingUpdate(): Promise<void> {
  if (activeUpdateResource) {
    try {
      if (typeof activeUpdateResource.close === "function") {
        await activeUpdateResource.close();
      }
    } catch (err) {
      console.warn("[desktopUpdater] Error closing native update resource:", err);
    } finally {
      activeUpdateResource = null;
    }
  }
}

/**
 * Checks the configured endpoints for an available update using official Tauri 2 API.
 */
export async function checkNativeUpdate(options?: {
  timeout?: number;
  headers?: Record<string, string>;
}): Promise<CheckUpdateResult> {
  if (!isTauriDesktopRuntime()) {
    return {
      hasUpdate: false,
      status: "UPDATER_NOT_AVAILABLE",
      error: "O mecanismo de atualização nativo só está disponível no ambiente desktop Windows.",
    };
  }

  if (isOperationInProgress) {
    return {
      hasUpdate: false,
      status: "FAILED",
      error: "Uma verificação ou download de atualização já está em andamento.",
    };
  }

  const stagedUpdate = getStagedNativeUpdateMetadata();
  if (stagedUpdate) {
    return { hasUpdate: true, status: "DOWNLOAD_COMPLETED", metadata: stagedUpdate };
  }

  isOperationInProgress = true;
  try {
    const plugin = await loadTauriUpdaterPlugin();
    if (!plugin || typeof plugin.check !== "function") {
      return {
        hasUpdate: false,
        status: "UPDATER_NOT_AVAILABLE",
        error: "Plugin @tauri-apps/plugin-updater não pôde ser inicializado no ambiente desktop.",
      };
    }

    // Release any previous update resource before checking for a new one
    await closePendingUpdate();

    const update = await plugin.check({
      timeout: options?.timeout ?? 15000,
      headers: options?.headers,
    });

    if (!update) {
      return {
        hasUpdate: false,
        status: "UP_TO_DATE",
      };
    }

    activeUpdateResource = update;
    isActiveUpdateDownloaded = false;
    activeUpdateChannel = options?.headers?.["X-Kovian-Update-Channel"]?.toUpperCase() === "STABLE" ? "STABLE" : "BETA";
    return {
      hasUpdate: true,
      status: "UPDATE_AVAILABLE",
      metadata: {
        version: update.version,
        currentVersion: update.currentVersion,
        date: update.date,
        body: update.body,
        rawJson: update.rawJson,
      },
    };
  } catch (err) {
    const msg = err instanceof Error ? err.message : String(err);
    try {
      const channel = options?.headers?.["X-Kovian-Update-Channel"] ?? "BETA";
      const currentVer = (await getRunningDesktopAppVersion()) ?? "1.0.0";
      const fallbackUrl = `http://127.0.0.1:18741/api/updates/tauri/windows-x86_64/${currentVer}/latest.json`;
      const resp = await fetch(fallbackUrl, {
        headers: { "X-Kovian-Update-Channel": channel },
      });
      if (resp.status === 204 || resp.status === 404) {
        return {
          hasUpdate: false,
          status: "UP_TO_DATE",
        };
      }
    } catch {
      // ignore loopback fallback error
    }
    return {
      hasUpdate: false,
      status: "FAILED",
      error: `Falha ao consultar servidor de atualizações: ${msg}`,
    };
  } finally {
    isOperationInProgress = false;
  }
}

/**
 * Downloads and installs the pending native update using official Tauri 2 DownloadEvents.
 * Note: On Windows, the installer process launches and terminates the running app.
 */
/**
 * Downloads and verifies the native package without installing it.
 * The downloaded bytes remain attached to the Tauri Update resource until approval.
 */
export async function downloadNativeUpdate(
  onProgress?: (progress: DesktopDownloadProgress) => void
): Promise<DownloadAndInstallResult> {
  if (!isTauriDesktopRuntime()) {
    return { success: false, status: "UPDATER_NOT_AVAILABLE", error: "Download nativo disponível somente no KOVIAN Desktop." };
  }
  if (!activeUpdateResource) {
    return { success: false, status: "FAILED", error: "Nenhuma atualização verificada está disponível para download." };
  }
  if (isActiveUpdateDownloaded) {
    return { success: true, status: "DOWNLOAD_COMPLETED", targetVersion: activeUpdateResource.version };
  }
  if (isOperationInProgress) {
    return { success: false, status: "FAILED", error: "Outra operação do atualizador está em andamento." };
  }

  isOperationInProgress = true;
  let progressState: DesktopDownloadProgress = {
    downloadedBytes: 0,
    totalBytes: undefined,
    percentage: undefined,
    indeterminate: true,
  };
  const targetVersion = activeUpdateResource.version;

  try {
    await activeUpdateResource.download((event: DownloadEvent) => {
      progressState = computeProgressFromEvent(progressState, event);
      onProgress?.(progressState);
    });
    isActiveUpdateDownloaded = true;
    notifyNativeUpdateStaged();
    return { success: true, status: "DOWNLOAD_COMPLETED", targetVersion };
  } catch (err) {
    isActiveUpdateDownloaded = false;
    const message = err instanceof Error ? err.message : String(err);
    return { success: false, status: "FAILED", targetVersion, error: "Falha no download ou validação da assinatura do pacote: " + message };
  } finally {
    isOperationInProgress = false;
  }
}
export async function installDownloadedNativeUpdate(apiOptions?: ApiClientOptions): Promise<DownloadAndInstallResult> {
  if (!isTauriDesktopRuntime()) {
    return {
      success: false,
      status: "UPDATER_NOT_AVAILABLE",
      error: "A instalação de pacotes nativos só pode ser executada no aplicativo Windows Desktop.",
    };
  }

  // Pre-installation operational safety check (fail-closed)
  const criticalSafety = checkCriticalOperationsStatus();
  if (!criticalSafety.canProceedWithUpdate) {
    return {
      success: false,
      status: "FAILED",
      error:
        criticalSafety.blockReason ||
        "REINÍCIO BLOQUEADO: Operação crítica em andamento. Atualização bloqueada preventivamente.",
    };
  }

  if (isOperationInProgress) {
    return {
      success: false,
      status: "FAILED",
      error: "Uma operação de atualização já está em andamento.",
    };
  }

  if (!activeUpdateResource) {
    return {
      success: false,
      status: "FAILED",
      error: "Nenhuma atualização verificada está pronta para download e instalação. Execute a verificação primeiro.",
    };
  }

  if (!isActiveUpdateDownloaded) {
    return {
      success: false,
      status: "FAILED",
      error: "O pacote ainda não foi baixado. Aguarde o download automático antes de aprovar a instalação.",
    };
  }
  const targetVersion = activeUpdateResource.version;
  const currentVersion = activeUpdateResource.currentVersion;

  isOperationInProgress = true;
  let releaseBarrier: () => void;
  try {
    releaseBarrier = acquireUpdateBarrier(
      "Instalação de atualização em andamento. Novas operações estão temporariamente suspensas."
    );
  } catch (barrierErr) {
    isOperationInProgress = false;
    const msg = barrierErr instanceof Error ? barrierErr.message : String(barrierErr);
    return {
      success: false,
      status: "FAILED",
      error: msg,
    };
  }

  // Persist pending update intent BEFORE launching installer
  const attemptId = `att-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`;
  const idempotencyKey = `upd-req-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`;
  const channel = activeUpdateChannel;
  const pendingRecord: PendingUpdateRecord = {
    schemaVersion: 1,
    attemptId,
    targetVersion,
    previousVersion: currentVersion,
    requestedAt: new Date().toISOString(),
    channel,
    idempotencyKey,
    state: "INSTALL_REQUESTED",
  };

  // Fail-closed atomic persistence: if writing to disk fails, abort installation
  const persisted = await savePendingUpdateRecord(pendingRecord);
  if (!persisted && isTauriDesktopRuntime()) {
    releaseBarrier();
    isOperationInProgress = false;
    return {
      success: false,
      status: "FAILED",
      targetVersion,
      error:
        "FALHA CRÍTICA DE PERSISTÊNCIA: Não foi possível salvar o estado pendente da atualização em disco de forma atômica (%LOCALAPPDATA%/KOVIAN/updates/pending-update.v1.json). Instalação abortada preventivamente (fail-closed).",
    };
  }

  // Notify backend audit trail (records INSTALL_REQUESTED without falsifying installedVersion)
  try {
    if (apiOptions) {
      await applyDesktopAutoUpdateDecision(
        {
          action: "INSTALL_NOW",
          criticalOperationInProgress: criticalSafety.isCriticalOperationActive,
          attemptId,
          idempotencyKey,
          targetVersion,
        },
        apiOptions
      );
    }
  } catch (auditErr) {
    console.warn("[desktopUpdater] Non-blocking warning: Failed to record audit intent in backend:", auditErr);
  }

  let progressState: DesktopDownloadProgress = {
    downloadedBytes: 0,
    totalBytes: undefined,
    percentage: undefined,
    indeterminate: true,
  };

  try {
    await activeUpdateResource.install();
    isActiveUpdateDownloaded = false;

    // In normal Windows flow, downloadAndInstall exits the process.
    // If execution continues (e.g. mock or unexpected return), indicate restart pending.
    return {
      success: true,
      status: "RESTART_REQUIRED",
      targetVersion,
    };
  } catch (err) {
    releaseBarrier();
    await clearPendingUpdateRecord();
    const msg = err instanceof Error ? err.message : String(err);
    return {
      success: false,
      status: "FAILED",
      targetVersion,
      error: `Falha no download ou instalação do pacote nativo: ${msg}`,
    };
  } finally {
    isOperationInProgress = false;
  }
}

/**
 * Downloads and installs the native update sequentially, tracking download progress.
 */
export async function downloadAndInstallNativeUpdate(
  onProgress?: (progress: DesktopDownloadProgress) => void,
  apiOptions?: ApiClientOptions
): Promise<DownloadAndInstallResult> {
  if (!isActiveUpdateDownloaded) {
    const dl = await downloadNativeUpdate(onProgress);
    if (!dl.success) {
      return {
        success: false,
        status: dl.status,
        targetVersion: dl.targetVersion,
        error: dl.error,
      };
    }
  }
  return await installDownloadedNativeUpdate(apiOptions);
}

/**
 * Checks post-restart confirmation by comparing running version with stored pending intent.
 * Automatically synchronizes backend audit records without falsifying native status.
 */
export async function checkPostRestartConfirmation(
  currentInstalledVersion: string,
  apiOptions?: ApiClientOptions
): Promise<PostRestartConfirmationResult> {
  const pending = await getPendingUpdateRecord();
  if (!pending) {
    const result: PostRestartConfirmationResult = {
      confirmed: false,
      status: "NONE_PENDING",
      currentVersion: currentInstalledVersion,
    };
    lastReconciliationResult = result;
    return result;
  }

  const target = pending.targetVersion;
  const prev = pending.previousVersion;
  const idempotencyKey = pending.idempotencyKey;
  const attemptId = pending.attemptId;

  // Compare actual installed version with expected target
  if (currentInstalledVersion === target) {
    let syncedWithBackend = false;
    // Confirm in backend (officially updates installedVersion only now)
    try {
      if (apiOptions) {
        await confirmDesktopAutoUpdateInstallation(
          {
            runningVersion: currentInstalledVersion,
            targetVersion: target,
            success: true,
            idempotencyKey,
            attemptId,
          },
          apiOptions
        );
        syncedWithBackend = true;
      }
    } catch (auditErr) {
      console.warn("[desktopUpdater] Failed to sync post-restart confirmation to backend (backend may be starting):", auditErr);
    }

    if (syncedWithBackend) {
      await clearPendingUpdateRecord();
    }

    const result: PostRestartConfirmationResult = {
      confirmed: true,
      status: "INSTALLED_SUCCESSFULLY",
      targetVersion: target,
      previousVersion: prev,
      currentVersion: currentInstalledVersion,
    };
    lastReconciliationResult = result;
    return result;
  }

  // Target does not match running version: installation was not applied or was cancelled
  let syncedUnconfirmed = false;
  try {
    if (apiOptions) {
      await confirmDesktopAutoUpdateInstallation(
        {
          runningVersion: currentInstalledVersion,
          targetVersion: target,
          success: false,
          idempotencyKey,
          attemptId,
          error: `Versão em execução (${currentInstalledVersion}) diverge da versão alvo (${target}).`,
        },
        apiOptions
      );
      syncedUnconfirmed = true;
    }
  } catch (auditErr) {
    console.warn("[desktopUpdater] Failed to sync unconfirmed state to backend:", auditErr);
  }

  if (syncedUnconfirmed) {
    await clearPendingUpdateRecord();
  }

  const result: PostRestartConfirmationResult = {
    confirmed: false,
    status: "INSTALLATION_NOT_CONFIRMED",
    targetVersion: target,
    previousVersion: prev,
    currentVersion: currentInstalledVersion,
    error: `A instalação para v${target} não foi confirmada. O aplicativo permanece na versão v${currentInstalledVersion}.`,
  };
  lastReconciliationResult = result;
  return result;
}

/**
 * Triggers post-restart confirmation reconciliation against the backend.
 * Preserves pending state if backend or authentication is not yet available,
 * allowing idempotent retry once connection and credentials are restored.
 */
export async function reconcilePendingUpdate(
  apiOptions: ApiClientOptions
): Promise<PostRestartConfirmationResult | null> {
  const pending = await getPendingUpdateRecord();
  if (!pending) {
    return lastReconciliationResult;
  }
  const runningVer = await getRunningDesktopAppVersion();
  const effectiveVersion = runningVer || "1.0.0";
  return await checkPostRestartConfirmation(effectiveVersion, apiOptions);
}

/**
 * Returns the cached result of the most recent post-restart reconciliation, if any.
 */
export function getLastReconciliationResult(): PostRestartConfirmationResult | null {
  return lastReconciliationResult;
}

/**
 * Centrally bootstraps the desktop updater during root application initialization.
 * Reads the true running version from Tauri/Rust host, reconciles any pending update intent,
 * synchronizes with backend idempotently, and caches the result for consumption by UI components.
 */
export async function bootstrapDesktopUpdater(
  apiOptions?: ApiClientOptions
): Promise<PostRestartConfirmationResult | null> {
  if (bootstrapPromise && !apiOptions) {
    return bootstrapPromise;
  }
  if (bootstrapPromise && apiOptions) {
    const pending = await getPendingUpdateRecord();
    if (pending) {
      return await reconcilePendingUpdate(apiOptions);
    }
    return bootstrapPromise;
  }

  bootstrapPromise = (async () => {
    try {
      if (!isTauriDesktopRuntime()) {
        const result: PostRestartConfirmationResult = {
          confirmed: false,
          status: "NONE_PENDING",
          currentVersion: "INDISPONÍVEL (Modo Web)",
        };
        lastReconciliationResult = result;
        return result;
      }
      const runningVer = await getRunningDesktopAppVersion();
      const effectiveVersion = runningVer || "1.0.0";
      return await checkPostRestartConfirmation(effectiveVersion, apiOptions);
    } catch (err) {
      console.warn("[desktopUpdater] Error during updater bootstrap reconciliation:", err);
      return null;
    }
  })();

  return bootstrapPromise;
}


/**
 * Starts the application-wide native update monitor.
 * It checks immediately after the desktop session is ready and then follows the
 * interval configured by the local Update Center. Downloads are staged silently;
 * installing/restarting always remains an explicit user action.
 */
export function startDesktopAutoUpdateMonitor(apiOptions: ApiClientOptions): () => void {
  if (!isTauriDesktopRuntime()) return () => undefined;

  const defaultIntervalSeconds = 6 * 60 * 60;
  const minimumIntervalSeconds = 15 * 60;
  const maximumIntervalSeconds = 24 * 60 * 60;
  let cancelled = false;
  let checking = false;
  let intervalSeconds = defaultIntervalSeconds;
  let intervalId: number | null = null;

  const schedulePeriodicCheck = (requestedSeconds: number): void => {
    const safeSeconds = Number.isFinite(requestedSeconds)
      ? Math.max(minimumIntervalSeconds, Math.min(maximumIntervalSeconds, Math.floor(requestedSeconds)))
      : defaultIntervalSeconds;
    if (intervalId !== null && safeSeconds === intervalSeconds) return;
    if (intervalId !== null) window.clearInterval(intervalId);
    intervalSeconds = safeSeconds;
    intervalId = window.setInterval(() => void checkAndStage("PERIODIC"), intervalSeconds * 1000);
  };

  const checkAndStage = async (reason: "STARTUP" | "PERIODIC"): Promise<void> => {
    if (cancelled || checking || isOperationInProgress || getStagedNativeUpdateMetadata()) return;
    checking = true;
    try {
      const [runtimeStatus, backendStatus] = await Promise.all([
        getDesktopUpdaterRuntimeStatus(),
        getDesktopAutoUpdateStatus(apiOptions),
      ]);
      if (cancelled) return;

      schedulePeriodicCheck(backendStatus.periodicCheckIntervalSeconds);
      if (reason === "STARTUP" && !backendStatus.checkOnStartup) return;

      const nativeUpdaterReady = runtimeStatus.updaterEngine === "TAURI_V2_SIGNED_UPDATER"
        && Boolean(runtimeStatus.manifestEndpoint.trim())
        && runtimeStatus.signingKeyConfigured;
      const backendUpdaterReady = Boolean(backendStatus.manifestEndpoint.trim())
        && backendStatus.signingPublicKeyConfigured
        && !backendStatus.independentCyclesPolicy.desktopCycle.includes("DISABLED");
      if (!nativeUpdaterReady || !backendUpdaterReady) return;

      const postponedUntil = backendStatus.postponedUntil ? Date.parse(backendStatus.postponedUntil) : Number.NaN;
      if (Number.isFinite(postponedUntil) && postponedUntil > Date.now()) return;

      const update = await checkNativeUpdate({
        headers: { "X-Kovian-Update-Channel": backendStatus.channel },
      });
      if (cancelled || !update.hasUpdate || !update.metadata) return;

      const staged = await downloadNativeUpdate();
      if (cancelled) return;
      if (!staged.success) {
        console.warn("[desktopUpdater] Automatic update download failed; the user can retry from Desktop & Atualizações:", staged.error);
        return;
      }
      console.info(`[desktopUpdater] Update v${staged.targetVersion ?? update.metadata.version} staged; explicit installation approval is still required.`);
    } catch (err) {
      if (!cancelled) console.warn("[desktopUpdater] Automatic update check failed; the next scheduled cycle will retry:", err);
    } finally {
      checking = false;
    }
  };

  schedulePeriodicCheck(defaultIntervalSeconds);
  void checkAndStage("STARTUP");

  return () => {
    cancelled = true;
    if (intervalId !== null) {
      window.clearInterval(intervalId);
      intervalId = null;
    }
  };
}
