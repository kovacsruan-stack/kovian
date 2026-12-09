import type { SupabaseClient } from "@supabase/supabase-js";
import { AuthorizationError, ValidationError } from "../../core/errors.js";
import type { KoviContext } from "../../core/types.js";

export type PricingModel = "FIXED"|"HOURLY"|"MILESTONE"|"SUBSCRIPTION"|"IMPLEMENTATION_SUPPORT"|"USAGE"|"HYBRID"|"RETAINER"|"MAINTENANCE"|"SAAS";
export type PricingScenario = "CONSERVATIVE"|"TARGET"|"PREMIUM"|"REDUCED_SCOPE"|"ACCELERATED"|"RECURRING";
type Discipline = { name:string; hours:number; costRate:number; billRate?:number };
type PricingInput = { projectId?:string; title:string; currency?:string; model?:PricingModel; disciplines:Discipline[]; directCosts?:number; recurringCosts?:number; contingencyPct?:number; minimumMarginPct?:number; targetMarginPct?:number; premiumMarginPct?:number; urgencyMultiplier?:number; strategicMultiplier?:number; supportMonthly?:number; durationWeeks?:number; assumptions?:string[]; exclusions?:string[] };

const money=(n:number)=>Math.round(n*100)/100;
const pct=(n:number|undefined,fallback:number)=>n!==undefined&&Number.isFinite(n)?Math.min(Math.max(n,0),95):fallback;
const positive=(n:number|undefined,fallback=0)=>n!==undefined&&Number.isFinite(n)&&n>=0?n:fallback;

