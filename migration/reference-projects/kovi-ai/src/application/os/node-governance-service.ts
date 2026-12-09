import type {SupabaseClient} from "@supabase/supabase-js";
import type {KoviContext} from "../../core/types.js";
import {AuthorizationError,ValidationError} from "../../core/errors.js";
export class NodeGovernanceService{
 constructor(private readonly db:SupabaseClient){}
 private async admin(c:KoviContext){const{data,error}=await this.db.schema("kovi").from("workspace_members").select("role").eq("workspace_id",c.workspaceId).eq("user_id",c.userId);if(error)throw new Error(error.message);if(!(data??[]).some((x:any)=>["owner","admin"].includes(String(x.role))))throw new AuthorizationError("Node trust governance requires owner or admin access.");}
 async trust(c:KoviContext,nodeId:string,state:"PENDING"|"TRUSTED"|"SUSPENDED"|"UNTRUSTED"){await this.admin(c);const{data,error}=await this.db.schema("kovi").from("os_nodes").update({trust_state:state,trust_updated_at:new Date().toISOString(),trust_updated_by:c.userId,updated_at:new Date().toISOString()}).eq("id",nodeId).eq("workspace_id",c.workspaceId).select("*").maybeSingle();if(error)throw new Error("Unable to update node trust: "+error.message);if(!data)throw new ValidationError("Node not found.");return data;}
 async revoke(c:KoviContext,nodeId:string){return this.trust(c,nodeId,"SUSPENDED");}
}