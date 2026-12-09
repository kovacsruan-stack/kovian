# KOVIAN Fitness — Próximos Blocos Grandes

> Roadmap permanente. Blocos 24–36 são planejados e só devem ser marcados como concluídos com evidência no código, testes e documentação.

## 24 — Workout Experience — IMPLEMENTADO
- Workout Player completo.
- Treino do dia por sessão estrutural.
- Exercício atual/próximo.
- Séries, carga, reps, RPE/RIR.
- Timer de descanso.
- Vídeo/GIF/imagem/instruções.
- Observações.
- Substituição durante execução.
- Pausa/retomada/abandono controlado.
- Conclusão, resumo e feedback.
- Histórico imediato.
- Proteção contra duplicidade.
- Integração com prescrição efetiva, logs, Performance, Adherence e notificações.
**Critério:** aluno executa, registra, substitui e conclui o treino sem depender do administrativo.

## 25 — Exercise Intelligence — IMPLEMENTADO
- Bibliotecas global/pessoal/equipe.
- Busca e filtros.
- Músculos, equipamentos, padrões, objetivos e níveis.
- Vídeos/GIFs/imagens/instruções.
- Exercícios personalizados e mídia própria.
- Variações e substitutos.
- Relações entre exercícios.
- Compatibilidade de substituição.
- Metadados para IA.
- Permissões, versionamento quando necessário e auditoria.
**Critério:** todo exercício pode ser encontrado, explicado, executado e substituído de forma consistente.

## 26 — Treinador Ruan IA de Prescrição — IMPLEMENTADO
- Geração de programa.
- Objetivo, frequência, duração, equipamentos, restrições e preferências.
- Programa → mesociclos → semanas → sessões → exercícios.
- Séries, reps, carga, RPE/RIR, descanso e cardio.
- Progressão e deload quando aplicável.
- Variações/substituições.
- Justificativa.
- Student 360 autorizado.
- RAG/base científica.
- Comparação com histórico.
- Preview.
- Aprovação humana.
- Publicação, auditoria e rollback.
**Regra:** IA → proposta → revisão → aprovação → publicação → auditoria.

## 27 — Comunicação Profissional — IMPLEMENTADO — IMPLEMENTADO — IMPLEMENTADO
- Conversas treinador/aluno e equipe.
- Caixa de atendimento.
- Real-time.
- Histórico e busca.
- Leitura/não lidas.
- Anexos, imagens e documentos.
- Respostas/menções quando aplicável.
- Distribuição, responsável e transferência.
- Notificações.
- Templates e mensagens agendadas.
- Automação.
- Deep links para Student 360.
- Auditoria e controle de acesso.
**Critério:** profissional administra comunicação sem sair do KOVIAN Fitness.

## 28 — Agenda, Sessões e Studio — IMPLEMENTADO
- Disponibilidade.
- Agendamento aluno/profissional.
- Sessões individuais.
- Turmas.
- Capacidade e recorrência.
- Confirmação, cancelamento e reagendamento.
- Lista de espera.
- Presença, falta e reposição.
- Lembretes.
- Conflitos e bloqueios.
- Agenda por unidade/treinador e compartilhada.
- Integrações de calendário.
- Relação com membership, contrato, financeiro e Student 360.
**Critério:** sessão nasce, é reservada, confirmada, executada e refletida nos demais domínios.

## 29 — Financeiro Transacional — NÚCLEO IMPLEMENTADO

### 29.0 — Gateway e checkout
Foi criada uma camada transacional de gateway com Mercado Pago Checkout Pro:
- checkout hospedado;
- BRL;
- referência externa vinculada ao Payment interno;
- idempotência por chave;
- URLs success/pending/failure;
- notification URL;
- abertura do checkout pela área do aluno.

### 29.1 — Ledger de gateway
Criadas:
- `payment_gateway_transactions`;
- `payment_gateway_webhook_events`.

O ledger registra preferência, pagamento externo, idempotência, URL, estado, tentativas, resposta bruta e erros.

### 29.2 — Webhook e reconciliação
O webhook:
- registra o evento antes do processamento;
- evita processamento duplicado;
- valida HMAC quando `MERCADOPAGO_WEBHOOK_SECRET` estiver configurado;
- consulta o pagamento no provedor;
- valida valor e moeda;
- atualiza PENDING/PAID/FAILED;
- registra método e transaction hash;
- ativa a membership somente após confirmação real.

### 29.3 — Integridade
O fluxo manual foi corrigido para não ativar membership enquanto o pagamento estiver PENDING. A ativação depende de PAID.

### 29.4 — Área do aluno
Pagamentos pendentes agora possuem ação **Pagar online**, abrindo o checkout hospedado.

### 29.5 — Configuração
Variáveis:
- `MERCADOPAGO_ACCESS_TOKEN`;
- `MERCADOPAGO_NOTIFICATION_URL`;
- `MERCADOPAGO_WEBHOOK_SECRET`;
- `FRONTEND_PUBLIC_URL`.

Nenhum segredo é enviado ao frontend.

### 29.6 — Limitação de validação
A integração usa Checkout Pro hospedado. Pix/cartão/boleto ficam disponíveis conforme os meios habilitados na conta do gateway. Não foi executado pagamento real neste fluxo porque isso exige credenciais e ambiente configurados.

