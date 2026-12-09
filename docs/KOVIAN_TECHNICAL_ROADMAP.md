# KOVIAN 2.0 — Roadmap Técnico Priorizado
## Studio RK | Cronograma de Engenharia e Critérios de Aceite

**Documento:** `docs/KOVIAN_TECHNICAL_ROADMAP.md`  
**Data da Versão:** 09 de Novembro de 2026  
**Status:** **PLANEJADO E PRIORIZADO**  
**Critério de Ordenação:** P0 (Bloqueadores & Segurança) $\rightarrow$ P1 (Aluno 360°) $\rightarrow$ P2 (Automações) $\rightarrow$ P3 (Performance) $\rightarrow$ P4 (Distribuição Privada)

---

## 1. MATRIZ RESUMIDA DE PRIORIDADES

| Prioridade | Épico / Iniciativa | Risco Principal | Esforço | Impacto |
|---|---|---|---|---|
| **P0** | **Segurança, Integridade & Hardening** | Replay de tokens, race conditions em aprovações | Médio | Crítico |
| **P1** | **Consolidação do Aluno 360°** | Fragmentação operacional do treinador no Studio RK | Médio | Alto |
| **P2** | **Integrações e Automações** | Instabilidade de provedores externos (WhatsApp / MFIT) | Alto | Médio |
| **P3** | **Performance & Experiência Desktop** | Bundle size inicial elevado, latência de inicialização | Médio | Médio |
| **P4** | **Homologação Final & Distribuição Privada** | Divergência em ambiente Windows real de produção | Alto | Crítico |

---

## 2. DETALHAMENTO DAS ETAPAS E CRITÉRIOS DE ACEITE

### P0 — SEGURANÇA, INTEGRIDADE E HARDENING

#### ITEM-P0-01: Atomicidade e Anti-Replay em Tokens de Avaliação
* **Descrição:** Garantir que o consumo do token de formulário público seja atômico no banco de dados (`UPDATE ... SET used_at = now() WHERE token_hash = ? AND used_at IS NULL RETURNING id`), mitigando qualquer concorrência ou replay de requisições.
* **Dependências:** `AssessmentTokenService.java`, migration V41.
* **Risco:** Médio (duplo envio acidental por instabilidade de rede móvel do aluno).
* **Esforço Estimado:** Baixo (1 dia).
* **Critérios de Aceite:** Duas submissões simultâneas do mesmo token resultam em 1 sucesso (`200 OK`) e 1 rejeição imediata (`410 Gone` ou `409 Conflict`).
* **Evidência Necessária:** Teste unitário multithreaded com `ExecutorService` em `AssessmentTokenServiceTest.java`.

#### ITEM-P0-02: Concorrência Otimista na Aprovação de Recomendações de Treino
* **Descrição:** Adicionar verificação de versão ou lock explícito na transição de aprovação (`PENDING` $\rightarrow$ `APPROVED`) para impedir que dois instrutores aprovem ou editem simultaneamente a mesma recomendação.
* **Dependências:** `TrainerRecommendationService.java`, tabela `trainer_ai_recommendations`.
* **Risco:** Baixo.
* **Esforço Estimado:** Baixo (0.5 dia).
* **Critérios de Aceite:** A segunda tentativa de aprovação recebe exceção de estado inválido com mensagem clara para recarregar a tela.
* **Evidência Necessária:** Teste em `TrainerRecommendationServiceTest.java`.

#### ITEM-P0-03: Rate Limiting Robusto e Validação de Tipo de Token nos Formulários Públicos
* **Descrição:** Implementar rate limiting por IP (`Bucket4j` ou token bucket em memória) nos endpoints `/api/public/assessment-forms/**` e checagem estrita de compatibilidade entre o `form_type` (`ANAMNESIS` vs `CHECKIN`) e o payload submetido.
* **Dependências:** `PublicAssessmentController.java`.
* **Risco:** Médio (tentativa de força bruta de tokens).
* **Esforço Estimado:** Baixo (1 dia).
* **Critérios de Aceite:** Mais de 10 tentativas inválidas por minuto por IP resultam em `429 Too Many Requests`. Submissão de checkin em token de anamnese retorna `400 Bad Request`.
* **Evidência Necessária:** Teste contratual e de integração HTTP.

---

### P1 — CONSOLIDAÇÃO DO ALUNO 360°

#### ITEM-P1-01: Serviço Agregador e Endpoint `Student360View`
* **Descrição:** Criação do serviço `Student360Service.java` e exposição de `GET /api/tenants/{tenantSlug}/customers/{customerId}/student-360`. O endpoint orquestra os repositórios existentes sem gerar chamadas N+1.
* **Dependências:** `CustomerController.java`, repositórios de Customer, Scheduling, Membership, Trainer, Assessment, Nutrition, Communication e AI.
* **Risco:** Baixo.
* **Esforço Estimado:** Médio (2 dias).
* **Critérios de Aceite:** Resposta estruturada contendo as 8 dimensões do aluno em menos de 150ms. Resiliência a falhas parciais (se um módulo satélite não tiver dados, o restante da ficha é retornado perfeitamente).
* **Evidência Necessária:** Testes unitários com mocks de cada domínio e teste de integração REST.

