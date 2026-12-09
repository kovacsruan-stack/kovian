import type {KoviIntegrationDefinition} from "../../core/contracts/kovi-platform.js";

export class IntegrationRegistry {
  private readonly integrations = new Map<string, KoviIntegrationDefinition>();

  register(integration: KoviIntegrationDefinition) {
    if (this.integrations.has(integration.id)) throw new Error("Duplicate KOVI integration: " + integration.id);
    this.integrations.set(integration.id, integration);
  }

  get(id: string) { return this.integrations.get(id); }

  list() { return [...this.integrations.values()].filter(i => i.enabled); }
}