### Fechamento do Bloco 29
`Membership → Payment PENDING → Gateway Checkout → Webhook → Reconciliação → Payment PAID/FAILED → Membership`

## 30 — Nutrição 2.0 — IMPLEMENTADO
- Builder alimentar.
- Refeições, alimentos e quantidades.
- Calorias, proteínas, carboidratos e gorduras.
- Fibras/micronutrientes quando disponíveis.
- Substituições/equivalências.
- Lista de compras.
- Histórico/adesão.
- Feedback.
- Preferências/restrições.
- Integração treino + Student 360.
- Sugestões assistidas por IA quando apropriado.
- Auditoria.
**Critério:** nutrição participa da jornada operacional.

## 31 — Integrações e Wearables — IMPLEMENTADO
- Apple Health e Google Health Connect via ponte autenticada de ingestão.
- Garmin, Fitbit, Polar e Strava preparados para conexão externa condicionada a credenciais/acesso aprovado.
- Passos, sono, FC, calorias, distância, atividade e recuperação no modelo normalizado.
- Consentimento versionado e revogação.
- Conexões isoladas por cliente.
- Sincronização incremental com cursor e histórico de execução.
- Deduplicação por cliente + provedor + métrica + instante + hash.
- Proveniência explícita dos dados externos.
- Falhas, próximo sync e estado NO_PROVIDER_ADAPTER.
- Auditoria de consentimento, revogação, ingestão e sincronização.
- Student 360 integrado ao resumo de sinais.
**Critério:** dados externos entram como contexto complementar, com consentimento, rastreabilidade e sem substituir silenciosamente fontes operacionais.
**Regra:** dados externos são sinais/contexto e não substituem silenciosamente fontes operacionais do KOVIAN Fitness.

## 32 — Comercial, Marketplace e Aquisição — IMPLEMENTADO
- Perfil público e serviços publicados.
- Especialidades, modalidades e localização.
- Preço, periodicidade, capacidade e disponibilidade.
- Leads integrados ao CRM existente.
- Pipeline e histórico de eventos.
- Origem de aquisição.
- Follow-up por estágio.
- Cupons percentuais/fixos com validade e limite de uso.
- Códigos de indicação.
- Cotação pública.
- Checkout público com intenção e Mercado Pago quando configurado.
- Webhook e deduplicação de eventos.
- Métricas de aquisição e valor de checkout.
- Integração com o fluxo financeiro sem duplicar membership/payment.
**Critério:** descoberta → interesse → contratação → entrada na jornada.

## 33 — Engajamento e Gamificação — IMPLEMENTADO
- Pontos e ledger idempotente de eventos.
- Streak atual e maior streak.
- Níveis.
- Badges e concessão idempotente.
- Desafios com período, meta e participação.
- Ranking sem dados pessoais e com opt-out.
- Recompensas por pontos/nível.
- Resgate idempotente.
- Histórico de eventos.
- Whitelist de eventos e referência obrigatória.
**Regra UX:** gamificação é secundária à execução e não polui o dashboard.

## 34 — Conteúdo, Aprendizagem e Comunidade — IMPLEMENTADO
- Feed.
- Posts/artigos, vídeos e anúncios.
- Cursos, trilhas, módulos e aulas.
- Progresso/conclusão idempotente.
- Segmentação por audiência.
- Mídia por referência.
- Comunidade e comentários.
- Moderação auditável.
- Notificações de publicação.
- Métricas de produção e conclusão.
- Registro de consumo.
**Critério:** profissional publica jornada de conteúdo e aluno acompanha progresso.

## 35 — White Label e Escala de Equipe — IMPLEMENTADO
- Identidade de unidade.
- Logo, cores, nome, favicon e tema.
- Domínio personalizado e entitlements.
- Página/perfil público.
- Distribuição e fila de atendimento.
- Workload e capacidade por treinador.
- Metas e performance calculadas das fontes operacionais.
- Comissão.
- Delegação temporal de permissões.
- Permissões granulares.
- Auditoria administrativa.
- Isolamento por unidade/tenant.
**Critério:** operação multi-profissional sem permissões excessivas ou regras implícitas.

## 36 — Observabilidade, Segurança e Produção — IMPLEMENTADO
- Correlation ID ponta a ponta via `X-Correlation-Id` + MDC.
- Métricas HTTP de latência/erros com baixa cardinalidade e Prometheus.
- Health/readiness com banco e fila de outbox.
- Rate limit distribuído por usuário/IP e rota, com limites reforçados para autenticação.
- Auditoria de autenticação, autorização e mutações sensíveis sem registrar payloads ou segredos.
- Retenção automática dos ledgers de auditoria.
- HSTS, frame deny, content-type protection, referrer policy e CORS já existentes mantidos.
- Flyway + Hibernate validate mantidos como contrato de schema.
- Idempotência, concorrência e multi-instância preservadas pelos ledgers e Redis já existentes.
- Prometheus habilitado em produção e endpoint de scrape liberado.
- Limitação: backup/recovery de infraestrutura e execução real de CI/deploy dependem do ambiente operacional externo; não são simulados pelo código.
- Critério: núcleo da plataforma preparado para operação observável, auditável e com controles de segurança, sem declarar produção/CI como verificados sem execução real.

