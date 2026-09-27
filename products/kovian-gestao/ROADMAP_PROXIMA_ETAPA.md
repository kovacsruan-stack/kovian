# KOVIAN Gestão — plano de evolução

## Objetivo
Evoluir o sistema sem perder os dados atuais, mantendo o trabalho versionado no GitHub e sem publicar no AppDeploy até autorização explícita do Ruan.

## Princípios
- Preservar registros existentes e compatibilidade com registros legados.
- Não incluir dados pessoais reais de alunos em commits, fixtures ou screenshots.
- Preferir recursos nativos e dependências gratuitas; não adicionar serviços pagos sem aprovação.
- Fazer alterações incrementais em branches e revisar diffs antes de integrar.
- Backups devem ser exportáveis, verificáveis e restauráveis; nunca sobrescrever a base real em testes.
- Lembretes externos só devem ser ativados após definir canal, consentimento, frequência e custo.

## Etapas e critérios de aceite

### Etapa 1 — Dashboard e indicadores (implementação inicial concluída; validação pendente)
- [x] Exibir indicadores de alunos ativos/inativos e projeção mensal existente.
- [x] Mostrar valor nominal de cobranças integrais em aberto e vencidas.
- [x] Mostrar valores recebidos no mês com base no valor recebido informado ou no valor integral de pagamentos marcados como pagos.
- [x] Adicionar campo opcional `receivedAmount` aos pagamentos e validar que não exceda o valor da cobrança.
- [x] Calcular saldo restante para pagamentos com valor recebido registrado.
- [ ] Validar métricas com dados de teste e comparar com registros da base existente.
- Compatibilidade: pagamentos antigos continuam válidos. Para registros antigos marcados como parciais sem `receivedAmount`, o sistema não inventa o valor já recebido nem estima o saldo restante.

### Etapa 2 — Financeiro completo
- [x] Iniciar modelo explícito com valor original, valor recebido e saldo restante.
- [ ] Evoluir para histórico de movimentações, descontos, juros/multa e conciliação.
- Manter compatibilidade/migração não destrutiva para pagamentos existentes.
- Adicionar filtros por competência, vencimento, status e aluno; conciliação e visão de caixa.
- Critério: totais reconciliáveis com a soma dos lançamentos e testes de migração/rollback.

### Etapa 3 — Agenda e presença
- Visão semanal/mensal, filtros por aluno/modalidade e registro de presença/falta/reposição.
- Evitar duplicar aulas recorrentes e preservar aulas históricas.
- Critério: criar, editar, cancelar e marcar presença sem alterar pagamentos ou registros de alunos.

### Etapa 4 — Experiência mobile
- Testar navegação, formulários, tabelas, ações e acessibilidade em telas pequenas.
- Manter zoom manual, foco visível, safe areas e estados de carregamento/erro.
- Considerar PWA somente depois de confirmar estratégia de cache segura para dados privados.

### Etapa 5 — Lembretes automáticos
- Começar com lembretes internos e/ou exportação de mensagens prontas.
- Integração externa opcional apenas após escolher canal e confirmar custos, consentimento e política de dados.
- Não enviar mensagens automaticamente sem configuração e autorização explícitas.

### Etapa 6 — Segurança e backups
- Auditar autorização em todas as rotas e validação de entrada no backend.
- Definir backup criptografado, retenção, exportação e procedimento de restauração.
- Testar restauração em ambiente isolado; não usar a base real como alvo de testes destrutivos.
- Nunca colocar credenciais, tokens ou dados reais no repositório.

### Etapa 7 — Crescimento do Studio
- Indicadores de ocupação por horário, retenção, frequência, receita recorrente e capacidade.
- Projeções configuráveis sem prometer resultados financeiros.
- Relatórios agregados por período, sem expor dados pessoais desnecessários.

## Estado desta branch
- Implementação inicial: indicadores financeiros adicionais no Dashboard.
- Ainda não há publicação online, migração de banco ou alteração dos dados existentes.
- Validação de build, TypeScript, fluxos e reconciliação com a base existente continua pendente.


