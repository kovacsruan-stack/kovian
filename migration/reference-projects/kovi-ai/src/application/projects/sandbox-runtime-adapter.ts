import type { KoviContext } from "../../core/types.js";

export type SandboxRuntimeState="REQUESTED"|"PROVISIONING"|"READY"|"RUNNING"|"STOPPING"|"SUCCEEDED"|"FAILED"|"EXPIRED"|"REVOKED";

export interface SandboxRuntimeLimits {cpuSeconds?:number;memoryMb?:number;diskMb?:number;timeoutSeconds?:number;processLimit?:number;maxOutputBytes?:number;networkMode?:"DENY"|"ALLOWLIST";allowedHosts?:readonly string[];allowedCommands?:readonly string[];filesystemMode?:"WORKSPACE_ONLY"|"READ_ONLY"|"EPHEMERAL";}

export interface SandboxRuntimeRequest {
  projectId:string;
  workspaceId:string;
  sessionId:string;
  baseCommitSha?:string;
  workspacePath?:string;
  command?:string;
  args?:readonly string[];
  environment:"DEVELOPMENT"|"PREVIEW"|"STAGING"|"PRODUCTION";
  limits?:SandboxRuntimeLimits;
}

export interface SandboxRuntimeResult {
  sandboxId:string;
  state:SandboxRuntimeState;
  exitCode?:number;
  stdout?:string;
  stderr?:string;
  previewUrl?:string;
  evidence?:Record<string,unknown>;
  resourceUsage?:Record<string,unknown>;
  metadata?:Record<string,unknown>;
}

export interface SandboxRuntimeAdapter {
  readonly providerId:string;
  readonly capabilities:readonly string[];
  health(context:KoviContext):Promise<{ok:boolean;provider:string;details?:Record<string,unknown>}>;
  provision(context:KoviContext,request:SandboxRuntimeRequest):Promise<SandboxRuntimeResult>;
  execute(context:KoviContext,request:SandboxRuntimeRequest):Promise<SandboxRuntimeResult>;
  stop(context:KoviContext,sandboxId:string):Promise<SandboxRuntimeResult>;
  destroy(context:KoviContext,sandboxId:string):Promise<SandboxRuntimeResult>;
}

export class UnconfiguredSandboxRuntimeAdapter implements SandboxRuntimeAdapter{
  readonly providerId="unconfigured";
  readonly capabilities:readonly string[]=[];
  async health():Promise<{ok:boolean;provider:string;details?:Record<string,unknown>}>{return{ok:false,provider:this.providerId,details:{reason:"No sandbox runtime provider configured."}}}
  async provision():Promise<SandboxRuntimeResult>{throw new Error("Sandbox runtime provider is not configured.");}
  async execute():Promise<SandboxRuntimeResult>{throw new Error("Sandbox runtime provider is not configured.");}
  async stop():Promise<SandboxRuntimeResult>{throw new Error("Sandbox runtime provider is not configured.");}
  async destroy():Promise<SandboxRuntimeResult>{throw new Error("Sandbox runtime provider is not configured.");}
}