## Dependências
24 → 25 → 26.
24 → 27.
24 + 28.
25 → 26.
28 → 29.
30 integra com 24/26.
31 integra com Student 360.
32 depende de 29.
33 depende de 24/28.
34 integra com comunicação/engajamento.
35 depende da base de unidades/equipe.
36 acompanha os blocos e fecha produção.

## Regra de execução
Cada bloco deve ser fechado de ponta a ponta:
backend → migration → domínio → segurança → API → frontend → integração → testes → documentação.

Não criar microentregas artificiais. Etapas internas ficam dentro do próprio bloco.

## Estado
**24 = IMPLEMENTADO.**

**25 = IMPLEMENTADO.**

**26 = IMPLEMENTADO.**

**27 = IMPLEMENTADO.**

**28 = IMPLEMENTADO.**

**29 = NÚCLEO IMPLEMENTADO.**

**30 = IMPLEMENTADO.**

**31 = IMPLEMENTADO.**

**32 = IMPLEMENTADO.**

**33 = IMPLEMENTADO.**

**34 = IMPLEMENTADO.**

**35 = IMPLEMENTADO.**

**36 = IMPLEMENTADO.**

> O bloco 24 foi fechado com backend de execução stateful, API protegida, Workout Player no frontend, timer, pausa/retomada, heartbeat, abandono, conclusão com feedback e integração com a prescrição efetiva. A validação CI pós-commit ainda não foi executada neste fluxo porque os workflows existentes são disparados por pull request.


### Fechamento do Bloco 25
Biblioteca de exercícios evoluída com metadados de movimento/tipo/unilateralidade, mídia e instruções, relações entre exercícios e substituições, APIs protegidas, migration V135 e interface do treinador para manutenção e substituições.

### Fechamento do Bloco 26
A geração de programas passou a usar contexto autorizado, regras de segurança e evidências da base de conhecimento; a proposta é registrada para revisão humana e, após aprovação explícita, pode ser publicada como plano inativo com hierarquia mesociclo → semana → sessão e prescrições estruturadas.

### Fechamento do Bloco 27
A comunicação recebeu base operacional para mensagens diretas, suporte e equipe, com metadados de conversa, estado ativo, atribuição, contador de não lidas, tipos de mensagem, respostas e anexos por referência. O fluxo mantém controle de acesso entre treinador e aluno e integra notificações de novas mensagens.

### Fechamento do Bloco 27
A comunicação foi elevada para uma camada operacional com conversas diretas, suporte, equipes, participantes, busca de mensagens, edição, resposta, leitura, encerramento/reabertura, atribuição, notificações e atualização periódica da interface. O backend preserva controle de acesso por relacionamento e participante.

### Fechamento do Bloco 27
Comunicação passou a suportar conversas diretas, suporte e equipes, participantes, atribuição, encerramento/reabertura, busca de mensagens, edição, respostas, anexos, notificações e atualização periódica da central.

### Fechamento do Bloco 28
A agenda recebeu fluxo de reserva, cancelamento, remarcação transacional, capacidade, fila de espera com promoção, recorrência de turmas, geração de sessões, validação de conflitos do treinador, disponibilidade operacional, confirmação por notificação, check-in, presença e exportação de calendário.

### Fechamento do Bloco 29
O financeiro transacional recebeu checkout online Mercado Pago em BRL, idempotência por chave do cliente, persistência de transação de gateway, webhook com validação de assinatura e deduplicação, conferência de valor/moeda, atualização transacional de pagamento e contratação, consulta de status do checkout e API frontend correspondente. A base financeira existente permanece integrada a cobranças manuais, recebimentos, contas a pagar, fluxo de caixa e DRE.

### Fechamento do Bloco 29
O financeiro transacional agora cobre checkout Mercado Pago, idempotência, persistência de transação de gateway, webhook com validação de assinatura, reconciliação, retry, refund, estados de pagamento e proteção de acesso operacional.

### Fechamento do Bloco 30
- Preferências e restrições persistidas por cliente.
- Adesão nutricional por período.
- Feedback de plano alimentar.
- Lista de compras consolidada por plano.
- Checklist de compras persistido.
- Integração da jornada na tela de Nutrição.
- Integração de adesão e preferências no Student 360.
- Segurança por cliente e TrainerClientAccessPolicy.
- Migration V141.


### Fechamento do Bloco 31
- Migration V142.
- Conexões e consentimentos por cliente.
- Revogação.
- Histórico de sincronização.
- Ingestão normalizada.
- Deduplicação e hash.
- Proveniência e auditoria.
- Resumo de métricas.
- Integração no Student 360.
- APIs externas mantidas condicionadas a credenciais/acesso aprovado, sem simulação de sincronização real.


### Fechamento do Bloco 32
- Migration V143: serviços, eventos, cupons, indicações, checkout e aquisição.
- Migration V144: gateway do checkout público e ledger de eventos.
- Marketplace público.
- Pipeline comercial.
- Cotação com descontos.
- Checkout hospedado condicionado às credenciais do gateway.
- Webhook público reconciliável.
- Métricas.
- Frontend público e central comercial.


### Fechamento do Bloco 33
- Migration V145: perfis, eventos, badges e desafios.
- Migration V146: ledger de recompensas e recompensas padrão.
- APIs protegidas para cliente/treinador.
- Dashboard do aluno integrado.
- Privacidade e opt-out.
- Anti-abuso/idempotência.


