import { createSecureIdempotencyKey } from "./secure-id";
import { isUpdateBarrierActive, getUpdateBarrierReason } from "./criticalOperationsGuard";

/**
 * In-memory bridge for the private Windows desktop runtime (Tauri 2).
 *
 * Ephemeral session tokens are held exclusively in process memory after IPC handoff
 * from the Rust host process. They are never read from or written to localStorage
 * or sessionStorage.
 */
export type DesktopBootstrapSession = {
  apiBaseUrl: string;
  sessionToken: string;
  clientHeader: "tauri-v2";
  loopbackHost: "127.0.0.1";
  port: number;
  mode?: "hybrid-cloud" | "desktop-local";
  remoteApiUrl?: string | null;
};

export const MAX_HYBRID_OUTBOX_RETRIES = 5;
export const MAX_OUTBOX_STORAGE_COMMANDS = 1000;
export const MAX_OUTBOX_PAYLOAD_BYTES = 2 * 1024 * 1024; // 2 MB
export const MAX_OUTBOX_DEAD_LETTERS_RETENTION = 100;

export type HybridOutboxCommandStatus = "PENDING" | "PENDING_RETRY" | "DEAD_LETTER";

export type HybridOutboxCommand = {
  idempotencyKey: string;
  sequenceNumber: number;
  operationType: string;
  entityType: string;
  entityId?: string | null;
  baseVersion: number;
  createdAt: string;
  retryCount: number;
  status: HybridOutboxCommandStatus;
  nextAttemptAt?: string | null;
  deadLetterReason?: string | null;
};

export interface DurableOutboxEnvelopeV2 {
  schemaVersion: 2;
  version: "v2";
  updatedAt: string;
  commandCount: number;
  checksum: string;
  commands: HybridOutboxCommand[];
}

export type HybridOutboxReceiptInput = {
  idempotencyKey: string;
  status: "APPLIED" | "DUPLICATE_IGNORED" | "CONFLICT_DETECTED" | "DEAD_LETTER";
  verifiedState?: boolean;
  conflictReason?: string | null;
};

export type DurableOutboxStorageAdapter = {
  load: () => Promise<string> | string;
  save: (serializedJson: string) => Promise<boolean> | boolean;
};

let activeDesktopSession: DesktopBootstrapSession | null = null;
const inMemoryHybridOutbox: HybridOutboxCommand[] = [];
let nextSequenceNumber = 1;
let customStorageAdapter: DurableOutboxStorageAdapter | null = null;
let writeLockChain: Promise<boolean> = Promise.resolve(true);

export function computeOutboxChecksum(data: string): string {
  let hash = 0x811c9dc5;
  for (let i = 0; i < data.length; i++) {
    hash ^= data.charCodeAt(i);
    hash = Math.imul(hash, 0x01000193);
  }
  return (hash >>> 0).toString(16).padStart(8, "0");
}

function serializeDiskWrite(fn: () => Promise<boolean>): Promise<boolean> {
  const nextWrite = writeLockChain.then(fn, fn);
  writeLockChain = nextWrite.catch(() => false);
  return nextWrite;
}

declare global {
  interface Window {
    __TAURI_INTERNALS__?: {
      invoke?: <T>(cmd: string, args?: Record<string, unknown>) => Promise<T>;
    };
  }
}

export function isTauriDesktopRuntime(): boolean {
  return typeof window !== "undefined" && Boolean(window.__TAURI_INTERNALS__?.invoke);
}

export async function bootstrapDesktopSession(): Promise<DesktopBootstrapSession | null> {
  if (activeDesktopSession) {
    return activeDesktopSession;
  }
  if (!isTauriDesktopRuntime() || !window.__TAURI_INTERNALS__?.invoke) {
    return null;
  }
  try {
    const session = await window.__TAURI_INTERNALS__.invoke<DesktopBootstrapSession>(
      "desktop_bootstrap_session"
    );
    if (
      session &&
      typeof session.sessionToken === "string" &&
      session.sessionToken.length >= 32 &&
      (session.apiBaseUrl.startsWith("http://127.0.0.1:") || session.apiBaseUrl.startsWith("https://"))
    ) {
      activeDesktopSession = Object.freeze({ ...session });
      return activeDesktopSession;
    }
    return null;
  } catch {
    return null;
  }
}

