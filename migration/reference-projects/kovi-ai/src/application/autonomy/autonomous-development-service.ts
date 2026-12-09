import type { SupabaseClient } from "@supabase/supabase-js";
import type { KoviModel, KoviContext } from "../../core/types.js";
import type { StructuredOutputModel } from "../../core/structured-output.js";
import type { GitHubClient } from "../../infrastructure/github/github-client.js";
import type { KoviJobService } from "../jobs/kovi-job-service.js";
import type { ProjectEvidenceService } from "../projects/project-evidence-service.js";
import type { AutonomousDecision, AutonomousRunStatus } from "../../domain/evolution/autonomous-development-model.js";
import { AuthorizationError, ValidationError } from "../../core/errors.js";import type { LocalWorkspaceAdapter } from "../../infrastructure/local/local-workspace-adapter.js";

const TERMINAL=new Set<AutonomousRunStatus>(["SUCCEEDED","FAILED","BLOCKED","CANCELLED"]);
const AUTONOMOUS_DECISION_SCHEMA={type:"object",additionalProperties:false,properties:{action:{type:"string",enum:["IMPLEMENT","NOOP","BLOCKED"]},summary:{type:"string",minLength:1,maxLength:500},reason:{type:"string",maxLength:2000},files:{type:"array",maxItems:12,items:{type:"object",additionalProperties:false,properties:{path:{type:"string",minLength:1,maxLength:500},content:{type:"string"}},required:["path","content"]}}},required:["action","summary"]};

