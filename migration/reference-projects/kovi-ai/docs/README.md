# Índice da documentação — KOVI AI

Documentação da camada de inteligência e orquestração do ecossistema KOVIAN. Este índice organiza a navegação sem alterar os caminhos atuais dos documentos.

## Arquitetura e visão do ecossistema

- [Arquitetura principal](../ARCHITECTURE.md)
- [Roadmap master do ecossistema](KOVIAN_GLOBAL_ROADMAP.md)
- [Especificação master KOVIAN](KOVIAN_MASTER_SPECIFICATION.md)
- [Arquitetura KOVIAN OS](KOVIAN_OS_ARCHITECTURE.md)
- [Blueprint estratégico](KOVIAN_STRATEGIC_BLUEPRINT.md)
- [Visão da plataforma KOVI](KOVI_PLATFORM_VISION.md)
- [Auditoria da arquitetura-fonte](SOURCE_ARCHITECTURE_AUDIT.md)

## Runtime, modelos e inteligência

- [Gateway de modelos](KOVI_MODEL_GATEWAY.md)
- [Status de implementação do runtime](KOVI_RUNTIME_IMPLEMENTATION_STATUS.md)
- [Runtime local executável](KOVI_LOCAL_EXECUTABLE.md)
- [Runtime local](LOCAL_RUNTIME.md)
- [API de memória](MEMORY_API.md)
- [Arquitetura de providers gratuitos primeiro](FREE_FIRST_PROVIDER_ARCHITECTURE.md)
- [Providers gratuitos](FREE_PROVIDERS.md)
- [Criatividade e multimodalidade](KOVI_CREATIVE_AND_MULTIMODAL.md)
- [Plataforma de voz](KOVI_VOICE_PLATFORM.md)

## Ferramentas, integrações e projetos

- [Integrações](INTEGRATIONS.md)
- [Plataforma de integração KOVI](KOVI_INTEGRATION_PLATFORM.md)
- [Cobertura de conectores externos](KOVI_EXTERNAL_CONNECTOR_COVERAGE.md)
- [Configuração e integrações](KOVI_CONFIGURATION_AND_INTEGRATIONS.md)
- [Contrato de workflows n8n](N8N_WORKFLOW_CONTRACT.md)
- [Arquitetura do Project Builder](KOVI_PROJECT_BUILDER_ARCHITECTURE.md)
- [Contrato de templates de projeto](KOVI_PROJECT_TEMPLATE_CONTRACT.md)
- [Modelo de entrega comercial](COMMERCIAL_DELIVERY_MODEL.md)
- [Operação da fábrica comercial](KOVI_COMMERCIAL_FACTORY_OPERATING_MODEL.md)

## Segurança, privacidade e governança

- [Matriz de segurança KOVIAN](KOVIAN_SECURITY_MATRIX.md)
- [Matriz de controles de segurança KOVI](KOVI_SECURITY_CONTROL_MATRIX.md)
- [Governança de privacidade e dados](PRIVACY_DATA_GOVERNANCE.md)
- [Matriz de capacidades](KOVIAN_CAPABILITY_MATRIX.md)
- [Modelo de evidências](KOVI_EVIDENCE_MODEL.md)
- [Matriz de conclusão e controles](COMPLETION_CONTROL_MATRIX.md)

## Qualidade, validação e operação

- [Runbook de validação completa](FULL_VALIDATION_RUNBOOK.md)
- [Padrão de QA local](LOCAL_QA_STANDARD.md)
- [Padrão de QA online](ONLINE_QA_STANDARD.md)
- [Motor de validação KOVIAN](KOVIAN_VALIDATION_ENGINE.md)
- [Operações de produção](PRODUCTION_OPERATIONS.md)
- [Pré-verificação do banco de produção](ECOSYSTEM_PRODUCTION_DATABASE_PREFLIGHT.md)
- [Auditoria do MVP](MVP_AUDIT.md)

## Roadmap e continuidade

- [Roadmap](ROADMAP.md)
- [Status de implementação](IMPLEMENTATION_STATUS.md)
- [Próximo bloco de implementação KOVIAN](KOVIAN_NEXT_IMPLEMENTATION_BLOCK.md)
- [Próximo bloco do control plane KOVI](KOVI_NEXT_EXECUTION_CONTROL_PLANE.md)
- [Escopo restante](REMAINING_IMPLEMENTATION_SCOPE.md)
- [Blueprint de reconstrução](REBUILD_BLUEPRINT.md)
- [Fundação de reconstrução](REBUILD_FOUNDATION.md)
- [Inventário de reconstrução](REBUILD_INVENTORY.md)
- [Reconstrução de APIs e fluxos](REBUILD_API_AND_FLOWS.md)
- [Contexto do projeto](PROJECT_CONTEXT.md)
- [Estado de continuidade do chat](KOVIAN_CHAT_CONTINUITY_STATE.md)

## Decisões arquiteturais

- [ADRs gerais](decisions/)
- [ADRs do produto KOVI](adr/)

## Regras de manutenção

1. Separar orquestração de IA das fontes de verdade dos produtos de domínio.
2. Aplicar autenticação, autorização, escopos e aprovação explícita às ferramentas.
3. Tratar contexto externo e conteúdo recuperado como dados não confiáveis.
4. Não permitir que o modelo contorne controles de domínio ou execute mutações sensíveis sem governança.
5. Não mover artefatos, código ou documentação sem mapear build, deploy, scripts e consumidores.
6. Distinguir código implementado, integração validada, ambiente implantado e prontidão de produção.
7. Registrar evidências reais de testes, QA e validação.
8. Descrever Vibecoding com transparência e responsabilidade humana.

## Instruções para agentes e colaboradores

Leia as [instruções do repositório](../AGENTS.md) antes de alterar código ou infraestrutura. Elas descrevem limites arquiteturais, comandos de validação, segurança, documentação e critérios para reorganizar arquivos sem quebrar dependências.
- [Mapa da estrutura do repositório](REPOSITORY_MAP.md) — diretórios, responsabilidades e cuidados de manutenção.
- [Auditoria de duplicatas](DUPLICATE_CLEANUP.md) — arquivos com hash idêntico, possíveis consumidores e decisões de limpeza.
