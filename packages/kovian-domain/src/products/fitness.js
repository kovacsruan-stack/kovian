import { requiredString, optionalString, finiteNumber, enumValue, createId, isoDate } from "../shared.js";
export function createMember(input) {
  return { id: input.id ?? createId("member"), name: requiredString(input.name, "name", 160), email: optionalString(input.email, "email", 254).toLowerCase(), status: enumValue(input.status ?? "active", ["active","paused","cancelled"], "status"), planId: requiredString(input.planId, "planId", 120), startedOn: isoDate(input.startedOn, "startedOn") };
}
export function createWorkout(input) {
  return { id: input.id ?? createId("workout"), memberId: requiredString(input.memberId, "memberId", 200), title: requiredString(input.title, "title", 160), date: isoDate(input.date), durationMinutes: finiteNumber(input.durationMinutes, "durationMinutes", { min: 1, max: 600, integer: true }), exercises: (input.exercises ?? []).map((e, i) => ({ name: requiredString(e.name, `exercises[${i}].name`, 120), sets: finiteNumber(e.sets, "sets", { min: 1, max: 100, integer: true }), reps: requiredString(String(e.reps), "reps", 40) })) };
}
