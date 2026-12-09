# Cadastro de entregáveis e baseline de progresso — KOVIAN

**Baseline:** v1.1 · 14/10/2026 · Repositório `D:\\GitHub\\kovian`  
**Estado:** calculado por evidência disponível; prazo continua provisório até confirmar capacidade semanal e dependências externas.  
**Fonte de escopo:** `docs/KOVIAN_UNIVERSAL_PLATFORM_SPEC.md` e código/testes existentes.

## Regras do cadastro

- Os pesos somam 100 pontos percentuais e não mudam dentro desta baseline.
- Fator de conclusão permitido: 0, 25, 50, 75, 90 ou 100%, conforme a rubrica de `docs/PROJECT_DELIVERY_GOVERNANCE.md`.
- Contribuição = peso global × fator de conclusão. Não usar média simples.
- Estimativas de horas são estimativas de engenharia para planejar o trabalho, não horas já registradas. O esforço restante é uma aproximação linear `estimativa × (1 − fator)`; integração e riscos podem torná-lo maior.
- Evidência de teste antigo é identificada como tal; não equivale a validação de produção nem a aceite de cliente.
- Responsáveis previstos: Eng. backend, Eng. frontend, QA/segurança, DevOps/SRE e PO/cliente. Como a disponibilidade real não foi informada, nenhum prazo é contratual.

## Cadastro detalhado

