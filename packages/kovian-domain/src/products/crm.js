import { DomainError, requiredString, optionalString, enumValue, createId, isoDate } from "../shared.js";

const statuses = ["lead", "qualified", "customer", "inactive"];
export function createContact(input) {
  const email = optionalString(input.email, "email", 254).toLowerCase();
  if (email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) throw new Error("email must be valid.");
  return { id: input.id ?? createId("contact"), name: requiredString(input.name, "name", 160), email, phone: optionalString(input.phone, "phone", 40), company: optionalString(input.company, "company", 160), status: enumValue(input.status ?? "lead", statuses), notes: optionalString(input.notes, "notes"), createdAt: input.createdAt ?? new Date().toISOString() };
}
export function createDeal(input) {
  return { id: input.id ?? createId("deal"), contactId: requiredString(input.contactId, "contactId", 200), title: requiredString(input.title, "title", 160), valueMinor: Number.isSafeInteger(input.valueMinor) && input.valueMinor >= 0 ? input.valueMinor : (()=>{throw new Error("valueMinor must be non-negative integer cents.");})(), stage: enumValue(input.stage ?? "new", ["new","discovery","proposal","won","lost"], "stage"), expectedCloseDate: input.expectedCloseDate ? isoDate(input.expectedCloseDate, "expectedCloseDate") : null };
}
export function pipelineSummary(deals) {
  if (!Array.isArray(deals)) throw new DomainError("deals must be an array.", "INVALID_DEALS");
  const stages = ["new","discovery","proposal","won","lost"];
  const summary = Object.fromEntries(stages.map(stage => [stage, { count: 0, valueMinor: 0 }]));
  for (const deal of deals) {
    if (!deal || !Object.hasOwn(summary, deal.stage)) throw new DomainError("Deal has an unsupported stage.", "INVALID_DEAL_STAGE");
    if (!Number.isSafeInteger(deal.valueMinor) || deal.valueMinor < 0) throw new DomainError("Deal value must be non-negative integer minor units.", "INVALID_MONEY");
    const stage = summary[deal.stage];
    if (stage.count >= Number.MAX_SAFE_INTEGER || !Number.isSafeInteger(stage.valueMinor + deal.valueMinor)) {
      throw new DomainError("Pipeline summary exceeds safe integer range.", "AGGREGATE_OVERFLOW");
    }
    stage.count += 1;
    stage.valueMinor += deal.valueMinor;
  }
  return summary;
}