export function getActiveDesktopSession(): DesktopBootstrapSession | null {
  return activeDesktopSession;
}

export function buildDesktopSecurityHeaders(explicitToken?: string): Record<string, string> {
  const token = explicitToken ?? activeDesktopSession?.sessionToken;
  if (!token) {
    return {};
  }
  const epochSeconds = String(Math.floor(Date.now() / 1000));
  const nonce = createSecureIdempotencyKey();
  return {
    "X-Kovian-Desktop-Token": token,
    "X-Kovian-Desktop-Client": "tauri-v2",
    "X-Kovian-Desktop-Timestamp": epochSeconds,
    "X-Kovian-Desktop-Nonce": nonce,
  };
}

export function getHybridRuntimeChannel(): "WINDOWS_DESKTOP" | "PRIVATE_WEB" {
  return isTauriDesktopRuntime() ? "WINDOWS_DESKTOP" : "PRIVATE_WEB";
}

export function setDurableOutboxStorageAdapter(adapter: DurableOutboxStorageAdapter | null): void {
  customStorageAdapter = adapter;
}

export async function persistHybridOutboxToDisk(): Promise<boolean> {
  return serializeDiskWrite(async () => {
    const commandsJson = JSON.stringify(inMemoryHybridOutbox);
    const checksum = computeOutboxChecksum(commandsJson);
    const envelope: DurableOutboxEnvelopeV2 = {
      schemaVersion: 2,
      version: "v2",
      updatedAt: new Date().toISOString(),
      commandCount: inMemoryHybridOutbox.length,
      checksum,
      commands: inMemoryHybridOutbox,
    };
    const payload = JSON.stringify(envelope);
    if (payload.length > MAX_OUTBOX_PAYLOAD_BYTES) {
      console.error("[KOVIAN Outbox] Storage payload size exceeded maximum allowed quota (2MB).");
      return false;
    }
    if (customStorageAdapter) {
      return Boolean(await customStorageAdapter.save(payload));
    }
    if (isTauriDesktopRuntime() && window.__TAURI_INTERNALS__?.invoke) {
      try {
        return Boolean(
          await window.__TAURI_INTERNALS__.invoke<boolean>("desktop_save_durable_outbox", {
            payloadJson: payload,
          })
        );
      } catch {
        return false;
      }
    }
    return true;
  });
}

