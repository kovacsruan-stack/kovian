import type {KoviContext,ToolDefinition} from "../../core/types.js";
import type {ToolExecutor} from "../../core/tools/tool-executor.js";
import type {KoviRepository} from "../../infrastructure/supabase/kovi-repository.js";
export class ActionService{
 constructor(private readonly repo:KoviRepository,private readonly executor:ToolExecutor){}
 async confirm(context:KoviContext,actionId:string,registry:{get(name:string):ToolDefinition|undefined}){
  const pending=await this.repo.consumePendingAction(context,actionId);
  const tool=registry.get(pending.toolName);
  if(!tool)throw new Error("KOVI tool not found: "+pending.toolName);
  return this.executor.executeConfirmed(tool,pending.input,context);
 }
}