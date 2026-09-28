import { DomainError, requiredString, finiteNumber, enumValue, createId } from "../shared.js";

export function createProduct(input) {
  if (!input || typeof input !== "object" || Array.isArray(input)) {
    throw new DomainError("Product must be an object.", "INVALID_PRODUCT");
  }
  return {
    id: input.id ?? createId("product"),
    sku: requiredString(input.sku, "sku", 80),
    name: requiredString(input.name, "name", 180),
    priceMinor: finiteNumber(input.priceMinor, "priceMinor", { min: 0, max: Number.MAX_SAFE_INTEGER, integer: true }),
    stock: finiteNumber(input.stock, "stock", { min: 0, max: 1_000_000_000, integer: true }),
    status: enumValue(input.status ?? "active", ["active","draft","archived"], "status")
  };
}

export function reserveStock(product, quantity) {
  if (!product || typeof product !== "object" || Array.isArray(product)) {
    throw new DomainError("Product must be an object.", "INVALID_PRODUCT");
  }
  const qty = finiteNumber(quantity, "quantity", { min: 1, max: 1_000_000, integer: true });
  const status = enumValue(product.status, ["active","draft","archived"], "status");
  const stock = finiteNumber(product.stock, "stock", { min: 0, max: 1_000_000_000, integer: true });
  if (status !== "active") throw new DomainError("Product is not available.", "PRODUCT_UNAVAILABLE");
  if (stock < qty) throw new DomainError("Insufficient stock.", "INSUFFICIENT_STOCK");
  return { ...product, stock: stock - qty };
}
