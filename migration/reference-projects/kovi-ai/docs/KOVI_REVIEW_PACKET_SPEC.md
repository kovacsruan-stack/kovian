# KOVI Review Packet Specification

A Review Packet is the auditable delivery object generated before a commercial release.

## Required fields
- packetId
- projectId
- workspaceId
- releaseId
- repository
- commitSha
- generatedAt
- scopeSummary
- changedAreas
- acceptanceCriteria
- validationRunId
- validationStatus
- securityStatus
- ciStatus
- evidenceIds
- costSummary
- approvals
- deploymentTarget
- rollbackPlan
- knownLimitations

## Rules
A packet cannot state PASS unless the underlying evidence exists. Missing evidence is BLOCKED, not PASS.

A packet must distinguish:
- automated evidence
- agent-generated interpretation
- human approval
- unresolved risk

The packet is immutable after release except for a linked correction/addendum.
