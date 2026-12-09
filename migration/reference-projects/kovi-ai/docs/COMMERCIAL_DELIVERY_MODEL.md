# KOVI Commercial Delivery Model

## Purpose

KOVI AI is intended to be sold as a governed software-building platform. This document defines the commercial lifecycle independently of any single customer or domain.

## Lifecycle

1. **Briefing** — capture the client's objective and constraints.
2. **Discovery** — create the Project and clarify unknowns.
3. **Requirements** — record business, functional, non-functional, security, data, integration and deployment requirements.
4. **Specification** — generate a structured functional/technical specification.
5. **Architecture** — establish bounded application, data, integration and deployment architecture.
6. **Planning** — generate implementation phases and Project-bound DevTasks.
7. **Approval** — obtain approval for material scope/cost/risk.
8. **Build** — execute governed engineering work.
9. **Verification** — typecheck/lint/tests/build/security checks as applicable.
10. **Repair** — bounded remediation of verification failures.
11. **Preview** — produce an inspectable preview.
12. **Staging** — validate a release candidate in a production-like environment.
13. **Release** — assign an immutable semantic version.
14. **Production** — deploy only through an explicit production gate.
15. **Delivery** — provide the client with the agreed software, documentation and evidence package.
16. **Maintenance** — track subsequent work as new governed Project work.

## Commercial boundaries

KOVI should support pricing and cost estimation, but billing providers and payment credentials remain outside the Project Builder core. The current billing profile is a hook for future commercial integrations, not a payment processor.

Project usage records can track engineering/infrastructure consumption and estimated cost without storing financial credentials.

## Delivery package

A delivery package should contain:
- project identity;
- agreed requirements;
- specification;
- architecture;
- implementation plan;
- important changesets;
- verification/security evidence;
- release identity;
- deployment/environment metadata;
- known limitations;
- operational documentation;
- maintenance handoff.

## Client isolation

Each client/project must have independent:
- data;
- repositories;
- branches/workspaces;
- secrets references;
- execution policy;
- jobs;
- evidence;
- usage/cost;
- integrations;
- deployment environments.

## Reuse

Reusable blueprints and components may accelerate delivery. They must never copy customer data, secrets, credentials or private project context.

## Definition of a commercially deliverable project

A project is commercially deliverable only when:
- requirements are accepted;
- implementation is complete enough for the agreed scope;
- verification evidence exists;
- known security risks are documented;
- release identity exists;
- deployment state is known;
- required approvals are recorded;
- client delivery artifacts are assembled;
- unresolved limitations are explicit.

A code commit alone is not a commercial delivery.
