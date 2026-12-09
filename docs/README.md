# Documentação do KOVIAN

Índice central da documentação técnica, operacional e de produto do ecossistema KOVIAN. Os documentos permanecem em suas localizações atuais; este arquivo organiza a descoberta e não altera a estrutura de execução.

## Comece por aqui

| Objetivo | Documento |
|---|---|
| Centralização do ecossistema | [Índice](../migration/README.md) · [Plano do monorepo](MONOREPO_MIGRATION_PLAN.md) · [Auditoria](../migration/IMPORT_AUDIT_2026-12-09.md) |
| Entender o produto e a plataforma | [Visão e arquitetura do produto](KOVIAN_PRODUCT_PLATFORM_ARCHITECTURE.md) |
| Entender a arquitetura do ecossistema | [Arquitetura do ecossistema](ECOSYSTEM_ARCHITECTURE.md) |
| Consultar o estado real do projeto | [Status do projeto](PROJECT_STATUS.md) · [Status de implementação](IMPLEMENTATION_STATUS.md) |
| Conhecer os limites e regras de engenharia | [Regras mestres de engenharia](KOVIAN_MASTER_ENGINEERING_RULES.md) |
| Executar localmente | [Desenvolvimento local](LOCAL_DEVELOPMENT.md) |
| Entender a API | [API de agendamentos](BOOKING_API.md) · [Contratos centrais](CORE_CONTRACTS.md) |
| Avaliar segurança | [Baseline de segurança](SECURITY_BASELINE.md) |
| Avaliar releases | [Release gates](RELEASE_GATES.md) · [Checklist de release](RELEASE_CHECKLIST.md) |

## Índice por assunto

### 1. Produto, visão e estratégia
- [Blueprint unificado do produto](KOVIAN_UNIFIED_PRODUCT_BLUEPRINT.md)
- [Especificação da plataforma universal](KOVIAN_UNIVERSAL_PLATFORM_SPEC.md)
- [Visão dos segmentos de produto](PRODUCT_VISION_VERTICALS.md)
- [Roadmap de produto](PRODUCT_ROADMAP.md)
- [Roadmap do ecossistema](ECOSYSTEM_ROADMAP.md)
- [Plano de lançamento MVP free-first](MVP_FREE_FIRST_LAUNCH_PLAN.md)
- [Produto Kovian Forge 3D](PRODUCT_KOVIAN_FORGE_3D.md)
- [Uso atual do KOVI](USING_KOVI_NOW.md)

### 2. Arquitetura, domínios e contratos
- [Arquitetura do ecossistema](ECOSYSTEM_ARCHITECTURE.md)
- [Arquitetura da plataforma KOVIAN](KOVIAN_PRODUCT_PLATFORM_ARCHITECTURE.md)
- [Arquitetura do runtime KOVI](KOVI_RUNTIME_ARCHITECTURE.md)
- [Runtime KOVI](KOVI_RUNTIME.md)
- [Arquitetura multiagente](architecture/KOVIAN_MULTI_AGENT_ARCHITECTURE.md)
- [Contratos centrais](CORE_CONTRACTS.md)
- [Propriedade de funcionalidades e navegação](FEATURE_OWNERSHIP_AND_NAVIGATION.md)
- [Plano de integração controlada](KOVIAN_CONTROLLED_INTEGRATION_PLAN.md)
- [Integrações](INTEGRATIONS.md)

### 3. API, agenda, clientes e operações
- [API de agendamentos](BOOKING_API.md)
- [API pública de agendamento](PUBLIC_BOOKING_API.md)
- [Jornada do cliente SaaS](SAAS_CUSTOMER_JOURNEY.md)
- [Ledger de pagamentos de clientes](CUSTOMER_PAYMENT_LEDGER.md)
- [API de auditoria de tenants](TENANT_AUDIT_API.md)
- [API de equipes por tenant](TENANT_TEAM_API.md)
- [Convites de equipe](TEAM_INVITATIONS.md)
- [Plataforma](PLATFORM.md)
- [Configuração OpenAPI](OPENAPI_SETUP.md)

### 4. Financeiro, cobrança e preços
- [Fundação de billing SaaS](SAAS_BILLING_FOUNDATION.md)
- [Integração Stripe](STRIPE_BILLING.md)
- [Provedores de pagamento](PAYMENT_PROVIDERS.md)
- [Empacotamento de planos SaaS](SAAS_PLAN_PACKAGING_PROPOSAL.md)
- [Preços internacionais](INTERNATIONAL_PRICING.md)
- [Preços regionais](REGIONAL_PRICING.md)

### 5. Segurança, identidade e privacidade
- [Baseline de segurança](SECURITY_BASELINE.md)
- [Plano de rollout RLS por tenant](TENANT_RLS_ROLLOUT_STATUS.md)
- [Plano RLS backend-only](security/BACKEND_ONLY_RLS_PLAN.md)
- [API de aprovações de ferramentas KOVI](KOVI_TOOL_APPROVALS_API.md)
- [Política de fallback e continuidade](CONTINUITY_FALLBACK_POLICY.md)

