/**
 * KOVIAN Desktop Updater Engine - Pure State & Progress Helpers
 *
 * Core mathematical, event-processing, and state-transition logic for Tauri v2 updater.
 * Consumed by both browser/desktop TypeScript services and Node.js governance tests.
 */

export const ALLOWED_UPDATER_LIFECYCLES = Object.freeze([
  "IDLE",
  "CHECKING",
  "UP_TO_DATE",
  "UPDATE_AVAILABLE",
  "DOWNLOADING",
  "DOWNLOAD_COMPLETED",
  "INSTALLING",
  "RESTART_REQUIRED",
  "INSTALL_REQUESTED",
  "INSTALLED_SUCCESSFULLY",
  "INSTALLATION_NOT_CONFIRMED",
  "FAILED",
  "CANCELLED",
  "UPDATER_NOT_AVAILABLE",
]);

/**
 * Computes progressive download state from Tauri 2 DownloadEvents.
 * Handles known content length as well as indeterminate chunked streams.
 *
 * @param {{ downloadedBytes: number, totalBytes?: number, percentage?: number, indeterminate: boolean }} current
 * @param {{ event: 'Started' | 'Progress' | 'Finished', data?: { contentLength?: number, chunkLength?: number } }} event
 */
export function computeProgressFromEvent(current, event) {
  if (!event || typeof event.event !== "string") {
    return current;
  }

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
    const chunk = typeof event.data?.chunkLength === "number" ? Math.max(0, event.data.chunkLength) : 0;
    const downloaded = (current?.downloadedBytes || 0) + chunk;
    const total = current?.totalBytes;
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
    const total = current?.totalBytes;
    return {
      downloadedBytes: total ?? current?.downloadedBytes ?? 0,
      totalBytes: total,
      percentage: 100,
      indeterminate: false,
    };
  }

  return current;
}

/**
 * Formats byte counts into human-readable representation.
 *
 * @param {number} bytes
 * @returns {string}
 */
export function formatDownloadBytes(bytes) {
  if (typeof bytes !== "number" || isNaN(bytes) || bytes < 0) return "0 B";
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

/**
 * Validates the structure and integrity of a pending update record.
 *
 * @param {unknown} record
 * @returns {{ valid: boolean, error?: string }}
 */
export function validatePendingUpdateRecord(record) {
  if (!record || typeof record !== "object") {
    return { valid: false, error: "Registro de atualização pendente nulo ou inválido." };
  }
  const r = /** @type {Record<string, any>} */ (record);
  if (typeof r.targetVersion !== "string" || !r.targetVersion.trim()) {
    return { valid: false, error: "targetVersion ausente ou inválida." };
  }
  if (typeof r.previousVersion !== "string" || !r.previousVersion.trim()) {
    return { valid: false, error: "previousVersion ausente ou inválida." };
  }
  if (typeof r.idempotencyKey !== "string" || !r.idempotencyKey.trim()) {
    return { valid: false, error: "idempotencyKey ausente ou inválida." };
  }
  if (typeof r.requestedAt !== "string" || isNaN(Date.parse(r.requestedAt))) {
    return { valid: false, error: "requestedAt ausente ou data ISO inválida." };
  }
  return { valid: true };
}

/**
 * Evaluates whether a post-restart version matches the target version of a pending update intent.
 *
 * @param {string} currentInstalledVersion
 * @param {{ targetVersion: string, previousVersion: string, requestedAt: string } | null} pendingRecord
 * @returns {{
 *   confirmed: boolean,
 *   status: 'INSTALLED_SUCCESSFULLY' | 'INSTALLATION_NOT_CONFIRMED' | 'NONE_PENDING',
 *   targetVersion?: string,
 *   previousVersion?: string,
 *   currentVersion: string,
 *   error?: string
 * }}
 */
export function evaluatePostRestartConfirmation(currentInstalledVersion, pendingRecord) {
  if (!pendingRecord) {
    return {
      confirmed: false,
      status: "NONE_PENDING",
      currentVersion: currentInstalledVersion,
    };
  }

  const target = pendingRecord.targetVersion;
  const prev = pendingRecord.previousVersion;

  if (currentInstalledVersion === target) {
    return {
      confirmed: true,
      status: "INSTALLED_SUCCESSFULLY",
      targetVersion: target,
      previousVersion: prev,
      currentVersion: currentInstalledVersion,
    };
  }

  return {
    confirmed: false,
    status: "INSTALLATION_NOT_CONFIRMED",
    targetVersion: target,
    previousVersion: prev,
    currentVersion: currentInstalledVersion,
    error: `A versão em execução (v${currentInstalledVersion}) diverge da versão solicitada (v${target}) após reinicialização.`,
  };
}

/**
 * Evaluates whether operational conditions are safe for an updater restart.
 *
 * @param {Array<{ id: string, module: string, description: string }>} activeLeases
 * @param {number} pendingOutboxCount
 * @param {boolean} [inspectionFailed=false]
 * @returns {{
 *   canProceedWithUpdate: boolean,
 *   isCriticalOperationActive: boolean,
 *   safetyStateKnown: boolean,
 *   blockReason?: string
 * }}
 */
export function evaluateCriticalOperationsSafety(activeLeases = [], pendingOutboxCount = 0, inspectionFailed = false) {
  if (inspectionFailed) {
    return {
      canProceedWithUpdate: false,
      isCriticalOperationActive: true,
      safetyStateKnown: false,
      blockReason: "ESTADO DE SEGURANÇA DESCONHECIDO: Falha na inspeção operacional. Atualização bloqueada preventivamente (fail-closed).",
    };
  }

  const isCritical = (activeLeases && activeLeases.length > 0) || pendingOutboxCount > 0;
  let blockReason;
  if (isCritical) {
    const reasons = [];
    if (activeLeases && activeLeases.length > 0) {
      reasons.push(activeLeases.map((l) => l.description).join("; "));
    }
    if (pendingOutboxCount > 0) {
      reasons.push(`${pendingOutboxCount} comandos Outbox pendentes de sincronização`);
    }
    blockReason = `REINÍCIO BLOQUEADO: Operação crítica em andamento (${reasons.join(", ")}).`;
  }

  return {
    canProceedWithUpdate: !isCritical,
    isCriticalOperationActive: isCritical,
    safetyStateKnown: true,
    blockReason,
  };
}