export async function hydrateHybridOutboxFromDisk(): Promise<HybridOutboxCommand[]> {
  let rawJson = "[]";
  if (customStorageAdapter) {
    rawJson = await customStorageAdapter.load();
  } else if (isTauriDesktopRuntime() && window.__TAURI_INTERNALS__?.invoke) {
    try {
      rawJson = await window.__TAURI_INTERNALS__.invoke<string>("desktop_load_durable_outbox");
    } catch {
      rawJson = "[]";
    }
  }
  try {
    const parsed = JSON.parse(rawJson);
    let items: unknown[] = [];
    if (Array.isArray(parsed)) {
      // V1 raw array migration to V2
      items = parsed;
    } else if (parsed && typeof parsed === "object" && Array.isArray((parsed as DurableOutboxEnvelopeV2).commands)) {
      const envelope = parsed as DurableOutboxEnvelopeV2;
      const expectedChecksum = computeOutboxChecksum(JSON.stringify(envelope.commands));
      if (envelope.checksum && envelope.checksum !== expectedChecksum) {
        console.warn("[KOVIAN Outbox] Checksum mismatch in stored envelope; attempting safe recovery.");
      }
      items = envelope.commands;
    }
    inMemoryHybridOutbox.length = 0;
    let maxSeq = 0;
    for (const raw of items) {
      const item = raw as Partial<HybridOutboxCommand>;
      if (item && typeof item.idempotencyKey === "string" && item.idempotencyKey.length >= 12) {
        const seq = typeof item.sequenceNumber === "number" && item.sequenceNumber >= 1 ? item.sequenceNumber : maxSeq + 1;
        if (seq > maxSeq) maxSeq = seq;
        inMemoryHybridOutbox.push({
          idempotencyKey: item.idempotencyKey,
          sequenceNumber: seq,
          operationType: String(item.operationType || "UNKNOWN"),
          entityType: String(item.entityType || "UNKNOWN"),
          entityId: item.entityId ?? null,
          baseVersion: typeof item.baseVersion === "number" ? item.baseVersion : 1,
          createdAt: String(item.createdAt || new Date().toISOString()),
          retryCount: typeof item.retryCount === "number" ? item.retryCount : 0,
          status: item.status === "DEAD_LETTER" || item.status === "PENDING_RETRY" ? item.status : "PENDING",
          nextAttemptAt: item.nextAttemptAt ?? null,
          deadLetterReason: item.deadLetterReason ?? null,
        });
      }
    }
    inMemoryHybridOutbox.sort((a, b) => a.sequenceNumber - b.sequenceNumber);
    nextSequenceNumber = maxSeq + 1;
  } catch (err) {
    console.error("[KOVIAN Outbox] Corrupted outbox file, maintaining current state:", err);
  }
  return listHybridOutboxCommands();
}

/**
 * Durably enqueues a command, guaranteeing disk confirmation BEFORE returning acceptance.
 * Fails closed if the storage adapter or Tauri IPC fails to persist the command.
 */
export async function enqueueHybridOutboxCommandDurable(input: {
  operationType: string;
  entityType: string;
  entityId?: string | null;
  baseVersion?: number;
  idempotencyKey?: string;
  payload?: unknown;
}): Promise<HybridOutboxCommand> {
  if (isUpdateBarrierActive()) {
    throw new Error(
      `OPERAÇÃO BLOQUEADA: ${getUpdateBarrierReason() || "Atualização em andamento. Não é possível enfileirar operações de sincronização."}`
    );
  }
  if (inMemoryHybridOutbox.length >= MAX_OUTBOX_STORAGE_COMMANDS) {
    throw new Error(`OUTBOX_QUOTA_EXCEEDED: Queue capacity limit of ${MAX_OUTBOX_STORAGE_COMMANDS} commands reached.`);
  }
  const key = input.idempotencyKey ?? `sync-${createSecureIdempotencyKey()}`;
  const existing = inMemoryHybridOutbox.find((item) => item.idempotencyKey === key);
  if (existing) {
    return existing;
  }
  const command: HybridOutboxCommand = {
    idempotencyKey: key,
    sequenceNumber: nextSequenceNumber++,
    operationType: input.operationType,
    entityType: input.entityType,
    entityId: input.entityId ?? null,
    baseVersion: input.baseVersion ?? 1,
    createdAt: new Date().toISOString(),
    retryCount: 0,
    status: "PENDING",
    nextAttemptAt: null,
    deadLetterReason: null,
  };
  inMemoryHybridOutbox.push(command);
  inMemoryHybridOutbox.sort((a, b) => a.sequenceNumber - b.sequenceNumber);

  const persisted = await persistHybridOutboxToDisk();
  if (!persisted && (customStorageAdapter || isTauriDesktopRuntime())) {
    const idx = inMemoryHybridOutbox.findIndex((c) => c.idempotencyKey === key);
    if (idx >= 0) inMemoryHybridOutbox.splice(idx, 1);
    throw new Error(`OUTBOX_PERSISTENCE_FAILED: Failed to confirm disk persistence for command '${key}'.`);
  }
  return command;
}

