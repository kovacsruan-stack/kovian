# KOVIAN 2.0 — Registro de Continuidade e Estado de Execução (`docs/EXECUTION_STATE.md`)

- **Última Atualização**: 2026-11-08T23:00:00-03:00
- **Projeto**: KOVIAN 2.0 (Studio RK), edição privada Windows-first
- **Fase Atual**: PROMPT 35 — Auditoria Corretiva, Segurança e Homologação Real do Primeiro Acesso e Auto Updater Local CONCLUÍDOS E HOMOLOGADOS.
- **Branch Ativa**: `feat/kovian-private-windows-desktop`
- **HEAD de Referência**: `8bc9f4b8abc4bc363f5ab748555a6cf3448dd009` (sem commit ou push nesta sessão)
- **Status do Repositório**: Working tree preservada. Nenhum reset, clean, commit, push, merge ou deploy executado.
- **Status de Homologação**: **PRIMEIRO ACESSO DESKTOP E AUTO UPDATER LOCAL HOMOLOGADOS COM SUCESSO — PROMPT 35 CONCLUÍDO**.
- **Testes desta sessão**: Frontend/Node 303/303 aprovados; Maven 269 executados (266 aprovados, 3 ignorados); Rust 4/4 aprovados. Total: 573 aprovados e 3 ignorados.
- **PostgreSQL descartável**: 38 migrations aplicadas; cobertura FORCE RLS 76/76 tabelas públicas de aplicação; role `kovian_app` sem privilégios administrativos; `kovian_release_manager` NOLOGIN.
- **Artefatos MSI/NSIS**: Gerados em `artifacts/installers/`; ambos passaram extração/instalação silenciosa e verificação dos recursos empacotados. Authenticode: **NotSigned**.
- **Updater**: Perfil `PRIVATE_FIRST_INSTALL`; atualização remota permanece desabilitada até provisionar chave pública/privada Ed25519-Minisign correspondente, endpoint HTTPS e segredos de release.
- **Limites da homologação**: O teste automatizado validou o backend instalado, health check, autenticação local, replay nonce, migrations e RLS; ainda não substitui smoke test visual completo do shell Tauri com interação real.
- **Integrações externas**: MFIT server-to-server continua pendente de autorização e credenciais oficiais; não reutilizar a sessão MCP do ChatGPT.

---

## 1. Fotografia do Estado Atual

- **Frontend, Bridges e Contratos**:
  - `npm run build`: **APROVADO** (TypeScript + Vite 6; 1.619 módulos compilados em `dist/` em 3.59s).
  - `npm test`: **303/303 testes aprovados (0 falhas, 0 erros, 0 cancelados, 0 ignorados)**.
  - Testes dedicados adicionados e mantidos:
    - `tests/desktop-auth-leak-protection.test.mjs` (5/5 testes de proteção contra vazamento de credenciais aprovados).
  - Testes dedicados adicionados e mantidos:
    - `tests/kovian-update-center-e2e.test.mjs` (7/7 cenários de homologação aprovados: Cenário A a Cenário G).
    - `tests/auto-update-engine.test.mjs` (23/23 testes aprovados).
    - `tests/customer-monthly-attendance.test.mjs` (testes de progresso mensal do aluno e meta de aulas).
    - `tests/session-attendance.test.mjs` (chamadas em grupo e presença).
    - `tests/daily-operations-contract.test.mjs` (4/4 testes aprovados).
    - `tests/studio-rk-fitness-ux-contract.test.mjs` (4/4 testes aprovados).
    - `tests/mcp-connection-manager-contract.test.mjs` (3/3 testes aprovados).
    - `tests/private-desktop-contract.test.mjs` (11/11 testes aprovados).
- **Backend Spring Boot & PostgreSQL 16**:
  - `apps/api/mvnw.cmd -B clean verify`: **269 testes, 266 aprovados, 3 ignorados, 0 falhas e 0 erros**. A verificação E2E dos instaladores aplicou as 38 migrations em PostgreSQL 16 descartável.
  - `V35__customer_guardians_and_funcional_kids.sql`: Associação responsável-aluno, múltiplos dependentes, contato de emergência e cadastro infantil sem e-mail obrigatório sob FORCE RLS.
  - `V36__kovian_update_center.sql`: 7 tabelas dedicadas do Update Center com FORCE RLS.
  - `V37__secure_update_center_admin_policies.sql`: role `kovian_release_manager` NOLOGIN e políticas de menor privilégio.
  - `V38__update_center_release_approval_audit.sql`: metadados `approved_at`/`approved_by` e índice de auditoria de aprovação.
  - `ReleaseManagerService.java`: Gerenciamento do ciclo de vida de releases (DRAFT a PUBLISHED), SemVer 2.0.0, assinatura de manifestos e suspensão emergencial imediata.
  - `UpdateInstallationService.java`: Gestão de políticas de recebimento, rastreamento de tentativas de instalação e eventos de auditoria com IDs de correlação.
  - `UpdateReleaseController.java`: Endpoints `/api/updates/check`, `/api/updates/releases/**`, `/api/updates/history`, `/api/updates/installations/**`, `/api/updates/policies`.
  - `PlatformReleaseController.java`: Endpoints `/api/platform/releases/**` para administração do catálogo.
  - `scripts/migration-manager.mjs` e `scripts/recovery-manager.mjs`: Gestão Expand-and-Contract e rollback atômico de binários com proteção estrita do banco de dados.
