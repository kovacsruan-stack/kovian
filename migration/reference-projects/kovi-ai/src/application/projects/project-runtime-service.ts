import type { SupabaseClient } from "@supabase/supabase-js";
import type { KoviContext } from "../../core/types.js";
import type { SandboxRuntimeAdapter } from "./sandbox-runtime-adapter.js";
import type { SandboxControlService } from "./sandbox-control-service.js";
import { AuthorizationError, ValidationError } from "../../core/errors.js";

export class ProjectRuntimeService{
 constructor(private readonly db:SupabaseClient,private readonly sandbox:SandboxControlService,private readonly adapter:SandboxRuntimeAdapter){}
 private async member(c:KoviContext){
  const{data,error}=await this.db.schema("kovi").from("workspace_members").select("role").eq("workspace_id",c.workspaceId).eq("user_id",c.userId);
  if(error)throw new Error("Unable to load runtime permissions: "+error.message);
  if(!(data??[]).length)throw new AuthorizationError("Workspace membership required.");
 }
 async health(c:KoviContext){await this.member(c);return this.adapter.health(c);}
 async execute(c:KoviContext,input:{projectId:string;sessionId:string;baseCommitSha?:string;environment:"DEVELOPMENT"|"PREVIEW"|"STAGING"|"PRODUCTION";workspacePath?:string;command:string;args?:readonly string[]}){
  await this.member(c);
  if(input.environment==="PRODUCTION")throw new ValidationError("Production execution must use the release/deployment control plane.");if(input.workspacePath&&(!input.workspacePath.startsWith("/workspace/")||input.workspacePath.includes("..")))throw new ValidationError("Workspace path must remain inside the governed project root.");
  const session=await this.sandbox.sessions(c,input.projectId);
  const current=session.find((x:any)=>x.id===input.sessionId);
  if(!current)throw new ValidationError("Sandbox session not found.");
  const policy=await this.sandbox.policy(c,input.projectId);if(!policy)throw new ValidationError("Sandbox policy not found.");
  const limits={cpuSeconds:policy.cpu_seconds,memoryMb:policy.memory_mb,diskMb:policy.disk_mb,timeoutSeconds:policy.timeout_seconds,processLimit:policy.process_limit,maxOutputBytes:policy.max_output_bytes,networkMode:policy.network_mode,allowedHosts:policy.allowed_hosts??[],allowedCommands:policy.allowed_commands??[],filesystemMode:policy.filesystem_mode};
  let sandboxId=String(current.sandbox_id??"");
  if(!sandboxId){
   await this.sandbox.mark(c,input.sessionId,"PROVISIONING",{metadata:{provider:this.adapter.providerId}});
   const provisioned=await this.adapter.provision(c,{projectId:input.projectId,workspaceId:c.workspaceId,sessionId:input.sessionId,baseCommitSha:input.baseCommitSha,workspacePath:input.workspacePath,environment:input.environment,limits});
   sandboxId=provisioned.sandboxId;
   await this.sandbox.mark(c,input.sessionId,provisioned.state,{sandboxId,metadata:{...provisioned.metadata,provider:this.adapter.providerId,previewUrl:provisioned.previewUrl}});
  }
  const result=await this.adapter.execute(c,{projectId:input.projectId,workspaceId:c.workspaceId,sessionId:sandboxId,baseCommitSha:input.baseCommitSha,workspacePath:input.workspacePath,command:input.command,args:input.args,environment:input.environment,limits});
  await this.sandbox.mark(c,input.sessionId,result.state,{sandboxId:result.sandboxId,exitCode:result.exitCode,resourceUsage:result.resourceUsage,metadata:{...result.metadata,provider:this.adapter.providerId,previewUrl:result.previewUrl}});
  return result;
 }
}
