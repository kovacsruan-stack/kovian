import type{ToolDefinition}from "../core/types.js";
export class InMemoryToolRegistry{private readonly tools=new Map<string,ToolDefinition>();register(t:ToolDefinition){if(this.tools.has(t.name))throw new Error("Duplicate KOVI tool: "+t.name);this.tools.set(t.name,t)}get(n:string){return this.tools.get(n)}list(){return[...this.tools.values()]}}
