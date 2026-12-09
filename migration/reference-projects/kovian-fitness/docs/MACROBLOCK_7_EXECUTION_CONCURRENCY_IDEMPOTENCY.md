# Macrobloco 7 — Execução, Idempotência e Concorrência

## Objetivo

Fechar o fluxo Student → Assignment → Player → Execution Session contra execução fora da prescrição e concorrência entre requisições.

## Implementado

### Validação da sessão
Ao iniciar uma execução, o backend agora valida:
- assignment pertence ao cliente autenticado;
- assignment não está COMPLETED/CANCELLED;
- assignment não começa no futuro;
- `weekNumber` respeita `durationWeeks`;
- `sessionNumber` respeita `sessionsPerWeek`.

### Idempotência de execução aberta
O assignment já é carregado com lock pessimista no início da operação.
Isso serializa tentativas concorrentes do mesmo cliente/assignment antes da consulta de sessões abertas.

Se já existir ACTIVE/PAUSED para o mesmo assignment/week/session, a operação retorna a sessão aberta existente.

### Defesa no banco
Foi criada a migration V161:
`uq_wes_open_assignment_week_session`

Ela garante que o PostgreSQL nunca aceite duas execuções ACTIVE/PAUSED para a mesma combinação:
- assignment;
- semana;
- sessão.

A constraint é parcial e não bloqueia históricos COMPLETED/ABANDONED.

### Continuidade do fluxo
As mutações de execução continuam usando `findByIdForUpdate`, garantindo serialização de pause/resume/heartbeat/complete/abandon.

A conclusão continua recalculando a aderência do assignment com slots week/session distintos, evitando inflação por replay.

## Critério arquitetural

Não foi criado um segundo mecanismo de execução, histórico ou idempotência. A execução continua sendo representada exclusivamente por `WorkoutExecutionSession`.

## Validação

Código e migration aplicados no GitHub. Não há CI registrado nesta sessão; portanto não é declarado build/teste verde.
