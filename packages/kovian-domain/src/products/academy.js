import { requiredString, finiteNumber, enumValue, createId } from "../shared.js";
export function createCourse(input) {
  return { id: input.id ?? createId("course"), title: requiredString(input.title, "title", 180), instructorId: requiredString(input.instructorId, "instructorId", 200), status: enumValue(input.status ?? "draft", ["draft","published","archived"], "status"), lessons: finiteNumber(input.lessons ?? 0, "lessons", { min: 0, max: 10000, integer: true }), durationMinutes: finiteNumber(input.durationMinutes ?? 0, "durationMinutes", { min: 0, max: 1_000_000, integer: true }) };
}
export function completionRate(completed, total) {
  finiteNumber(completed, "completed", { min: 0, integer: true }); finiteNumber(total, "total", { min: 0, integer: true });
  if (completed > total) throw new Error("completed cannot exceed total.");
  return total === 0 ? 0 : Math.round((completed / total) * 10000) / 100;
}
