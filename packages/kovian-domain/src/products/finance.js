import { DomainError, requiredString, enumValue, createId, isoDate } from "../shared.js";
import { sumMinorUnits } from "../money.js";

const DIRECTIONS = ["income", "expense"];
const STATUSES = ["draft", "posted", "void"];

export function createLedgerEntry(input) {
  if (!input || typeof input !== "object" || Array.isArray(input)) {
    throw new DomainError("Ledger entry must be an object.", "INVALID_LEDGER_ENTRY");
  }
  if (!Number.isSafeInteger(input.amountMinor) || input.amountMinor <= 0) {
    throw new DomainError("amountMinor must be a positive integer in minor units.", "INVALID_MONEY");
  }
  return {
    id: input.id ?? createId("entry"),
    description: requiredString(input.description, "description", 180),
    amountMinor: input.amountMinor,
    direction: enumValue(input.direction, DIRECTIONS, "direction"),
    date: isoDate(input.date),
    category: requiredString(input.category, "category", 100),
    status: enumValue(input.status ?? "posted", STATUSES, "status"),
    accountId: requiredString(input.accountId, "accountId", 200),
  };
}

export function summarizeLedger(entries) {
  if (!Array.isArray(entries)) {
    throw new DomainError("entries must be an array.", "INVALID_LEDGER_ENTRIES");
  }
  for (const entry of entries) {
    if (!entry || typeof entry !== "object" || Array.isArray(entry)) {
      throw new DomainError("Ledger contains an invalid entry.", "INVALID_LEDGER_ENTRY");
    }
    if (!STATUSES.includes(entry.status) || !DIRECTIONS.includes(entry.direction)) {
      throw new DomainError("Ledger entry has an invalid status or direction.", "INVALID_LEDGER_ENTRY");
    }
    if (!Number.isSafeInteger(entry.amountMinor) || entry.amountMinor <= 0) {
      throw new DomainError("Ledger amounts must be positive integer minor units.", "INVALID_MONEY");
    }
  }
  const posted = entries.filter(entry => entry.status === "posted");
  const income = sumMinorUnits(posted.filter(entry => entry.direction === "income").map(entry => entry.amountMinor));
  const expenses = sumMinorUnits(posted.filter(entry => entry.direction === "expense").map(entry => entry.amountMinor));
  return { incomeMinor: income, expenseMinor: expenses, balanceMinor: income - expenses, entries: posted.length };
}
