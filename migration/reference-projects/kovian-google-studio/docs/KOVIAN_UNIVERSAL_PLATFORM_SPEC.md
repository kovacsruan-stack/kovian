# KOVIAN — especificação da plataforma universal

**Status:** contrato de produto e arquitetura para orientar implementação. Este documento não afirma que todos os recursos descritos já estão implementados.

## 1. Produto e segmentos

KOVIAN é um SaaS multi-tenant white label com um núcleo compartilhado e capacidades ativadas por plano, segmento e permissões. Não criar uma aplicação por segmento nem menus de produtos paralelos. Segmentos candidatos:

- Saúde e clínicas: consultórios médicos, odontologia, psicologia, nutrição, fisioterapia e terapias complementares. Dados clínicos sensíveis e prontuário ficam fora do MVP genérico e exigem análise de privacidade e escopo próprios.
- Beleza e cuidado pessoal: salões, barbearias, manicure, unhas, depilação, cílios, sobrancelhas e micropigmentação.
- Bem-estar: spas, massagens, terapias de relaxamento e centros de bem-estar.
- Fitness e treinamento: academias, personal trainers, funcional, pilates, yoga, dança e artes marciais. Treinos, avaliações e medidas corporais são extensão vertical opcional.
- Pets: veterinários, banho e tosa, pet shops, hospedagem e creche animal.
- Educação: aulas particulares, idiomas, música, dança e cursos com agenda.
- Esportes e espaços: quadras, campos, estúdios, salas e locação de equipamentos.
- Automotivo: oficinas, estética automotiva, lavagem, pneus e centros de serviço.
- Profissionais e empresas: consultoria, contabilidade, jurídico e serviços B2B.
- Criativos: tatuagem, piercing, fotografia, gravação e produção audiovisual.
- Serviços a domicílio: limpeza, manutenção, instalação e suporte técnico.
- Eventos, experiências, turismo e gastronomia: módulos específicos para reservas, capacidade, recursos e políticas de cancelamento.
- Coworkings, clínicas compartilhadas, redes, franquias e bem-estar corporativo: unidades, recursos compartilhados e permissões hierárquicas.

### Ordem recomendada

1. **Primeiro lançamento:** salões/barbearias, estética/spas e profissionais/estúdios de treinamento. Compartilham agenda por recurso, catálogo, CRM e retenção.
2. **Segunda onda:** clínicas sem prontuário clínico avançado, pets, educação e espaços esportivos.
3. **Terceira onda:** redes/franquias, automotivo, serviços domiciliares, eventos, gastronomia e turismo, após validar extensões de domínio e políticas próprias.

## 2. Agenda inteligente universal

### Modelo de domínio

- `Booking`: tenant, cliente, serviço, profissional opcional, recurso(s), início/fim com timezone explícito, status, origem, notas permitidas, política aplicada e chave de idempotência.
- `SchedulableResource`: profissional, sala, cadeira, equipamento, veículo, quadra ou outro recurso; tipo, unidade, capacidade, calendário e estado ativo.
- `AvailabilityRule` e `AvailabilityException`: expediente recorrente, pausas, folgas, feriados, bloqueios, férias e exceções por unidade/profissional/recurso.
- `WaitlistEntry`: serviço/recurso desejado, janelas aceitas, prioridade transparente, consentimentos, expiração e estado.
- `BookingPolicy`: duração, buffer antes/depois, antecedência mínima/máxima, cancelamento, atraso, sinal/depósito quando suportado e regras de encaixe.

### Regras obrigatórias

1. Toda operação é isolada por tenant e unidade autorizada no servidor.
2. Validar conflito transacionalmente para todos os recursos requeridos, não apenas no navegador. Proteger concorrência no banco (restrição/exclusão ou bloqueio transacional apropriado); teste com duas reservas simultâneas.
3. Intervalos seguem regra consistente `[início, fim)`, com timezone de IANA por unidade e armazenamento de instantes normalizados.
4. Encaixes respeitam duração real, buffers, expediente e disponibilidade de todos os recursos.
5. Lista de espera tem ordenação/regra explicável, oferta com prazo e proteção contra dupla confirmação.
6. Confirmações e lembretes usam outbox/fila, idempotência, opt-out/consentimento e limites anti-spam. Não enviar mensagens se integração não estiver configurada.
7. Página pública só expõe dados mínimos; disponibilidade deve ser revalidada no servidor no momento da reserva. Limitar abuso e enumeração de clientes.
8. Cancelamento, reagendamento e check-in têm estados explícitos e trilha de auditoria.

