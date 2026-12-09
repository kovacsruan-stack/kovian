import {describe,expect,it} from "vitest";
import {NodeSchedulerService} from "../src/application/os/node-scheduler-service.js";

const context={userId:"user",workspaceId:"workspace",conversationId:"conversation",roles:["owner"] as const,requestId:"request"};

function dbFor(request:unknown,nodes:unknown[]){
 const table=(name:string)=>{
  let data:any=name==="workspace_members"?[{role:"owner"}]:name==="os_workload_requests"?request:nodes;
  const q:any={select:()=>q,eq:()=>q,in:()=>q,update:()=>q,maybeSingle:async()=>({data:Array.isArray(data)?data[0]:data,error:null}),then:(resolve:any,reject:any)=>Promise.resolve({data,error:null}).then(resolve,reject)};
  return q;
 };
 return {schema:()=>({from:table})};
}

describe("NodeSchedulerService capability-aware selection",()=>{
 it("rejects nodes that do not satisfy resource requirements",async()=>{
  const service=new NodeSchedulerService(dbFor({id:"r1",workspace_id:"workspace",status:"QUEUED",required_capabilities:["container"],policy:{minCpuSeconds:120,minMemoryMb:2048,minDiskMb:500}},[{id:"small",node_type:"SERVER",capabilities:["container"],resource_capacity:{cpuSeconds:60,memoryMb:1024,diskMb:1000},allowed_workloads:[],last_heartbeat_at:"2026-09-22T18:00:00Z"},{id:"large",node_type:"SERVER",capabilities:["container"],resource_capacity:{cpuSeconds:240,memoryMb:4096,diskMb:1000},allowed_workloads:[],last_heartbeat_at:"2026-09-22T17:00:00Z"}]) as any);
  await expect(service.select(context,"r1")).resolves.toMatchObject({id:"large"});
 });

 it("filters workload types when a node declares an allowlist",async()=>{
  const service=new NodeSchedulerService(dbFor({id:"r2",workspace_id:"workspace",status:"QUEUED",required_capabilities:[],policy:{workloadType:"sandbox"}},[{id:"blocked",node_type:"SERVER",capabilities:[],resource_capacity:{},allowed_workloads:["web"],last_heartbeat_at:"2026-09-22T18:00:00Z"},{id:"allowed",node_type:"SERVER",capabilities:[],resource_capacity:{},allowed_workloads:["sandbox"],last_heartbeat_at:"2026-09-22T17:00:00Z"}]) as any);
  await expect(service.select(context,"r2")).resolves.toMatchObject({id:"allowed"});
 });
});
