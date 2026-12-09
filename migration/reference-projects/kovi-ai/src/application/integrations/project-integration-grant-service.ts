import type { SupabaseClient } from "@supabase/supabase-js";
import { AuthorizationError, ValidationError } from "../../core/errors.js";
import type { KoviContext } from "../../core/types.js";

export type IntegrationGrantScope="PROJECT"|"ENVIRONMENT";
export type IntegrationGrantStatus="PENDING"|"ACTIVE"|"SUSPENDED"|"REVOKED"|"EXPIRED";

export class ProjectIntegrationGrantService {
 constructor(private readonly db:SupabaseClient){}
 private async member(c:KoviContext,write=false){
  const {data,error}=await this.db.schema("kovi").from("workspace_members").select("role").eq("workspace_id",c.workspaceId).eq("user_id",c.userId);
  if(error)throw new Error("Unable to load integration grant permissions: "+error.message);
  const roles=(data??[]).map(x=>String(x.role));
  if(!roles.length)throw new AuthorizationError("Workspace membership required.");
  if(write&&!roles.some(r=>["owner","admin","manager"].includes(r)))throw new AuthorizationError("Integration grant management requires owner, admin or manager access.");
 }
 async list(c:KoviContext,projectId:string){await this.member(c);const {data,error}=await this.db.schema("kovi").from("project_integration_grants").select("*").eq("workspace_id",c.workspaceId).eq("project_id",projectId).order("created_at",{ascending:false});if(error)throw new Error("Unable to list project integration grants: "+error.message);return data??[];}
 async grant(c:KoviContext,input:{projectId:string;integrationId:string;scope?:IntegrationGrantScope;environmentName?:"DEVELOPMENT"|"PREVIEW"|"STAGING"|"PRODUCTION";capabilities?:string[];operations?:string[];approvalId?:string;expiresAt?:string}){
  await this.member(c,true);
  const {data:project,error:projectError}=await this.db.schema("kovi").from("projects").select("id").eq("id",input.projectId).eq("workspace_id",c.workspaceId).maybeSingle();
  if(projectError)throw new Error("Unable to validate project: "+projectError.message);if(!project)throw new ValidationError("Project not found.");
  const scope=input.scope??"PROJECT";if(scope==="ENVIRONMENT"&&!input.environmentName)throw new ValidationError("Environment scope requires environmentName.");
  const status=input.approvalId?"ACTIVE":"PENDING";
  const {data,error}=await this.db.schema("kovi").from("project_integration_grants").upsert({workspace_id:c.workspaceId,project_id:input.projectId,integration_id:input.integrationId.trim(),scope,environment_name:scope==="ENVIRONMENT"?input.environmentName:null,capabilities:input.capabilities??[],operations:input.operations??[],status,approval_id:input.approvalId??null,expires_at:input.expiresAt??null,created_by:c.userId,updated_at:new Date().toISOString()},{onConflict:"project_id,integration_id,scope,environment_name"}).select("*").single();
  if(error)throw new Error("Unable to persist project integration grant: "+error.message);return data;
 }
 async revoke(c:KoviContext,id:string){await this.member(c,true);const {data,error}=await this.db.schema("kovi").from("project_integration_grants").update({status:"REVOKED",updated_at:new Date().toISOString()}).eq("id",id).eq("workspace_id",c.workspaceId).select("*").maybeSingle();if(error)throw new Error("Unable to revoke integration grant: "+error.message);if(!data)throw new ValidationError("Integration grant not found.");return data;}
}