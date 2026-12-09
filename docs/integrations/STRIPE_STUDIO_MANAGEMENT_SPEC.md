# KOVIAN 2.0 — Stripe no Studio Management

**Status:** especificação aprovada; implementação de pagamentos online ainda não iniciada.  
**Escopo:** Studio Management do Studio RK. Não altera a cobrança da assinatura do KOVIAN SaaS.

## 1. Decisões aprovadas

- Gateway: Stripe.
- Moeda: seleção manual por cobrança/pacote, BRL ou EUR. Não inferir exclusivamente pelo país do cadastro e não converter valores automaticamente.
- Modelos: pacotes flexíveis (pagamento único) e assinaturas recorrentes.
- Checkout: Stripe Checkout hospedado.
- Métodos: Pix para BRL e métodos elegíveis para EUR, sujeitos à disponibilidade/capacidade real da conta Stripe.
- Faltas: política `always`; ausência consome a aula conforme a regra operacional do Studio.
- Escopo funcional: alunos, pacotes, contratos, agenda/presenças, cobranças e financeiro do Studio.

## 2. Auditoria do estado encontrado

Repositório: `D:\GitHub\kovian`  
Branch: `feat/kovian-private-windows-desktop`  
HEAD: `8bc9f4b8abc4bc363f5ab748555a6cf3448dd009`  
Host: `win-ruan-note` / Windows `RUAN-NOTE`.

O workspace contém muitas alterações locais e arquivos não rastreados de desenvolvimento recente. Nenhum arquivo foi revertido, limpo ou sobrescrito durante a auditoria.

Componentes encontrados:

| Componente | Estado observado |
|---|---|
| `StripeBillingController` | Integração Stripe existente para assinatura do KOVIAN SaaS; não reutilizar como cobrança de alunos |
| `CustomerPaymentController` | Ledger de cobranças e recebimentos manuais; ainda não cria Checkout Sessions |
| `TenantPaymentSettingsController` | Configura provedor; provedores online permanecem pendentes de onboarding/integração |
| `customer_payment_charges` | Ledger provider-neutral com amount_minor, currency, status, idempotência |
| `customer_recurring_subscriptions` | Estrutura de recorrência provider-neutral |
| `tenant_payment_webhook_events` | Deduplicação de eventos por provedor |
| `membership_contracts` | Contratos existentes; criação atual grava status ACTIVE sem depender de pagamento |
| `customer_makeup_credit_entries` | Créditos de reposição, com semântica específica de make-up; não reutilizar como saldo de pacote comercial |
| `finance_journals` | Livro contábil de partidas dobradas, com moeda por lançamento |
| `SecurityConfig` | Webhook Stripe SaaS existente liberado; webhook de cobrança de alunos ainda não existe |

Dependência Maven: Spring Boot 3.5.16, Java 21, JDBC/JPA/Flyway. Não há stripe-java no pom.xml observado; o controlador SaaS usa REST HTTP.

## 3. Arquitetura alvo

### 3.1 Separação de domínios

- `StripeBillingController` permanece responsável somente pela assinatura SaaS do KOVIAN.
- Novo domínio de cobrança do Studio deve usar endpoints, configurações, eventos e metadados próprios.
- O provedor será representado explicitamente como Stripe direto (conta do Studio), sem rotular como Stripe Connect quando não houver Connected Account.
- Segredos Stripe nunca serão gravados em tabelas de domínio nem enviados ao frontend.

### 3.2 Checkout de pacote flexível

1. Usuário autenticado seleciona aluno, pacote/quantidade de aulas, valor e moeda BRL ou EUR.
2. Backend valida aluno, pacote, quantidade, valor, moeda e permissão do operador.
3. Backend persiste intenção/cobrança local com status PENDING e chave idempotente.
4. Backend cria Checkout Session hospedada no Stripe com metadados contendo IDs internos não sensíveis.
5. KOVIAN devolve apenas a URL validada do Checkout.
6. Webhook verificado confirma o pagamento.
7. Em transação local idempotente, cobrança passa a PAID e o pacote é ativado.
8. O ledger de créditos comerciais do pacote deve ser próprio; não reutilizar `customer_makeup_credit_entries`, que representa reposição de aula.
9. Presenças e faltas debitam o saldo do pacote sob lock transacional, com política de falta `always`.

