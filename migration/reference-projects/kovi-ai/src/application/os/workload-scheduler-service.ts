import type { SupabaseClient } from "@supabase/supabase-js";
import type { KoviContext } from "../../core/types.js";
import { AuthorizationError, ValidationError } from "../../core/errors.js";

export class WorkloadSchedulerService{
 constructor(private readonly db:SupabaseClient){}
 private async member(c:KoviContext){const{data,error}=await this.db.schema("kovi").from("workspace_members").select("role").eq("workspace_id",c.workspaceId).eq("user_id",c.userId);if(error)throw new Error("Unable to load scheduler permissions: "+error.message);if(!(data??[]).length)throw new AuthorizationError("Workspace membership required.");}
 async request(c:KoviContext,input:{projectId?:string;workloadType:string;requiredCapabilities?:string[];preferredNodeType?:string;policy?:Record<string,unknown>}){
  await this.member(c);if(!input.workloadType.trim())throw new ValidationError("Workload type is required.");
  if(input.projectId){const {data:project,error:projectError}=await this.db.schema("kovi").from("projects").select("id").eq("id",input.projectId).eq("workspace_id",c.workspaceId).maybeSingle();if(projectError)throw new Error("Unable to validate workload project: "+projectError.message);if(!project)throw new ValidationError("Project not found.");}const{data,error}=await this.db.schema("kovi").from("os_workload_requests").insert({workspace_id:c.workspaceId,project_id:input.projectId??null,requested_by:c.userId,workload_type:input.workloadType,required_capabilities:input.requiredCapabilities??[],preferred_node_type:input.preferredNodeType??null,policy:input.policy??{}}).select("*").single();
  if(error)throw new Error("Unable to queue OS workload: "+error.message);return data;
 }
 async list(c:KoviContext){await this.member(c);const{data,error}=await this.db.schema("kovi").from("os_workload_requests").select("*").eq("workspace_id",c.workspaceId).order("created_at",{ascending:false}).limit(100);if(error)throw new Error("Unable to list OS workloads: "+error.message);return data??[];}
 async assign(c:KoviContext,requestId:string,nodeId:string){
  await this.member(c);
  const{data:node,error:ne}=await this.db.schema("kovi").from("os_nodes").select("*").eq("id",nodeId).eq("workspace_id",c.workspaceId).maybeSingle();if(ne)throw new Error("Unable to load node: "+ne.message);if(!node)throw new ValidationError("Node not found.");if(!["ONLINE","DEGRADED"].includes(String(node.status))||String(node.trust_state)!=="TRUSTED")throw new ValidationError("Node must be online/degraded and trusted before assignment.");
  const{data,error}=await this.db.schema("kovi").from("os_workload_requests").update({status:"ASSIGNED",node_id:nodeId,assigned_at:new Date().toISOString()}).eq("id",requestId).eq("workspace_id",c.workspaceId).eq("status","QUEUED").select("*").maybeSingle();
  if(error)throw new Error("Unable to assign OS workload: "+error.message);if(!data)throw new ValidationError("Workload is not queued or was already assigned.");return data;
 }
}
