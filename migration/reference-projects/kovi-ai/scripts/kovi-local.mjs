import {spawn,execFileSync} from "node:child_process";
import {mkdir,writeFile} from "node:fs/promises";
import {existsSync} from "node:fs";
import {join} from "node:path";

const root=process.cwd();
const parent=join(root,"..");
const projects=[
  {id:"kovi-ai",name:"KOVI AI",dir:root},
  {id:"kovian-fitness",name:"KOVIAN Fitness",dir:join(parent,"kovian-fitness")},
  {id:"kovian-finance",name:"KOVIAN Finance",dir:join(parent,"kovian-finance")}
];
const mode=process.argv[2]??"validate";
const autoGit=process.env.KOVI_AUTO_PUSH_ERRORS==="true";
const stamp=new Date().toISOString().replace(/[:.]/g,"-");
const results=[];
const run=(cmd,args,cwd,timeout=900000)=>new Promise((resolve,reject)=>{
  const p=spawn(cmd,args,{cwd,stdio:["ignore","pipe","pipe"],shell:false});
  let stdout="",stderr="";p.stdout.on("data",d=>stdout+=d);p.stderr.on("data",d=>stderr+=d);
  const timer=setTimeout(()=>{p.kill("SIGTERM");reject(new Error("Timeout after "+timeout+"ms"));},timeout);
  p.on("error",e=>{clearTimeout(timer);reject(e)});
  p.on("exit",code=>{clearTimeout(timer);resolve({code,stdout,stderr})});
});
const record=async(name,fn)=>{const started=Date.now();try{const v=await fn();results.push({name,ok:true,durationMs:Date.now()-started,...v});}catch(e){results.push({name,ok:false,durationMs:Date.now()-started,error:e?.message??String(e)})}};
async function up(){
  for(const p of projects){const compose=join(p.dir,"docker-compose.local.yml");if(existsSync(compose))await record(p.name+" online",async()=>{const r=await run("docker",["compose","-f",compose,"up","-d"],p.dir);if(r.code!==0)throw new Error(r.stderr||r.stdout);return{output:r.stdout.slice(-3000)}})}
}
async function down(){for(const p of projects){const compose=join(p.dir,"docker-compose.local.yml");if(existsSync(compose))await record(p.name+" stop",async()=>{const r=await run("docker",["compose","-f",compose,"down"],p.dir);if(r.code!==0)throw new Error(r.stderr||r.stdout);return{output:r.stdout.slice(-3000)}})}}
async function validate(){
  await up();
  const checks=[
    ["KOVI AI typecheck",root,"npm",["run","typecheck","--if-present"]],
    ["KOVI AI lint",root,"npm",["run","lint","--if-present"]],
    ["KOVI AI tests",root,"npm",["test","--","--run"]],
    ["KOVI AI build",root,"npm",["run","build","--if-present"]]
  ];
  for(const [name,cwd,cmd,args] of checks)await record(name,async()=>{const r=await run(cmd,args,cwd);if(r.code!==0)throw new Error((r.stderr||r.stdout).slice(-12000));return{output:(r.stdout+r.stderr).slice(-12000)}});
  for(const p of projects.slice(1)){const pom=join(p.dir,"pom.xml");if(existsSync(pom))await record(p.name+" Maven tests",async()=>{const mvn=process.platform==="win32"?"mvnw.cmd":"./mvnw";const r=await run(mvn,["test"],p.dir,1200000);if(r.code!==0)throw new Error((r.stderr||r.stdout).slice(-12000));return{output:(r.stdout+r.stderr).slice(-12000)}})}
  const health=[["KOVI AI",process.env.KOVI_LOCAL_URL??"http://127.0.0.1:3003/health"],["KOVIAN Fitness",process.env.FITNESS_LOCAL_URL??"http://127.0.0.1:8081/health"],["KOVIAN Finance",process.env.FINANCE_LOCAL_URL??"http://127.0.0.1:8082/health"]];
  for(const [name,url] of health)await record(name+" health",async()=>{const r=await fetch(url,{signal:AbortSignal.timeout(10000)});if(!r.ok)throw new Error("HTTP "+r.status);return{url,status:r.status}});
}
async function writeReport(){
  const ok=results.every(r=>r.ok);const report={schemaVersion:1,mode,startedAt:new Date().toISOString(),finishedAt:new Date().toISOString(),ok,results};
  const dir=join(root,"artifacts","local-validation");await mkdir(dir,{recursive:true});
  await writeFile(join(dir,"latest.json"),JSON.stringify(report,null,2));await writeFile(join(dir,"report-"+stamp+".json"),JSON.stringify(report,null,2));
  const failures=results.filter(r=>!r.ok);
  if(failures.length){const body="# KOVIAN LOCAL ERROR REPORT\n\nGenerated: "+report.finishedAt+"\n\n## Failed checks\n"+failures.map(f=>"- **"+f.name+"**: "+(f.error??"unknown error")).join("\n")+"\n\n## Automatic repair contract\nThis file is machine-readable input for KOVI DEV. Inspect the failed check, reproduce inside the governed project sandbox, repair within policy limits, then re-run the validation command. Do not bypass approval, protected paths or production gates.\n";await writeFile(join(dir,"ERROR_REPORT.md"),body)}
  console.log(JSON.stringify({status:ok?"PASSED":"FAILED",failed:failures.map(f=>f.name),report:join("artifacts","local-validation","latest.json")},null,2));
  if(failures.length&&autoGit){try{execFileSync("git",["add","artifacts/local-validation/ERROR_REPORT.md","artifacts/local-validation/latest.json"],{cwd:root,stdio:"inherit"});execFileSync("git",["commit","-m","chore: record local validation failure"],{cwd:root,stdio:"inherit"});execFileSync("git",["push"],{cwd:root,stdio:"inherit"});console.log("Validation error report pushed to GitHub.");}catch(e){console.error("Could not push validation report:",e?.message??e)}}
  return ok;
}
try{if(mode==="up")await up();else if(mode==="down")await down();else if(mode==="validate"||mode==="repair")await validate();else throw new Error("Usage: node scripts/kovi-local.mjs <up|validate|down|repair>");if(mode==="validate"||mode==="repair")process.exitCode=(await writeReport())?0:1;}catch(e){console.error(e);process.exitCode=1}
