import {describe,expect,it,vi} from "vitest";
import {IntegrationRegistry} from "../src/application/integrations/integration-registry.js";
import {IntegrationService} from "../src/application/integrations/integration-service.js";
import {ApprovalService} from "../src/application/approval/approval-service.js";
import {N8nIntegrationAdapter} from "../src/application/integrations/n8n-integration-adapter.js";
import type {KoviContext} from "../src/core/types.js";
import {ConfirmationRequiredError} from "../src/core/errors.js";

const context:KoviContext={userId:"00000000-0000-0000-0000-000000000001",workspaceId:"00000000-0000-0000-0000-000000000002",conversationId:"00000000-0000-0000-0000-000000000003",roles:["owner"],requestId:"req-test"};

describe("KOVI integration governance",()=>{
 it("rejects operations outside the integration allowlist",async()=>{
  const registry=new IntegrationRegistry();
  registry.register({id:"email",version:"1",name:"Email",description:"",executor:"n8n",capabilities:["send_message"],operations:["send_message"],risk:"HIGH",requiresConfirmation:false,enabled:true});
  const adapter={execute:vi.fn()};
  const service=new IntegrationService(registry,new ApprovalService({} as any),adapter as unknown as N8nIntegrationAdapter);
  await expect(service.execute(context,"email","delete_all",{})).rejects.toThrow("not allowlisted");
  expect(adapter.execute).not.toHaveBeenCalled();
 });
 it("sends governed integration execution to n8n",async()=>{
  const registry=new IntegrationRegistry();
  registry.register({id:"email",version:"1",name:"Email",description:"",executor:"n8n",capabilities:["send_message"],operations:["send_message"],risk:"HIGH",requiresConfirmation:false,enabled:true});
  const adapter={execute:vi.fn().mockResolvedValue({executionId:"e1",integrationId:"email",operation:"send_message",status:"SUCCEEDED",workspaceId:context.workspaceId,userId:context.userId,startedAt:new Date().toISOString()})};
  const service=new IntegrationService(registry,new ApprovalService({} as any),adapter as unknown as N8nIntegrationAdapter);
  const result=await service.execute(context,"email","send_message",{to:"x"},"idem-1");
  expect(result.executionId).toBe("e1");
  expect(adapter.execute).toHaveBeenCalledWith(context,"email","send_message",{to:"x"},"idem-1");
 });
});

