# KOVI Delivery Gate — KOVIAN Control Plane

KOVIAN coordinates the ecosystem and must not duplicate Fitness or Finance domain facts.

## Gate
1. Validate registry syntax and contracts.
2. Validate repository references and compatibility.
3. Validate release/readiness scripts.
4. Validate security baseline.
5. Run ecosystem smoke checks when local infrastructure is available.
6. Record evidence before promotion.

## Invariants
- KOVI AI owns generative orchestration.
- Domain products own domain facts.
- Secrets and generated state never enter Git.
- Failed validation blocks promotion.

The `.kovi/project.yaml` file is the machine-readable Project Factory profile.
