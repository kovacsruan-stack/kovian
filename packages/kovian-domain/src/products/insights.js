import { finiteNumber } from "../shared.js";
export function buildKpi({ id, label, value, unit = "count", period, source }) {
  if (typeof id !== "string" || !id.trim()) throw new Error("id is required.");
  if (typeof label !== "string" || !label.trim()) throw new Error("label is required.");
  if (typeof period !== "string" || !period.trim()) throw new Error("period is required.");
  if (typeof source !== "string" || !source.trim()) throw new Error("source is required.");
  return Object.freeze({ id, label, value: finiteNumber(value, "value", { min: -Number.MAX_SAFE_INTEGER, max: Number.MAX_SAFE_INTEGER }), unit, period, source });
}
