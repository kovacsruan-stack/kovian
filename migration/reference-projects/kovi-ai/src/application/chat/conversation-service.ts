import type { SupabaseClient } from "@supabase/supabase-js";
import type { KoviContext, ModelMessage } from "../../core/types.js";

export class ConversationService {
  constructor(private readonly db: SupabaseClient) {}

  async ensureConversation(context: KoviContext): Promise<void> {
    const { data, error } = await this.db.schema("kovi").from("conversations").select("id").eq("id", context.conversationId).eq("workspace_id", context.workspaceId).eq("user_id", context.userId).maybeSingle();
    if (error) throw new Error(`Unable to load conversation: ${error.message}`);
    if (!data) {
      const { error: insertError } = await this.db.schema("kovi").from("conversations").insert({ id: context.conversationId, workspace_id: context.workspaceId, user_id: context.userId });
      if (insertError) throw new Error(`Unable to create conversation: ${insertError.message}`);
    }
  }

  async list(context: KoviContext, limit = 30) {
    const { data, error } = await this.db.schema("kovi").from("conversations").select("id,created_at,updated_at,messages(role,content,created_at)").eq("workspace_id", context.workspaceId).eq("user_id", context.userId).order("updated_at", { ascending: false }).limit(Math.min(Math.max(limit, 1), 100));
    if (error) throw new Error(`Unable to list conversations: ${error.message}`);
    return (data ?? []).map((conversation) => {
      const messages = Array.isArray(conversation.messages) ? conversation.messages : [];
      const firstUserMessage = messages.find((message) => message.role === "user" && typeof message.content === "string");
      const rawTitle = firstUserMessage?.content?.replace(/\\s+/g, " ").trim() ?? "";
      return {
        id: conversation.id,
        created_at: conversation.created_at,
        updated_at: conversation.updated_at,
        title: rawTitle ? (rawTitle.length > 72 ? `${rawTitle.slice(0, 69)}...` : rawTitle) : "Nova conversa",
      };
    });
  }

  async loadMessages(context: KoviContext, limit = 50): Promise<ModelMessage[]> {
    const { data, error } = await this.db.schema("kovi").from("messages").select("role,content").eq("conversation_id", context.conversationId).order("created_at", { ascending: false }).limit(Math.min(Math.max(limit, 1), 100));
    if (error) throw new Error(`Unable to load messages: ${error.message}`);
    return (data ?? []).reverse().filter(row => row.role === "system" || row.role === "user" || row.role === "assistant").map(row => ({ role: row.role as "system" | "user" | "assistant", content: row.content }));
  }

  async append(context: KoviContext, message: ModelMessage): Promise<string> {
    const { data, error } = await this.db.schema("kovi").from("messages").insert({ conversation_id: context.conversationId, role: message.role, content: message.content }).select("id").single();
    if (error) throw new Error(`Unable to persist message: ${error.message}`);
    return data.id as string;
  }
}
