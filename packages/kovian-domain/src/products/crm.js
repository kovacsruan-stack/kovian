import { requiredString, optionalString, enumValue, createId, isoDate } from "../shared.js";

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
  const stages = ["new","discovery","proposal","won","lost"];
  return Object.fromEntries(stages.map(stage => [stage, { count: deals.filter(d => d.stage === stage).length, valueMinor: deals.filter(d => d.stage === stage).reduce((s,d) => s + d.valueMinor, 0) }]));
}
