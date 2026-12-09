# Team RK — Bloco 62 — Execução Profissional 2.0

## Objetivo

Fechar o ciclo de execução do treino usando as fontes operacionais existentes, sem criar outro histórico ou outro motor de aderência.

## Entregue

### Registro por execução
Cada exercício enviado pelo Workout Player pode carregar `executionSessionId`.

O `WorkoutLog` passa a apontar para a sessão real da execução.

### Integridade e duplicidade

A V159 criou:
- FK `workout_logs.execution_session_id → workout_execution_sessions.id`;
- índice por sessão;
- unicidade parcial por execução + prescrição.

A unicidade de `set_number` já pertence à V44 e foi reutilizada como fonte única de verdade.

Isso protege concorrência e retries também no banco.

### Resumo

Novo endpoint:

`GET /api/v1/workout-execution-sessions/{id}/summary`

Retorna:
- aderência da sessão;
- exercícios prescritos/concluídos;
- séries;
- repetições;
- volume;
- RPE médio;
- feedback;
- progresso de volume contra a execução concluída anterior.

### Recuperação

O `WorkoutExecutionRecoveryScheduler` encerra execuções obsoletas:
- ACTIVE sem heartbeat por 180 minutos;
- PAUSED sem heartbeat por 24 horas.

Os limites são configuráveis por ambiente.

### Frontend

O Workout Player:
- envia o ID da execução ao registrar cada exercício;
- consulta o resumo ao concluir;
- mostra aderência;
- mostra volume e variação;
- mostra RPE;
- mantém o link para evolução.

## Fonte de verdade

```
WorkoutPlan / Effective Prescription
        ↓
WorkoutExecutionSession
        ↓
WorkoutLog
        ↓
WorkoutLogSet
        ↓
Performance / Adherence / Student 360
```

Não foi criada nova tabela de histórico nem novo mecanismo paralelo de performance.

## Testes

Incluídos contratos para:
- V159/Flyway;
- duplicidade de logs;
- duplicidade de séries;
- autorização de execução;
- resumo pós-treino;
- progressão de volume.

## Limitação

Não houve execução real de Maven/Testcontainers ou CI verde nesta sessão. Portanto build e testes não são declarados aprovados.
