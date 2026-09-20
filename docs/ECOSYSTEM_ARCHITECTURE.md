# KOVIAN Ecosystem Architecture

KOVIAN is the control plane. KOVI AI owns generative intelligence and orchestration. Fitness and Finance remain domain sources of truth. Cross-domain access is explicit, authorized and auditable.

## Boundary model

KOVIAN -> Registry / Contracts / Governance / Releases
KOVI AI -> Planning / Memory / RAG / Agent runtime / Development execution / Tool federation
Fitness -> Fitness facts / Safety / Student 360 / Training / Operations
Finance -> Finance facts / Ledger / Rules / Finance operations
Future -> Business / Analytics / Marketplace

## Integration

- KOVI -> domains: governed tools/federation
- domains -> KOVI: signed service identity and explicit contracts
- cross-domain: explicit adapters, authorization and audit
- deployment: environment-specific configuration; no secrets in source

## Product templates

KOVIAN Fitness and KOVIAN Finance are reusable product templates for KOVIAN Factory without moving domain ownership into this repository.


## Integration control plane

All integrations are represented in the ecosystem registry before implementation. KOVI AI owns orchestration and tool governance; domain repositories own domain truth. External adapters must enforce credential scope, workspace identity, capability allowlists, confirmation for side effects, idempotency and audit. Registry status values distinguish active, ready-for-credentials and planned integrations.
