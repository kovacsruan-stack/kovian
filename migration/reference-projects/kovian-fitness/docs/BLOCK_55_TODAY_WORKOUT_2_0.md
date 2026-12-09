# Block 55 — Treino do Dia 2.0

Data: 2026-09-20

## Objetivo

Fechar o contrato unificado do treino que o aluno deve executar, reutilizando a prescrição efetiva já existente e mantendo o Workout Player como executor da sessão.

## Implementação

O endpoint existente:

GET /api/v1/student-experience/home

passa a expor também:

todayWorkout

O contrato resolve:

- atribuição ativa do aluno;
- plano ativo;
- semana estrutural atual;
- sessão estrutural atual;
- quantidade de exercícios;
- prescrição efetiva;
- progressão efetiva;
- descanso;
- carga alvo;
- RPE/RIR;
- observações;
- mídia já exposta pela prescrição efetiva;
- identificador da atribuição para abertura direta do Workout Player.

A semana e a sessão são derivadas do progresso da atribuição:

completedWorkouts → sessionsPerWeek → durationWeeks → week/session.

## Fonte de verdade

Nenhuma nova tabela de treino ou prescrição foi criada.

A resolução reutiliza:

ClientWorkoutPlanService
→ getMyActiveAssignments()
→ getAssignmentPrescription(assignmentId, week, session)

Isso garante que o treino apresentado ao aluno utilize a mesma prescrição efetiva consumida pelo Workout Player.

## Segurança

O endpoint /student-experience/home continua protegido para CLIENT.

A atribuição é resolvida pelo usuário autenticado através do domínio existente de atribuições.

Não é aceito clientId enviado pelo frontend para determinar o próprio treino.

## Continuidade com o Workout Player

O contrato retorna assignmentId e a UI pode abrir:

/workouts/{assignmentId}/player

O Workout Player continua responsável por:

- iniciar a execução;
- controlar pausa/retomada;
- registrar séries;
- registrar carga/RPE/RIR;
- aplicar substituições somente na execução;
- manter a prescrição publicada intacta;
- concluir ou abandonar a execução.

## Frontend

O serviço de dashboard foi atualizado para tipar:

- TodayWorkout;
- TodayWorkoutExercise;
- todayWorkout dentro de StudentExperienceHome.

A tela Workouts já utiliza a mesma API de prescrição efetiva e o Workout Player existente, evitando uma segunda implementação de execução.

## Resultado

A experiência passa a ter uma cadeia única:

Área do Aluno
→ Treino do Dia
→ atribuição ativa
→ semana/sessão
→ prescrição efetiva
→ Workout Player
→ execução
→ histórico.

## Observação

O bloco foi implementado sem criar um novo motor de prescrição.

Ainda não há Quality Gate de CI disponível para declarar build/testes aprovados.