### 6. Desenvolvimento, QA e homologação
- [Desenvolvimento local](LOCAL_DEVELOPMENT.md)
- [Padrão de QA local](LOCAL_QA_STANDARD.md)
- [Homologação local](LOCAL_HOMOLOGATION.md)
- [Integração local com PostgreSQL](LOCAL_POSTGRES_INTEGRATION.md)
- [OIDC E2E local](LOCAL_OIDC_E2E.md)
- [Checklist de QA mobile](MOBILE_QA_CHECKLIST.md)
- [Auditoria visual e funcional](UI_VISUAL_FUNCTIONAL_AUDIT_20261014.md)
- [Sistema UI/UX](UI_UX_SYSTEM.md)
- [Tokens de UI](ui-tokens.json)

### 7. Deploy, operação e recuperação
- [Guia de deploy em produção](PRODUCTION_DEPLOYMENT_GUIDE.md)
- [Runbook de disaster recovery](DR_RUNBOOK.md)
- [Configuração persistente local](LOCAL_PERSISTENT_SETUP.md)
- [Operação de releases](RELEASE_OPERATIONS.md)
- [Gates de release](RELEASE_GATES.md)
- [Checklist de release](RELEASE_CHECKLIST.md)
- [Relatório de release candidate](RELEASE_CANDIDATE_REPORT.md)
- [Auditoria de prontidão de release](RELEASE_READINESS_AUDIT.md)

### 8. Auditorias, status e continuidade
- [Status do projeto](PROJECT_STATUS.md)
- [Status de implementação](IMPLEMENTATION_STATUS.md)
- [Registro de tarefas](PROJECT_TASK_REGISTER.md) · [CSV](PROJECT_TASK_REGISTER.csv)
- [Baseline de progresso](PROJECT_PROGRESS_BASELINE_20261014.md)
- [Auditoria full-stack](FULLSTACK_AUDIT_20261018.md)
- [Auditoria pré-produção](PRE_PRODUCTION_AUDIT_20261018.md)
- [Auditoria comercial e end-to-end](AUDITORIA_COMERCIAL_E_END_TO_END_20261018.md)
- [Auditoria de gaps de migração](ECOSYSTEM_MIGRATION_GAP_AUDIT_20261016.md)
- [Auditoria de plugins e integrações](PLUGIN_INTEGRATION_AUDIT_20261017.md)
- [Auditoria de integração local](LOCAL_INTEGRATION_STATUS_20261013.md)
- [Auditoria de consolidação local](LOCAL_CONSOLIDATION_AUDIT.md)
- [Checkpoint de implementação contínua](CONTINUOUS_IMPLEMENTATION_CHECKPOINT_20260923.md)
- [Continuidade de engenharia](ENGINEERING_CONTINUATION_20261014.md)

## Documentação relacionada fora de `docs/`

- [Arquitetura-alvo do ecossistema](../ECOSYSTEM_TARGET_ARCHITECTURE.md)
- [Matriz de referências Team RK](../TEAM_RK_REFERENCE_MATRIX.md)
- [Evolução do projeto](../PROJECT_EVOLUTION.md)
- [Política de segurança](../SECURITY.md)
- [README da API](../apps/api/README.md)

## Como interpretar status e evidências

- Um documento de arquitetura descreve intenção ou desenho; não comprova implementação.
- Um status de implementação deve ser conferido com código, testes e configuração atuais.
- Build verde não comprova homologação end-to-end nem prontidão para produção.
- Integrações externas dependem de credenciais, configuração e validação no ambiente de destino.
- Relatórios datados são registros históricos; verifique a data e os documentos de status mais recentes antes de tomar decisões.

## Convenções de manutenção

1. Atualize este índice ao adicionar ou renomear documentos.
2. Preserve nomes e caminhos existentes enquanto referências não forem migradas.
3. Não mova migrations, contratos, workflows ou arquivos de configuração sem análise de dependências.
4. Não publique segredos, dados pessoais ou dados reais de clientes.
5. Registre claramente o que está implementado, testado, homologado e implantado.
6. Desenvolvimento assistido por IA (Vibecoding) deve permanecer transparente; decisões, revisão e validação técnica precisam de responsabilidade humana.

## Instruções para agentes e colaboradores

Antes de alterar código, documentação ou infraestrutura, leia as [instruções do repositório](../AGENTS.md). Elas definem comandos de referência, limites de segurança, regras para arquivos gerados, critérios de validação e cuidados para mudanças estruturais.

## Estrutura do repositório

- [Mapa de diretórios](REPOSITORY_MAP.md) — responsabilidade das pastas, pontos de entrada e cuidados para reorganização.
- [Auditoria de duplicatas](DUPLICATE_CLEANUP.md) — arquivos com hash idêntico, possíveis consumidores e decisões de limpeza.


## Navegação estrutural e arquivos

- [Guia de diretórios](REPOSITORY_DIRECTORY_GUIDE.md) — responsabilidade das pastas principais e subpastas funcionais.
- [Catálogo dos arquivos da raiz](ROOT_FILE_CATALOG.md) — descrição dos arquivos de configuração e entrada diretamente na raiz.
- Consulte também os READMEs locais de cada área para comandos, consumidores, segurança e limites.