### Fechamento do Bloco 34
- Migration V147: feed, cursos, trilhas, módulos, aulas, progresso, comentários, moderação, notificações e consumo.
- Migration V148: deduplicação de notificações.
- APIs protegidas por papel e propriedade do conteúdo.
- Frontend de feed, aprendizagem, comunidade e publicação.
- Progresso idempotente.
- Notificações e moderação.


### Fechamento do Bloco 35
- Migration V149: capacidade, fila, delegações, metas e auditoria administrativa.
- Serviço e API de escala operacional.
- Delegações integradas às políticas de permissão.
- Gestão de equipe integrada ao workload, fila, metas e capacidade.
- Base de white label, branding e domínio reutilizada sem duplicação.


## 37 — Quality Engineering e Contratos Operacionais — IMPLEMENTADO

Após o fechamento dos blocos funcionais, o Bloco 37 inicia a fase de hardening verificável.

- testes unitários para correlation ID, métricas HTTP, readiness e auditoria operacional;
- cobertura dos estados UP, DEGRADED e DOWN da readiness;
- garantia de que falha de auditoria nunca interrompe o fluxo de negócio;
- garantia de correlation ID válido/gerado e limpeza do MDC;
- garantia de métrica HTTP e auditoria de erro 5xx;
- Quality Gate com PostgreSQL e Redis reais;
- Flyway validado antes da execução;
- frontend com typecheck, build, lint e auditoria de dependências;
- CI permanece fonte de evidência, sem declarar aprovação quando não houve execução.

**Critério:** falhas de infraestrutura, segurança e observabilidade relevantes precisam possuir teste automatizado ou validação operacional explícita.

**Próxima fase:** executar e corrigir os resultados reais do CI, depois avançar para testes de contrato/API, E2E dos fluxos críticos e testes de concorrência.

## 38 — Idempotência de API e Proteção contra Reprocessamento — IMPLEMENTADO

- Header Idempotency-Key opcional para mutações HTTP.
- Chave validada e limitada a formato/tamanho seguro.
- Chave escopada ao ator e à operação HTTP + rota.
- Primeiro processamento adquirido atomicamente no PostgreSQL.
- Repetição concluída retorna HTTP 409 com X-Idempotency-Status: COMPLETED.
- Reutilização da mesma chave em outra operação retorna conflito.
- Falhas HTTP 5xx liberam a operação para nova tentativa.
- TTL de 24 horas.
- Limpeza automática de chaves expiradas.
- Testes unitários para aquisição, repetição concluída e conflito.
- Compatibilidade preservada para clientes sem o header.

**Critério:** reenvios causados por retry de rede, duplo clique ou repetição de cliente não devem executar novamente a mesma mutação quando o consumidor fornece uma chave idempotente.



## 39 — Contratos de Idempotência, Concorrência e Proteção de Reprocessamento — IMPLEMENTADO

- Reaproveitamento atômico de chaves expiradas no PostgreSQL.
- Expiração não depende do job diário para permitir nova aquisição.
- Testes do filtro para chave ausente, inválida, duplicada, conflito, sucesso, 5xx e exceção.
- Contrato de concorrência para duas tentativas simultâneas da mesma chave/ator.
- Compatibilidade preservada para clientes sem Idempotency-Key.
- Documentação do comportamento e do limite de validação externa.

**Critério:** o guard HTTP, o ledger, a expiração e a concorrência precisam possuir contratos automatizados; execução real de CI continua sendo a evidência final.

**Próxima fase:** testes de contrato/E2E dos fluxos críticos da plataforma, priorizando autenticação, checkout/webhook, agenda/reserva, execução de treino e permissões de equipe.


## 40 — Contratos de API e Integração Real — IMPLEMENTADO

- contrato HTTP do Idempotency-Key ampliado;
- teste de concorrência contra PostgreSQL real via Testcontainers;
- garantia de aquisição única para mesma chave/ator;
- garantia de reaproveitamento imediato de chave expirada;
- documentação do critério de validação;
- sem alteração de comportamento para clientes sem Idempotency-Key.

**Critério:** controles transversais críticos devem ser validados em unidade, HTTP e banco real antes de avançar para novos domínios.

**Próxima fase:** ampliar contratos de integração para os fluxos de negócio com maior risco operacional, priorizando checkout/webhook, agenda/reserva, execução de treino e permissões multi-unidade, conforme os endpoints concretos do repositório.


## 41 — Hardening do Checkout e Webhook Mercado Pago — IMPLEMENTADO

- limite HTTP específico de 1 MiB para webhook Mercado Pago;
- validação de tamanho de payload no domínio;
- validação de limites para event ID, resource ID e event type;
- deduplicação de eventos preservada;
- validação HMAC preservada;
- testes de assinatura inválida, duplicidade e limites de entrada;
- sem alteração dos demais endpoints;
- pagamentos reais continuam condicionados ao ambiente e credenciais externas.

**Critério:** entradas de webhook devem ser limitadas na borda e no domínio, sem permitir que payloads excessivos ou metadados fora do contrato avancem para o processamento financeiro.

**Próxima fase:** contratos de integração dos fluxos de agenda/reserva, execução de treino e permissões multi-unidade.