#### ITEM-P1-02: Componente Frontend `Student360Modal.tsx`
* **Descrição:** Interface rica com 8 abas temáticas, aberta com 1 clique a partir da tabela de Alunos, do painel "Meu Dia" ou de qualquer menção ao aluno.
* **Dependências:** Item P1-01, componentes existentes (`TrainerModulePanel`, `PhysicalAssessmentsPanel`, `NutritionModulePanel`).
* **Risco:** Baixo.
* **Esforço Estimado:** Médio (2 a 3 dias).
* **Critérios de Aceite:** Navegação fluida entre abas sem reload, estados de loading independentes por seção, botões de ação rápida (Gerar Link de Avaliação, Ver Relatório A4, Chamar no WhatsApp).
* **Evidência Necessária:** `npm run build` com 0 erros e teste de contrato `tests/student-360-contract.test.mjs`.

---

### P2 — INTEGRAÇÕES E AUTOMAÇÕES

#### ITEM-P2-01: Validação do Fluxo WhatsApp Evolution API v2 em Modo Simulado
* **Descrição:** Testar a recepção de webhooks de mensagens e envio seguro de links públicos sem ativação de envio real (`send-enabled: false`).
* **Dependências:** `WhatsAppService.java`, `EvolutionApiClient.java`, migration V39.
* **Risco:** Médio.
* **Esforço Estimado:** Médio (1.5 dia).
* **Critérios de Aceite:** Webhook de mensagem recebida associa corretamente a conversa ao `customer_id` via telefone correspondente. Mensagens ficam enfileiradas no outbox prontas para despacho quando autorizado.
* **Evidência Necessária:** Suíte `tests/whatsapp-evolution-contract.test.mjs` e `EvolutionApiClientTest.java` 100% aprovados.

#### ITEM-P2-02: Reconciliação do Adaptador MFIT
* **Descrição:** Manter o isolamento do conector MFIT, permitindo importação e conferência prévia sem escrita cega externa.
* **Dependências:** `MfitIntegrationAdapterService.java`.
* **Risco:** Médio.
* **Esforço Estimado:** Médio (1.5 dia).
* **Critérios de Aceite:** Todas as 18 operações de preview mantidas funcionais sob modelo de conciliação manual.
* **Evidência Necessária:** `MfitCapabilityCatalogTest.java`.

---

### P3 — PERFORMANCE E EXPERIÊNCIA DESKTOP

#### ITEM-P3-01: Code Splitting e Otimização do Bundle Vite
* **Descrição:** Dividir os chunks pesados de `index-DJCtnPAm.js` (atualmente 569 kB minificado) usando `React.lazy()` e `build.rollupOptions.output.manualChunks` para acelerar a inicialização do WebView2 no Windows.
* **Dependências:** `vite.config.ts`, `src/App.tsx`, `src/AuthGate.tsx`.
* **Risco:** Baixo.
* **Esforço Estimado:** Baixo (1 dia).
* **Critérios de Aceite:** Nenhum chunk individual acima de 450 kB. Carregamento inicial do desktop reduzido em mais de 30%.
* **Evidência Necessária:** Build do Vite sem avisos de chunks grandes (`chunkSizeWarningLimit`).

#### ITEM-P3-02: Diagnóstico e Validação do Startup Rust/Tauri
* **Descrição:** Validação do handshake de inicialização entre o Tauri 2 (Rust) e o backend Spring Boot com timeout resiliente e logging direcionado para `%LOCALAPPDATA%\KOVIAN\logs`.
* **Dependências:** `src-tauri/src/main.rs`, `scripts/diagnose-launch.ps1`.
* **Risco:** Médio.
* **Esforço Estimado:** Médio (1.5 dia).
* **Critérios de Aceite:** Janela abre diretamente com loader nativo do Studio RK, eliminando qualquer ocorrência de tela branca durante o bootstrap do banco e Flyway.
* **Evidência Necessária:** Execução limpa registrada em log local sem exceções de inicialização.

---

### P4 — HOMOLOGAÇÃO FINAL E DISTRIBUIÇÃO PRIVADA

#### ITEM-P4-01: Homologação contra PostgreSQL Persistente Isolado
* **Descrição:** Execução supervisionada da bateria de migrações V1 até V42 em container PostgreSQL 16 dedicado em porta de teste (5434), validando a subida limpa do Flyway e a integridade do banco sem riscos à base persistente de produção.
* **Dependências:** Docker / script `scripts/start-desktop-postgres.ps1`.
* **Risco:** Alto (exige isolamento total de senhas e dados).
* **Esforço Estimado:** Médio (1.5 dia).
* **Critérios de Aceite:** `Flyway.migrate()` conclui todas as 42 migrações em 0 erros. RLS verificado como `FORCE` em todas as tabelas.
* **Evidência Necessária:** Relatório de log com checksums do Flyway e estado `SUCCESS`.

#### ITEM-P4-02: Pacote do Instalador Oficial Windows Studio RK (v1.0.1)
* **Descrição:** Geração e assinatura dos pacotes oficiais MSI e NSIS para instalação limpa por usuário (`CurrentUser`) sem conflito com o repositório `D:\GitHub\kovian`.
* **Dependências:** Chave Minisign Ed25519 no cofre DPAPI, `scripts/build-windows-installer.ps1`.
* **Risco:** Médio.
* **Esforço Estimado:** Médio (1 dia).
* **Critérios de Aceite:** Instalador executa sem elevação de administrador, instala em pasta isolada, cria atalhos no Desktop/Menu Iniciar e valida assinatura Minisign de ponta a ponta.
* **Evidência Necessária:** Manifest assinado em `artifacts/private-install/` e relatório de verificação de assinatura.
