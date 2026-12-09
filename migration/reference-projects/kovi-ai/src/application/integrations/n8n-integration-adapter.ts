import {randomUUID} from "node:crypto";
import type {KoviContext} from "../../core/types.js";
import type {KoviIntegrationExecution} from "../../core/contracts/kovi-platform.js";
import {ValidationError} from "../../core/errors.js";

export interface N8nAdapterOptions { baseUrl?:string; apiKey?:string; timeoutMs?:number; }

export class N8nIntegrationAdapter {
 constructor(private readonly options:N8nAdapterOptions) {}
 configured(){return Boolean(this.options.baseUrl&&this.options.apiKey);}
 async execute(context:KoviContext,integrationId:string,operation:string,input:unknown,idempotencyKey?:string):Promise<KoviIntegrationExecution>{
  if(!this.options.baseUrl||!this.options.apiKey)throw new ValidationError("n8n integration is not configured.");
  const executionId=randomUUID();const effectiveIdempotencyKey=idempotencyKey??executionId;const startedAt=new Date().toISOString();
  let response:Response|undefined;let body="";let lastError:unknown;
  for(let attempt=0;attempt<3;attempt++){
   const controller=new AbortController();const timer=setTimeout(()=>controller.abort(),this.options.timeoutMs??30000);
   try{
    response=await fetch(new URL("/webhook/kovi/"+encodeURIComponent(integrationId),this.options.baseUrl),{
     method:"POST",
     headers:{"content-type":"application/json","authorization":"Bearer "+this.options.apiKey,"x-kovi-execution-id":executionId,"x-kovi-workspace-id":context.workspaceId,"x-kovi-user-id":context.userId,"x-kovi-request-id":context.requestId,"idempotency-key":effectiveIdempotencyKey},
     body:JSON.stringify({integrationId,operation,input,executionId}),signal:controller.signal
    });
    body=await response.text();
    if(response.ok)break;
    if(response.status<500&&response.status!==429)break;
    if(!effectiveIdempotencyKey)break;
   }catch(error){lastError=error;if(!effectiveIdempotencyKey)break;}
   finally{clearTimeout(timer);}
   await new Promise(resolve=>setTimeout(resolve,500*(attempt+1)));
  }
  if(!response?.ok)throw new Error(lastError instanceof Error?lastError.message:"n8n returned HTTP "+(response?.status??0)+(body?": "+body.slice(0,500):""));
  let parsed:Record<string,unknown>={};try{parsed=body?JSON.parse(body) as Record<string,unknown>:{};}catch{parsed={raw:body};}
  return{executionId,integrationId,operation,status:"SUCCEEDED",workspaceId:context.workspaceId,userId:context.userId,startedAt,finishedAt:new Date().toISOString(),...(typeof parsed.executionId==="string"?{externalExecutionId:parsed.executionId}:{})};
 }
}