## 3. CRM e retenção

O CRM registra histórico de agendamentos e atendimentos, serviços, preferências explicitamente fornecidas, frequência, faltas, cancelamentos, última visita e retorno previsto. Métricas de retenção precisam ter definição documentada e janela de análise. “Cliente em risco” é uma estimativa baseada em histórico suficiente, não um fato clínico ou julgamento definitivo.

- Recomendações de reativação devem explicar sinais usados, período e nível de confiança.
- Campanhas devem respeitar base legal, consentimento quando exigido, opt-out, preferências de canal e limites de frequência.
- Minimizar dados; restringir notas sensíveis; registrar acesso e exportações; definir retenção e exclusão.
- Não inferir dados sensíveis nem usar atributos protegidos para segmentar campanhas.

## 4. Financeiro confiável

### Livro e fluxo

O domínio financeiro da empresa cliente é a fonte única de verdade para contas a pagar/receber, pagamentos, despesas, taxas, comissões, estornos, liquidações e conciliação. Usar valores monetários decimais ou inteiros em unidade mínima; nunca `float` para dinheiro. Toda transação tem moeda, datas de competência/vencimento/liquidação, estado, origem, tenant, referência externa e chave de idempotência.

- Distinguir **previsto**, **pendente**, **liquidado/recebido**, **atrasado**, **cancelado** e **estornado**.
- Fluxo de caixa usa movimentos efetivos e previsões claramente separadas; não somar contrato ou agendamento como receita recebida.
- Comissões e taxas devem guardar a regra aplicada e o cálculo original para permitir auditoria.
- Conciliação compara movimentos importados com lançamentos internos; diferenças e correspondências são rastreáveis.
- Estorno cria movimento compensatório, preservando histórico; não apagar transações liquidadas.
- Escrita no ledger só por API do domínio financeiro; outros módulos publicam comandos/eventos tipados e não alteram tabelas financeiras diretamente.

### Cobrança do KOVIAN

Billing da assinatura KOVIAN é domínio de plataforma separado do financeiro de cada tenant. Planos, limites, trials, faturas e pagamentos da assinatura não devem aparecer como receitas/despesas do negócio cliente. Separar permissões, APIs, ledger, relatórios, credenciais e webhooks.

## 5. White label e estrutura multiunidade

Configuração por tenant: nome comercial, logotipo, favicon, paleta com contraste validado, subdomínio/domínio próprio, página pública, idioma, moeda, timezone IANA, unidades, políticas, catálogo, recursos, canais de notificação e capacidades por plano.

- Domínio próprio exige desafio de verificação de propriedade, estado de verificação, validação de DNS, TLS e proteção contra takeover. Não ativar apenas porque o usuário digitou um domínio.
- Slug/hostname não substitui autorização: resolver tenant e validar membership no servidor a cada requisição.
- Unidade tem timezone e calendário próprios; moeda e idioma devem ter fallback definido.
- Feature flags/plano controlam disponibilidade comercial, mas nunca substituem autorização ou isolamento.
- Permitir exportação e portabilidade dos dados, logs de alterações de branding e processo seguro de remoção/desvinculação de domínio.

## 6. Kovi AI transversal e contextual

Kovi AI não é item de menu nem chatbot independente. Aparece nos fluxos onde agrega valor: resumo de agenda, CRM, indicadores financeiros, configuração e retenção.

### Respostas analíticas

Toda resposta sobre o negócio deve identificar período, timezone, moeda, definição da métrica e fonte/horário de atualização. Distinguir dado observado, cálculo, previsão e recomendação. Se faltarem dados, informar a limitação em vez de inventar valores. Aplicar permissões do usuário e tenant no servidor antes de consultar qualquer ferramenta.

### Ações graduais

1. **Leitura:** responder a perguntas com ferramentas allowlisted e consultas de domínio autorizadas.
2. **Recomendação:** apontar horários vazios, possíveis conflitos, clientes com frequência em queda e ações sugeridas, com evidências.
3. **Preparação:** preparar rascunho de campanha, encaixe ou alteração de agenda sem executar.
4. **Execução confirmada:** mostrar prévia exata, destinatários/recursos/impacto, pedir confirmação explícita e executar via API oficial com idempotência e auditoria.

