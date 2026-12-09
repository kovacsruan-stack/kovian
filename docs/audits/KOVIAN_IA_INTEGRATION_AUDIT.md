# KOVIAN 2.0 — Auditoria da Camada de Inteligência e Integrações
## Studio RK | Avaliação Técnica dos Motores de IA, MFIT, MCP e WhatsApp

**Documento:** `docs/audits/KOVIAN_IA_INTEGRATION_AUDIT.md`  
**Data da Auditoria:** 09 de Novembro de 2026  
**Status da Auditoria:** **AUDITADO E HOMOLOGADO EM AMBIENTE DE TESTE**  
**Diretriz Central:** Transparência radical: nenhuma integração externa é declarada como em produção sem comprovação de testes reais com dados de produção autorizados.

---

## 1. MATRIZ DE COMPONENTES DE INTELIGÊNCIA E INTEGRAÇÃO

| Componente | Classe / Módulo | Finalidade Primária | Provedor / Protocolo | Estado Operacional |
|---|---|---|---|---|
| **Motor de Analytics** | `PhysicalEvolutionAnalyticsEngine` | Cálculos matemáticos determinísticos de deltas, IMC, medidas e triagem de atenção | Algoritmo Java puro | `HOMOLOGATED` |
| **KOVIAN IA Evolução** | `KovianAiPhysicalEvolutionService` | Análise longitudinal, triagem e recomendações estruturadas (10 campos) | LLM Provider Interface / Mock seguro | `HOMOLOGATED` (Mock / Lab) |
| **Treinador Ruan IA** | `HybridAiRouterService` | Roteamento de IA para fichas de treino com anonimização de PII | Fallback local / OpenAI / Anthropic | `TESTED` (Roteador e PII) |
| **Nutrição Inteligente** | `TrainerModuleController`, `V42` | Análise nutricional e estruturação de minutas para revisão profissional | LLM estruturado com trava CRN | `TESTED` (Governança) |
| **Governança Humana** | `TrainerRecommendationService` | Máquina de estados estrita: PENDING $\rightarrow$ APPROVED $\rightarrow$ APPLIED | State Machine com auditoria | `HOMOLOGATED` |
| **Conector MFIT** | `MfitIntegrationAdapterService` | Catálogo de 18 capacidades e conciliação de treinos/exercícios | Adaptador HTTP REST | `TESTED` (Modo Preview) |
| **Servidor / Cliente MCP** | `McpConnectionManager`, `mcp` | Protocolo Model Context Protocol para expor ferramentas seguras | JSON-RPC local via stdio/HTTP | `TESTED` (Local Tooling) |
| **WhatsApp Evolution** | `EvolutionApiClient`, `WhatsAppService` | Gestão de instâncias, envio de links e conversas via outbox | Evolution API v2 | `TESTED` (Modo Simulação) |

---

## 2. AUDITORIA DETALHADA POR COMPONENTE

### 2.1 Motor Determinístico de Analytics (`PhysicalEvolutionAnalyticsEngine.java`)
* **Implementação:** Classe estática sem dependência de frameworks externos ou LLMs.
* **Cálculos Auditados:**
  - Delta de peso absoluto (kg) e percentual (%) com `RoundingMode.HALF_UP`.
  - Delta de 5 circunferências corporais (cintura, abdômen, quadril, braço, coxa).
  - Variação longitudinal de IMC.
  - Médias ponderadas de taxa de adesão a treinos e níveis de disposição relatados em check-ins.
  - Triagem de prioridade em 4 níveis: `URGENT` (dores articulares agudas ou queda acentuada de frequência), `HIGH` (dificuldade de execução), `MEDIUM` (desvios leves de peso) e `NORMAL` (evolução conforme planejado).
* **Testes Automatizados:** `PhysicalEvolutionAnalyticsEngineTest.java` (3 testes aprovados).
* **Limitações:** O motor requer no mínimo 2 avaliações ou check-ins históricos para calcular deltas temporais. Quando há apenas 1 avaliação, opera em modo "baseline inicial".

---

### 2.2 Governança Humana Obrigatória (`TrainerRecommendationService.java`)
* **Princípio Ético e Legal:** O sistema **rejeita categoricamente** a alteração autônoma de treinos por IA sem aprovação humana.
* **Ciclo de Vida Formal:**
  $$\text{PENDING} \xrightarrow{\text{Aprovar / Editar}} \begin{cases} \text{APPROVED} \\ \text{EDITED\_AND\_APPROVED} \end{cases} \xrightarrow{\text{Aplicar à ficha}} \text{APPLIED}$$
  $$\text{PENDING} \xrightarrow{\text{Rejeitar com motivo}} \text{REJECTED}$$
* **Auditoria de Decisão:** O registro grava obrigatoriamente `decided_by_membership_id` e `decided_at`.
* **Testes Automatizados:** `TrainerRecommendationServiceTest.java` (3 testes aprovados cobrindo aprovação direta, edição com aprovação e rejeição com motivo).

---

### 2.3 Camada de Nutrição e Conformidade com o CFN (Migration V42)
* **Auditoria de Conformidade:** De acordo com a Resolução CFN nº 600/2018, a prescrição dietética é ato privativo do profissional nutricionista.
* **Trava Sistêmica no Banco:** A constraint `chk_trainer_nutrition_version_approval` impede que qualquer plano alimentar seja gravado com status `APPROVED` se não contiver:
  - `nutritionist_name` preenchido com pelo menos 3 caracteres.
  - `nutritionist_crn` válido.
  - `validated_at` com timestamp da validação profissional.
* **Papel da IA:** A IA pode apenas organizar preferências alimentares informadas pelo aluno e estruturar minutas para que o treinador submeta à nutricionista externa parceira do Studio RK.

---

### 2.4 Integração WhatsApp Evolution API v2
* **Estado:** Testado em modo de simulação (`send-enabled: false`).
* **Segurança e Privacidade:**
  - Tokens e API Keys selados no cofre DPAPI do Windows, sem exibição em logs ou respostas REST.
  - Proteção contra SSRF no `EvolutionApiClient`: URLs são validadas contra endereços locais maliciosos.
  - Sanitização de números de celular brasileiros: normalização automática para padrão internacional `55DD9XXXXXXXX`.
* **Outbox Transacional:** As mensagens disparadas por automações ou envio manual são gravadas na tabela `whatsapp_outbox` antes do envio. Em caso de falha de conexão com a Evolution API, um scheduler executa retentativas com backoff exponencial.

---

### 2.5 Conector MFIT e Servidor MCP
* **MFIT Adapter:** Opera em regime estrito de "Reconciliação e Conferência" (`trainer_mfit_sync_operations`). A sincronização não efetua modificações cegas no sistema externo.
* **MCP Connection Manager:** Expõe ferramentas padronizadas para agentes de IA locais (consulta de agenda, busca de exercícios, métricas de retenção) respeitando o contexto de tenant do Studio RK.

---

## 3. PENDÊNCIAS E RECOMENDAÇÕES PARA A PRODUÇÃO

1. **Ativação Real do WhatsApp:** A ativação do envio real (`send-enabled: true`) só deve ocorrer após autorização formal do operador do Studio RK com chip comercial pareado via QR Code.
2. **Concorrência Otimista:** Adicionar `@Version` na entidade `TrainerAiRecommendation` para prevenir edição concorrente entre dois treinadores logados simultaneamente.
3. **Persistência de Prompts:** Mapear os templates de prompt de IA em tabela ou arquivo versionado para permitir auditoria contínua de respostas e melhoria de engenharia de prompt.
