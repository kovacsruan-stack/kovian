# TEAM RK Reference Matrix

Canonical cross-repository reference map for the KOVIAN ecosystem.

| Repository | Role | Source of truth | Primary validation |
|---|---|---|---|
| kovacsruan-stack/kovian | Control plane | Registry, contracts, governance | Repository integrity + contract checks |
| kovacsruan-stack/kovi-ai | Intelligence | AI/orchestration runtime | Node validation + tests + Chromium QA |
| kovacsruan-stack/kovian-fitness | Fitness domain | Fitness application data and workflows | Java/Maven + frontend tests + Chromium QA |
| kovacsruan-stack/kovian-finance | Finance domain | Finance application data and workflows | Java/Maven + frontend tests + Chromium QA |

## Shared engineering rules

- Prefer production-safe, incremental changes.
- Preserve existing behavior outside the requested scope.
- Never commit secrets, local credentials or machine-specific configuration.
- Use deterministic selectors and real runtime browser checks for UI changes.
- Do not treat a green build as proof of end-to-end correctness.
- Record unresolved blockers rather than weakening validation.

## Integration boundaries

KOVIAN coordinates ecosystem metadata and compatibility. KOVI AI owns intelligence/orchestration concerns. Fitness and Finance own their respective domain facts and workflows.

## Repository references

- registry/repositories.yaml is the canonical repository registry.
- docs/LOCAL_QA_STANDARD.md defines browser QA expectations.
- PROJECT_EVOLUTION.md records ecosystem engineering evolution.
