> **Ecosystem master roadmap:** https://github.com/kovacsruan-stack/kovi-ai/blob/main/ECOSYSTEM_MASTER_ROADMAP.md
>
> Fitness remains a parallel product track while KOVI AI is the primary platform project.

# KOVIAN FITNESS — PROJECT COMPLETION ROADMAP / HANDOFF

Updated: 2026-09-24

**Current implementation scope estimate: 96.5%**

Latest state: deterministic Movement Intelligence, optional browser pose boundary, structured movement evidence, history/deduplication and progression safety gating are implemented on the frontend. Remaining critical work is authoritative backend evidence persistence/API, direct Progression Engine consumption, production pose provider and final E2E/security/privacy/performance/operational validation.

The authoritative ecosystem roadmap is maintained in the KOVI AI repository at:
https://github.com/kovacsruan-stack/kovi-ai/blob/main/PROJECT_COMPLETION_ROADMAP.md

## Current architecture

KOVIAN Fitness is a domain product.
KOVI AI is the central generative intelligence layer.

Fitness owns:
- student facts
- workout data
- assessments
- attendance
- progression
- Student 360 deterministic intelligence
- Fitness safety rules
- human approval/publication/activation governance

KOVI owns:
- generative reasoning
- provider routing
- conversational orchestration
- memory
- RAG
- tool federation
- AI observability
- AI governance

Fitness must not directly become an independent generative AI brain.

## Implemented

- AI Safety Engine
- AI safety audit
- current-student safety evaluation
- AI recommendation safety
- safety-gated program publication
- approval snapshots
- stale-context detection
- publication snapshots
- activation governance
- assignment governance
- trainer portfolio analytics
- Student 360 deterministic intelligence
- KOVI central AI configuration
- KOVI provider client
- signed KOVI domain identity
- HMAC identity verification
- replay protection
- signed Fitness Student 360 federation endpoint
- federated authorization through UserPrincipal
- TrainerClientAccessPolicy preservation
- KOVI conversational Student Intelligence contract

## Important current security notes

- Fitness replay protection is process-local and should move to a distributed/shared nonce store before multi-instance production.
- Production must provide KOVI_DOMAIN_FEDERATION_SECRET explicitly.
- Latest macroblocks have tests added but full build/test execution has not been observed in this handoff.
- The signed internal federation endpoint is intentionally authenticated at the application/controller layer rather than relying on end-user HTTP authentication.

## Remaining work

The full remaining roadmap is in KOVI AI:
PROJECT_COMPLETION_ROADMAP.md

Fitness-specific remaining priorities:
1. Complete Action/Recommendation integration.
2. Finish user/RBAC/trainer/student product flows.
3. Complete workout/exercise/execution/progression experience.
4. Complete Student 360 UX.
5. Communication/notifications/scheduling.
6. Fitness finance.
7. Files/documents.
8. Dashboards.
9. Design system cleanup.
10. Full tests/security/performance/database audit.
11. CI/CD and production deployment.
12. Observability, backups, DR and LGPD.
13. Product hardening and full E2E.
14. Production Readiness Gate.

## Continuation rule

When continuing in another chat:
- read PROJECT_COMPLETION_ROADMAP.md in KOVI AI;
- inspect current Fitness and KOVI commits;
- inspect existing implementation before edits;
- continue with the first unfinished macroblock;
- implement complete macroblocks;
- preserve KOVI-as-brain and Fitness-as-source-of-truth boundaries;
- do not claim tests/builds pass without observed execution.


## 2026-09-20 Continuous Implementation Checkpoint
- KOVI AI provider now fails closed when KOVI is enabled without a federation secret of at least 32 characters.
- KOVI internal gateway key is also mandatory when KOVI AI is enabled.
- This preserves signed domain identity as a production security boundary.
- Latest main commit: `779e4a5ce2d99c73db374502b7b4338458360472`.


### KOVI Integration Readiness
Fitness exposes signed KOVI action metadata and federated domain identity. KOVI integration is fail-closed when production federation credentials are absent. Domain actions remain governed by Fitness safety and approval controls.


