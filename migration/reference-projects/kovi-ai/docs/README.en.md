# Documentation index — KOVI AI

Documentation for the KOVIAN ecosystem's intelligence and orchestration layer. This index improves navigation without changing existing document paths.

## Architecture and ecosystem vision

- [Main architecture](../ARCHITECTURE.md)
- [KOVIAN global roadmap](KOVIAN_GLOBAL_ROADMAP.md)
- [KOVIAN master specification](KOVIAN_MASTER_SPECIFICATION.md)
- [KOVIAN OS architecture](KOVIAN_OS_ARCHITECTURE.md)
- [Strategic blueprint](KOVIAN_STRATEGIC_BLUEPRINT.md)
- [KOVI platform vision](KOVI_PLATFORM_VISION.md)
- [Source architecture audit](SOURCE_ARCHITECTURE_AUDIT.md)

## Runtime, models, and intelligence

- [Model gateway](KOVI_MODEL_GATEWAY.md)
- [Runtime implementation status](KOVI_RUNTIME_IMPLEMENTATION_STATUS.md)
- [Executable local runtime](KOVI_LOCAL_EXECUTABLE.md)
- [Local runtime](LOCAL_RUNTIME.md)
- [Memory API](MEMORY_API.md)
- [Free-first provider architecture](FREE_FIRST_PROVIDER_ARCHITECTURE.md)
- [Free providers](FREE_PROVIDERS.md)
- [Creative and multimodal capabilities](KOVI_CREATIVE_AND_MULTIMODAL.md)
- [Voice platform](KOVI_VOICE_PLATFORM.md)

## Tools, integrations, and projects

- [Integrations](INTEGRATIONS.md)
- [KOVI integration platform](KOVI_INTEGRATION_PLATFORM.md)
- [External connector coverage](KOVI_EXTERNAL_CONNECTOR_COVERAGE.md)
- [Configuration and integrations](KOVI_CONFIGURATION_AND_INTEGRATIONS.md)
- [n8n workflow contract](N8N_WORKFLOW_CONTRACT.md)
- [Project Builder architecture](KOVI_PROJECT_BUILDER_ARCHITECTURE.md)
- [Project template contract](KOVI_PROJECT_TEMPLATE_CONTRACT.md)
- [Commercial delivery model](COMMERCIAL_DELIVERY_MODEL.md)
- [Commercial factory operating model](KOVI_COMMERCIAL_FACTORY_OPERATING_MODEL.md)

## Security, privacy, and governance

- [KOVIAN security matrix](KOVIAN_SECURITY_MATRIX.md)
- [KOVI security control matrix](KOVI_SECURITY_CONTROL_MATRIX.md)
- [Privacy and data governance](PRIVACY_DATA_GOVERNANCE.md)
- [Capability matrix](KOVIAN_CAPABILITY_MATRIX.md)
- [Evidence model](KOVI_EVIDENCE_MODEL.md)
- [Completion control matrix](COMPLETION_CONTROL_MATRIX.md)

## Quality, validation, and operations

- [Full validation runbook](FULL_VALIDATION_RUNBOOK.md)
- [Local QA standard](LOCAL_QA_STANDARD.md)
- [Online QA standard](ONLINE_QA_STANDARD.md)
- [KOVIAN validation engine](KOVIAN_VALIDATION_ENGINE.md)
- [Production operations](PRODUCTION_OPERATIONS.md)
- [Production database preflight](ECOSYSTEM_PRODUCTION_DATABASE_PREFLIGHT.md)
- [MVP audit](MVP_AUDIT.md)

## Roadmap and continuity

- [Roadmap](ROADMAP.md)
- [Implementation status](IMPLEMENTATION_STATUS.md)
- [KOVIAN next implementation block](KOVIAN_NEXT_IMPLEMENTATION_BLOCK.md)
- [KOVI next control-plane execution block](KOVI_NEXT_EXECUTION_CONTROL_PLANE.md)
- [Remaining implementation scope](REMAINING_IMPLEMENTATION_SCOPE.md)
- [Rebuild blueprint](REBUILD_BLUEPRINT.md)
- [Rebuild foundation](REBUILD_FOUNDATION.md)
- [Rebuild inventory](REBUILD_INVENTORY.md)
- [API and flow rebuild](REBUILD_API_AND_FLOWS.md)
- [Project context](PROJECT_CONTEXT.md)
- [Chat continuity state](KOVIAN_CHAT_CONTINUITY_STATE.md)

## Architecture decisions

- [General ADRs](decisions/)
- [KOVI product ADRs](adr/)

## Maintenance rules

1. Keep AI orchestration separate from domain products' sources of truth.
2. Apply authentication, authorization, scopes, and explicit approval to tools.
3. Treat external context and retrieved content as untrusted data.
4. Never let the model bypass domain controls or perform sensitive mutations without governance.
5. Do not move artifacts, code, or documentation without mapping builds, deployment, scripts, and consumers.
6. Distinguish implemented code, validated integration, deployed environment, and production readiness.
7. Record actual test, QA, and validation evidence.
8. Describe Vibecoding transparently with human accountability.

## Contributor and agent instructions

Read the repository-specific [AGENTS.md](../AGENTS.md) before changing code, documentation, or infrastructure. It defines the project scope, validation commands, security boundaries, generated-file policy, and safe structural-change criteria.
- [Repository structure map](REPOSITORY_MAP.md) — directory responsibilities and maintenance guidance.
