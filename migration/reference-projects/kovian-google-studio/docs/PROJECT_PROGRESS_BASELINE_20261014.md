# Relatório de baseline de progresso — KOVIAN

**Data:** 14/10/2026  
**Baseline:** v1.2  
**Repositório:** `D:\\GitHub\\kovian`  
**Status de release:** **BLOQUEADO PARA PRODUÇÃO**. O percentual de escopo não substitui os portões de release.

## Resultado oficial desta medição

**56,18%** de progresso ponderado (soma não arredondada: 56,175%), calculado sobre **100%** de pesos distribuídos em **42 entregáveis**. Para comunicação executiva, apresentar como **56,2%**. Esta versão atualiza a baseline após repetir e aprovar o E2E autenticado OIDC; não é possível comparar diretamente com os 55% e 48% informais anteriores.

## Evidências executadas nesta rodada

- Build web de produção: **aprovado**, TypeScript/Vite, 1.585 módulos transformados.
- Contratos Node: **91/91 aprovados**, 0 falhas, 0 ignorados.
- API Maven: **136/136 testes aprovados**, 0 falhas/erros/ignorados.
- PostgreSQL 16 descartável: migrações Flyway **V1–V22** aplicadas de schema vazio; **33 testes de integração aprovados**.
- Browser smoke: **aprovado** para rota pública de reserva, configuração fail-closed, overflow desktop/mobile e erros de runtime.
- Testes Python: **3/3 aprovados**.
- Validador de contratos da plataforma: aprovado; 2 produtos canônicos, 5 contratos e 28 módulos registrados.
- Auditoria de dependências de produção: **0 vulnerabilidades** reportadas.
- `git diff --check`: aprovado, com aviso de conversão de final de linha em `docs/DR_RUNBOOK.md`.

O E2E autenticado OIDC completo foi **repetido e aprovado nesta rodada**: login, listagem de workspace autorizado, negação cross-tenant (403), criação self-service via API e UI, seleção do workspace, replay idempotente e conflito 409 para entrada alterada. A infraestrutura OIDC usada foi descartável e foi removida ao final. Não houve teste de carga abrangente, sandbox real de pagamento, integração bancária, deploy de produção ou restore atualizado para V22 nesta rodada.

## Resultado por domínio

| Domínio | Peso | Contribuição | Progresso interno | Esforço restante proxy |
|---|---:|---:|---:|---:|
| Plataforma base | 12% | 9.60 p.p. | 80.00% | 10.60 h |
| Agenda/CRM | 16% | 9.00 p.p. | 56.25% | 52.00 h |
| Financeiro do cliente | 12% | 4.75 p.p. | 39.58% | 58.00 h |
| SaaS billing | 12% | 7.00 p.p. | 58.33% | 44.00 h |
| Identidade/onboarding | 10% | 6.95 p.p. | 69.50% | 29.00 h |
| Kovi AI | 10% | 4.50 p.p. | 45.00% | 55.00 h |
| UI/white-label | 8% | 3.75 p.p. | 46.88% | 48.00 h |
| Integrações | 6% | 2.50 p.p. | 41.67% | 74.00 h |
| Qualidade/QA | 8% | 5.75 p.p. | 71.88% | 39.60 h |
| Operação | 6% | 2.38 p.p. | 39.58% | 65.00 h |

## Prazo e capacidade

- Esforço total estimado do escopo: **932 h**.
- Esforço restante proxy: **475.20 h**.
- Com contingência de 20%: **570.24 h**.
- Capacidade informada pelo usuário: **12 horas por dia de disponibilidade**. Não considerar toda essa disponibilidade como produção técnica líquida; usar inicialmente **42 horas produtivas por semana** e recalibrar pelo ritmo observado.
- Cenário conservador: 30 horas produtivas por semana → **19,01 semanas**, previsão indicativa em **25/02/2027**.
- Cenário provável: 42 horas produtivas por semana → **13,58 semanas**, previsão indicativa em **18/01/2027**.
- Cenário intensivo: 54 horas produtivas por semana → **10,56 semanas**, previsão indicativa em **28/12/2026**.
- Datas calculadas a partir de 15/10/2026, com 570,24 horas restantes incluindo contingência.

Esses cenários não são promessa contratual. Dependências externas (credenciais, e-mail, DNS/TLS, provedor de pagamento) e o esforço de correção podem deslocar a previsão. Recalcular a partir da data corrente e da capacidade produtiva real ao retomar o trabalho.

## Próximas ações priorizadas

1. **P0:** confirmar escopo da primeira versão: piloto controlado ou SaaS comercial pronto para produção.
2. **P0:** informar capacidade produtiva real da equipe por semana e responsáveis disponíveis.
3. **P1:** concluir agenda universal e integrações de notificação.
4. **P1:** executar ciclo completo de pagamento no sandbox e implementar reconciliação/estornos.
5. **P1:** fechar quotas/ferramentas do Kovi AI e teste de segurança adversarial.
6. **P1:** executar backup/restore no schema V22, testes de carga, staging e plano de rollback.

## Decisão de release

**BLOQUEADO.** Permanecem gates não aprovados: pagamentos e conciliação reais, e-mail/notificações, ferramentas/quotas completas de IA, testes de carga/segurança, recuperação atualizada, configuração de produção e aceite formal.
