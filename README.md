# KOVIAN

Technology ecosystem control plane.

**Tagline:** Technology forged for human performance.

KOVIAN is the central repository for the KOVIAN ecosystem. It does not replace product repositories or KOVI AI. It defines how the ecosystem is organized, versioned, integrated, governed and delivered.

## Ecosystem

- KOVI AI — intelligence, orchestration, agent runtime and development automation
- KOVIAN Fitness — fitness domain product and source of truth
- KOVIAN Finance — financial domain product and source of truth
- KOVIAN Business — business operations and CRM
- KOVIAN Analytics — cross-domain analytics and BI
- KOVIAN Marketplace — ecosystem commerce and partner surface

## Central role

This repository is the ecosystem control plane for product/repository registry, architecture and dependency maps, shared contracts, product capabilities and compatibility, environment topology, cross-product release coordination, Factory references, governance, and completion checkpoints.

KOVI AI remains the generative intelligence and orchestration layer. Domain products remain the sources of truth for their own domain facts.

## Canonical repositories

| Product | Repository | Role |
|---|---|---|
| KOVIAN | kovacsruan-stack/kovian | Ecosystem control plane |
| KOVI AI | kovacsruan-stack/kovi-ai | Intelligence/orchestration |
| KOVIAN Fitness | kovacsruan-stack/kovian-fitness | Fitness domain |
| KOVIAN Finance | kovacsruan-stack/kovian-finance | Finance domain |

## KOVI Intelligence Architecture

KOVI is governed as an intelligence platform rather than a single model. The platform registry covers core intelligence, multi-agent orchestration, memory/knowledge, research, evaluation, simulation, proactive intelligence, computer use, digital twin, autonomous development, security and operations. Runtime implementations remain versioned and are promoted only after tests, evidence and release gates pass.
## Quality and local QA standard

Every product change follows the same delivery gate: inspect the affected domain, implement the smallest production-safe change, run automated validation, run local browser QA for user-facing flows when applicable, review the diff, and only then promote the change.

### Canonical verification order

1. Static/type/compile validation
2. Unit and integration tests
3. Security and dependency checks
4. Local runtime verification
5. Local browser QA for frontend and end-to-end flows
6. Regression review against the ecosystem contracts
7. Commit with a focused message

Local QA is mandatory for UI changes. The browser should validate the actual running application rather than relying only on source inspection or build success. Backend-only changes still require the strongest applicable automated validation.

See docs/LOCAL_QA_STANDARD.md for the reusable checklist.


## Local validation without GitHub Actions

The control plane includes a local validation gate that does not consume GitHub Actions minutes or credits. From the repository root, run:

```bash
bash scripts/validate_local.sh
```

It checks Ruby and Python syntax, JSON/YAML parsing, product/integration registry consistency, platform foundations, release-readiness metadata, and the Python unit-test suite. It does not deploy, start Docker, or call external services. Product-specific builds and browser QA must still be run in their respective repositories.

