# KOVIAN Fitness — KOVI Builder Integration Contract

Status: IMPLEMENTED FOUNDATION — 2026-09-21

## Domain ownership
Fitness remains the authoritative source for student, training, assessment, attendance, progression, safety and deterministic Student 360 data. KOVI AI owns generative reasoning and orchestration.

## Builder-safe capabilities
- inspect domain capabilities through explicit contracts;
- consume bounded read-only context through signed federation;
- expose versioned action catalogs separately from action execution;
- preserve trainer/client authorization;
- preserve safety and human approval before mutation;
- expose evidence and provenance for AI-assisted decisions.

## Project-builder integration rules
1. KOVI may inspect Fitness architecture through governed repository access.
2. KOVI may request read-only domain context.
3. KOVI must not write directly to Fitness persistence.
4. Fitness mutations remain behind Fitness-owned services and approvals.
5. Generated code must preserve LGPD, tenant isolation, safety and provenance controls.
6. Production deployment requires Fitness release gates and evidence.

## External reference adoption
Patterns from software factories, coding agents, sandbox runtimes and workflow engines may be adapted, but Fitness remains the domain source of truth.
