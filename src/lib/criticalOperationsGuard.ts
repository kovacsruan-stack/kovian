/**
 * KOVIAN Critical Operations Guard
 *
 * Centralized operational safety mechanism to prevent application shutdown,
 * restart, or background update installations while sensitive business operations
 * or asynchronous synchronizations are actively in progress.
 *
 * Modules monitored:
 * - Hybrid Outbox (pending disk/cloud synchronizations)
 * - Financial Ledgers & Document settling
 * - Workout prescription & active session tracking
 * - Physical assessment measurements & evaluations
 * - MCP tool invocations in flight
 * - Operational database backup and restore operations
 */

import { useState, useEffect } from "react";
import { listHybridOutboxCommands, type HybridOutboxCommand } from "./desktopBridge";

export type CriticalModuleKind =
  | "SCHEDULE"
  | "WORKOUT"
  | "FINANCE"
  | "ASSESSMENT"
  | "NUTRITION"
  | "CRM"
  | "SYNC_OUTBOX"
  | "MCP"
  | "BACKUP";

export interface ActiveCriticalLease {
  id: string;
  module: CriticalModuleKind;
  description: string;
  startedAt: string;
}

export interface CriticalOperationsStatus {
  canProceedWithUpdate: boolean;
  isCriticalOperationActive: boolean;
  safetyStateKnown: boolean;
  activeOperations: ActiveCriticalLease[];
  pendingOutboxCount: number;
  blockReason?: string;
}

// In-memory active lease registry
const activeLeases = new Map<string, ActiveCriticalLease>();
const listeners = new Set<(status: CriticalOperationsStatus) => void>();
let activeUpdateBarrier: string | null = null;

export function isUpdateBarrierActive(): boolean {
  return activeUpdateBarrier !== null;
}

export function getUpdateBarrierReason(): string | null {
  return activeUpdateBarrier;
}

/**
 * Activates an exclusive update barrier that prevents any new critical operations
 * from starting while an update download or installation is in progress.
 * Atomically verifies that no critical operation is currently active before acquiring.
 */
export function acquireUpdateBarrier(reason?: string): () => void {
  const currentStatus = checkCriticalOperationsStatus();
  if (currentStatus.isCriticalOperationActive) {
    throw new Error(
      `BARREIRA DE ATUALIZAÇÃO BLOQUEADA: Operação crítica em andamento (${currentStatus.blockReason || "operações ativas"}). Finalize antes de atualizar.`
    );
  }

  activeUpdateBarrier =
    reason || "Atualização em andamento. Novas operações estão temporariamente suspensas.";
  notifyListeners();

  let released = false;
  return () => {
    if (!released) {
      released = true;
      activeUpdateBarrier = null;
      notifyListeners();
    }
  };
}

export function releaseUpdateBarrier(): void {
  activeUpdateBarrier = null;
  notifyListeners();
}

function notifyListeners() {
  const status = checkCriticalOperationsStatus();
  listeners.forEach((listener) => {
    try {
      listener(status);
    } catch (err) {
      console.warn("[CriticalOperationsGuard] Error in listener:", err);
    }
  });
}

/**
 * Acquires a critical operational lease.
 * Returns a release function that must be called when the sensitive operation finishes.
 * Throws if an update barrier is currently active.
 */
export function acquireCriticalOperationLease(
  module: CriticalModuleKind,
  description: string,
  customId?: string
): () => void {
  if (isUpdateBarrierActive()) {
    throw new Error(
      `OPERAÇÃO BLOQUEADA: ${getUpdateBarrierReason() || "Atualização em andamento. Novas operações estão temporariamente suspensas."}`
    );
  }

  const id = customId || `lease-${module}-${Date.now()}-${Math.random().toString(36).slice(2, 7)}`;
  const lease: ActiveCriticalLease = {
    id,
    module,
    description,
    startedAt: new Date().toISOString(),
  };

  activeLeases.set(id, lease);
  notifyListeners();

  let released = false;
  return () => {
    if (!released) {
      released = true;
      activeLeases.delete(id);
      notifyListeners();
    }
  };
}

/**
 * Safe helper to execute an asynchronous critical operation within a guaranteed lease.
 * Ensures lease is released even if the operation throws an error.
 */
export async function runWithCriticalLease<T>(
  module: CriticalModuleKind,
  description: string,
  fn: () => Promise<T>
): Promise<T> {
  const release = acquireCriticalOperationLease(module, description);
  try {
    return await fn();
  } finally {
    release();
  }
}

/**
 * Synchronously evaluates whether any critical operations or pending outbox synchronizations
 * are active across the application.
 */
export function checkCriticalOperationsStatus(): CriticalOperationsStatus {
  try {
    const activeList = Array.from(activeLeases.values());

    // Inspect real pending Hybrid Outbox commands
    const outboxCommands: HybridOutboxCommand[] = listHybridOutboxCommands();
    const pendingOutbox = outboxCommands.filter(
      (c: HybridOutboxCommand) => c.status === "PENDING" || c.status === "PENDING_RETRY"
    );

    const syntheticOutboxLeases: ActiveCriticalLease[] = pendingOutbox.map((c: HybridOutboxCommand) => ({
      id: `outbox-${c.idempotencyKey}`,
      module: "SYNC_OUTBOX" as CriticalModuleKind,
      description: `Sincronização Outbox pendente (${c.operationType} em ${c.entityType})`,
      startedAt: c.createdAt,
    }));

    const combined = [...activeList, ...syntheticOutboxLeases];
    const isCriticalOperationActive = combined.length > 0;

    let blockReason: string | undefined;
    if (isCriticalOperationActive) {
      const descriptions = combined.map((o) => o.description).join("; ");
      blockReason = `REINÍCIO BLOQUEADO: Operação crítica em andamento (${descriptions}). Finalize ou aguarde a sincronização antes de reiniciar.`;
    }

    return {
      canProceedWithUpdate: !isCriticalOperationActive,
      isCriticalOperationActive,
      safetyStateKnown: true,
      activeOperations: combined,
      pendingOutboxCount: pendingOutbox.length,
      blockReason,
    };
  } catch (err) {
    // Fail-closed policy: if state inspection fails, assume unsafe!
    return {
      canProceedWithUpdate: false,
      isCriticalOperationActive: true,
      safetyStateKnown: false,
      activeOperations: [],
      pendingOutboxCount: 0,
      blockReason: "ESTADO DE SEGURANÇA DESCONHECIDO: Falha na inspeção operacional. Atualização bloqueada preventivamente (fail-closed).",
    };
  }
}

/**
 * React hook to reactively subscribe to operational safety state changes.
 */
export function useCriticalOperations(): CriticalOperationsStatus {
  const [status, setStatus] = useState<CriticalOperationsStatus>(() =>
    checkCriticalOperationsStatus()
  );

  useEffect(() => {
    const handleUpdate = (next: CriticalOperationsStatus) => setStatus(next);
    listeners.add(handleUpdate);

    // Initial check
    setStatus(checkCriticalOperationsStatus());

    // Interval heartbeat to check outbox queue progression
    const interval = setInterval(() => {
      setStatus(checkCriticalOperationsStatus());
    }, 2000);

    return () => {
      listeners.delete(handleUpdate);
      clearInterval(interval);
    };
  }, []);

  return status;
}
