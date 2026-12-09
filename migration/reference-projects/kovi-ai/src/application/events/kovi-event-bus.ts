import {randomUUID} from "node:crypto";
import type {SupabaseClient} from "@supabase/supabase-js";
import type {KoviContext} from "../../core/types.js";
import type {KoviEvent} from "../../core/contracts/kovi-platform.js";

export type KoviEventHandler = (event: KoviEvent) => Promise<void>;

export class KoviEventBus {
  private readonly handlers = new Map<string, KoviEventHandler[]>();
  constructor(private readonly db: SupabaseClient) {}

  subscribe(type: string, handler: KoviEventHandler) {
    const current = this.handlers.get(type) ?? [];
    current.push(handler);
    this.handlers.set(type, current);
  }

  async publish<T>(context: KoviContext, type: string, payload: T, version = 1) {
    const event: KoviEvent<T> = {
      id: randomUUID(), type, version, occurredAt: new Date().toISOString(),
      workspaceId: context.workspaceId, actorId: context.userId,
      correlationId: context.requestId, payload
    };
    const {error}=await this.db.schema("kovi").from("events").insert({
      id:event.id,type:event.type,version:event.version,occurred_at:event.occurredAt,
      workspace_id:event.workspaceId,actor_id:event.actorId,correlation_id:event.correlationId,payload:event.payload
    });
    if(error) throw new Error("Unable to persist KOVI event: "+error.message);
    for(const handler of this.handlers.get(type) ?? []) await handler(event);
    return event;
  }
}