export class PricingService {
 constructor(private readonly db:SupabaseClient){}
 private async member(c:KoviContext,write=false){
  const {data,error}=await this.db.schema("kovi").from("workspace_members").select("role").eq("workspace_id",c.workspaceId).eq("user_id",c.userId);
  if(error) throw new Error("Unable to load pricing permissions: "+error.message);
  const roles=(data??[]).map(x=>String(x.role));
  if(!roles.length) throw new AuthorizationError("Workspace membership required.");
  if(write&&!roles.some(x=>["owner","admin","manager"].includes(x))) throw new AuthorizationError("Pricing management requires owner, admin or manager access.");
 }
 private calculate(input:PricingInput){
  if(!input.title.trim()) throw new ValidationError("Pricing title is required.");
  const currency=(input.currency??"BRL").toUpperCase();
  if(!/^[A-Z]{3}$/.test(currency)) throw new ValidationError("Currency must use an ISO-style three-letter code.");
  if(!input.disciplines.length) throw new ValidationError("At least one delivery discipline is required.");
  for(const d of input.disciplines){
   if(!d.name.trim()||!Number.isFinite(d.hours)||d.hours<0||!Number.isFinite(d.costRate)||d.costRate<0) throw new ValidationError("Each pricing discipline must have valid non-negative hours and cost rate.");
   if(d.billRate!==undefined&&(!Number.isFinite(d.billRate)||d.billRate<0)) throw new ValidationError("Billing rates must be non-negative.");
  }
  const labor=input.disciplines.reduce((s,d)=>s+d.hours*d.costRate,0);
  const direct=positive(input.directCosts), recurring=positive(input.recurringCosts);
  const contingencyPct=pct(input.contingencyPct,10), minMargin=pct(input.minimumMarginPct,25), targetMargin=pct(input.targetMarginPct,40), premiumMargin=pct(input.premiumMarginPct,55);
  const urgency=Number.isFinite(input.urgencyMultiplier)&&input.urgencyMultiplier!>0?input.urgencyMultiplier!:1;
  const strategic=Number.isFinite(input.strategicMultiplier)&&input.strategicMultiplier!>0?input.strategicMultiplier!:1;
  const subtotal=labor+direct, contingency=subtotal*(contingencyPct/100), deliveryCost=subtotal+contingency, multiplier=urgency*strategic;
  const priceForMargin=(margin:number)=>money((deliveryCost/(1-margin/100))*multiplier);
  const totalHours=input.disciplines.reduce((s,d)=>s+d.hours,0);
  return {currency,model:input.model??"FIXED",laborCost:money(labor),directCosts:money(direct),recurringCosts:money(recurring),contingencyPct,contingency:money(contingency),deliveryCost:money(deliveryCost),urgencyMultiplier:urgency,strategicMultiplier:strategic,totalHours:money(totalHours),weeklyHours:input.durationWeeks&&input.durationWeeks>0?money(totalHours/input.durationWeeks):null,minimumPrice:priceForMargin(minMargin),targetPrice:priceForMargin(targetMargin),premiumPrice:priceForMargin(premiumMargin),monthlySupport:money(positive(input.supportMonthly)),margins:{minimum:minMargin,target:targetMargin,premium:premiumMargin},assumptions:input.assumptions??[],exclusions:input.exclusions??[]};
 }
 async quote(c:KoviContext,input:PricingInput){
  await this.member(c,true);
  if(input.projectId){const {data,error}=await this.db.schema("kovi").from("projects").select("id").eq("id",input.projectId).eq("workspace_id",c.workspaceId).maybeSingle();if(error)throw new Error("Unable to validate pricing project: "+error.message);if(!data)throw new ValidationError("Project not found.");}
  const calculation=this.calculate(input);
  const {data:quote,error}=await this.db.schema("kovi").from("pricing_quotes").insert({workspace_id:c.workspaceId,project_id:input.projectId??null,created_by:c.userId,title:input.title.trim(),currency:calculation.currency,model:calculation.model,input,calculation,status:"DRAFT"}).select("*").single();
  if(error)throw new Error("Unable to create pricing quote: "+error.message);
  const lines=input.disciplines.map(d=>({quote_id:quote.id,workspace_id:c.workspaceId,name:d.name.trim(),hours:d.hours,cost_rate:d.costRate,bill_rate:d.billRate??null}));
  if(lines.length){const {error:lineError}=await this.db.schema("kovi").from("pricing_quote_lines").insert(lines);if(lineError)throw new Error("Unable to record pricing lines: "+lineError.message);}
  return {...quote,calculation};
 }
 async get(c:KoviContext,id:string){await this.member(c);const {data,error}=await this.db.schema("kovi").from("pricing_quotes").select("*").eq("id",id).eq("workspace_id",c.workspaceId).maybeSingle();if(error)throw new Error("Unable to load pricing quote: "+error.message);if(!data)throw new ValidationError("Pricing quote not found.");return data;}
 async list(c:KoviContext,limit=50,projectId?:string){await this.member(c);let q=this.db.schema("kovi").from("pricing_quotes").select("id,project_id,title,currency,model,calculation,status,created_at,updated_at").eq("workspace_id",c.workspaceId).order("updated_at",{ascending:false}).limit(Math.min(Math.max(limit,1),100));if(projectId)q=q.eq("project_id",projectId);const {data,error}=await q;if(error)throw new Error("Unable to list pricing quotes: "+error.message);return data??[];}
 async scenarios(c:KoviContext,input:PricingInput){await this.member(c);const base=this.calculate(input);return(["CONSERVATIVE","TARGET","PREMIUM","REDUCED_SCOPE","ACCELERATED","RECURRING"] as PricingScenario[]).map(s=>s==="CONSERVATIVE"?{scenario:s,price:base.minimumPrice,description:"Lower commercial margin with the defined delivery scope."}:s==="TARGET"?{scenario:s,price:base.targetPrice,description:"Target commercial scenario using the configured margin."}:s==="PREMIUM"?{scenario:s,price:base.premiumPrice,description:"Premium scenario with higher margin and risk absorption."}:s==="REDUCED_SCOPE"?{scenario:s,price:money(base.targetPrice*0.72),description:"Indicative reduced-scope package; scope must be reduced before proposal acceptance."}:s==="ACCELERATED"?{scenario:s,price:money(base.targetPrice*1.2),description:"Indicative accelerated delivery scenario with additional delivery pressure."}:{scenario:s,price:base.targetPrice,monthly:base.monthlySupport,description:"Target implementation plus recurring support/operation."});}
 async generateProposal(c:KoviContext,id:string){
  await this.member(c,true);const quote=await this.get(c,id);
  const proposal={title:quote.title,currency:quote.currency,model:quote.model,summary:"Commercial proposal generated from the governed KOVI pricing calculation.",pricing:quote.calculation,terms:{payment:["40% at approval","30% at milestone acceptance","30% before production delivery"],changeRequests:"Changes outside the approved scope require a new estimate.",support:quote.calculation.monthlySupport>0?"Recurring support: "+quote.currency+" "+quote.calculation.monthlySupport+"/month":"Support priced separately."},generatedAt:new Date().toISOString()};
  const {data,error}=await this.db.schema("kovi").from("pricing_quotes").update({proposal,status:"PROPOSED",updated_at:new Date().toISOString()}).eq("id",id).eq("workspace_id",c.workspaceId).select("*").single();
  if(error)throw new Error("Unable to save commercial proposal: "+error.message);return {...data,proposal};
 }
 async transition(c:KoviContext,id:string,status:"ACCEPTED"|"REJECTED"|"EXPIRED"){
  await this.member(c,true);
  const quote=await this.get(c,id);
  if(status==="ACCEPTED"&&quote.status!=="PROPOSED")throw new ValidationError("Only proposed quotes can be accepted.");
  if(status==="REJECTED"&&quote.status!=="PROPOSED")throw new ValidationError("Only proposed quotes can be rejected.");
  if(status==="EXPIRED"&&["ACCEPTED","REJECTED"].includes(quote.status))throw new ValidationError("Finalized quotes cannot expire.");
  const {data,error}=await this.db.schema("kovi").from("pricing_quotes").update({status,updated_at:new Date().toISOString()}).eq("id",id).eq("workspace_id",c.workspaceId).eq("status",quote.status).select("*").maybeSingle();
  if(error)throw new Error("Unable to transition pricing quote: "+error.message);
  if(!data)throw new ValidationError("Pricing quote changed concurrently; reload before retrying.");
  return data;
 }
 async recordOutcome(c:KoviContext,id:string,input:{actualHours:number;actualCost:number;actualDurationWeeks?:number;closedPrice?:number;changeRequestCount?:number;supportHours?:number;notes?:string}){
  await this.member(c,true);const quote=await this.get(c,id);
  if(!Number.isFinite(input.actualHours)||input.actualHours<0||!Number.isFinite(input.actualCost)||input.actualCost<0)throw new ValidationError("Actual hours and cost must be non-negative.");
  const outcome={quoteId:id,projectId:quote.project_id,estimatedHours:quote.calculation.totalHours,estimatedCost:quote.calculation.deliveryCost,estimatedTargetPrice:quote.calculation.targetPrice,...input,varianceHours:money(input.actualHours-Number(quote.calculation.totalHours)),varianceCost:money(input.actualCost-Number(quote.calculation.deliveryCost)),recordedAt:new Date().toISOString()};
  const {data,error}=await this.db.schema("kovi").from("pricing_outcomes").insert({quote_id:id,workspace_id:c.workspaceId,project_id:quote.project_id,outcome}).select("*").single();
  if(error)throw new Error("Unable to record pricing outcome: "+error.message);
  return data;
 }
}
