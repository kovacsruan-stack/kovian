# KOVIAN Release Operations

## Release gate
1. Validate registries and contracts.
2. Generate repository and CI health snapshots.
3. Require successful CI for the exact registered validation branch head.
4. Generate the release matrix.
5. Generate and retain the release attestation.
6. Promote only after the attestation is verified.

## Rollback
Rollback is evidence-driven. Record the previous version, target version, reason, operator identity and verification result. Never treat a deployment rollback as complete until health checks and the release matrix have been re-evaluated.

## Recovery
Backups must be restorable, not merely present. Production restore drills must produce timestamped evidence and verify application startup, database consistency and critical integration health.

## Security
Secrets remain external to source control. Release signatures use KOVIAN_RELEASE_ATTESTATION_KEY; the key must never be written to an artifact or log.
