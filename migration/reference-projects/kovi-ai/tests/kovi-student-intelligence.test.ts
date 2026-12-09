import { describe, expect, it } from "vitest";
import { KoviOrchestrator } from "../src/core/orchestrator/kovi-orchestrator.js";
import type { KoviContext, ToolDefinition } from "../src/core/types.js";

const studentTool={
  name:"fitness.get_student_context",
  description:"student context",
  domain:"fitness",
  requiresConfirmation:false,
  requiredPermissions:["fitness.read"],
  inputSchema:{},
  validate:(input:unknown)=>input,
  execute:async()=>({ok:true})
} as ToolDefinition;

const base=(ids:readonly string[]=[]):KoviContext=>({
  userId:"u",workspaceId:"w",conversationId:"c",roles:[],requestId:"r",explicitStudentIds:ids
});

describe("KoviOrchestrator student intelligence governance",()=>{
  it("does not expose student context without an explicit student ID",async()=>{
    let seen:string[]=[];
    const model={generate:async(_m:readonly any[],tools:readonly ToolDefinition[])=>{
      seen=tools.map(t=>t.name); return {content:"ok"};
    }};
    const registry={get:(name:string)=>name===studentTool.name?studentTool:undefined,list:()=>[studentTool]};
    const exec={execute:async()=>({})} as any;
    await new KoviOrchestrator(model,registry,exec).run([{role:"user",content:"Como está meu aluno?"}],base());
    expect(seen).not.toContain(studentTool.name);
  });

  it("exposes student context only for an explicit student ID",async()=>{
    const id="123e4567-e89b-12d3-a456-426614174000";
    let seen:string[]=[];
    const model={generate:async(_m:readonly any[],tools:readonly ToolDefinition[])=>{
      seen=tools.map(t=>t.name); return {content:"ok"};
    }};
    const registry={get:(name:string)=>name===studentTool.name?studentTool:undefined,list:()=>[studentTool]};
    const exec={execute:async()=>({})} as any;
    await new KoviOrchestrator(model,registry,exec).run([{role:"user",content:"Analise "+id}],base([id]));
    expect(seen).toContain(studentTool.name);
  });
});
