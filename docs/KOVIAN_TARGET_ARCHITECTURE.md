# KOVIAN 2.0 — Arquitetura Alvo e Manual Técnico Consolidado
## Edição Privada Windows Desktop | Studio RK

**Documento:** `docs/KOVIAN_TARGET_ARCHITECTURE.md`  
**Data da Versão:** 09 de Novembro de 2026  
**Status:** **APROVADO / BASELINE ATIVA**  
**Padrão Arquitetural:** Monólito Modular com Clean Architecture, SOLID e Fail-Closed Security  
**Escopo:** Aplicação Privada Windows Desktop do **Studio RK** (sem exposição pública SaaS multi-tenant)

---

## 1. VISÃO GERAL E DIRETRIZES ESTRATÉGICAS

O **KOVIAN 2.0** é uma plataforma integrada de gestão operacional, inteligência esportiva e acompanhamento longitudinal desenvolvida especificamente para o **Studio RK**.

### 1.1 Princípios Inegociáveis
1. **Monólito Modular**: Um único processo de backend Spring Boot com domínios desacoplados e fronteiras bem definidas. Zero microserviços nesta fase.
2. **Single Source of Truth**: A base PostgreSQL 16 local/privada é a fonte canônica e imutável para todas as entidades transacionais.
3. **Identidade Centralizada do Aluno**: Toda a plataforma orbita a entidade `public.customers` (`id UUID`), eliminando cadastros paralelos ou silos de dados.
4. **Governança Humana Obrigatória (Human-in-the-Loop)**: A Inteligência Artificial (KOVI IA / Treinador Ruan IA) prepara recomendações estruturadas, análises e minutas. **Nenhum treino, plano nutricional ou lançamento financeiro é alterado autonomamente pela IA**.
5. **Fail-Closed Security**: Se o contexto de tenant, a assinatura criptográfica (Ed25519 Minisign), o token de autenticação ou as regras de integridade falharem, o sistema bloqueia imediatamente o acesso.

---

## 2. CAMADAS ARQUITETURAIS (CLEAN ARCHITECTURE)

```mermaid
flowchart TD
    subgraph Presentation ["1. Presentation Layer"]
        Tauri["Tauri 2 (Rust Shell + Webview2)"]
        ReactUI["React 18 + Vite 6 + TypeScript (Studio RK UI)"]
        PublicWeb["PublicAssessmentPage.tsx (Aluno Sem Login)"]
        Bridge["desktopBridge.ts (Loopback Auth + Headers)"]
        ReactUI --> Bridge
        PublicWeb --> Bridge
        Tauri --> Bridge
    end

    subgraph Application ["2. Application Layer"]
        SecFilters["Security Filters: LoopbackToken, RateLimiter, CORS"]
        TenantAspect["@TenantScoped Aspect (set_config kovian.tenant_id)"]
        Controllers["Controllers REST (44 Controllers, 245 Endpoints)"]
        Services["Domain Services & Orchestrators (Student360Service, KovianAiService)"]
        Bridge --> SecFilters
        SecFilters --> Controllers
        Controllers --> TenantAspect
        TenantAspect --> Services
    end

    subgraph Domain ["3. Domain Layer (Puro, sem Frameworks)"]
        Entities["Entidades de Domínio & Value Objects"]
        Rules["Regras de Negócio, Validadores & Motores Determinísticos"]
        StateMachines["Máquinas de Estado (Recomendações, Contratos, Assinaturas)"]
        Services --> Entities
        Services --> Rules
        Services --> StateMachines
    end

    subgraph Infrastructure ["4. Infrastructure Layer"]
        Flyway["Flyway Migrations (V1 a V42)"]
        Postgres["PostgreSQL 16 com FORCE ROW LEVEL SECURITY"]
        Vault["Windows DPAPI Vault (CurrentUser)"]
        Outbox["Transactional Outbox (WhatsApp, Offline Sync)"]
        ExternalAdapters["Adaptadores Externos (Evolution API v2, MFIT)"]
        Services --> Postgres
        Services --> Vault
        Services --> Outbox
        Services --> ExternalAdapters
    end
```

