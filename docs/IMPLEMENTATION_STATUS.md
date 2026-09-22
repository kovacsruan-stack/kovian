# KOVIAN implementation status

This file tracks implementation checkpoints only. A checkpoint is not a substitute for a successful local build, test run, or CI run.

## Current validation model

The canonical integration environment is the developer workstation using the sibling repositories:
- kovian
- kovi-ai
- kovian-finance
- kovian-fitness

Render is not required for local validation.

## Latest checkpoint SHAs
- KOVIAN: f7e2664c2d5869ba73618c0a0c55a973297bae30
- Finance: 29e13fb327feda10ec3198d2d1fe0dad1b477cfc
- Fitness: c6c6f8815dea70254298b9cfdee67a28529c5f97
- KOVI AI: 2e6e548916d37c2b18fc4c426e351e3c3eb7ccbc

No workflow run was returned by the GitHub workflow-run lookup for these latest documentation checkpoints. Do not interpret that as pass or fail; the code changes still require observed CI/build execution.


## 2026-09-20 mobile/security continuation
- Gateway exposes the KOVI AI API route.
- Baseline gateway security headers are enabled.
- Fitness and Finance have independently installable PWA surfaces; KOVI AI has a functional mobile chat surface.
- Latest KOVI AI security/memory/RAG work is committed, but no successful CI/build is inferred without observed execution.


## Latest workstation/KOVI DEV checkpoint

- KOVI DEV now has governed repository inspection for the four existing repositories.
- GitHub access is allowlisted across KOVIAN, KOVI AI, Finance and Fitness in the local environment examples.
- KOVI can create isolated branches, atomic commits and draft pull requests through confirmation-gated tools.
- Critical security/configuration paths are protected from direct automated commits.
- Local verification is explicitly opt-in, repository allowlisted and restricted to mounted /workspace repositories.
- The KOVIAN Compose stack mounts all four repositories for workstation-first integration testing.
- Finance and Fitness build contexts are corrected to the sibling-repository layout.
- Render is not part of the local validation path.


## 2026-09-20 federation and verifier hardening
- KOVI AI Finance reads can use the Finance-owned internal API instead of direct Supabase RPC access.
- Finance local Compose wiring now supplies the domain credential required by the internal API.
- KOVI DEV local verification now restricts command arguments as well as command names, preventing arbitrary Node/npm/npx execution.
- Finance outbox and rule schedulers now expose reliability counters for local/Prometheus observability.
- Fitness federation tests cover signed-identity replay and tamper rejection.
- These checkpoints still require workstation execution before being considered validated.


## 2026-09-20 KOVI runtime expansion

- KOVI AI now has explicit agent, integration, approval, job and event runtime primitives.
- n8n is defined as the external integration execution adapter, not a domain source of truth.
- External integration capabilities registered: WhatsApp, Telegram, email, Google Calendar, Google Drive, Microsoft 365, webhooks and generic HTTP.
- KOVI jobs persist in the `kovi.jobs` table and recover queued work on process startup.
- Integration execution is audited through the existing KOVI audit service.
- KOVIAN registry/contracts now include KOVI n8n, agent, job, event and approval contracts.
- Local build/test execution is still required before these changes are considered validated.


## 2026-09-20 KOVI runtime expansion
- KOVI AI now has initial agent, event, job, approval and external integration runtime foundations.
- n8n is explicitly scoped as an external integration executor rather than a domain source of truth.
- Local Compose includes n8n at port 5678 and KOVI AI is wired to its governed webhook boundary.
- KOVIAN registry includes agent, automation, tool and integration contracts.
- These additions require workstation typecheck/test and Compose execution before being considered validated.

- Operational completion is now governed by `docs/OPERATIONAL_COMPLETION_MODEL.md`; implementation-scope percentages must not be reported as production or operational readiness.

- KOVI runtime persistence now includes jobs, events and approvals in the KOVI schema.
- External integration execution has explicit operation allowlists, idempotency and one-time approval consumption.
