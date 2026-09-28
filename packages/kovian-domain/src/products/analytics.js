import { finiteNumber } from "../shared.js";
export function aggregateBy(items, keyOf, valueOf = () => 1) {
  const groups = new Map();
  for (const item of items) {
    const key = String(keyOf(item));
    const value = finiteNumber(valueOf(item), "aggregate value", { min: -Number.MAX_SAFE_INTEGER, max: Number.MAX_SAFE_INTEGER });
    const previous = groups.get(key) ?? { key, count: 0, total: 0 };
    previous.count += 1; previous.total += value; groups.set(key, previous);
  }
  return [...groups.values()].sort((a,b) => a.key.localeCompare(b.key));
}
export function percentageChange(current, previous) {
  finiteNumber(current, "current", { min: 0 }); finiteNumber(previous, "previous", { min: 0 });
  if (previous === 0) return current === 0 ? 0 : null;
  return ((current - previous) / previous) * 100;
}
