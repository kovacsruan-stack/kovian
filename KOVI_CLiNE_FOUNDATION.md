# KOVI Cline Foundation

## Decision

KOVI adopts the Cline architecture as its agent-engine foundation, implemented as a derivative architecture rather than a blind copy.

Cline source is licensed under Apache License 2.0. KOVI must preserve applicable upstream license and attribution notices for reused/derived source and must mark modified files where required by the license.

Upstream: https://github.com/cline/cline

## Target architecture

KOVI preserves the separation of concerns used by Cline:

- shared contracts and utilities
- LLM/provider abstractions
- agent/runtime layer
- core orchestration
- applications and interfaces
- SDK
- evaluation infrastructure

KOVI adds ecosystem-specific layers:

- architecture-engine
- project-factory
- qa-engine
- security-engine
- deployment-engine
- portfolio-engine
- cost-guard
- project-memory/evolution

## Product boundary

KOVI AI owns intelligence, orchestration and development automation.

KOVIAN remains the ecosystem control plane.

Domain repositories remain the source of truth for domain data and workflows.

## Delivery lifecycle

IDEA -> REQUIREMENTS -> ARCHITECTURE -> IMPLEMENTATION -> VALIDATION -> QA -> SECURITY -> DEPLOYMENT -> SMOKE TEST -> DOCUMENTATION -> PORTFOLIO

## Non-goals

- Do not duplicate domain ownership inside KOVI.
- Do not bypass production validation.
- Do not run unbounded agent/tool retries.
- Do not expose secrets to model context unless explicitly required by a secure tool contract.