## 42 — Integridade de capacidade, reserva e lista de espera — IMPLEMENTADO

- proteção de capacidade no banco com constraint trigger;
- lock da sessão durante a validação de capacidade;
- unicidade de reservas cliente/sessão;
- unicidade de cliente na fila WAITING;
- unicidade de posição na fila WAITING;
- índice de fila para consultas ordenadas;
- proteção defensiva da posição da fila;
- compatível com os locks pessimistas já existentes na camada de serviço.

**Critério:** concorrência não pode produzir overbooking ou duplicidade de fila.

**Próxima fase:** contratos de execução de treino, presença/check-in e permissões multi-unidade.


## 43 — Execução de treino, presença e integridade de créditos — IMPLEMENTADO

- migration V153 para endurecer a integridade entre reserva e presença;
- attendance só pode ser criada para cliente que realmente está reservado na sessão;
- unicidade de presença por cliente/sessão permanece garantida no banco;
- início do Workout Player é serializado por assignment com lock pessimista;
- índice único parcial impede duas execuções ACTIVE/PAUSED do mesmo slot de treino;
- estados de execução recebem constraint de ciclo de vida: ACTIVE/PAUSED sem completed_at e COMPLETED/ABANDONED com completed_at;
- consumo de visita continua atômico no UPDATE do membership;
- a presença e o consumo do crédito permanecem na mesma transação do check-in, permitindo rollback integral em qualquer falha;
- execução concluída/abandonada permanece como histórico e não bloqueia uma nova execução futura do mesmo slot;
- não foi criada uma segunda fonte de verdade para presença: Attendance continua sendo o registro operacional do check-in e WorkoutExecutionSession continua sendo o estado do player.

**Critério:** reserva → check-in → consumo de crédito → presença deve ser atômico; não pode haver presença sem reserva, crédito consumido sem presença persistida após commit, nem duas execuções abertas para o mesmo slot de treino.

**Próxima fase:** hardening de permissões multi-unidade e contratos E2E dos fluxos críticos.


## 44 — Hardening de autorização multi-unidade — IMPLEMENTADO

- header `X-Business-Unit-Id` inacessível agora gera `FORBIDDEN_ACCESS`, em vez de cair silenciosamente para outra unidade;
- permissões operacionais são avaliadas dentro da unidade resolvida;
- delegações são avaliadas dentro da mesma unidade do membro delegado;
- o bypass genérico de qualquer treinador ativo foi removido da `TeamPermissionPolicy`;
- owner da unidade e ADMIN continuam com seus privilégios previstos, mas o contexto da unidade permanece explícito;
- migration V154 valida e protege relações entre unidade, treinador, membro, cliente, membership, pagamento e sessão;
- triggers impedem novos vínculos cross-unit em operações diretas no PostgreSQL;
- dados existentes incompatíveis causam falha da migration, evitando mascarar isolamento quebrado.

**Critério:** uma identidade autenticada não deve adquirir permissão, delegação ou recurso operacional de outra unidade apenas por possuir o mesmo papel global.

**Próxima fase:** contratos E2E e integração dos fluxos críticos com o contexto de unidade.

## 45 — Contratos críticos sob contexto multi-unidade — IMPLEMENTADO

- contrato de autorização para X-Business-Unit-Id inacessível;
- permissões de equipe e operação verificadas dentro da unidade resolvida;
- ausência de bypass global para TRAINER;
- contrato de delegação condicionado à unidade;
- PostgreSQL 16 via Testcontainers validando triggers e isolamento cross-unit;
- membership, payment e training session cross-unit rejeitados no banco;
- histórico Flyway atualizado para V154 e validado após migração.

**Critério:** identidade → unidade → permissão → recurso → persistência sem atravessar o limite de tenant.

**Próxima fase:** testes de concorrência e consistência transacional dos fluxos críticos restantes, priorizando execução/reserva, checkout/reconciliação e operações de equipe.


## 46 — Concorrência e consistência transacional dos fluxos críticos — IMPLEMENTADO

- concorrência real de reservas contra capacidade máxima no PostgreSQL;
- constraint trigger de capacidade validada sob duas transações concorrentes;
- presença bloqueada no banco quando não existe reserva;
- presença válida confirmada após reserva;
- unicidade de execução ACTIVE/PAUSED para o mesmo assignment/week/session sob concorrência;
- unicidade de idempotency key do gateway financeiro protegida no banco;
- contratos executados contra PostgreSQL 16 via Testcontainers.

**Critério:** duas operações concorrentes podem disputar o mesmo recurso, mas somente uma pode consolidar quando o domínio exige exclusividade; falhas devem ocorrer por integridade transacional, não por comportamento oportunista da aplicação.

**Próxima fase:** reconciliação e recuperação operacional dos fluxos críticos, incluindo estados intermediários, retries, outbox e consistência após falhas.


## 47 — Reconciliação e recuperação operacional dos fluxos críticos — IMPLEMENTADO

