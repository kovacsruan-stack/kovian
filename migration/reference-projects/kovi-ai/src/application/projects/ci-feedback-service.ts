import type { SupabaseClient } from "@supabase/supabase-js";
import { AuthorizationError, ValidationError } from "../../core/errors.js";
import type { KoviContext } from "../../core/types.js";

export type CIFeedbackState="RECEIVED"|"ANALYZING"|"ACTIONABLE"|"IGNORED"|"RESOLVED";

export class CIFeedbackService{
  constructor(private readonly db:SupabaseClient){}
  private async member(c:KoviContext){
    const{data,error}=await this.db.schema("kovi").from("workspace_members").select("role").eq("workspace_id",c.workspaceId).eq("user_id",c.userId);
    if(error)throw new Error("Unable to load CI permissions: "+error.message);
    if(!(data??[]).length)throw new AuthorizationError("Workspace membership required.");
  }
  async record(c:KoviContext,input:{projectId:string;commitSha:string;provider:string;checkName:string;status:"SUCCESS"|"FAILURE"|"CANCELLED"|"PENDING";summary?:string;details?:Record<string,unknown>}){
    await this.member(c);
    if(!input.commitSha.trim()||!input.checkName.trim())throw new ValidationError("CI commit SHA and check name are required.");
    const state=input.status==="FAILURE"?"ACTIONABLE":input.status==="SUCCESS"?"RESOLVED":"RECEIVED";
    const{data,error}=await this.db.schema("kovi").from("project_ci_feedback").upsert({
      project_id:input.projectId,workspace_id:c.workspaceId,commit_sha:input.commitSha,provider:input.provider,check_name:input.checkName,
      status:input.status,state,summary:input.summary??null,details:input.details??{},updated_at:new Date().toISOString()
    },{onConflict:"project_id,commit_sha,provider,check_name"}).select("*").single();
    if(error)throw new Error("Unable to persist CI feedback: "+error.message);
    return data;
  }
  async list(c:KoviContext,projectId:string){
    await this.member(c);
    const{data,error}=await this.db.schema("kovi").from("project_ci_feedback").select("*").eq("project_id",projectId).eq("workspace_id",c.workspaceId).order("created_at",{ascending:false}).limit(100);
    if(error)throw new Error("Unable to list CI feedback: "+error.message);
    return data??[];
  }
}