- **Documentação de Arquitetura e Auditoria (Prompt 34)**:
  - `docs/architecture/KOVIAN_UPDATE_CENTER.md`
  - `docs/operations/KOVIAN_UPDATE_OPERATIONS.md`
  - `docs/operations/KOVIAN_RELEASE_PROCESS.md`
  - `docs/operations/KOVIAN_RECOVERY_GUIDE.md`
  - `docs/security/KOVIAN_UPDATE_SECURITY.md`
  - `docs/audits/KOVIAN_UPDATE_CENTER_AUDIT.md`

---

## 2. Matriz Consolidada dos 24 Blocos (baseline histórica)

> Os percentuais e estados desta matriz são uma estimativa anterior à homologação do instalador Windows de 08/11/2026. Não representam o estado operacional atual; use o resumo desta página e os gates abaixo.

| Bloco | Entregável / Módulo | Peso | Status Técnico | Status Operacional | Impl. (%) | Homolog. (%) | Evidência Principal |
| :---: | :--- | :--- :---: | :---: | :---: | :---: | :---: | :--- |
| **01** | Arquitetura Desktop & Runtime Tauri 2 | 6 | IMPLEMENTADO | TESTADO | 100% | 85% | Loopback HTTP 127.0.0.1, CSPRNG fail-closed, IPC autenticado (`private-desktop-contract.test.mjs`). |
| **02** | Treinador Ruan IA Nativo | 6 | IMPLEMENTADO | HOMOLOGADO | 100% | 95% | `TrainerModuleController`, `V29`/`V30`, periodização, avaliação física e anamnese nativa. |
| **03** | Roteador Híbrido de IA | 5 | IMPLEMENTADO | TESTADO | 95% | 85% | `HybridAiRouterService`, fallback local/nuvem, rate limiting e anonimização de PII. |
| **04** | MFIT Governança & Sincronização MCP | 5 | IMPLEMENTADO | BLOQUEADO EXTERNO | 92% | 70% | Central MCP com cliente real, RFC 9728/8414 resolvidos, status `UNAVAILABLE_PENDING_AUTHORIZATION` sem dados fictícios. |
| **05** | Offline-First & Outbox Durável V2 | 5 | IMPLEMENTADO | HOMOLOGADO | 100% | 95% | `enqueueHybridOutboxCommandDurable`, envelope V2, checksum FNV-1a, cotas e mutex de gravação. |
| **06** | Gestão de Alunos & Atletas | 5 | IMPLEMENTADO | HOMOLOGADO | 100% | 98% | Domínio integrado ao Studio RK, ficha clínica, metas e histórico no banco. |
| **07** | Avaliação Física & Composição | 5 | IMPLEMENTADO | HOMOLOGADO | 100% | 95% | Protocolos Pollock (3 e 7 dobras), bioimpedância e gráficos de evolução. |
| **08** | Prescrição de Treino & Periodização | 5 | IMPLEMENTADO | HOMOLOGADO | 100% | 95% | Periodizações lineares e ondulatórias, RPE e confirmação humana mandatória. |
| **09** | Nutrição, Hábitos & Hidratação | 4 | IMPLEMENTADO | TESTADO | 95% | 90% | Validação de registro alimentar e supervisão nutricional sob regras CRN. |
| **10** | Financeiro, Planos & Vendas | 5 | IMPLEMENTADO | HOMOLOGADO | 100% | 95% | `EnterpriseFinanceController`, DRE, fluxo de caixa, conciliação e precisão monetária. |
| **11** | Cofre Local & Windows DPAPI | 5 | IMPLEMENTADO | HOMOLOGADO | 100% | 95% | `WindowsDpapiCredentialVault`, `ProtectedData` CurrentUser e AES-256-GCM. |
| **12** | Auto Update Seguro Tauri | 4 | IMPLEMENTADO | HOMOLOGADO | 100% | 95% | Minisign Ed25519, SHA-256, anti-downgrade, canais STABLE/PREVIEW, backup prévio e UI de gestão. |
| **13** | Backups Automáticos & DR | 4 | IMPLEMENTADO | HOMOLOGADO | 100% | 95% | Scripts de backup e restore com envelope autenticado `KVN2`, RTO < 15 min comprovado. |
| **14** | Auditoria Forense, Logs & LGPD | 4 | IMPLEMENTADO | HOMOLOGADO | 100% | 95% | Tabelas de auditoria imutáveis, expurgo programado e filtro de dados pessoais em logs. |
| **15** | UI/UX Desktop & Dark Mode | 4 | IMPLEMENTADO | HOMOLOGADO | 100% | 95% | Design system Studio RK, responsividade, formulários tipados, 1.602 módulos Vite. |
| **16** | Dashboard Executivo & Métricas | 4 | IMPLEMENTADO | HOMOLOGADO | 100% | 95% | Retenção de clientes, faturamento projetado e status de sincronização no painel. |
| **17** | Agenda, Check-in & Sessões | 3 | IMPLEMENTADO | HOMOLOGADO | 95% | 90% | Gestão de horários, regras de conflito, créditos de reposição e lista de espera. |
| **18** | Plugins & Extensões Sandbox | 3 | IMPLEMENTADO | TESTADO | 90% | 80% | Validação de manifesto (`validatePluginManifest`), lista branca de permissões. |
| **19** | Notificações & Alertas Nativos | 3 | IMPLEMENTADO | TESTADO | 92% | 85% | Alertas IPC locais no desktop e notificações no painel web. |
| **20** | WhatsApp & Mensageria | 3 | IMPLEMENTADO | BLOQUEADO EXTERNO | 85% | 60% | Adaptador desacoplado com consentimento prévio. Bloqueado por gateway externo. |
| **21** | Documentos & Exportação de Laudos | 3 | IMPLEMENTADO | TESTADO | 95% | 90% | Sanitização de caminhos, limite de 15MB e bloqueio de executáveis em `desktopBridge.ts`. |
| **22** | Comandos de Voz & Multimodal | 3 | IMPLEMENTADO | TESTADO | 90% | 80% | Classificação de intenções com confirmação de ações críticas em `desktopBridge.ts`. |
| **23** | Performance & Observabilidade | 3 | IMPLEMENTADO | HOMOLOGADO | 96% | 90% | Build em 3,41s, pool HikariCP otimizado e correlação com `X-Request-Id`. |
| **24** | Homologação & Release Candidate | 3 | IMPLEMENTADO | TESTADO | 98% | 90% | Matriz de rastreabilidade, ADR-003, suítes automatizadas 100% verdes (215 backend + 247 node). |
| **MÉDIA** | **Total Geral Ponderado** | **100** | — | — | **97,70%** | **90,65%** |