- recuperação bounded de webhooks Mercado Pago não processados;
- claim concorrente com `FOR UPDATE SKIP LOCKED` para evitar que múltiplos workers processem o mesmo evento;
- estado explícito de tentativa, próximo retry, worker e timestamp de processamento;
- backoff progressivo limitado e janela de recuperação após worker travado;
- eventos com assinatura inválida não entram no fluxo de recuperação;
- reconciliação financeira reutiliza o fluxo idempotente existente antes de consolidar o webhook;
- recuperação do checkout comercial consulta novamente o provedor e atualiza o intent sem duplicar o evento;
- hardening do professional outbox para respeitar o limite configurado de tentativas também na recuperação de locks expirados;
- testes PostgreSQL cobrindo schema de recovery, claim e exclusão de eventos inválidos.

**Critério:** falha de worker, timeout ou resposta externa intermediária não pode deixar o fluxo permanentemente preso nem produzir efeitos duplicados; o sistema deve recuperar de forma bounded e idempotente.

**Próxima fase:** observabilidade operacional avançada, reconciliação de inconsistências persistentes e performance sob carga real.


## 48 — Object Storage e Mídia — IMPLEMENTADO

- Fundação de object storage compatível com Cloudflare R2/AWS S3 via MinIO SDK.
- Upload direto do navegador por URL pré-assinada, sem trafegar vídeos grandes pelo Spring Boot.
- Metadados persistidos em PostgreSQL em `storage_objects`, separados do conteúdo binário.
- Isolamento por `business_unit_id` e URLs de download temporárias.
- Limite de tamanho configurável, validação de tipo de conteúdo e expiração de uploads pendentes.
- Mídia de exercício persistida em `exercise_media`, com vídeo/imagem, ordem e mídia principal.
- Endpoints para presign, complete, download temporário, exclusão e associação de mídia a exercício.
- Cliente frontend para upload direto, finalização e obtenção de URL temporária.
- Compatibilidade de arquitetura com R2, S3 e provedores S3-compatible sem acoplamento do domínio ao fornecedor.
- O bucket permanece privado; o frontend nunca recebe as credenciais do storage.
- A configuração de CORS do bucket é responsabilidade da infraestrutura do provedor e deve permitir somente as origens do KOVIAN Fitness.
- Uploads grandes podem evoluir para multipart/resumable sem alterar o contrato de domínio.

**Critério:** vídeos, imagens e documentos deixam de depender do filesystem efêmero do servidor; PostgreSQL mantém somente metadados e o objeto é entregue diretamente pelo storage através de autorização temporária.

**Próxima fase:** integrar Student 360/documentos e o Workout Player à mídia armazenada, adicionar multipart para vídeos grandes e métricas de uso/armazenamento.


## 49 — Student Files + Workout Media — IMPLEMENTADO

- Migration V157 cria o catálogo de arquivos privados do aluno em `student_files`.
- Student 360 ganhou upload, listagem, download temporário e exclusão de documentos/avaliações/contratos/arquivos.
- A autorização do arquivo é vinculada ao próprio aluno ou ao acesso operacional do treinador, sem liberar arquivos de outra pessoa da unidade apenas por papel.
- O objeto binário continua no R2/S3; PostgreSQL guarda somente metadados e relações.
- Workout Player passou a receber mídia privada de exercícios através da prescrição efetiva.
- Vídeos e imagens de exercícios são entregues por URL temporária e não exigem URL pública no banco.
- O frontend renderiza imagem e acesso ao vídeo diretamente dentro do Workout Player.
- O fluxo de upload continua direto navegador → object storage, evitando streaming de vídeos grandes pelo backend.
- Cleanup de uploads expirados permanece automático.
- Teste de integração Flyway atualizado para validar V156/V157 e os índices principais de storage.

**Critério:** Student 360 consegue armazenar e recuperar arquivos privados com autorização; Workout Player consegue consumir mídia privada de exercício; nenhum segredo do storage chega ao frontend.

**Próxima fase:** multipart/resumable para vídeos grandes, métricas de capacidade/uso e reconciliação automática de objetos órfãos.


## 49 — Student 360 + Workout Media sobre Object Storage — IMPLEMENTADO

