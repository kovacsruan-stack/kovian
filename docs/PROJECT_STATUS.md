# Kovian Project Status

**Last reviewed:** 2026-10-13  
**Branch:** `feat/unified-white-label-saas`  
**Release state:** Draft / not production-ready

## Executive status

Kovian is being consolidated as one multi-tenant white-label business SaaS. Kovi AI is an embedded assistant layer, not a separate product. The current branch contains a frontend prototype and an initial Spring Boot API/security/database foundation. It is not yet a connected end-to-end product.

### Evidence-based validation

| Area | Latest confirmed state |
|---|---|
| Platform validation workflow | Passed on commit `00bce734037c988b0ba5324b4e56ed9cb87a5d2a` |
| Control Plane CI | Passed on commit `00bce734037c988b0ba5324b4e56ed9cb87a5d2a` |
| Web CI | Passed on commit `00bce734037c988b0ba5324b4e56ed9cb87a5d2a` |
| API CI | Failed on that commit: health controller slice test did not load the application security configuration, so the public health endpoint returned 401. The test was updated on `8cd5039810c269d2c0f798151999f5d89464d361`; the new run must pass before this is considered resolved. |
| Cross-repository control-plane validation | Failed because the workflow could not access a private sibling repository (HTTP 404/permissions). Do not suppress this failure; configure a narrowly scoped token with the required repository access. |
| Local Windows workspace | SentinelX host was offline during this review, so local uncommitted changes and local test results could not be inspected. |

Workflow evidence:
- [Platform validation](https://github.com/kovacsruan-stack/kovian/actions/runs/38444671133)
- [Control Plane CI](https://github.com/kovacsruan-stack/kovian/actions/runs/38444671280)
- [Web CI](https://github.com/kovacsruan-stack/kovian/actions/runs/38444672086)
- [API CI failure to resolve](https://github.com/kovacsruan-stack/kovian/actions/runs/38444671709)

## Product and architecture decisions

- One Kovian application and identity model, with tenant-specific branding and enabled modules.
- Kovi AI must use permission-checked domain services/tools; it must not write directly to the database.
- Start with a modular monolith; split services only when evidence justifies the operational cost.
- Finance owns balances, payments, ledger invariants and financial reconciliation.
- Fitness is an optional vertical template for classes, memberships, billing and attendance. Workout prescriptions and exercise-plan delivery are out of core scope.
- Never enable production financial side effects until idempotency, audit trails, reconciliation and authorization are tested.

## Current major gaps

1. API CI needs a confirmed green run after the health/security test correction.
2. Tenant membership provisioning and lifecycle need an end-to-end tested path.
3. Core customer, service, scheduling, membership and finance APIs are incomplete.
4. Frontend uses demonstration/local data and is not yet connected to the API.
5. PostgreSQL integration tests, tenant-isolation tests and concurrency tests are missing or not yet evidenced.
6. Production OIDC provider configuration, secret management, rate limiting, observability, backup/restore and deployment strategy remain to be completed.
7. Cross-repository inventory and any migration must preserve attribution, licenses, data ownership and rollback paths.

## Next work, in order

1. Restore SentinelX access and inspect the exact local Git branch/status/diff. Preserve local changes; do not reset or force-push.
2. Verify the latest API CI run. Fix tests against the actual failure output rather than weakening security assertions.
3. Add PostgreSQL-backed migration and tenant-isolation tests.
4. Complete tenant provisioning and role-based membership access before exposing business CRUD.
5. Implement CRM and service APIs, then scheduling with overlap prevention, transaction boundaries and idempotency.
6. Add membership/class flows without creating financial charges as a side effect.
7. Integrate finance only through explicit service contracts and reconciliation-safe idempotency.
8. Connect the web UI to API endpoints with loading, empty, validation, authorization and network-error states.
9. Run browser QA, dependency/security scans and deployment/restore drills.
10. Resolve private-repository workflow permissions with a least-privilege GitHub token.

## Completion estimate

These are engineering estimates, not automatically measured metrics:

| Area | Estimated completion |
|---|---:|
| Product direction and architecture | 30% |
| Frontend prototype | 35% |
| API and tenant security foundation | 25% |
| Automated tests and validation | 12% |
| Production readiness | 8% |
| Overall project | 18% |

Do not report a gate as complete without reproducible evidence. Keep the pull request in draft until the API CI is green and the scope/validation notes are current.

## Retomada de engenharia — 2026-10-13

### Estado reconfirmado nesta sessão

- SentinelX: host `RUAN-NOTE` (`win-ruan-note`) continua `offline`; a chamada de capacidades retornou `agent_offline`. Não foi possível inspecionar o checkout Windows, alterações não commitadas, executar Maven ou executar o build web local.
- Branch remota solicitada: `feat/unified-white-label-saas` existe.
- PR #26 continua aberto; a descrição retornada pelo GitHub o identifica como draft e afirma explicitamente que não foi mergeado. Nenhum merge foi realizado.
- A documentação de status e `TenantAccessService.java` foram recuperados da branch.
- A Contents API retornou 404 para estes caminhos exatos na branch remota: `apps/api/src/main/java/com/kovian/api/membership/MembershipController.java`, `apps/api/src/main/java/com/kovian/api/scheduling/ScheduledSessionController.java` e `apps/api/src/main/resources/db/migration/V3__fitness_business_contracts_and_group_sessions.sql`. Isso não prova que não existam em um checkout local não sincronizado; não recriá-los às cegas. Comparar árvore local/remota assim que RUAN-NOTE reconectar.
- Também retornou 404 para o caminho de teste tentado `apps/api/src/test/java/com/kovian/api/HealthControllerTest.java`; o caminho/nome real do teste precisa ser localizado na árvore do repositório antes de modificá-lo.

### Evidência de workflows associada ao commit de correção de health test

Para commit `8cd5039810c269d2c0f798151999f5d89464d361`, a consulta de workflows retornou:
- `KOVIAN Control Plane CI`: success.
- `KOVIAN Platform Validation`: success.
- `Validate KOVIAN Control Plane`: cancelled.
- `Kovian API CI`: cancelled.
- `Kovian Web CI`: cancelled.

Os estados cancelled não equivalem a sucesso nem confirmam a API/web no commit atual. É necessário obter a SHA atual do head do PR e confirmar workflows executados exatamente nela antes de promover qualquer gate para PASS.

### Ações seguras pendentes

1. Restaurar o agente SentinelX no Windows e registrar `git status --short --branch`, SHA, `git diff` e arquivos não rastreados antes de sincronizar.
2. Reconciliar os caminhos divergentes acima sem descartar alterações locais.
3. Executar `mvnw.cmd clean test` e `npm run build` no checkout real, guardando logs e exit codes.
4. Executar testes PostgreSQL/Flyway, isolamento por tenant, autorização e concorrência antes de declarar contratos/turmas prontos.
5. Confirmar CI no head exato do PR #26; mantê-lo draft e sem merge até validação reproduzível.

**Resultado desta retomada:** nenhuma alteração de código de aplicação foi feita, porque o host local está offline e os três caminhos de implementação solicitados não foram encontrados na referência remota consultada. Esta atualização documental registra a divergência para evitar sobrescrever ou recriar código sem conhecer o estado real.
