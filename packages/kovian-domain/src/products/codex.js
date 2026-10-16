import { requiredString, enumValue, createId } from "../shared.js";
export function createTask(input) {
  return { id: input.id ?? createId("task"), title: requiredString(input.title, "title", 180), repository: requiredString(input.repository, "repository", 300), objective: requiredString(input.objective, "objective", 3000), status: enumValue(input.status ?? "queued", ["queued","running","review","completed","failed","cancelled"], "status"), requiresApproval: input.requiresApproval !== false, approvedBy: input.approvedBy ?? null };
}
export function canExecuteTask(task) {
  return task.status === "queued" && (!task.requiresApproval || Boolean(task.approvedBy));
}
