import test from "node:test";
import assert from "node:assert/strict";
import {
  createDeal, pipelineSummary, createCampaign, campaignMetrics, createCourse,
  createProduct, createEmployee, createOrganization, createListing, createPost,
  validateSchedule, createWorkspace, createKpi, createAutomation, mayRunAutomation,
  createNotification, aggregateBy, page, createWorkout, createMember, createModality,
  createPayment, summarizePayments, createAppointment, createLedgerEntry, summarizeLedger, percentageChange, reserveStock
} from "../src/index.js";

test("CRM pipeline summarizes stage count and integer-cent value", () => {
  const deals = [
    createDeal({ contactId:"c1", title:"A", valueMinor:10000, stage:"proposal" }),
    createDeal({ contactId:"c2", title:"B", valueMinor:5000, stage:"proposal" }),
    createDeal({ contactId:"c3", title:"C", valueMinor:2500, stage:"won" })
  ];
  assert.deepEqual(pipelineSummary(deals).proposal, { count:2, valueMinor:15000 });
});
test("campaign metrics handle zero spend and zero conversions", () => {
  assert.equal(campaignMetrics({ spendMinor:0, attributedRevenueMinor:1000, conversions:0 }).roi, null);
  assert.equal(campaignMetrics({ spendMinor:1000, attributedRevenueMinor:1500, conversions:2 }).roi, 0.5);
});
test("catalog and people records normalize and validate", () => {
  assert.equal(createProduct({ sku:"SKU-1", name:"Item", priceMinor:100, stock:2 }).stock, 2);
  assert.equal(createEmployee({ name:"Jo", email:"JO@EXAMPLE.COM", role:"Coach" }).email, "jo@example.com");
  assert.equal(createOrganization({ name:"Acme" }).timezone, "America/Sao_Paulo");
  assert.throws(() => createListing({ sellerId:"s1", title:"X", description:"Y", priceMinor:-1 }));
});
test("scheduled posts require a timestamp", () => {
  const post = createPost({ accountId:"a1", text:"Post", platform:"instagram", status:"scheduled" });
  assert.throws(() => validateSchedule(post));
  assert.equal(validateSchedule({ ...post, scheduledFor:"2026-09-30T12:00:00Z" }).status, "scheduled");
});
test("analytics groups values and pagination reports next cursor", () => {
  assert.deepEqual(aggregateBy([{team:"A",n:2},{team:"A",n:3},{team:"B",n:4}], x=>x.team, x=>x.n), [
    {key:"A",count:2,total:5},{key:"B",count:1,total:4}
  ]);
  assert.deepEqual(page([1,2,3],{limit:2}), {items:[1,2],nextCursor:2,total:3});
});
test("automation defaults to approval and notifications validate recipient", () => {
  const automation = createAutomation({ name:"Notify", trigger:"new lead", action:"send alert" });
  assert.equal(mayRunAutomation(automation), false);
  assert.equal(mayRunAutomation({...automation,status:"active"},{approved:true}), true);
  assert.equal(createNotification({ recipientId:"u1", title:"Hi", body:"Body" }).channel, "in-app");
});
test("fitness records validate training duration and exercise sets", () => {
  const member = createMember({ name:"Ana", planId:"p1", startedOn:"2026-09-01" });
  assert.equal(member.status, "active");
  const workout = createWorkout({ memberId:member.id, title:"A", date:"2026-09-27", durationMinutes:60, exercises:[{name:"Squat",sets:3,reps:10}] });
  assert.equal(workout.exercises[0].sets, 3);
  assert.throws(() => createWorkout({ memberId:"m1", title:"A", date:"2026-09-27", durationMinutes:0 }));
});
test("Gestão modality and payment summaries use minor units", () => {
  const modality = createModality({ tenantId:"t1", name:"Funcional", priceMinor:25000, frequencyPerWeek:3 });
  assert.equal(modality.priceMinor,25000);
  const payment = createPayment({ tenantId:"t1", studentId:"s1", amountMinor:25000, dueDate:"2026-09-10", referenceMonth:"2026-09" });
  assert.equal(summarizePayments([payment]).outstandingMinor,25000);
});
test("appointments reject invalid calendar dates and zero-length ranges", () => {
  assert.throws(() => createAppointment({ title:"X", date:"2026-02-30", startTime:"10:00", endTime:"11:00", ownerId:"u1" }));
  assert.throws(() => createAppointment({ title:"X", date:"2026-09-27", startTime:"10:00", endTime:"10:00", ownerId:"u1" }));
});
test("course completion rejects impossible totals", () => {
  assert.equal(createCourse({ title:"Basics", instructorId:"u1" }).status,"draft");
  assert.throws(() => createCourse({ title:"Basics", instructorId:"u1", lessons:-1 }));
});