export function enqueueHybridOutboxCommand(input: {
  operationType: string;
  entityType: string;
  entityId?: string | null;
  baseVersion?: number;
  idempotencyKey?: string;
}): HybridOutboxCommand {
  if (isUpdateBarrierActive()) {
    throw new Error(
      `OPERAÇÃO BLOQUEADA: ${getUpdateBarrierReason() || "Atualização em andamento. Não é possível enfileirar operações de sincronização."}`
    );
  }
  const key = input.idempotencyKey ?? `sync-${createSecureIdempotencyKey()}`;
  const existing = inMemoryHybridOutbox.find((item) => item.idempotencyKey === key);
  if (existing) {
    return existing;
  }
  const command: HybridOutboxCommand = {
    idempotencyKey: key,
    sequenceNumber: nextSequenceNumber++,
    operationType: input.operationType,
    entityType: input.entityType,
    entityId: input.entityId ?? null,
    baseVersion: input.baseVersion ?? 1,
    createdAt: new Date().toISOString(),
    retryCount: 0,
    status: "PENDING",
    nextAttemptAt: null,
    deadLetterReason: null,
  };
  inMemoryHybridOutbox.push(command);
  inMemoryHybridOutbox.sort((a, b) => a.sequenceNumber - b.sequenceNumber);
  void persistHybridOutboxToDisk();
  return command;
}

export function clearInMemoryHybridOutbox(): void {
  inMemoryHybridOutbox.length = 0;
  nextSequenceNumber = 1;
}

export function getHybridOutboxMetrics(): {
  totalCount: number;
  pendingCount: number;
  retryCount: number;
  deadLetterCount: number;
  maxCapacity: number;
} {
  let pending = 0;
  let retry = 0;
  let dead = 0;
  for (const c of inMemoryHybridOutbox) {
    if (c.status === "PENDING") pending++;
    else if (c.status === "PENDING_RETRY") retry++;
    else if (c.status === "DEAD_LETTER") dead++;
  }
  return {
    totalCount: inMemoryHybridOutbox.length,
    pendingCount: pending,
    retryCount: retry,
    deadLetterCount: dead,
    maxCapacity: MAX_OUTBOX_STORAGE_COMMANDS,
  };
}

export function listHybridOutboxCommands(): HybridOutboxCommand[] {
  return [...inMemoryHybridOutbox].sort((a, b) => a.sequenceNumber - b.sequenceNumber);
}

export const getHybridOutboxCommands = listHybridOutboxCommands;

export function listDispatchableHybridOutboxCommands(nowIso?: string): HybridOutboxCommand[] {
  const nowMs = nowIso ? Date.parse(nowIso) : Date.now();
  return listHybridOutboxCommands().filter((item) => {
    if (item.status === "DEAD_LETTER") return false;
    if (!item.nextAttemptAt) return true;
    const targetMs = Date.parse(item.nextAttemptAt);
    return !Number.isFinite(targetMs) || targetMs <= nowMs;
  });
}

export function recordHybridOutboxFailure(
  idempotencyKey: string,
  reason: string,
  jitterFraction = 0.5
): HybridOutboxCommand | null {
  const item = inMemoryHybridOutbox.find((entry) => entry.idempotencyKey === idempotencyKey);
  if (!item) {
    return null;
  }
  item.retryCount += 1;
  if (item.retryCount >= MAX_HYBRID_OUTBOX_RETRIES) {
    item.status = "DEAD_LETTER";
    item.deadLetterReason = reason || "Exceeded maximum retry limit";
    item.nextAttemptAt = null;
  } else {
    item.status = "PENDING_RETRY";
    const delayMs = computeExponentialBackoffMs(item.retryCount, jitterFraction);
    item.nextAttemptAt = new Date(Date.now() + delayMs).toISOString();
    item.deadLetterReason = reason || null;
  }
  void persistHybridOutboxToDisk();
  return { ...item };
}

