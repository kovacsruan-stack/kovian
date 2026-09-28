import { requiredString, finiteNumber, enumValue, createId } from "../shared.js";
export function createProduct(input) {
  return { id: input.id ?? createId("product"), sku: requiredString(input.sku, "sku", 80), name: requiredString(input.name, "name", 180), priceMinor: finiteNumber(input.priceMinor, "priceMinor", { min: 0, max: Number.MAX_SAFE_INTEGER, integer: true }), stock: finiteNumber(input.stock, "stock", { min: 0, max: 1_000_000_000, integer: true }), status: enumValue(input.status ?? "active", ["active","draft","archived"], "status") };
}
export function reserveStock(product, quantity) {
  const qty = finiteNumber(quantity, "quantity", { min: 1, max: 1_000_000, integer: true });
  if (product.status !== "active") throw new Error("Product is not available.");
  if (product.stock < qty) throw new Error("Insufficient stock.");
  return { ...product, stock: product.stock - qty };
}
