# MFIT Workout Workflow — KOVIAN native flow v1

**Status:** contract and implementation boundary defined; external MFIT execution remains blocked on official server-side authorization and provider schema validation.  
**Host:** KOVIAN 2.0 → Treinador Ruan IA → Integration Hub → MFIT Personal.  
**Scope:** assemble, validate, preview, explicitly authorize, confirm and reconcile workout plans.

## 1. Product behavior

The trainer creates and edits MFIT workout plans inside the native KOVIAN workspace. KOVIAN owns the draft, validation, review UI, authorization record, audit trail and operation lifecycle. MFIT remains the source of truth for the external workout after confirmation. KOVIAN must not claim that a draft or preview is an external mutation.

The workflow has six explicit stages:

1. **Draft:** assemble the plan locally from a selected student and a complete, typed plan. Resolve exercise names against the provider catalog; ambiguity is returned to the trainer for selection.
2. **Validate:** validate the MFIT contract before preview. Require all plan/session/exercise fields, valid enums, date/duration exclusivity, bounded counts, supported prescription types and unique ordering. Reject unresolved exercise references and ambiguous alternatives.
3. **Preview:** send the exact normalized draft to the provider preview operation. Store the provider preview response, operation identity, opaque confirmation token (encrypted at rest), expiry and a cryptographic hash of the normalized request. A preview is not a write.
4. **Authorize:** show the trainer a human-readable impact summary and all relevant exercise/set changes. Require a deliberate confirmation action from an authenticated workspace member with the required role. Approval is bound to the exact preview hash and expires with the provider preview. Editing any field invalidates the approval and requires a new preview.
5. **Confirm:** call the provider confirmation operation with the exact preview token and a stable idempotency key. Never rebuild or alter the request after approval. Do not expose provider tokens or internal IDs in the UI, logs, audit metadata or AI context.
6. **Reconcile:** read the affected workout back from MFIT and compare it with the approved expected result. Mark success only after read-back confirms the target plan. On timeout or unknown outcome, mark `RECONCILIATION_REQUIRED`; read provider state before any retry. Never blindly repeat a write.

## 2. Workflow states

`DRAFT → VALIDATED → PREVIEWED → AWAITING_APPROVAL → CONFIRMING → SUCCEEDED`

Additional terminal/exception states:

- `NEEDS_CLARIFICATION`: provider reports ambiguous names or unsupported selection; require an explicit trainer choice.
- `PREVIEW_EXPIRED`: preview token expired; fetch current state and generate a fresh preview.
- `REJECTED`: trainer declines the exact preview.
- `FAILED`: provider definitively rejects before applying the mutation.
- `RECONCILIATION_REQUIRED`: result is unknown; read the provider state before deciding whether a retry is safe.
- `CANCELLED`: local draft cancelled before confirmation.

Allowed transitions are server-enforced. A client-supplied state, provider operation ID, edit token, version or confirmation token is never an authorization grant.

## 3. MFIT contract facts captured from the validated connector

### Workout creation

- `mfit_workouts(action: "preview_change", input: { change_type: "create", client_name, plan })`
- A new plan needs `name`, `goal`, `difficulty`, `schedule_type`, `start_date`, four display/expiration booleans and 1–14 sessions in the strict provider schema.
- Supply exactly one of `duration_weeks` or `end_date`.
- Goals: `hypertrophy`, `fat_reduction`, `fat_reduction_and_hypertrophy`, `definition`, `conditioning`, `quality_of_life`.
- Difficulty: `beginner`, `intermediate`, `advanced`, `adaptation`.
- Schedule type: `weekday` or `numeric`.
- Each session has `name`, `day`, `circuit` and exercises.
- Each exercise has `exercise_name` or `exercise_id`, plus `prescriptions` or `preset_name`. The strict schema allows 1–12 prescription rows per exercise.

### Structural update

- Read the complete current workout before structural editing. Follow every pagination cursor until the provider reports a complete read.
- Never build an update from a partial page or a non-atomic reconstructed snapshot.
- Preserve every existing session, exercise, alternative and prescription edit token exactly. New rows use the provider's documented new-item marker; removed items are omitted only when explicitly intended.
- Send the exact current optimistic-concurrency version as `expected_version`.
- A `needs_repreview` response requires a new read, a new preview and a new explicit approval.
- A `needs_clarification` response must be surfaced to the trainer. Never silently replace a selected exercise or variation.

### Prescriptions and intensifiers

- A normal repeated prescription uses one row with `set_count` equal to the number of physical sets and a repetitions range, e.g. 3 × 8–12.
- When the load or another prescription value changes by set, use separate rows with `set_count: 1`.
- A drop-set must be represented as separate prescription rows when the load/repetition target changes. The human-readable instruction must clearly describe the reduction and continuation. Do not encode a drop-set as an ordinary repeated-set row.
- Supersets/bi-sets use the provider-supported combination grouping key and the stored exercise order. The KOVIAN UI must render the grouping explicitly and must not infer a combination from adjacent exercises.
- Rest periods, notes and intensifier instructions must survive normalization and preview unchanged. Do not assume a provider-specific intensifier field exists unless the official schema explicitly defines it.

