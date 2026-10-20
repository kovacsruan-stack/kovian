# KOVIAN · Evolução da Experiência do Cliente e Portal do Aluno

Plano estratégico de engenharia e produto para transformar o Portal do Cliente do KOVIAN em uma experiência mobile touch-first de alto padrão para negócios de serviços, com fluxo guiado de agendamento e reposição inteligente de créditos.

### User Review & Critical Decisions

> [!IMPORTANT]
> **Decisões Estratégicas Confirmadas pelo Usuário**:
> - **Prioridade Central**: Experiência completa do cliente e portal do aluno/cliente (mobile-first, fluido e intuitivo).
> - **Nicho Principal**: Negócios de serviços com agendamento em geral (estúdios, clínicas, consultórios, aulas e atendimentos recorrentes).
> - **Diferencial Imediato**: Fluxo guiado em etapas para agendar sessões utilizando créditos de reposição acumulados de cancelamentos prévios.

---

### 1. Overview & Core Concept

- **O que resolve**: Clientes de serviços com agendamento frequentemente perdem sessões por imprevistos e enfrentam atritos para remarcar. O KOVIAN unifica a visualização de horários, política de faltas, saldo de créditos de reposição e reagendamento autônomo sem intervenção manual da recepção.
- **Público-alvo**: Alunos, pacientes e clientes de estabelecimentos prestadores de serviço (estúdios, personal trainers, clínicas de fisioterapia/estética e bem-estar).
- **Proposta de Valor**: Elimina o vaivém de mensagens no WhatsApp para remarcação, garante transparência no saldo de reposições e fideliza o cliente com interface rápida e acessível diretamente no celular.

---

### 2. User Experience & Visual Design

#### A. Fluxos Principais do Usuário

1. **Visão Geral e Próximos Passos (Início)**:
   - Card hero com saudação personalizada, badge do estabelecimento e destaque imediato do **próximo atendimento agendado** (data, horário, profissional e botão de adicionar ao calendário).
   - Card rápido de **Saldo de Créditos de Reposição** com botão direto "Usar Crédito para Agendar".
   - Acesso rápido por WhatsApp com o profissional responsável em um toque.

2. **Fluxo Guiado de Agendamento com Crédito de Reposição (Wizard em 3 Passos)**:
   - **Passo 1 (Serviço & Crédito)**: Seleção do serviço elegível e confirmação do débito do crédito (mostra saldo atual e saldo pós-agendamento).
   - **Passo 2 (Data & Horário)**: Calendário interativo touch-first com dias disponíveis e grade de horários abertos do profissional.
   - **Passo 3 (Confirmação Imediata)**: Resumo da reserva, regras de cancelamento da empresa e confirmação atômica sem pagamento adicional.

3. **Cancelamento com Garantia de Crédito Automático**:
   - Quando o cliente cancela uma sessão com antecedência mínima permitida pela empresa (ex: 2h ou 24h), o sistema credita imediatamente 1 crédito de reposição e exibe confirmação visual de crédito concedido.

4. **Navegação Mobile Touch-First Ergonomicamente Otimizada**:
   - Barra inferior fixa (Bottom Navigation) no mobile com 4 destinos principais: *Início*, *Agenda*, *Reposições*, *Perfil*.
   - Área de toque ampliada ($\ge 44\text{px}$) e visualização de extrato financeiro sem ruído técnico.

#### B. Identidade Visual e Tokens

- **Paleta de Cores**:
  - `Canva Neutro (60%)`: Branco `#ffffff` e cinza sutil `#f8fafc`.
  - `Superfícies Estruturais (30%)`: Cards brancos com bordas hairline `#eef0f5` e sombras suaves `rgba(15, 23, 42, 0.04)`.
  - `Acentos de Ação (10%)`: Verde Teal KOVIAN `#008F78` (primário), `#006B5B` (hover/active), fundo suave `#E6FBF4`.
- **Tipografia**:
  - Display & Títulos: Semibold/Bold com proporção balanceada e `text-wrap: balance`.
  - Dados & Horários: Numerais tabulares (`tabular-nums`) para datas e valores.
- **Microinterações**:
  - Transições suaves $\le 180\text{ms}$, feedback tátil em botões e zero pills estáticas redundantes.