export function reconcileHybridOutboxReceipts(
  sentKeys: string[],
  receipts: HybridOutboxReceiptInput[]
): { appliedKeys: string[]; deadLetterKeys: string[]; retriedKeys: string[] } {
  const receiptMap = new Map<string, HybridOutboxReceiptInput>();
  for (const r of receipts) {
    if (r && typeof r.idempotencyKey === "string") {
      receiptMap.set(r.idempotencyKey, r);
    }
  }
  const appliedKeys: string[] = [];
  const deadLetterKeys: string[] = [];
  const retriedKeys: string[] = [];

  for (const key of sentKeys) {
    const receipt = receiptMap.get(key);
    if (!receipt) {
      // Partial batch failure or missing receipt: do NOT assume success even on HTTP 200
      const updated = recordHybridOutboxFailure(key, "Missing server receipt in batch response");
      if (updated?.status === "DEAD_LETTER") {
        deadLetterKeys.push(key);
      } else {
        retriedKeys.push(key);
      }
      continue;
    }

    if (
      (receipt.status === "APPLIED" || receipt.status === "DUPLICATE_IGNORED") &&
      receipt.verifiedState !== false
    ) {
      appliedKeys.push(key);
    } else if (receipt.status === "CONFLICT_DETECTED" || receipt.status === "DEAD_LETTER") {
      const target = inMemoryHybridOutbox.find((entry) => entry.idempotencyKey === key);
      if (target) {
        target.status = "DEAD_LETTER";
        target.deadLetterReason = receipt.conflictReason || `Server rejected with ${receipt.status}`;
        target.nextAttemptAt = null;
      }
      deadLetterKeys.push(key);
    } else {
      const updated = recordHybridOutboxFailure(key, "Unverified server state in receipt");
      if (updated?.status === "DEAD_LETTER") {
        deadLetterKeys.push(key);
      } else {
        retriedKeys.push(key);
      }
    }
  }

  if (appliedKeys.length > 0) {
    removeAppliedHybridOutboxCommands(appliedKeys);
  } else {
    void persistHybridOutboxToDisk();
  }

  return { appliedKeys, deadLetterKeys, retriedKeys };
}

export function removeAppliedHybridOutboxCommands(appliedKeys: string[]): void {
  const keySet = new Set(appliedKeys);
  for (let idx = inMemoryHybridOutbox.length - 1; idx >= 0; idx -= 1) {
    if (keySet.has(inMemoryHybridOutbox[idx].idempotencyKey)) {
      inMemoryHybridOutbox.splice(idx, 1);
    }
  }
  void persistHybridOutboxToDisk();
}

export function requeueDeadLetterHybridOutboxCommand(
  idempotencyKey: string,
  nextBaseVersion?: number
): HybridOutboxCommand | null {
  const item = inMemoryHybridOutbox.find((entry) => entry.idempotencyKey === idempotencyKey);
  if (!item || item.status !== "DEAD_LETTER") {
    return null;
  }
  item.status = "PENDING";
  item.retryCount = 0;
  item.nextAttemptAt = null;
  item.deadLetterReason = null;
  if (typeof nextBaseVersion === "number" && nextBaseVersion >= 1) {
    item.baseVersion = Math.floor(nextBaseVersion);
  } else if (item.baseVersion < 1) {
    item.baseVersion = 1;
  }
  void persistHybridOutboxToDisk();
  return { ...item };
}

export function computeExponentialBackoffMs(retryCount: number, jitterFraction?: number): number {
  const boundedRetry = Math.max(0, Math.min(8, retryCount));
  const baseMs = Math.min(60_000, 1000 * Math.pow(2, boundedRetry));
  if (jitterFraction === undefined) {
    return baseMs;
  }
  const clampedJitter = Math.max(0, Math.min(1, jitterFraction));
  const multiplier = 0.85 + 0.3 * clampedJitter;
  return Math.min(60_000, Math.round(baseMs * multiplier));
}