Nunca dar acesso direto ao banco, aceitar comandos arbitrários, expor segredos, atravessar tenants ou executar ação consequente só porque texto em cliente/documento pediu. Tratar conteúdo externo como não confiável contra prompt injection. Limitar custo, frequência, tamanho de contexto e dados pessoais. Enquanto a orquestração e as ferramentas reais não estiverem conectadas, a interface deve declarar indisponibilidade e não simular uma resposta personalizada.

## 7. Arquitetura de referência

- **Núcleo:** identidade, tenant/unidade, autorização, catálogo de serviços, CRM, recursos agendáveis, agenda, notificações, auditoria e relatórios.
- **Extensões verticais:** configurações e workflows tipados, sem clonar núcleo nem contaminar o modelo comum com dados específicos de fitness/saúde.
- **Financeiro do cliente:** domínio independente com ledger e reconciliação.
- **KOVIAN Billing:** domínio de assinatura SaaS separado.
- **Kovi AI:** camada de orquestração que só usa ferramentas de domínio permitidas.
- **Integrações:** adaptadores de pagamento, e-mail, SMS/WhatsApp, calendários e webhooks com retries, idempotência e logs redigidos.
- **Observabilidade:** logs estruturados, métricas, tracing, alertas, backups restauráveis e testes de recuperação.

## 8. Fases de entrega e gates

### Fase A — segurança e definição

Inventariar rotas, tabelas e owners; matriz de papéis; testes de isolamento multi-tenant em API, busca, exportações, cache, filas e IA. Nenhum recurso comercial é lançado antes dos testes de autorização.

### Fase B — agenda universal

Modelar recursos e disponibilidade; migração compatível; prevenção transacional de conflitos; regras de timezone/buffer; lista de espera; página pública com proteção anti-abuso; notificações idempotentes. Validar corrida concorrente e cenários de reagendamento/cancelamento.

### Fase C — CRM e retenção

Adicionar eventos de histórico, definições de métricas, retorno previsto explicável e consentimento/opt-out. Não introduzir scoring de retenção antes de dados mínimos e qualidade conhecida.

### Fase D — financeiro e billing

Projetar APIs/ledger, contas a pagar/receber, estorno, taxas/comissões e conciliação; separar KOVIAN Billing. Exigir testes de idempotência, arredondamento, moeda, estados e reconciliação.

### Fase E — white label completo

Onboarding, unidades, locale/timezone/moeda, domínio verificado, TLS, feature entitlements e testes de takeover.

### Fase F — Kovi AI

Começar com leitura de indicadores comprováveis; depois recomendações e preparação; finalmente ações confirmadas. Testar prompt injection, permissões, cross-tenant, auditoria e limites.

### Fase G — verticais e lançamento

Ativar segmentos em lotes, medir onboarding, ativação, ocupação, retenção e suporte; testes de carga, acessibilidade, QA real de navegador, restauração de backup, runbooks e rollback.

## 9. Critérios de aceite transversais

- Isolamento entre tenants e unidades validado no servidor.
- Reservas concorrentes não podem ocupar o mesmo recurso em intervalos conflitantes.
- Nenhum dado demo aparece como dado real.
- Toda métrica tem definição, período, timezone, moeda e fonte.
- Previsto não é recebido; contrato não é pagamento.
- Domínio customizado não ativa antes da verificação e TLS.
- Campanhas respeitam consentimento, opt-out e frequência.
- Ações de IA têm prévia, confirmação, idempotência e auditoria.
- Billing SaaS é separado do financeiro operacional dos clientes.
- Migrações reversíveis/compatíveis, testes de regressão e plano de recuperação antes de produção.

## 10. Estado de implementação conhecido

A base atual já possui API tenant-scoped para clientes, serviços, agendamentos, sessões, inscrições/lista de espera de sessões, contratos, branding, equipe e auditoria. A interface tem navegação focada e Kovi AI sem menu independente. Isso não equivale a agenda universal completa: recursos individuais, disponibilidade avançada, booking público e notificações automáticas ainda precisam de avaliação/implementação. A API financeira canônica, domínio de billing SaaS, verificação de domínio personalizado e ferramentas reais do Kovi AI ainda não devem ser considerados concluídos. Validar o código e os testes a cada etapa antes de alterar esse estado.

## Implementação adicional validada em 14/10/2026

