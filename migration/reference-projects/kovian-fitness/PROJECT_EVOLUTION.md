# Team RK — evolução técnica

> **Fonte de verdade:** [docs/PROJECT_EVOLUTION.md](docs/PROJECT_EVOLUTION.md)

Este arquivo é apenas um ponto de entrada compatível. O histórico operacional, auditorias, decisões arquiteturais e próximos blocos devem ser registrados exclusivamente em `docs/PROJECT_EVOLUTION.md`.


## Block 24 — Workout Experience — 2026-09-19

O Team RK recebeu a primeira experiência stateful completa de execução de treino pelo aluno.

### Backend
- Nova entidade `WorkoutExecutionSession`.
- Estados: ACTIVE, PAUSED, COMPLETED e ABANDONED.
- Migration `V134__workout_execution_player.sql`.
- Start idempotente para a mesma atribuição/semana/sessão enquanto houver execução aberta.
- Transições protegidas por lock pessimista.
- Pausa e retomada.
- Heartbeat com persistência periódica do tempo.
- Conclusão com duração e feedback.
- Abandono controlado.
- Isolamento por aluno e atribuição.
- API REST em `/api/v1/workout-execution-sessions`.
- Reutilização da prescrição efetiva já existente.
- Os registros operacionais continuam sendo gravados em `workout_logs`.

### Frontend
- Nova página `WorkoutPlayer.tsx`.
- Rota `/workouts/:id/player`.
- Entrada direta pelo card de treino ativo.
- Timer de execução.
- Pausa/retomada.
- Progresso por exercício.
- Prescrição efetiva visível.
- Vídeo quando disponível.
- Registro por série com reps, carga, RPE, RIR, duração e observações.
- Avanço exercício a exercício.
- Tela de finalização com percepção da sessão.
- Fluxo de retorno para treinos/evolução.

### Governança
A execução continua separada da prescrição: o Player registra performance real e não altera silenciosamente a prescrição planejada.

### Validação
Os arquivos foram gravados no GitHub. Os workflows atuais estão configurados para execução associada a pull requests; não houve execução CI observável para os commits deste bloco neste fluxo. Portanto, não declarar build/testes aprovados até a validação correspondente.


## Block 25 — Exercise Intelligence — 2026-09-19

A biblioteca de exercícios foi ampliada para funcionar como infraestrutura profissional reutilizável.

### Entregas
- Migration V135 para metadados e relacionamentos.
- Padrão de movimento, tipo, unilateralidade, contraindicações, coaching cues e metadata de IA.
- Relacionamentos SUBSTITUTE, VARIATION, PROGRESSION, REGRESSION e ALTERNATIVE.
- Compatibilidade e motivo da relação.
- APIs de consulta de relacionamentos e substituições.
- Criação/remoção protegida por permissão.
- UI da biblioteca do treinador com criação/edição de metadados.
- UI de substituições diretamente no exercício.
- Tipagem frontend e serviços integrados.

### Regra operacional
Substituições são relações explícitas entre exercícios. O sistema não troca silenciosamente a prescrição publicada.

### Validação
Código e documentação foram gravados no GitHub. A validação CI pós-commit não foi observada neste fluxo; portanto build/testes não são declarados como aprovados.

## Block 26 — Treinador Ruan IA de Prescrição — 2026-09-19

A IA de prescrição foi elevada de geração textual para um fluxo governado de proposta e publicação.

### Entregas
- Geração estruturada de programa em JSON.
- Contexto autorizado do aluno quando informado.
- Regras de segurança antes da geração.
- Recuperação de evidências da base de conhecimento.
- Prescrição com séries, faixa de reps, carga-alvo, RPE, RIR, descanso, estratégia de progressão e técnica.
- Registro automático da proposta em revisão humana para programas contextuais.
- Aprovação explícita pelo profissional.
- Publicação controlada como plano inativo para revisão final.
- Construção da hierarquia mesociclo → semana → sessão.
- Criação das prescrições vinculadas aos exercícios existentes.
- Migration V136 para rastrear publicação.

### Governança
A IA não ativa nem atribui automaticamente o programa ao aluno. A publicação cria um plano inativo e mantém a decisão operacional final com o profissional.

### Validação
Commits gravados no GitHub. Não houve execução CI observável para os commits deste bloco neste fluxo; build/testes não são declarados como aprovados.

## Block 27 — Comunicação Profissional — 2026-09-19

