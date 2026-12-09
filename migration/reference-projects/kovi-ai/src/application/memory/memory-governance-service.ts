import type {MemoryItem} from "./memory-service.js";

export interface MemoryGovernanceResult {
  allowed: boolean;
  reason?: string;
  expiresAt?: string;
  consentRequired?: boolean;
}

const SENSITIVE_PATTERNS = [
  /(?:api[_ -]?key|access[_ -]?token|refresh[_ -]?token|password|secret|private[_ -]?key|bearer\s+[a-z0-9._-]+)/i,
  /(?:diagnos(?:is|e)|medication|prescription|medical|health condition|therapy session|clinical)/i,
  /(?:political party|vote for|voted for|election preference|political affiliation)/i,
  /(?:sexual orientation|sex life|sexual activity|pregnan(?:t|cy))/i,
  /(?:bank account|credit card|debit card|routing number|iban|pix key|financial account)/i
];

export class MemoryGovernanceService {
  evaluate(memory: Pick<MemoryItem, "type" | "key" | "content" | "importance">): MemoryGovernanceResult {
    const content = String(memory.content ?? "").trim();
    const key = String(memory.key ?? "").trim();
    if (!key || !content) return { allowed: false, reason: "empty" };
    if (SENSITIVE_PATTERNS.some(pattern => pattern.test(content) || pattern.test(key))) {
      return { allowed: false, reason: "sensitive_content" };
    }

    const importance = Math.min(Math.max(Number(memory.importance ?? 0.5), 0), 1);
    if (memory.type === "short_term") {
      const expiresAt = new Date(Date.now() + 24 * 60 * 60 * 1000).toISOString();
      return { allowed: true, expiresAt, consentRequired: false };
    }

    if (memory.type === "task") {
      const expiresAt = new Date(Date.now() + 7 * 24 * 60 * 60 * 1000).toISOString();
      return { allowed: true, expiresAt, consentRequired: importance < 0.4 };
    }

    return { allowed: true, consentRequired: importance < 0.25 };
  }
}
