# Guia de diretórios do repositório KOVIAN

Este documento complementa `REPOSITORY_MAP.md` com uma descrição funcional das áreas principais. Cada diretório listado possui ou passa a possuir um README local com orientações próprias.

| Diretório | Responsabilidade |
|---|---|
| `.aistudio/` | Artefatos de fluxos de desenvolvimento assistido; não é fonte canônica do runtime. |
| `.github/` | Ownership, Dependabot e GitHub Actions. |
| `apps/` | Aplicações e limites de implantação: API e workspace web. |
| `contracts/` | Contratos e schemas compartilhados. |
| `deploy/` | Configuração de proxy e implantação. |
| `docs/` | Arquitetura, operação, segurança, auditorias e status. |
| `governance/` | Decisões e princípios de governança. |
| `integrations/` | Catálogo de integrações externas e migrações. |
| `migration/` | Snapshots de referência e evidências de migração. |
| `packages/` | Bibliotecas reutilizáveis, incluindo `kovian-domain`. |
| `products/` | Manifests e perfis de ciclo de vida dos produtos. |
| `public/` | Arquivos estáticos disponibilizados pelo frontend. |
| `registry/` | Registros declarativos consumidos pelo control plane. |
| `roadmap/` | Planejamento de capacidades e conclusão do ecossistema. |
| `runtime/` | Primitivas Python de governança. |
| `scripts/` | Validação, QA, banco de dados, backup e operação. |
| `src/` | Implementação principal do frontend React/TypeScript. |
| `tests/` | Testes de contrato, domínio, segurança e navegador. |

## Subdiretórios funcionais

| Caminho | Descrição |
|---|---|
| `.github/workflows/` | Workflows de CI, validação de plataforma e secret scanning. |
| `apps/api/` | API Java/Spring Boot, migrations e ambiente local. |
| `apps/web/` | Workspace Vite isolado; o frontend principal permanece atualmente em `src/`. |
| `contracts/events/` | Contratos de eventos. |
| `contracts/schemas/` | Schemas JSON versionados. |
| `docs/architecture/` | Arquitetura e desenhos técnicos. |
| `docs/audits/` | Relatórios históricos de auditoria. |
| `docs/security/` | Planos e políticas técnicas de segurança. |
| `migration/reference-projects/` | Quatro snapshots sanitizados de referência, não quatro produtos prontos para produção. |
| `packages/kovian-domain/src/` | Implementação do domínio compartilhado. |
| `packages/kovian-domain/test/` | Testes unitários do pacote de domínio. |
| `products/*/` | Manifestos por produto. |
| `registry/contracts/` | Definições de contratos registradas para o control plane. |
| `scripts/homologation/` | SQL auxiliar para ambientes locais/efêmeros. |
| `src/components/` | Componentes React reutilizáveis. |
| `src/lib/` | Clientes e utilitários do frontend. |

## Manutenção

1. Todo novo diretório de primeiro nível deve incluir README com responsabilidade, conteúdo, uso e limites.
2. Pastas com contratos, scripts ou registros devem documentar formato, consumidores e riscos.
3. Evite READMEs genéricos em pastas internas geradas por frameworks; documente fronteiras funcionais.
4. Atualize este guia quando a estrutura mudar.
5. Descrição documental não substitui comentários necessários, testes ou contratos executáveis.
6. Build verde não equivale a homologação ou prontidão de produção.
