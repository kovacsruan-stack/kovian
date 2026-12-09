# Auditoria de consolidação local — KOVIAN
Data da inspeção: 2026-10-13
Escopo: inventário inicial de D:\GitHub, inspeção seletiva de arquivos locais e comparação estrutural com QuiK000/FitHub.

## Decisão de produto
KOVIAN será uma única plataforma SaaS white-label multi-tenant para negócios de serviços. KOVI AI será a camada de inteligência integrada, não um produto de gestão separado. O núcleo inclui CRM/clientes, agenda/serviços, financeiro empresarial, equipe/operações, relatórios, notificações, permissões, auditoria e configuração de marca. Funcionalidades exclusivas de prescrição de treino, biblioteca de exercícios, nutrição e avaliação corporal não fazem parte do núcleo; recursos como aulas recorrentes, matrículas, presença e lista de espera podem existir no template opcional Fitness.

## Inventário local observado
- `D:\GitHub\kovian`: plano de controle do ecossistema, contratos, manifests, registros de produtos, governança, arquitetura e scripts de validação. O README descreve explicitamente este repositório como control plane, não como aplicação de negócio unificada.
- `D:\GitHub\kovian-finance`: frontend React/TypeScript em `frontend/src`, backend Python/FastAPI em `backend/app` e documentação extensa. O README e PROJECT_STATUS descrevem, porém, o produto canônico Finance como Java 21/Spring Boot/PostgreSQL; há, portanto, divergência entre documentação e o código local visível que precisa ser reconciliada antes de escolher a base.
- `D:\GitHub\kovian-finance\kovian-gestao`: aplicação React/Vite com App.tsx e CSS próprios; candidata para referência de fluxos administrativos e UX, não assumir que já está integrada ao backend principal.
- `D:\GitHub\kovian-fitness`: projeto separado com frontend/backend e ampla documentação de gestão fitness. README descreve Java 21/Spring Boot + React/TypeScript; documentação inclui autenticação, perfis, agenda/sessões, matrículas, pagamentos, notificações, analytics, treino, nutrição e progresso.
- `D:\GitHub\kovi-ai`: frontend React/TypeScript e backend Python, com memória, RAG, roteamento de provedores, ferramentas, autenticação, isolamento de workspace, auditoria e testes. README descreve KOVI AI como camada de inteligência do ecossistema.
- Também existem `kovian-core`, `kovian-bridge`, `kovian-hub`, `kovian-os`, `kovian-mobile`, `kovian-templates`, `kovian-forge-3d` e diretórios de arquivo/backup/avaliação. Não incorporá-los sem mapear finalidade e dependências.

## Comparação e checkout local do FitHub
Referência: https://github.com/QuiK000/FitHub
O checkout de referência foi concluído em `D:\GitHub\kovian\integrations\FitHub`, branch `master`, commit inicial `77552f1a58715875c57aab3fad700b99caf35af3`. O usuário confirmou nesta conversa que há autorização para usar/copiar o projeto. O histórico Git original foi preservado e o diretório está sendo tratado como fonte de referência, não como uma segunda aplicação a ser montada no menu do Kovian.
O plano de migração está em `integrations/FitHub/KOVIAN_MIGRATION.md`; o mapa de funcionalidades é `integrations/fithub-migration.json`. O processo é incremental: clientes e identidade reutilizam os módulos canônicos; sessões/aulas estendem a Agenda; contratos/matrículas ficam em Planos e contratos; pagamentos continuam pertencendo ao Financeiro central. Prescrições de treino, exercícios, nutrição e avaliações corporais não entram no núcleo empresarial compartilhado.
**Licença/permissão:** a autorização do usuário foi registrada como informação operacional, mas o comprovante/licença do titular ainda deve ser guardado no diretório de referência se houver um documento separado. Preservar avisos e atribuição upstream ao portar arquivos.

## Mapa inicial de reaproveitamento
| Domínio | Fonte candidata | Ação |
|---|---|---|
| Identidade e autorização | Kovian Fitness + Kovi AI | Comparar modelos/fluxos; escolher um único contrato de identidade e workspace/tenant. Não duplicar auth. |
| CRM/clientes | Fitness + Gestão | Extrair cadastro, perfil, histórico e relacionamentos genéricos; remover dependência de treino. |
| Agenda e serviços | Fitness + Finance Calendar + Gestão | Consolidar agenda de serviços e profissionais; manter classes/lotação/lista de espera no template Fitness. |
| Financeiro empresarial | Finance | Reaproveitar regras de ledger, lançamentos, recorrências, importação e conciliação, mas adaptar conceitos de finanças pessoais para contas a pagar/receber, caixa, despesas e receita empresarial. |
| Dashboard e relatórios | Finance + Fitness + Gestão | Reusar componentes visuais e cálculos após alinhar contratos; evitar métricas duplicadas e somas incompatíveis. |
| Kovi AI | Kovi AI | Integrar por API/ferramentas autorizadas; sem acesso irrestrito ao banco e sem mutações financeiras sem autorização explícita. |
| Marca e templates | Kovian control plane + Gestão + templates | Configuração por tenant, tema e módulos habilitados; separar template visual de permissões e dados. |
| Notificações e integrações | Finance + Fitness + Kovi AI | Unificar contratos, deduplicação, auditoria e preferências por tenant. |