export class AutonomousDevelopmentService {
 constructor(private readonly db:SupabaseClient,private readonly github:GitHubClient|null,private readonly model:KoviModel,private readonly jobs:KoviJobService,private readonly evidence:ProjectEvidenceService,private readonly maxCycles=3,private readonly maxFiles=12,private readonly maxBytes=1500000,private readonly maxProjectsPerTick=3,private readonly maxConsecutiveFailures=3,private readonly dailyCycleBudget=48,private readonly local:LocalWorkspaceAdapter|null=null){}
 async reconcile(limit=3){
  if(!this.github&&!this.local) return {started:0,recovered:0,skipped:"no-development-runtime"};
  const recovered=await this.recoverStaleRuns(Math.min(Math.max(limit,1),10));
  const {data,error}=await this.db.schema("kovi").from("projects").select("id,workspace_id,owner_user_id,name,slug,status,repository,default_branch").not("status","in",'("ARCHIVED","PRODUCTION")').not("repository","is",null).order("updated_at",{ascending:true}).limit(Math.min(Math.max(limit,1),10));
  if(error) throw new Error("Unable to scan autonomous projects: "+error.message);
  let started=0;
  for(const project of data??[]){
   if(!project.owner_user_id||!project.workspace_id) continue;
   if(await this.hasActiveRun(project.id)||await this.hasCircuitOpen(project.id)||await this.hasDailyBudgetExhausted()) continue;
   const context:KoviContext={userId:project.owner_user_id,workspaceId:project.workspace_id,conversationId:crypto.randomUUID(),roles:["owner"],requestId:crypto.randomUUID()};
   try{await this.start(context,String(project.id));started++;}catch(error){console.error(JSON.stringify({service:"kovi-ai",event:"autonomy_start_error",projectId:project.id,error:error instanceof Error?error.message:String(error)}));}
  }
  return {started:Math.min(started,this.maxProjectsPerTick)};
 }
 async list(context:KoviContext,limit=50){this.assertOwner(context);const{data,error}=await this.db.schema("kovi").from("autonomous_runs").select("*").eq("workspace_id",context.workspaceId).order("updated_at",{ascending:false}).limit(Math.min(Math.max(limit,1),100));if(error)throw new Error("Unable to list autonomous runs: "+error.message);return data??[];}
 async start(context:KoviContext,projectId:string){
  this.assertOwner(context);
  if(!this.github&&!this.local) throw new ValidationError("Autonomous development requires a GitHub or local development runtime.");
  const {data:project,error}=await this.db.schema("kovi").from("projects").select("id,workspace_id,name,slug,status,repository,default_branch").eq("id",projectId).eq("workspace_id",context.workspaceId).maybeSingle();
  if(error) throw new Error("Unable to load autonomous project: "+error.message);
  if(!project||!project.repository) throw new ValidationError("Project repository is required for autonomous development.");
  const active=await this.loadActiveRun(context,String(project.id));
  if(active){
   const exhaustedQueued=active.status==="QUEUED"&&Number(active.cycle)>=Number(active.max_cycles)&&/(no ai provider|quota|rate limit|resource_exhausted|429)/i.test(String(active.last_error??""));
   if(exhaustedQueued){const rearmed=await this.update(active.id,{cycle:0,last_error:"Ciclo rearmado após indisponibilidade do provedor de IA.",status:"QUEUED"});await this.jobs.enqueue(context,"autonomous.development",{runId:rearmed.id});return rearmed;}
   return active;
  }
  const baseRef=String(project.default_branch??"main");
  const branch="kovi/auto/"+String(project.slug).slice(0,70)+"/"+Date.now().toString(36);
  const created=this.local?{sha:baseRef}:await this.github!.createBranch(String(project.repository),branch,baseRef);if(this.local)await this.local.prepare(String(project.repository),baseRef,branch);
  const {data:run,error:runError}=await this.db.schema("kovi").from("autonomous_runs").insert({workspace_id:context.workspaceId,project_id:project.id,user_id:context.userId,repository:project.repository,base_ref:baseRef,branch,status:"QUEUED",cycle:0,max_cycles:this.maxCycles,metadata:{baseSha:created.sha,projectName:project.name}}).select("*").single();
  if(runError){if(runError.code==="23505"){const existing=await this.loadActiveRun(context,String(project.id));if(existing)return existing;}throw new Error("Unable to create autonomous run: "+runError.message);}
  await this.jobs.enqueue(context,"autonomous.development",{runId:run.id});
  return run;
 }
 async advance(context:KoviContext,runId:string){
  this.assertOwner(context);
  const run=await this.loadRun(context,runId);
  if(TERMINAL.has(run.status as AutonomousRunStatus)) return run;
  if(await this.hasDailyBudgetExhausted()) return this.fail(context,run,"Limite diário de ciclos de desenvolvimento autônomo atingido.","BLOCKED");
  if(Number(run.cycle)>=Number(run.max_cycles)) return this.fail(context,run,"Maximum autonomous development cycles reached.","BLOCKED");
  const cycle=Number(run.cycle)+1;
  await this.update(run.id,{status:"RUNNING",cycle});
  try{
   const decision=run.status==="VERIFYING"||run.status==="REPAIRING"?await this.verifyOrRepair(context,run):await this.generateDecision(run);
   if(decision.action==="BLOCKED") return this.fail(context,run,decision.reason??decision.summary,"BLOCKED");
   if(decision.action==="NOOP"){if(run.status==="VERIFYING")return this.loadRun(context,run.id);return this.succeed(context,run,decision.summary);}
   const files=decision.files??[];this.validatePatch(files);
   const committed=this.local?await this.local.apply(run.repository,files).then(()=>this.local!.commitPush(run.repository,run.branch,"feat(kovi-autonomy): "+decision.summary.slice(0,120))):await this.github!.createAtomicCommit(run.repository,files,"feat(kovi-autonomy): "+decision.summary.slice(0,120),run.branch);
   await this.update(run.id,{status:"VERIFYING",commit_sha:committed.commitSha,last_error:null});
   await this.evidence.record(context,{projectId:run.project_id,kind:"AUTONOMOUS_IMPLEMENTATION",source:"kovi.autonomy",summary:decision.summary,commitSha:committed.commitSha,metadata:{runId:run.id,cycle,branch:run.branch,files:files.map(f=>f.path)}});
   return this.checkAndSchedule(context,run.id,committed.commitSha);
  }catch(error){const message=error instanceof Error?error.message:String(error);if(/(?:\b429\b|\b500\b|\b502\b|\b503\b|\b504\b|timeout|temporar|unavailable|rate limit|no ai provider|quota|resource_exhausted)/i.test(message)){const retryAfterMs=Number((error as {retryAfterMs?:unknown})?.retryAfterMs);const delay=Number.isFinite(retryAfterMs)&&retryAfterMs>0?Math.min(300000,Math.max(30000,retryAfterMs)):30000;await this.update(run.id,{status:"QUEUED",cycle:Number(run.cycle),last_error:"Aguardando disponibilidade do provedor de IA: "+message,metadata:{...(run.metadata??{}),autonomousRetryAt:new Date(Date.now()+delay).toISOString()}});return this.loadRun(context,run.id);}return this.fail(context,run,message);}
 }
 private async generateDecision(run:any):Promise<AutonomousDecision>{
  if(!await this.consumeAiAttempt(run.id)) return{action:"BLOCKED",summary:"Limite diário de ciclos de desenvolvimento autônomo atingido.",reason:"Daily autonomous AI attempt budget exhausted."};
  const tree=this.local?(await this.local.readTree(run.repository,run.branch)).map(path=>({path,size:0})):await this.github!.getTree(run.repository,run.branch,true);
  const priority=["PROJECT_COMPLETION_ROADMAP.md","docs/KOVIAN_OS_NEXT_EXECUTION_BLOCK.md","docs/REMAINING_IMPLEMENTATION_SCOPE.md","docs/KOVI_PROJECT_BUILDER_ARCHITECTURE.md","src/application/autonomy/autonomous-development-service.ts","src/infrastructure/local/local-workspace-adapter.ts","src/application/projects/project-runtime-service.ts","src/application/projects/sandbox-runtime-adapter.ts","src/infrastructure/sandbox/docker-sandbox-runtime-adapter.ts","src/application/projects/project-execution-service.ts","src/config/env.ts"];const candidates=tree.filter(x=>x.path.startsWith("src/")||x.path.startsWith("docs/")||["package.json","README.md","PROJECT_COMPLETION_ROADMAP.md"].includes(x.path)).sort((a,b)=>{const ai=priority.indexOf(a.path),bi=priority.indexOf(b.path);return(ai<0?999:ai)-(bi<0?999:bi)}).slice(0,120);
  const selected:string[]=[];
  for(const entry of candidates.slice(0,24)){try{const f=this.local?await this.local.readFile(run.repository,entry.path):await this.github!.getFile(run.repository,entry.path,run.branch);if(f.size<=120000)selected.push(f.path+"\n---FILE---\n"+f.content);}catch{}}
  const prompt=["You are KOVI Autonomous Development Engine.","Repository: "+run.repository,"Branch: "+run.branch,"Cycle: "+run.cycle+"/"+run.max_cycles,"Advance the project with one coherent high-impact implementation block using ONLY the repository context supplied below.","You do not have tool access in this step; do not claim that tools, repository editing, or execution tools are unavailable.","If the supplied files are sufficient for a safe improvement, return IMPLEMENT with complete replacement contents. Use NOOP only when there is genuinely no safe useful change. Use BLOCKED only for an explicit security, policy, or missing-critical-contract blocker.","Never edit secrets, CI workflows, security primitives, environment configuration, or deployment credentials.","Inspect existing contracts before introducing replacements.","Return ONLY valid JSON: {action,summary,reason?,files?}.","action must be IMPLEMENT, NOOP, or BLOCKED.","IMPLEMENT requires complete replacement file contents. Maximum 12 files.","Do not include markdown fences.","REPOSITORY TREE:\n"+candidates.map(x=>x.path).join("\n"),"SELECTED FILES:\n"+selected.join("\n\n")].join("\n");
  return this.generateAutonomousDecision("You are a conservative autonomous software engineer. Preserve architecture and security.",prompt);
 }
 private checkCommands(repository:string){if(repository.endsWith("/kovi-ai"))return[{command:"npm",args:["run","build"]},{command:"npm",args:["test","--","--run"]}];if(repository.endsWith("/kovian-finance"))return[{command:"docker",args:["run","--rm","-v","/autonomy-workspaces/kovian-finance:/workspace","-w","/workspace","eclipse-temurin:21-jdk","sh","-lc","./mvnw -q test"]}];if(repository.endsWith("/kovian-fitness"))return[{command:"docker",args:["run","--rm","-v","/autonomy-workspaces/kovian-fitness:/workspace","-w","/workspace","eclipse-temurin:21-jdk","sh","-lc","./mvnw -q test"]},{command:"docker",args:["run","--rm","-v","/autonomy-workspaces/kovian-fitness/frontend:/workspace","-w","/workspace","node:24-alpine","sh","-lc","npm ci --ignore-scripts && npm run build"]}];return[];}
 private async verifyOrRepair(context:KoviContext,run:any):Promise<AutonomousDecision>{
  if(!run.commit_sha)return{action:"BLOCKED",summary:"No commit exists to verify.",reason:"Missing commit SHA."};
  const checks=this.local?await this.local.runChecks(run.repository,this.checkCommands(run.repository)):await this.github!.getCommitChecks(run.repository,String(run.commit_sha));
  if(checks.state==="success"){await this.update(run.id,{status:"SUCCEEDED"});await this.evidence.record(context,{projectId:run.project_id,kind:"AUTONOMOUS_VERIFICATION",source:"github.check-runs",summary:"Autonomous implementation passed GitHub checks.",commitSha:run.commit_sha,metadata:{runId:run.id,checks}});return{action:"NOOP",summary:"Verification passed."};}
  if(checks.state==="in_progress"||checks.state==="queued"||checks.state==="unknown"){await this.update(run.id,{status:"VERIFYING"});setTimeout(()=>void this.jobs.enqueue(context,"autonomous.development",{runId:run.id}).catch(()=>undefined),30000);return{action:"NOOP",summary:"Waiting for GitHub verification."};}
  await this.update(run.id,{status:"REPAIRING",last_error:"GitHub checks failed: "+String(checks.conclusion)});
  if(Number(run.cycle)>=Number(run.max_cycles))return{action:"BLOCKED",summary:"Verification failed after the allowed cycles.",reason:"GitHub checks failed."};
  return this.generateAutonomousDecision("You are a conservative autonomous software engineer repairing a failed verification. Preserve architecture and security.",["Repair the current autonomous branch after CI failure.","Repository: "+run.repository,"Branch: "+run.branch,"Failed verification: "+JSON.stringify(checks),"Inspect relevant files before changing them.","For IMPLEMENT provide complete replacement file contents. Never touch protected paths."].join("\n"));
 }
 private async generateAutonomousDecision(system:string,user:string):Promise<AutonomousDecision>{
  const structured=this.model as KoviModel&Partial<StructuredOutputModel>;
  if(typeof structured.generateStructured==="function"){
   const value=await structured.generateStructured<AutonomousDecision>({system,messages:[user],schema:AUTONOMOUS_DECISION_SCHEMA});
   return this.parseDecision(JSON.stringify(value));
  }
  const response=await this.model.generate([{role:"system",content:system},{role:"user",content:user}],[]);
  return this.parseDecision(response.content);
 }
 private parseDecision(content:string):AutonomousDecision{
  const cleaned=content.trim();let raw=cleaned;let value:unknown;try{value=JSON.parse(raw);}catch{const start=cleaned.indexOf("{");const end=cleaned.lastIndexOf("}");if(start>=0&&end>start){raw=cleaned.slice(start,end+1).replace(/,\s*([}\]])/g,"$1");try{value=JSON.parse(raw);}catch{value=undefined;}}if(value===undefined)throw new ValidationError("Autonomous model returned invalid JSON.");}
  if(!value||typeof value!=="object")throw new ValidationError("Autonomous decision must be an object.");
  const v=value as Record<string,unknown>;if(v.action!=="IMPLEMENT"&&v.action!=="NOOP"&&v.action!=="BLOCKED")throw new ValidationError("Invalid autonomous action.");
  const summary=typeof v.summary==="string"?v.summary.trim():"";if(!summary)throw new ValidationError("Autonomous decision summary is required.");
  const files=Array.isArray(v.files)?v.files.map((x:any)=>({path:String(x.path),content:String(x.content)})):undefined;
  return{action:v.action as "IMPLEMENT"|"NOOP"|"BLOCKED",summary,reason:typeof v.reason==="string"?v.reason:undefined,files};
 }
 private validatePatch(files:{path:string;content:string}[]){
  if(!files.length)throw new ValidationError("Autonomous implementation returned no files.");
  if(files.length>this.maxFiles)throw new ValidationError("Autonomous implementation exceeded file limit.");
  if(files.reduce((n,f)=>n+Buffer.byteLength(f.content,"utf8"),0)>this.maxBytes)throw new ValidationError("Autonomous implementation exceeded patch size limit.");
  for(const file of files){
   if(!file.path||file.path.includes("..")||file.path.startsWith("/")||file.path.includes("\\"))throw new ValidationError("Invalid autonomous repository path: "+file.path);
   if(file.path.startsWith(".github/")||file.path.startsWith("secrets/")||file.path.startsWith("config/secrets/")||file.path===".env"||file.path==="src/config/env.ts")throw new ValidationError("Protected autonomous path: "+file.path);
  }
 }
 private async checkAndSchedule(context:KoviContext,runId:string,commitSha:string){
  const run=await this.loadRun(context,runId);const checks=this.local?await this.local.runChecks(run.repository,this.checkCommands(run.repository)):await this.github!.getCommitChecks(run.repository,commitSha);
  if(checks.state==="success")return this.succeed(context,run,"GitHub verification passed.");
  if(checks.state==="failure"&&Number(run.cycle)>=Number(run.max_cycles))return this.fail(context,run,"GitHub checks failed after the allowed cycles.");
  await this.update(run.id,{status:"VERIFYING",metadata:{checks}});setTimeout(()=>void this.jobs.enqueue(context,"autonomous.development",{runId}).catch(()=>undefined),30000);return this.loadRun(context,runId);
 }
 private async recoverStaleRuns(limit=3){
  const cutoff=new Date(Date.now()-30000).toISOString();
  const {data,error}=await this.db.schema("kovi").from("autonomous_runs").select("id,user_id,workspace_id,project_id,status,updated_at,metadata").in("status",["QUEUED","RUNNING","VERIFYING","REPAIRING"]).lt("updated_at",cutoff).order("updated_at",{ascending:true}).limit(Math.min(Math.max(limit,1),10));
  if(error)throw new Error("Unable to recover stale autonomous runs: "+error.message);
  let recovered=0;
  for(const run of data??[]){
   if(!run.user_id||!run.workspace_id||await this.hasPendingAutonomousJob(String(run.id)))continue;
   const retryAt=String((run.metadata as Record<string,unknown>|null)?.autonomousRetryAt??"");
   if(retryAt&&Date.parse(retryAt)>Date.now())continue;
   const context:KoviContext={userId:run.user_id,workspaceId:run.workspace_id,conversationId:crypto.randomUUID(),roles:["owner"],requestId:crypto.randomUUID()};
   try{
    if(run.status==="RUNNING") await this.update(String(run.id),{status:"QUEUED",last_error:"Execução autônoma recuperada após interrupção do worker."});
    await this.jobs.enqueue(context,"autonomous.development",{runId:String(run.id)});
    recovered++;
   }catch(error){console.error(JSON.stringify({service:"kovi-ai",event:"autonomy_recovery_error",runId:run.id,error:error instanceof Error?error.message:String(error)}));}
  }
  return recovered;
 }
 private async hasPendingAutonomousJob(runId:string){
  const {data,error}=await this.db.schema("kovi").from("jobs").select("id,payload,status").eq("type","autonomous.development").in("status",["QUEUED","RUNNING"]).limit(50);
  if(error)throw new Error("Unable to inspect autonomous jobs: "+error.message);
  return (data??[]).some(row=>String((row.payload as Record<string,unknown>|null)?.runId??"")===runId);
 }
 private async hasDailyBudgetExhausted(){
  const start=new Date();start.setUTCHours(0,0,0,0);
  const {data,error}=await this.db.schema("kovi").from("autonomous_runs").select("ai_attempts").gte("created_at",start.toISOString()).not("status","eq","CANCELLED");
  if(error)throw new Error("Unable to inspect autonomous daily budget: "+error.message);
  const consumed=(data??[]).reduce((total,row)=>total+Math.max(0,Number(row.ai_attempts)||0),0);
  return consumed>=this.dailyCycleBudget;
 }
 private async consumeAiAttempt(runId:string){
  const {data,error}=await this.db.rpc("consume_autonomous_ai_attempt",{p_run_id:runId,p_daily_budget:this.dailyCycleBudget});
  if(error)throw new Error("Unable to reserve autonomous AI attempt: "+error.message);
  return Boolean(data);
 }
 private async hasCircuitOpen(projectId:string){const cutoff=new Date(Date.now()-86400000).toISOString();const{data,error}=await this.db.schema("kovi").from("autonomous_runs").select("id").eq("project_id",projectId).eq("status","FAILED").gte("updated_at",cutoff).limit(this.maxConsecutiveFailures);if(error)throw new Error("Unable to inspect autonomous failure circuit: "+error.message);return (data?.length??0)>=this.maxConsecutiveFailures;}
 private async hasActiveRun(projectId:string){return Boolean(await this.findActiveRun(projectId));}
 private async loadActiveRun(context:KoviContext,projectId:string){const{data,error}=await this.db.schema("kovi").from("autonomous_runs").select("*").eq("project_id",projectId).eq("workspace_id",context.workspaceId).in("status",["QUEUED","RUNNING","VERIFYING","REPAIRING"]).order("updated_at",{ascending:false}).limit(1).maybeSingle();if(error)throw new Error("Unable to inspect autonomous runs: "+error.message);return data??undefined;}
 private async findActiveRun(projectId:string){const{data,error}=await this.db.schema("kovi").from("autonomous_runs").select("id").eq("project_id",projectId).in("status",["QUEUED","RUNNING","VERIFYING","REPAIRING"]).limit(1);if(error)throw new Error("Unable to inspect autonomous runs: "+error.message);return data?.[0]?.id??null;}
 private async loadRun(context:KoviContext,runId:string){const{data,error}=await this.db.schema("kovi").from("autonomous_runs").select("*").eq("id",runId).eq("workspace_id",context.workspaceId).maybeSingle();if(error)throw new Error("Unable to load autonomous run: "+error.message);if(!data)throw new ValidationError("Autonomous run not found.");return data;}
 private async update(runId:string,patch:Record<string,unknown>){const{data,error}=await this.db.schema("kovi").from("autonomous_runs").update({...patch,updated_at:new Date().toISOString()}).eq("id",runId).select("*").single();if(error)throw new Error("Unable to update autonomous run: "+error.message);return data;}
 private async fail(context:KoviContext,run:any,message:string,status:AutonomousRunStatus="FAILED"){await this.update(run.id,{status,last_error:message});await this.evidence.record(context,{projectId:run.project_id,kind:"AUTONOMOUS_FAILURE",source:"kovi.autonomy",summary:message,commitSha:run.commit_sha,metadata:{runId:run.id,cycle:run.cycle}});return this.loadRun(context,run.id);}
 private async succeed(context:KoviContext,run:any,summary:string){await this.update(run.id,{status:"SUCCEEDED",last_error:null});await this.evidence.record(context,{projectId:run.project_id,kind:"AUTONOMOUS_VERIFICATION",source:"kovi.autonomy",summary,commitSha:run.commit_sha,metadata:{runId:run.id,cycle:run.cycle}});return this.loadRun(context,run.id);}
 private assertOwner(context:KoviContext){if(!context.roles.some(role=>role==="owner"||role==="admin"))throw new AuthorizationError("Autonomous development requires owner or admin context.");}
}
