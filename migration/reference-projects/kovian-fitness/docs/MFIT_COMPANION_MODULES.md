# Módulos profissionais Team RK

## Objetivo
Ampliar o Team RK com os cinco blocos identificados no benchmark da MFIT sem duplicar os domínios já existentes.

## 1. Avaliação e evolução
- Nova aggregate `FitnessAssessment`.
- Histórico paginado por aluno.
- Última avaliação.
- Anamnese livre.
- PAR-Q/clearance.
- Avaliação corporal: altura, peso, gordura e massa muscular.
- Resultados de flexibilidade, resistência e força.
- Observações posturais frontal/lateral/posterior.
- Teste e resultado neuromotor.
- Acesso protegido por aluno próprio, treinador com acesso operacional ou ADMIN.

Endpoints:
- `GET /api/v1/assessments/client/{clientId}`
- `GET /api/v1/assessments/client/{clientId}/latest`
- `POST /api/v1/assessments`

## 2. Treinos
O `WorkoutPlan` continua sendo a fonte única de prescrição. Este lote adiciona:
- `ExtraWorkout` para treinos temporários/específicos por aluno.
- janela de disponibilidade;
- status ACTIVE/EXPIRED/CANCELLED;
- vínculo com treinador e aluno;
- endpoint paginado para treinador e aluno.
- `WorkoutFeedback` para avaliação pós-treino com nota, dificuldade, energia e comentário.

Endpoints:
- `GET /api/v1/workouts/extra/client/{clientId}`
- `GET /api/v1/workouts/extra/trainer`
- `POST /api/v1/workouts/extra`
- `POST /api/v1/workouts/feedback`
- `GET /api/v1/workouts/feedback/client/{clientId}`

## 3. Área do aluno
A área existente permanece a interface do cliente e o Aluno 360 continua sendo a visão operacional do treinador. Os novos dados de avaliação, feedback e treinos extras foram desenhados para entrar nessas visões sem criar um segundo cadastro.

## 4. Comunicação
O módulo `Notification` existente permanece como fonte única. Este lote não cria um segundo sistema de mensagens. Notificações, SSE e agendamento existentes continuam responsáveis pela comunicação.

## 5. Comercial
Nova aggregate `SalesPage`:
- slug público único;
- título, subtítulo e descrição;
- contato/WhatsApp;
- publicação controlada;
- página pública `/vendas/:slug`;
- edição autenticada do próprio treinador.

Endpoints:
- `GET /api/v1/sales-pages/public/{slug}`
- `GET /api/v1/sales-pages/me`
- `PUT /api/v1/sales-pages/me`

## Frontend
- Nova rota protegida `/central-profissional` para reunir os cinco blocos.
- Nova página pública `/vendas/:slug`.
- A tela de avaliações ganhou acesso direto à Central profissional.
- O frontend usa o mesmo cliente HTTP e autenticação existentes.

## Persistência
- `V39__add_mfit_companion_features.sql`
- `V40__extend_assessment_anamnesis_protocols.sql`

Em produção, o perfil `prod` continua com Flyway desabilitado durante a reconciliação do banco legado. `ddl-auto:update` criará as novas estruturas enquanto o cutover para Flyway não for concluído.

## Validação pendente
Este lote foi gravado diretamente no branch `main`, mas a validação final deve ocorrer no ambiente de build/deploy disponível, incluindo:
- compilação Maven;
- build TypeScript/Vite;
- inicialização Spring;
- criação das tabelas no PostgreSQL de produção;
- smoke test dos endpoints;
- teste dos fluxos de autorização CLIENT/TRAINER/ADMIN;
- teste da página pública de vendas.
