import{z}from"zod";
import type{KoviContext,ToolDefinition}from"../../core/types.js";
import{CommercialService}from"../../application/commercial/commercial-service.js";

const uuid=z.uuid();
const stream=z.string().min(1).max(160);

export function createCommercialTools(service:CommercialService):ToolDefinition[]{
 return[
  {name:"commercial.grant_entitlement",description:"Grant or update a versioned commercial entitlement for a governed workspace subject.",domain:"commercial",requiresConfirmation:true,requiredPermissions:["commercial.write"],requiredApiScope:"commercial:write",inputSchema:{type:"object"},validate:i=>z.object({subjectId:uuid.optional(),streamId:stream,entitlementKey:z.string().min(1).max(160),quantity:z.number().min(0).optional(),limits:z.record(z.string(),z.unknown()).optional(),startsAt:z.string().datetime().optional(),expiresAt:z.string().datetime().optional(),metadata:z.record(z.string(),z.unknown()).optional()}).parse(i),execute:(i,c)=>service.grantEntitlement(c,i)},
  {name:"commercial.list_entitlements",description:"List active and historical commercial entitlements.",domain:"commercial",requiresConfirmation:false,requiredPermissions:["commercial.read"],requiredApiScope:"commercial:read",inputSchema:{type:"object"},validate:i=>z.object({subjectId:uuid.optional()}).parse(i),execute:(i,c)=>service.listEntitlements(c,i.subjectId)},
  {name:"commercial.record_usage",description:"Record attributable metered usage for any canonical monetization stream.",domain:"commercial",requiresConfirmation:false,requiredPermissions:["commercial.write"],requiredApiScope:"commercial:write",inputSchema:{type:"object"},validate:i=>z.object({subjectId:uuid.optional(),streamId:stream,meter:z.string().min(1).max(120),quantity:z.number().positive().optional(),unit:z.string().max(40).optional(),estimatedCost:z.number().min(0).optional(),currency:z.string().regex(/^[A-Z]{3}$/).optional(),metadata:z.record(z.string(),z.unknown()).optional()}).parse(i),execute:(i,c)=>service.recordUsage(c,i)},
  {name:"commercial.record_revenue",description:"Record a commercial revenue event for downstream financial accounting and reconciliation.",domain:"commercial",requiresConfirmation:true,requiredPermissions:["commercial.write"],requiredApiScope:"commercial:write",inputSchema:{type:"object"},validate:i=>z.object({subjectId:uuid.optional(),streamId:stream,eventType:z.string().min(1).max(120),grossAmount:z.number().min(0),feeAmount:z.number().min(0).optional(),currency:z.string().regex(/^[A-Z]{3}$/),externalReference:z.string().max(240).optional(),metadata:z.record(z.string(),z.unknown()).optional()}).parse(i),execute:(i,c)=>service.recordRevenue(c,i)},
  {name:"commercial.summary",description:"Summarize metered usage and revenue events by monetization stream.",domain:"commercial",requiresConfirmation:false,requiredPermissions:["commercial.read"],requiredApiScope:"commercial:read",inputSchema:{type:"object"},validate:i=>z.object({days:z.number().int().min(1).max(365).default(30)}).parse(i),execute:(i,c)=>service.summary(c,i.days)}
 ] as ToolDefinition[];
}
