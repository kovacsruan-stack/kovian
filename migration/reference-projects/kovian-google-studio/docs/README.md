# Documentação — KOVIAN Google AI Studio

Índice central do protótipo/plataforma KOVIAN organizado por arquitetura, produtos, contratos, governança, integrações, runtime, validação e operação.

## Comece por aqui

| Objetivo | Documento |
|---|---|
| Entender arquitetura do ecossistema | [Arquitetura do ecossistema](ECOSYSTEM_ARCHITECTURE.md) |
| Entender a arquitetura-alvo | [Arquitetura-alvo](../ECOSYSTEM_TARGET_ARCHITECTURE.md) |
| Consultar o estado documentado | [Status do projeto](PROJECT_STATUS.md) · [Status de implementação](IMPLEMENTATION_STATUS.md) |
| Entender os produtos e contratos | [Blueprint unificado](KOVIAN_UNIFIED_PRODUCT_BLUEPRINT.md) · [Contratos centrais](CORE_CONTRACTS.md) |
| Conhecer regras de engenharia | [Regras mestres](KOVIAN_MASTER_ENGINEERING_RULES.md) |
| Executar e homologar localmente | [Desenvolvimento local](LOCAL_DEVELOPMENT.md) · [Homologação local](LOCAL_HOMOLOGATION.md) |
| Revisar segurança | [Baseline de segurança](SECURITY_BASELINE.md) · [Política do repositório](../SECURITY.md) |

## Índice por assunto

### 1. Estratégia, produto e roadmap
- [Blueprint unificado do produto](KOVIAN_UNIFIED_PRODUCT_BLUEPRINT.md)
- [Especificação da plataforma universal](KOVIAN_UNIVERSAL_PLATFORM_SPEC.md)
- [Arquitetura da plataforma de produto](KOVIAN_PRODUCT_PLATFORM_ARCHITECTURE.md)
- [Plataforma](PLATFORM.md)
- [Roadmap do ecossistema](ECOSYSTEM_ROADMAP.md)
- [Plano de lançamento MVP free-first](MVP_FREE_FIRST_LAUNCH_PLAN.md)
- [Produto Kovian Forge 3D](PRODUCT_KOVIAN_FORGE_3D.md)
- [Como usar KOVI hoje](USING_KOVI_NOW.md)
- [Evolução do projeto](../PROJECT_EVOLUTION.md)

### 2. Arquitetura, domínios e runtime
- [Arquitetura do ecossistema](ECOSYSTEM_ARCHITECTURE.md)
- [Arquitetura-alvo](../ECOSYSTEM_TARGET_ARCHITECTURE.md)
- [Runtime KOVI](KOVI_RUNTIME.md)
- [Arquitetura do runtime KOVI](KOVI_RUNTIME_ARCHITECTURE.md)
- [Autodesenvolvimento KOVI](KOVI_SELF_DEVELOPMENT.md)
- [Propriedade de funcionalidades e navegação](FEATURE_OWNERSHIP_AND_NAVIGATION.md)
- [Plano de integração controlada](KOVIAN_CONTROLLED_INTEGRATION_PLAN.md)
- [Fallback e continuidade](CONTINUITY_FALLBACK_POLICY.md)
- [Runbook de disaster recovery](DR_RUNBOOK.md)

### 3. Contratos, eventos e integrações
- [Contratos centrais](CORE_CONTRACTS.md)
- [Integrações](INTEGRATIONS.md)
- [API de agendamento público](PUBLIC_BOOKING_API.md)
- [API de aprovações de ferramentas KOVI](KOVI_TOOL_APPROVALS_API.md)
- [Catálogo de contratos](../contracts/README.md)
- [Contratos de eventos](../contracts/events/README.md)
- [Catálogo de integrações](../integrations/catalog.json)
- [Matriz de referências Team RK](../TEAM_RK_REFERENCE_MATRIX.md)

### 4. Produtos e registros do ecossistema
- [KOVI AI](../products/kovi-ai/README.md)
- [KOVIAN Business](../products/kovian-business/README.md)
- [KOVIAN Analytics](../products/kovian-analytics/README.md)
- [KOVIAN Marketplace](../products/kovian-marketplace/README.md)
- [Manifestos de produto](../products)
- [Registro de produtos](../registry/products.yaml) · [JSON](../registry/products.json)
- [Definições de produto](../registry/product-definitions.yaml)
- [Registro de agentes](../registry/agents.yaml)
- [Registro de ferramentas](../registry/tools.yaml)
- [Registro de integrações](../registry/integrations.yaml)
- [Registro de capacidades](../registry/capabilities.yaml)

### 5. Segurança, identidade e governança
- [Baseline de segurança](SECURITY_BASELINE.md)
- [Governança de entrega de projetos](PROJECT_DELIVERY_GOVERNANCE.md)
- [Decisões de governança](../governance/DECISIONS.md)
- [Constituição do ecossistema](../registry/constitution.yaml)
- [Governança de IA](../registry/ai-governance.yaml)
- [Registro de identidade](../registry/identity.yaml)
- [Registro de segurança](../registry/security.yaml)
- [Auditoria de gaps FitHub/Kovian](FITHUB_KOVIAN_GAP_AUDIT_20261014.md)