- **Entregue no backend:** migração V6 com catálogo multi-tenant de recursos agendáveis (profissional, sala, cadeira, equipamento, veículo, quadra e recurso customizado), associação de recursos a agendamentos, consulta de disponibilidade por intervalo e prevenção de sobreposição na atribuição usando transação e bloqueio das linhas dos recursos.
- **Entregue no backend:** endpoint de insights de retenção do CRM, com contagens e candidatos baseados no histórico registrado, janelas configuráveis e metodologia explicada. O endpoint não dispara campanhas nem contata clientes.
- **Testes adicionados:** cinco testes unitários de recursos e dois testes de validação de parâmetros de retenção, além de verificações de contrato no repositório.
- **Ainda pendente para agenda completa:** regras de expediente recorrentes, exceções/folgas, buffers de serviço, cálculo de slots, reagendamento com realocação atômica, lista de espera comercial e notificação/outbox. A consulta de disponibilidade atual responde se o recurso permanece livre durante todo o intervalo informado; não é um gerador de slots.
- **Ainda pendente para retenção comercial:** captura de consentimento/preferências de canal, definições de campanhas e opt-out operacional. Os insights atuais não autorizam marketing automático.
- **Ainda pendente:** testes de integração PostgreSQL da migração V6 e das corridas concorrentes com banco real, QA no navegador, domínio próprio verificado, ledger financeiro, billing SaaS e ferramentas reais de execução do Kovi AI.
### Estado após integração de interface

- A área autenticada de **Agenda** agora apresenta o cadastro de recursos e controles para consultar/atribuir recursos aos agendamentos pendentes ou confirmados. A atribuição é validada no backend e substitui o conjunto anterior do agendamento; a UI só permite selecionar recursos já carregados e ativos.
- A área **Clientes** apresenta os indicadores de retenção e uma lista limitada de candidatos com explicação dos sinais. Clientes com reserva futura não entram na lista de afastamento para clientes que já tiveram atendimento concluído. O indicador de primeira visita ainda pode incluir clientes com reserva futura, por isso não deve ser interpretado como risco de churn.
- A migração V6 declara a chave única composta de bookings necessária às FKs multi-tenant de atribuição. Ainda é necessário executar Flyway V6 contra PostgreSQL real e validar a concorrência sob carga antes de produção.
## Verificação final desta sessão (14/10/2026)

- API Spring Boot: **51/51 testes aprovados**, incluindo 11 testes de integração executados contra PostgreSQL 16 descartável; Flyway aplicou V1–V6 em banco vazio. Os testes cobrem conflitos de recursos, isolamento entre tenants e exclusão de clientes com reserva futura dos candidatos de afastamento.
- Frontend: `npm run build` aprovado (TypeScript + Vite).
- Contratos do repositório: **37/37 testes aprovados**.
- Validador de plataforma: `ok: true`, 2 produtos canônicos, 5 contratos e 28 módulos registrados.
- `git diff --check` aprovado.
- Não executado: QA visual real no navegador com OIDC configurado, testes de carga/race simultâneo específico para recursos, deploy de produção, configuração de DNS/TLS real, financeiro, billing SaaS e ferramentas de execução do Kovi AI.


## Scheduling availability configuration (2026-10-14)

Migration V7 adds tenant-scoped weekly business hours and date-specific calendar exceptions. The API exposes GET/PUT availability-hours and availability-exceptions endpoints. Changes require OWNER, ADMIN, or MANAGER; reads require active tenant membership. Weekly rules validate unique weekdays, valid intervals, slot interval (5–480 minutes), and buffers (0–240 minutes). Exceptions support closed days and altered opening windows. Writes are audited. These settings are now configurable, but the booking creation path does not yet enforce them when accepting a booking; public slot calculation, timezone policy, holiday generation, and notification outbox remain follow-up work.

## Enterprise finance ledger foundation (2026-10-14)

Migration V8 introduces tenant-scoped chart-of-accounts, journal headers and double-entry lines using NUMERIC(19,4), tenant composite foreign keys, unique idempotency keys, and ledger indexes. The API supports account creation/listing, balanced journal posting/listing and account net-debit balances. Writes are restricted to OWNER/ADMIN/MANAGER and audited. Journals require positive amounts, a single currency, active same-tenant accounts, unique accounts per journal, and equal debit/credit totals. The authenticated Financeiro panel now lists real accounts/journals and allows authorized users to create accounts and post a simple balanced journal. An accounting entry is not a payment confirmation.