| ID | Domínio | Entregável | Peso global | Fator comprovado | Contribuição | Esforço total estimado | Esforço restante proxy | Evidência / lacuna principal |
|---|---|---|---:|---:|---:|---:|---:|---|
| P1.1 | Plataforma base | Isolamento multi-tenant e autorização server-side | 4% | 90% | 3.60 p.p. | 16 h | 1.60 h | E2E OIDC previamente aprovado: login, workspace autorizado e cross-tenant 403; suite PostgreSQL. |
| P1.2 | Plataforma base | API base para entidades e fluxos principais | 4% | 75% | 3.00 p.p. | 20 h | 5.00 h | Controllers e serviços tenant-scoped; 33 testes PostgreSQL na validação atual; falta aceite integrado de produto. |
| P1.3 | Plataforma base | Auditoria, health/readiness e governança | 2% | 75% | 1.50 p.p. | 8 h | 2.00 h | TenantAuditController, health/readiness e testes; monitoramento operacional real ainda pendente. |
| P1.4 | Plataforma base | Contratos canônicos e registro de módulos | 2% | 75% | 1.50 p.p. | 8 h | 2.00 h | Validador executado: 2 produtos canônicos, 5 contratos, 28 módulos registrados. |
| P2.1 | Agenda/CRM | Agendamentos, sessões, recursos e atribuição | 4% | 75% | 3.00 p.p. | 24 h | 6.00 h | Controllers de booking/sessões/recursos; testes de integração PostgreSQL aprovados. |
| P2.2 | Agenda/CRM | Prevenção de conflito e concorrência | 3% | 75% | 2.25 p.p. | 20 h | 5.00 h | Bloqueios transacionais, buffers e integridade; teste de carga concorrente abrangente pendente. |
| P2.3 | Agenda/CRM | Reserva pública, holds, cancelamento e rate limit | 3% | 75% | 2.25 p.p. | 20 h | 5.00 h | Fluxo backend, expiração/cancelamento e regressões; QA de abuso em produção pendente. |
| P2.4 | Agenda/CRM | Expediente, exceções, slots, timezone/buffers e reagendamento completo | 3% | 25% | 0.75 p.p. | 24 h | 18.00 h | Horários, exceções, timezone e buffers existem; regras universais e reagendamento atômico ainda incompletos. |
| P2.5 | Agenda/CRM | Lista de espera comercial e notificações idempotentes | 3% | 25% | 0.75 p.p. | 24 h | 18.00 h | Lista de espera de sessões existe; waitlist comercial, outbox e entrega de notificações pendentes. |
| P3.1 | Financeiro do cliente | Ledger e lançamentos/reversões | 3% | 75% | 2.25 p.p. | 24 h | 6.00 h | Migrações V8/V10, journal e reversões; testes API/PostgreSQL aprovados. |
| P3.2 | Financeiro do cliente | Contas a receber/pagar e documentos | 3% | 50% | 1.50 p.p. | 24 h | 12.00 h | Migração V11 e endpoints de documentos/settlement; cobertura e aceite financeiro incompletos. |
| P3.3 | Financeiro do cliente | Relatórios financeiros, balancete e integridade | 2% | 50% | 1.00 p.p. | 16 h | 8.00 h | Relatórios e balancete tenant-scoped; reconciliação com fonte externa não comprovada. |
| P3.4 | Financeiro do cliente | Integrações bancárias, conciliação, taxas e estornos operacionais | 4% | 0% | 0.00 p.p. | 32 h | 32.00 h | Bloqueador explícito: nenhuma integração bancária/contábil ponta a ponta validada. |
| P4.1 | SaaS billing | Schema, planos, checkout e estados draft | 3% | 75% | 2.25 p.p. | 20 h | 5.00 h | Migrações V15/V18, controller e testes; planos pagos permanecem em rascunho até aprovação. |
| P4.2 | SaaS billing | Enforcement de entitlements e limites por plano | 3% | 75% | 2.25 p.p. | 20 h | 5.00 h | SaaS plan entitlement enforcement e testes de limites de assentos/unidades. |
| P4.3 | SaaS billing | Assinatura de webhook, segurança e URL de retorno | 2% | 75% | 1.50 p.p. | 16 h | 4.00 h | Testes HMAC vinculados a request/data IDs, timestamp e URL segura. |
| P4.4 | SaaS billing | Sandbox completo, eventos fora de ordem, estornos, inadimplência e reconciliação | 4% | 25% | 1.00 p.p. | 40 h | 30.00 h | Fundação e verificações locais existem; ciclo real do provedor não foi testado em sandbox. |
| P5.1 | Identidade/onboarding | OIDC e autorização por tenant | 3% | 90% | 2.70 p.p. | 20 h | 2.00 h | E2E OIDC anterior validou login, acesso autorizado e negação cross-tenant; produção ainda não configurada. |
| P5.2 | Identidade/onboarding | Provisionamento self-service de workspace e persistência | 2% | 75% | 1.50 p.p. | 16 h | 4.00 h | Criação de workspace, seleção, replay idempotente e conflito 409 cobertos em E2E anterior. |
| P5.3 | Identidade/onboarding | Convites, memberships e papéis limitados | 3% | 75% | 2.25 p.p. | 20 h | 5.00 h | Migração V17, convites expirados/limitados e testes; operação de convite em produção precisa ser validada. |
| P5.4 | Identidade/onboarding | Provisionamento de produção e e-mail transacional | 2% | 25% | 0.50 p.p. | 24 h | 18.00 h | Convite depende de entrega manual do token; provedor de e-mail e onboarding produtivo pendentes. |
| P6.1 | Kovi AI | Registro de execuções, aprovações e integridade | 3% | 75% | 2.25 p.p. | 20 h | 5.00 h | Migrações V14/V16, controlador e testes de integridade/aprovação. |
| P6.2 | Kovi AI | Contexto de leitura e ações seguras nos domínios | 2% | 50% | 1.00 p.p. | 16 h | 8.00 h | Base de ferramentas e controles existe; conjunto de ferramentas reais ainda limitado. |
| P6.3 | Kovi AI | Ferramentas reais, quotas/medição e orçamento | 3% | 25% | 0.75 p.p. | 32 h | 24.00 h | Medição de uso, quotas operacionais e cobertura funcional ampla ainda pendentes. |
| P6.4 | Kovi AI | Testes de prompt injection, isolamento cross-tenant e políticas | 2% | 25% | 0.50 p.p. | 24 h | 18.00 h | Há testes de autorização; campanha abrangente de red team ainda não foi comprovada. |
| P7.1 | UI/white-label | Shell de interface, navegação e componentes principais | 2% | 75% | 1.50 p.p. | 16 h | 4.00 h | Build de produção e browser smoke aprovados; aceite visual completo pendente. |
| P7.2 | UI/white-label | Interface conectada a APIs reais, sem estado demo como fonte principal | 3% | 25% | 0.75 p.p. | 32 h | 24.00 h | Há fluxos live e contratos; App.tsx ainda contém modo local/demo que exige validação de escopo e isolamento. |
| P7.3 | UI/white-label | Branding server-backed e domínio verificado | 2% | 50% | 1.00 p.p. | 24 h | 12.00 h | API de branding e logo existe; verificação de domínio/TLS e teste de takeover pendentes. |
| P7.4 | UI/white-label | Responsividade, acessibilidade e QA visual | 1% | 50% | 0.50 p.p. | 16 h | 8.00 h | Smoke desktop/mobile passou; auditoria de acessibilidade e QA visual manual não concluídos. |
| P8.1 | Integrações | Adaptador Mercado Pago, checkout e webhook | 2% | 50% | 1.00 p.p. | 24 h | 12.00 h | Configuração e endpoint existem; fluxo completo não foi confirmado no sandbox real. |
| P8.2 | Integrações | Verificação de webhook, idempotência e segurança | 2% | 75% | 1.50 p.p. | 24 h | 6.00 h | Validação de assinatura e testes de segurança passaram; replay/out-of-order real permanece pendente. |
| P8.3 | Integrações | E-mail transacional e notificações de agenda | 1% | 0% | 0.00 p.p. | 24 h | 24.00 h | Nenhum provedor de e-mail/notificação transacional configurado e validado. |
| P8.4 | Integrações | Calendários, SMS/WhatsApp e webhooks de saída | 1% | 0% | 0.00 p.p. | 32 h | 32.00 h | Adaptadores externos não entregues/validados para release. |
| P9.1 | Qualidade/QA | Testes unitários, controller e contratos | 2% | 90% | 1.80 p.p. | 16 h | 1.60 h | 91/91 testes Node, 136/136 testes Java na verificação atual; Python 3/3. |
| P9.2 | Qualidade/QA | Integração PostgreSQL e migrações do zero | 2% | 90% | 1.80 p.p. | 16 h | 1.60 h | PostgreSQL 16 descartável aplicou V1–V22; 33 testes de integração passaram. |
| P9.3 | Qualidade/QA | E2E autenticado OIDC no navegador | 1% | 75% | 0.75 p.p. | 24 h | 6.00 h | E2E OIDC anterior passou; nesta rodada foi repetido browser smoke, não o fluxo OIDC completo. |
| P9.4 | Qualidade/QA | Carga, segurança avançada, race/fuzz e performance | 2% | 25% | 0.50 p.p. | 40 h | 30.00 h | Hardening e regressões existem; testes de carga e segurança abrangentes pendentes. |
| P9.5 | Qualidade/QA | CI, smoke e gates de dependências | 1% | 75% | 0.75 p.p. | 16 h | 4.00 h | Workflows e validador local; audit npm atual sem vulnerabilidades de produção. |
| P10.1 | Operação | Docker, health checks e ambiente local repetível | 1.5% | 75% | 1.13 p.p. | 20 h | 5.00 h | Runner PostgreSQL descartável e checks de readiness; imagens/ambientes produtivos não aprovados. |
| P10.2 | Operação | CI/CD, logs, métricas e alertas | 1.5% | 50% | 0.75 p.p. | 24 h | 12.00 h | Workflows e artefatos Prometheus/Grafana locais; alertas produtivos não verificados. |
| P10.3 | Operação | Backup/restore ensaiado na versão atual | 1% | 50% | 0.50 p.p. | 16 h | 8.00 h | Há runbook e ensaio anterior até schema v14; restore completo atualizado para V22 precisa ser repetido. |
| P10.4 | Operação | Deploy real, DNS/TLS, segredos, rollback e operação | 2% | 0% | 0.00 p.p. | 40 h | 40.00 h | Nenhum deploy de produção, DNS/TLS real ou rollback produtivo foi executado. |