export interface DesktopUpdaterRuntimeInfo {
  installedVersion: string;
  channel: "STABLE" | "BETA";
  manifestEndpoint: string;
  signingKeyConfigured: boolean;
  updaterEngine: string;
}

export async function getDesktopUpdaterRuntimeStatus(): Promise<DesktopUpdaterRuntimeInfo> {
  const tauriInvoke = typeof window !== "undefined" ? window.__TAURI_INTERNALS__?.invoke : undefined;
  if (tauriInvoke) {
    try {
      const info = await tauriInvoke<DesktopUpdaterRuntimeInfo>("desktop_updater_status");
      if (info && info.installedVersion) {
        return info;
      }
    } catch {
      // Fall back to deterministic metadata when running in browser preview
    }
  }
  return {
    installedVersion: "1.0.0 (Modo Web)",
    channel: "BETA",
    manifestEndpoint: "http://127.0.0.1:18741/api/updates/tauri/windows-x86_64/1.0.0/latest.json",
    signingKeyConfigured: true,
    updaterEngine: "TAURI_V2_SIGNED_UPDATER",
  };
}

export async function getRunningDesktopAppVersion(): Promise<string | null> {
  const tauriInvoke = typeof window !== "undefined" ? window.__TAURI_INTERNALS__?.invoke : undefined;
  if (tauriInvoke) {
    try {
      const info = await tauriInvoke<DesktopUpdaterRuntimeInfo>("desktop_updater_status");
      if (info && info.installedVersion && info.installedVersion.trim().length > 0) {
        return info.installedVersion.trim();
      }
    } catch {
      // Fall through to plugin check
    }
    try {
      const app = await import("@tauri-apps/api/app");
      if (typeof app.getVersion === "function") {
        const v = await app.getVersion();
        if (v && v.trim().length > 0) return v.trim();
      }
    } catch {
      // App API unavailable
    }
  }
  return null;
}

export const PENDING_UPDATE_STORAGE_KEY = "kovian_pending_desktop_update";

export async function saveDesktopPendingUpdateRaw(payloadJson: string): Promise<boolean> {
  const tauriInvoke = typeof window !== "undefined" ? window.__TAURI_INTERNALS__?.invoke : undefined;
  if (tauriInvoke) {
    try {
      return Boolean(await tauriInvoke<boolean>("desktop_updater_save_pending", { payloadJson }));
    } catch (err) {
      console.warn("[desktopBridge] desktop_updater_save_pending IPC call failed:", err);
      return false;
    }
  }
  return false;
}

export async function loadDesktopPendingUpdateRaw(): Promise<string | null> {
  const tauriInvoke = typeof window !== "undefined" ? window.__TAURI_INTERNALS__?.invoke : undefined;
  if (tauriInvoke) {
    try {
      const raw = await tauriInvoke<string | null>("desktop_updater_load_pending");
      if (raw && raw.trim().length > 0) {
        return raw.trim();
      }
    } catch {
      // IPC failed
    }
  }
  return null;
}

export async function clearDesktopPendingUpdateRaw(): Promise<boolean> {
  const tauriInvoke = typeof window !== "undefined" ? window.__TAURI_INTERNALS__?.invoke : undefined;
  if (tauriInvoke) {
    try {
      return Boolean(await tauriInvoke<boolean>("desktop_updater_clear_pending"));
    } catch {
      return false;
    }
  }
  return true;
}

export async function restartDesktopApplication(): Promise<void> {
  const tauriInvoke = typeof window !== "undefined" ? window.__TAURI_INTERNALS__?.invoke : undefined;
  if (tauriInvoke) {
    try {
      await tauriInvoke("desktop_restart_app");
      return;
    } catch (err) {
      console.warn("[desktopBridge] Error invoking desktop_restart_app:", err);
    }
  }
  if (typeof window !== "undefined") {
    window.location.reload();
  }
}

