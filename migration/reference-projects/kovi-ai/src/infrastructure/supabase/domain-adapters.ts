import type { SupabaseClient } from "@supabase/supabase-js";
import type { BusinessPort, FinancePort, FitnessPort } from "../../domain/tools/tool-factory.js";
import type { KoviContext } from "../../core/types.js";

abstract class RpcAdapter {
  constructor(protected readonly db:SupabaseClient) {}
  protected async call(name:string,args:Record<string,unknown>,domain:string):Promise<unknown>{
    const {data,error}=await this.db.schema("kovi").rpc(name,args);
    if(error) throw new Error(`${domain} integration failed: ${error.message}`);
    return data;
  }
}
export class SupabaseFitnessAdapter extends RpcAdapter implements FitnessPort {
  async getStudent(input:{studentId:string},ctx:KoviContext){return this.call("fitness_get_student",{p_workspace_id:ctx.workspaceId,p_student_id:input.studentId},"Fitness");}
  async listStudents(input:{search?:string;limit:number},ctx:KoviContext){return this.call("fitness_list_students",{p_workspace_id:ctx.workspaceId,p_search:input.search??null,p_limit:input.limit},"Fitness");}
  async getProgress(input:{studentId:string;from?:string;to?:string},ctx:KoviContext){return this.call("fitness_get_progress",{p_workspace_id:ctx.workspaceId,p_student_id:input.studentId,p_from:input.from??null,p_to:input.to??null},"Fitness");}
  async getStudentContext(input:{studentId:string;days:number},ctx:KoviContext){
    const to=new Date(); const from=new Date(to.getTime()-input.days*86400000);
    const [student,progress]=await Promise.all([this.getStudent({studentId:input.studentId},ctx),this.getProgress({studentId:input.studentId,from:from.toISOString().slice(0,10),to:to.toISOString().slice(0,10)},ctx)]);
    return {source:"fitness",kind:"student_context",studentId:input.studentId,window:{from:from.toISOString(),to:to.toISOString(),days:input.days},student,progress};
  }
  async getActionCatalog(input:{studentId:string},ctx:KoviContext){return this.call("fitness_get_action_catalog",{p_workspace_id:ctx.workspaceId,p_student_id:input.studentId},"Fitness");}
}
export class SupabaseFinanceAdapter extends RpcAdapter implements FinancePort {
  async getBalance(input:{accountId?:string},ctx:KoviContext){return this.call("finance_get_balance",{p_workspace_id:ctx.workspaceId,p_account_id:input.accountId??null},"Finance");}
  async listTransactions(input:{from?:string;to?:string;limit:number},ctx:KoviContext){return this.call("finance_list_transactions",{p_workspace_id:ctx.workspaceId,p_from:input.from??null,p_to:input.to??null,p_limit:input.limit},"Finance");}
  async getRevenue(input:{from:string;to:string},ctx:KoviContext){return this.call("finance_get_revenue",{p_workspace_id:ctx.workspaceId,p_from:input.from,p_to:input.to},"Finance");}
}
export class SupabaseBusinessAdapter extends RpcAdapter implements BusinessPort {
  async getMetrics(input:{from?:string;to?:string},ctx:KoviContext){return this.call("business_get_metrics",{p_workspace_id:ctx.workspaceId,p_from:input.from??null,p_to:input.to??null},"Business");}
  async listCustomers(input:{search?:string;limit:number},ctx:KoviContext){return this.call("business_list_customers",{p_workspace_id:ctx.workspaceId,p_search:input.search??null,p_limit:input.limit},"Business");}
  async getSales(input:{from?:string;to?:string;limit:number},ctx:KoviContext){return this.call("business_get_sales",{p_workspace_id:ctx.workspaceId,p_from:input.from??null,p_to:input.to??null,p_limit:input.limit},"Business");}
}
