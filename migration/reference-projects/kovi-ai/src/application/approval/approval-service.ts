import {randomUUID} from "node:crypto";
import type {SupabaseClient} from "@supabase/supabase-js";
import type {KoviContext} from "../../core/types.js";
import {AuthorizationError, ConfirmationRequiredError, ValidationError} from "../../core/errors.js";
import type {KoviRiskLevel} from "../../core/contracts/kovi-platform.js";

interface PendingApproval { id:string; workspaceId:string; userId:string; operation:string; input:unknown; risk:KoviRiskLevel; expiresAt:string; status:"PENDING"|"APPROVED"|"REJECTED"|"EXPIRED"|"CONSUMED"; }

export class ApprovalService {
 constructor(private readonly db:SupabaseClient) {}
 async request(context:KoviContext,operation:string,input:unknown,risk:KoviRiskLevel,ttlSeconds=300) {
  const id=randomUUID();const expiresAt=new Date(Date.now()+ttlSeconds*1000).toISOString();
  const {error}=await this.db.schema("kovi").from("approvals").insert({id,workspace_id:context.workspaceId,user_id:context.userId,operation,input,risk,status:"PENDING",expires_at:expiresAt});
  if(error) throw new Error("Unable to persist KOVI approval: "+error.message);
  throw new ConfirmationRequiredError(id,expiresAt);
 }
 async approve(context:KoviContext,id:string){const item=await this.load(context,id);if(item.status!=="PENDING")throw new ValidationError("Approval is no longer pending.");if(Date.parse(item.expiresAt)<=Date.now()){await this.update(context,id,"EXPIRED","PENDING");throw new ValidationError("Approval has expired.");}return this.update(context,id,"APPROVED","PENDING");}
 async peek(context:KoviContext,id:string){return this.load(context,id);}
 async list(context:KoviContext,limit=50){const {data,error}=await this.db.schema("kovi").from("approvals").select("id,workspace_id,user_id,operation,input,risk,expires_at,status,created_at,updated_at").eq("workspace_id",context.workspaceId).eq("user_id",context.userId).in("status",["PENDING","APPROVED"]).order("created_at",{ascending:false}).limit(Math.min(Math.max(limit,1),100));if(error)throw new Error("Unable to list KOVI approvals: "+error.message);const now=Date.now();return (data??[]).map(item=>({...item,status:item.status==="PENDING"&&Date.parse(item.expires_at)<=now?"EXPIRED":item.status}));}
 async reject(context:KoviContext,id:string){const item=await this.load(context,id);if(item.status!=="PENDING")throw new ValidationError("Approval is no longer pending.");return this.update(context,id,"REJECTED","PENDING");}
 async consumeApproved(context:KoviContext,id:string,expectedOperation?:string){const item=await this.load(context,id);if(item.status!=="APPROVED")throw new ValidationError("Approval has not been approved.");if(Date.parse(item.expiresAt)<=Date.now()){await this.update(context,id,"EXPIRED","APPROVED");throw new ValidationError("Approval has expired.");}if(expectedOperation&&item.operation!==expectedOperation)throw new AuthorizationError("Approval does not match the requested operation.");await this.update(context,id,"CONSUMED","APPROVED");return item;}
 private async load(context:KoviContext,id:string):Promise<PendingApproval>{const {data,error}=await this.db.schema("kovi").from("approvals").select("*").eq("id",id).eq("workspace_id",context.workspaceId).eq("user_id",context.userId).maybeSingle();if(error)throw new Error("Unable to load KOVI approval: "+error.message);if(!data)throw new ValidationError("Approval not found.");return{id:data.id,workspaceId:data.workspace_id,userId:data.user_id,operation:data.operation,input:data.input,risk:data.risk,expiresAt:data.expires_at,status:data.status};}
 private async update(context:KoviContext,id:string,status:PendingApproval["status"],expectedStatus?:PendingApproval["status"]){let query=this.db.schema("kovi").from("approvals").update({status,updated_at:new Date().toISOString()}).eq("id",id).eq("workspace_id",context.workspaceId).eq("user_id",context.userId);if(expectedStatus)query=query.eq("status",expectedStatus);const {data,error}=await query.select("*").maybeSingle();if(!data&&!error)throw new ValidationError("Approval state changed before this operation completed.");if(error)throw new Error("Unable to update KOVI approval: "+error.message);return{id:data.id,workspaceId:data.workspace_id,userId:data.user_id,operation:data.operation,input:data.input,risk:data.risk,expiresAt:data.expires_at,status:data.status} as PendingApproval;}
}
