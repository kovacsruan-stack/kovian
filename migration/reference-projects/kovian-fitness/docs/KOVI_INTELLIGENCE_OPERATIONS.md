# KOVI Intelligence Operations

KOVI consumes Fitness through explicit, bounded context contracts.

## Source ownership

Fitness remains authoritative for students, plans, training records, adherence, assessments and progress. KOVI reasons over authorized context but does not become the source of truth.

## Intelligence primitives

- adherence calculation
- descriptive progress insights
- side-effect-free training scenarios
- notification governance
- context sanitization

## Operational rules

1. Tenant and student scope must be explicit where student context is requested.
2. Context is bounded before federation.
3. AI output is a suggestion for the trainer, not an autonomous plan mutation.
4. Safety and review signals remain domain-owned.
5. Mutating training actions require the Fitness authorization boundary and explicit approval.
