import {describe,expect,it,vi} from "vitest";
import {AgentRegistry} from "../src/application/agents/agent-registry.js";
import {AgentRouter} from "../src/application/agents/agent-router.js";
import {IntegrationRegistry} from "../src/application/integrations/integration-registry.js";
import {KoviEventBus} from "../src/application/events/kovi-event-bus.js";
import type {KoviContext} from "../src/core/types.js";
import {DockerSandboxRuntimeAdapter} from "../src/infrastructure/sandbox/docker-sandbox-runtime-adapter.js";

const eventDb={schema:()=>({from:()=>({insert:async()=>({error:null})})})};
const context: KoviContext={userId:"00000000-0000-0000-0000-000000000001",workspaceId:"00000000-0000-0000-0000-000000000002",conversationId:"00000000-0000-0000-0000-000000000003",roles:["owner"],requestId:"req-test"};

describe("KOVI runtime foundations",()=>{
 it("registers only unique enabled agents",()=>{
  const r=new AgentRegistry();r.register({id:"a",version:"1",name:"A",description:"A",capabilities:["chat"],defaultTools:[],risk:"LOW",enabled:true});expect(r.list()).toHaveLength(1);expect(()=>r.register({id:"a",version:"1",name:"A",description:"A",capabilities:[],defaultTools:[],risk:"LOW",enabled:true})).toThrow();
 });
 it("routes an enabled agent to its declared capabilities",()=>{const r=new AgentRegistry();r.register({id:"research",version:"1",name:"Research",description:"",capabilities:["research"],defaultTools:[],risk:"MEDIUM",enabled:true});const router=new AgentRouter(r,()=>undefined);expect(router.select("research",["research"]).agentId).toBe("research");expect(()=>router.select("research",["finance"])).toThrow();});
 it("registers unique integrations",()=>{
  const r=new IntegrationRegistry();r.register({id:"n8n",version:"1",name:"n8n",description:"",executor:"n8n",capabilities:["webhooks"],operations:["send"],risk:"HIGH",requiresConfirmation:true,enabled:true});expect(r.get("n8n")?.executor).toBe("n8n");
 });
 it("rejects sandbox identifiers outside the KOVI namespace",async()=>{
  const runtime=new DockerSandboxRuntimeAdapter("docker","node:22-bookworm-slim",true);
  await expect(runtime.execute(context,{projectId:context.workspaceId,workspaceId:context.workspaceId,sessionId:"postgres",environment:"DEVELOPMENT",command:"sh",args:[]})).rejects.toThrow("Invalid sandbox identifier.");
 });
 it("publishes versioned scoped events",async()=>{
  const bus=new KoviEventBus(eventDb as any);const handler=vi.fn(async()=>{});bus.subscribe("fitness.student.checked_in",handler);const e=await bus.publish(context,"fitness.student.checked_in",{studentId:"s"},2);expect(e.version).toBe(2);expect(e.workspaceId).toBe(context.workspaceId);expect(handler).toHaveBeenCalledOnce();
 });
});