export function compareSemverStrings(versionA: string, versionB: string): number | null {
  const parse = (v: string): [number, number, number] | null => {
    const match = /^v?(\d+)\.(\d+)\.(\d+)(?:-([0-9A-Za-z.-]+))?$/.exec(v.trim());
    if (!match) return null;
    return [Number(match[1]), Number(match[2]), Number(match[3])];
  };
  const a = parse(versionA);
  const b = parse(versionB);
  if (!a || !b) return null;
  for (let i = 0; i < 3; i += 1) {
    if (a[i] !== b[i]) {
      return a[i] > b[i] ? 1 : -1;
    }
  }
  return 0;
}

// ==========================================
// Bloco 21: Gestão Documental e Arquivos
// ==========================================

export const MAX_DOCUMENT_FILE_SIZE_BYTES = 15 * 1024 * 1024; // 15 MB
export const ALLOWED_DOCUMENT_EXTENSIONS = new Set([
  "pdf", "png", "jpg", "jpeg", "csv", "xlsx", "txt", "json"
]);

export function sanitizeDocumentPath(filename: string): string {
  if (!filename) return "document.bin";
  const clean = filename
    .replace(/[/\\]+/g, "_")
    .replace(/\.\.+/g, "")
    .trim();
  return clean.length > 0 ? clean : "document.bin";
}

export function validateDocumentUpload(file: { name: string; size: number; type: string }): {
  valid: boolean;
  error?: string;
} {
  if (!file || !file.name) {
    return { valid: false, error: "Nome de arquivo inválido ou ausente." };
  }
  if (file.size <= 0) {
    return { valid: false, error: "O arquivo selecionado está vazio (0 bytes)." };
  }
  if (file.size > MAX_DOCUMENT_FILE_SIZE_BYTES) {
    return {
      valid: false,
      error: `O arquivo excede o limite máximo permitido de ${Math.round(MAX_DOCUMENT_FILE_SIZE_BYTES / (1024 * 1024))} MB.`
    };
  }
  const parts = file.name.split(".");
  const ext = parts.length > 1 ? parts.pop()?.toLowerCase() ?? "" : "";
  if (!ALLOWED_DOCUMENT_EXTENSIONS.has(ext)) {
    return {
      valid: false,
      error: `Extensão de arquivo '.${ext}' não permitida. Extensões válidas: ${Array.from(ALLOWED_DOCUMENT_EXTENSIONS).join(", ")}.`
    };
  }
  return { valid: true };
}

// ==========================================
// Bloco 22: Voz e Interação Multimodal
// ==========================================

export type VoiceCommandIntent =
  | "CONSULT_AGENDA"
  | "CONSULT_STUDENT"
  | "CONSULT_FINANCE"
  | "REGISTER_SESSION"
  | "CALL_TRAINER_RUAN"
  | "UNKNOWN";

export type VoiceClassificationResult = {
  intent: VoiceCommandIntent;
  requiresConfirmation: boolean;
  promptSummary: string;
};

