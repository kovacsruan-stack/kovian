import { z } from "zod";
import type { KoviContext, ToolDefinition } from "../../core/types.js";

export interface DomainToolDependencies {
  fitness: FitnessPort;
  finance: FinancePort;
  business: BusinessPort;
}
export interface FitnessPort {
  getStudent(input:{studentId:string}, context:KoviContext):Promise<unknown>;
  listStudents(input:{search?:string;limit:number}, context:KoviContext):Promise<unknown>;
  getProgress(input:{studentId:string;from?:string;to?:string}, context:KoviContext):Promise<unknown>;
  getStudentContext(input:{studentId:string;days:number}, context:KoviContext):Promise<unknown>;
  getActionCatalog(input:{studentId:string}, context:KoviContext):Promise<unknown>;
}
export interface FinancePort {
  listAccounts(input:{}, context:KoviContext):Promise<unknown>;
  getBalance(input:{accountId?:string}, context:KoviContext):Promise<unknown>;
  listTransactions(input:{from?:string;to?:string;limit:number}, context:KoviContext):Promise<unknown>;
  getRevenue(input:{from:string;to:string}, context:KoviContext):Promise<unknown>;
  getContext(input:{from:string;to:string}, context:KoviContext):Promise<unknown>;
  getContextSummary(input:{from:string;to:string}, context:KoviContext):Promise<unknown>;
  getForecast(input:{from:string;days:number}, context:KoviContext):Promise<unknown>;
  getRisk(input:{}, context:KoviContext):Promise<unknown>;
  getCashFlow(input:{from:string;to:string}, context:KoviContext):Promise<unknown>;
}
export interface BusinessPort {
  getMetrics(input:{from?:string;to?:string}, context:KoviContext):Promise<unknown>;
  listCustomers(input:{search?:string;limit:number}, context:KoviContext):Promise<unknown>;
  getSales(input:{from?:string;to?:string;limit:number}, context:KoviContext):Promise<unknown>;
}

const uuid=z.uuid();
const date=z.string().date();
type ToolInput<TInput,TOutput> = Omit<ToolDefinition<TInput,TOutput>,"validate"> & { validate(input:unknown):TInput };
function defineTool<TInput,TOutput>(definition:ToolInput<TInput,TOutput>):ToolDefinition<TInput,TOutput>{return definition;}