### 3.3 Assinaturas recorrentes

- Checkout Session em `mode=subscription`.
- Persistir a assinatura interna antes de chamar o Stripe, com idempotência.
- Vincular Stripe Customer, Subscription e Checkout Session aos IDs internos.
- Ativar contrato/benefício apenas após evento de pagamento inicial confirmado.
- Eventos de invoice/subscription atualizam estado de recorrência, com proteção contra eventos fora de ordem.
- Cancelamento, inadimplência, reembolso e encerramento não apagam histórico nem créditos já consumidos.

### 3.4 Webhooks e instalação privada Windows

O backend desktop escuta apenas em loopback. Portanto, **não é seguro nem possível depender de um webhook Stripe chamando diretamente a instalação local**.

Arquitetura necessária:
- Endpoint público de webhook em componente cloud controlado pelo KOVIAN.
- Validar assinatura Stripe no endpoint público, limitar tamanho do corpo e persistir evento antes de responder 2xx.
- Encaminhar evento ao desktop por canal autenticado de saída (polling/outbox ou sync assinado), sem abrir porta de entrada no Windows.
- Desktop processa evento idempotentemente e reconcilia com a API Stripe quando necessário.
- Para desenvolvimento local, usar Stripe CLI e endpoint de teste, nunca credenciais live.

Não implementar um webhook público improvisado dentro do perfil desktop.

## 4. Moedas e métodos

- Moeda selecionada manualmente por cobrança: `BRL` ou `EUR`.
- Armazenar dinheiro em unidades menores inteiras (`amount_minor`) e sempre junto da moeda.
- Não somar BRL e EUR em um total sem conversão explícita e taxa/data de referência.
- BRL: oferecer Pix somente se a conta e a configuração Stripe confirmarem elegibilidade; cartão pode ser oferecido conforme suporte.
- EUR: habilitar somente métodos que a conta Stripe possa efetivamente processar para a moeda/país do cliente.
- A aceitação de EUR por uma conta Stripe brasileira, a moeda de liquidação e capacidades de métodos de pagamento devem ser verificadas antes de produção. Não presumir conta europeia nem liquidação em EUR.
- A moeda manual escolhida no KOVIAN não substitui validações de moeda suportada pela conta, do preço e do método.

## 5. Segurança e consistência

- Checkout Session criado exclusivamente no backend.
- Preço/quantidade/intervalo carregados de configuração persistida e validados no servidor; nunca confiar em valores enviados pelo browser.
- Chave idempotente estável por operação; detectar reutilização com payload diferente.
- Webhook: validar HMAC/assinatura Stripe, timestamp e tolerância; não processar payload sem assinatura válida.
- Deduplicar por `(provider_code,event_id)`.
- Validar metadata, moeda, amount_total, payment_status e IDs Stripe contra a cobrança local antes de ativar pacote.
- Não usar redirect de sucesso como confirmação de pagamento.
- Usar transação de banco para atualização de cobrança, ativação do contrato e concessão de créditos.
- Outbox/retentativa para entrega cloud -> desktop.
- Estados distintos para pagamento confirmado, reembolso e liquidação bancária.
- Reembolsos e ajustes financeiros por eventos compensatórios; nunca editar histórico imutável.
- Rate limiting em criação de checkout e proteção contra enumeração de alunos.
- Configuração por ambiente; produção desabilitada por padrão até validação explícita.

## 6. Modelo de dados alvo (a confirmar no desenho da migration)

