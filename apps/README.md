# Aplicações KOVIAN

## Português
Agrupa aplicações e limites de implantação: `api/` contém a base Java/Spring Boot, PostgreSQL e Flyway; `web/` mantém configuração isolada Vite/React. O frontend funcional principal atualmente também está em `src/` com configuração na raiz; não presuma que `apps/web/` seja o artefato publicado sem conferir CI e deploy.

## English
Groups applications and deployment boundaries: `api/` contains the Java/Spring Boot foundation, PostgreSQL, and Flyway; `web/` holds isolated Vite/React configuration. The main functional frontend currently also lives under `src/` with root configuration; do not assume `apps/web/` is the deployed artifact without checking CI and deployment configuration.