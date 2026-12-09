# ADR-002: KOVIAN Private Hybrid V2 — Arquitetura Híbrida Cloud + Desktop Windows + Web Privada

- **Status**: Aprovado e Fundação Implementada (Transição Técnica V2)
- **Data**: 2026-11-06
- **Contexto Histórico**: Preserva integralmente [ADR-001 (Desktop Privado Windows)](ADR-001-KOVIAN-PRIVATE-WINDOWS-DESKTOP.md).

---

## 1. Contexto e Motivação

O **ADR-001** transformou com sucesso o KOVIAN em uma aplicação privada single-user para Windows, eliminando premissas de SaaS comercial multi-empresa, white-label e modelos de vendas desproporcionais, enquanto unificou o módulo nativo **Treinador Ruan IA**.

No entanto, o uso exclusivamente local impôs restrições operacionais relevantes:
1. O backend e o banco só estavam disponíveis enquanto o computador principal estivesse ligado.
2. O acesso móvel/remoto para consultas pontuais da agenda, atendimento a alunos e registro rápido de sessões pelo smartphone ficava inviabilizado sem expor o PC do usuário à internet.
3. A integridade dos dados dependia do disco rígido local, exigindo rotinas manuais constantes de backup.

A nova direção aprovada — **KOVIAN PRIVATE HYBRID V2** — evolui o sistema para uma arquitetura híbrida de baixo custo e alta confiabilidade, sem retroceder para um SaaS comercial complexo.

---

## 2. Decisões Arquiteturais Fundamentais

### 2.1. Modelo Operacional: Single-Owner Private System
- Permanece **estritamente privado**, operado por um único administrador/treinador (`kovacsruan@gmail.com`).
- **Não implementar**: multi-tenant público, franquias, equipes/funcionários, folha de pagamento, self-signup, marketplace ou billing de SaaS comercial.

### 2.2. Topologia Híbrida
- **Interface Principal**: Aplicativo Desktop Windows (Tauri 2 + WebView2) com excelente usabilidade, atalhos, integração com o SO e capacidade de cache/offline.
- **Interface Secundária Privada**: Web SPA responsiva acessível por navegador autenticado (desktop/tablet/celular), compartilhando 100% dos componentes React existentes.
- **Backend Central**: Serviço Spring Boot (Java 21) independente, hospedado em nuvem (ou VPS Linux dedicada de baixo custo), ativo 24/7 com perfil `cloud` ([`application-cloud.yml`](file:///D:/GitHub/kovian/apps/api/src/main/resources/application-cloud.yml)) e compatível com o perfil `desktop` ([`application-desktop.yml`](file:///D:/GitHub/kovian/apps/api/src/main/resources/application-desktop.yml)).
- **Banco Oficial (Source of Truth)**: PostgreSQL 16 gerenciado em nuvem (Flyway `V1`–`V30`), com RLS (`kovian_tenant_isolation`) e triggers de auditoria imutável preservados.

### 2.3. Autenticação e Segurança de Sessão
- Autenticação por credenciais seguras e tokens criptográficos (mTLS/JWT ou sessão protegida por cookie HttpOnly com SameSite=Strict).
- Sem registro público: fail-closed para qualquer e-mail que não seja o proprietário pré-autorizado.
- Proteção total contra CSRF, XSS, rate-limiting rígido em endpoints sensíveis e sem exposição de chaves no frontend.

### 2.4. Estratégia de Sincronização e Operação Offline (Desktop)
- O PostgreSQL Cloud é a única fonte da verdade (`Source of Truth`).
- O desktop Windows mantém cache local persistente para leitura de alunos, agenda e treinos.
- Operações de escrita quando offline utilizam fila de **Transactional Outbox local** com `idempotency_key` (UUID v4) gerada no cliente, reenviando com backoff exponencial e detecção de conflitos otimista (`updated_at` / versão).
- Mutações críticas (confirmação de operações financeiras ou sincronização MFIT) exigem validação online.

### 2.5. IA Híbrida e Integração MFIT
- **IA**: Provedor online prioritário (Google Gemini API via backend cloud), com fallback para motor determinístico de periodização esportiva. Redação de PII ativa antes do tráfego externo; confirmação humana obrigatória antes de ativar qualquer treino.
- **MFIT**: Adaptador governado preservado (fluxo `PREVIEWED` -> aprovação humana -> `APPROVED_PENDING_TRANSPORT` com idempotência). Quando houver credenciais oficiais servidor-a-servidor, a execução será disparada pelo backend cloud sob auditoria.

### 2.6. Infraestrutura Econômica e Resiliente
- Prioridade: baixo custo operacional (previsibilidade de gastos, R$ 30 a R$ 90/mês), sem microsserviços ou Kubernetes.
- Backups duplos: rotina diária no banco gerenciado cloud + exportação criptografada client-side com **AES-256-GCM** para armazenamento frio (S3/R2/Backblaze ou disco local).

---

## 3. Consequências e Benefícios

- **Positivas**:
  - Acesso contínuo pelo celular ou navegador sem depender do PC de casa ligado.
  - Segurança de dados com backup contínuo em nuvem.
  - O desktop continua sendo o ambiente de trabalho mais rápido e robusto.
  - Zero duplicação de regras de negócio: mesmo backend e mesmas rotas de API.
- **Limitações e Desafios**:
  - Requer conexão com a internet para operações críticas.
  - Necessidade de gerenciar a fila local de sincronização no Tauri.
  - Custo mensal mínimo de infraestrutura (VPS/Banco gerenciado).
