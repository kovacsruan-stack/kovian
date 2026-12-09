import type {SupabaseClient} from "@supabase/supabase-js";
import type {KoviContext} from "../../core/types.js";
import {MemoryGovernanceService} from "./memory-governance-service.js";

export interface MemoryItem {
  type: "short_term" | "long_term" | "preference" | "fact" | "task";
  key: string;
  content: string;
  importance?: number;
  embedding?: number[];
  metadata?: Record<string, unknown>;
  expiresAt?: string;
  source?: string;
  confidence?: number;
  consentRequired?: boolean;
}

const ALLOWED = new Set<MemoryItem["type"]>(["short_term", "long_term", "preference", "fact", "task"]);
const clamp = (n: number, min = 0, max = 1) => Math.min(Math.max(n, min), max);

export class MemoryService {
  constructor(private readonly db: SupabaseClient, private readonly governance = new MemoryGovernanceService()) {}

  async save(context: KoviContext, memory: MemoryItem) {
    if (
      !ALLOWED.has(memory.type) ||
      memory.key.trim().length === 0 ||
      memory.key.length > 120 ||
      memory.content.trim().length === 0 ||
      memory.content.length > 5000
    ) {
      throw new Error("Invalid memory payload.");
    }

    const metadata = memory.metadata ?? {};
    if (JSON.stringify(metadata).length > 16000) throw new Error("Memory metadata exceeds 16 KB.");
    const governance = this.governance.evaluate(memory);
    if (!governance.allowed) throw new Error("Memory rejected by privacy governance: " + (governance.reason ?? "policy"));
    const source = (memory.source ?? "manual").slice(0, 120);
    const governanceExpiry = governance.expiresAt ? new Date(governance.expiresAt).getTime() : Number.POSITIVE_INFINITY;
    const requestedDate = memory.expiresAt ? new Date(memory.expiresAt) : null;
    if (requestedDate && Number.isNaN(requestedDate.getTime())) throw new Error("Invalid memory expiration timestamp.");
    const requestedExpiry = requestedDate ? requestedDate.getTime() : Number.POSITIVE_INFINITY;
    const effectiveExpiry = Math.min(governanceExpiry, requestedExpiry);
    const expiresAt = Number.isFinite(effectiveExpiry) ? new Date(effectiveExpiry).toISOString() : null;
    const confidence = clamp(Number.isFinite(memory.confidence ?? 0.5) ? Number(memory.confidence) : 0.5);
    const consentRequired = Boolean(memory.consentRequired);

    const { data, error } = await this.db.schema("kovi").from("memories").insert({
      workspace_id: context.workspaceId,
      user_id: context.userId,
      type: memory.type,
      key: memory.key.trim(),
      content: memory.content.trim(),
      importance: clamp(memory.importance ?? 0.5),
      embedding: memory.embedding ?? null,
      metadata,
      expires_at: expiresAt,
      source,
      confidence,
      consent_required: consentRequired || Boolean(governance.consentRequired),
      // Requiring consent must never implicitly grant consent.
      consent_granted_at: null
    }).select("id").single();

    if (error) throw new Error("Unable to save memory: " + error.message);
    return data.id as string;
  }

  async grantConsent(context: KoviContext, memoryId: string) {
    const { data, error } = await this.db.schema("kovi").from("memories")
      .update({ consent_granted_at: new Date().toISOString() })
      .eq("id", memoryId)
      .eq("workspace_id", context.workspaceId)
      .eq("user_id", context.userId)
      .eq("consent_required", true)
      .is("deleted_at", null)
      .is("consent_granted_at", null)
      .select("id,consent_granted_at")
      .maybeSingle();

    if (error) throw new Error("Unable to grant memory consent: " + error.message);
    if (!data) throw new Error("Memory not found, already consented, or not owned by the authenticated user.");
    return data;
  }

