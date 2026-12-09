import {spawn} from "node:child_process";
import {existsSync} from "node:fs";
import {join} from "node:path";

const root=process.cwd(), parent=join(root,"..");
const projects=[
  ["KOVI AI",root,"docker-compose.local.yml",process.env.KOVI_LOCAL_URL??"http://127.0.0.1:3003/health"],
  ["KOVIAN Fitness",join(parent,"kovian-fitness"),"docker-compose.local.yml",process.env.FITNESS_LOCAL_URL??"http://127.0.0.1:8081/actuator/health"],
  ["KOVIAN Finance",join(parent,"kovian-finance"),"docker-compose.local.yml",process.env.FINANCE_LOCAL_URL??"http://127.0.0.1:8082/actuator/health"],
];
const mode=process.argv[2]??"up";
if(!["up","down"].includes(mode))throw new Error("Use: npm run kovian:up | npm run kovian:down");

const composeProjects=projects.filter(([,cwd,compose])=>existsSync(join(cwd,compose)));
for(const [name,cwd,compose] of composeProjects){
  await new Promise((resolve,reject)=>{
    const p=spawn("docker",["compose","-f",compose,mode,...(mode==="up"?["-d"]:[])],{cwd,stdio:"inherit"});
    p.on("exit",c=>c===0?resolve():reject(new Error(`${name} docker compose failed: ${c}`)));
    p.on("error",reject);
  });
}

if(mode==="down"){
  console.log(`KOVIAN local ecosystem stopped. ${composeProjects.length}/${projects.length} compose projects processed.`);
  process.exit(0);
}

async function waitForHealth(name,url,timeoutMs=90000){
  const deadline=Date.now()+timeoutMs;
  let lastError="not checked";
  while(Date.now()<deadline){
    try{
      const response=await fetch(url,{signal:AbortSignal.timeout(5000)});
      if(response.ok){
        let body={};
        try{body=await response.json();}catch{}
        if(body.ok===undefined||body.ok===true){
          console.log(`[READY] ${name}: ${url}`);
          return true;
        }
        lastError="health endpoint returned ok=false";
      }else{
        lastError=`HTTP ${response.status}`;
      }
    }catch(error){
      lastError=error instanceof Error?error.message:String(error);
    }
    await new Promise(resolve=>setTimeout(resolve,2000));
  }
  console.error(`[NOT READY] ${name}: ${lastError}`);
  return false;
}

const started=new Set(composeProjects.map(([name])=>name));
const healthResults=[];
for(const [name,,,url] of projects){
  if(!started.has(name)){
    console.log(`[SKIP] ${name}: compose file not found`);
    continue;
  }
  healthResults.push(await waitForHealth(name,url));
}
if(healthResults.some(ok=>!ok))process.exitCode=1;
else console.log(`KOVIAN local ecosystem ready. ${healthResults.length}/${healthResults.length} services healthy. Run npm run kovian:validate for the complete result.`);
