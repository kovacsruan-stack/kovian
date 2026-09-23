# KOVI Cline Migration

## Upstream snapshot

- Repository: cline/cline
- Branch: main
- Snapshot: 9c0e4aaee09f6593eb8d06ec4a35bf19b7dc33f1
- Date: 2026-09-23
- License: Apache License 2.0

## Migration policy

KOVI uses Cline as the agent-runtime foundation and adapts it into KOVI's architecture. Existing KOVI orchestration, Project Factory, QA, Security, Deployment, Portfolio, Cost Guard, and project-evolution contracts remain authoritative.

The migration is incremental. Source is migrated in coherent, tested batches instead of replacing the repository wholesale.

## Upstream-to-KOVI mapping

| Cline area | KOVI destination | Status |
|---|---|---|
| shared contracts/utilities | packages/kovi-runtime and packages/* | foundation |
| agent/runtime | packages/kovi-orchestrator + runtime adapters | foundation |
| LLM/provider abstractions | runtime provider layer | planned |
| MCP/tool infrastructure | runtime tool layer | planned |
| CLI | apps/cli | planned |
| VS Code host | apps/vscode | planned |
| SDK | sdk | planned |
| evals | evals | planned |
| docs/config | docs and root config | mapped |

## Explicit exclusions

Never migrate secrets, credentials, local machine state, caches, generated environment state, or unrelated service-specific configuration.

## KOVI extensions

Cline capabilities are extended with:

- Architecture Engine
- Project Factory
- QA Engine
- Security Engine
- Deployment Engine
- Portfolio Engine
- Cost Guard and circuit breaker
- Project Memory / Project Evolution

## Attribution

Cline-derived source remains subject to the Apache License 2.0 and applicable copyright/notice requirements. KOVI is an independent project and is not affiliated with or endorsed by Cline.

## Migration status

The first phase establishes the architecture, attribution, orchestration contracts, Project Factory, QA, Cost Guard, Deployment, and Portfolio foundations. Subsequent phases migrate source-level runtime modules with tests and explicit adaptation boundaries.