Evolução do domínio de comunicação para uma base operacional de mensagens diretas, suporte e equipe. Incluídos metadados de conversa, contador de não lidas, estado ativo, atribuição, tipos de mensagem, respostas e anexos por referência, além de persistência do último evento da conversa e integração existente com notificações. O controle de acesso treinador/aluno foi preservado.

Validação: alterações gravadas no GitHub. Não houve execução CI observável neste fluxo; build/testes não são declarados como aprovados.

## Block 27 — Comunicação Profissional — 2026-09-19

Implementada a evolução da comunicação para operação profissional: suporte, conversas de equipe, participantes, busca, edição, encerramento/reabertura, atribuição, leitura, notificações aos participantes e atualização periódica do frontend. Migration V138 adiciona participantes persistentes e índices. O acesso continua condicionado às políticas de relacionamento/participação.

## Block 27 — Comunicação Profissional — 2026-09-19

Implementado fluxo de comunicação de primeira classe: threads diretas, suporte e equipe; participantes; atribuição; encerramento/reabertura; busca e edição de mensagens; respostas/anexos; notificações de novas mensagens; central de comunicação atualizada; migration V138 para participantes e inbox.

### Governança
Acesso continua condicionado à relação operacional entre treinador e aluno para conversas diretas/suporte. Conversas de equipe usam participantes explícitos. Mensagens não alteram dados operacionais de treino/nutrição.

### Validação
Commits gravados no GitHub. Não houve execução CI observável neste fluxo; build/testes não são declarados como aprovados.

## Block 28 — Agenda, Sessões e Studio — 2026-09-19

Evolução concluída do domínio de agenda: remarcação segura de reservas do aluno com bloqueio pessimista dos dois horários, correção da validação de conflito para não considerar a própria sessão, endpoint de disponibilidade do treinador, confirmação de reserva por notificação e integração do frontend com disponibilidade. A base existente já cobre cancelamento, fila de espera, promoção automática, capacidade, recorrência de turmas, geração de sessões, check-in, presença e calendário ICS.

### Governança operacional
Remarcações validam capacidade, associação, horário futuro, status da sessão e contratação ativa. A aquisição de vaga continua protegida por lock transacional.

## Block 29 — Financeiro Transacional — 2026-09-19

Implementado o fluxo transacional online sobre a infraestrutura financeira existente: checkout Mercado Pago em BRL, idempotência, persistência de transação, webhook deduplicado e validado, reconciliação do pagamento com valor/moeda, ativação da contratação após pagamento aprovado e consulta do status do checkout. O fluxo manual de cobrança e liquidação do financeiro permanece integrado.

### Limitação explícita
O gateway conectado nesta etapa é Mercado Pago e o checkout online é BRL. Não foi criada uma falsa integração com outros gateways. Recorrência automática do provedor continua dependendo de uma integração específica de assinatura/billing do gateway.

## Block 29 — Financeiro Transacional — 2026-09-19

Concluído o ciclo transacional de pagamentos: checkout Mercado Pago em BRL, idempotência, webhook deduplicado, validação de valor/moeda, reconciliação manual, retry de checkout, refund via provedor, estado REFUNDED, tentativas e erro persistidos, autorização por cliente/treinador/admin e APIs frontend para o ciclo financeiro.


## Macroblock 18 — KOVI AI como camada central de inteligência

**Status: IMPLEMENTADO**

KOVIAN Fitness deixou de tratar provedores de modelos como cérebro de domínio. A geração passa pelo **KOVI AI**, que é a camada central de inteligência do ecossistema.

### Implementado

- contrato de gateway central do KOVI;
- cliente interno KOVI no Fitness;
- KOVI definido como provider primário da geração do Fitness;
- contexto de domínio enviado de forma estruturada e tratado como dado não confiável;
- contexto de domínio efêmero, sem persistência como mensagem de conversa;
- autenticação service-to-service por chave interna;
- seleção de modelo, fallback, observabilidade e governança permanecem no KOVI;
- chamadas generativas diretas do fluxo principal do Fitness deixam de selecionar OpenAI diretamente.

### Regra arquitetural oficial

```
KOVIAN Fitness / Finance / Business
            ↓
          KOVI AI
            ↓
     Provider Router
            ↓
 OpenAI / Gemini / Groq / Local / outros
```

O Fitness continua responsável pela inteligência determinística do domínio, como aderência, progressão, avaliações, segurança e contexto 360. O KOVI é responsável pela inteligência generativa e pela orquestração dos modelos.

### Segurança

O gateway interno não concede roles KOVI ao serviço chamador. Isso impede que uma chamada de domínio transforme a integração em um bypass do sistema de autorização e execute ferramentas KOVI automaticamente.
