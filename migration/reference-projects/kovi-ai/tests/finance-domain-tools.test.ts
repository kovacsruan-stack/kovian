import { describe, expect, it, vi } from "vitest";
import { createDomainTools, type DomainToolDependencies } from "../src/domain/tools/tool-factory.js";

const context={requestId:"req-1",workspaceId:"00000000-0000-0000-0000-000000000001",userId:"00000000-0000-0000-0000-000000000002"} as any;

function deps():DomainToolDependencies{
 const no=async()=>({ok:true});
 return {
  fitness:{getStudent:no,listStudents:no,getProgress:no,getStudentContext:no,getActionCatalog:no},
  finance:{listAccounts:no,getBalance:no,listTransactions:no,getRevenue:no,getContext:no,getContextSummary:no,getForecast:no,getRisk:no,getCashFlow:no},
  business:{getMetrics:no,listCustomers:no,getSales:no}
 };
}

describe("Finance domain tools",()=>{
 it("exposes the complete read-only Finance federation surface",()=>{
  const tools=createDomainTools(deps()).filter(x=>x.domain==="finance");
  expect(tools.map(x=>x.name)).toEqual([
   "finance.list_accounts","finance.get_balance","finance.list_transactions","finance.get_revenue",
   "finance.get_context","finance.get_context_summary","finance.get_forecast","finance.get_risk","finance.get_cash_flow"
  ]);
  expect(tools.every(x=>x.requiresConfirmation===false)).toBe(true);
  expect(tools.every(x=>x.requiredPermissions.includes("finance.read"))).toBe(true);
 });
 it("bounds forecast and transaction inputs",()=>{
  const tools=createDomainTools(deps());
  const forecast=tools.find(x=>x.name==="finance.get_forecast")!;
  const transactions=tools.find(x=>x.name==="finance.list_transactions")!;
  expect(forecast.validate({from:"2026-09-23"})).toEqual({from:"2026-09-23",days:30});
  expect(()=>forecast.validate({from:"2026-09-23",days:366})).toThrow();
  expect(transactions.validate({limit:100})).toEqual({limit:100});
  expect(()=>transactions.validate({limit:101})).toThrow();
 });
});
