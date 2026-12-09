# KOVIAN Security Matrix

This is the ecosystem security inventory. A control is not considered production-ready merely because a code path exists; it must be implemented, integrated, observable, documented and validated.

| Control | KOVI AI | Fitness | Finance | Commercial Builder |
|---|---|---|---|---|
| Authentication | implemented | implemented | implemented | inherited from workspace |
| Workspace isolation | implemented | implemented | implemented | first-class |
| Project isolation | implemented foundation | domain boundary | domain boundary | implemented foundation |
| RBAC | implemented | implemented/continuing | implemented | owner/admin/manager gate |
| API scopes | implemented | governed contracts | governed contracts | dev:read/dev:write |
| Secrets isolation | hardened | hardened | hardened | no secret values in project evidence |
| GitHub allowlist | implemented | n/a | n/a | required |
| Protected repository paths | implemented | n/a | n/a | required |
| Sandbox | partial/real provider path | n/a | n/a | required before arbitrary execution |
| Network policy | bounded runner | service-specific | service-specific | deny by default for build execution |
| Resource quotas | partial | service-specific | service-specific | required |
| Approval gates | implemented | implemented | implemented | required for high-impact/release actions |
| Idempotency | implemented | domain-specific | critical mutations | required for repeatable operations |
| Audit | implemented | implemented | implemented | project events + evidence |
| Evidence | implemented | domain-owned | domain-owned | implemented foundation |
| Production separation | implemented in model | production gate | production gate | explicit |
| Rollback | partial/model | production gate | production gate | release-based target |
| RAG/prompt injection controls | hardened/continuing | domain safety | domain safety | required for generated implementation |
| SSRF/network egress | bounded/continuing | service-specific | service-specific | required for integrations |
| Upload/file security | continuing | continuing | import controls | project artifacts bounded |
| Supply chain | continuing | continuing | continuing | final release gate |
| Backup/DR | continuing | continuing | continuing | project delivery requirement |
| Privacy/LGPD | governed | governed | governed | client/project lifecycle requirement |

## Builder-specific invariants

1. A Project never grants unrestricted access to another Project.
2. A DevTask must identify its Project when performing commercial work.
3. Production is never an implicit side effect of Build.
4. Release identity is explicit.
5. Evidence cannot contain credentials or raw secrets.
6. Protected security/configuration paths remain behind human-governed controls.
7. Domain products remain authoritative for their own data.
8. Cross-domain access is read-only by default.
9. Failed or ambiguous verification cannot be represented as successful delivery.
10. All high-impact operations remain auditable and approval-aware.

## Final validation

Unit, integration, E2E, performance, penetration, supply-chain and production smoke validation remain release gates and are not implied by this inventory.
