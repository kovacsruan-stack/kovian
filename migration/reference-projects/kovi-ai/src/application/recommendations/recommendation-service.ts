import { createHash } from "node:crypto";
import { ConflictError, ValidationError } from "../../core/errors.js";
import type { KoviContext, ToolDefinition } from "../../core/types.js";
import type { RecommendationInput, RecommendationRecord, RecommendationRepository } from "../../core/contracts/recommendation.js";

const TERMINAL = new Set(["REJECTED","EXPIRED","CANCELLED","EXECUTED"]);

export class RecommendationService {
  constructor(private readonly repo:RecommendationRepository, private readonly registry:{get(name:string):ToolDefinition|undefined}) {}

  async propose(context:KoviContext,input:RecommendationInput) {
    if(!input.title.trim()||!input.summary.trim()) throw new ValidationError("Recommendation title and summary are required.");
    if(input.severity==="CRITICAL"&&!input.evidence.length) throw new ValidationError("CRITICAL recommendations require evidence.");
    if(input.action){
      const tool=this.registry.get(input.action.toolName);
      if(!tool) throw new ValidationError("Recommendation action references an unknown tool.");
      if(tool.domain==="system") throw new ValidationError("System tools cannot be action targets.");
    }
    const expiresAt=input.expiresInSeconds
      ? new Date(Date.now()+Math.min(Math.max(input.expiresInSeconds,60),7*86400)*1000).toISOString()
      : undefined;
    return this.repo.createRecommendation(context,input,expiresAt);
  }

  async get(context:KoviContext,id:string){return this.repo.getRecommendation(context,id);}

  async submitForReview(context:KoviContext,id:string){const current=await this.repo.getRecommendation(context,id);this.assertTransition(current,"UNDER_REVIEW");return this.repo.transitionRecommendation(context,id,"UNDER_REVIEW");}

  async approve(context:KoviContext,id:string){
    const current=await this.repo.getRecommendation(context,id);this.assertTransition(current,"APPROVED");
    if(current.action){
      const tool=this.registry.get(current.action.toolName);
      if(!tool) throw new ValidationError("Approved recommendation references an unavailable tool.");
      if(!tool.requiresConfirmation) throw new ValidationError("Action recommendations require a confirmation-gated tool.");
    }
    return this.repo.transitionRecommendation(context,id,"APPROVED");
  }

  async reject(context:KoviContext,id:string,reason?:string){const current=await this.repo.getRecommendation(context,id);this.assertTransition(current,"REJECTED");return this.repo.transitionRecommendation(context,id,"REJECTED",{reason});}
  async cancel(context:KoviContext,id:string,reason?:string){const current=await this.repo.getRecommendation(context,id);this.assertTransition(current,"CANCELLED");return this.repo.transitionRecommendation(context,id,"CANCELLED",{reason});}

  async createAction(context:KoviContext,recommendationId:string,idempotencyKey?:string){
    const recommendation=await this.repo.getRecommendation(context,recommendationId);
    if(recommendation.status!=="APPROVED") throw new ConflictError("Only approved recommendations can enter the Action Registry.");
    if(!recommendation.action) throw new ValidationError("Recommendation has no executable action.");
    const tool=this.registry.get(recommendation.action.toolName);
    if(!tool) throw new ValidationError("Action tool is unavailable.");
    if(!tool.requiresConfirmation) throw new ValidationError("High-impact action requires a confirmation-gated tool.");
    return this.repo.createAction(context,recommendation,idempotencyKey);
  }

  async confirmAndExecute(context:KoviContext,actionId:string,idempotencyKey:string|undefined,executor:{executeConfirmed(tool:ToolDefinition,input:unknown,context:KoviContext):Promise<unknown>}){
    const action=await this.repo.consumeAction(context,actionId,idempotencyKey);
    if(action.replay) return {actionId, recommendationId:action.recommendationId, result:action.output};
    const recommendation=await this.repo.getRecommendation(context,action.recommendationId);
    if(recommendation.status!=="APPROVED") throw new ConflictError("Recommendation is no longer approved.");
    const tool=this.registry.get(action.toolName);
    if(!tool) throw new ValidationError("Action tool is unavailable.");
    try{
      const result=await executor.executeConfirmed(tool,action.input,context);
      await this.repo.completeAction(context,actionId,result);
      await this.repo.transitionRecommendation(context,recommendation.id,"EXECUTED");
      return {actionId,recommendationId:recommendation.id,result};
    }catch(e){
      const message=e instanceof Error?e.message:"Action execution failed.";
      const code=e instanceof Error&&"code" in e?String((e as {code?:unknown}).code):"ACTION_EXECUTION_FAILED";
      await this.repo.failAction(context,actionId,code,message);
      throw e;
    }
  }

  hash(input:unknown){return createHash("sha256").update(JSON.stringify(input)).digest("hex");}

  private assertTransition(current:RecommendationRecord,next:RecommendationRecord["status"]){
    if(TERMINAL.has(current.status)) throw new ConflictError(`Recommendation is already terminal: ${current.status}.`);
    const allowed:Record<string,string[]>={DRAFT:["UNDER_REVIEW","CANCELLED"],PROPOSED:["UNDER_REVIEW","CANCELLED"],UNDER_REVIEW:["APPROVED","REJECTED","CANCELLED"],APPROVED:["CANCELLED"]};
    if(!allowed[current.status]?.includes(next)) throw new ConflictError(`Invalid recommendation transition ${current.status} -> ${next}.`);
  }
}
