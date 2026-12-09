export interface KoviBlueprint {
  id: string;
  version: string;
  name: string;
  description: string;
  stack: string[];
  capabilities: string[];
  dependencies: string[];
  integrations: string[];
  environments: string[];
  securityControls: string[];
  migrationStrategy?: string;
}

export interface BlueprintSelection {
  projectId: string;
  blueprintId: string;
  blueprintVersion: string;
  selectedAt: string;
  selectedBy: string;
  rationale: string;
}
