import { mkdir, writeFile } from "node:fs/promises";
import { execFile } from "node:child_process";
import { promisify } from "node:util";
import { join, resolve } from "node:path";

const exec=promisify(execFile);
const root=process.cwd();
const startedAt=new Date().toISOString();
const checks=[];
const repos={
  kovi:root,
  fitness:resolve(process.env.KOVIAN_FITNESS_ROOT??join(root,"../kovian-fitness")),
  finance:resolve(process.env.KOVIAN_FINANCE_ROOT??join(root,"../kovian-finance")),
};

async function check(name,type,fn){
  const started=Date.now();
  try{checks.push({name,type,ok:true,durationMs:Date.now()-started,...await fn()});}
  catch(error){checks.push({name,type,ok:false,durationMs:Date.now()-started,error:error instanceof Error?error.message:String(error)});}
}
async function run(cwd,command,args,timeout){
  const bin=process.platform==="win32"&&command==="mvnw"?"mvnw.cmd":command;
  const r=await exec(bin,args,{cwd,timeout,env:{...process.env,CI:"1"},maxBuffer:8*1024*1024});
  return {output:`${r.stdout}${r.stderr}`.slice(-8000)};
}
const npm=(cwd,script,timeout=300000)=>run(cwd,"npm",["run",script],timeout);
async function trackedEnv(cwd){
  const {stdout}=await exec("git",["ls-files"],{cwd,timeout:30000});
  const bad=stdout.split("\n").map(x=>x.trim()).filter(Boolean)
    .filter(x=>/(^|\/)(\.env(?:\.[^/]+)?)$/.test(x)&&!/(^|\/)\.env\.example$/.test(x));
  if(bad.length)throw new Error(`Tracked environment files detected: ${bad.join(", ")}`);
  return {trackedFilesChecked:stdout.split("\n").filter(Boolean).length};
}
async function diffCheck(cwd){
  const r=await exec("git",["diff","--check"],{cwd,timeout:30000});
  return {output:r.stdout.trim()||"clean"};
}

const health=[
  ["KOVI AI",process.env.KOVI_LOCAL_URL??"http://127.0.0.1:3003/health"],
  ["KOVIAN Fitness",process.env.FITNESS_LOCAL_URL??"http://127.0.0.1:8081/actuator/health"],
  ["KOVIAN Finance",process.env.FINANCE_LOCAL_URL??"http://127.0.0.1:8082/actuator/health"],
];
for(const [name,url] of health)await check(name,"health",async()=>{
  const r=await fetch(url,{redirect:"manual",signal:AbortSignal.timeout(7000)});
  if(!r.ok)throw new Error(`HTTP ${r.status}`);
  return {url,status:r.status};
});
async function assertNoSecretsInTrackedText(cwd){
  let stdout="";
  try{
    ({stdout}=await exec("git",["grep","-nI","-E","(sk-[A-Za-z0-9_-]{20,}|AIza[A-Za-z0-9_-]{20,}|BEGIN (RSA|OPENSSH|EC|DSA) PRIVATE KEY|AKIA[0-9A-Z]{16})","--",".env*","*.ts","*.tsx","*.js","*.mjs","*.json","*.yml","*.yaml","*.properties"],{cwd,timeout:30000}));
  }catch(error){
    // git grep exits with status 1 when no files match; that is a clean scan.
    const result=error&&typeof error==="object"?error:{};
    if(result.code===1&&!String(result.stdout??"").trim())return {secretPatternScan:"clean"};
    throw error;
  }
  if(stdout.trim())throw new Error(`Potential credential material detected:\n${stdout.slice(0,4000)}`);
  return {secretPatternScan:"clean"};
}
for(const [name,key] of [["KOVI AI","kovi"],["KOVIAN Fitness","fitness"],["KOVIAN Finance","finance"]]){
  await check(name,"tracked-env-security",()=>trackedEnv(repos[key]));
  await check(name,"git-diff-check",()=>diffCheck(repos[key]));
  await check(name,"secret-pattern-scan",()=>assertNoSecretsInTrackedText(repos[key]));
}

for(const [name,script,timeout] of [
  ["KOVI AI","typecheck",180000],["KOVI AI","lint",180000],["KOVI AI","test",300000],
  ["KOVI AI","build:runtime",300000],["KOVI AI","verify:pwa",120000],["KOVI AI","verify:ecosystem",180000],
])await check(name,script,()=>npm(repos.kovi,script,timeout));

