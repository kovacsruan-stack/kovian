import{randomUUID}from"node:crypto";
import type{SupabaseClient}from"@supabase/supabase-js";
import type{KoviContext}from"../../core/types.js";
import type{KoviJobDefinition}from"../../core/contracts/kovi-platform.js";

type Handler=(payload:unknown,context:KoviContext)=>Promise<unknown>;

const DEFAULT_MAX_ATTEMPTS=3;
const MAX_RETRY_DELAY_MS=300_000;
const DEFAULT_LEASE_MS=900_000;
const MAX_RECOVERY_BATCH=100;

export class KoviJobService{
 private readonly handlers=new Map<string,Handler>();
 constructor(private readonly db:SupabaseClient,private readonly leaseMs=DEFAULT_LEASE_MS){}
 register(type:string,handler:Handler){
  if(!type.trim())throw new Error("KOVI job type is required.");
  if(this.handlers.has(type))throw new Error("Duplicate KOVI job handler: "+type);
  this.handlers.set(type,handler);
 }
 async enqueue(context:KoviContext,type:string,payload:unknown){
  if(!this.handlers.has(type))throw new Error("No KOVI job handler registered: "+type);
  const now=new Date().toISOString();
  const job:KoviJobDefinition={id:randomUUID(),type,status:"QUEUED",workspaceId:context.workspaceId,userId:context.userId,createdAt:now};
  const{error}=await this.db.schema("kovi").from("jobs").insert({
   id:job.id,type,status:job.status,workspace_id:context.workspaceId,user_id:context.userId,
   conversation_id:context.conversationId,request_id:context.requestId,payload,attempts:0,max_attempts:DEFAULT_MAX_ATTEMPTS,
   available_at:now,lease_until:null,lease_token:null
  });
  if(error){
   if(error.code==="23505"){
    const {data:existing,error:lookupError}=await this.db.schema("kovi").from("jobs").select("*").eq("type",type).eq("workspace_id",context.workspaceId).eq("user_id",context.userId).in("status",["QUEUED","RUNNING"]).eq("payload->>runId",String((payload as Record<string,unknown>|null)?.runId??"")).order("created_at",{ascending:false}).limit(1).maybeSingle();
    if(lookupError)throw new Error("Unable to resolve duplicate KOVI job: "+lookupError.message);
    if(existing){
     queueMicrotask(()=>void this.run(existing.id,existing.payload,context));
     return this.map(existing);
    }
   }
   throw new Error("Unable to enqueue KOVI job: "+error.message);
  }
  queueMicrotask(()=>void this.run(job.id,payload,context));
  return job;
 }
 async get(id:string,context:KoviContext){
  const{data,error}=await this.db.schema("kovi").from("jobs").select("*").eq("id",id).eq("workspace_id",context.workspaceId).eq("user_id",context.userId).maybeSingle();
  if(error)throw new Error("Unable to load KOVI job: "+error.message);
  return data?this.map(data):undefined;
 }
 async recover(limit=MAX_RECOVERY_BATCH){
  const now=new Date().toISOString();
  const{data,error}=await this.db.schema("kovi").from("jobs").select("*").or(`status.eq.QUEUED,and(status.eq.RUNNING,lease_until.lte.${now})`).lte("available_at",now).order("created_at",{ascending:true}).limit(Math.min(Math.max(limit,1),MAX_RECOVERY_BATCH));
  if(error)throw new Error("Unable to recover KOVI jobs: "+error.message);
  for(const row of data??[]){
   if(row.status==="RUNNING"){
    const attempts=Number(row.attempts??0);
    const maxAttempts=Math.min(Math.max(Number(row.max_attempts??DEFAULT_MAX_ATTEMPTS),1),10);
    if(attempts>=maxAttempts){
     await this.db.schema("kovi").from("jobs").update({status:"FAILED",error:"KOVI job lease expired after the maximum number of attempts.",last_error_at:now,finished_at:now,lease_until:null,lease_token:null}).eq("id",row.id).eq("status","RUNNING").lte("lease_until",now);
     continue;
    }
    const recovered=await this.db.schema("kovi").from("jobs").update({status:"QUEUED",started_at:null,lease_until:null,lease_token:null,available_at:now}).eq("id",row.id).eq("status","RUNNING").lte("lease_until",now).select("id").maybeSingle();
    if(recovered.error||!recovered.data)continue;
   }
   const context:KoviContext={userId:row.user_id,workspaceId:row.workspace_id,conversationId:row.conversation_id,roles:[],requestId:row.request_id};
   queueMicrotask(()=>void this.run(row.id,row.payload,context));
  }
  return data?.length??0;
 }
 private async run(id:string,payload:unknown,context:KoviContext){
  const raw=await this.getRaw(id);
  const handler=this.handlers.get(raw?.type??"");
  if(!handler)return;
  const token=randomUUID();
  const now=Date.now();
  const claimed=await this.db.schema("kovi").from("jobs").update({
   status:"RUNNING",started_at:new Date(now).toISOString(),attempts:Number(raw?.attempts??0)+1,
   lease_until:new Date(now+this.leaseMs).toISOString(),lease_token:token
  }).eq("id",id).eq("status","QUEUED").lte("available_at",new Date(now).toISOString()).select("id").maybeSingle();
  if(claimed.error||!claimed.data)return;
  const heartbeatMs=Math.max(5000,Math.floor(this.leaseMs/3));
  const heartbeat=setInterval(()=>void this.renewLease(id,token),heartbeatMs);
  try{
   const result=await handler(payload,context);
   const{error}=await this.db.schema("kovi").from("jobs").update({status:"SUCCEEDED",result,finished_at:new Date().toISOString(),lease_until:null,lease_token:null}).eq("id",id).eq("status","RUNNING").eq("lease_token",token);
   if(error)throw new Error("Unable to persist successful KOVI job: "+error.message);
  }catch(error){
   const current=await this.getRaw(id);
   if(current?.lease_token!==token)return;
   const attempts=Number(current.attempts??1);
   const maxAttempts=Math.min(Math.max(Number(current.max_attempts??DEFAULT_MAX_ATTEMPTS),1),10);
   const message=error instanceof Error?error.message:"Unknown job error";
   if(attempts<maxAttempts){
    const retryAfterMs=Number((error as {retryAfterMs?:unknown})?.retryAfterMs);const delay=Number.isFinite(retryAfterMs)&&retryAfterMs>0?Math.min(MAX_RETRY_DELAY_MS,Math.max(1000,retryAfterMs)):Math.min(MAX_RETRY_DELAY_MS,1000*Math.pow(2,attempts));
    await this.db.schema("kovi").from("jobs").update({
     status:"QUEUED",error:message,last_error_at:new Date().toISOString(),available_at:new Date(Date.now()+delay).toISOString(),
     lease_until:null,lease_token:null,started_at:null
    }).eq("id",id).eq("status","RUNNING").eq("lease_token",token);
   }else{
    await this.db.schema("kovi").from("jobs").update({
     status:"FAILED",error:message,last_error_at:new Date().toISOString(),finished_at:new Date().toISOString(),
     lease_until:null,lease_token:null
    }).eq("id",id).eq("status","RUNNING").eq("lease_token",token);
   }
  }finally{
   clearInterval(heartbeat);
  }
 }
 private async renewLease(id:string,token:string){
  const leaseUntil=new Date(Date.now()+this.leaseMs).toISOString();
  const{error}=await this.db.schema("kovi").from("jobs").update({lease_until:leaseUntil}).eq("id",id).eq("status","RUNNING").eq("lease_token",token);
  if(error)console.error(JSON.stringify({service:"kovi-ai",event:"job_lease_renewal_error",jobId:id,error:error.message}));
 }
 private async getRaw(id:string){
  const{data,error}=await this.db.schema("kovi").from("jobs").select("*").eq("id",id).maybeSingle();
  if(error)throw new Error("Unable to load KOVI job runtime state: "+error.message);
  return data as Record<string,any>|null;
 }
 private map(row:any):KoviJobDefinition{
  return{id:row.id,type:row.type,status:row.status,workspaceId:row.workspace_id,userId:row.user_id,createdAt:row.created_at,
   ...(row.started_at?{startedAt:row.started_at}:{}),...(row.finished_at?{finishedAt:row.finished_at}:{}),
   ...(row.result!==null&&row.result!==undefined?{result:row.result}:{}),...(row.error?{error:row.error}:{})};
 }
}