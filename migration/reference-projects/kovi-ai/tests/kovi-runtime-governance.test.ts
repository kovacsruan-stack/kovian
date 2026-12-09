import {describe,it,expect} from "vitest";
import {AgentRegistry} from "../src/application/agents/agent-registry.js";
import {IntegrationRegistry} from "../src/application/integrations/integration-registry.js";
import {ApprovalService} from "../src/application/approval/approval-service.js";
import {KoviEventBus} from "../src/application/events/kovi-event-bus.js";

const context={userId:"00000000-0000-0000-0000-000000000001",workspaceId:"00000000-0000-0000-0000-000000000002",conversationId:"00000000-0000-0000-0000-000000000003",roles:[],requestId:"req-1"} as const;
const db={schema:()=>({from:()=>({insert:async()=>({error:null}),select:()=>({eq:()=>({eq:()=>({eq:()=>({maybeSingle:async()=>({data:{status:"PENDING"},error:null})})})})})})})};
describe("KOVI runtime governance",()=>{
 it("registers and lists agents",()=>{const r=new AgentRegistry();r.register({id:"a",version:"1",name:"A",description:"A",capabilities:["x"],defaultTools:[],risk:"LOW",enabled:true});expect(r.list().map(x=>x.id)).toEqual(["a"]);});
 it("registers integrations without duplicates",()=>{const r=new IntegrationRegistry();r.register({id:"n8n",version:"1",name:"n8n",description:"",executor:"n8n",capabilities:["webhook"],operations:["send"],risk:"HIGH",requiresConfirmation:true,enabled:true});expect(()=>r.register({id:"n8n",version:"1",name:"n8n",description:"",executor:"n8n",capabilities:[],operations:[],risk:"HIGH",requiresConfirmation:true,enabled:true})).toThrow();});
 it("requires explicit approval for pending high-risk operations",async()=>{const a=new ApprovalService(db as any);await expect(a.request(context,"n8n:send",{},"HIGH")).rejects.toThrow(/confirmation/i);});
 it("publishes versioned events with tenant and correlation scope",async()=>{const b=new KoviEventBus(db as any);let received:any;b.subscribe("fitness.student.checked_in",async e=>{received=e});const event=await b.publish(context,"fitness.student.checked_in",{studentId:"s"},2);expect(event.version).toBe(2);expect(event.workspaceId).toBe(context.workspaceId);expect(event.correlationId).toBe(context.requestId);expect(received?.payload.studentId).toBe("s");});
});