### 2.1 Responsabilidades por Camada
* **Presentation**: Interface de usuário desktop (Tauri 2 / React) e páginas públicas isoladas para coleta de dados de alunos via tokens seguros. Comunica-se com o backend via HTTP local autenticado (`127.0.0.1:18741`) com tokens transitórios de loopback.
* **Application**: Coordena os casos de uso, valida permissões do operador, aplica o aspecto transacional de tenant (`@TenantScoped`) e compõe as respostas para o frontend.
* **Domain**: Contém as regras de negócio puras (ex.: `PhysicalEvolutionAnalyticsEngine`), cálculo determinístico de métricas de evolução, validação de transições de status e limites éticos de atuação.
* **Infrastructure**: Acesso a banco de dados, migrações Flyway, cofre criptográfico Windows DPAPI para tokens e chaves privadas, geração e validação de assinaturas Minisign, e comunicação HTTP resiliente com serviços auxiliares.

---

## 3. DOMÍNIOS FUNCIONAIS E RESPONSABILIDADES

O backend é organizado em **13 domínios funcionais coesos**:

| # | Domínio | Pacote Principal | Responsabilidade Primária |
|---|---|---|---|
| 1 | **Customer** | `com.kovian.api.customer` | Cadastro canônico de alunos, dependentes, responsáveis, contatos e consentimentos LGPD. |
| 2 | **Scheduling** | `com.kovian.api.scheduling`, `booking` | Grade de horários, turmas do Studio RK, capacidade máxima, agendamentos e lista de espera. |
| 3 | **Membership** | `com.kovian.api.membership` | Planos contratados pelos alunos, créditos de aulas, regras de renovação e reposições. |
| 4 | **Finance** | `com.kovian.api.finance`, `billing` | Contabilidade por partidas dobradas (`ledger`), contas a pagar/receber, baixas contábeis auditadas. |
| 5 | **Trainer** | `com.kovian.api.trainer` | Prescrição esportiva, fichas de treino ativas, catálogo de exercícios e sessões realizadas. |
| 6 | **Assessment** | `com.kovian.api.trainer` | Anamnese inicial, avaliações físicas completas (Pollock) e acompanhamento quinzenal. |
| 7 | **Nutrition** | `com.kovian.api.trainer` | Perfis alimentares, histórico de planos nutricionais e registro de validação externa (CRN). |
| 8 | **Communication** | `com.kovian.api.whatsapp` | Gestão de instâncias WhatsApp, mensagens, outbox transacional e webhooks da Evolution API. |
| 9 | **Reporting** | `com.kovian.api.trainer`, `crm` | Indicadores de assiduidade, retenção, relatórios comparativos e layouts A4 para impressão Studio RK. |
| 10 | **AI** | `com.kovian.api.trainer`, `ai`, `kovi` | Motor analítico determinístico, geração de sugestões estruturadas e governança de aprovação. |
| 11 | **Integration** | `com.kovian.api.trainer.mcp`, `mcp` | Servidor e clientes Model Context Protocol (MCP) para integração segura com ferramentas locais. |
| 12 | **Desktop** | `com.kovian.api.desktop`, `updater` | Ciclo de vida da aplicação Windows, cofre DPAPI, monitoramento de saúde e Auto-Updater. |
| 13 | **Shared** | `com.kovian.api.security`, `tenant` | Contexto de segurança, filtro de loopback, contexto de tenant RLS, auditoria e tratamento de exceções. |

---

## 4. FLUXO DE AUTENTICAÇÃO, AUTORIZAÇÃO E ISOLAMENTO MULTI-TENANT

### 4.1 Autenticação em Duplo Modo
1. **Modo Desktop Privado (Studio RK)**:
   - O executável Tauri inicializa o backend Spring Boot localmente na porta `127.0.0.1:18741`.
   - Gera um token de sessão de loopback efêmero e não compartilhável.
   - O frontend envia este token no cabeçalho `X-Desktop-Loopback-Token`. O `DesktopLocalAuthenticationFilter` valida a autenticidade e estabelece a identidade administrativa local.
2. **Modo Web / OIDC (Homologação e Remoto)**:
   - Suporte a tokens JWT emitidos pelo provedor OIDC configurado, validados por `JwtAuthenticationToken`.
3. **Formulários Públicos Sem Login do Aluno**:
   - Rotas em `/api/public/assessment-forms/{rawToken}` são liberadas de autenticação do operador.
   - O acesso é autenticado exclusivamente pelo hash SHA-256 do token temporário de uso único, com expiração estrita e consumo atômico.

