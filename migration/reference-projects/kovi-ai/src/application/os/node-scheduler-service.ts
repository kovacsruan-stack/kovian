import type { SupabaseClient } from "@supabase/supabase-js";
import type { KoviContext } from "../../core/types.js";
import { AuthorizationError, ValidationError } from "../../core/errors.js";

export class NodeSchedulerService {
 constructor(private readonly db:SupabaseClient){}
 private async member(c:KoviContext){
  const{data,error}=await this.db.schema("kovi").from("workspace_members").select("role").eq("workspace_id",c.workspaceId).eq("user_id",c.userId);
  if(error)throw new Error("Unable to load node scheduler permissions: "+error.message);
  if(!(data??[]).length)throw new AuthorizationError("Workspace membership required.");
 }
 async select(c:KoviContext,requestId:string){
  await this.member(c);
  const{data:req,error:re}=await this.db.schema("kovi").from("os_workload_requests").select("*").eq("id",requestId).eq("workspace_id",c.workspaceId).eq("status","QUEUED").maybeSingle();
  if(re)throw new Error("Unable to load workload: "+re.message);if(!req)throw new ValidationError("Queued workload not found.");
  const{data:nodes,error:ne}=await this.db.schema("kovi").from("os_nodes").select("*").eq("workspace_id",c.workspaceId).in("status",["ONLINE","DEGRADED"]).eq("trust_state","TRUSTED");
  if(ne)throw new Error("Unable to load eligible nodes: "+ne.message);
  const required=Array.isArray(req.required_capabilities)?req.required_capabilities.map(String):[];
  const policy=typeof req.policy==="object"&&req.policy?req.policy as Record<string,unknown>:{};
  const minCpu=Number(policy.minCpuSeconds??0);const minMemory=Number(policy.minMemoryMb??0);const minDisk=Number(policy.minDiskMb??0);
  const workloadType=typeof policy.workloadType==="string"?policy.workloadType.trim():"";
  const candidates=(nodes??[]).filter((n:any)=>{
   if(req.preferred_node_type&&String(n.node_type)!==String(req.preferred_node_type))return false;
   const caps=Array.isArray(n.capabilities)?n.capabilities.map(String):[];
   if(!required.every((x:string)=>caps.includes(x)))return false;
   const capacity=n.resource_capacity&&typeof n.resource_capacity==="object"?n.resource_capacity as Record<string,unknown>:{};
   const cpu=Number(capacity.cpuSeconds??capacity.cpu_seconds??0);
   const memory=Number(capacity.memoryMb??capacity.memory_mb??0);
   const disk=Number(capacity.diskMb??capacity.disk_mb??0);
   if(minCpu>0&&cpu<minCpu)return false;
   if(minMemory>0&&memory<minMemory)return false;
   if(minDisk>0&&disk<minDisk)return false;
   const workloads=Array.isArray(n.allowed_workloads)?n.allowed_workloads.map(String):[];
   if(workloadType&&workloads.length&&!workloads.includes(workloadType))return false;
   return true;
  });
  candidates.sort((a:any,b:any)=>Number(new Date(b.last_heartbeat_at??0))-Number(new Date(a.last_heartbeat_at??0)));
  return candidates[0]??null;
 }
 async autoAssign(c:KoviContext,requestId:string){
  const node=await this.select(c,requestId);if(!node)throw new ValidationError("No trusted eligible KOVIAN OS node is available.");
  const{data,error}=await this.db.schema("kovi").from("os_workload_requests").update({status:"ASSIGNED",node_id:node.id,assigned_at:new Date().toISOString()}).eq("id",requestId).eq("workspace_id",c.workspaceId).eq("status","QUEUED").select("*").maybeSingle();
  if(error)throw new Error("Unable to assign workload: "+error.message);if(!data)throw new ValidationError("Workload was already assigned.");return data;
 }
}
