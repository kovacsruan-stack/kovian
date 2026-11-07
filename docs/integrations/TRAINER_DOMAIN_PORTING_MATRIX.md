# Matriz de portabilidade — Treinador Ruan IA → KOVIAN

**Estado:** planejamento de portabilidade; os itens abaixo não devem ser considerados migrados apenas por estarem mapeados.  
**Destino:** KOVIAN Fitness para domínio fitness; KOVI AI para raciocínio/orquestração; KOVIAN principal para identidade, workspace, UI e políticas; KOVIAN Finance para o domínio financeiro.  
**Origem:** `kovacsruan-stack/Treinador_Ruan_IA`, branch `feat/core-domain-foundation`.

## Auditoria cruzada dos produtos KOVIAN

A auditoria ampliada identificou quatro repositórios relevantes:
- `kovian`: shell SaaS, identidade/workspaces, CRM/agenda genéricos, API de integração e KOVI AI.
- `kovian-fitness`: aplicação de domínio fitness; seu README declara Fitness como fonte de verdade para alunos, treinadores, treinos, avaliações e dados operacionais fitness. Backend Java 21 / Spring Boot 4, PostgreSQL/Flyway e Redis. O projeto declara GitHub Actions indisponível e exige validação local.
- `kovian-finance`: aplicação financeira e inteligência; seu README/arquitetura declara também um domínio integrado de Gestão com alunos, modalidades, aulas e pagamentos. Backend Java 21 / Spring Boot 4, PostgreSQL/Flyway e Redis. O projeto também declara GitHub Actions indisponível e exige validação local.
- `Treinador_Ruan_IA`: domínio e orquestração especializada que está sendo incorporada.

**Conflito de ownership que precisa ser resolvido antes de sincronizar registros:** Fitness declara ownership de alunos e operações fitness; Finance declara ownership de alunos, modalidades, aulas e pagamentos no domínio Gestão. Não foi feita migração nem sincronização entre esses produtos nesta etapa. A regra segura é preservar IDs externos e dados atuais, definir uma identidade canônica de pessoa/cliente e separar claramente perfil fitness, matrícula/gestão, agendamento/aula e fatos de treino. Finance não deve duplicar avaliações/treinos; Fitness não deve se tornar ledger financeiro. A decisão final de ownership dos registros de aluno/cliente e das aulas precisa ser documentada com os contratos existentes antes de habilitar escritas cruzadas.

**Validação operacional:** não usar GitHub Actions para Fitness ou Finance; os dois repositórios declaram explicitamente que Actions não está disponível. As mudanças futuras nesses produtos exigem execução local dos comandos documentados em cada README e QA local. O CI do repositório `kovian` não valida automaticamente os outros dois repositórios.

## Ownership financeiro e evidência MFIT

- O manifesto atual do produto KOVIAN reserva `enterprise-finance` para finanças empresariais/tenant: ledger, recebíveis, pagamentos, estornos e conciliação.
- `kovian-finance` se descreve como produto de finanças pessoais; suas contas, transações, orçamentos e metas não devem virar o ledger empresarial do Studio RK.
- KOVIAN Fitness possui registros operacionais de membership/pagamentos. Esses registros não substituem o ledger empresarial; devem ser reconciliados por eventos explícitos.
- A arquitetura do repositório Finance também menciona Gestão com alunos, modalidades, aulas e pagamentos. Isso conflita parcialmente com o ownership atual declarado por KOVIAN e Fitness. Até existir um ADR/contrato de migração aprovado, tratar esse bloco de Gestão como referência/migração, não como autorização para duplicar ou sincronizar cadastros.
- O roadmap MFIT/TreinoAI de Fitness registra referências funcionais e funcionalidades nativas. O commit chamado "MFIT companion" adicionou endpoints/serviços internos para avaliações, treinos extras, feedback e páginas comerciais; não há evidência de que isso conecte ao MFIT MCP externo.
- Portanto, a integração MCP do MFIT continua descoberta e não conectada. Não confundir "funcionalidade equivalente ao MFIT" com sincronização real da conta MFIT.

## Regras de migração

1. Preservar invariantes, testes e comportamento de domínio; não copiar a aplicação como segundo backend.
2. Portar regras determinísticas para o backend Java, nunca para o navegador ou para o prompt do modelo.
3. Reutilizar identidade, tenant membership, auditoria, financeiro, notificações e KOVI AI do KOVIAN.
4. Cada módulo recebe tenant ID exclusivamente da sessão validada e consulta dados sempre com escopo de tenant.
5. MFIT permanece fonte oficial dos registros que administra; snapshots locais são projeções com proveniência, completude e frescor.
6. Cada porta externa terá contrato próprio, schemas validados e adaptador isolado.
7. Portar por fatias pequenas, com testes de equivalência antes de retirar qualquer código de origem.

## Matriz