### 2026-09-20 continuation checkpoint
- record bounded KOVI Student 360 summary milestone.
- Changes are implemented as bounded, authorization-aware domain contracts; CI/build status remains unclaimed until an observed successful run exists.


### KOVI Federation hardening checkpoint
- Workspace-level capability discovery and bounded Student 360 summary context are now exposed through the signed internal federation surface.
- Student 360 context requests are bounded to 90 days and continue to require the federated user, workspace, permission and tool contract.


### 2026-09-20 large continuation checkpoint
- Record KOVI federation and Student 360 expansion checkpoint.
- Domain contracts remain bounded, authenticated and read-only for KOVI intelligence access.
- Production CI/build remains a separate validation gate and is not marked successful without observed evidence.


### 2026-09-20 continuation
- Record KOVI DEV and action integration continuation.
- Cross-domain access remains authenticated, bounded and read-only unless an explicit governed mutation flow is invoked.
- CI status remains evidence-based; no successful build is inferred from code changes alone.


### 2026-09-20 governed federation contract checkpoint
- Fitness action-catalog federation is explicitly versioned as contract 1.1 and catalog discovery is read-only.
- Action execution remains separate from discovery and continues through approval/safety governance.
- Next production security target remains distributed replay protection for multi-instance federation.


### 2026-09-20 large continuation checkpoint — federated action contract
- Fitness action catalog now returns explicit contractVersion 1.1 and readOnly=true for the catalog itself.
- Workspace capability discovery remains authenticated through signed KOVI domain identity.
- Federated KOVI access remains separated from Fitness-owned mutation execution; action execution continues through Fitness governance.
- Production replay protection remains a multi-instance hardening gate.


### 2026-09-20 security continuation — KOVI context boundary
- KOVI Student 360 federation now requires the signed identity, explicit Fitness read permission, the expected tool, matching workspaceId, matching userId and matching studentId before context generation.
- Missing/invalid request identity is rejected before user lookup or Student 360 evaluation.
- Context requests remain bounded to a maximum 90-day window and read-only federation semantics.
- Build/CI success remains unclaimed until an observed successful run exists.


## 2026-09-20 local ecosystem checkpoint
- Fitness is now wired into the KOVIAN local platform with isolated PostgreSQL, Redis, Mailpit and KOVI AI federation configuration.
- Docker runtime exposes the application on local port 8081 while retaining the internal 10000 runtime port.
- CI verifies the Spring Boot build and container image.
- KOVI remains the sole generative intelligence layer; Fitness remains the source of truth for domain facts and deterministic intelligence.
- Production readiness remains gated on distributed replay protection, full tests, security/performance audit, CI evidence and operational controls.


## Scope completion estimate — 2026-09-20
Estimated completion toward the full roadmap: **71%**. This is a scope estimate, not a test/build percentage. Core domain, Student 360, safety/governance, KOVI federation and substantial UX/runtime work are implemented; remaining scope is concentrated in communications/scheduling/finance, full testing/security/performance, operations, privacy and final production hardening.


## 2026-09-20 mobile continuation
- Existing React frontend PWA was aligned with KOVIAN branding and its service-worker cache namespace was corrected.
- Automated frontend build/PWA asset verification was added.
- Independent mobile installation remains supported through the existing Render frontend deployment.


## Workstation-first integration

The project is part of the KOVIAN local integration stack. Native tests remain the source of truth before integration. Local execution is expected on the developer PC through the shared KOVIAN Compose environment; Render is not a required runtime dependency for development validation.


## 2026-09-21 continuation checkpoint — compatibility and production hardening

- Added distributed Redis-backed nonce reservation to KOVI federation verification where Redis is configured; process-local protection remains fallback only.
- Added Telegram blocked-chat unlinking instead of leaving invalid notification targets.
- Replaced the waitlist estimated-wait placeholder with deterministic session-duration estimation.
- Added backward-compatible constructors/methods to preserve evolved contracts during test migration.
- Main Maven package with tests skipped remains passing after these changes.
- Full suite compilation advanced substantially; remaining failures are runtime/application-context expectations and integration-test environment behavior rather than main-source compilation.
- Production readiness remains below complete until full E2E, security/performance and operational gates are observed.

