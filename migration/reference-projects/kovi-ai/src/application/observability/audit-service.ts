import type{SupabaseClient}from"@supabase/supabase-js";import type{KoviContext}from"../../core/types.js";
export type AuditAction="read"|"create"|"update"|"delete"|"execute"|"login"|"permission_change";
export class AuditService{
 constructor(private readonly db:SupabaseClient){}
 async log(c:KoviContext,input:{action:AuditAction;resourceType:string;resourceId?:string|null;success:boolean;metadata?:Record<string,unknown>}){const{error}=await this.db.schema("kovi").from("audit_logs").insert({workspace_id:c.workspaceId,user_id:c.userId,action:input.action,resource_type:input.resourceType,resource_id:input.resourceId??null,success:input.success,metadata:{request_id:c.requestId,conversation_id:c.conversationId,...input.metadata}});if(error)throw new Error("Unable to write audit log: "+error.message)}
 async list(c:KoviContext,limit=100){const{data,error}=await this.db.schema("kovi").from("audit_logs").select("id,action,resource_type,resource_id,success,metadata,created_at").eq("workspace_id",c.workspaceId).order("created_at",{ascending:false}).limit(Math.min(Math.max(limit,1),500));if(error)throw new Error("Unable to load audit logs: "+error.message);return data??[]}
}