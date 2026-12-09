import type { ProjectLifecycleStatus } from "./project-model.js";

const transitions: Record<ProjectLifecycleStatus, readonly ProjectLifecycleStatus[]> = {
  intake: ["requirements", "cancelled"],
  requirements: ["specification", "cancelled"],
  specification: ["architecture", "cancelled"],
  architecture: ["provisioning", "cancelled"],
  provisioning: ["implementing", "failed", "cancelled"],
  implementing: ["verifying", "failed", "cancelled"],
  verifying: ["review", "implementing", "failed"],
  review: ["preview", "implementing", "cancelled"],
  preview: ["staging", "implementing", "cancelled"],
  staging: ["awaiting_release", "implementing", "failed"],
  awaiting_release: ["deploying", "implementing", "cancelled"],
  deploying: ["observing", "failed"],
  observing: ["delivered", "maintenance", "failed", "deploying"],
  delivered: ["maintenance"],
  maintenance: ["implementing", "deploying", "cancelled"],
  failed: ["provisioning", "implementing", "cancelled"],
  cancelled: [],
};

export function canTransitionProject(
  current: ProjectLifecycleStatus,
  next: ProjectLifecycleStatus,
): boolean {
  return transitions[current]?.includes(next)??false;
}

export function allowedProjectTransitions(
  current: ProjectLifecycleStatus,
): readonly ProjectLifecycleStatus[] {
  return transitions[current]??[];
}
