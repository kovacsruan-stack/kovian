import type { SupabaseClient } from "@supabase/supabase-js";
import { AuthorizationError, ValidationError } from "../../core/errors.js";
import type { KoviContext } from "../../core/types.js";

type SandboxState="REQUESTED"|"PROVISIONING"|"READY"|"RUNNING"|"STOPPING"|"SUCCEEDED"|"FAILED"|"EXPIRED"|"REVOKED";
export class SandboxControlService{
 constructor(private readonly db:SupabaseClient){}
 private async member(c:KoviContext,write=false){
  const {data,error}=await this.db.schema("kovi").from("workspace_members").select("role").eq("workspace_id",c.workspaceId).eq("user_id",c.userId);
  if(error)throw new Error("Unable to load sandbox permissions: "+error.message);
  const roles=(data??[]).map(x=>String(x.role));
  if(!roles.length)throw new AuthorizationError("Workspace membership required.");
  if(write&&!roles.some(r=>["owner","admin","manager"].includes(r)))throw new AuthorizationError("Sandbox management requires owner, admin or manager access.");
 }
 async policy(c:KoviContext,projectId:string){
  await this.member(c);
  const {data,error}=await this.db.schema("kovi").from("sandbox_policies").select("*").eq("project_id",projectId).eq("workspace_id",c.workspaceId).maybeSingle();
  if(error)throw new Error("Unable to load sandbox policy: "+error.message);
  return data;
 }
 async configure(c:KoviContext,projectId:string,input:{cpuSeconds?:number;memoryMb?:number;diskMb?:number;timeoutSeconds?:number;processLimit?:number;maxOutputBytes?:number;networkMode?:"DENY"|"ALLOWLIST";allowedHosts?:string[];allowedCommands?:string[];filesystemMode?:"WORKSPACE_ONLY"|"READ_ONLY"|"EPHEMERAL";enabled?:boolean}){
  await this.member(c,true);
  const {data:project,error:projectError}=await this.db.schema("kovi").from("projects").select("id").eq("id",projectId).eq("workspace_id",c.workspaceId).maybeSingle();
  if(projectError)throw new Error("Unable to validate project: "+projectError.message);
  if(!project)throw new ValidationError("Project not found.");
  const numericLimits={cpuSeconds:input.cpuSeconds,memoryMb:input.memoryMb,diskMb:input.diskMb,timeoutSeconds:input.timeoutSeconds,processLimit:input.processLimit,maxOutputBytes:input.maxOutputBytes};if(Object.entries(numericLimits).some(([,value])=>value!==undefined&&(!Number.isFinite(value)||value<=0)))throw new ValidationError("Sandbox resource limits must be finite positive numbers.");if((input.allowedCommands??[]).some(x=>!/^([a-zA-Z0-9._/+:-]){1,80}$/.test(x)))throw new ValidationError("Sandbox command allowlist contains an invalid command.");if((input.allowedHosts??[]).some(x=>!/^([a-zA-Z0-9.-]+)$/.test(x)))throw new ValidationError("Sandbox host allowlist contains an invalid host.");if((input.timeoutSeconds??600)>3600)throw new ValidationError("Sandbox timeout cannot exceed one hour.");if((input.maxOutputBytes??1000000)>5000000)throw new ValidationError("Sandbox output limit is too large.");if(input.networkMode==="ALLOWLIST"&&!(input.allowedHosts??[]).length)throw new ValidationError("ALLOWLIST network mode requires at least one host.");
  const {data,error}=await this.db.schema("kovi").from("sandbox_policies").upsert({project_id:projectId,workspace_id:c.workspaceId,cpu_seconds:input.cpuSeconds??120,memory_mb:input.memoryMb??2048,disk_mb:input.diskMb??4096,timeout_seconds:input.timeoutSeconds??600,process_limit:input.processLimit??32,max_output_bytes:input.maxOutputBytes??1000000,network_mode:input.networkMode??"DENY",allowed_hosts:input.allowedHosts??[],allowed_commands:input.allowedCommands??[],filesystem_mode:input.filesystemMode??"WORKSPACE_ONLY",enabled:input.enabled??true,updated_at:new Date().toISOString()},{onConflict:"project_id"}).select("*").single();
  if(error)throw new Error("Unable to persist sandbox policy: "+error.message);
  return data;
 }
 async request(c:KoviContext,input:{projectId:string;executionRunId?:string;baseCommitSha?:string}){
  await this.member(c,true);
  const policy=await this.policy(c,input.projectId);
  if(!policy?.enabled)throw new ValidationError("Sandbox policy is disabled.");
  const {data,error}=await this.db.schema("kovi").from("sandbox_sessions").insert({project_id:input.projectId,workspace_id:c.workspaceId,execution_run_id:input.executionRunId??null,state:"REQUESTED",base_commit_sha:input.baseCommitSha??null,metadata:{runtimeProvider:"unconfigured"}}).select("*").single();
  if(error)throw new Error("Unable to request sandbox session: "+error.message);
  return data;
 }
 async mark(c:KoviContext,sessionId:string,state:SandboxState,input:{sandboxId?:string;exitCode?:number;resourceUsage?:Record<string,unknown>;evidenceArtifactId?:string;metadata?:Record<string,unknown>}={}){
  await this.member(c,true);
  const patch:Record<string,unknown>={state,updated_at:new Date().toISOString(),sandbox_id:input.sandboxId??undefined,exit_code:input.exitCode??undefined,resource_usage:input.resourceUsage??undefined,evidence_artifact_id:input.evidenceArtifactId??undefined,metadata:input.metadata??undefined};
  if(state==="RUNNING")patch.started_at=new Date().toISOString();
  if(["SUCCEEDED","FAILED","EXPIRED","REVOKED"].includes(state))patch.finished_at=new Date().toISOString();
  const {data,error}=await this.db.schema("kovi").from("sandbox_sessions").update(patch).eq("id",sessionId).eq("workspace_id",c.workspaceId).select("*").maybeSingle();
  if(error)throw new Error("Unable to update sandbox session: "+error.message);
  if(!data)throw new ValidationError("Sandbox session not found.");
  return data;
 }
 async sessions(c:KoviContext,projectId:string){await this.member(c);const {data,error}=await this.db.schema("kovi").from("sandbox_sessions").select("*").eq("project_id",projectId).eq("workspace_id",c.workspaceId).order("created_at",{ascending:false}).limit(50);if(error)throw new Error("Unable to list sandbox sessions: "+error.message);return data??[];}
}