---

### 3. Key Product Decisions & Trade-Offs

- **Decisão 1: Agendamento Atômico de Reposição sem Cobrança**:
  - *Abordagem*: Consumir o crédito diretamente no backend durante a reserva, debitando o saldo no ledger auditável e associando o `credit_entry_id` ao agendamento.
  - *Motivo*: Evita reservas fantasmas e garante que o cliente utilize apenas créditos válidos dentro do prazo estipulado pela empresa.
- **Decisão 2: Experiência Mobile-First Responsiva**:
  - *Abordagem*: O portal adapta-se dinamicamente: em telas de celular comporta-se como aplicativo nativo (tabs inferiores, botões cheios no rodapé); no desktop expande-se em painel modular com navegação lateral/superior harmoniosa.
  - *Motivo*: Mais de 80% dos clientes finais de serviços acessam a plataforma pelo smartphone.
- **Decisão 3: Transparência Absoluta nos Termos de Reposição**:
  - *Abordagem*: Exibir regras de antecedência de forma clara antes do cancelamento, prevenindo atritos entre cliente e estabelecimento.

---

### 4. Technical Architecture & Data Strategy

```
┌────────────────────────────────────────────────────────────────────────┐
│                        PORTAL DO CLIENTE (WEB/PWA)                     │
│                                                                        │
│  ┌────────────────────┐  ┌────────────────────┐  ┌──────────────────┐  │
│  │   Visão Início     │  │  Agenda & Próximas │  │ Extrato Créditos │  │
│  │ (Próxima Sessão)   │  │    Atendimentos    │  │   & Reposições   │  │
│  └─────────┬──────────┘  └─────────┬──────────┘  └────────┬─────────┘  │
│            │                       │                      │            │
│            └───────────────────────┼──────────────────────┘            │
│                                    ▼                                   │
│                 ┌──────────────────────────────────────┐               │
│                 │ Wizard Guiado: Agendar com Reposição │               │
│                 │ 1. Serviço  -> 2. Horário -> 3. Conf │               │
│                 └──────────────────┬───────────────────┘               │
└────────────────────────────────────┼───────────────────────────────────┘
                                     │ Chamadas Autenticadas (Bearer Token / Cookie)
                                     ▼
┌────────────────────────────────────────────────────────────────────────┐
│                        BACKEND API (SPRING BOOT)                       │
│                                                                        │
│  ┌────────────────────────┐  ┌───────────────────────────────────────┐ │
│  │ CustomerPortalControl. │  │        MakeupCreditController         │ │
│  │   /api/customer/portal │  │     /api/tenants/{slug}/credits       │ │
│  └───────────┬────────────┘  └──────────────────┬────────────────────┘ │
│              │                                  │                      │
│              ▼                                  ▼                      │
│  ┌────────────────────────┐  ┌───────────────────────────────────────┐ │
│  │ Universal Availability │  │     Makeup Credit Ledger Engine       │ │
│  │  Sessões & Profissionais│  │   Reserva, Baixa e Reversão Segura   │ │
│  └───────────┬────────────┘  └──────────────────┬────────────────────┘ │
└──────────────┼──────────────────────────────────┼──────────────────────┘
               ▼                                  ▼
┌────────────────────────────────────────────────────────────────────────┐
│                 POSTGRESQL (SCHEMA TRANSACIONAL AUDITADO)              │
│                                                                        │
│  • scheduled_sessions      (sessões com status e id_cliente)           │
│  • customer_makeup_credits (saldo e lançamentos de crédito no ledger)  │
│  • tenant_public_booking_settings (políticas e antecedência mínima)    │
└────────────────────────────────────────────────────────────────────────┘
```

---

### 5. Próximos Passos de Execução

1. **Sprint 1 (Imediata)**: Integrar o modal guiado de agendamento por crédito de reposição no `CustomerDashboardPage.tsx`.
2. **Sprint 2**: Adicionar a barra inferior de navegação móvel (Bottom Nav) com ergonomia de toque e alternância fluida de abas.
3. **Sprint 3**: Aprimorar o cancelamento com cálculo em tempo real de elegibilidade para reposição e emissão automática do comprovante.
4. **Sprint 4**: Testes automatizados e verificação de não-regressão em toda a suíte.