- Student Files passou a persistir catálogo próprio em PostgreSQL (\`student_files\`) ligado ao objeto físico em \`storage_objects\`.
- Categorias de arquivo: perfil, avaliação, documento, médico, contrato e outros.
- Presign/upload/complete continua direto no storage; o backend nunca recebe o binário grande.
- Controle de acesso de arquivos de aluno exige o próprio aluno, ADMIN ou relação operacional válida treinador → aluno.
- Vínculo do objeto ao cliente é validado também no PostgreSQL por trigger.
- Student 360 já possui painel de arquivos conectado ao fluxo de upload/download/exclusão.
- Workout Player recebe mídia privada do exercício por URL temporária.
- A prescrição efetiva agora expõe \`media\`, permitindo vídeo/imagem dentro da execução sem URL pública permanente.
- O catálogo de mídia de exercício permanece separado do arquivo físico e reutilizável por vários pontos do produto.
- Tipos frontend e backend foram alinhados para o contrato de mídia.

**Critério:** aluno e treinador conseguem trabalhar com documentos/arquivos privados no Student 360 e a execução do treino consegue consumir mídia de exercício armazenada externamente, mantendo PostgreSQL como catálogo e R2/S3 como armazenamento binário.

**Próxima fase:** multipart/resumable para vídeos grandes, thumbnails/transcodificação, métricas de storage e políticas de retenção por categoria.


## 60 — Core Product Quality Gate — IMPLEMENTADO

- concorrência real da revisão de recomendações IA no PostgreSQL;
- contrato da Student Home;
- proteção de Student 360 para treinador sem acesso operacional;
- validação de que a Home reutiliza atribuição/prescrição existentes;
- sem nova fonte de verdade de treino, execução ou IA.

**Critério:** os fluxos centrais devem possuir contratos automatizados além da implementação funcional.

## 61 — Contratos de Execução e Publicação — PRÓXIMO

- concorrência de publicação de programa IA;
- imutabilidade da prescrição durante execução;
- substituição durante execução sem mutação do plano;
- integração Student Home → Workout Player;
- autorização aluno/treinador;
- contratos PostgreSQL para estados impossíveis;
- validação de publicação única;
- frontend typecheck/build quando houver runner disponível.


## 61 — Contratos de Execução e Publicação — IMPLEMENTADO

- publicação concorrente de programa IA protegida por transação;
- imutabilidade da prescrição durante execução;
- bloqueio de INSERT/UPDATE/DELETE em exercício, estrutura e progressão quando execução está aberta;
- substituição de exercício aceita somente por relação SUBSTITUTE cadastrada;
- autorização de execução do cliente;
- reutilização da execução aberta do mesmo slot;
- Student Home integrado diretamente ao Workout Player;
- correção da duplicidade física de V157;
- contratos PostgreSQL e unitários correspondentes.

**Critério:** a prescrição não pode mudar enquanto está sendo executada e o aluno só pode executar dados pertencentes à própria atribuição.

## 62 — Execução Profissional 2.0 — PRÓXIMO

- resumo pós-treino;
- progressão visual imediata;
- aderência por sessão;
- recuperação de execução abandonada;
- prevenção de duplicidade no registro de séries;
- consistência Player → WorkoutLog → Student 360;
- contratos E2E do fluxo completo.


## 62 — Execução Profissional 2.0 — IMPLEMENTADO

- logs do treino vinculados à sessão de execução;
- proteção de duplicidade de exercício por execução/prescrição;
- proteção de série por número no banco;
- resumo pós-treino reutilizando logs existentes;
- aderência por sessão;
- volume, RPE e repetições;
- comparação imediata com a execução anterior;
- recuperação automática de execuções abertas obsoletas;
- Player atualizado com resumo e progressão;
- V159 e contratos de integração/unitários.

**Critério:** uma execução concluída deve produzir um resumo verificável a partir da mesma fonte de verdade usada pelo histórico e pela evolução.

## 63 — Jornada de Evolução Fechada — IMPLEMENTADO

- atualização da aderência da atribuição após conclusão;
- resumo integrado ao Student 360;
- tendências de sessão;
- feedback vinculado à execução;
- E2E Student Home → Player → execução → resumo → evolução.


## 64 — Fechamento E2E e Observabilidade de Produção — IMPLEMENTADO

- métricas específicas da execução e feedback;
- métricas de recuperação de execuções obsoletas;
- readiness específico do fluxo de execução;
- estados UP/DEGRADED/DOWN;
- alinhamento dos limites de readiness com o scheduler;
- correção dos contratos de teste após a evolução do serviço;
- documentação do fechamento operacional.

**Critério:** o ciclo Student Home → Player → execução → logs → conclusão → feedback → resumo → Student 360 possui observabilidade e recuperação operacional específicas, sem criar nova fonte de verdade.

## Próximo bloco

**65 — Student 360 2.0 / Operação Profissional**

Foco:
- consolidar perfil, timeline e central de atenção;
- integrar performance, aderência e evolução;
- conectar arquivos, comunicação, nutrição, agenda e financeiro já existentes;
- contextualizar IA a partir do Student 360 real;
- eliminar duplicidade de informação na experiência profissional;
- fechar backend → segurança → API → frontend → testes → documentação.


## Macrobloco 2 — Prescrição Profissional Completa — FECHADO

O domínio foi tratado como uma entrega vertical única, não como microblocos.

- Builder profissional;
- estrutura Programa → Mesociclo → Semana → Sessão;
- exercícios e parâmetros profissionais;
- técnicas avançadas;
- progressão semanal;
- templates;
- duplicação;
- validação estrutural;
- gate backend de publicação;
- readiness de publicação;
- publicação protegida no frontend e backend;
- preservação das fontes de verdade existentes.

**Próximo macrobloco:** Macrobloco 3 — Inteligência do Treinador Ruan.


## Macrobloco 3 — Inteligência do Treinador Ruan / Contexto 360 — FECHADO

- contexto unificado;
- execução real integrada à IA;
- check-ins, aderência, feedback, avaliações, nutrição, metas e alertas;
- sinais determinísticos;
- Knowledge Retrieval;
- recomendação contextualizada;
- revisão humana;
- publicação governada;
- Student 360 integrado;
- nenhuma fonte paralela criada.

**Próximo macrobloco:** Macrobloco 4 — Student 360 2.0 / Operação Profissional, consolidando perfil, timeline, atenção, performance, aderência, evolução, arquivos, comunicação, nutrição, agenda e financeiro já existentes.


## Macrobloco 4 — Student 360 2.0 / Operação Profissional — FECHADO

- Student 360 passou a ser a experiência profissional única para perfil, operação e acompanhamento;
- `Student360Workspace` deixou de duplicar painéis já existentes e passou a delegar para `Student360`;
- fila de programas, avaliações/feedback/treinos extras e arquivos privados foram integrados à jornada principal;
- painel de aderência legado duplicado foi removido da workspace, preservando o painel Student 360 2.0 baseado na execução real;
- arquivos privados passaram a carregar automaticamente ao abrir o Student 360 e exibem estado inicial de carregamento;
- upload, download e remoção continuam usando o domínio de arquivos e storage existentes;
- nenhum novo domínio de Student 360, arquivo, aderência ou prescrição foi criado.

**Critério:** uma única jornada profissional do aluno, sem páginas paralelas para as mesmas informações e sem duplicação de fonte de verdade.

**Próximo macrobloco:** hardening integrado de contratos/API/E2E e validação real do CI, seguindo os gaps operacionais já documentados.


## Macrobloco 5 — Hardening Integrado de Contratos/API/E2E — FECHADO

- limites de paginação e histórico aplicados nos endpoints de Workout Logs;
- limites de janela temporal aplicados aos endpoints de Student 360;
- timeline, performance, aderência e evolução protegidos contra consultas excessivas;
- intervalo de datas inválido passa a ser rejeitado na borda HTTP;
- nenhum domínio ou fonte de verdade paralela criada;
- documentação do hardening registrada.

**Validação:** sem CI registrado neste commit. A tentativa de adicionar workflow GitHub Actions foi bloqueada pela camada de segurança da ferramenta; portanto build/testes automatizados continuam pendentes de execução real.

**Próximo macrobloco:** validação/correção dos resultados reais de build, testes e contratos de integração, quando o pipeline estiver disponível.


## Macrobloco 6 — Segurança de Fronteira da API — FECHADO

- limites de paginação aplicados ao domínio de planos;
- week/session de prescrição protegidos contra valores inválidos;
- histórico de feedback por aluno deixou de aceitar acesso de qualquer CLIENT;
- TRAINER passou a depender da política existente de acesso ao aluno;
- ADMIN mantém acesso global;
- nenhuma nova fonte de verdade ou política paralela foi criada.

**Critério:** identificadores controlados pelo cliente não devem abrir acesso cruzado a dados profissionais.

**Próximo macrobloco:** revisão integrada de autorização de atribuições/execução e contratos de concorrência, seguida de validação automatizada quando CI estiver disponível.


## Macrobloco 7 — Execução, Idempotência e Concorrência — FECHADO

- início de execução valida assignment, semana e sessão contra a prescrição do programa;
- assignment do cliente já é bloqueado pessimisticamente durante o início da execução;
- sessão ACTIVE/PAUSED existente é reutilizada para tornar o start idempotente;
- V161 adiciona unicidade parcial no PostgreSQL para impedir duas execuções abertas no mesmo assignment/week/session;
- mutações pause/resume/heartbeat/complete/abandon continuam protegidas por lock da execução;
- conclusão continua recalculando aderência por slots distintos week/session.

**Próximo macrobloco:** fechamento integrado do contrato Student → Player → Log → Feedback → Student 360, incluindo autorização final dos endpoints de atribuição e execução e cobertura automatizada quando o CI estiver disponível.


## Macrobloco 8 — Knowledge Engine Foundation 1.0 — IMPLEMENTADO

A auditoria do Master Roadmap corrigiu a direção: depois do fechamento do ciclo de execução/hardening, o próximo domínio oficial é a Fase 1 — Knowledge Engine / IA 2.0.

- fontes científicas e institucionais;
- documentos versionáveis;
- chunks com proveniência, conceito, nível de evidência, aplicabilidade, limitações e citação;
- relações entre evidências;
- API protegida para administração por ADMIN/TRAINER;
- V162 com FKs, unicidade e integridade do grafo.

**Próximo macrobloco oficial:** Evidence Graph + governança de conhecimento, seguido de retrieval/RAG.


## Macroblock 9 — Evidence Graph + Knowledge Governance — IMPLEMENTED

- Knowledge Documents now have DRAFT/APPROVED/ARCHIVED governance;
- approved documents are protected from the chunk-ingestion path;
- document lineage can point to the version it supersedes;
- relations carry status, rationale and confidence;
- relations require approved source documents;
- graph traversal endpoint follows approved evidence only and has bounded depth;
- ADMIN controls document approval/archive;
- no second knowledge source of truth was created.

**Next official macroblock:** controlled Retrieval/RAG over approved evidence, with provenance and evidence ranking.


## Macroblock 10 — Controlled Retrieval/RAG — IMPLEMENTED

- Canonical retrieval service over the existing Knowledge Engine.
- PostgreSQL full-text candidate retrieval.
- Approved-only governance boundary.
- Candidate and final-result limits.
- Concept, evidence-level and source-type filters.
- Context-aware evidence ranking.
- Structured provenance, applicability, limitations, citations and matched terms.
- TRAINER/ADMIN retrieval API.
- Frontend retrieval contract.
- Existing AI retrieval adapter redirected to the canonical Knowledge Engine retrieval path.
- Unit coverage for provenance and approved-only behavior.

**Criterion:** AI retrieval must use approved evidence only, preserve provenance and limitations, and remain separate from mutation/prescription.

**Next official macroblock:** AI Safety Engine integration.