await check("KOVIAN Fitness","backend-test",()=>run(repos.fitness,"mvnw",["test"],600000));
await check("KOVIAN Finance","backend-test",()=>run(repos.finance,"mvnw",["test"],600000));

const frontends=[
  ["KOVI AI frontend",repos.kovi],["KOVIAN Fitness frontend",repos.fitness],["KOVIAN Finance frontend",repos.finance],
];
for(const [name,repo] of frontends)for(const [type,script,timeout] of [
  ["lint","lint",180000],["tests","test",300000],["build","build",300000],["chromium-qa","qa:chromium",600000],
])await check(name,type,()=>npm(join(repo,"frontend"),script,timeout));

const routes=[
  ["KOVI AI","http://127.0.0.1:3003",[["/app/",false],["/app/chat",false],["/app/projects",false],["/app/development",false],["/app/research",false],["/app/automations",false],["/chat",true],["/projects",true],["/development",true],["/research",true],["/automations",true]]],
  ["KOVIAN Fitness","http://127.0.0.1:5175",["/login","/register","/forgot-password","/reset-password","/verify-email"].map(x=>[x,false])],
  ["KOVIAN Finance","http://127.0.0.1:5174",[["/app/",false],["/app/transacoes",false],["/app/contas",false],["/app/cartoes",false],["/app/orcamentos",false],["/app/metas",false],["/app/relatorios",false]]],
];
for(const [name,origin,items] of routes)for(const [route,redirect] of items)await check(`${name} route ${route}`,"spa-smoke",async()=>{
  const r=await fetch(origin+route,{redirect:"manual",signal:AbortSignal.timeout(7000)});
  if(redirect){
    if(![301,302,307,308].includes(r.status))throw new Error(`Expected redirect, received HTTP ${r.status}`);
    const location=r.headers.get("location");
    if(location!=="/app"+route)throw new Error(`Unexpected redirect: ${String(location)}`);
    return {url:origin+route,status:r.status,redirect:location};
  }
  if(r.status!==200)throw new Error(`HTTP ${r.status}`);
  const ct=r.headers.get("content-type")??"";
  if(!ct.includes("text/html"))throw new Error(`Expected HTML, received ${ct}`);
  const body=await r.text();
  if(body.includes('"error":"NOT_FOUND"')||/<title>404/i.test(body))throw new Error("Route returned a not-found document");
  return {url:origin+route,status:r.status};
});

const finishedAt=new Date().toISOString();
const ok=checks.every(x=>x.ok),passed=checks.filter(x=>x.ok).length;
const report={schemaVersion:5,startedAt,finishedAt,ok,summary:{total:checks.length,passed,failed:checks.length-passed},checks};
await mkdir(join(root,"artifacts/local-validation"),{recursive:true});
const stamp=finishedAt.replace(/[:.]/g,"-");
await writeFile(join(root,"artifacts/local-validation/latest.json"),JSON.stringify(report,null,2));
await writeFile(join(root,`artifacts/local-validation/report-${stamp}.json`),JSON.stringify(report,null,2));
const esc=x=>String(x).replaceAll("&","&amp;").replaceAll("<","&lt;").replaceAll(">","&gt;");
const html=`<!doctype html><html><head><meta charset="utf-8"><title>KOVIAN Validation</title></head><body><h1>KOVIAN Validation</h1><h2>${ok?"PASSED":"NOT READY"} · ${passed}/${checks.length}</h2><table><tr><th>Check</th><th>Type</th><th>Status</th><th>Duration</th><th>Details</th></tr>${checks.map(x=>`<tr><td>${esc(x.name)}</td><td>${esc(x.type)}</td><td>${x.ok?"PASS":"FAIL"}</td><td>${x.durationMs}ms</td><td><pre>${esc(x.output??x.error??"")}</pre></td></tr>`).join("")}</table></body></html>`;
await writeFile(join(root,"artifacts/local-validation/latest.html"),html);
console.log(`KOVIAN VALIDATION: ${ok?"PASSED":"NOT READY"} — ${passed}/${checks.length}`);
if(!ok)process.exitCode=1;
