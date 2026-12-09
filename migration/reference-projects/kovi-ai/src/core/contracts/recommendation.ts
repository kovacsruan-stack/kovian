import type { KoviContext } from "../types.js";

export type RecommendationSeverity = "LOW" | "MEDIUM" | "HIGH" | "CRITICAL";
export type RecommendationStatus = "DRAFT" | "PROPOSED" | "UNDER_REVIEW" | "APPROVED" | "REJECTED" | "EXPIRED" | "CANCELLED" | "EXECUTED";

export interface RecommendationEvidence { readonly source:string; readonly kind:string; readonly reference?:string; readonly excerpt?:string; readonly confidence?:number; }
export interface RecommendationInput {
  readonly type:string; readonly title:string; readonly summary:string; readonly severity:RecommendationSeverity;
  readonly evidence:readonly RecommendationEvidence[];
  readonly action?:{readonly toolName:string;readonly input:unknown;readonly expiresInSeconds?:number};
  readonly expiresInSeconds?:number; readonly idempotencyKey?:string;
}
export interface RecommendationRecord {
  readonly id:string; readonly workspaceId:string; readonly conversationId:string; readonly createdBy:string;
  readonly type:string; readonly title:string; readonly summary:string; readonly severity:RecommendationSeverity;
  readonly evidence:readonly RecommendationEvidence[]; readonly status:RecommendationStatus;
  readonly action?:{readonly toolName:string;readonly input:unknown}; readonly expiresAt?:string;
  readonly approvedBy?:string; readonly approvedAt?:string; readonly executedAt?:string;
}
export interface RecommendationRepository {
  createRecommendation(context:KoviContext,input:RecommendationInput,expiresAt?:string):Promise<RecommendationRecord>;
  getRecommendation(context:KoviContext,id:string):Promise<RecommendationRecord>;
  transitionRecommendation(context:KoviContext,id:string,transition:RecommendationStatus,metadata?:{reason?:string}):Promise<RecommendationRecord>;
  createAction(context:KoviContext,recommendation:RecommendationRecord,idempotencyKey?:string):Promise<{id:string;expiresAt:string;replay:boolean}>;
  consumeAction(context:KoviContext,actionId:string,idempotencyKey?:string):Promise<{recommendationId:string;toolName:string;input:unknown;actionId:string;replay:boolean;output?:unknown}>;
  completeAction(context:KoviContext,actionId:string,output:unknown):Promise<void>;
  failAction(context:KoviContext,actionId:string,code:string,message:string):Promise<void>;
}
