# KOVIAN Ecosystem Contract

## Ownership

KOVIAN Fitness is authoritative for fitness-domain records and deterministic fitness rules.

## KOVI access

KOVI receives governed, authenticated context through the federation contract. Read-only access is the default.

## Contract requirements

All cross-system requests must carry authenticated identity, workspace/owner context, capability, correlation identity, timestamp/TTL and replay protection where applicable.

Responses must be bounded, versioned and free of secrets. Domain errors must not expose internal implementation details.

## Commercial Builder boundary

KOVI may build or configure software around Fitness capabilities, but must not silently assume ownership of Fitness data. Any project consuming Fitness data must declare the dependency and contract version.

## Evolution

Breaking changes require a new contract version and a compatibility/deprecation period.
 

## 2026-09-21 commercial-builder alignment

KOVI AI now models commercial software as a first-class Project. When KOVI DEV changes Fitness, the intended relationship is:

Project -> Fitness-bound DevTask -> governed repository changes -> verification evidence -> release -> Fitness production gate.

Fitness remains the domain authority even when KOVI is the engineering orchestrator.

The ecosystem master specification is maintained in KOVI AI; this document is the Fitness-side boundary contract and should be consulted before cross-product changes.
