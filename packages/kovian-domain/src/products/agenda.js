import { requiredString, optionalString, enumValue, createId, isoDate } from "../shared.js";
export function createAppointment(input) {
  const date = isoDate(input.date);
  if (typeof input.startTime !== "string" || !/^([01]\d|2[0-3]):[0-5]\d$/.test(input.startTime)) throw new Error("startTime must use HH:MM.");
  if (typeof input.endTime !== "string" || !/^([01]\d|2[0-3]):[0-5]\d$/.test(input.endTime) || input.endTime <= input.startTime) throw new Error("endTime must be after startTime.");
  return { id: input.id ?? createId("appt"), title: requiredString(input.title, "title", 160), date, startTime: input.startTime, endTime: input.endTime, ownerId: requiredString(input.ownerId, "ownerId", 200), attendeeId: optionalString(input.attendeeId, "attendeeId", 200), status: enumValue(input.status ?? "scheduled", ["scheduled","confirmed","completed","cancelled"], "status"), notes: optionalString(input.notes, "notes") };
}
export function findAppointmentConflicts(candidate, appointments) {
  return appointments.filter(item => item.id !== candidate.id && item.date === candidate.date && item.status !== "cancelled" && item.ownerId === candidate.ownerId && item.startTime < candidate.endTime && candidate.startTime < item.endTime);
}
