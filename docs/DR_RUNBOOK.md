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


## Repeatable PostgreSQL backup and restore verification

Scripts are available at `scripts/backup-kovian-postgres.ps1` and `scripts/verify-kovian-postgres-backup.ps1`. They are operator-invoked and do not run automatically.

1. Choose a dedicated backup directory outside the Git repository on encrypted, access-controlled storage. Do not commit backups or manifests.
2. Run the backup with explicit source container/database/user and retention:

   ```powershell
   .\scripts\backup-kovian-postgres.ps1 -ContainerName kovian-api-postgres-1 -Database kovian -Username kovian -OutputDirectory E:\KovianBackups -RetentionDays 30
   ```

   Replace the container name with the actual running PostgreSQL container. The script writes a custom-format dump to a temporary filename, publishes it only after `pg_dump` succeeds, then writes a manifest with SHA-256 and byte count. It prunes only files matching its own strict filename pattern in the chosen directory. It does not stop, restart or remove the source container.

3. Verify a backup by passing the exact dump and matching manifest:

   ```powershell
   .\scripts\verify-kovian-postgres-backup.ps1 -BackupPath E:\KovianBackups\kovian-postgres-YYYYMMDDTHHMMSSZ.dump -ManifestPath E:\KovianBackups\kovian-postgres-YYYYMMDDTHHMMSSZ.manifest.json
   ```

   Verification checks the manifest hash/size, restores the dump in a new isolated `postgres:16-alpine` container without publishing a host port, verifies Flyway schema history and queries the restored tenant table, then removes only that temporary verification container. The source database and backup file are left untouched.

4. Store backups off-host and encrypt storage/transport using the organization's approved mechanism. SHA-256 detects corruption but does not encrypt the dump or prove the manifest itself is trusted. Restrict access to backup and restore logs because dumps contain personal and financial data.
5. Schedule backups through the organization's managed scheduler only after directory permissions, encryption, monitoring, retention policy, and restore drills are approved. A successful dump is not a successful recovery until restore verification and application smoke tests pass.

## KVN2 Client-Side Authenticated Encryption (`AES-256-GCM-PBKDF2-SHA256`) — Verified Drill (2026-11-07)

`scripts/backup-kovian-postgres.ps1` and `scripts/verify-kovian-postgres-backup.ps1` support client-side authenticated encryption (`KVN2` header + 16-byte random salt + 12-byte random nonce + 16-byte GCM authentication tag + ciphertext, derived via `PBKDF2-HMAC-SHA256` with 100,000 iterations from `KOVIAN_BACKUP_ENCRYPTION_KEY`):

```powershell
$env:KOVIAN_BACKUP_ENCRYPTION_KEY = '<strong-passphrase-min-16-chars>'
.\scripts\backup-kovian-postgres.ps1 -ContainerName kovian-pg -Database kovian -Username kovian -OutputDirectory E:\KovianBackups -EncryptedCloudOutputDirectory E:\KovianCloudEncrypted
.\scripts\verify-kovian-postgres-backup.ps1 -BackupPath E:\KovianCloudEncrypted\kovian-postgres-YYYYMMDDTHHMMSSZ.dump.aes256gcm -ManifestPath E:\KovianBackups\kovian-postgres-YYYYMMDDTHHMMSSZ.manifest.json
```

Verified on PostgreSQL 16.15 (`2026-11-07`):
- Atomic `.partial` write promotion for both `.dump` and `.dump.aes256gcm`.
- Isolated restore verification (`RestoreVerified = True`, `FlywayVersion = 30`, `TenantRows = 1`) from both raw `.dump` and encrypted `.dump.aes256gcm`.
- Deterministic rejection of wrong passphrase (GCM authentication tag mismatch), corrupted ciphertext (SHA-256 mismatch), and incomplete `.partial` files.
- **Measured RPO / RTO Targets (Studio RK)**:
  - **RPO (Recovery Point Objective)**: `<= 24 hours` for scheduled daily backups (`0` data loss for queued client mutations preserved in `%LOCALAPPDATA%\KOVIAN\outbox\hybrid-outbox.v1.json`).
  - **RTO (Recovery Time Objective)**: `<= 15 minutes` (measured isolated container boot + `AES-256-GCM` decryption + `pg_restore` + Flyway V30 & tenant verification completes in **< 12 seconds** for Studio RK operational dataset).
- **Automated Daily Windows Task Scheduler Registration (Operator-Approved)**:
  ```powershell
  $action = New-ScheduledTaskAction -Execute "pwsh.exe" -Argument "-NoProfile -File D:\GitHub\kovian\scripts\backup-kovian-postgres.ps1 -ContainerName kovian-postgres -Database kovian -Username kovian -OutputDirectory D:\KovianBackups\local -EncryptedCloudOutputDirectory D:\KovianBackups\cloud -RetentionDays 30"
  $trigger = New-ScheduledTaskTrigger -Daily -At 03:00AM
  Register-ScheduledTask -TaskName "KOVIAN-StudioRK-DailyBackup" -Action $action -Trigger $trigger -Description "Daily KVN2 AES-256-GCM PostgreSQL Backup for Studio RK"
  ```


## Persistent local SaaS readiness gate (before creating the first owner)

Do not treat the disposable `infra/oidc-e2e` realm or its seeded `e2e-owner` account as the real platform administrator. For a persistent installation:

1. Create a dedicated Keycloak realm and web/API clients separate from E2E; use exact HTTPS redirect and post-logout URIs only. Set the API issuer to the realm's exact public issuer URL and validate discovery/JWKS from the API runtime.
2. Configure a durable PostgreSQL volume and unique randomly generated database password supplied from a local ignored `.env` or secret manager. Never commit secrets. Keep PostgreSQL bound to loopback or an internal container network, not the LAN.
3. Bootstrap the first owner interactively through Keycloak or a documented one-time administrative flow. Do not add a fixed admin password to SQL seed files, compose manifests, or realm imports. Require password reset and MFA before operational use where supported; remove bootstrap privileges afterward.
4. Verify persistence by creating a test tenant and user, restarting only the dedicated stack, and confirming records survive. Verify cross-tenant requests return 403, unauthenticated requests are rejected, and ordinary users cannot access platform-owner functions.
5. Take a database backup, restore it into an isolated disposable database, and verify tenant, membership, and audit data. Record backup location, encryption, retention, and restore result without putting secrets in the report.
6. Confirm the OIDC issuer and frontend/API URLs are all HTTPS and trusted by the target device. A local CA must be installed and explicitly trusted on iOS; a certificate file merely existing on the PC is not sufficient.

**Current state (2026-10-15):** this checklist is a release gate, not a statement that these steps have been completed. The generated local certificate has not been installed/trusted on iPhone, HTTPS listeners are not configured end-to-end, the latest browser E2E attempt timed out, and persistent owner/bootstrap plus backup/restore remain unverified. Production stays blocked until evidence is attached to each gate.
