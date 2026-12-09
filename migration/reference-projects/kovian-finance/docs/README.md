# Índice da documentação — KOVIAN Finance

Documentação de arquitetura, domínio financeiro, integrações, segurança, qualidade e operação do produto.

## Arquitetura e domínio

- [Arquitetura](ARCHITECTURE.md)
- [Status do projeto](PROJECT_STATUS.md)
- [Auditoria do MVP](MVP_AUDIT.md)
- [Auditoria de navegação](NAVIGATION_AUDIT.md)
- [Contrato do ecossistema KOVIAN](KOVIAN_ECOSYSTEM_CONTRACT.md)
- [Contrato de integração KOVIAN](KOVIAN_INTEGRATION.md)
- [Contrato de integração KOVI](KOVI_INTEGRATION.md)

## Integrações e plataforma

- [Integrações](INTEGRATIONS.md)
- [Integração do módulo Finance](FINANCE_MODULE_INTEGRATION.md)
- [Integração com Gestão Finance](INTEGRACAO_GESTAO_FINANCE.md)
- [Contrato do domínio OS](KOVIAN_OS_DOMAIN_NODE_CONTRACT.md)
- [Control plane do KOVIAN Finance](KOVIAN_FINANCE_CONTROL_PLANE.md)
- [Alvo de produção](KOVIAN_FINANCE_PRODUCTION_TARGET.md)
- [Arquitetura de providers gratuitos primeiro](FREE_FIRST_PROVIDER_ARCHITECTURE.md)

## Segurança e dados

- [Matriz de controles de segurança](SECURITY_CONTROL_MATRIX.md)
- [Governança de dados e LGPD](LGPD_DATA_GOVERNANCE.md)
- [Migração de dados de gestão](MANAGEMENT_DATA_MIGRATION.md)

## Qualidade e operação

- [Padrão de QA local](LOCAL_QA_STANDARD.md)
- [Padrão de QA online](ONLINE_QA_STANDARD.md)
- [Prontidão para produção](PRODUCTION_READINESS.md)
- [Runbook de produção](PRODUCTION_RUNBOOK.md)
- [Runbook de operações](PRODUCTION_OPERATIONS_RUNBOOK.md)
- [Plano de release — bloco 14](PRODUCTION_RELEASE_BLOCK14.md)
- [Mobile e PWA](MOBILE_PWA.md)

## Roadmap e reconstrução

- [Roadmap de conclusão](PROJECT_COMPLETION_ROADMAP.md)
- [Blueprint de reconstrução](REBUILD_BLUEPRINT.md)
- [Fundação de reconstrução](REBUILD_FOUNDATION.md)
- [Inventário de reconstrução](REBUILD_INVENTORY.md)
- [Reconstrução de APIs e fluxos](REBUILD_API_AND_FLOWS.md)
- [Escopo restante](REMAINING_IMPLEMENTATION_SCOPE.md)
- [Plano de aceleração open source](OPEN_SOURCE_ACCELERATOR_PLAN.md)
- [Fundação open source](OPEN_SOURCE_FOUNDATION.md)
- [Mapeamento do planejador financeiro upstream](UPSTREAM_PERSONAL_FINANCE_PLANNER_MAPPING.md)

## Decisões e especificações

- [ADRs](decisions/) — decisões arquiteturais.
- [Superpowers: planos](superpowers/plans/) — planos de implementação.
- [Superpowers: especificações](superpowers/specs/) — especificações técnicas.

## Regras de manutenção

1. Preservar integridade financeira: valores monetários com precisão decimal e operações auditáveis.
2. Manter idempotência, autorização no servidor e isolamento de dados.
3. Não permitir mutações financeiras silenciosas disparadas por IA.
4. Preservar migrations já aplicadas e validar qualquer alteração de schema.
5. Não mover diretórios ou aplicações sem revisar Maven, frontend, Docker, scripts e deploy.
6. Não versionar credenciais, dados financeiros reais, dumps ou bancos locais.
7. Registrar evidências reais de testes, build e QA; não confundir código implementado com prontidão de produção.

## Instruções para agentes e colaboradores

Leia as [instruções do repositório](../AGENTS.md) antes de alterar código ou infraestrutura. Elas descrevem limites arquiteturais, comandos de validação, segurança, documentação e critérios para reorganizar arquivos sem quebrar dependências.
- [Mapa da estrutura do repositório](REPOSITORY_MAP.md) — diretórios, responsabilidades e cuidados de manutenção.
- [Auditoria de duplicatas](DUPLICATE_CLEANUP.md) — arquivos com hash idêntico, possíveis consumidores e decisões de limpeza.
