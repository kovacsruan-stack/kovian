# KOVIAN Fitness Privacy and AI Execution Layer

## Privacy requests

The privacy lifecycle now has a persistence model for execution actions and generated exports. The operational service must verify identity, record every action, keep evidence for decisions, generate exports through controlled storage references and expire/revoke generated artifacts.

Deletion and restriction actions must be explicit, reviewable and idempotent. A request must never be marked completed merely because a job was queued.

## AI provenance

AI decisions can now be linked to concrete domain entities through typed relations such as INPUT, OUTPUT, EVIDENCE, REVIEW, PUBLICATION and ASSIGNMENT. Existing recommendation and publication flows should attach provenance before durable activation/publication.

The provenance record remains descriptive evidence: model, policy version, checksums, confidence and review status. It does not replace deterministic safety or authorization rules.

## Production rule

Privacy execution and AI provenance are control-plane foundations. Runtime completion still requires the corresponding application services, authorization checks, audit events and verification coverage to be wired and exercised.
