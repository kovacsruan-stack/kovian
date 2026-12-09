# KOVIAN 2.0 — Relatório da Baseline Técnica e Auditoria do Repositório
## Studio RK | Baseline Audit 09/11/2026

**Documento:** `docs/audits/KOVIAN_BASELINE_AUDIT.md`  
**Data da Auditoria:** 09 de Novembro de 2026 (10:40 BRT)  
**Ambiente Local:** `win-ruan-note`  
**Repositório:** `D:\GitHub\kovian`  
**Branch:** `feat/kovian-private-windows-desktop`  
**HEAD:** `8bc9f4b8abc4bc363f5ab748555a6cf3448dd009` (*"Remove SaaS production claims from desktop README"*)

---

## 1. CLASSIFICAÇÃO METODOLÓGICA DAS INFORMAÇÕES

Para máxima integridade técnica, as informações deste documento são estritamente categorizadas em quatro níveis de certeza:
* `[EVIDÊNCIA EXECUTADA]`: Comprovado por comando executado em tempo real nesta máquina com log capturado.
* `[DOCUMENTAÇÃO EXISTENTE]`: Extraído de arquivos `.md` históricos do repositório, sujeito a verificação.
* `[INFERÊNCIA ARQUITETURAL]`: Conclusão lógica derivada da análise de código e esquemas de dados.
* `[NÃO VERIFICADO]`: Item que depende de testes em hardware externo ou ambiente restrito não executado nesta sessão.

---

## 2. ESTADO DO REPOSITÓRIO GIT

* `[EVIDÊNCIA EXECUTADA]` **Branch e Origem:** `feat/kovian-private-windows-desktop` sincronizada com `origin/feat/kovian-private-windows-desktop`.
* `[EVIDÊNCIA EXECUTADA]` **HEAD Commit:** `8bc9f4b8abc4bc363f5ab748555a6cf3448dd009`.
* `[EVIDÊNCIA EXECUTADA]` **Arquivos Staged:** 0 arquivos staged.
* `[EVIDÊNCIA EXECUTADA]` **Arquivos Modificados (Tracked):** 64 arquivos modificados em trabalho local. Todos preservados sem descarte ou reset.
* `[EVIDÊNCIA EXECUTADA]` **Arquivos Não Rastreados (Untracked):** 120+ arquivos incluindo os módulos de IA, WhatsApp, relatórios de homologação e artefatos de compilação.
* `[EVIDÊNCIA EXECUTADA]` **Integridade de Operação:** Zero comandos destrutivos (`git reset`, `git clean`, `git checkout -f`, `rebase`) executados.

---

## 3. INVENTÁRIO DO CÓDIGO-FONTE E BANCO DE DADOS

* `[EVIDÊNCIA EXECUTADA]` **Controllers Spring Boot:** 44 controllers REST localizados em `apps/api/src/main/java/com/kovian/api`.
* `[EVIDÊNCIA EXECUTADA]` **Endpoints HTTP Mapeados:** 245 rotas registradas cobrindo desde CRM de alunos até cofre de chaves DPAPI e webhooks.
* `[EVIDÊNCIA EXECUTADA]` **Migrations Flyway:** 42 migrações (`V1` até `V42`) localizadas em `apps/api/src/main/resources/db/migration/`.
* `[EVIDÊNCIA EXECUTADA]` **Cobertura de RLS:** Todas as tabelas de negócio das migrations V1 a V42 possuem `FORCE ROW LEVEL SECURITY` e políticas de tenant ativas.
* `[EVIDÊNCIA EXECUTADA]` **Estrutura de Migrations Recentes:**
  - `V39`: WhatsApp Evolution API v2 (5 tabelas com FORCE RLS).
  - `V40`: Check-ins quinzenais de bem-estar (1 tabela).
  - `V41`: KOVIAN IA — Anamnese, tokens criptográficos de uso único, recomendações e relatórios (4 tabelas com FORCE RLS).
  - `V42`: Nutrição governada, imutabilidade de versões de planos e perfis alimentares (3 tabelas com FORCE RLS).

---

## 4. RESULTADOS DOS TESTES AUTOMATIZADOS (EVIDÊNCIAS DE EXECUÇÃO)

