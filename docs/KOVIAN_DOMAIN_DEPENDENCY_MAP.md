# KOVIAN 2.0 — Mapa de Dependências entre Domínios
## Studio RK | Arquitetura de Relações e Integridade Referencial

**Documento:** `docs/KOVIAN_DOMAIN_DEPENDENCY_MAP.md`  
**Data da Versão:** 09 de Novembro de 2026  
**Status:** **AUDITADO E VALIDADO**  
**Ponto Focal:** Identidade Canônica Centrada em `public.customers` (`id UUID`) com chave composta `(tenant_id, customer_id)`

---

## 1. VISÃO GERAL DAS RELAÇÕES ENTRE DOMÍNIOS

O diagrama abaixo ilustra como os 13 domínios se relacionam, evidenciando o papel de `Customer` como entidade nuclear da plataforma:

```mermaid
flowchart TD
    Tenant[("Tenant (Studio RK)")] --> Customer["Customer (public.customers)"]
    
    Customer -->|Matrícula / Vínculo| Membership["Membership (membership_contracts)"]
    Customer -->|Horários / Check-in| Scheduling["Scheduling (session_enrollments, bookings)"]
    Customer -->|Lançamentos / Cobranças| Finance["Finance (finance_documents, charges)"]
    Customer -->|Fichas / Séries / Sessões| Trainer["Trainer (trainer_workouts, sessions)"]
    Customer -->|Anamnese / Dobras / Perímetros| Assessment["Assessment (trainer_assessments, anamnesis)"]
    Customer -->|Perfil / Hábitos / Dietas| Nutrition["Nutrition (trainer_nutrition_profiles, plans)"]
    Customer -->|Conversas / Disparos| Communication["Communication (whatsapp_conversations)"]
    
    Assessment -->|Dados Antropométricos| AI["KOVIAN IA & Analytics"]
    Scheduling -->|Taxas de Presença| AI
    Trainer -->|Aderência às Cargas| AI
    
    AI -->|Recomendações Supervisionadas| Trainer
    AI -->|Triagem de Risco| Customer
    AI -->|Métricas Consolidadas| Reporting["Reporting (Relatórios A4 Studio RK)"]
    
    subgraph SupportLayers ["Camadas de Suporte & Plataforma"]
        Desktop["Desktop (Runtime, Vault, Auto-Update)"]
        Shared["Shared (Segurança, Contexto RLS, Aspect)"]
        Integration["Integration (MCP Server, Evolution API, MFIT)"]
    end
    
    Shared --> Tenant
    Communication --> Integration
    Trainer --> Integration
```

---

## 2. MATRIZ DE ENTIDADES CANÔNICAS E FONTES ÚNICAS DA VERDADE (SSOT)

| Domínio | Entidade Canônica | Tabela Primária | Chave Primária | Identificador de Negócio |
|---|---|---|---|---|
| **Customer** | Aluno | `public.customers` | `id UUID` | `(tenant_id, id)` |
| **Scheduling** | Turma / Sessão | `public.scheduled_sessions` | `id UUID` | `(tenant_id, id)` |
| **Membership** | Contrato de Aluno | `public.membership_contracts` | `id UUID` | `(tenant_id, id)` |
| **Finance** | Documento / Fatura | `public.finance_documents` | `id UUID` | `(tenant_id, id)` |
| **Trainer** | Ficha de Treino | `public.trainer_workout_plans` | `id UUID` | `(tenant_id, id)` |
| **Assessment** | Avaliação Física | `public.trainer_physical_assessments` | `id UUID` | `(tenant_id, id)` |
| **Assessment** | Anamnese Inicial | `public.trainer_anamnesis` | `id UUID` | `(tenant_id, customer_id)` |
| **Nutrition** | Perfil Nutricional | `public.trainer_nutrition_profiles` | `id UUID` | `(tenant_id, customer_id)` |
| **Nutrition** | Plano Nutricional | `public.trainer_nutrition_plans` | `id UUID` | `(tenant_id, id)` |
| **Communication** | Conversa WhatsApp | `public.whatsapp_conversations` | `id UUID` | `(tenant_id, id)` |
| **AI** | Recomendação de Treino | `public.trainer_ai_recommendations` | `id UUID` | `(tenant_id, id)` |

