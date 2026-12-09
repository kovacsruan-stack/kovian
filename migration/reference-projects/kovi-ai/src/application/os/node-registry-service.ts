import type { SupabaseClient } from "@supabase/supabase-js";
import type { KoviContext } from "../../core/types.js";
import { AuthorizationError, ValidationError } from "../../core/errors.js";

export class NodeRegistryService{
 constructor(private readonly db:SupabaseClient){}
 private async member(c:KoviContext,write=false){
  const{data,error}=await this.db.schema("kovi").from("workspace_members").select("role").eq("workspace_id",c.workspaceId).eq("user_id",c.userId);
  if(error)throw new Error("Unable to load node permissions: "+error.message);
  const roles=(data??[]).map(x=>String(x.role));
  if(!roles.length)throw new AuthorizationError("Workspace membership required.");
  if(write&&!roles.some(r=>["owner","admin","manager"].includes(r)))throw new AuthorizationError("Node management requires owner, admin or manager access.");
 }
 async register(c:KoviContext,input:{nodeKey:string;displayName:string;nodeType:"CLOUD"|"DESKTOP"|"LAPTOP"|"MOBILE"|"SERVER"|"VM"|"SANDBOX";capabilities?:unknown[];resourceCapacity?:Record<string,unknown>;allowedWorkloads?:unknown[]}){
  await this.member(c,true);
  if(!input.nodeKey.trim()||!input.displayName.trim())throw new ValidationError("Node key and display name are required.");
  const{data,error}=await this.db.schema("kovi").from("os_nodes").upsert({
   workspace_id:c.workspaceId,node_key:input.nodeKey.trim(),display_name:input.displayName.trim(),node_type:input.nodeType,status:"REGISTERED",
   capabilities:input.capabilities??[],resource_capacity:input.resourceCapacity??{},allowed_workloads:input.allowedWorkloads??[],metadata:{registeredBy:c.userId},updated_at:new Date().toISOString()
  },{onConflict:"workspace_id,node_key"}).select("*").single();
  if(error)throw new Error("Unable to register KOVIAN node: "+error.message);
  return data;
 }
 async heartbeat(c:KoviContext,nodeId:string,input?:{status?:"ONLINE"|"DEGRADED"|"OFFLINE";resourceCapacity?:Record<string,unknown>;capabilities?:unknown[]}){
  await this.member(c,true);
  const{data,error}=await this.db.schema("kovi").from("os_nodes").update({
   status:input?.status??"ONLINE",last_heartbeat_at:new Date().toISOString(),
   ...(input?.resourceCapacity?{resource_capacity:input.resourceCapacity}:{}),
   ...(input?.capabilities?{capabilities:input.capabilities}:{}),updated_at:new Date().toISOString()
  }).eq("id",nodeId).eq("workspace_id",c.workspaceId).select("*").maybeSingle();
  if(error)throw new Error("Unable to update KOVIAN node heartbeat: "+error.message);
  if(!data)throw new ValidationError("KOVIAN node not found.");
  return data;
 }
 async list(c:KoviContext){await this.member(c);const{data,error}=await this.db.schema("kovi").from("os_nodes").select("*").eq("workspace_id",c.workspaceId).order("created_at",{ascending:false});if(error)throw new Error("Unable to list KOVIAN nodes: "+error.message);return data??[];}
}
