import type { SandboxRuntimeAdapter } from "./sandbox-runtime-adapter.js";

export class SandboxRuntimeRegistry{
  private readonly adapters=new Map<string,SandboxRuntimeAdapter>();
  register(adapter:SandboxRuntimeAdapter){
    if(this.adapters.has(adapter.providerId))throw new Error("Duplicate sandbox runtime provider: "+adapter.providerId);
    this.adapters.set(adapter.providerId,adapter);
  }
  get(providerId:string){return this.adapters.get(providerId);}
  list(){return [...this.adapters.values()];}
  resolve(preferred?:string){
    if(preferred){
      const adapter=this.adapters.get(preferred);
      if(!adapter)throw new Error("Sandbox runtime provider not found: "+preferred);
      return adapter;
    }
    const first=this.adapters.values().next().value as SandboxRuntimeAdapter|undefined;
    if(!first)throw new Error("No sandbox runtime provider registered.");
    return first;
  }
}
