# KOVIAN Ecosystem Architecture

KOVIAN is the control plane. KOVI AI owns generative intelligence and orchestration. Fitness and Finance remain domain sources of truth. Cross-domain access is explicit, authorized and auditable.

## Boundary model

KOVIAN -> Registry / Contracts / Governance / Releases / Factory / Identity / Analytics / Operations
KOVI AI -> Planning / Memory / RAG / Agent runtime / Development execution / Tool federation
Fitness -> Fitness facts / Safety / Student 360 / Training / Operations
Finance -> Finance facts / Ledger / Rules / Finance operations
Future -> Business / Analytics / Marketplace

## Integration

- KOVI -> domains: governed tools/federation
- domains -> KOVI: signed service identity and explicit contracts
- cross-domain: explicit adapters, authorization and audit
- deployment: environment-specific configuration; no secrets in source
- identity: one canonical ecosystem subject with domain-owned mappings
- analytics: governed events and read-only cross-domain projections
- operations: environment, backup, DR, security and observability requirements are registry-backed

## KOVIAN Factory

Factory definitions are versioned in `registry/factory.yaml`. Templates are compositions of independently owned components. Proposal, contract, delivery, maintenance and learning promotion are lifecycle gates; learning promotion requires human approval.

## Unified identity

`registry/identity.yaml` defines the canonical subject contract. Domain repositories remain authoritative for their domain identity mappings and mutations. Tenant isolation, immutable subject identifiers, least privilege and auditability are mandatory.

## Cross-domain analytics

`registry/analytics.yaml` defines the event schema, source ownership and governed cross-domain datasets. Analytics consumes domain facts without becoming a source of truth. Retention, purpose binding, sensitive-processing consent and deletion propagation are explicit governance controls.

## Operations

`registry/operations.yaml` defines minimum operational controls for development, staging and production, including backup/restore evidence, RTO/RPO targets, security scanning, least privilege, observability and release rollback/attestation evidence.

## Integration control plane

All integrations are represented in the ecosystem registry before implementation. KOVI AI owns orchestration and tool governance; domain repositories own domain truth. External adapters must enforce credential scope, workspace identity, capability allowlists, confirmation for side effects, idempotency and audit. Registry status values distinguish active, ready-for-credentials and planned integrations.
