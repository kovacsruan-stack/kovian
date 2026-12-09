import type { KoviContext, ToolDefinition } from "../../core/types.js";
import type { RecommendationService } from "../recommendations/recommendation-service.js";
import { ValidationError } from "../../core/errors.js";

export class ActionRegistryService {
  constructor(
    private readonly recommendations:RecommendationService,
    private readonly executor:{executeConfirmed(tool:ToolDefinition,input:unknown,context:KoviContext):Promise<unknown>},
    private readonly registry:{get(name:string):ToolDefinition|undefined},
  ) {}
  async register(context:KoviContext,recommendationId:string,idempotencyKey?:string){return this.recommendations.createAction(context,recommendationId,idempotencyKey);}
  async confirm(context:KoviContext,actionId:string,idempotencyKey?:string){
    if(!actionId) throw new ValidationError("Action ID is required.");
    return this.recommendations.confirmAndExecute(context,actionId,idempotencyKey,this.executor);
  }
  getTool(name:string){return this.registry.get(name);}
}