### 4.2 Isolamento de Banco via FORCE ROW LEVEL SECURITY (RLS)
* Todas as tabelas de negócio do PostgreSQL possuem `ENABLE ROW LEVEL SECURITY` e `FORCE ROW LEVEL SECURITY`.
* Antes de executar qualquer instrução SQL, o aspecto `@TenantScoped` executa:
  ```sql
  SELECT set_config('kovian.tenant_id', :tenantId, true);
  ```
* As políticas de segurança no banco rejeitam fail-open:
  ```sql
  CREATE POLICY tenant_isolation_policy ON public.trainer_anamnesis
      FOR ALL
      USING (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid)
      WITH CHECK (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid);
  ```

---

## 5. PERSISTÊNCIA, BANCO DE DADOS E EVOLUÇÃO VIA FLYWAY

* **Banco Canônico**: PostgreSQL 16.
* **Controle de Versão do Esquema**: Flyway com migrações incrementais estritamente aditivas (`V1` a `V42`).
* **Princípio Expand-and-Contract**: Nenhuma migration remove colunas ou tabelas ativas sem ciclo de depreciação.
* **Integridade Referencial**: Chaves estrangeiras compostas `(tenant_id, customer_id)` garantem que registros filhos nunca pertençam a outro tenant.

---

## 6. IA E GOVERNANÇA HUMANA (HUMAN-IN-THE-LOOP)

A camada de inteligência do KOVIAN 2.0 segue três pilares rígidos:

1. **Separação entre Cálculo Numérico e Processamento de Linguagem**:
   - Cálculos de deltas de peso, IMC, circunferências corporais, percentuais de frequência e triagem de risco (`URGENT`, `HIGH`, `MEDIUM`, `NORMAL`) são executados no código Java determinístico ([`PhysicalEvolutionAnalyticsEngine.java`](file:///D:/GitHub/kovian/apps/api/src/main/java/com/kovian/api/trainer/PhysicalEvolutionAnalyticsEngine.java)).
   - O LLM nunca faz contas nem decide limites médicos.
2. **Minimização de Dados (LGPD)**:
   - Nenhum dado pessoal identificável sensível (CPF, documentos, senhas) é repassado ao provedor de IA.
   - A IA recebe dados anonimizados agregados (ex.: "Aluno sexo M, 32 anos, objetivo hipertrofia, variação peso -1.5kg, queixa de dor lombar").
3. **Máquina de Estados de Aprovação**:
   - Sugestões de treino nascem como `PENDING`.
   - Transições válidas:
     $$\text{PENDING} \longrightarrow \begin{cases} \text{APPROVED} \\ \text{EDITED\_AND\_APPROVED} \\ \text{REJECTED} \end{cases} \longrightarrow \text{APPLIED}$$
   - Toda transição exige a identificação do treinador responsável (`membership_id`) e data/hora (`decided_at`).

---

## 7. RESILIÊNCIA OFFLINE E ATUALIZAÇÃO SEGURA

* **Cofre de Credenciais**: `WindowsDpapiCredentialVault` utiliza a API do Windows DPAPI com proteção no escopo `CurrentUser` para proteger chaves e senhas locais.
* **Auto-Update Criptográfico**:
  - Binários desktop assinados com chave privada Minisign Ed25519.
  - O manifest de release exige validação de hash SHA-256 e assinatura criptográfica antes de aplicar updates.
  - Proteção anti-downgrade via validação estrita de SemVer 2.0.0.
* **Backup de Segurança**: Utilitários de snapshot com criptografia simétrica AES-256-GCM.

---

## 8. ESTRATÉGIA DE TESTES E QUALIDADE

A validação do sistema baseia-se em 4 níveis complementares:
1. **Testes Contratuais Full-Stack (Node.js Test Runner)**: 316 testes cobrindo contratos de API, isolamento RLS em migrações, navegação, UX Studio RK e autenticação.
2. **Testes de Integração e Unidade Backend (JUnit 5 / Spring Boot Test)**: 291 testes validando regras de negócio, atomicidade de tokens, analytics determinístico e concorrência.
3. **Verificação de Compilação Estática (TypeScript + Vite)**: Verificação estrita de tipos com `tsc -b && vite build`.
4. **Homologação E2E de Instaladores**: Validação de empacotamento MSI/NSIS e verificação de assinatura Ed25519.