## Arquivos/pontos de entrada identificados
### Finance
- `backend/app/main.py`, `auth_routes.py`, `finance_routes.py`, `management_routes.py`, `planning_routes.py`, `models.py`, `schemas.py`, `security.py`, `ledger.py`
- `frontend/src/App.tsx`, `ControlPlane.tsx`, `pages/FinancePage.tsx`, `pages/ManagementPage.tsx`, `pages/CalendarPage.tsx`, `pages/ManagementImportPanel.tsx`, `pages/ManagementReconciliationPanel.tsx`, `lib/api.ts`, `lib/financeTypes.ts`
- Documentação prioritária: `docs/ARCHITECTURE.md`, `docs/FINANCE_MODULE_INTEGRATION.md`, `docs/MANAGEMENT_DATA_MIGRATION.md`, `docs/PROJECT_STATUS.md`, `docs/SECURITY_CONTROL_MATRIX.md`
### Gestão
- `kovian-finance/kovian-gestao/src/App.tsx`, `index.css`, `package.json`
### Fitness
- `frontend/src`, `backend`, `pom.xml`, `readme.md`
- Documentação prioritária: `docs/MANAGEMENT_DOMAIN_MAP.md`, `docs/MVP_AUDIT.md`, `docs/DOMAIN_RULES.md`, `docs/LGPD_DATA_GOVERNANCE.md`, `docs/KOVI_INTELLIGENCE.md`
### Kovi AI
- `frontend/src/App.tsx`, `WorkspaceShell.tsx`, `lib/api.ts`; `backend/app/main.py`, `conversation_routes.py`, `agent_policy.py`, `security.py`
- Documentação prioritária: `ARCHITECTURE.md`, `docs/LOCAL_QA_STANDARD.md`, `docs/FREE_PROVIDERS.md`, `docs/KOVI_MODEL_GATEWAY.md`
### Control plane
- `docs/ECOSYSTEM_ARCHITECTURE.md`, `docs/IMPLEMENTATION_STATUS.md`, `docs/KOVIAN_PRODUCT_PLATFORM_ARCHITECTURE.md`, `products/*/manifest.json`, `registry/*`, `contracts/*`

## Invariantes a preservar
1. Cada registro de negócio pertence a um tenant/workspace derivado de identidade autenticada; nunca confiar em tenant/owner enviado pelo cliente sem autorização.
2. Valores monetários usam decimal no backend.
3. Transferências não são receitas/despesas.
4. Pagamento de fatura de cartão não duplica a despesa da compra.
5. Cancelamentos/reversões e importações precisam ser idempotentes.
6. Diferenciar realizado, pendente e previsto nos relatórios.
7. KOVI AI acessa os domínios por serviços/ferramentas autorizados; não escreve diretamente nas tabelas de domínio.
8. Manter auditoria e compatibilidade LGPD, com isolamento por tenant.

## Bloqueios e validações pendentes
- Git status/snapshot de alguns repositórios excedeu o tempo limite; a árvore local não foi considerada limpa nem validada.
- Não foram executados build, testes, QA de navegador nem testes integrados nesta inspeção.
- A documentação e a implementação local do Finance parecem divergir de stack; resolver isso antes de decidir qual backend será a base canônica.
- Confirmar estado da clonagem isolada do FitHub e sua licença antes de qualquer reutilização de código.
- Inventário de arquivos aqui é seletivo, não uma análise linha a linha de todos os componentes.

## Próxima sequência técnica
1. Confirmar clonagem FitHub e registrar a licença/ausência de licença.
2. Capturar git status e hashes de cada projeto sem inferir sucesso quando houver timeout.
3. Extrair contratos de API, modelos de dados, rotas de UI e scripts de teste de Finance, Fitness, Gestão e Kovi AI.
4. Criar uma matriz completa de entidades/endpoints/telas duplicados e escolher o dono canônico de cada domínio.
5. Definir arquitetura alvo, tenancy, autenticação e contratos compartilhados.
6. Implementar em branch isolada, módulo por módulo, com testes e QA local antes de promover mudanças.