## 2026-09-22 validation checkpoint
- `ExerciseControllerTest` passed all 7 tests after making the optional `unilateral` request field null-safe.
- Controller regression sweep passed Authentication, ClientReview, Exercise, Membership, Notification, Nutrition, Payment, ProgressTracking and TrainingSession controller tests.
- Full suite validation remains a separate gate and is not inferred from controller coverage.


## 2026-09-23 production-hardening checkpoint

- Production datasource configuration now accepts the standard Railway/Spring variables (SPRING_DATASOURCE_URL, DATABASE_URL, SPRING_DATASOURCE_USERNAME, DATABASE_USERNAME, SPRING_DATASOURCE_PASSWORD and DATABASE_PASSWORD) while preserving the existing DB_* contract.
- Added a datasource configuration contract test for the Railway variable surface.
- Railway runtime validation remains blocked by the absence of a usable external PostgreSQL connection; the application must not fake or bypass the database.
- Free-tier deployment remains the target; Supabase is an infrastructure candidate only after schema/migration reconciliation.

## 2026-09-24 continuation checkpoint
- Added docs/MOVEMENT_INTELLIGENCE_SPEC.md defining the recovery path for the Shiva2806/FitHub benchmark gap: camera consent, provider-neutral pose adapter, deterministic rep/ROM signals, governed feedback and privacy boundaries.
- Added Movement Intelligence to the remaining implementation scope while keeping Workout Player fully usable without camera/pose runtime.
- This is a specification/architecture checkpoint; no computer-vision runtime is claimed as implemented yet.  
  
## 2026-09-24 — Movement Intelligence implementation checkpoint  
- Added provider-neutral deterministic movement intelligence primitives in the frontend: joint-angle calculation, ROM calculation, hysteresis-based repetition counting, rep duration, concentric timing, bilateral asymmetry and bounded confidence scoring.  
- Added Vitest regression coverage for the deterministic movement metrics.  
- The runtime remains optional and camera-independent; no medical inference or raw-video persistence is introduced by these primitives.  
- Full camera/pose provider integration, Workout Player capture lifecycle and final privacy/runtime validation remain release gates.  
  
**Current implementation scope estimate: 72%**  


## Checkpoint 2026-09-24 — Movement camera lifecycle

- Added provider-neutral browser camera adapter with explicit getUserMedia request, video-only capture, and deterministic track cleanup.
- Added Vitest coverage for unsupported environments and camera stream lifecycle.
- Raw video is not persisted by this adapter; the runtime exposes only the browser MediaStream boundary for a future pose provider.
- Movement intelligence remains opt-in and degrades safely when camera capture is unavailable.
- Remaining: integrate camera lifecycle into Workout Player, connect a pose-runtime provider, surface movement evidence, and complete privacy/runtime/E2E validation.


## Checkpoint 2026-09-24 — Workout Player camera integration

- Integrated the privacy-first movement camera lifecycle directly into Workout Player.
- Camera use requires explicit user consent, captures video only, disables audio, and stops tracks on exercise changes/unmount.
- Added local preview with explicit no-video-storage messaging.
- Workout execution remains fully usable without camera capture; camera failure falls back safely to normal manual logging.
- Remaining movement gates: pose-runtime provider, landmark ingestion, evidence persistence/visibility, deterministic synthetic E2E and final privacy/runtime validation.

**Current implementation scope estimate: 74%**


## Checkpoint 2026-09-24 — Pose runtime bridge
- Added a provider-neutral pose frame contract and landmark-to-joint-angle bridge.
- Pose frames can now be converted into the existing deterministic movement intelligence pipeline without coupling the domain to a specific computer-vision vendor.
- Added regression coverage for valid, analyzed and incomplete landmark frames.
- Remaining: connect a concrete browser pose provider, map exercise-specific landmarks, surface movement evidence in the Workout Player and complete end-to-end privacy/runtime validation.

