import { DomainError, finiteNumber } from "../shared.js";

export function aggregateBy(items, keyOf, valueOf = () => 1) {
  if (!Array.isArray(items)) throw new DomainError("items must be an array.", "INVALID_AGGREGATE_ITEMS");
  if (typeof keyOf !== "function" || typeof valueOf !== "function") {
    throw new DomainError("keyOf and valueOf must be functions.", "INVALID_AGGREGATE_CALLBACK");
  }
  const groups = new Map();
  for (const item of items) {
    const rawKey = keyOf(item);
    if (rawKey == null || (typeof rawKey === "object" || typeof rawKey === "function" || typeof rawKey === "symbol")) {
      throw new DomainError("Aggregate keys must be scalar values.", "INVALID_AGGREGATE_KEY");
    }
    const key = String(rawKey);
    const value = finiteNumber(valueOf(item), "aggregate value", { min: -Number.MAX_SAFE_INTEGER, max: Number.MAX_SAFE_INTEGER });
    const previous = groups.get(key) ?? { key, count: 0, total: 0 };
    if (previous.count >= Number.MAX_SAFE_INTEGER) throw new DomainError("Aggregate count exceeds safe integer range.", "AGGREGATE_OVERFLOW");
    const total = previous.total + value;
    if (!Number.isFinite(total) || Math.abs(total) > Number.MAX_SAFE_INTEGER) {
      throw new DomainError("Aggregate total exceeds supported range.", "AGGREGATE_OVERFLOW");
    }
    previous.count += 1;
    previous.total = total;
    groups.set(key, previous);
  }
  return [...groups.values()].sort((a,b) => a.key.localeCompare(b.key));
}

export function percentageChange(current, previous) {
  const currentValue = finiteNumber(current, "current", { min: 0 });
  const previousValue = finiteNumber(previous, "previous", { min: 0 });
  if (previousValue === 0) return currentValue === 0 ? 0 : null;
  return ((currentValue - previousValue) / previousValue) * 100;
}