### Etapa 3 — Agenda, turmas e presença (estrutura inicial no código)
- [x] Adicionar cadastro de turmas com modalidade, dias, horário, duração, capacidade e treinador.
- [x] Adicionar registros de matrícula com referência ao aluno e à turma, vigência, frequência e status.
- [x] Expandir o registro de aulas para comportar referência à turma, duração e presença.
- [x] Construir visualização semanal/mensal de calendário com navegação por datas (as ocorrências de aulas ainda precisam ser geradas/registradas).
- [x] Usar IDs estáveis nos vínculos de aluno/turma e seletor de aula para a chamada.
- [x] Validar capacidade de turma, conflitos de horário, matrícula duplicada e vigência básica no backend (limites de 100 registros ainda exigem paginação).
- [x] Gerar lista de chamada por aluno/aula com status pendente e opções de presença/falta/reposição.\n- [ ] Criar trilha imutável de alterações de presença e regras de crédito/reposição.
- [ ] Adicionar paginação antes de depender de contagens ou validações de capacidade em bases com mais de 100 registros.
- [ ] Criar integração autenticada com KOVIAN Fitness; não compartilhar banco diretamente.\n- [ ] Integrar recebimentos do Gestão ao Finance com chave idempotente e reconciliação.\n- [ ] Implementar lembretes/renovações e mensagens com autorização explícita.\n- [ ] Implementar métricas de frequência, retenção e cancelamento.


### Etapa 4 — Agenda operacional (implementação inicial)
- [x] Endpoint protegido para gerar até 31 dias de aulas recorrentes de turmas ativas.
- [x] Evitar duplicação por turma, data e horário; criar registros de chamada por matrícula ativa e período válido.
- [x] Bloquear geração quando as listas consultadas atingirem 100 registros, para não fingir deduplicação completa.
- [x] Validar conflitos de horário entre turmas, capacidade, matrícula duplicada e registros de chamada.
- [x] Adicionar painel de ocupação com matrículas ativas e vagas configuradas.
- [ ] Tornar as operações de capacidade e deduplicação transacionais; as verificações atuais não substituem restrições únicas no banco.
- [ ] Implementar paginação/consultas filtradas antes de ultrapassar os limites atuais.
- [ ] Executar build, typecheck e QA de integração em ambiente isolado.


### Etapa 5 — Alertas operacionais (in-app)
- [x] Exibir cobranças em aberto com vencimento até os próximos 7 dias, incluindo atrasos.
- [x] Exibir matrículas ativas com encerramento nos próximos 7 dias.
- [x] Manter alertas apenas informativos; não enviar mensagens nem alterar cobranças automaticamente.
- [ ] Integrar envio de notificações/WhatsApp somente após definir provedor, consentimento, templates e autorização.


### Contratos de integração
- [x] Documentar propriedade dos dados, IDs canônicos, idempotência e eventos conceituais Gestão → Finance.
- [x] Documentar fronteira de dados Gestão ↔ Fitness e KOVI AI.
- [ ] Confirmar endpoints e autenticação reais em cada produto.
- [ ] Implementar cliente de integração e outbox/retry no backend.
- [ ] Validar recebimentos parciais, estornos, reconciliação e autorização ponta a ponta.


### Etapa 6 — CRM inicial (código implementado; validação pendente)
- [x] Adicionar recurso protegido de leads ao Gestão usando a autorização administrativa já existente.
- [x] Adicionar cadastro de nome, telefone, e-mail, origem, interesse, etapa, próximo contato e observações.
- [x] Validar nome, formato básico de e-mail, telefone, etapa permitida e data de retorno.
- [x] Incluir busca, edição e exportação CSV pelo fluxo genérico já existente.
- [x] Adicionar cenário de QA para desktop e mobile.
- [ ] Confirmar disponibilidade/provisionamento da tabela `leads` no ambiente AppDeploy.
- [ ] Executar build, testes e QA funcional com dados sintéticos.
- [ ] Definir política de retenção, consentimento e exclusão de dados de leads antes de usar com contatos reais.
