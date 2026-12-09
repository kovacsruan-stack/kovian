# KOVI Commercial Factory Operating Model

## Objective
KOVI AI is the commercial software factory of KOVIAN. Every client project follows a durable, evidence-driven lifecycle.

## Lifecycle
BRIEFING -> DISCOVERY -> SPECIFICATION -> ARCHITECTURE -> PLAN -> WORKTREES -> AGENTS -> BUILD -> VERIFY -> SECURITY -> PREVIEW -> INTEGRATION -> STAGING -> REVIEW -> APPROVAL -> RELEASE -> DEPLOY -> MONITOR -> MAINTAIN

## Non-negotiable gates
1. Scope is explicit.
2. Project and workspace are isolated.
3. Every implementation task has acceptance criteria.
4. Verification is deterministic where possible.
5. Agent claims are never sufficient evidence.
6. Risky actions require approval.
7. Production execution is governed.
8. Delivery includes evidence and known limitations.
9. Rollback information is retained.
10. Customer projects never share credentials or writable workspaces by default.

## Factory artifacts
Each commercial project should maintain:
- project manifest
- product specification
- architecture plan
- validation profile
- task graph
- worktree record
- agent assignments
- execution records
- CI feedback
- verification evidence
- security findings
- preview/staging records
- release gate decision
- deployment record
- cost ledger
- delivery report
- maintenance state

## Failure handling
A failed gate creates an actionable repair candidate. Repair is bounded by retry/cycle limits and re-enters validation. Critical security, isolation or authorization failures block release.

## Customer delivery
The delivery package contains the version/commit, validation summary, evidence references, deployment state, rollback procedure, environment requirements and unresolved limitations.

## External references
External open-source projects are research inputs only. KOVIAN contracts, security controls, domain ownership and approval boundaries remain authoritative.
