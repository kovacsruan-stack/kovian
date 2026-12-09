# Prescrição 2.0 — Implementação Team RK

## Objetivo
Evoluir a prescrição existente do Team RK para suportar uma camada profissional inspirada nas capacidades funcionais mapeadas nas referências MFIT e TreinoAI, sem copiar código, textos ou identidade proprietária.

## Lote implementado

### Prescrição profissional
- `WorkoutPlanExercise` suporta carga alvo, RPE, RIR, tempo, descanso, duração, técnicas avançadas e observações.
- `TrainingTechnique` suporta DROP_SET, REST_PAUSE, CLUSTER, SUPERSET, TRI_SET, GIANT_SET, MYO_REPS, AMRAP, EMOM, CIRCUIT, TEMPO e ISOMETRIC.
- `NONE` mantém compatibilidade com prescrições existentes.
- Migration `V41__extend_workout_prescription_v2.sql` adiciona constraints e índice de ordenação.
- DTOs e frontend possuem validação dos campos profissionais.

### Estrutura profissional de programas
Foi adicionada uma estrutura opcional e retrocompatível:

```text
WorkoutPlan
└── Mesociclo
    └── Semana
        └── Sessão
            └── WorkoutPlanExercise
```

`WorkoutPlanNode` representa Mesociclo, Semana e Sessão. A hierarquia é validada no backend, possui isolamento por plano/treinador e não substitui a estrutura legada baseada em `dayNumber`.

Exercícios podem receber `structureNodeId` para ficarem vinculados diretamente à sessão prescrita.

### API de estrutura
- `POST /api/v1/workout-plans/{planId}/structure`
- `GET /api/v1/workout-plans/{planId}/structure`
- `GET /api/v1/workout-plans/{planId}/structure/{nodeId}`
- `PUT /api/v1/workout-plans/{planId}/structure/{nodeId}`
- `DELETE /api/v1/workout-plans/{planId}/structure/{nodeId}`

### Segurança
- Todas as operações da estrutura exigem `ADMIN` ou `TRAINER`.
- O treinador precisa ser proprietário do plano.
- Nós não podem ser ligados a outro plano.
- A hierarquia não permite tipos incompatíveis.
- Ciclos e alterações estruturais inválidas são rejeitados.
- Sessões não podem receber exercícios de outro plano.

## Compatibilidade
A evolução não substitui `WorkoutPlan`, `WorkoutPlanExercise` nem `ClientWorkoutPlan`. Planos antigos continuam utilizáveis sem criar estrutura nova.

## Próximos blocos
1. Builder visual Programa → Mesociclo → Semana → Sessão.
2. Templates e duplicação de programas.
3. Biblioteca profissional de exercícios.
4. Faixas de repetição e progressão planejada.
5. Histórico detalhado por série.
6. Fila e versionamento de programas por aluno.
7. Treinador Ruan IA conectado ao histórico e à prescrição, com aprovação humana.
8. Avaliação/Evolução 2.0 e Aluno 360°.
9. Automações operacionais.

## Validação pendente
- build Maven;
- build TypeScript/Vite;
- migration em banco de teste;
- smoke test de criação e edição;
- smoke test de isolamento entre treinadores;
- smoke test da hierarquia;
- conferência dos logs de deploy.

O perfil Flyway de produção não deve ser ativado somente por causa deste lote; o cutover do banco continua sendo uma etapa controlada e independente.
