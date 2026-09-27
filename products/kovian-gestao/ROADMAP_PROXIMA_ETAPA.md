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
- [ ] Trocar referências digitadas por seletores com IDs estáveis de turma e aluno em todos os formulários.
- [ ] Validar capacidade, conflito de horários, recorrência e vigência de matrícula no backend.
- [ ] Implementar presença por aluno/aula com histórico imutável e fluxo de reposição.
- [ ] Adicionar paginação antes de depender de contagens ou validações de capacidade em bases com mais de 100 registros.
- [ ] Criar integração autenticada com KOVIAN Fitness; não compartilhar banco diretamente.
