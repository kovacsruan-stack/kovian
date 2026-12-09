import type {ToolDefinition} from "../../core/types.js";
import {ValidationError} from "../../core/errors.js";
import {AgentRegistry} from "./agent-registry.js";

export interface AgentSelection { agentId:string; tools:ToolDefinition[]; reason:string; }

export class AgentRouter {
 constructor(private readonly registry:AgentRegistry,private readonly toolResolver:(name:string)=>ToolDefinition|undefined){}
 select(agentId:string|undefined,requestedCapabilities:string[]=[]):AgentSelection {
  const agent=agentId?this.registry.get(agentId):this.registry.list().find(a=>a.id==="kovi-assistant")??this.registry.list()[0];
  if(!agent||!agent.enabled) throw new ValidationError("KOVI agent is unavailable.");
  const missing=requestedCapabilities.filter(c=>!agent.capabilities.includes(c));
  if(missing.length) throw new ValidationError("Agent does not support requested capabilities: "+missing.join(", "));
  return {agentId:agent.id,tools:agent.defaultTools.map(n=>this.toolResolver(n)).filter((t):t is ToolDefinition=>Boolean(t)),reason:"explicit-or-default-agent-selection"};
 }
}
