# KOVIAN Fitness Production Readiness

## Security
- [ ] Domain signer secret is at least 32 characters and stored outside source control.
- [ ] HMAC identity validation is enabled for KOVI federation.
- [ ] Redis-backed nonce replay protection is enabled.
- [ ] Invalid and expired identities fail closed.
- [ ] AI action execution remains governed by registry and review state.

## CI
- [ ] PostgreSQL integration tests pass.
- [ ] Redis integration tests pass.
- [ ] Flyway migration versions are unique.
- [ ] Backend clean verify passes.
- [ ] Frontend audit, build and lint pass.

## Release
- [ ] Fitness contract version matches the control-plane registry.
- [ ] Fitness owns all domain mutations.
- [ ] KOVI receives only explicitly exposed application operations.
- [ ] Audit evidence is available.
- [ ] Backup and restore test is current.
