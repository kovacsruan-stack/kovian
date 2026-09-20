# KOVIAN Security Baseline

## Identity and authorization
- Domain applications own their business mutations.
- KOVI receives explicit, versioned domain contracts.
- Cross-domain access is workspace and user scoped.
- Administrative execution-policy changes require owner/admin authorization.

## Execution isolation
- Host execution must never be represented as a sandbox.
- Verification commands are allowlisted.
- Execution duration and step counts are bounded.
- Network access defaults to deny-all for development verification.
- Failed verification remains observable and repairable.

## Integration security
- Finance federation is read-only from KOVI.
- Fitness federation requires signed service identity and replay protection.
- GitHub repositories are restricted by allowlist.
- GitHub API requests have bounded payloads and timeouts.
- Webhook contracts require signature validation and replay protection.

## Release evidence
- CI status must be observed from GitHub Actions.
- The release matrix compares successful workflow evidence with the current branch head.
- Missing, stale, or failed CI blocks release readiness.

## Operational follow-up
- Secret rotation
- Backup and disaster recovery testing
- Centralized audit retention
- LGPD data inventory and retention policies
- Production alerting and incident response
