# Governança de entrega e medição de progresso — KOVIAN

**Versão:** 1.1  
**Data da linha de base inicial:** 14/10/2026  
**Repositório:** `D:\GitHub\kovian`  
**Status da linha de base:** progresso calculado na v1.1; cronograma e capacidade ainda provisórios até confirmação das horas produtivas semanais e das dependências externas.

## 1. Objetivo e regra de gestão

O KOVIAN será gerido como um projeto de software para entrega a cliente, não por estimativas informais. Toda atualização deverá mostrar:

1. Escopo e entregáveis definidos.
2. Peso previamente atribuído a cada entregável.
3. Situação sustentada por evidência.
4. Progresso calculado pela mesma fórmula.
5. Prazo-base, previsão atual e motivo de qualquer desvio.
6. Bloqueios, responsável e próxima ação.
7. Critérios de aceite e evidências de QA.
8. Decisão explícita de liberar, bloquear ou aceitar risco.

**Não é permitido** mudar pesos para melhorar o percentual, contar documentação como funcionalidade entregue, contar código sem validação como pronto, chamar build/teste local de prontidão de produção, ou publicar um percentual sem mostrar a base de cálculo.

## 2. Linha de base do escopo: pesos fixos

Os pesos abaixo representam a importância relativa dos domínios para o produto universal definido em `KOVIAN_UNIVERSAL_PLATFORM_SPEC.md`. A soma deve permanecer em 100% durante a linha de base. Alterações de escopo exigem registrar uma nova versão da linha de base; não se reescreve o histórico.

| ID | Domínio / pacote de entrega | Peso global |
|---|---|---:|
| P1 | Plataforma base, arquitetura, isolamento multi-tenant e modelo canônico | 12% |
| P2 | Agenda universal, disponibilidade, reservas, recursos, cancelamento e CRM | 16% |
| P3 | Financeiro do cliente, ledger, contas a receber/pagar e conciliação | 12% |
| P4 | SaaS comercial: planos, checkout, webhooks, cobrança, inadimplência e reconciliação | 12% |
| P5 | Identidade, OIDC, onboarding, equipes, convites e permissões | 10% |
| P6 | Kovi AI: contexto, ferramentas autorizadas, aprovações, auditoria e quotas | 10% |
| P7 | Interface unificada, responsividade, acessibilidade e white-label | 8% |
| P8 | Integrações e comunicações: e-mail, pagamentos e eventos externos | 6% |
| P9 | Qualidade: testes de integração/E2E, segurança, concorrência e desempenho | 8% |
| P10 | Operação: deploy, configuração, observabilidade, backup e restauração | 6% |
| | **Total** | **100%** |

Esses pesos são a baseline de planejamento inicial. A auditoria de cada domínio deve detalhar tarefas menores com pesos que somem exatamente ao peso do domínio. Os pesos de tarefas são definidos antes da execução e só mudam por controle formal de escopo.

## 3. Rubrica de conclusão por entregável

Cada tarefa recebe um fator de conclusão com evidência. Não se usa a sensação de que “está quase pronto”.

| Fator | Estado | Evidência mínima |
|---:|---|---|
| 0% | Não iniciado / sem evidência | Nenhuma entrega verificável |
| 25% | Estrutura inicial | Contrato, esquema ou esqueleto implementado; fluxo ainda incompleto |
| 50% | Caminho principal implementado | Fluxo principal funciona em desenvolvimento, mas falta validar erros, permissões ou integração |
| 75% | Integrado e testado | Testes relevantes passam; erros, autorização e regressões críticas cobertos; pendem critérios de aceite/ambiente-alvo |
| 90% | Pronto para aceite em staging | Todos os critérios técnicos do pacote passam em ambiente representativo; evidências registradas |
| 100% | Aceito | Critérios de aceite atendidos, documentação operacional atualizada e aceite do responsável/cliente registrado |

Regras adicionais:
- Uma tarefa não pode receber 100% apenas por existir código ou teste escrito. O teste precisa ter sido executado e aprovado.
- Se um teste obrigatório falhar, a tarefa afetada não pode ficar como 90%/100% sem registrar uma exceção aprovada.
- Itens de segurança, migração, cobrança, isolamento de tenant e recuperação de dados exigem evidência específica, não apenas teste unitário.
- “Não testado” é um estado visível e nunca equivale a “aprovado”.
- Correção de bug melhora a qualidade, mas não aumenta automaticamente o percentual global se não concluir um entregável ponderado.

## 4. Fórmula oficial

Para cada tarefa (i):

`Contribuição_i = Peso_i \times FatorDeConclusão_i`

O peso da tarefa é expresso como fração do projeto (por exemplo, 2% = 0,02) e o fator como fração (por exemplo, 75% = 0,75).

`Progresso global (%) = 100 × Σ(Peso_i × FatorDeConclusão_i)`

A soma dos pesos de todas as tarefas da baseline deve ser 1,00 (100%). O percentual por domínio é calculado pela mesma fórmula, dividido pelo peso total daquele domínio.