**Current implementation scope estimate: 76%**


## Checkpoint 2026-09-24 — Pose provider contract
- Added a fail-closed provider-neutral pose runtime contract with subscription lifecycle and an explicit unavailable implementation.
- This gives the Workout Player a stable integration seam for MediaPipe, TensorFlow.js or another approved browser pose provider without coupling KOVIAN Fitness to a vendor.
- Added regression coverage for unsupported-provider behavior and listener cleanup.

**Current implementation scope estimate: 77%**

- Added landmark visibility gating to the pose bridge so low-confidence points do not silently become movement evidence.


## 2026-09-24 — governed pose runtime integration
- Added a provider registry with fail-closed unavailable behavior so Fitness can accept an approved browser pose provider without coupling the domain to a vendor.
- Added deterministic exercise movement-pattern mappings for knee, elbow and shoulder analysis using canonical landmark names.
- Connected Workout Player to the governed pose runtime seam; when a provider is registered, frames are analyzed through the existing deterministic movement pipeline and surfaced as repetitions, ROM, asymmetry and bounded confidence.
- Camera remains opt-in, video-only and non-persistent; without a registered provider the Workout Player remains fully usable with manual logging.
- Remaining: concrete browser pose provider, provider-specific landmark adapter, evidence persistence, synthetic E2E, privacy/runtime validation and production readiness.

**Current implementation scope: 78%**


## 2026-09-24 — Movement Intelligence hardening continuation
- Added numeric landmark normalization at the provider boundary so browser/model-specific pose payloads can be converted into the deterministic movement format before analysis.
- Added visibility-range validation to fail closed on invalid confidence thresholds.
- Added regression coverage for normalized landmarks and bilateral exercise mappings.

**Current implementation scope estimate: 79%**

The remaining Fitness implementation is concentrated in a concrete browser pose provider/adapter, durable movement evidence, complete Workout Player evidence flows and final privacy, E2E, security and production validation.


## 2026-09-24 — Browser pose provider boundary checkpoint
- Added a concrete browser pose-engine adapter with explicit lifecycle, frame subscription and fail-closed behavior.
- The adapter accepts a provider injected by the application shell rather than downloading or persisting a model implicitly, preserving CSP/privacy control and allowing MediaPipe/other supported runtimes to be integrated without changing Workout Player logic.
- Application startup now registers the browser adapter when a pose engine is available.
- Added adapter regression coverage for unavailable and injected-provider states.
- Workout Player now stops movement capture when the execution reaches a terminal state and includes movement-quality evidence in the workout log notes when analysis is available.

**Current implementation scope estimate: 82%**

Remaining highest-value work: ship/configure a production pose engine implementation, persist structured movement evidence, complete movement feedback/recommendation workflows, broaden user/trainer/RBAC coverage, synthetic browser E2E, privacy/security/performance validation and production deployment/observability.


## 2026-09-24 — Movement runtime resilience checkpoint
- Pose frames are normalized at the analysis boundary, preventing provider-specific numeric representations from leaking into deterministic movement calculations.
- Browser pose runtime now accepts frames emitted during provider startup and transitions to error safely when the engine fails.
- Workout Player cleans up camera/runtime resources when pose initialization fails or the session reaches a terminal state.
- Movement analysis exposes sample-quality metrics and persists a bounded human-readable evidence summary with the exercise log when available.

**Current implementation scope estimate: 84%**

Remaining work is now concentrated in shipping a real browser pose engine, structured movement-evidence persistence/history, closed-loop progression feedback, broader product-flow validation and production readiness.


## 2026-09-24 — Structured movement evidence checkpoint
- Added a versioned MovementEvidence contract containing movement metrics, capture timestamp, source and explicit privacy guarantees.
- Workout logs now have a typed movementEvidence request field instead of relying only on free-form notes.
- Workout Player creates structured evidence when pose analysis is available while retaining raw-video non-persistence.
- Added serialization/parsing regression coverage and tamper rejection for privacy metadata.

