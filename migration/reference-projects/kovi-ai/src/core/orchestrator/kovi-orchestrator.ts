import{ConfirmationRequiredError}from"../errors.js";import type{KoviContext,ModelMessage,ModelResponse,ToolDefinition}from"../types.js";import type{ToolExecutor}from"../tools/tool-executor.js";import type{KoviDomainToolFederation}from"../../application/gateway/kovi-domain-tool-federation.js";
export interface KoviToolRegistry{get(name:string):ToolDefinition|undefined;list():readonly ToolDefinition[]}
export type KoviOrchestrationEvent =
 | {type:"turn.started";round:number}
 | {type:"model.completed";round:number;content:string;toolCount:number}
 | {type:"tool.started";round:number;toolName:string;toolCallId:string}
 | {type:"tool.completed";round:number;toolName:string;toolCallId:string}
 | {type:"tool.confirmation_required";round:number;toolName:string;toolCallId:string;confirmationId:string}
 | {type:"turn.completed";round:number}
 | {type:"turn.failed";round:number;message:string};
export type KoviOrchestrationObserver = (event:KoviOrchestrationEvent)=>void|Promise<void>;
export class KoviOrchestrator{
 constructor(private readonly model:{generate(m:readonly ModelMessage[],t:readonly ToolDefinition[]):Promise<ModelResponse>},private readonly tools:KoviToolRegistry,private readonly exec:ToolExecutor,private readonly maxRounds=4,private readonly federation:KoviDomainToolFederation|null=null){}
 async run(messages:readonly ModelMessage[],context:KoviContext,observer?:KoviOrchestrationObserver){let work=[...messages];
  for(let r=0;r<this.maxRounds;r++){await observer?.({type:"turn.started",round:r+1});
   const scopedTools = this.tools.list().filter(t => t.name !== "fitness.get_student_context" || (context.explicitStudentIds?.length ?? 0) > 0);
   const available=context.domainIdentity?scopedTools.filter(t=>t.domain===context.domainIdentity?.domain&&context.domainIdentity.allowedTools.includes(t.name)&&t.requiredPermissions.every(p=>context.domainIdentity?.permissions.includes(p))):scopedTools;
   try{const res=await this.model.generate(work,available);await observer?.({type:"model.completed",round:r+1,content:res.content,toolCount:res.toolCalls?.length??0});if(!res.toolCalls?.length){await observer?.({type:"turn.completed",round:r+1});return res;}
    const results:ModelMessage[]=[];
    for(const call of res.toolCalls){await observer?.({type:"tool.started",round:r+1,toolName:call.name,toolCallId:call.id});
     if(call.name === "fitness.get_student_context"){const input=call.input as {studentId?:unknown};if(typeof input.studentId!=="string"||!(context.explicitStudentIds??[]).includes(input.studentId.toLowerCase())){results.push({role:"tool",content:JSON.stringify({error:"Student context lookup requires an explicit student ID from the current request or trusted domain context."}),toolCallId:call.id,toolName:call.name});await observer?.({type:"tool.completed",round:r+1,toolName:call.name,toolCallId:call.id});continue;}}
     const tool=this.tools.get(call.name);if(!tool)throw new Error("KOVI tool not found: "+call.name);
     try{const out=context.domainIdentity&&this.federation?await this.federation.execute(context.domainIdentity,call.name,call.input,context):await this.exec.execute(tool,call.input,context);results.push({role:"tool",content:JSON.stringify(out),toolCallId:call.id,toolName:call.name});await observer?.({type:"tool.completed",round:r+1,toolName:call.name,toolCallId:call.id});}
     catch(e){if(e instanceof ConfirmationRequiredError){await observer?.({type:"tool.confirmation_required",round:r+1,toolName:call.name,toolCallId:call.id,confirmationId:e.confirmationId});return{...res,confirmationRequired:{id:e.confirmationId,toolName:call.name,input:call.input,expiresAt:e.expiresAt}};}results.push({role:"tool",content:JSON.stringify({error:e instanceof Error?e.message:"Tool execution failed"}),toolCallId:call.id,toolName:call.name});await observer?.({type:"tool.completed",round:r+1,toolName:call.name,toolCallId:call.id});}}
    work=[...work,{role:"assistant",content:res.content,toolCalls:res.toolCalls},...results];
   }catch(e){const message=e instanceof Error?e.message:"KOVI orchestration failed.";await observer?.({type:"turn.failed",round:r+1,message});throw e;}
  }
  throw new Error("Maximum tool rounds exceeded.");
 }
}