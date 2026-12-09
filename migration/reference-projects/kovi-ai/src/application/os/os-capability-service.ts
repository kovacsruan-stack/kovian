import type { SupabaseClient } from "@supabase/supabase-js";
import type { KoviContext } from "../../core/types.js";
import { AuthorizationError } from "../../core/errors.js";

export class OsCapabilityService{
 constructor(private readonly db:SupabaseClient){}
 async discover(c:KoviContext,nodeId?:string){
  const{data:member,error:memberError}=await this.db.schema("kovi").from("workspace_members").select("role").eq("workspace_id",c.workspaceId).eq("user_id",c.userId);
  if(memberError)throw new Error("Unable to load capability permissions: "+memberError.message);
  if(!(member??[]).length)throw new AuthorizationError("Workspace membership required.");
  let q=this.db.schema("kovi").from("os_nodes").select("id,node_key,display_name,node_type,status,capabilities,resource_capacity,trust_state,last_heartbeat_at").eq("workspace_id",c.workspaceId);
  if(nodeId)q=q.eq("id",nodeId);
  const{data,error}=await q.order("display_name");
  if(error)throw new Error("Unable to discover KOVIAN node capabilities: "+error.message);
  return data??[];
 }
}
