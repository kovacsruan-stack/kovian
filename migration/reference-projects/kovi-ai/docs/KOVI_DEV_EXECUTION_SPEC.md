# KOVI DEV Execution Specification

## Target

Turn KOVI DEV from a GitHub integration into a controlled software-engineering runtime.

## Lifecycle

REQUEST
-> PROJECT RESOLUTION
-> REPOSITORY INSPECTION
-> PLAN
-> APPROVAL
-> BRANCH
-> CHANGESET
-> SANDBOX
-> TEST
-> REPAIR LOOP
-> DIFF REVIEW
-> SECURITY REVIEW
-> PR
-> CI
-> HUMAN MERGE/DEPLOY

## Development task state

Every development task should have:
- workspaceId
- projectId
- repository
- branch
- baseBranch
- userId
- request
- plan
- status
- filesChanged
- tests
- securityFindings
- commitSha
- pullRequestNumber
- ciStatus
- approval state
- createdAt
- updatedAt

Suggested states:
queued
inspecting
planned
awaiting_approval
implementing
testing
repairing
reviewing
awaiting_ci
ready_for_human
completed
failed
cancelled

## Sandbox

Never execute arbitrary model-generated commands directly on the KOVI API server.

The sandbox must provide:
- isolated filesystem
- CPU limit
- memory limit
- execution timeout
- process limit
- network policy
- environment-variable allowlist
- secret isolation
- workspace cleanup
- output size limits

Default network policy should deny network access unless the task explicitly needs it and policy allows it.

## Command policy

Commands should be classified:
- safe: read-only project inspection
- build: package build/compile
- test: unit/integration tests
- lint: static analysis
- package: dependency/package operations
- privileged: deployment, infrastructure, destructive database operations

Privileged commands always require an explicit approval gate.

## Change model

Prefer a multi-file Git tree/commit operation for a coherent changeset. Avoid partial updates when several files must change atomically.

Every change should record:
- original SHA
- resulting SHA
- path
- reason
- agent/task
- timestamp

## Verification

A task cannot be marked ready merely because the model says it works.

Minimum verification:
- typecheck when applicable
- lint when applicable
- unit tests
- relevant integration tests
- migration verification for database changes
- security checks
- Git diff review
- CI status when available

## Repair loop

When verification fails:
1. capture exact failure;
2. identify probable cause;
3. inspect relevant code;
4. create a repair patch;
5. rerun the narrow failing check;
6. rerun the complete verification suite;
7. stop after a configurable maximum number of repair cycles;
8. surface unresolved failures to the human.

## Agents

Initial specialized roles:
- Architect
- Developer
- Reviewer
- Tester
- Security Engineer
- Database Engineer
- DevOps Engineer
- Documentation Engineer

The orchestrator should not blindly invoke every role. It should select roles according to task classification.

## Human control

KOVI may autonomously inspect and analyze.

KOVI must obtain explicit approval before:
- source writes when running in approval mode;
- destructive database changes;
- production deployment;
- merge;
- credential changes;
- changes to security policy.

## Product awareness

A KOVIAN repository is not just code. KOVI should load:
- README
- architecture
- roadmap
- database migrations
- environment contract
- coding conventions
- test conventions
- security policy
- project memory

This allows requests such as "continue the next macroblock" to be resolved from project state rather than from a generic coding prompt.


## Verification Runtime

The verification layer classifies typecheck, lint, test, build and security checks. Commands are executed through an allowlist with shell disabled, a deny-network contract, bounded timeout and bounded output. Failures enter a bounded repair loop. Arbitrary execution is intentionally not exposed through HTTP until a real isolated sandbox provider is bound to the runner.