export function createDomainTools(deps:DomainToolDependencies):ToolDefinition[]{
  return [
    defineTool({name:"fitness.get_student",description:"Retrieve a fitness student's profile and current status.",domain:"fitness",requiresConfirmation:false,requiredPermissions:["fitness.read"],inputSchema:{type:"object",properties:{studentId:{type:"string",format:"uuid"}},required:["studentId"],additionalProperties:false},validate:(input)=>z.object({studentId:uuid}).parse(input),execute:(input,ctx)=>deps.fitness.getStudent(input,ctx)}),
    defineTool({name:"fitness.list_students",description:"List fitness students accessible in the current workspace.",domain:"fitness",requiresConfirmation:false,requiredPermissions:["fitness.read"],inputSchema:{type:"object",properties:{search:{type:"string"},limit:{type:"integer",minimum:1,maximum:50}},required:["limit"],additionalProperties:false},validate:(input)=>z.object({search:z.string().max(100).optional(),limit:z.number().int().min(1).max(50).default(20)}).parse(input),execute:(input,ctx)=>deps.fitness.listStudents(input,ctx)}),
    defineTool({name:"fitness.get_student_context",description:"Build a read-only, domain-owned student context bundle from the student profile and recent progress records. Use this as the primary Fitness context for KOVI reasoning.",domain:"fitness",requiresConfirmation:false,requiredPermissions:["fitness.read"],inputSchema:{type:"object",properties:{studentId:{type:"string",format:"uuid"},days:{type:"integer",minimum:1,maximum:180}},required:["studentId"],additionalProperties:false},validate:(input)=>z.object({studentId:uuid,days:z.number().int().min(1).max(180).default(28)}).parse(input),execute:(input,ctx)=>deps.fitness.getStudentContext(input,ctx)}),
    defineTool({name:"fitness.get_action_catalog",description:"Retrieve the Fitness-owned action catalog available for an authorized student context. Read-only metadata; actual mutations remain governed by Fitness approval and action controls.",domain:"fitness",requiresConfirmation:false,requiredPermissions:["fitness.read"],inputSchema:{type:"object",properties:{studentId:{type:"string",format:"uuid"}},required:["studentId"],additionalProperties:false},validate:(input)=>z.object({studentId:uuid}).parse(input),execute:(input,ctx)=>deps.fitness.getActionCatalog(input,ctx)}),
    defineTool({name:"fitness.get_progress",description:"Retrieve a student's progress records for an optional date range.",domain:"fitness",requiresConfirmation:false,requiredPermissions:["fitness.read"],inputSchema:{type:"object",properties:{studentId:{type:"string",format:"uuid"},from:{type:"string",format:"date"},to:{type:"string",format:"date"}},required:["studentId"],additionalProperties:false},validate:(input)=>z.object({studentId:uuid,from:date.optional(),to:date.optional()}).parse(input),execute:(input,ctx)=>deps.fitness.getProgress(input,ctx)}),
    defineTool({name:"finance.list_accounts",description:"List the current finance accounts available to the authenticated user. Read-only domain data.",domain:"finance",requiresConfirmation:false,requiredPermissions:["finance.read"],inputSchema:{type:"object",properties:{},additionalProperties:false},validate:(input)=>z.object({}).parse(input),execute:(input,ctx)=>deps.finance.listAccounts(input,ctx)}),
    defineTool({name:"finance.get_balance",description:"Retrieve the current balance of an authorized finance account.",domain:"finance",requiresConfirmation:false,requiredPermissions:["finance.read"],inputSchema:{type:"object",properties:{accountId:{type:"string",format:"uuid"}},additionalProperties:false},validate:(input)=>z.object({accountId:uuid.optional()}).parse(input),execute:(input,ctx)=>deps.finance.getBalance(input,ctx)}),
    defineTool({name:"finance.list_transactions",description:"List authorized financial transactions in an optional date range.",domain:"finance",requiresConfirmation:false,requiredPermissions:["finance.read"],inputSchema:{type:"object",properties:{from:{type:"string",format:"date"},to:{type:"string",format:"date"},limit:{type:"integer",minimum:1,maximum:100}},required:["limit"],additionalProperties:false},validate:(input)=>z.object({from:date.optional(),to:date.optional(),limit:z.number().int().min(1).max(100).default(50)}).parse(input),execute:(input,ctx)=>deps.finance.listTransactions(input,ctx)}),
    defineTool({name:"finance.get_revenue",description:"Retrieve revenue totals for a date range.",domain:"finance",requiresConfirmation:false,requiredPermissions:["finance.read"],inputSchema:{type:"object",properties:{from:{type:"string",format:"date"},to:{type:"string",format:"date"}},required:["from","to"],additionalProperties:false},validate:(input)=>z.object({from:date,to:date}).parse(input),execute:(input,ctx)=>deps.finance.getRevenue(input,ctx)}),
    defineTool({name:"finance.get_context",description:"Retrieve a bounded read-only financial context bundle for KOVI reasoning.",domain:"finance",requiresConfirmation:false,requiredPermissions:["finance.read"],inputSchema:{type:"object",properties:{from:{type:"string",format:"date"},to:{type:"string",format:"date"}},required:["from","to"],additionalProperties:false},validate:(input)=>z.object({from:date,to:date}).parse(input),execute:(input,ctx)=>deps.finance.getContext(input,ctx)}),
    defineTool({name:"finance.get_context_summary",description:"Retrieve a compact bounded financial context summary for KOVI reasoning.",domain:"finance",requiresConfirmation:false,requiredPermissions:["finance.read"],inputSchema:{type:"object",properties:{from:{type:"string",format:"date"},to:{type:"string",format:"date"}},required:["from","to"],additionalProperties:false},validate:(input)=>z.object({from:date,to:date}).parse(input),execute:(input,ctx)=>deps.finance.getContextSummary(input,ctx)}),
    defineTool({name:"finance.get_forecast",description:"Retrieve a bounded read-only cash forecast from the Finance domain.",domain:"finance",requiresConfirmation:false,requiredPermissions:["finance.read"],inputSchema:{type:"object",properties:{from:{type:"string",format:"date"},days:{type:"integer",minimum:1,maximum:365}},required:["from"],additionalProperties:false},validate:(input)=>z.object({from:date,days:z.number().int().min(1).max(365).default(30)}).parse(input),execute:(input,ctx)=>deps.finance.getForecast(input,ctx)}),
    defineTool({name:"finance.get_risk",description:"Retrieve the Finance domain's bounded financial risk signal. This is read-only and domain-owned.",domain:"finance",requiresConfirmation:false,requiredPermissions:["finance.read"],inputSchema:{type:"object",properties:{},additionalProperties:false},validate:(input)=>z.object({}).parse(input),execute:(input,ctx)=>deps.finance.getRisk(input,ctx)}),
    defineTool({name:"finance.get_cash_flow",description:"Retrieve bounded daily net cash-flow points for a date range.",domain:"finance",requiresConfirmation:false,requiredPermissions:["finance.read"],inputSchema:{type:"object",properties:{from:{type:"string",format:"date"},to:{type:"string",format:"date"}},required:["from","to"],additionalProperties:false},validate:(input)=>z.object({from:date,to:date}).parse(input),execute:(input,ctx)=>deps.finance.getCashFlow(input,ctx)}),
    defineTool({name:"business.get_metrics",description:"Retrieve business KPIs for the current workspace and optional date range.",domain:"business",requiresConfirmation:false,requiredPermissions:["business.read"],inputSchema:{type:"object",properties:{from:{type:"string",format:"date"},to:{type:"string",format:"date"}},required:["from","to"],additionalProperties:false},validate:(input)=>z.object({from:date.optional(),to:date.optional()}).parse(input),execute:(input,ctx)=>deps.business.getMetrics(input,ctx)}),
    defineTool({name:"business.list_customers",description:"List customers accessible in the current business workspace.",domain:"business",requiresConfirmation:false,requiredPermissions:["business.read"],inputSchema:{type:"object",properties:{search:{type:"string"},limit:{type:"integer",minimum:1,maximum:50}},required:["limit"],additionalProperties:false},validate:(input)=>z.object({search:z.string().max(100).optional(),limit:z.number().int().min(1).max(50).default(20)}).parse(input),execute:(input,ctx)=>deps.business.listCustomers(input,ctx)}),
    defineTool({name:"business.get_sales",description:"Retrieve sales records for an optional date range.",domain:"business",requiresConfirmation:false,requiredPermissions:["business.read"],inputSchema:{type:"object",properties:{from:{type:"string",format:"date"},to:{type:"string",format:"date"},limit:{type:"integer",minimum:1,maximum:100}},required:["limit"],additionalProperties:false},validate:(input)=>z.object({from:date.optional(),to:date.optional(),limit:z.number().int().min(1).max(100).default(50)}).parse(input),execute:(input,ctx)=>deps.business.getSales(input,ctx)})
  ];
}