### 6. Desenvolvimento, QA e homologação
- [Desenvolvimento local](LOCAL_DEVELOPMENT.md)
- [Padrão de QA local](LOCAL_QA_STANDARD.md)
- [Homologação local](LOCAL_HOMOLOGATION.md)
- [Integração local PostgreSQL](LOCAL_POSTGRES_INTEGRATION.md)
- [OIDC E2E local](LOCAL_OIDC_E2E.md)
- [Checklist de QA mobile](MOBILE_QA_CHECKLIST.md)
- [Auditoria visual e funcional](UI_VISUAL_FUNCTIONAL_AUDIT_20261014.md)
- [Sistema UI/UX](UI_UX_SYSTEM.md)
- [Validador de contratos](../scripts/validate-platform-contracts.mjs)
- [Suíte de testes](../tests)

### 7. Operação, releases e continuidade
- [Checklist de release](RELEASE_CHECKLIST.md)
- [Gates de release](RELEASE_GATES.md)
- [Operações de release](RELEASE_OPERATIONS.md)
- [Plano de billing SaaS](SAAS_BILLING_FOUNDATION.md)
- [Jornada do cliente SaaS](SAAS_CUSTOMER_JOURNEY.md)
- [Empacotamento de planos](SAAS_PLAN_PACKAGING_PROPOSAL.md)
- [API de auditoria de tenants](TENANT_AUDIT_API.md)
- [API de equipes por tenant](TENANT_TEAM_API.md)
- [Checkpoint de implementação contínua](CONTINUOUS_IMPLEMENTATION_CHECKPOINT_20260923.md)
- [Continuidade de engenharia](ENGINEERING_CONTINUATION_20261014.md)

### 8. Status, auditorias e registros
- [Status do projeto](PROJECT_STATUS.md)
- [Status de implementação](IMPLEMENTATION_STATUS.md)
- [Registro de tarefas](PROJECT_TASK_REGISTER.md) · [CSV](PROJECT_TASK_REGISTER.csv)
- [Baseline de progresso](PROJECT_PROGRESS_BASELINE_20261014.md)
- [Auditoria de consolidação local](LOCAL_CONSOLIDATION_AUDIT.md)
- [Status de integração local](LOCAL_INTEGRATION_STATUS_20261013.md)
- [Auditoria de gaps FitHub/Kovian](FITHUB_KOVIAN_GAP_AUDIT_20261014.md)
- [Roadmap de conclusão](../roadmap/ECOSYSTEM_COMPLETION.md)
- [Blueprint de capacidades](../roadmap/ECOSYSTEM_CAPABILITY_BLUEPRINT.md)

## Estrutura de código

- `src/` — aplicação web e experiência de agendamento.
- `apps/web/` — aplicação web adicional/área de produto; conferir o estado real dos scripts antes de assumir autonomia de build.
- `contracts/` — contratos JSON e schemas de eventos.
- `registry/` — registros declarativos de produtos, agentes, capacidades, ferramentas, políticas e contratos.
- `products/` — manifestos e documentação por produto.
- `integrations/` — catálogo e dados de integração.
- `governance/` — decisões e políticas de governança.
- `roadmap/` — blueprints e critérios de conclusão.
- `scripts/` e `tests/` — validação, homologação e testes automatizados.

## Como interpretar status

- Este repositório contém especificações, contratos, registros e código; a presença de um manifesto ou contrato não comprova que um serviço esteja implantado.
- Arquitetura-alvo e roadmap descrevem intenção, não implementação concluída.
- Testes de contrato não substituem testes integrados com provedores e ambientes reais.
- Verifique status, commits e evidências atuais antes de afirmar prontidão de produção.

## Convenções de manutenção

1. Atualize este índice quando documentos, produtos ou contratos forem adicionados.
2. Preserve caminhos de contratos e registros consumidos por código e CI.
3. Mudanças incompatíveis em contratos exigem versionamento e estratégia de migração.
4. Não publique segredos, dados reais ou credenciais.
5. Mantenha Vibecoding transparente; revisão, decisões, testes e responsabilidade permanecem humanas.

## Instruções para agentes e colaboradores

Antes de alterar código, documentação ou infraestrutura, leia as [instruções do repositório](../AGENTS.md). Elas definem comandos de referência, limites de segurança, regras para arquivos gerados, critérios de validação e cuidados para mudanças estruturais.
- [Mapa da estrutura do repositório](REPOSITORY_MAP.md) — diretórios, responsabilidades e cuidados de manutenção.
- [Auditoria de duplicatas](DUPLICATE_CLEANUP.md) — arquivos com hash idêntico, possíveis consumidores e decisões de limpeza.