---

## 3. INTEGRIDADE REFERENCIAL E CHAVES ESTRANGEIRAS

Todas as tabelas satélites mantêm integridade referencial intransigente através de chaves estrangeiras compostas para prevenir qualquer possibilidade de vazamento multi-tenant:

### 3.1 Vínculos de Customer
```sql
-- Exemplo 1: Avaliações Físicas
CONSTRAINT fk_trainer_assessments_customer FOREIGN KEY (tenant_id, customer_id)
    REFERENCES public.customers(tenant_id, id) ON DELETE CASCADE;

-- Exemplo 2: Perfil Nutricional
CONSTRAINT fk_trainer_nutrition_profile_customer FOREIGN KEY (tenant_id, customer_id)
    REFERENCES public.customers(tenant_id, id) ON DELETE CASCADE;

-- Exemplo 3: Anamnese Inicial
CONSTRAINT fk_trainer_anamnesis_customer FOREIGN KEY (tenant_id, customer_id)
    REFERENCES public.customers(tenant_id, id) ON DELETE CASCADE;

-- Exemplo 4: Recomendações de IA
CONSTRAINT fk_trainer_ai_recs_customer FOREIGN KEY (tenant_id, customer_id)
    REFERENCES public.customers(tenant_id, id) ON DELETE CASCADE;
```

---

## 4. ANÁLISE DE DEPENDÊNCIAS CIRCULARES E PONTOS DE ACOPLAMENTO

### 4.1 Inexistência de Dependências Circulares no Banco de Dados
A auditoria estrutural do Flyway (`V1` a `V42`) comprovou que a árvore de dependências do banco é estritamente **acíclica**:
$$\text{Tenants} \longrightarrow \text{Customers} \longrightarrow \begin{cases} \text{Memberships} \\ \text{Scheduled Sessions} \longrightarrow \text{Enrollments} \\ \text{Workouts} \longrightarrow \text{Sessions} \\ \text{Assessments / Anamnesis} \\ \text{Nutrition Profiles} \longrightarrow \text{Plan Versions} \\ \text{WhatsApp Conversations} \longrightarrow \text{Messages} \end{cases}$$

### 4.2 Pontos de Acoplamento em Nível de Aplicação
1. **Customer $\longleftrightarrow$ Scheduling**:
   - `Scheduling` depende de `Customer` para validar que o aluno está ativo antes de permitir check-in em turmas.
   - Ponto de atenção: O cancelamento de um aluno no domínio `Customer` precisa cancelar agendamentos futuros pendentes.
2. **Scheduling $\longleftrightarrow$ Membership**:
   - O agendamento de sessões consulta o contrato ativo do aluno para checar o limite mensal de aulas (`monthly_class_target` adicionado na migration V32).
   - Fonte da verdade dos créditos: `public.customer_makeup_credits` e `public.membership_contracts`.
3. **Assessment $\longleftrightarrow$ AI $\longleftrightarrow$ Trainer**:
   - A IA consome o histórico de avaliações e check-ins para gerar propostas de treino.
   - A recomendação aprovada pelo treinador atualiza o plano ativo no domínio `Trainer`.
   - Desacoplamento garantido: A IA não escreve diretamente na tabela de treinos; ela emite um registro em `trainer_ai_recommendations` com status `PENDING`. O serviço `TrainerRecommendationService` realiza a transição após a confirmação explícita do operador.

---

## 5. IMPACTO NO PROJETO DO ALUNO 360°

A arquitetura atual facilita a implementação da ficha única do aluno:
* **Zero Duplicidade de Cadastro**: Não é necessário reconciliar dados ou unificar CPFs entre sistemas paralelos, pois o identificador `customerId` é o mesmo UUID em 100% das tabelas.
* **Agregação Direta via ID**: Um serviço agregador (`Student360Service`) pode consultar os repositórios de cada domínio usando consultas simples parametrizadas por `WHERE tenant_id = ? AND customer_id = ?`.
* **Isolamento de Falhas**: Se o serviço de WhatsApp estiver indisponível ou a integração MCP não responder, as abas de Perfil, Treino, Avaliações e Financeiro continuam operando normalmente sem interrupção.
