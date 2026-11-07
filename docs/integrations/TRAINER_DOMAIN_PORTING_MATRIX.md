# Matriz de portabilidade — Treinador Ruan IA → KOVIAN

**Estado:** planejamento de portabilidade; os itens abaixo não devem ser considerados migrados apenas por estarem mapeados.  
**Destino:** API modular Java/Spring Boot do KOVIAN.  
**Origem:** `kovacsruan-stack/Treinador_Ruan_IA`, branch `feat/core-domain-foundation`.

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
| `domain/student.ts`, `student-profile.ts`, `provenance.ts` | `trainer.student` | Referências externas MFIT, snapshots e proveniência tipada | Mapeado; não portado |
| `domain/student-history.ts` | `trainer.history` | Eventos append-only, timeline e referências de origem | Mapeado; não portado |
| `domain/training.ts`, `training-plan.ts` | `trainer.training` | Plano, sessão planejada, execução e reconciliação de projeções MFIT | Mapeado; não portado |
| `domain/evaluation.ts`, `remote-assessment.ts` | `trainer.evaluation` | Avaliações e medições com protocolo, unidade e comparabilidade | Mapeado; não portado |
| `domain/training-load-analysis.ts` | `trainer.analytics` | Análise descritiva de carga com evidências e limites | Mapeado; não portado |
| `domain/client-monitoring.ts`, `operational-intelligence.ts` | `trainer.monitoring` | Alertas, cobertura, frescor e regras de acompanhamento | Mapeado; não portado |
| `domain/follow-up-task.ts`, casos de uso de tarefas | `operations.tasks` existente | Reutilizar tarefas do KOVIAN; portar regras faltantes e idempotência | Mapeado; integração pendente |
| `domain/finance.ts`, casos de uso financeiros | `finance` existente | Reutilizar livro-razão KOVIAN; preservar BRL em centavos e reconciliação explícita | Mapeado; sem duplicar ledger |
| `domain/whatsapp-authorization.ts` | `notifications.consent` | Reutilizar outbox/provedor KOVIAN quando disponível; persistir finalidade, template e opt-out | Mapeado; integração pendente |
| `application/approval/*` | `kovi.approvals` / ferramentas governadas | Unificar proposta, fingerprint, decisão, idempotência e reconciliação | Mapeado; integração pendente |
| `application/ai/*` | `kovi.ai` | Especialistas como módulos lógicos com ferramentas autorizadas pelo servidor | Mapeado; integração pendente |
| `knowledge-reference.ts` e casos de uso | `trainer.knowledge` / conhecimento KOVIAN | Referências versionadas e evidências recuperáveis | Mapeado; não portado |
| `application/ports/*` | Portas de aplicação Java | Adaptar interfaces para repositórios JDBC e gateways externos | Mapeado; não portado |

## Ordem de portabilidade recomendada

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
