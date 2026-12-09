# Índice da documentação — KOVIAN Fitness

Este diretório reúne especificações de produto, arquitetura, domínio, IA, segurança, operações e evolução. Consulte este índice antes de iniciar alterações para evitar duplicar decisões ou criar uma segunda fonte de verdade.

## Arquitetura e domínio

- [Arquitetura da aplicação](ARCHITECTURE.md)
- [Regras do domínio](DOMAIN_RULES.md)
- [Mapa dos domínios de gestão](MANAGEMENT_DOMAIN_MAP.md)
- [Contrato do ecossistema KOVIAN](KOVIAN_ECOSYSTEM_CONTRACT.md)
- [Contrato de integração KOVIAN](KOVIAN_INTEGRATION.md)
- [Contrato de integração KOVI](KOVI_INTEGRATION.md)
- [Contrato operacional do domínio OS](KOVIAN_OS_DOMAIN_NODE_CONTRACT.md)

## Backend, dados e frontend

- [Banco de dados](DATABASE.md)
- [Cutover do banco de produção](DB_PRODUCTION_CUTOVER.md)
- [Frontend](FRONTEND.md)
- [Mobile e PWA](MOBILE_PWA.md)
- [Form Builder](FORM_BUILDER.md)
- [Integrações](INTEGRATIONS.md)
- [Infraestrutura](INFRASTRUCTURE.md)

## IA e conhecimento

- [Base de conhecimento de IA](AI_KNOWLEDGE_BASE.md)
- [Knowledge Engine](AI_KNOWLEDGE_ENGINE.md)
- [Inteligência KOVI](KOVI_INTELLIGENCE.md)
- [Operações da inteligência KOVI](KOVI_INTELLIGENCE_OPERATIONS.md)
- [Arquitetura de providers com prioridade a opções gratuitas](FREE_FIRST_PROVIDER_ARCHITECTURE.md)
- [Plano de recuperação e RAG controlado](MACROBLOCK_10_CONTROLLED_RETRIEVAL_RAG.md)
- [Especificação de inteligência de movimento](MOVEMENT_INTELLIGENCE_SPEC.md)

## Segurança, privacidade e governança

- [Regras de segurança](SECURITY_RULES.md)
- [Matriz de controles de segurança](SECURITY_CONTROL_MATRIX.md)
- [Governança de dados e LGPD](LGPD_DATA_GOVERNANCE.md)
- [Privacidade e execução de IA](KOVIAN_FITNESS_PRIVACY_AI_EXECUTION.md)
- [Contrato de ações assistidas por IA](AI_ASSISTED_ACTIONS_20260916.md)

## Qualidade, operação e produção

- [Checklist de produção](PRODUCTION_CHECKLIST.md)
- [Prontidão para produção](PRODUCTION_READINESS.md)
- [Runbook de operações](PRODUCTION_OPERATIONS_RUNBOOK.md)
- [Padrão de QA local](LOCAL_QA_STANDARD.md)
- [Padrão de QA online](ONLINE_QA_STANDARD.md)
- [Auditoria da biblioteca de exercícios](EXERCISE_LIBRARY_AUDIT.md)
- [Auditoria do MVP](MVP_AUDIT.md)

## Roadmap, implementação e continuidade

- [Roadmap master](MASTER_ROADMAP.md) — referência principal para direção funcional e arquitetural.
- [Roadmap de implementação](IMPLEMENTATION_ROADMAP.md)
- [Próximos grandes blocos](NEXT_LARGE_BLOCKS.md)
- [Escopo restante de implementação](REMAINING_IMPLEMENTATION_SCOPE.md)
- [Blueprint de reconstrução](REBUILD_BLUEPRINT.md)
- [Inventário de reconstrução](REBUILD_INVENTORY.md)
- [Auditoria de migração legada](LEGACY_MIGRATION_AUDIT_20260916.md)

## Decisões técnicas

- [ADRs](decisions/) — decisões arquiteturais registradas.

## Histórico e blocos de execução

Os documentos `BLOCK_*` e `MACROBLOCK_*` registram entregas, auditorias e especificações por etapa. Consulte-os como histórico de implementação; o roadmap master e os contratos de domínio prevalecem quando houver divergência.

- [Arquivo de documentação legada](archive/README_LEGACY.md)

## Regras de manutenção

1. Auditar o código e os contratos existentes antes de implementar.
2. Atualizar documentação no mesmo bloco lógico da mudança.
3. Preservar migrations Flyway já aplicadas; nunca reescrever migrations executadas.
4. Não mover módulos Java, frontend, backend, infraestrutura ou scripts sem mapear imports, builds, Docker, deploy e workflows.
5. Não versionar credenciais, dados reais de alunos, dumps ou bancos locais.
6. Registrar comandos e resultados reais de lint, testes, build e QA; não declarar sucesso sem execução.
7. Manter a separação: Fitness é dono dos fatos do domínio; KOVI AI atua apenas por contratos autorizados.
8. O uso de Vibecoding deve permanecer transparente, com revisão e responsabilidade humanas.

## Instruções para agentes e colaboradores

Leia as [instruções do repositório](../AGENTS.md) antes de alterar código ou infraestrutura. Elas descrevem limites arquiteturais, comandos de validação, segurança, documentação e critérios para reorganizar arquivos sem quebrar dependências.
- [Mapa da estrutura do repositório](REPOSITORY_MAP.md) — diretórios, responsabilidades e cuidados de manutenção.
- [Auditoria de duplicatas](DUPLICATE_CLEANUP.md) — arquivos com hash idêntico, possíveis consumidores e decisões de limpeza.