**Exemplo didático:** tarefa com peso global de 4% e fator de conclusão de 75% contribui com 3 pontos percentuais ao total do projeto. Se o pacote tem 10 tarefas com pesos diferentes, não se faz média simples das tarefas; usa-se a soma ponderada.

Toda publicação do progresso deve incluir:
- data e versão da baseline;
- percentual global calculado;
- percentual por domínio;
- entregáveis que mudaram de nível desde a medição anterior;
- links/caminhos de evidência e comandos executados;
- pendências e bloqueios;
- diferença em pontos percentuais explicada item por item.

Não se deve comparar percentuais históricos se foram produzidos por baselines diferentes. Se a baseline for corrigida, os relatórios anteriores ficam preservados e a nova série começa identificada como nova versão.

## 5. Como fixar e controlar prazos

O prazo-base só vira compromisso depois de:
1. Definir a versão de entrega (piloto, MVP comercial ou produção geral).
2. Confirmar critérios de aceite e itens fora de escopo.
3. Estimar tarefas em horas/dias úteis, incluindo desenvolvimento, revisão, testes, correção e documentação.
4. Registrar capacidade real por semana, feriados e outras obrigações.
5. Confirmar credenciais e dependências externas (OIDC, Mercado Pago, e-mail, domínio/DNS/TLS, ambiente de hospedagem).
6. Reservar contingência para integração e defeitos.
7. Aprovar a baseline e não alterar a data silenciosamente.

Estimativa de duração de um pacote:

`Duração-base = esforço estimado / capacidade efetiva diária + dependências + QA + contingência`

A capacidade efetiva não é igual às horas disponíveis no relógio: reuniões, estudo, manutenção e imprevistos precisam ser descontados. Para integração externa ainda não comprovada, a estimativa deve ter faixa e risco explícitos.

Controle semanal:
- **Prazo-base:** data aprovada e preservada.
- **Previsão atual:** data recalculada com o que sabemos hoje.
- **Desvio:** previsão atual menos prazo-base.
- **Causa:** escopo, estimativa, defeito, dependência externa ou capacidade.
- **Ação:** reduzir risco, reordenar trabalho, obter dependência ou negociar escopo/data.
- **Mudança formal:** registra impacto em escopo, custo e prazo; não apaga a data original.

Não prometer data contratual como “certa” enquanto os pré-requisitos externos e o escopo não estiverem confirmados. Depois de aprovada a baseline, qualquer mudança deve ser explícita e comunicada.

## 6. Cronograma inicial proposto

A data corrente da baseline é 14/10/2026. Como ainda faltam confirmar disponibilidade semanal, credenciais e alvo exato de entrega, as datas abaixo são **metas de planejamento**, não compromisso contratual já aprovado. Assumem início em 15/10/2026, trabalho em dias úteis e dependências externas fornecidas sem atraso. A primeira etapa confirma se essa hipótese é válida.

| Marco | Janela-alvo | Entrega verificável / gate |
|---|---|---|
| M0 — Planejamento e baseline | 15–16/10/2026 | Escopo da primeira versão, inventário de tarefas, pesos detalhados, capacidade semanal, dependências, critérios de aceite e registro dos riscos aprovados |
| M1 — Agenda/CRM candidata a piloto | 19–30/10/2026 | Fluxos de reserva e cancelamento, concorrência, permissões, notificações/estados pendentes testados; gaps e evidências registrados |
| M2 — Financeiro do cliente | 02–13/11/2026 | Ledger, correções, contas a receber/pagar e conciliação delimitados; integridade, idempotência e casos de erro testados |
| M3 — SaaS comercial e identidade | 16–27/11/2026 | OIDC/onboarding e planos/entitlements; sandbox do provedor de pagamento para aprovado, pendente, recusado, duplicado, estorno e divergência, se credenciais estiverem disponíveis |
| M4 — Kovi AI e integrações | 30/11–11/12/2026 | Ferramentas permitidas por papel/tenant, aprovação para ações sensíveis, trilha de auditoria e quotas/medição ou escopo explicitamente reduzido |
| M5 — Hardening e staging | 14–23/12/2026 | E2E, segurança, concorrência/carga proporcional ao uso esperado, observabilidade, backup/restore ensaiado e runbook de operação |
| M6 — Aceite de piloto controlado | 04–08/01/2027 | Demonstração baseada em critérios, defeitos bloqueadores zerados, aceite registrado e decisão formal de liberar ou adiar |

**Observação crítica:** esse cronograma é uma primeira hipótese, não prova que o volume cabe nas janelas. No M0, recalcular esforço com base no inventário real. Se a soma não couber na capacidade confirmada, publicar imediatamente uma baseline corrigida com a justificativa; não fingir que o prazo original continua realista. O aceite de piloto não significa que todos os módulos/verticais do produto universal estejam completos.

### Definição de pronto por marco
Um marco só fecha quando:
- todos os entregáveis obrigatórios do marco atendem ao nível de aceite;
- os testes foram executados, com resultado e ambiente registrados;
- nenhum defeito bloqueador conhecido permanece;
- riscos residuais têm responsável e decisão explícita;
- documentação e instruções de recuperação estão atualizadas;
- a decisão de aceite está registrada.

