# Implementação Team RK — 2026-09-17

## Fluxo funcional alvo

`Plano comercial → Matrícula → Turma → Sessão → Reserva → Presença → Reposição → Financeiro → Aluno 360°`

## Estado atual verificado

- Login administrativo integrado ao backend.
- API de sessões suporta consulta, reserva, presença e lista de espera.
- Gestão operacional possui planos comerciais, turmas e matrículas.
- Cadastro público de treinador permanece oculto.
- Frontend possui controle de rotas por papel.
- Aluno 360° está integrado ao backend com matrícula, financeiro, contratos, treinos, nutrição, avaliações, objetivos, visitas e turmas.
- Calendário `.ics` autenticado usa as sessões reais como fonte de verdade.
- PWA/mobile base implementado.
- OAuth Google Calendar e Outlook preparado com estado assinado, tokens cifrados e sincronização idempotente.
- IA interna disponível somente para `TRAINER`/`ADMIN`.
- Insight e rascunho de comunicação usam contexto operacional do aluno e não enviam mensagens automaticamente.
- Contexto da IA inclui frequência, faltas, sessões concluídas, sessões futuras e próxima sessão.
- Métricas de geração e latência não registram prompt, segredo ou conteúdo do aluno.
- Aluno 360° apresenta ações assistidas calculadas pelo backend.
- Endpoint de execução assistida existe, mas permanece deliberadamente sem efeitos externos ou alterações irreversíveis até cada ação ganhar contrato transacional do domínio.
- Execução exige `TRAINER`/`ADMIN`; treinador precisa ter vínculo operacional com o aluno.
- Ações desconhecidas são rejeitadas.
- Prescrição 2.0 suporta carga, RPE, RIR, tempo, descanso, duração, técnicas avançadas e observações.
- Estrutura profissional opcional de programa suporta `Mesociclo → Semana → Sessão` através de `WorkoutPlanNode`.
- Exercícios podem ser vinculados a uma sessão estrutural sem quebrar os planos legados baseados em `dayNumber`.
- API e tipos frontend da estrutura profissional foram adicionados.
- Segurança da estrutura exige propriedade do plano e valida hierarquia, ciclos, plano de origem e ordem dos irmãos.
- Prescrição planejada agora possui estratégias de progressão: carga, repetições, dupla progressão, percentual de carga e autorregulação por RPE.
- Faixa de repetições mínima/máxima e valor de progressão foram adicionados ao domínio e à API.
- Builder profissional está disponível para treinadores e administradores em `/programas/builder`.

## Blocos implementados após o snapshot

- Biblioteca pessoal de exercícios integrada ao modal de prescrição.
- Navegação do treinador inclui a biblioteca pessoal.
- Histórico de desempenho detalhado por exercício exposto no detalhe do treino.
- Execução por série já registra repetições, carga, duração, RPE, RIR e observações.
- Feedback pós-treino é solicitado após o registro de uma execução.
- Aluno 360° possui painéis operacionais para avaliações físicas, feedback e treinos extras, com criação de avaliação e treino extra.
- Criação/edição de exercícios próprios permanece isolada por `createdBy`.
- Cache paginado de listas foi registrado no cache manager de produção para os serviços que usam `@Cacheable("lists")`.
- Criação de plano comercial passou a registrar `createdBy` e o plano pode ser editado posteriormente pelo proprietário/ADMIN.
- Cadastro administrativo de aluno retorna credencial temporária para entrega manual por WhatsApp; o envio por WhatsApp abre mensagem pré-preenchida e exige confirmação do usuário.
- Serviço de e-mail deixou de definir um remetente inválido quando a variável SMTP não está configurada.

## Próximo bloco de produção

1. Integrar o builder de estrutura diretamente ao editor de exercícios.
2. Implementar templates, duplicação e reutilização de programas.
3. Evoluir a biblioteca de exercícios com equipamentos, padrões de movimento e filtros profissionais.
4. Implementar o motor de progressão baseado no histórico real.
5. Evoluir execução para histórico detalhado por série.
6. Implementar fila e versionamento de programas por aluno.
7. Conectar o Treinador Ruan IA ao histórico e à prescrição com revisão/aprovação humana.
8. Adicionar testes HTTP de integração para IA, Aluno 360° e prescrição.
9. Auditar autorização do Aluno 360° em todos os pontos de entrada.
10. Executar build/testes reais no ambiente disponível e corrigir falhas antes de considerar a etapa concluída.

## Configuração de IA

A IA permanece desligada por padrão. Para ativar no ambiente:
- `AI_ENABLED=true`
- `OPENAI_API_KEY`
- `OPENAI_MODEL`
- `OPENAI_BASE_URL`

Nenhuma chave deve ser commitada.


### 2026-09-20 continuous implementation checkpoint — distributed KOVI replay protection
- KOVI domain identity nonce reservation now uses Redis SETNX semantics when the production Redis bean is available, preventing the previous process-local-only replay boundary in multi-instance deployments.
- Student 360 and Action Catalog federation controllers now bind the verifier to the shared Redis nonce store.
- Local fallback remains available for direct/unit construction; production federation should continue to run with Redis enabled.
- Full CI/build success remains unverified until an observed successful workflow run exists.


## Checkpoint 2026-09-20

- Federation identity verification now bounds nonce/signature sizes and hashes nonce keys before Redis persistence.
- Added operational indexes for AI action/review/audit workflows and database guards for non-empty action payloads and client/review identifiers.
- Existing Redis replay protection and signature-first validation remain active.
- Full CI/build evidence is still a release gate and is not marked green without an observed workflow result.


## 2026-09-20 CI hardening checkpoint
- Backend, frontend and quality-gate workflows now declare read-only repository permissions and bounded job execution timeouts.
- Existing concurrency controls remain active to avoid duplicate work on the same ref/PR.
- Deployment remains a separate operational step and is not treated as evidence of production readiness.