test("analytics aggregation rejects object keys and overflowing totals", () => {
  assert.throws(() => aggregateBy([{key:{}}], item=>item.key), { code:"INVALID_AGGREGATE_KEY" });
  assert.throws(() => aggregateBy([{n:Number.MAX_SAFE_INTEGER},{n:Number.MAX_SAFE_INTEGER}], ()=>"all", item=>item.n), { code:"AGGREGATE_OVERFLOW" });
  assert.deepEqual(aggregateBy([{n:0.25},{n:0.5}], ()=>"fraction", item=>item.n), [{key:"fraction",count:2,total:0.75}]);
  assert.throws(() => aggregateBy({}, item=>item), { code:"INVALID_AGGREGATE_ITEMS" });
});

test("CRM pipeline rejects malformed stages and unsafe totals", () => {
  assert.throws(() => pipelineSummary({}), { code:"INVALID_DEALS" });
  assert.throws(() => pipelineSummary([{stage:"unknown",valueMinor:1}]), { code:"INVALID_DEAL_STAGE" });
  assert.throws(() => pipelineSummary([{stage:"won",valueMinor:Number.MAX_SAFE_INTEGER},{stage:"won",valueMinor:1}]), { code:"AGGREGATE_OVERFLOW" });
});

test("finance ledger rejects malformed input and invalid summaries", () => {
  assert.throws(() => createLedgerEntry(null), { code:"INVALID_LEDGER_ENTRY" });
  assert.throws(() => createLedgerEntry({ amountMinor: 1.5 }), { code:"INVALID_MONEY" });
  assert.throws(() => summarizeLedger({}), { code:"INVALID_LEDGER_ENTRIES" });
  assert.throws(() => summarizeLedger([{ status:"posted", direction:"unknown", amountMinor:100 }]), { code:"INVALID_LEDGER_ENTRY" });
  assert.throws(() => summarizeLedger([{ status:"posted", direction:"income", amountMinor:Number.MAX_SAFE_INTEGER + 1 }]), { code:"INVALID_MONEY" });
  assert.deepEqual(summarizeLedger([
    { status:"posted", direction:"income", amountMinor:1000 },
    { status:"posted", direction:"expense", amountMinor:250 },
    { status:"void", direction:"income", amountMinor:900 }
  ]), { incomeMinor:1000, expenseMinor:250, balanceMinor:750, entries:2 });
});

test("percentage change normalizes numeric strings before zero checks", () => {
  assert.equal(percentageChange("0", "0"), 0);
  assert.equal(percentageChange("10", "0"), null);
  assert.equal(percentageChange("15", "10"), 50);
});

test("stock reservation validates product state and inventory", () => {
  assert.throws(() => reserveStock(null, 1), { code: "INVALID_PRODUCT" });
  assert.throws(() => reserveStock({ status: "active", stock: -1 }, 1), { code: "INVALID_NUMBER" });
  assert.throws(() => reserveStock({ status: "draft", stock: 3 }, 1), { code: "PRODUCT_UNAVAILABLE" });
  assert.throws(() => reserveStock({ status: "active", stock: 1 }, 2), { code: "INSUFFICIENT_STOCK" });
});
