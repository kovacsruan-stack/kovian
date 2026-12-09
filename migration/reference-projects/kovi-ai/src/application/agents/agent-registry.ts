import type {KoviAgentDefinition} from "../../core/contracts/kovi-platform.js";

export class AgentRegistry {
  private readonly agents = new Map<string, KoviAgentDefinition>();

  register(agent: KoviAgentDefinition) {
    if (this.agents.has(agent.id)) throw new Error("Duplicate KOVI agent: " + agent.id);
    this.agents.set(agent.id, agent);
  }

  get(id: string) { return this.agents.get(id); }

  list() { return [...this.agents.values()].filter(a => a.enabled).map(({systemPrompt: _systemPrompt, ...publicAgent}) => publicAgent); }
}