- Evoluir `customer_payment_charges` com IDs de Checkout Session/Payment Intent, referência ao contrato/pacote, metadados mínimos e controle de reembolso.
- Evoluir `customer_recurring_subscriptions` com IDs de Checkout Session/Stripe Customer, referência ao contrato e timestamp do último evento aplicado.
- Criar ledger comercial de créditos de pacote, append-only, separado de make-up credits.
- Criar outbox/recepção de eventos cloud-to-desktop, com deduplicação e tentativas.
- Garantir RLS, índices, FKs tenant-scoped e grants para runtime em toda tabela nova.
- Não modificar migrations já aplicadas; adicionar nova migration versionada após V38.

## 7. Fases de implementação

1. **Fundação:** migration aditiva, provider Stripe direto, configuração por ambiente e DTOs validados.
2. **Checkout avulso:** Checkout Session para pacote flexível; persistência e idempotência.
3. **Webhook seguro:** endpoint cloud, assinatura, deduplicação, reconciliação e entrega ao desktop.
4. **Créditos e presença:** ativação transacional do pacote e consumo em presença/falta `always`.
5. **Recorrência:** Checkout subscription, invoice events, inadimplência e cancelamento.
6. **Financeiro:** lançamentos por moeda e relatórios separados BRL/EUR.
7. **Interface:** seleção manual de moeda, link de checkout, estados e histórico.
8. **Homologação:** testes Stripe test mode, webhook replay, concorrência, reembolso, offline e update desktop.

## 8. Critérios de aceite

- Não altera fluxo de cobrança SaaS existente.
- Não ativa contrato/pacote por redirect de sucesso.
- Evento repetido não duplica crédito nem receita.
- Evento atrasado não regride status mais recente.
- Pacote não é ativado com valor/moeda/cliente divergente.
- Faltas consomem créditos conforme regra `always`.
- Saldo de aulas não pode ficar negativo sob concorrência.
- BRL e EUR permanecem separados nos relatórios.
- Desktop não expõe endpoint público.
- Nenhum segredo Stripe aparece em logs, respostas ou frontend.
- Todos os testes unitários, integração de banco e contratos frontend passam.

## 9. Bloqueios antes de live

1. Confirmar país legal da conta Stripe conectada, `charges_enabled`, capacidades e moedas de liquidação.
2. Confirmar elegibilidade real de Pix e de cobrança em EUR para a conta.
3. Definir/validar o endpoint cloud público e o mecanismo de entrega segura ao desktop.
4. Provisionar chaves e webhook secret por canal seguro; nunca colar segredos no chat.
5. Testar tudo em Stripe test mode antes de habilitar live.

## 10. Estado de validação

- Auditoria do Git, branch, HEAD e workspace executada.
- Baseline da suíte API executada com `apps/api/mvnw.cmd -q test`: exit code 0.
- Nenhuma migration foi aplicada e nenhuma cobrança real foi criada.
- Esta especificação não afirma que a integração online já esteja implementada.


## 11. Complemento validado na documentação Stripe

- Pix é apresentado em BRL e para clientes localizados no Brasil. A elegibilidade depende do país da conta comercial, categoria/MCC e habilitação no Dashboard.
- Para contas domiciliadas no Brasil, Pix aceita pagamentos avulsos com liquidação em BRL. Pix Automático não está disponível para empresas domiciliadas no Brasil; portanto, a recorrência brasileira deve usar cartão ou outro método recorrente elegível, não Pix Automático.
- Contas domiciliadas em Portugal podem ter Pix habilitado para clientes brasileiros, mas isso não transforma Pix em método para clientes portugueses.
- Cartões aceitam a maioria das moedas, incluindo EUR, mas a moeda de apresentação não garante liquidação em EUR. A liquidação depende das contas bancárias/moedas de liquidação configuradas e da localização da conta Stripe.
- Checkout com métodos dinâmicos pode exibir somente métodos elegíveis para a combinação de conta, cliente, moeda e modalidade.
- Não ativar Pix ou EUR em produção apenas por seleção manual no KOVIAN; validar no Dashboard e em test mode a combinação exata.

Referências Stripe consultadas:
- https://docs.stripe.com/payments/pix
- https://docs.stripe.com/payments/payment-methods/payment-method-support
- https://docs.stripe.com/currencies
