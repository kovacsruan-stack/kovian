import { requiredString, enumValue, createId, isoDate } from "../shared.js";
import { sumMinorUnits } from "../money.js";
export function createLedgerEntry(input) {
  if (!Number.isSafeInteger(input.amountMinor) || input.amountMinor <= 0) throw new Error("amountMinor must be a positive integer in minor units.");
  return { id: input.id ?? createId("entry"), description: requiredString(input.description, "description", 180), amountMinor: input.amountMinor, direction: enumValue(input.direction, ["income","expense"], "direction"), date: isoDate(input.date), category: requiredString(input.category, "category", 100), status: enumValue(input.status ?? "posted", ["draft","posted","void"], "status"), accountId: requiredString(input.accountId, "accountId", 200) };
}
export function summarizeLedger(entries) {
  const posted = entries.filter(e => e.status === "posted");
  const income = sumMinorUnits(posted.filter(e => e.direction === "income").map(e => e.amountMinor));
  const expenses = sumMinorUnits(posted.filter(e => e.direction === "expense").map(e => e.amountMinor));
  return { incomeMinor: income, expenseMinor: expenses, balanceMinor: income - expenses, entries: posted.length };
}