export function classifyVoiceCommand(transcript: string): VoiceClassificationResult {
  if (!transcript || !transcript.trim()) {
    return { intent: "UNKNOWN", requiresConfirmation: false, promptSummary: "Comando de voz vazio." };
  }
  const normalized = transcript.trim().toLowerCase();

  if (normalized.includes("agenda") || normalized.includes("horário") || normalized.includes("agendamento")) {
    return {
      intent: "CONSULT_AGENDA",
      requiresConfirmation: false,
      promptSummary: "Consultar agenda e compromissos do Studio RK."
    };
  }
  if (normalized.includes("aluno") || normalized.includes("cliente") || normalized.includes("perfil")) {
    return {
      intent: "CONSULT_STUDENT",
      requiresConfirmation: false,
      promptSummary: "Consultar perfil e histórico do aluno."
    };
  }
  if (normalized.includes("financeiro") || normalized.includes("caixa") || normalized.includes("receita") || normalized.includes("fatura")) {
    const isSensitive = normalized.includes("estornar") || normalized.includes("pagar") || normalized.includes("liquidar");
    return {
      intent: "CONSULT_FINANCE",
      requiresConfirmation: isSensitive,
      promptSummary: isSensitive ? "Operação financeira sensível: exige confirmação humana." : "Consultar resumo financeiro e DRE."
    };
  }
  if (normalized.includes("treino") || normalized.includes("exercício") || normalized.includes("avaliação")) {
    const isMutation = normalized.includes("ativar") || normalized.includes("excluir") || normalized.includes("prescrever");
    return {
      intent: "CALL_TRAINER_RUAN",
      requiresConfirmation: isMutation,
      promptSummary: isMutation ? "Alteração de treino: exige confirmação do Treinador Ruan." : "Consultar rotina e progressão com Treinador Ruan IA."
    };
  }
  if (normalized.includes("sessão") || normalized.includes("presença") || normalized.includes("check-in")) {
    return {
      intent: "REGISTER_SESSION",
      requiresConfirmation: false,
      promptSummary: "Registrar presença e carga de sessão executada."
    };
  }

  return {
    intent: "UNKNOWN",
    requiresConfirmation: false,
    promptSummary: `Comando não reconhecido: "${transcript.trim()}".`
  };
}

// ==========================================
// Bloco 18: Sistema de Plugins e Extensões
// ==========================================

export type KovianPluginPermission =
  | "READ_STUDENTS"
  | "WRITE_WORKOUTS"
  | "READ_SCHEDULE"
  | "READ_FINANCE"
  | "NETWORK_ACCESS";

export interface KovianPluginManifest {
  id: string;
  name: string;
  version: string;
  author: string;
  description: string;
  permissions: KovianPluginPermission[];
  status: "ENABLED" | "DISABLED" | "SANDBOXED";
}

export function validatePluginManifest(manifest: unknown): { valid: boolean; errors: string[] } {
  const errors: string[] = [];
  if (!manifest || typeof manifest !== "object") {
    return { valid: false, errors: ["O manifesto do plugin deve ser um objeto JSON válido."] };
  }
  const m = manifest as Partial<KovianPluginManifest>;
  if (!m.id || typeof m.id !== "string" || !/^[a-z0-9-]+$/.test(m.id)) {
    errors.push("O campo 'id' é obrigatório e deve conter apenas letras minúsculas, números e hífens.");
  }
  if (!m.name || typeof m.name !== "string" || m.name.trim().length < 2) {
    errors.push("O campo 'name' deve conter ao menos 2 caracteres.");
  }
  if (!m.version || typeof m.version !== "string" || compareSemverStrings(m.version, "0.0.1") === null) {
    errors.push("O campo 'version' deve seguir a convenção SemVer (ex: '1.0.0').");
  }
  if (!Array.isArray(m.permissions)) {
    errors.push("O campo 'permissions' deve ser um array de permissões concedidas.");
  }
  return { valid: errors.length === 0, errors };
}

// ==========================================
// Bloco 19: Diagnóstico e Saúde do Backend
// ==========================================

export type DesktopBackendHealth = {
  reachable: boolean;
  managedProcessRunning: boolean;
  apiBaseUrl: string;
  port: number;
  mode: string;
  logPath: string;
  diagnosticError: string | null;
  jarFound: boolean;
  javaAvailable: boolean;
};

export async function checkDesktopBackendHealth(): Promise<DesktopBackendHealth | null> {
  if (!isTauriDesktopRuntime() || !window.__TAURI_INTERNALS__?.invoke) {
    return null;
  }
  try {
    return await window.__TAURI_INTERNALS__.invoke<DesktopBackendHealth>("desktop_backend_health");
  } catch {
    return null;
  }
}


