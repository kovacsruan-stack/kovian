# KOVI Intelligence Boundary

Fitness remains the source of truth for student, trainer, workout, assessment and safety facts. KOVI consumes bounded, authorized context through the Fitness integration boundary.

- Student context requires explicit tenant and subject scope.
- KOVI receives facts, not unrestricted persistence access or executable instructions.
- Fitness authorization is re-applied before every domain read.
- Mutations remain Fitness-owned and disabled by the generic AI policy.
- Safety and professional-review states remain visible in context supplied to KOVI.
- Cross-domain events require provenance, correlation identifiers and retention controls.
