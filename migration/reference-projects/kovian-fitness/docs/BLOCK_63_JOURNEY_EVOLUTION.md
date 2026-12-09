# Bloco 63 — Jornada de Evolução Fechada

## Objetivo

Fechar o ciclo operacional do treino executado:

`Student Home → Workout Player → WorkoutExecutionSession → WorkoutLog/WorkoutLogSet → resumo → feedback → Student 360 → evolução`.

O bloco reutiliza as fontes de verdade já existentes e não cria uma segunda tabela de histórico de performance, aderência ou feedback.

## 63.1 — Aderência real da atribuição

A conclusão de uma `WorkoutExecutionSession` agora atualiza automaticamente o `completionPercentage` da `ClientWorkoutPlan`.

A atualização:
- usa o total estrutural do programa `durationWeeks × sessionsPerWeek`;
- considera somente execuções `COMPLETED`;
- conta cada par `weekNumber + sessionNumber` uma única vez, evitando inflar a conclusão quando uma sessão é refeita;
- não encerra prematuramente a atribuição, preservando o ciclo de vida já existente;
- continua compatível com o scheduler que finaliza atribuições no fim do período.

O frontend passa a receber `totalWorkouts` e `completedWorkouts` derivados da mesma porcentagem, corrigindo a progressão do Workout Player entre semana/sessão.

## 63.2 — Student 360 orientado à execução

`Student360AdherenceService` passou a preferir execuções concluídas para atribuições que já possuem histórico de execução.

Para compatibilidade:
- atribuições sem execução continuam usando os `WorkoutLog` legados;
- dentro de atribuições com execução, os logs antigos não são somados novamente;
- sessões são contadas por slot `semana + sessão`, enquanto a série de atividade/streak continua usando a data de conclusão.

Isso mantém o mesmo conceito de “treino realmente concluído” entre o Player, a atribuição e o Student 360.

## 63.3 — Tendência das execuções

`Student360PerformanceService` ganhou uma camada de tendência sobre as `WorkoutExecutionSession` concluídas.

Cada ponto contém:
- execução;
- atribuição;
- semana e sessão;
- data de conclusão;
- exercícios concluídos;
- séries;
- repetições;
- volume;
- RPE médio;
- feedback;
- aderência da sessão;
- variação percentual de volume contra a execução anterior.

O agrupamento das sessões existentes também passou a preferir o ID da execução quando disponível, evitando juntar duas execuções diferentes realizadas no mesmo dia.

A tendência continua reutilizando `WorkoutLog` e `WorkoutLogSet`.

## 63.4 — Resumo integrado à evolução

O objeto de evolução do Student 360 agora transporta a tendência das execuções dentro do snapshot de performance.

O painel profissional passou a mostrar:
- última execução concluída;
- aderência da sessão;
- volume, séries e repetições;
- RPE;
- feedback;
- sequência de sessões recentes;
- variação de volume.

O painel de evolução também exibe a mesma tendência, evitando que o treinador precise reconstruir a progressão manualmente a partir de telas separadas.

## 63.5 — Feedback vinculado à execução

A migration `V160` adiciona `execution_session_id` em `workout_feedbacks`.

Regras:
- uma execução concluída pode possuir no máximo um feedback detalhado;
- o feedback vinculado deve pertencer ao próprio aluno;
- a execução precisa estar `COMPLETED`;
- o plano é inferido automaticamente da atribuição quando o feedback usa diretamente a execução;
- a unicidade é garantida também no PostgreSQL;
- conflitos concorrentes de feedback são convertidos em erro de requisição.

O histórico de feedback continua no domínio existente de `WorkoutFeedback`, agora com vínculo explícito à execução.

## 63.6 — Player

Ao concluir o treino, o Workout Player:
1. conclui a execução;
2. persiste o feedback contra o `executionSessionId`;
3. recarrega o resumo;
4. mostra a sessão concluída e a progressão;
5. mantém o acesso direto à área de evolução.

O vínculo de execução é usado sem alterar a prescrição publicada.

## 63.7 — Contratos e testes

Foram atualizados/adicionados contratos para:
- V160;
- histórico Flyway V157–V160;
- feedback ligado à execução;
- resumo usando feedback vinculado;
- atualização da porcentagem da atribuição;
- prevenção de inflação por repetição do mesmo slot;
- Student 360 orientado a execuções;
- contratos de frontend para tendência de execução.

## Fonte de verdade

Não foram criadas novas estruturas paralelas para:
- performance;
- aderência;
- histórico de treino;
- feedback;
- progressão.

O fluxo utiliza:
- `WorkoutExecutionSession`;
- `WorkoutLog`;
- `WorkoutLogSet`;
- `ClientWorkoutPlan`;
- `WorkoutFeedback`;
- serviços existentes do Student 360.

## Validação

Os arquivos, contratos e migrations foram auditados diretamente no repositório. Nesta sessão não houve runner do GitHub Actions disponível e o ambiente de execução não conseguiu clonar o repositório por indisponibilidade de resolução de rede. Portanto build/testes não são declarados aprovados.

## Próximo bloco

**64 — Fechamento E2E e Observabilidade de Produção**

Foco previsto:
- testes E2E completos do ciclo aluno;
- métricas de execução, abandono e feedback;
- rastreabilidade de falhas;
- health/readiness dos fluxos críticos;
- release gate final sem duplicação de domínio.
