import { z } from "zod";
import type { ToolDefinition } from "../../core/types.js";
import type { PricingService } from "../../application/pricing/pricing-service.js";

const input=z.object({
 title:z.string().min(1).max(300),
 projectId:z.string().uuid().optional(),
 currency:z.string().length(3).optional(),
 model:z.enum(["FIXED","HOURLY","MILESTONE","SUBSCRIPTION","IMPLEMENTATION_SUPPORT","USAGE","HYBRID","RETAINER","MAINTENANCE","SAAS"]).optional(),
 disciplines:z.array(z.object({name:z.string().min(1).max(200),hours:z.number().min(0),costRate:z.number().min(0),billRate:z.number().min(0).optional()})).min(1).max(100),
 directCosts:z.number().min(0).optional(),
 recurringCosts:z.number().min(0).optional(),
 contingencyPct:z.number().min(0).max(95).optional(),
 minimumMarginPct:z.number().min(0).max(95).optional(),
 targetMarginPct:z.number().min(0).max(95).optional(),
 premiumMarginPct:z.number().min(0).max(95).optional(),
 urgencyMultiplier:z.number().positive().max(10).optional(),
 strategicMultiplier:z.number().positive().max(10).optional(),
 supportMonthly:z.number().min(0).optional(),
 durationWeeks:z.number().positive().max(520).optional(),
 assumptions:z.array(z.string().max(1000)).max(50).optional(),
 exclusions:z.array(z.string().max(1000)).max(50).optional()
});
export function createPricingTools(pricing:PricingService):ToolDefinition[]{return[
{name:"pricing.calculate",description:"Calculate transparent minimum, target and premium prices for a service or software project from effort, costs, risk and margin assumptions.",domain:"development",requiresConfirmation:false,requiredPermissions:["development.read"],requiredApiScope:"dev:read",inputSchema:{type:"object",properties:{title:{type:"string"},projectId:{type:"string"},currency:{type:"string"},model:{type:"string"},disciplines:{type:"array"},directCosts:{type:"number"},recurringCosts:{type:"number"},contingencyPct:{type:"number"},minimumMarginPct:{type:"number"},targetMarginPct:{type:"number"},premiumMarginPct:{type:"number"},urgencyMultiplier:{type:"number"},strategicMultiplier:{type:"number"},supportMonthly:{type:"number"},durationWeeks:{type:"number"},assumptions:{type:"array"},exclusions:{type:"array"}},required:["title","disciplines"],additionalProperties:false},validate:i=>input.parse(i),execute:(i,c)=>pricing.scenarios(c,i)},
{name:"pricing.create_quote",description:"Persist a governed commercial pricing quote for a project or service.",domain:"development",requiresConfirmation:true,requiredPermissions:["development.write"],requiredApiScope:"dev:write",inputSchema:{type:"object",properties:{title:{type:"string"},projectId:{type:"string"},currency:{type:"string"},model:{type:"string"},disciplines:{type:"array"},directCosts:{type:"number"},recurringCosts:{type:"number"},contingencyPct:{type:"number"},minimumMarginPct:{type:"number"},targetMarginPct:{type:"number"},premiumMarginPct:{type:"number"},urgencyMultiplier:{type:"number"},strategicMultiplier:{type:"number"},supportMonthly:{type:"number"},durationWeeks:{type:"number"},assumptions:{type:"array"},exclusions:{type:"array"}},required:["title","disciplines"],additionalProperties:false},validate:i=>input.parse(i),execute:(i,c)=>pricing.quote(c,i)},
{name:"pricing.generate_proposal",description:"Turn a persisted pricing quote into a client-ready commercial proposal draft.",domain:"development",requiresConfirmation:true,requiredPermissions:["development.write"],requiredApiScope:"dev:write",inputSchema:{type:"object",properties:{quoteId:{type:"string",format:"uuid"}},required:["quoteId"],additionalProperties:false},validate:i=>z.object({quoteId:z.uuid()}).parse(i),execute:(i,c)=>pricing.generateProposal(c,i.quoteId)},
{name:"pricing.transition_quote",description:"Accept, reject or expire a governed commercial quote.",domain:"development",requiresConfirmation:true,requiredPermissions:["development.write"],requiredApiScope:"dev:write",inputSchema:{type:"object",properties:{quoteId:{type:"string",format:"uuid"},status:{type:"string"}},required:["quoteId","status"],additionalProperties:false},validate:i=>z.object({quoteId:z.uuid(),status:z.enum(["ACCEPTED","REJECTED","EXPIRED"])}).parse(i),execute:(i,c)=>pricing.transition(c,i.quoteId,i.status)},
{name:"pricing.record_outcome",description:"Record actual project delivery results so future KOVI estimates can learn from estimate-versus-actual variance.",domain:"development",requiresConfirmation:false,requiredPermissions:["development.write"],requiredApiScope:"dev:write",inputSchema:{type:"object",properties:{quoteId:{type:"string",format:"uuid"},actualHours:{type:"number"},actualCost:{type:"number"},actualDurationWeeks:{type:"number"},closedPrice:{type:"number"},changeRequestCount:{type:"integer"},supportHours:{type:"number"},notes:{type:"string"}},required:["quoteId","actualHours","actualCost"],additionalProperties:false},validate:i=>z.object({quoteId:z.uuid(),actualHours:z.number().min(0),actualCost:z.number().min(0),actualDurationWeeks:z.number().min(0).optional(),closedPrice:z.number().min(0).optional(),changeRequestCount:z.number().int().min(0).optional(),supportHours:z.number().min(0).optional(),notes:z.string().max(5000).optional()}).parse(i),execute:(i,c)=>pricing.recordOutcome(c,i.quoteId,i)}
] as ToolDefinition[]}
