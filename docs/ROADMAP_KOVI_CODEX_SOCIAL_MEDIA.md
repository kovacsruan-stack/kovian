# KOVI Codex + KOVIAN Social Media — Delivery Roadmap

## Product placement

- KOVI AI: shared intelligence/orchestration capabilities.
- KOVI Codex: development workspace and safe code-change lifecycle.
- KOVIAN Social Media: social analytics, paid-media reporting and experiment tracking.
- KOVIAN control plane: shared design system, product registry, compatibility and release governance.

## Shared requirements

- Official KOVIAN identity and the same canonical design tokens.
- Shared navigation patterns, typography, spacing, forms, tables, empty/loading/error states and responsive behavior.
- Product-specific accent colors may differ, but semantic states and accessibility behavior stay consistent.
- Separate data stores and permissions by product; visual unity must not imply unrestricted data sharing.
- Reuse existing/free tooling where possible; no GitHub Actions requirement.

## Implementation order

1. Lock product requirements and security boundaries.
2. Build responsive frontends using the shared tokens.
3. Implement authentication, project/workspace isolation and audit trails.
4. KOVI Codex: GitHub read-only → proposed diffs → branch/PR actions with approval.
5. KOVIAN Social Media: CSV import → normalized metrics → official read-only provider connectors.
6. Add AI summaries with traceable evidence and usage limits.
7. Implement local Codex companion separately; do not claim PC access before pairing and validation.
8. Run build, typecheck, tests, browser QA, security review and accessibility checks.
9. Deploy only after a successful release gate and explicit approval.

## Current blocker

The free AppDeploy daily deployment quota was exhausted when initial deployment instructions were requested; new deployments are paused until 2026-09-28T00:00:00Z. Do not retry before the reset. Existing GitHub work can continue. This quota is separate from GitHub repository edits.

## Definition of done

- Both products have functioning authenticated MVPs, not just mock dashboards.
- KOVI Codex has safe repository workflows and a separately paired local companion for PC changes.
- Social Media supports validated imports and at least one official read-only integration, subject to provider eligibility.
- Both products pass build/type/test/browser QA and have deployment/rollback notes.
- All product frontends use synchronized KOVIAN design tokens and the exact official logo asset.
