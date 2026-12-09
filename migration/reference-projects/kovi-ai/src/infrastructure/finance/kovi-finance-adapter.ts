import type{FinancePort}from"../../domain/tools/tool-factory.js";import type{KoviContext}from"../../core/types.js";
export class KoviFinanceAdapter implements FinancePort{
 constructor(private readonly baseUrl:string,private readonly internalApiKey:string|undefined){this.baseUrl=baseUrl.replace(/\/+$/,"");}
 private async get(path:string,params:Record<string,string|undefined>,ctx:KoviContext){if(!this.internalApiKey||this.internalApiKey.length<32)throw new Error("KOVIAN Finance federation is not configured.");const url=new URL(this.baseUrl+path);for(const [k,v] of Object.entries(params))if(v!==undefined)url.searchParams.set(k,v);const response=await fetch(url,{headers:{"accept":"application/json","x-kovi-internal-key":this.internalApiKey,"x-request-id":ctx.requestId},signal:AbortSignal.timeout(10000)});if(!response.ok)throw new Error(`Finance federation request failed: ${response.status}`);return response.json();}
 async listAccounts(input:{},ctx:KoviContext){return this.get("/api/v1/internal/kovi/accounts",{ownerId:ctx.userId},ctx);}
 async getBalance(input:{accountId?:string},ctx:KoviContext){const accounts=await this.listAccounts({},ctx) as Array<Record<string,unknown>>;const selected=input.accountId?accounts.filter(a=>a.id===input.accountId):accounts;const balance=selected.reduce((sum,a)=>sum+Number(a.balance??0),0);return{source:"kovian-finance",readOnly:true,accountId:input.accountId??null,accounts:selected,balance};}
 async listTransactions(input:{from?:string;to?:string;limit:number},ctx:KoviContext){return this.get("/api/v1/internal/kovi/transactions",{ownerId:ctx.userId,from:input.from,to:input.to,limit:String(input.limit)},ctx);}
 async getRevenue(input:{from:string;to:string},ctx:KoviContext){return this.get("/api/v1/internal/kovi/revenue",{ownerId:ctx.userId,from:input.from,to:input.to},ctx);}
 async getContext(input:{from:string;to:string},ctx:KoviContext){return this.get("/api/v1/internal/kovi/context",{ownerId:ctx.userId,from:input.from,to:input.to},ctx);}
 async getContextSummary(input:{from:string;to:string},ctx:KoviContext){return this.get("/api/v1/internal/kovi/context/summary",{ownerId:ctx.userId,from:input.from,to:input.to},ctx);}
 async getForecast(input:{from:string;days:number},ctx:KoviContext){return this.get("/api/v1/internal/kovi/forecast",{ownerId:ctx.userId,from:input.from,days:String(input.days)},ctx);}
 async getRisk(input:{},ctx:KoviContext){return this.get("/api/v1/internal/kovi/risk",{ownerId:ctx.userId},ctx);}
 async getCashFlow(input:{from:string;to:string},ctx:KoviContext){return this.get("/api/v1/internal/kovi/cash-flow",{ownerId:ctx.userId,from:input.from,to:input.to},ctx);}
}
