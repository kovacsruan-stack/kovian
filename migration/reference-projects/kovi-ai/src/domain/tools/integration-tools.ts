import type {ToolDefinition} from "../../core/types.js";
import type {IntegrationService} from "../../application/integrations/integration-service.js";
import {ValidationError} from "../../core/errors.js";

interface IntegrationInput { integrationId:string; operation:string; input:unknown; idempotencyKey?:string; }

export function createIntegrationTools(service:IntegrationService):ToolDefinition<IntegrationInput,unknown>[] {
 return [{
  name:"integration.execute",
  description:"Execute an allowlisted external integration through the governed KOVI integration runtime.",
  domain:"integration",
  requiresConfirmation:true,
  requiredPermissions:["integration.execute"],
  requiredApiScope:"integrations:execute",
  inputSchema:{type:"object"},
  validate(input:unknown){
   if(!input||typeof input!=="object")throw new ValidationError("Integration input must be an object.");
   const v=input as Record<string,unknown>;
   if(typeof v.integrationId!=="string"||typeof v.operation!=="string")throw new ValidationError("integrationId and operation are required.");
   return typeof v.idempotencyKey==="string"?{integrationId:v.integrationId,operation:v.operation,input:v.input,idempotencyKey:v.idempotencyKey}:{integrationId:v.integrationId,operation:v.operation,input:v.input};
  },
  execute(input,context){return service.execute(context,input.integrationId,input.operation,input.input,input.idempotencyKey);}
 }];
}
