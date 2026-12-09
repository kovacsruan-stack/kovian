# Team RK — Production Checklist

- [ ] Verify latest Render deploy is live and healthy.
- [ ] Verify application binds to 0.0.0.0 and Render PORT.
- [ ] Verify PostgreSQL connectivity and Hikari pool.
- [ ] Reconcile live PostgreSQL schema with Flyway history before enabling Flyway.
- [ ] Confirm `ddl-auto` production strategy after reconciliation.
- [ ] Verify cache manager and Redis fallback behavior.
- [ ] Verify Actuator health without exposing sensitive endpoints.
- [ ] Verify CORS origins are production-only.
- [ ] Verify JWT expiry/refresh/revocation and blacklist behavior.
- [ ] Verify rate limiting for authentication and public endpoints.
- [ ] Verify trainer/client authorization on every ID-based endpoint.
- [ ] Verify pagination on large collections.
- [ ] Verify no N+1 queries in Student 360 and calendar views.
- [ ] Run critical HTTP/integration tests against PostgreSQL.
- [ ] Verify email onboarding/reset flows.
- [ ] Verify frontend production build.
