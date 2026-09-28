import { requiredString, enumValue, createId } from "../shared.js";
export function createWorkspace(input) {
  return { id: input.id ?? createId("workspace"), name: requiredString(input.name, "name", 140), ownerId: requiredString(input.ownerId, "ownerId", 200), status: enumValue(input.status ?? "active", ["active","suspended","archived"], "status"), productIds: [...new Set((input.productIds ?? []).map(id => requiredString(id, "productId", 120)))] };
}
export function enableProduct(workspace, productId) {
  const id = requiredString(productId, "productId", 120);
  return { ...workspace, productIds: workspace.productIds.includes(id) ? workspace.productIds : [...workspace.productIds, id] };
}
