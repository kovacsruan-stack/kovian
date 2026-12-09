# Block 54 — Área do Aluno 2.0 / Unified Student Home

Data: 2026-09-20

## Objetivo

Fechar o contrato da experiência unificada do aluno que já estava sendo consumida pelo dashboard, sem criar uma segunda fonte de verdade.

## Problema encontrado

O frontend já chamava:

GET /api/v1/student-experience/home

porém o controller expunha somente:

GET /api/v1/student-experience/me
GET /api/v1/student-experience/clients/{clientId}

Isso deixava parte do novo dashboard dependente de um endpoint que não existia.

## Implementação

Foi criado o endpoint protegido:

GET /api/v1/student-experience/home

O endpoint é exclusivo para CLIENT e usa o próprio usuário autenticado para resolver o ClientProfile.

A resposta consolida:

- resumo do dia;
- check-in de hoje;
- treinos concluídos hoje;
- feedback enviado hoje;
- atribuições ativas;
- desempenho recente;
- gamificação;
- sequência;
- alertas abertos;
- ciclos em andamento.

## Segurança

- CLIENT acessa somente o próprio snapshot.
- A resolução do aluno ocorre pelo user autenticado.
- O endpoint administrativo/profissional continua separado em /clients/{clientId}.
- TRAINER/ADMIN não ganham acesso ao endpoint /home do aluno.
- Não foi criado nenhum identificador de cliente enviado pelo frontend para determinar o próprio usuário.

## Correção de consistência

O antigo método ensureGamification fazia uma escrita durante um GET marcado como read-only.

Isso foi removido.

Agora:

- GET não cria conta de gamificação;
- se a conta existir, seus dados são retornados;
- se ainda não existir, o endpoint retorna valores neutros em memória;
- a criação da conta permanece responsabilidade do domínio de gamificação.

Isso evita efeito colateral de leitura e mantém separação de responsabilidades.

## Métricas do dia

workouts_completed usa combinação de data e atribuição para evitar contar cada exercício do mesmo treino como um treino diferente.

feedback_submitted verifica feedback registrado no dia.

## Compatibilidade

O contrato normaliza a sequência para expor também current_streak quando a estrutura persistida utiliza current_streak_days, evitando que o frontend mostre zero por diferença de nomenclatura.

## Fonte de verdade

Nenhuma tabela nova foi criada.

O endpoint compõe dados dos domínios existentes:

Student/Client Profile → Workout Assignments → Workout Logs → Check-ins → Feedback → Goals/Alerts → Gamification.

## Resultado

O Dashboard do aluno passa a ter um contrato backend correspondente ao que já estava implementado no frontend.

O fluxo permanece:

autenticação → resolução do aluno → contexto operacional → dados existentes → experiência unificada.

## Validação

Os commits foram gravados no main.

Não há execução de CI/build disponível para declarar o Quality Gate aprovado neste momento.
