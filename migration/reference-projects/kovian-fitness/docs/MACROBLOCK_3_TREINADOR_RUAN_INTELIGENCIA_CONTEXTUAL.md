# Macrobloco 3 — Inteligência do Treinador Ruan / Contexto 360

## Objetivo

Fechar o ciclo de inteligência assistida usando o contexto real do aluno como entrada única para recomendações.

Fluxo:

**Student 360 → contexto operacional → sinais determinísticos → evidências → IA → recomendação → revisão humana → publicação/ação governada**

## Auditoria

A base já possuía:

- Student Context;
- Student 360;
- performance;
- aderência;
- evolução;
- feedback;
- avaliações;
- nutrição;
- metas;
- alertas;
- Knowledge Retrieval;
- AI Recommendation;
- AI Review;
- AI Program Publication;
- Action Registry;
- Copilot.

O macrobloco não cria uma segunda central de IA.

## Fechamento implementado

### Contexto unificado

StudentContextService passou a concentrar também:

- check-ins recentes;
- atribuições ativas;
- histórico real de WorkoutExecutionSession;
- sessões concluídas;
- volume;
- séries;
- RPE médio;
- feedback da execução;
- histórico já existente de treino;
- avaliações;
- medidas;
- nutrição;
- metas;
- sinais de segurança;
- alertas operacionais.

O histórico de execução usa a mesma fonte de verdade do Workout Player e Student 360.

### IA contextualizada

AIRecommendationService deixou de reconstruir uma segunda versão parcial do contexto.

A recomendação agora consome diretamente o StudentContextService.

A IA recebe instruções para:

- priorizar dados reais de execução;
- considerar aderência e feedback;
- cruzar avaliação, check-ins, nutrição, metas e alertas;
- usar evidências recuperadas pelo Knowledge Engine;
- declarar insuficiência de dados;
- não diagnosticar;
- não prescrever tratamento;
- não inventar dados;
- não alterar registros automaticamente.

### Sinais determinísticos

Antes da geração também são avaliados sinais operacionais:

- atribuição ativa sem execução recente;
- feedback baixo;
- RPE médio elevado;
- energia/sono baixos no check-in;
- alertas de retenção;
- revisão geral quando nenhum sinal prioritário existe.

Esses sinais são auxiliares e continuam exigindo revisão humana.

### Evidências

O fluxo continua usando KnowledgeRetrievalService para recuperar evidências relevantes.

A recomendação guarda o contexto de evidências na revisão, permitindo auditoria posterior.

### Governança

A IA continua sem autorização para publicar diretamente.

Fluxo:

1. gerar;
2. registrar recomendação;
3. status PENDING;
4. treinador revisa;
5. APPROVED/REJECTED/CHANGES_REQUESTED;
6. somente recomendações aprovadas podem seguir para publicação;
7. publicação permanece separada da aprovação;
8. Action Registry permanece separado para ações operacionais.

## Frontend

O Student 360 já concentra:

- contexto estruturado;
- sinais;
- geração de recomendação;
- revisão;
- evidências;
- publicação governada;
- Action Registry;
- auditoria;
- Copilot.

O painel de recomendações agora permite gerar uma nova recomendação diretamente e apresenta os sinais determinísticos atuais.

## Fonte de verdade

Nenhum novo histórico de treino, execução, aluno, prescrição ou IA foi criado.

Fontes reutilizadas:

- Student 360;
- WorkoutExecutionSession;
- WorkoutLog;
- WorkoutFeedback;
- FitnessAssessment;
- BodyMeasurement;
- MealPlan;
- Goals;
- Knowledge Engine;
- AI Recommendation Review;
- AI Action Registry.

## Critério de fechamento

A inteligência do Team RK agora parte do estado real do aluno e termina em uma decisão profissional governada.

**IA sugere. Evidência contextualiza. O treinador decide. O sistema audita.**

## Limitação de validação

Não declarar build/runtime verde sem execução real. O repositório não apresentou workflow CI executado para estes commits.
