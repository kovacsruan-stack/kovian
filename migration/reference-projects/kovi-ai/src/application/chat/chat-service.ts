import type { KoviContext, ModelMessage, ModelResponse } from "../../core/types.js";
import { KoviOrchestrator } from "../../core/orchestrator/kovi-orchestrator.js";
import { ConversationService } from "./conversation-service.js";
import { UsageService } from "../observability/usage-service.js";
import type { ContextRetrievalService } from "../context/context-retrieval-service.js";
import type { RateLimitService, TokenReservation } from "../limits/rate-limit-service.js";
import type { MemoryExtractionService } from "../memory/memory-extraction-service.js";

export class ChatService {
  constructor(private readonly conversations: ConversationService, private readonly orchestrator: KoviOrchestrator, private readonly usage: UsageService, private readonly retrieval: ContextRetrievalService | null = null, private readonly limits: RateLimitService | null = null, private readonly memoryExtraction: MemoryExtractionService | null = null) {}

  async listConversations(context: KoviContext, limit = 30) { return this.conversations.list(context, limit); }
  async loadConversation(context: KoviContext, limit = 100) { await this.conversations.ensureConversation(context); return this.conversations.loadMessages(context, limit); }

  async run(context: KoviContext, incoming: ModelMessage[], ephemeralSystemContext?: string, observer?: import("../../core/orchestrator/kovi-orchestrator.js").KoviOrchestrationObserver): Promise<ModelResponse> {
    const started = Date.now();
    if (this.limits) await this.limits.assertAllowed(context);
    await this.conversations.ensureConversation(context);
    for (const message of incoming) await this.conversations.append(context, message);
    const history = await this.conversations.loadMessages(context);
    const enriched = this.retrieval ? await this.retrieval.enrich(context, history) : history;
    const workingMessages: ModelMessage[] = ephemeralSystemContext ? [{ role: "system", content: ephemeralSystemContext }, ...enriched] : [...enriched];
    let reservation: TokenReservation | null = null;
    try {
      if (this.limits) reservation = await this.limits.reserveTokens(context);
      const response = await this.orchestrator.run(workingMessages, context, observer);
      if (this.limits && reservation) await this.limits.reconcileTokens(reservation, (response.inputTokens ?? 0) + (response.outputTokens ?? 0));
      if (response.content) await this.conversations.append(context, { role: "assistant", content: response.content });
      if (this.memoryExtraction && !response.confirmationRequired) {
        const assistantMessage: ModelMessage = { role: "assistant", content: response.content, toolCalls: response.toolCalls };
        void this.memoryExtraction.extract(context, [...history, assistantMessage]).catch(() => undefined);
      }
      await this.usage.record(context, response, Date.now() - started, { tool_count: response.toolCalls?.length ?? 0, confirmation_required: Boolean(response.confirmationRequired), retrieval_enabled: Boolean(this.retrieval), token_reservation: reservation?.reservedTokens ?? 0, ephemeral_context: Boolean(ephemeralSystemContext) }).catch(error => console.error(JSON.stringify({ service: "kovi-ai", event: "usage_record_failed", requestId: context.requestId, error: error instanceof Error ? error.message : String(error) })));
      return response;
    } catch (error) {
      if (reservation) await this.limits?.releaseTokens(reservation).catch(() => undefined);
      throw error;
    }
  }
}
