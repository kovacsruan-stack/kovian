# Block 53 — Treinador Ruan IA 2.0

Data: 2026-09-20

## Objetivo

Completar o fluxo operacional da IA de prescrição sem criar uma segunda fonte de verdade:

contexto autorizado → geração → evidências → revisão humana → aprovação → publicação como plano inativo → conferência final

A IA continua sendo copiloto. Ela não ativa, atribui ou altera silenciosamente a prescrição de um aluno.

## Entregas

### Publicação governada

- A publicação agora recebe o principal autenticado e revalida o acesso operacional ao aluno.
- ADMIN mantém acesso global.
- TRAINER só publica recomendações de alunos aos quais possui acesso operacional.
- A recomendação precisa ser do tipo AI_WORKOUT_PROGRAM.
- Somente recomendações APPROVED podem ser publicadas.
- Recomendações já publicadas não podem ser publicadas novamente.
- A leitura da recomendação usa FOR UPDATE, evitando duas publicações concorrentes do mesmo review.
- A atualização final exige publication_id IS NULL e status='APPROVED'.
- O programa continua sendo criado inativo para revisão final.

### Validação estrutural antes da publicação

A publicação valida:

- JSON como objeto;
- sessões obrigatórias;
- duração entre 1 e 52 semanas;
- 1 a 7 sessões por semana;
- quantidade de sessões compatível com sessionsPerWeek;
- exercícios com nome;
- séries dentro de faixa válida;
- repetições mínimas/máximas coerentes;
- descanso limitado;
- RPE entre 0 e 10;
- RIR entre 0 e 10.

Exercícios são resolvidos pela biblioteca existente. Não é criada uma biblioteca paralela para a IA.

### Auditoria da revisão

O review passa a expor também:

- publicationId;
- publishedBy;
- publishedDate.

Ao solicitar ajustes, uma observação passa a ser obrigatória.

A revisão continua sendo concorrente-safe: somente uma transição a partir de PENDING é aceita e uma recomendação já publicada não volta a ser alterada.

### Interface

A revisão de recomendações agora permite:

1. visualizar a recomendação;
2. visualizar as evidências utilizadas;
3. registrar observação;
4. aprovar;
5. solicitar ajustes;
6. rejeitar;
7. publicar separadamente uma recomendação de programa aprovada;
8. identificar quando o programa já foi transformado em rascunho.

A interface não utiliza mais uma única ação de “aprovar e publicar”. As decisões ficam separadas para manter a governança explícita.

## Correção de fluxo

A tela de IA contextual continua aceitando:

- aluno;
- objetivo;
- nível;
- frequência;
- duração;
- equipamentos;
- restrições;
- preferências.

Quando um aluno é informado, o backend usa somente o contexto autorizado já existente.

## Fonte de verdade

Nenhuma entidade nova de exercício, treino ou histórico foi criada.

- Exercise continua sendo a fonte de verdade da biblioteca.
- WorkoutPlan continua sendo a fonte de verdade do programa.
- WorkoutPlanNode mantém Programa → Mesociclo → Semana → Sessão.
- WorkoutPlanExercise mantém a prescrição.
- WorkoutLog/WorkoutLogSet permanecem como histórico de execução.
- ai_recommendation_reviews mantém a proposta e sua governança.
- A publicação transforma a proposta aprovada em um WorkoutPlan inativo.

## Segurança

O fluxo crítico mantém:

- autorização por Business Unit/relacionamento operacional;
- separação TRAINER/ADMIN;
- revisão humana;
- idempotência de publicação;
- proteção contra corrida concorrente;
- auditoria de quem aprovou e publicou;
- nenhuma ativação ou atribuição automática ao aluno.

## Validação operacional

Os commits foram gravados no GitHub.

O status combinado do GitHub Actions para o último commit não apresentou checks registrados. Portanto não declarar build, testes ou deploy como aprovados neste bloco.

A validação automática continua pendente até existir runner/pipeline executável.

## Próxima etapa

Após fechar a governança da IA, a próxima frente da Matriz Mestre é consolidar a integração com o Aluno 360° / Área do aluno 2.0, reutilizando os domínios já existentes para treino do dia, aderência, evolução, notificações, metas e resumo operacional.