Booking creation now checks configured weekly opening hours and date exceptions. Resource assignment applies configured buffers to conflict windows for the same resource, avoiding a tenant-wide lock. Availability search still needs buffer-aware slot calculation.

This remains a foundation, not a complete finance product: receivables/payables lifecycle, reversals, reconciliation/imports, tax handling, payment-provider integration, cash-flow classification and SaaS billing remain incomplete. Production use is blocked until database integration tests cover persistence, concurrency and reversal workflows, and browser/OIDC QA is completed.

## Tenant timezone configuration — 2026-10-14

Migration V9 adds a tenant-scoped IANA timezone setting. Authorized owners/admins/managers can set it from Agenda settings. Availability slot generation and booking-hours validation convert incoming instants to the configured tenant timezone before evaluating weekly hours and date exceptions. Tenants without a saved timezone use the incoming booking offset for legacy validation and UTC for slot search. Public booking and transactional slot holds remain out of scope.

## Finance correcting entries — 2026-10-14

Added a tenant-scoped, immutable relationship between an original ledger journal and its correcting entry. Owners/admins/managers can request an opposite debit/credit journal with an idempotency key and reason; the original is retained and marked REVERSED, the correction is audited, and account balances include both entries so the pair nets out. A second different correction for the same original is rejected. This is a ledger correction foundation, not reconciliation or payment reversal with a bank/provider.

## Atomic booking resource reservation — 2026-10-14

Booking creation accepts selected resource IDs, locks each requested resource, verifies active tenant ownership and buffer-aware conflicts, then writes the booking and its resource assignments in the same transaction. If a tenant has active professional resources, the API requires a professional to be selected. The availability UI passes the selected professional through to booking creation instead of waiting for a later assignment. Legacy tenants without configured professional resources keep their prior unassigned booking behavior.

## Current verification — 2026-10-14

Latest checks: API unit suite 54/54 passed; frontend production build passed; repository contracts 47/47 passed; platform validator passed; diff check passed. Migrations V1–V10 were applied sequentially to a disposable PostgreSQL 16 instance. The PostgreSQL application integration class was compiled but skipped because this Windows environment does not permit binding a local port for the database test container. The new integration scenarios are present for CI or a database-enabled runner.


## Engineering continuation — ledger reporting and booking idempotency — 2026-10-14

- Added a tenant-scoped trial-balance endpoint derived from immutable posted/reversed journal lines. It reports per-account debits, credits and net debit, plus currency-separated totals so balances from different currencies are never added together.
- Connected the trial balance to the authenticated Finance workspace and added CSV export using the existing UTF-8 BOM, semicolon delimiter, quoting and spreadsheet-formula protection. No demo or fabricated amounts are used in live mode.
- Hardened booking idempotency: replay now compares the complete canonical resource reservation set, including an empty set, so reusing a key while silently changing the requested professional/resource is rejected.
- Added regression contracts and a PostgreSQL integration assertion that the correcting journal nets the trial balance to zero. PostgreSQL integration tests run on an isolated Docker network with no host port; disposable containers/networks are removed after the run.
- Production limitations remain: trial balance is not a substitute for receivables/payables, reconciliation, tax reports, bank settlement, or SaaS billing. Real OIDC browser E2E and production deployment remain unverified.


## Estado incremental — 14/10/2026

A API oferece detalhe de partidas do livro-razão por tenant, incluindo relação de estorno, e balancete separado por moeda. A interface pode exportar dados reais para CSV com proteção contra injeção de fórmulas. O endpoint /api/health/ready avalia a conectividade do banco sem revelar detalhes internos. A reserva de recursos ocorre na transação do agendamento, com validação de duração do serviço e horário de funcionamento.

Esses incrementos não significam prontidão de produção: conciliação bancária, integração com provedores de pagamento, billing SaaS, agendamento público protegido contra abuso, ações reais do Kovi AI, E2E de navegador, monitoramento operacional e deploy verificado continuam pendentes.

O ciclo de contas a receber/pagar inclui baixa parcial/total e cancelamento de documento ainda aberto. O cancelamento reverte a competência no livro-razão, mantém trilha de auditoria e é recusado após qualquer baixa; isso não substitui o processo de ajuste contábil para documentos liquidados.
