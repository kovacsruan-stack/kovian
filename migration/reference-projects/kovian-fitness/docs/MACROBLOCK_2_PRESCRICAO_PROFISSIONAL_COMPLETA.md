# Macrobloco 2 — Prescrição Profissional Completa

## Objetivo

Consolidar a prescrição como uma única fonte de verdade profissional para criação, estruturação, progressão, duplicação, templates, validação e publicação.

Fluxo fechado:

**Biblioteca → Programa → Mesociclo → Semana → Sessão → Exercício → Progressão → Validação → Publicação → Atribuição → Execução**

## O que já existia e foi auditado

O repositório já possuía:

- WorkoutPlan;
- WorkoutPlanNode para Mesociclo/Semana/Sessão;
- WorkoutPlanExercise;
- técnicas avançadas;
- faixas de repetição;
- carga/RPE/RIR;
- progressão planejada;
- regras de progressão por semana;
- duplicação de programas;
- templates;
- builder visual;
- reorder;
- prescrição efetiva;
- substituições por relacionamento;
- biblioteca profissional;
- proteção de imutabilidade durante execução.

Não foi criada uma segunda estrutura de prescrição.

## Fechamento implementado neste macrobloco

### Gate profissional de publicação

Antes de um programa ser publicado/ativado, o backend agora valida:

- nome;
- dificuldade;
- duração;
- sessões por semana;
- existência de mesociclo;
- existência de semanas;
- existência de sessões;
- hierarquia correta;
- números de semana válidos e únicos;
- números de sessão válidos e únicos;
- exercícios vinculados;
- séries;
- reps ou duração;
- faixas min/max;
- RPE 0–10;
- RIR não negativo;
- vínculo do exercício com a sessão correta;
- existência de exercícios em cada sessão.

Avisos não bloqueantes também são retornados para situações como exercícios legados sem vínculo estrutural.

A validação está disponível em:

`GET /api/v1/workout-plans/{id}/publication-validation`

A ativação do programa utiliza o mesmo gate no backend. Portanto, a validação não depende do frontend.

### Builder

O Builder profissional continua sendo o ponto operacional para:

- selecionar programa;
- criar/editar/duplicar/remover estrutura;
- reordenar mesociclos, semanas e sessões;
- selecionar sessão;
- adicionar/remover/reordenar exercícios;
- configurar progressão por semana;
- pré-visualizar;
- publicar.

O botão de publicação consulta o gate antes de publicar e o backend repete a validação.

### Progressão

A progressão permanece na fonte existente:

`WorkoutProgressionRule`

com:

- semana;
- carga;
- faixa de reps;
- RPE;
- RIR;
- valor de progressão;
- estratégia;
- observações.

Não foi criada outra tabela de progressão.

### Templates e duplicação

A duplicação preserva:

- estrutura;
- exercícios;
- prescrição profissional;
- técnicas;
- progressões;
- relações estruturais.

Templates continuam sendo WorkoutPlan com a flag de template, evitando um domínio paralelo.

## Segurança

As operações de prescrição continuam condicionadas à propriedade do programa e às políticas existentes de ADMIN/TRAINER.

A publicação é uma regra de backend e não pode ser contornada removendo a validação do frontend.

A imutabilidade durante execução continua protegida pela migration V158.

## Fonte de verdade

O macrobloco reutiliza:

- `WorkoutPlan`;
- `WorkoutPlanNode`;
- `WorkoutPlanExercise`;
- `WorkoutProgressionRule`;
- `Exercise`;
- `ExerciseRelationship`;
- `ClientWorkoutPlan`;
- `WorkoutExecutionSession`.

Nenhuma nova fonte paralela de prescrição foi criada.

## Validação

Foram adicionados/ajustados contratos para:

- publicação de programa completo;
- rejeição de programa estruturalmente incompleto;
- fixtures de serviço após a evolução dos contratos de execução.

Não há declaração de build/runtime verde sem execução real. Os workflows disponíveis no GitHub não retornaram runs para os commits desta sessão.

## Critério de fechamento

O treinador consegue estruturar um programa profissional, configurar exercícios e progressões, duplicar/templates, revisar a estrutura e somente publicar quando a prescrição atende ao contrato mínimo.

A mesma prescrição continua alimentando atribuição, execução e evolução.

## Próximo macrobloco

**Macrobloco 3 — Inteligência do Treinador Ruan**

Objetivo: transformar o histórico real do aluno + prescrição + execução + evolução em recomendações contextualizadas, explicáveis e governadas, mantendo IA como copiloto e aprovação humana antes de qualquer publicação.
