import { requiredString, optionalString, enumValue, createId } from "../shared.js";
export function createOrganization(input) {
  return { id: input.id ?? createId("org"), name: requiredString(input.name, "name", 180), legalName: optionalString(input.legalName, "legalName", 220), taxId: optionalString(input.taxId, "taxId", 40), status: enumValue(input.status ?? "active", ["active","suspended","closed"], "status"), timezone: requiredString(input.timezone ?? "America/Sao_Paulo", "timezone", 80) };
}