| Origem Treinador Ruan IA | Destino KOVIAN | Estratégia | Estado |
|---|---|---|---|
| `domain/student.ts`, `student-profile.ts`, `provenance.ts` | `kovian-fitness/modules/user` + `fitness.get_student_context` | Reutilizar entidades e autorização Fitness; adicionar proveniência MFIT e projeções auditáveis sem replicar o cadastro | Portabilidade especificada; implementação deve ocorrer em Fitness, não no backend core KOVIAN |
| `domain/student-history.ts` | `kovian-fitness/modules/progress` + histórico operacional KOVIAN | Manter eventos de treino/avaliação no domínio Fitness; eventos genéricos de relacionamento no KOVIAN | Portabilidade especificada; persistência deve permanecer em Fitness |
| `domain/training.ts`, `training-plan.ts` | `kovian-fitness/modules/workout` | Reutilizar planos, sessões, execução, presença e autorização Fitness; integrar MFIT por adaptador e reconciliação | Regras mapeadas; manter planos e sessões existentes em Fitness, sem duplicação no core |
| `domain/evaluation.ts`, `remote-assessment.ts` | `kovian-fitness/modules/progress` | Reutilizar avaliações e medições existentes; preservar protocolo, unidade e comparabilidade | Regras mapeadas; implementar junto ao módulo de progresso existente em Fitness |
| `domain/training-load-analysis.ts` | Serviços de analytics do Fitness + especialista KOVI | Cálculos determinísticos no domínio Fitness; explicação e recomendação no KOVI AI | Regras mapeadas; implementar junto ao analytics Fitness e testar localmente |
| `domain/client-monitoring.ts`, `operational-intelligence.ts` | `fitness.get_student_context` + KOVI AI | Usar Student 360 bounded read-only; alertas operacionais ficam no KOVIAN com proveniência e cobertura explícitas | Mapeado; não portado |
| `domain/follow-up-task.ts`, casos de uso de tarefas | `operations.tasks` existente | Reutilizar tarefas do KOVIAN; portar regras faltantes e idempotência | Mapeado; integração pendente |
| `domain/finance.ts`, casos de uso financeiros | KOVIAN Finance + financeiro empresarial KOVIAN | Manter domínios financeiros separados por finalidade; consumir eventos versionados e conciliar explicitamente | Mapeado; sem duplicar ledger |
| `domain/whatsapp-authorization.ts` | `notifications.consent` | Reutilizar outbox/provedor KOVIAN quando disponível; persistir finalidade, template e opt-out | Mapeado; integração pendente |
| `application/approval/*` | `kovi.approvals` / ferramentas governadas | Unificar proposta, fingerprint, decisão, idempotência e reconciliação | Mapeado; integração pendente |
| `application/ai/*` | KOVI AI embutido no KOVIAN | Portar especialistas para o runtime KOVI AI existente; reutilizar `fitness.get_student_context` e ferramentas allowlisted, sem acesso direto ao banco | Mapeado; integração pendente |
| `knowledge-reference.ts` e casos de uso | `trainer.knowledge` / conhecimento KOVIAN | Referências versionadas e evidências recuperáveis | Mapeado; não portado |
| `application/ports/*` | Portas de aplicação Java | Adaptar interfaces para repositórios JDBC e gateways externos | Mapeado; não portado |

## Fontes de verdade

- **KOVIAN Fitness:** estudantes, treinadores, planos, sessões, avaliações, nutrição e operação fitness nativa.
- **MFIT:** registros criados e mantidos no MFIT; sincronização sempre com proveniência e reconciliação.
- **KOVIAN principal:** workspace, identidade, CRM genérico, agenda genérica, tarefas, aprovações, auditoria e políticas.
- **KOVIAN Finance:** domínio financeiro próprio; eventos externos são candidatos à conciliação, não substituições silenciosas.
- **KOVI AI:** raciocínio/orquestração; não é fonte de verdade nem autoridade de autorização.

## Progresso da portabilidade nesta branch\n\n- Portados para Java: `DataFact`, `StudentReference`, `ActivitySnapshot`, `ProfileCompleteness`, `StudentHistoryEvent`, `TrainingSession`, `EvaluationComparator` e `TrainingLoadAnalyzer`.\n- Testes unitários JUnit cobrem validação de referência, proveniência, ausência versus zero, completude, cronologia, prescrição, gates de segurança, comparabilidade de avaliações e agregação de carga semanal.\n- Ainda não existem migrations nem endpoints CRUD para esses modelos. Nenhum dado real foi copiado do MFIT.\n\n## Ordem de portabilidade recomendada

1. Aluno + proveniência + snapshots read-only.
2. Timeline e histórico operacional.
3. Leitura MFIT real, com schemas oficiais, paginação e reconciliação.
4. Tarefas e alertas integrados ao sistema de operações KOVIAN.
5. Treinos, sessões e avaliações.
6. Especialistas do KOVI AI conectados aos casos de uso.
7. Financeiro e comunicação apenas por módulos KOVIAN existentes.
8. Previews, aprovações e confirmações MFIT depois dos gates de segurança.

## Critério de conclusão por módulo

- Testes de equivalência de domínio e limites.
- Testes tenant-isolation e autorização.
- Persistência transacional e migrations reversíveis.
- Contratos versionados e schemas oficiais para integrações.
- Proveniência e completude exibidas na interface.
- Observabilidade, idempotência e reconciliação.
- Nenhuma escrita externa sem política de aprovação.
- Remoção de duplicidade somente após evidência de paridade funcional.

**Importante:** o repositório de origem permanece preservado até a paridade dos módulos ser demonstrada. Não arquivar nem apagar `Treinador_Ruan_IA` nesta fase.
