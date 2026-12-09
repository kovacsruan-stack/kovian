import type { SupabaseClient } from "@supabase/supabase-js";
import type { KoviContext } from "../../core/types.js";
import { AuthorizationError, ValidationError } from "../../core/errors.js";

export class AppManifestService{
 constructor(private readonly db:SupabaseClient){}
 private async member(c:KoviContext,write=false){
  const{data,error}=await this.db.schema("kovi").from("workspace_members").select("role").eq("workspace_id",c.workspaceId).eq("user_id",c.userId);
  if(error)throw new Error("Unable to load app permissions: "+error.message);
  const roles=(data??[]).map(x=>String(x.role));
  if(!roles.length)throw new AuthorizationError("Workspace membership required.");
  if(write&&!roles.some(r=>["owner","admin","manager"].includes(r)))throw new AuthorizationError("App manifest management requires owner, admin or manager access.");
 }
 async register(c:KoviContext,input:{appId:string;version:string;displayName:string;description?:string;capabilities?:unknown[];permissions?:unknown[];agentCapabilities?:unknown[];status?:"DRAFT"|"ACTIVE"|"SUSPENDED"|"REVOKED"}){
  await this.member(c,true);
  if(!input.appId.trim()||!input.version.trim()||!input.displayName.trim())throw new ValidationError("App id, version and display name are required.");
  const{data,error}=await this.db.schema("kovi").from("os_app_manifests").upsert({
   workspace_id:c.workspaceId,app_id:input.appId.trim(),version:input.version.trim(),display_name:input.displayName.trim(),description:input.description??"",
   capabilities:input.capabilities??[],permissions:input.permissions??[],agent_capabilities:input.agentCapabilities??[],status:input.status??"DRAFT",updated_at:new Date().toISOString()
  },{onConflict:"workspace_id,app_id,version"}).select("*").single();
  if(error)throw new Error("Unable to persist app manifest: "+error.message);
  return data;
 }
 async list(c:KoviContext){await this.member(c);const{data,error}=await this.db.schema("kovi").from("os_app_manifests").select("*").eq("workspace_id",c.workspaceId).order("app_id");if(error)throw new Error("Unable to list app manifests: "+error.message);return data??[];}
}
