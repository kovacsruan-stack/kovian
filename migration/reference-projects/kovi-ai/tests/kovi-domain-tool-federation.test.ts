import { describe, expect, it } from "vitest";
import { KoviDomainToolFederation } from "../src/application/gateway/kovi-domain-tool-federation.js";

describe("KoviDomainToolFederation",()=>{
 const identity={service:"kovian-fitness",domain:"fitness" as const,workspaceId:"w",userId:"u",permissions:["fitness.read"],allowedTools:["fitness.get_student"],issuedAt:new Date().toISOString(),expiresAt:new Date(Date.now()+60000).toISOString(),nonce:"n",signature:"sig"};
 const context={workspaceId:"w",userId:"u",conversationId:"c",roles:[],requestId:"r"} as const;
 it("requires verified identity and exact domain/tool binding",async()=>{
  const tool={name:"fitness.get_student",domain:"fitness",requiresConfirmation:false,requiredPermissions:["fitness.read"],inputSchema:{},validate:(x:unknown)=>x,execute:async()=>({ok:true})} as any;
  const federation=new KoviDomainToolFederation({get:(name)=>name===tool.name?tool:undefined},{verify:()=>true});
  await expect(federation.execute(identity,"fitness.get_student",{studentId:"x"},context)).resolves.toEqual({ok:true});
  await expect(federation.execute(identity,"finance.get_balance",{},context)).rejects.toThrow("not authorized");
 });
 it("rejects context mismatch",async()=>{
  const federation=new KoviDomainToolFederation({get:()=>undefined},{verify:()=>true});
  await expect(federation.execute(identity,"fitness.get_student",{}, {...context,userId:"other"} as any)).rejects.toThrow("does not match");
 });
 it("rejects a consumed nonce",async()=>{
  const tool={name:"fitness.get_student",domain:"fitness",requiresConfirmation:false,requiredPermissions:["fitness.read"],inputSchema:{},validate:(x:unknown)=>x,execute:async()=>({ok:true})} as any;
  const federation=new KoviDomainToolFederation({get:()=>tool},{verify:()=>true},{log:async()=>{} } as any,{consumeDomainIdentityNonce:async()=>false});
  await expect(federation.execute(identity,"fitness.get_student",{},context)).rejects.toThrow("already been consumed");
 });
});