  async list(context: KoviContext, limit = 50) {
    const { data, error } = await this.db.schema("kovi").from("memories")
      .select("id,type,key,content,importance,metadata,source,confidence,consent_required,consent_granted_at,version,expires_at,created_at,updated_at")
      .eq("workspace_id", context.workspaceId)
      .or("user_id.eq." + context.userId + ",user_id.is.null")
      .is("deleted_at", null)
      .or("consent_required.eq.false,consent_granted_at.not.is.null")
      .or("expires_at.is.null,expires_at.gt." + new Date().toISOString())
      .order("importance", { ascending: false })
      .limit(Math.min(Math.max(limit, 1), 100));

    if (error) throw new Error("Unable to list memories: " + error.message);
    return data ?? [];
  }

  async semanticSearch(context: KoviContext, embedding: number[], threshold = 0.72, limit = 8) {
    const boundedThreshold = clamp(threshold);
    const boundedLimit = Math.min(Math.max(limit, 1), 20);
    const { data, error } = await this.db.schema("kovi").rpc("match_memories", {
      p_workspace_id: context.workspaceId,
      p_user_id: context.userId,
      p_query_embedding: embedding,
      p_match_threshold: boundedThreshold,
      p_match_count: boundedLimit
    });
    if (error) throw new Error("Memory search failed: " + error.message);
    return data ?? [];
  }

  async deleteOne(context: KoviContext, memoryId: string) {
    const { data, error } = await this.db.schema("kovi").from("memories")
      .update({ deleted_at: new Date().toISOString() })
      .eq("id", memoryId)
      .eq("workspace_id", context.workspaceId)
      .eq("user_id", context.userId)
      .is("deleted_at", null)
      .select("id")
      .maybeSingle();
    if (error) throw new Error("Unable to delete memory: " + error.message);
    if (!data) throw new Error("Memory not found or not owned by the authenticated user.");
    return { deleted: data.id as string };
  }

  async updateOne(context: KoviContext, memoryId: string, expectedVersion: number, patch: {key?: string; content?: string; importance?: number; expiresAt?: string | null; metadata?: Record<string, unknown>}) {
    if (!Number.isInteger(expectedVersion) || expectedVersion < 1) throw new Error("A valid memory version is required.");
    if (patch.key !== undefined && (patch.key.trim().length === 0 || patch.key.length > 120)) throw new Error("Invalid memory key.");
    if (patch.content !== undefined && (patch.content.trim().length === 0 || patch.content.length > 5000)) throw new Error("Invalid memory content.");
    if (patch.importance !== undefined && (!Number.isFinite(patch.importance) || patch.importance < 0 || patch.importance > 1)) throw new Error("Invalid memory importance.");

    const update: Record<string, unknown> = {};
    if (patch.key !== undefined) update.key = patch.key.trim();
    if (patch.content !== undefined) update.content = patch.content.trim();
    if (patch.importance !== undefined) update.importance = patch.importance;
    if (patch.expiresAt !== undefined) update.expires_at = patch.expiresAt;
    if (patch.metadata !== undefined) update.metadata = patch.metadata;
    if (!Object.keys(update).length) throw new Error("At least one memory field must be updated.");

    const { data, error } = await this.db.schema("kovi").from("memories")
      .update(update)
      .eq("id", memoryId)
      .eq("workspace_id", context.workspaceId)
      .eq("user_id", context.userId)
      .eq("version", expectedVersion)
      .is("deleted_at", null)
      .select("id,version,updated_at")
      .maybeSingle();

    if (error) throw new Error("Unable to update memory: " + error.message);
    if (!data) throw new Error("Memory not found, stale, or not owned by the authenticated user.");
    return data;
  }

  async forget(context: KoviContext) {
    const { data, error } = await this.db.schema("kovi").rpc("delete_user_memories", {
      p_workspace_id: context.workspaceId,
      p_user_id: context.userId
    });
    if (error) throw new Error("Unable to delete memories: " + error.message);
    return { deleted: Number(data ?? 0) };
  }
}
