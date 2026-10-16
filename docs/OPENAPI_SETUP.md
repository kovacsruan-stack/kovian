# OpenAPI / Swagger

KOVIAN uses springdoc-openapi to generate an interactive contract from Spring MVC controllers and validation annotations.

## Enable only in a controlled environment

Documentation endpoints are **disabled by default**. To enable them for development or an approved internal environment, set:

```bash
KOVIAN_API_DOCS_ENABLED=true
```

When enabled, the endpoints are:

- Swagger UI: `/swagger-ui.html`
- OpenAPI JSON: `/v3/api-docs`
- OpenAPI YAML: `/v3/api-docs.yaml`

The switch controls Springdoc and the matching Spring Security allowlist. With the switch off, documentation routes are not permitted by the application security rules. Do not enable it on a public production environment without reviewing whether the API schema should be exposed.

## Authentication

The generated OpenAPI definition advertises HTTP Bearer JWT authentication. Swagger UI's **Authorize** control accepts a token issued by the configured OIDC provider; it does not issue tokens or bypass tenant membership checks. Workspace endpoints must still resolve an active membership, and the API remains fail-closed when OIDC is not configured.

## Compatibility and validation

- Backend baseline: Spring Boot 3.4.5 / Java 21.
- springdoc-openapi 2.8.9 is pinned to the Spring Boot 3.4-compatible 2.8 line; do not replace it with springdoc 3.x without upgrading the Spring Boot major version.
- This change adds the library and guarded configuration only. It does not claim a successful Maven build or runtime smoke test; GitHub Actions credits are unavailable, so validate with `mvn -f apps/api/pom.xml verify` in an authorized environment before treating the generated schema as release-ready.