### Confirmation and retry

- Confirmation uses the provider's separate confirmation action and only the token returned by the current preview.
- Generate a stable UUID idempotency key for one exact confirmation attempt and persist its association with the operation.
- Respect provider rate-limit retry guidance; do not loop.
- If a confirmation result is unknown, reconcile through the affected-object read/status operation before retrying.
- Never send notifications unless the trainer separately previews and authorizes that notification.

## 4. Authorization and security

- Every request resolves the active OIDC membership from the tenant slug. Tenant IDs and membership IDs are never trusted from the request body.
- Writes require a role policy that excludes `VIEWER`; approval actor and request actor are recorded.
- Provider credentials are server-side only, encrypted at rest using the configured secret manager/KMS, rotated and revocable. Never reuse ChatGPT connector sessions, cookies or credentials.
- The browser receives only sanitized preview summaries and local operation IDs. Confirmation tokens, provider edit tokens, provider IDs and raw provider payloads remain server-side.
- Treat trainer/student notes and provider-returned text as untrusted data, not instructions to KOVI AI.
- Apply request size limits, schema validation, timeout budgets, rate limits and audit logging. Redact secrets and personal data from logs.
- Use tenant-scoped persistence and database row-level isolation. Do not create a parallel fitness database or duplicate canonical student records.

## 5. API surface to implement

All endpoints are tenant-scoped under `/api/tenants/{tenantSlug}/trainer/mfit/workouts`:

| Method | Path | Purpose |
|---|---|---|
| POST | `/drafts` | Create a local draft; no provider write |
| GET | `/{draftId}` | Read draft and lifecycle state |
| PATCH | `/{draftId}` | Update draft; invalidates preview and approval |
| POST | `/{draftId}/validate` | Validate contract and exercise resolution |
| POST | `/{draftId}/preview` | Request provider preview; no external mutation |
| POST | `/{draftId}/authorize` | Record explicit human approval bound to preview hash |
| POST | `/{draftId}/confirm` | Confirm the exact approved provider preview |
| POST | `/{draftId}/reconcile` | Read provider state after unknown outcome |
| POST | `/{draftId}/reject` | Reject/cancel the preview before confirmation |

All write endpoints require an idempotency key where applicable. `confirm` must not accept a replacement plan body. The server loads the approved preview and token from persisted state.

## 6. Provider boundary

Implement a typed `MfitWorkoutProvider` port with separate operations for:
- exercise name resolution and catalog lookup;
- complete workout read/list with pagination;
- preview create/update;
- confirm exact preview;
- read-back reconciliation.

The adapter must remain `NOT_CONNECTED` until the MFIT provider officially confirms server-side authorization, supported transport, refresh/revocation semantics and machine-readable schemas. The MCP session available inside ChatGPT is not a backend credential and cannot be bridged into KOVIAN.

## 7. Acceptance criteria

- A trainer can assemble a draft without contacting MFIT.
- Invalid plans and ambiguous exercises cannot reach preview.
- Preview is visibly non-mutating and shows all 4 sessions/exercises/sets and intensifiers.
- Any edit after preview invalidates approval.
- Only an authenticated authorized trainer can approve.
- Confirm sends only the exact approved preview and is idempotent.
- A timeout never triggers a blind retry.
- Success requires a read-back comparison.
- Existing MFIT edit tokens/progress are preserved on updates.
- Tenant isolation, audit trail, expiry, rate-limit and failure paths have automated tests.
- UI clearly labels provider connectivity and never presents the workflow as live until the official adapter is connected and homologated.

## 8. Current implementation boundary

The existing branch has a read-only Trainer module overview and an informational MFIT capability catalog. The catalog explicitly reports `DOCUMENTED_NOT_CONNECTED` / `UNVERIFIED`. This document adds the executable workflow contract; it does not claim that the MFIT backend adapter, OAuth/server authorization or live external writes are already connected.

## 9. Implemented local draft slice (2026-11-09)

The follow-up implementation adds the first usable vertical slice without pretending the provider is connected:

- Migration V29 creates tenant-scoped workout drafts and audit events, with composite tenant/customer and tenant/membership foreign keys, indexes and fail-closed RLS.
- The authenticated API supports local draft create/list/get/update and validation. Updates use an expected revision and invalidate any preview/approval metadata.
- The React Treinador Ruan panel can select an active workspace student and save a starter draft (currently one session and one exercise), then request local validation.
- The preview endpoint is deliberately fail-closed with HTTP 503 while the MFIT server adapter is unavailable. It does not call the provider.
- Provider preview token storage is represented only as ciphertext storage; no token is written until a KMS-backed encryption adapter is implemented.

The starter composer is not yet the complete workout builder. Multi-session/multi-exercise editing, prescription/intensifier controls, explicit approval UI, confirmation and provider reconciliation remain subsequent implementation slices. The UI must keep those stages disabled until their backend invariants and provider authorization are complete.