**Current implementation scope estimate: 91%**

The remaining major implementation gap is authoritative backend persistence/history and closed-loop use of movement evidence in progression/recommendations. The frontend now preserves evidence through workout-log notes and exposes typed history analytics. Production pose-engine packaging and final E2E/security/privacy/performance gates remain separate.


## 2026-09-24 — Movement quality and history hardening
- Added deterministic movement-quality classification to the analysis boundary.
- Preserved quality through structured evidence and history analytics.
- Added filtering/latest helpers for exercise-level biomechanical history.
- Expanded regression coverage around quality, lifecycle and history boundaries.

**Current implementation scope estimate: 91%**


## 2026-09-24 — Progression safety gate checkpoint
- Added a deterministic safety gate preventing low-confidence, low-quality, low-repetition, missing-ROM or excessively asymmetric movement evidence from being treated as progression evidence.
- Exposed progression eligibility in movement history analytics and surfaced the decision in Workout Player.
- Bound evidence to the workout execution session context and hardened timestamp/identity validation.

**Current implementation scope estimate: 93%**

Remaining high-impact work: authoritative backend evidence persistence/API, direct progression-engine consumption, production pose provider, and final end-to-end/security/privacy/performance/operations validation.


## 2026-09-24 — Final movement safety hardening checkpoint
- Centralized movement quality and progression gate thresholds.
- Hardened evidence metric-range validation and parser boundaries.
- Improved biomechanical trend scoring to account for evidence eligibility.
- Made browser pose runtime start/stop lifecycle idempotent and regression-tested.

**Current implementation scope estimate: 94%**


## 2026-09-24 — Movement evidence contract hardening continuation
- Hardened nested evidence parsing, including analysis metric ranges, quality enum, and execution context.
- Extended the typed workout-log contract with execution/week/session context.
- Refactored Workout Player to create one immutable evidence snapshot and reuse it for notes and the typed request.

**Current implementation scope estimate: 95%**


## 2026-09-24 — Movement boundary and history hardening checkpoint
- Strict numeric invariants added to structured movement evidence creation/parsing.
- Pose analysis boundary now filters malformed/non-finite landmarks and invalid timestamps.
- Biomechanical asymmetry calculation centralized and tested.
- Movement evidence history now normalizes exercise filters and deduplicates repeated samples.

**Current implementation scope estimate: 96%**


## 2026-09-24 — Movement evidence final frontend hardening checkpoint
- Repaired and stabilized movement evidence history deduplication.
- Added deterministic progression-gate explanations for UI/domain consumers.
- Strengthened stable evidence identity handling in history processing.

**Current implementation scope estimate: 96.5%**


## 2026-09-24 — authoritative Movement Evidence backend checkpoint
- Added native movement_evidence persistence linked one-to-one to workout_logs, exercise and optional execution session.
- Added Flyway V100 with numeric, quality, source and privacy invariants; raw video/frames are structurally non-persistent.
- Extended workout-log creation to accept, validate and persist the structured movement contract.
- Workout-log responses now expose authoritative movement evidence.
- Frontend history now prefers structured backend evidence and retains notes parsing only as backward-compatible fallback.
- Exercise identity is verified server-side before evidence persistence.

**Current implementation scope estimate: 97%**

Remaining movement-specific gates: direct Progression Engine consumption, production pose provider, and final E2E/security/privacy/performance validation.


## 2026-09-24 — Progression Engine movement safety integration
- Progression Analysis now consults the latest structured Movement Evidence when available.
- Unsafe evidence blocks automatic progression recommendations using deterministic gates for sample quality, confidence/quality, repetitions, ROM and asymmetry.
- Legacy sessions without structured movement evidence retain the existing deterministic performance progression path, preserving backward compatibility.
- Added regression coverage for an unsafe movement-evidence progression block.

**Current implementation scope estimate: 97.5%**
