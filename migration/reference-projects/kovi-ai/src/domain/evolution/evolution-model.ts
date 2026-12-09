export type EvolutionStatus =
  | "observed"
  | "proposed"
  | "simulating"
  | "awaiting_approval"
  | "implementing"
  | "verifying"
  | "released"
  | "rejected"
  | "failed";

export interface EvolutionProposal {
  id: string;
  projectId: string;
  objective: string;
  baseline: string;
  proposedChange: string;
  affectedPaths: string[];
  expectedBenefits: string[];
  risks: string[];
  status: EvolutionStatus;
  requiresApproval: boolean;
  evidenceIds: string[];
  rollbackReference?: string;
}

export function evolutionRequiresApproval(paths: string[]): boolean {
  const protectedPrefixes = [
    ".github/workflows/",
    "src/core/security/",
    "src/config/env.",
    ".env",
    "config/secrets/",
    "secrets/",
  ];
  return paths.some((path) => protectedPrefixes.some((prefix) => path === prefix || path.startsWith(prefix)));
}
