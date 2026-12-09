import{spawn}from"node:child_process";import{ValidationError}from"../../core/errors.js";import type{CommandRunner}from"../../application/dev/dev-verification-service.js";
const ALLOWED=new Set(["npm","pnpm","yarn","node","npx","tsc","eslint","vitest","mvn","java","git"]);
const SAFE_GIT=new Set(["status","diff","rev-parse","log"]);
const SAFE_COMMANDS:Record<string,(args:readonly string[])=>boolean>={
  node:a=>a.length===1&&["--version","-v"].includes(a[0]??""),
  npm:a=>a.length===1&&["--version","-v"].includes(a[0]??""),
  pnpm:a=>a.length===1&&["--version","-v"].includes(a[0]??""),
  yarn:a=>a.length===1&&["--version","-v"].includes(a[0]??""),
  npx:a=>a.includes("--offline")&&a.some(x=>x==="tsc"||x==="eslint"||x==="vitest"),
  tsc:a=>a.length>0&&a.every(x=>x==="--noEmit"||x==="--pretty"||x==="false"||x.startsWith("--project=")),
  eslint:a=>a.length>0&&a.every(x=>x==="."||x==="--max-warnings=0"||x.startsWith("--config")),
  vitest:a=>a.length>0&&a.every(x=>x==="run"||x==="--passWithNoTests"||x.startsWith("--config")),
  mvn:a=>a.includes("-o")&&a.some(x=>["test","verify","compile","package","clean"].includes(x)),
  java:a=>a.length===1&&a[0]==="-version",
  git:a=>SAFE_GIT.has(a[0]??"")
};
export class AllowlistedCommandRunner implements CommandRunner{
 constructor(private readonly workspaceRoot="/workspace"){}
 private safeArgs(command:string,args:readonly string[]){const validator=SAFE_COMMANDS[command];if(!validator||!validator(args))throw new ValidationError("Command arguments are not allowed by the local verifier.");if(command==="git"&&!SAFE_GIT.has(args[0]??""))throw new ValidationError("Git network/mutation commands are not allowed by the local verifier.");if(["npm","pnpm","yarn"].includes(command)&&args[0]==="install")throw new ValidationError("Dependency installation is not part of the verifier.");if(command==="npx"&&!args.includes("--offline"))throw new ValidationError("npx verification requires --offline.");}
 async run(command:string,args:readonly string[],options:{cwd:string;timeoutMs:number;maxOutputBytes:number;network:"deny"}){if(!ALLOWED.has(command))throw new ValidationError(`Command is not allowlisted: ${command}`);if(options.network!=="deny")throw new ValidationError("KOVI DEV command runner requires deny-network mode.");const root=this.workspaceRoot.replace(/\/$/,"");const cwd=options.cwd.replace(/\\/g,"/");if(!cwd.startsWith(root+"/"))throw new ValidationError("Execution cwd must stay inside the configured KOVI DEV workspace root.");this.safeArgs(command,args);const started=Date.now();return await new Promise<{exitCode:number;stdout:string;stderr:string;durationMs:number}>((resolve,reject)=>{const child=spawn(command,[...args],{cwd,env:{PATH:process.env.PATH??"",HOME:process.env.HOME??"/tmp",npm_config_offline:"true",COREPACK_ENABLE_NETWORK:"0",GIT_TERMINAL_PROMPT:"0"},shell:false,stdio:["ignore","pipe","pipe"]});let stdout="",stderr="";const append=(target:"stdout"|"stderr",chunk:Buffer)=>{const text=chunk.toString("utf8");if(target==="stdout")stdout=(stdout+text).slice(-options.maxOutputBytes);else stderr=(stderr+text).slice(-options.maxOutputBytes)};child.stdout.on("data",x=>append("stdout",x));child.stderr.on("data",x=>append("stderr",x));const timer=setTimeout(()=>{child.kill("SIGKILL");reject(new Error("Development command timed out."))},options.timeoutMs);child.on("error",e=>{clearTimeout(timer);reject(e)});child.on("close",code=>{clearTimeout(timer);resolve({exitCode:code??-1,stdout,stderr,durationMs:Date.now()-started})})})}
}