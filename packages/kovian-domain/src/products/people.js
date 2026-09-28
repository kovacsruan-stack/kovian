import { requiredString, optionalString, enumValue, createId } from "../shared.js";
export function createEmployee(input) {
  return { id: input.id ?? createId("person"), name: requiredString(input.name, "name", 160), email: requiredString(input.email, "email", 254).toLowerCase(), teamId: optionalString(input.teamId, "teamId", 120), role: requiredString(input.role, "role", 120), status: enumValue(input.status ?? "active", ["active","leave","inactive"], "status") };
}