## 7. Portões de release (não negociáveis)

1. **Funcional:** fluxos de ponta a ponta implementados e aceitos.
2. **Dados:** migrações testadas de banco vazio e atualização; backup e restauração demonstrados.
3. **Segurança:** OIDC real, autorização por tenant/papel, validação de entrada, segredos e proteção contra abuso verificados.
4. **Cobrança:** sandbox aprovado; webhooks autenticados, idempotentes e tolerantes a eventos fora de ordem; conciliação e reembolsos tratados.
5. **Kovi AI:** nenhuma ação sensível sem autorização/confirmacão adequada; limites, auditoria e comportamento de falha testados.
6. **Qualidade:** build, testes unitários, integração, E2E e smoke de staging aprovados; testes de carga proporcionais ao risco.
7. **Operação:** logs/alertas, health checks, runbook, rollback/recuperação e responsáveis definidos.
8. **Aceite:** cliente/responsável aprova os critérios combinados e a versão identificada.

Se um portão não estiver aprovado, a situação deve ser “bloqueado para release”, mesmo que o percentual funcional seja alto.

## 8. Cadência de acompanhamento

- **A cada lote de desenvolvimento:** registrar arquivos/entregáveis alterados, testes executados, resultado, riscos e tarefas movidas de nível.
- **No fechamento diário de trabalho:** atualizar bloqueios e previsão de cada marco afetado.
- **Semanalmente:** revisar progresso ponderado, prazo-base vs. previsão, riscos, dependências e mudanças solicitadas.
- **Antes de cada entrega:** congelar o candidato, executar o checklist de aceite, gerar relatório de evidências e registrar decisão de release.

Formato obrigatório do relatório:
- **Progresso ponderado:** X% (baseline vN, data, evidências).
- **Prazo-base / previsão atual:** data / data.
- **Situação do marco:** no prazo, em risco, atrasado ou bloqueado.
- **Concluído nesta rodada:** entregáveis que mudaram de estado.
- **Falhas/pendências:** com severidade e responsável.
- **Próxima entrega:** resultado verificável e data.
- **Release:** aprovado ou bloqueado, com os gates pendentes.

## 9. Estado atual e próxima ação

A metodologia foi aplicada na baseline v1.1. O cadastro detalhado está em `docs/PROJECT_TASK_REGISTER.md`, com espelho calculável em `docs/PROJECT_TASK_REGISTER.csv`, e o relatório de evidências está em `docs/PROJECT_PROGRESS_BASELINE_20261014.md`.

O progresso ponderado inicial é **56,025%** (comunicação executiva: **56,0%**), calculado sobre 42 entregáveis e pesos que somam 100%. Os antigos 55% e 48% foram estimativas informais com critérios diferentes e não são comparáveis.

Próxima ação obrigatória: confirmar a versão de entrega pretendida, horas produtivas por semana, responsáveis e disponibilidade de credenciais externas. A previsão de calendário só vira compromisso após essa confirmação.

## 10. Registro de mudanças

| Versão | Data | Mudança |
|---|---|---|
| 1.0 | 14/10/2026 | Criada metodologia de pesos fixos, rubrica de evidência, fórmula oficial, gates de release e cronograma inicial proposto. |


## Aditivo de baseline v1.1 — medição inicial por evidência (14/10/2026)

Este aditivo substitui o estado “não calculado” e o cronograma ilustrativo da versão 1.0. O cadastro detalhado está em `docs/PROJECT_TASK_REGISTER.md`, com espelho CSV em `docs/PROJECT_TASK_REGISTER.csv`, e o relatório de evidências em `docs/PROJECT_PROGRESS_BASELINE_20261014.md`.

- **Primeira medição oficial:** 56,025% (comunicação executiva: **56,0%**), calculada sobre 42 entregáveis cujos pesos somam 100%. Não comparar diretamente com os percentuais informais anteriores de 55% e 48%.
- **Esforço total estimado:** 932 horas para o escopo registrado; esforço restante proxy de 478,8 horas; com contingência de 20%, 574,56 horas.
- **Cenário A:** 40 horas produtivas de equipe por semana resulta em aproximadamente 14,4 semanas restantes; partindo de 15/10/2026, a previsão indicativa é por volta de **23/01/2027**.
- **Cenário B:** 20 horas produtivas por semana resulta em aproximadamente 28,7 semanas restantes; previsão indicativa por volta de **04/05/2027**.
- Essas datas não são contratuais. Confirmar capacidade real, versão de entrega e credenciais/dependências antes de aprovar prazo. O cenário A assume 40 horas produtivas agregadas por semana, dependências externas disponíveis e nenhum aumento relevante de escopo.
- **Release permanece bloqueado** até aprovação dos gates documentados. Progresso funcional não é prontidão de produção.
- Validação desta medição: build web aprovado; Node 91/91; API 136/136; PostgreSQL 16 com Flyway V1–V22 e 33 testes de integração aprovados; browser smoke aprovado; Python 3/3; validador de contratos aprovado; npm audit sem vulnerabilidades de produção; git diff check aprovado com aviso de line ending.
