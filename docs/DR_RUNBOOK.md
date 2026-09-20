# KOVIAN Disaster Recovery Runbook

## Recovery priorities
1. Protect data integrity and stop unsafe mutations.
2. Preserve audit and execution evidence.
3. Restore database availability.
4. Restore domain applications.
5. Restore KOVI orchestration.
6. Revalidate cross-domain contracts.
7. Resume scheduled operations only after health checks pass.

## Incident controls
- Disable affected integration credentials.
- Keep domain mutation ownership inside the affected product.
- Freeze autonomous execution when verification evidence is unavailable.
- Record incident timeline and affected workspaces.
- Validate replay protection and idempotency before reopening ingress.

## Database recovery
- Identify the latest verified backup.
- Restore into an isolated environment first.
- Apply migrations to the restored environment.
- Validate RLS, indexes and critical constraints.
- Run application verification suites.
- Promote only after integrity checks pass.

## Post-recovery validation
- Control-plane registry validation
- Repository health validation
- CI health validation
- Release matrix validation
- Finance read-only contract verification
- Fitness signed identity/replay verification
- KOVI sandbox lifecycle verification