## Totais calculados

- Tarefas registradas: **42**.
- Soma dos pesos: **100%**.
- Progresso ponderado: **56,03%** (soma não arredondada: 56,025%; comunicação executiva: **56,0%**).
- Esforço de engenharia estimado para o escopo inteiro: **932 h**.
- Esforço restante aproximado pela rubrica: **478.80 h**.
- Contingência inicial sugerida: **20%**, equivalente a **95.76 h**.
- Esforço de planejamento restante com contingência: **574.56 h**.

## Progresso por domínio

| Domínio | Peso global | Contribuição ao total | Progresso interno | Esforço restante proxy |
|---|---:|---:|---:|---:|
| Plataforma base | 12% | 9.60 p.p. | 80.00% | 10.60 h |
| Agenda/CRM | 16% | 9.00 p.p. | 56.25% | 52.00 h |
| Financeiro do cliente | 12% | 4.75 p.p. | 39.58% | 58.00 h |
| SaaS billing | 12% | 7.00 p.p. | 58.33% | 44.00 h |
| Identidade/onboarding | 10% | 6.95 p.p. | 69.50% | 29.00 h |
| Kovi AI | 10% | 4.50 p.p. | 45.00% | 55.00 h |
| UI/white-label | 8% | 3.75 p.p. | 46.88% | 48.00 h |
| Integrações | 6% | 2.50 p.p. | 41.67% | 74.00 h |
| Qualidade/QA | 8% | 5.60 p.p. | 70.00% | 43.20 h |
| Operação | 6% | 2.38 p.p. | 39.58% | 65.00 h |

## Principais bloqueios de entrega

1. Integração financeira/bancária e conciliação real.
2. Sandbox Mercado Pago com ciclo de vida completo, eventos duplicados/fora de ordem, estornos e inadimplência.
3. E-mail transacional e notificações de agenda.
4. Fechamento do escopo de agenda universal, slots, reagendamento e waitlist comercial.
5. Quotas/medição de uso e ferramentas operacionais reais do Kovi AI, com testes de segurança.
6. QA de produção para interface, domínio personalizado, carga e segurança.
7. Backup/restore atualizado para schema V22, observabilidade e deploy real com rollback.

## Critérios para alterar um fator

O fator só muda quando houver nova evidência concreta. Exemplo: de 75% para 90% exige que todos os testes do pacote passem em ambiente representativo e que a evidência seja registrada; de 90% para 100% exige aceite formal. Corrigir um bug sem fechar critério não aumenta automaticamente a contribuição global.

## Histórico da baseline

| Versão | Data | Resultado | Observação |
|---|---|---:|---|
| v1.0 | 14/10/2026 | Não calculado | Pesos e cronograma iniciais, sem inventário detalhado. |
| v1.1 | 14/10/2026 | 56,03% | Primeira medição com 42 entregáveis, pesos somando 100%, evidências e esforço proxy. Os 55%/48% anteriores não são comparáveis. |