### 4.1 Testes Contratuais Full-Stack (Node.js Test Runner)
* `[EVIDÊNCIA EXECUTADA]` **Comando:** `npm test`
* `[EVIDÊNCIA EXECUTADA]` **Total de Testes:** 316 testes em 42 suítes.
* `[EVIDÊNCIA EXECUTADA]` **Aprovados:** **316 (100%)**.
* `[EVIDÊNCIA EXECUTADA]` **Falhas:** 0 falhas.
* `[EVIDÊNCIA EXECUTADA]` **Cancelados / Ignorados:** 0.
* `[EVIDÊNCIA EXECUTADA]` **Duração:** 2.25 segundos.

### 4.2 Testes Unitários e de Integração Spring Boot (Java 21 / Maven)
* `[EVIDÊNCIA EXECUTADA]` **Comando:** `.\mvnw.cmd test` (em `apps/api`)
* `[EVIDÊNCIA EXECUTADA]` **Total de Testes:** 291 testes executados.
* `[EVIDÊNCIA EXECUTADA]` **Aprovados:** **291 (100%)**.
* `[EVIDÊNCIA EXECUTADA]` **Falhas / Erros:** 0 falhas e 0 erros.
* `[EVIDÊNCIA EXECUTADA]` **Ignorados / Skipped:** 4 testes (testes de integração com dependência de contêiner externo desligado).
* `[EVIDÊNCIA EXECUTADA]` **Status do Maven:** `BUILD SUCCESS` (tempo total 20.51s).

### 4.3 Compilação Estática do Frontend
* `[EVIDÊNCIA EXECUTADA]` **Comando:** `npm run build` (`tsc -b && vite build`)
* `[EVIDÊNCIA EXECUTADA]` **Módulos:** 1623 módulos transformados em 3.32s com 0 erros de TypeScript.

---

## 5. ESTADO DOS ARTEFATOS E PACOTES DE INSTALAÇÃO

* `[EVIDÊNCIA EXECUTADA]` **JAR Oficial do Backend:**
  - Arquivo: `artifacts/private-install/kovian-api-0.1.0-SNAPSHOT.jar`
  - Tamanho: 66.084.875 bytes
  - Data de Modificação: 09/11/2026 09:51:10 (sincronizado após compilação Maven com os módulos KOVIAN IA).
* `[DOCUMENTAÇÃO EXISTENTE]` **Pacotes Instaladores de Release Candidate (v1.0.0 / v1.0.1):**
  - `KOVIAN_1.0.0_x64-setup.exe` (94.370.374 bytes) com assinatura `.sig` Ed25519 Minisign.
  - `KOVIAN_1.0.0_x64_en-US.msi` (99.898.182 bytes) com assinatura `.sig`.
* `[INFERÊNCIA ARQUITETURAL]` Os instaladores presentes foram gerados na versão anterior v1.0.0/v1.0.1 e precisam ser recompilados após a consolidação do Aluno 360° para incluir o JAR atualizado (66.084.875 bytes) e as migrações V41 e V42.
* `[NÃO VERIFICADO]` Execução de ciclo de atualização automática real N $\rightarrow$ N+1 no Windows Installer deste host sem banco descartável.

---

## 6. MAPA DE PENDÊNCIAS TÉCNICAS E RISCOS ABERTOS

1. `[INFERÊNCIA ARQUITETURAL]` **Silo Operacional no Frontend:** As informações do aluno estão espalhadas em 5 painéis distintos na sidebar, demandando a implementação da visão consolidada **Aluno 360°**.
2. `[EVIDÊNCIA EXECUTADA]` **Tamanho do Chunk Principal do Frontend:** O arquivo `dist/assets/index-DJCtnPAm.js` possui 569 kB minificado, emitindo aviso do Rollup. Requer code splitting com `React.lazy()` na Etapa P3.
3. `[NÃO VERIFICADO]` **Execução de Migrations V41/V42 no Banco Persistente:** As migrações foram verificadas estaticamente e em testes automatizados, mas NÃO foram executadas contra o PostgreSQL persistente do Studio RK para proteger os dados existentes.