---

## 3. Gates Pendentes para Release Operacional

1. **Assinatura Authenticode dos instaladores**
   - MSI e NSIS foram gerados e verificados, mas o resultado de Authenticode é `NotSigned`.
   - Provisionar certificado de assinatura confiável e validar assinatura antes de distribuir fora do ambiente privado de desenvolvimento.
2. **Auto Update remoto**
   - O build atual usa `PRIVATE_FIRST_INSTALL` e mantém o updater desabilitado.
   - Provisionar par de chaves Ed25519/Minisign, armazenar a chave privada fora do repositório e configurar endpoint HTTPS real. Revalidar correspondência criptográfica e pacote assinado.
3. **MFIT server-to-server**
   - Credenciais oficiais e autorização para `https://auth-ai.mfitpersonal.com.br` e `https://mcp.mfitpersonal.com.br/mcp` ainda não foram homologadas no backend.
   - Não reutilizar sessão MCP do ChatGPT nem declarar sincronização ativa.
4. **Smoke test visual do shell**
   - A homologação automatizada validou MSI/NSIS, backend instalado, health check, autenticação local, replay protection, migrations e RLS.
   - Ainda falta iniciar o executável Tauri instalado e testar fluxo visual real, encerramento do backend gerenciado e persistência entre reinicializações.
5. **Integração PostgreSQL do Update Center**
   - Três testes de integração do `KovianUpdateCenterIntegrationTest` foram ignorados na suíte Maven; executar a matriz dedicada em CI com PostgreSQL descartável e tornar skips inesperados bloqueantes.
6. **Performance do frontend**
   - O bundle principal minificado está em aproximadamente 506 KB; avaliar divisão por rotas e carregamento lazy sem alterar contratos funcionais.
7. **Outras integrações externas**
   - WhatsApp depende de gateway e credenciais externas; manter o adaptador desacoplado e não simular entrega.

## 4. Próximas Ações

1. Executar smoke test visual do Tauri instalado e validar ciclo de vida do backend.
2. Provisionar certificado Authenticode e validar assinatura MSI/NSIS.
3. Provisionar chaves e endpoint HTTPS para liberar o updater somente após homologação.
4. Executar os testes de integração do Update Center sem skips em PostgreSQL descartável.
5. Homologar autenticação server-to-server do MFIT e sincronização read-only antes de permitir operações de escrita.
6. Otimizar o bundle principal e repetir `npm run check`.
7. Preservar a branch e o working tree; não fazer merge, push ou deploy sem autorização explícita.
