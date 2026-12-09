import {execFile} from "node:child_process";
import {promisify} from "node:util";
const exec=promisify(execFile);
export type ValidationCheckKind="health"|"install"|"typecheck"|"lint"|"unit"|"integration"|"build"|"security"|"smoke"|"contract";
export interface ValidationProject{id:string;name:string;root:string;commands?:Partial<Record<ValidationCheckKind,string[]>>;healthUrl?:string}
export interface ValidationCheckResult{projectId:string;projectName:string;kind:ValidationCheckKind;ok:boolean;durationMs:number;output?:string;error?:string}
export interface ValidationRunResult{runId:string;status:"PASSED"|"FAILED";startedAt:string;finishedAt:string;checks:ValidationCheckResult[]}
export class ValidationEngineService{
 async run(project:ValidationProject):Promise<ValidationRunResult>{
  const runId="validation-"+Date.now()+"-"+Math.random().toString(36).slice(2,8);const startedAt=new Date().toISOString();const checks:ValidationCheckResult[]=[];
  const commands=project.commands??{install:["npm","ci"],typecheck:["npm","run","typecheck"],lint:["npm","run","lint"],unit:["npm","test","--","--run"],build:["npm","run","build"]};
  for(const [kind,command] of Object.entries(commands) as [ValidationCheckKind,string[]][]){const started=Date.now();try{
   if(kind==="health"&&project.healthUrl){const response=await fetch(project.healthUrl,{signal:AbortSignal.timeout(10000)});if(!response.ok)throw new Error("HTTP "+response.status);checks.push({projectId:project.id,projectName:project.name,kind,ok:true,durationMs:Date.now()-started,output:"HTTP "+response.status});continue}
   if(!command?.length)continue;const [bin,...args]=command;if(!bin)continue;const result=await exec(bin,args,{cwd:project.root,timeout:600000,maxBuffer:10*1024*1024});checks.push({projectId:project.id,projectName:project.name,kind,ok:true,durationMs:Date.now()-started,output:(result.stdout+result.stderr).slice(-10000)});
  }catch(error){checks.push({projectId:project.id,projectName:project.name,kind,ok:false,durationMs:Date.now()-started,error:error instanceof Error?error.message:String(error)})}}
  const finishedAt=new Date().toISOString();return{runId,status:checks.every(c=>c.ok)?"PASSED":"FAILED",startedAt,finishedAt,checks}
 }
}
