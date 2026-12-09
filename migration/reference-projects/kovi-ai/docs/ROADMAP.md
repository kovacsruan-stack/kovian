> **Current canonical cross-repository plan:** see [../ECOSYSTEM_MASTER_ROADMAP.md](../ECOSYSTEM_MASTER_ROADMAP.md). The sequence below is historical KOVI platform context; active execution priority is governed by the master roadmap.

# KOVI AI Roadmap

## Completed: Free-first provider strategy

- Added explicit provider ordering.
- Added KOVI_FREE_ONLY=true as the default switch against accidental OpenAI usage.
- Added a local OpenAI-compatible provider path without requiring an API key.
- Added provider-selection unit coverage.
- Made provider HTTP authentication optional for local runtimes.
- Preserved provider-neutral orchestration and fallback.

## Completed: KOVI API Platform\n\n- Workspace-bound API keys with SHA-256 hashing and one-time secret issuance.\n- API key expiration, revocation and rotation.\n- Explicit API scopes independent from Supabase workspace roles.\n- API key request attribution and workspace isolation.\n- Endpoint-level scope enforcement for chat, knowledge, actions and observability.\n- Idempotency extended to knowledge ingestion, reindex and delete mutations.\n- OpenAPI 3.1 contract added under docs/openapi.yaml.\n- Dedicated API key management endpoints.\n\n## Completed: Production hardening

- Durable chat idempotency with payload hashing, replay and duplicate protection.
- OpenAI Responses function-call roundtrip and structured-output support.
- Durable provider telemetry.
- Provider pricing catalog with effective-date support and no fabricated pricing defaults.
- Usage events with estimated cost when pricing is configured.
- Protected workspace cost summaries.
- Durable audit service for tool execution, authorization denials and confirmation creation.
- RLS and operational indexes for observability data.
- Rate-limit 429 responses with reset timing.
- Atomic token reservation and reconciliation.
- Knowledge lifecycle with list, delete and re-index.
- Embedding model/dimension versioning.
- Automatic non-sensitive memory extraction.

## Completed: KOVI API Platform

The API platform is implemented. Webhook subscriptions, signed delivery and advanced quota accounting remain follow-up work inside the platform hardening stream.

## Completed: KOVI DEV foundation

- GitHub REST integration with repository allowlisting.
- Repository inspection, file reading, tree inspection and code search.
- Development branch creation.
- File create/update with SHA-aware optimistic concurrency.
- Draft pull request creation.
- Write tools require explicit confirmation.
- GitHub access is owner/admin controlled and API-scope controlled.
- GitHub secrets remain server-side and are never exposed to the model.

## Completed: KOVI DEV execution foundation

- Durable development task state with checkpoints and event history.
- Owner/admin authorization for development operations.
- Development API scopes (`dev:read`, `dev:write`).
- Atomic multi-file Git tree/commit workflow.
- GitHub commit check status ingestion.
- Pull request inspection.
- Explicit approval state for development tasks.
- Supabase RLS and security-advisor verification for development state.

## Completed: KOVI DEV verification foundation

- Verification result model for typecheck/lint/test/build/security.
- Allowlisted command runner with shell disabled and deny-network execution contract.
- Bounded command timeout and output capture.
- Repair-cycle state machine with maximum retry limit.
- Verification unit tests.
- Sandbox provider boundary documented before exposing arbitrary execution over HTTP.

## Next macroblock: KOVI DEV execution layer

- Sandbox/test runner for repository changes.
- Build/lint/test result ingestion.
- PR review and diff analysis.
- GitHub Actions status integration.
- Secure command allowlist.
- Multi-file atomic change workflow using Git trees.
- Development task state and checkpoints.
- Human approval gates for deploy/merge.

## KOVI DEV reference intelligence

- Open-source reference matrix covering Codex, Cline, OpenHands, SWE-agent/mini-SWE-agent, Aider, AOSSIE CodingAgent and cl-agent.
- KOVI DEV execution specification covering sandbox, verification, repair loops, task state and human approval.
- License-aware reference policy.

## After KOVI DEV

- KOVI Agents
- KOVI Tasks
- KOVI Automations
- Goals and planning
- Multimodal interfaces
- Developer SDKs
