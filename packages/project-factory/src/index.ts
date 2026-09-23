export type ProjectTemplate = "web" | "fullstack" | "saas" | "api" | "ai-agent";

export interface ProjectBrief {
  readonly name: string;
  readonly goal: string;
  readonly template: ProjectTemplate;
  readonly requirements: readonly string[];
}

export interface ProjectArtifact {
  readonly path: string;
  readonly purpose: string;
}

export interface ProjectPlan {
  readonly brief: ProjectBrief;
  readonly artifacts: readonly ProjectArtifact[];
  readonly qualityGates: readonly string[];
}

export function createProjectPlan(brief: ProjectBrief): ProjectPlan {
  if (!brief.name.trim()) {
    throw new Error("Project name is required.");
  }

  if (!brief.goal.trim()) {
    throw new Error("Project goal is required.");
  }

  return {
    brief,
    artifacts: [
      { path: "README.md", purpose: "Project overview" },
      { path: "ARCHITECTURE.md", purpose: "Architecture and technical decisions" },
      { path: "SECURITY.md", purpose: "Security controls and risks" },
      { path: "PROJECT_EVOLUTION.md", purpose: "Engineering history" },
      { path: "QA_REPORT.md", purpose: "Validation evidence" },
    ],
    qualityGates: [
      "typecheck",
      "tests",
      "security",
      "runtime",
      "browser-qa",
      "production-build",
      "smoke-test",
    ],
  };
}
