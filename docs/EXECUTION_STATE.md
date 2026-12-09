# KOVIAN 2.0 — Registro de Continuidade e Estado de Execução (`docs/EXECUTION_STATE.md`)

- **Última Atualização**: 2026-11-08T21:23:13-03:00
- **Projeto**: KOVIAN 2.0 (Studio RK), edição privada Windows-first
- **Fase Atual**: Instalador PRIVATE_LOCAL_AUTO_UPDATE recompilado e assinaturas Minisign verificadas; storage e endpoint corrigidos. A inicialização do app após as correções e o ciclo real N→N+1 ainda precisam de confirmação.
- **Branch Ativa**: `feat/kovian-private-windows-desktop`
- **HEAD de Referência**: `8bc9f4b8abc4bc363f5ab748555a6cf3448dd009` (sem commit ou push nesta sessão)
- **Status do Repositório**: Working tree preservada. Nenhum reset, clean, commit, push, merge ou deploy executado.
- **Status de Homologação**: **PACOTES MSI/NSIS RECOMPILADOS E ASSINATURAS MINISIGN VÁLIDAS; publicação/storage cobertos por testes. Não declarar 100% operacional: runtime atual não está ativo, não houve ciclo instalado 1.0.0 → 1.0.1 e Authenticode está pendente.**
- **Testes desta sessão**: Frontend/Node 307/307; Maven 270 executados (267 aprovados, 3 ignorados, 0 falhas); backend + PostgreSQL descartável 311/311; Rust 4/4.
- **PostgreSQL**: 38 migrations catalogadas e verificadas; supervisor com compatibilidade booleana (`f` e `false`); cobertura FORCE RLS total nas tabelas de aplicação.
- **Artefatos Oficiais Gerados (Perfil `PRIVATE_LOCAL_AUTO_UPDATE`)**:
  - `KOVIAN_1.0.0_x64-setup.exe` (94.370.374 bytes | SHA-256: `F69728168004B81E4C3F79ECCFF9C40C034C2143E6BDA91FEFA2E1B98AFD9BB8`) + `.sig` (436 bytes)
  - `KOVIAN_1.0.0_x64-setup.nsis.zip` (94.379.136 bytes | SHA-256: `C012C86454A1B60B80D5DAFE34FB2EF21926597A8FB8ED32917C89A2FC7DA787`) + `.sig` (424 bytes)
  - `KOVIAN_1.0.0_x64_en-US.msi` (99.898.182 bytes | SHA-256: `72A5895CC0FD0E4571D89E62934DD2C865917054928A8C957FCE1695D6515286`) + `.sig` (436 bytes)
- **Correções Aplicadas na Inicialização**:
  - `tauri-plugin-updater`: Configurada a flag oficial `"dangerousInsecureTransportProtocol": true` para o perfil local de loopback, eliminando o pânico de inicialização.
  - `scripts/start-desktop-postgres.ps1`: Adicionado suporte a retorno booleano `false|false|false|false` na verificação de menor privilégio da role `kovian_app`.
  - Existe registro/arquivo de instalação no host, mas a execução do novo pacote após as correções ainda não foi comprovada; ver Snapshot independente de execução.

---

## 1. Fotografia do Estado Atual

- **Frontend, Bridges e Contratos**:
  - `npm run build`: **APROVADO** (TypeScript + Vite 6; compilado em `dist/`).
  - `npm test`: **307/307 testes aprovados (0 falhas, 0 erros, 0 cancelados, 0 ignorados)**.
- **Backend Spring Boot & PostgreSQL 16**:
  - `apps/api/mvnw.cmd -B clean verify`: **270 testes, 267 aprovados, 3 ignorados, 0 falhas e 0 erros**.
- **Criptografia e Chaves**:
  - Minisign Ed25519 oficial Tauri v2 configurado.
  - Chave secreta selada no cofre DPAPI Windows (`CurrentUser`).
  - Todas as 3 assinaturas Minisign (`.exe.sig`, `.nsis.zip.sig`, `.msi.sig`) validadas com sucesso.

## 2. Snapshot independente de execução — 08/11/2026

- No momento da verificação, não havia processo KOVIAN ativo nem listener da API em 127.0.0.1:18741.
- Existe uma entrada de desinstalação HKCU para KOVIAN apontando para D:\GitHub\KOVIAN, e o binário local kovian-desktop.exe existe. Isso prova a presença de um registro/arquivo de instalação neste host, não a operação atual nem o aceite do Studio RK.
- O log local kovian-desktop-backend.log (última gravação observada às 20:56) registra falhas de inicialização de uma execução anterior: JAR não encontrado no caminho esperado, incompatibilidade de Convert.ToHexString no PowerShell/.NET do host e rejeição do retorno booleano f|false da consulta de privilégios.
- O script-fonte atual scripts/start-desktop-postgres.ps1 já aceita ambos os formatos f|f|f|f e false|false|false|false; não foi encontrada chamada ToHexString em scripts-fonte. O log anterior não foi reescrito, portanto não comprova nem invalida sozinho a execução do novo pacote.
- O contêiner PostgreSQL persistente kovian-local-persistent-postgres-1 já estava ativo em 127.0.0.1:5434. O bootstrap desktop executa ALTER ROLE kovian_app ... PASSWORD no banco existente. Por segurança, o aplicativo não foi iniciado novamente nesta verificação e nenhum dado/credencial do banco persistente foi alterado.
- A próxima homologação de runtime deve usar banco/volume descartável ou janela explicitamente autorizada para a base persistente do Studio RK. Só então registrar health UP, autenticação local, replay nonce e primeiro acesso.

## 3. Relato de instalação do usuário — 08/11/2026

- O usuário informou que instalou o KOVIAN 1.0.0 e nenhuma janela foi aberta.
- O Windows Installer registra instalação concluída com status 0 às 21:17:08; existem atalhos no Desktop e Start Menu apontando para D:\GitHub\KOVIAN\kovian-desktop.exe.
- Na inspeção às 2026-11-08T21:39:40-03:00 não havia processo KOVIAN nem listener da API em 127.0.0.1:18741. O log do backend não era atualizado desde 20:56:52, anterior à instalação das 21:17; portanto, ainda não há log de uma tentativa de abertura posterior à última instalação.
- Extração administrativa somente-leitura do MSI atual confirmou que o pacote contém o JAR atualizado: 65.963.028 bytes, SHA-256 25F50B711A91266B3C0E9834D93D03C5529B4E0AFD4BD24E73E3467FC1A7E1AB.
- A pasta instalada D:\GitHub\KOVIAN\_up_ contém JAR antigo: 65.962.997 bytes, SHA-256 0C2AF5DB501D0DF2EC8A89F797D87F33C07FCFF9057586AF546D066B4701A18D. O JAR da origem atual corresponde ao MSI extraído, não ao arquivo instalado.
- O script PowerShell de inicialização instalado corresponde ao fonte atual (SHA-256 1311E7D285BE0FEBD32...); não foi encontrada a referência antiga a Convert.ToHexString.
- Há divergência confirmada entre o conteúdo do MSI extraído e parte dos recursos já instalados. Hipótese principal: manutenção/reinstalação MSI da mesma versão 1.0.0 não substituiu todos os recursos não versionados. Isso deve ser corrigido com estratégia de upgrade/versionamento e validado antes de nova instalação.
- Não foi iniciado o executável durante esta inspeção: o bootstrap acessa o PostgreSQL persistente e executa ALTER ROLE kovian_app ... PASSWORD. Nenhuma alteração foi feita no banco persistente.
- Próxima ação: confirmar se o usuário clicou no atalho após a instalação ou apenas esperava autoabertura; depois preparar uma instalação de homologação isolada, sem desinstalar nem sobrescrever D:\GitHub\KOVIAN (repositório de trabalho).

## Diagnóstico e correção da tela branca — 2026-11-08

- Causa imediata confirmada no log: o backend inicia, mas o Flyway recebe senha vazia para PostgreSQL, encerra o contexto Spring e não mantém a API local na porta 18741.
- As duas credenciais DPAPI (`database_password.dpapi` e `database_app_password.dpapi`) foram verificadas somente quanto à capacidade de descriptografia no escopo CurrentUser e ao tamanho do plaintext (64 bytes); nenhum segredo foi exibido ou alterado.
- Causa de código identificada: os `EnvironmentPostProcessor` estavam declarados apenas em `META-INF/spring/org.springframework.boot.env.EnvironmentPostProcessor.imports`. O carregador SpringFactoriesLoader utilizado para esses processadores requer o registro em `META-INF/spring.factories`; por isso o resolvedor do cofre não era executado na inicialização real.
- Correção aplicada: adicionado `apps/api/src/main/resources/META-INF/spring.factories` registrando `DatabaseEnvironmentPostProcessor` e `DesktopVaultEnvironmentPostProcessor`.
- Regressão adicionada em `DesktopVaultEnvironmentPostProcessorTest`: verifica a descoberta dos dois processadores pelo `SpringFactoriesLoader`.
- Validação: 5/5 testes direcionados aprovados; `mvnw -B -ntp -DskipTests package` concluído; JAR empacotado contém `META-INF/spring.factories` com os dois registros.
- A correção ainda NÃO foi instalada nem executada contra o banco persistente. Nenhum serviço foi reiniciado, nenhuma migração foi executada e nenhum dado/segredo do banco foi alterado.
- Antes de homologar o aplicativo instalado, corrigir o destino da instalação para uma pasta dedicada que não seja `D:\GitHub\KOVIAN` (esse caminho também é o repositório de desenvolvimento), gerar uma nova versão do produto e validar o ciclo de instalação/atualização sem sobrescrever o checkout.

## Hardening do Auto Update privado — 2026-11-08

- Versão do desktop alinhada para 1.0.1 em package.json, package-lock.json, src-tauri/Cargo.toml e configurações Tauri.
- Corrigido o contrato de rota do updater: o placeholder Tauri {{target}} já representa windows-x86_64; não se deve concatenar {{arch}} novamente. A rota local passou a usar /api/updates/tauri/{{target}}/{{current_version}}/latest.json?channel=beta.
- O canal BETA/STABLE é enviado por query parameter, pois o plugin Tauri updater não oferece configuração de headers arbitrários no arquivo de configuração utilizado pelo projeto. O controller da API recebe @RequestParam("channel").
- O pipeline de build exporta somente os bundles solicitados, valida sincronismo de versão entre package.json, Cargo e Tauri, assina cada artefato com tauri signer --app-version, e verifica integridade Minisign e a versão no trusted comment.
- Corrigida a assinatura de fallback do ZIP: sem --app-version, o trusted comment não vincula a assinatura à versão anunciada, o que é incompatível com requireSignedVersion.
- O verificador de assinatura agora é version-aware, aceita NSIS, MSI ou ALL, exige os artefatos esperados e verifica somente os ZIPs explicitamente produzidos pelo build.
- NSIS configurado para instalação por usuário (currentUser), mantendo a instalação fora do checkout do repositório. O MSI recebeu UpgradeCode estável para futuras atualizações major.
- Criados slots independentes UPDATER_MANIFEST_PRIVATE_KEY e UPDATER_MANIFEST_PUBLIC_KEY no cofre DPAPI-backed. O signer do Update Center resolve a chave privada do cofre local; o cliente usa a chave pública dedicada antes de recorrer ao slot legado.
- Provisionado localmente um par Ed25519 dedicado ao Update Center no cofre protegido, com teste de assinatura/verificação. A chave privada não foi exibida nem gravada em texto claro.
- A instalação existente D:GitHubKOVIAN permanece intacta. Nenhum banco persistente foi iniciado, migrado ou alterado durante esta etapa.
- Limitação conhecida: a instalação 1.0.0 atualmente instalada foi compilada com updater nativo desabilitado. Ela não consegue receber uma atualização Tauri. É necessário instalar uma versão bootstrap 1.0.1 com updater habilitado em diretório separado; depois disso, o ciclo nativo poderá ser validado com uma versão 1.0.2 em ambiente descartável.


## Incremento de experiência visual e validação frontend — 2026-11-09 16:35 BRT

- Padronizado o design system das telas operacionais autenticadas do Studio RK: cabeçalhos de módulos, painéis, formulários, campos, estados vazios, listas, tabelas, botões, foco por teclado e modais.
- Refinadas as telas de Acompanhamento Integrado, Treinador Ruan IA e Student 360, preservando a lógica de negócio e os contratos existentes.
- Melhorada a responsividade de tabelas e formulários em telas estreitas, com rolagem horizontal controlada e redução de movimento respeitada.
- Dashboard: contexto de data, navegação dos indicadores via teclado e refinamento visual já registrados nesta sessão.
- Arquivos desta rodada: `src/styles.css`, `src/components/MyDayPanel.tsx`, `src/components/StudioRkSidebar.tsx`, `tests/studio-rk-fitness-ux-contract.test.mjs`.
- Validação final frontend: `npm run build` aprovado (1.625 módulos transformados); `npm test` aprovado com **361/361 testes, zero falhas, zero ignorados**; contratos direcionados de UI/navegação/desktop/Student 360 aprovados com **42/42**; `git diff --check` aprovado.
- O validador de contratos de plataforma confirmou 2 produtos canônicos, 5 contratos e 33 módulos registrados.
- Nenhuma regra de negócio, dado do Studio RK, integração externa, migração ou configuração de produção foi alterada nesta rodada. Nenhuma operação real de cobrança, WhatsApp ou MFIT foi executada.
- O build Vite gera `dist/`; isso **não equivale** a recompilar o executável Tauri nem o instalador Windows. A homologação visual no executável instalado e o novo pacote desktop permanecem pendentes.
- Preservação: todas as alterações anteriores foram mantidas; backups das edições foram gravados em `D:\GitHub\kovian-preservation\edit-backups`. Nenhum reset, clean, stash, commit, push, merge ou deploy foi executado.
- Snapshot de início desta rodada: branch `feat/kovian-private-windows-desktop`, HEAD `20296a22a1df`, 6 commits à frente da referência remota, working tree já suja (75 modificados e 186 não rastreados). Não interpretar os arquivos modificados como pertencentes exclusivamente a esta rodada.
- Próximos gates: confirmar Maven/backend após execução em andamento; QA visual real no desktop; compilar e verificar pacote Tauri em runner Windows/MSVC; validar instalação/upgrade isolados; Authenticode e credenciais/endpoints externos continuam pendentes conforme os registros anteriores.


## Fechamento da rodada de frontend e backend — 2026-11-09 16:42 BRT

- TopBar aprimorada: menus de notificações e ações rápidas agora fecham ao clicar fora ou pressionar Escape; foco retorna ao respectivo acionador; estados de abertura e relações ARIA foram adicionados; apenas um menu pode permanecer aberto por vez.
- Corrigido contrato TypeScript em `TrainerModulePanel.tsx`: import explícito do tipo `TrainerWorkoutExercise`, já exportado por `src/lib/api.ts`.
- Responsividade do TopBar refinada para larguras menores, com quebra controlada, busca fluida e dropdowns limitados em altura com rolagem interna.
- Validação final após as últimas edições: `npm run check` aprovado, build Vite com **1.625 módulos transformados**, `npm test` com **363/363 testes aprovados**, 0 falhas, 0 ignorados; `git diff --check` aprovado.
- Backend: `.\mvnw.cmd -B -ntp verify` executado sequencialmente e aprovado: **307 testes, 0 falhas, 0 erros, 4 ignorados**, BUILD SUCCESS. O teste isolado de OAuth/MCP/cofre também passou (4/4). Duas execuções Maven concorrentes anteriores disputaram o cofre DPAPI de testes e falharam; a execução sequencial subsequente passou integralmente, por isso prevalece o resultado sequencial.
- Toolchain desktop: Cargo, rustc e MSVC não estão instalados/disponíveis no host; a geração local do bundle Tauri não foi tentada nesta rodada para não produzir um artefato incompleto.
- Estimativa informativa do roadmap: média simples dos 24 percentuais atualmente registrados em `docs/ROADMAP_24_BLOCKS.md` = **92,21%**. É uma média não ponderada dos estados documentados, não um aceite de produção nem percentual matemático de funcionalidades homologadas. Permanecem gates externos e de homologação descritos acima.


## Continuidade — confiabilidade visual e estado de conexão — 2026-11-09

- Refinada a navegação mobile: o menu lateral agora fecha com a tecla Escape e remove o listener ao desmontar/fechar, sem manter handlers globais ativos.
- Removidos valores fictícios do fallback da sidebar: o nome padrão passou a ser "Studio RK", a função padrão "Equipe" e a contagem padrão de mensagens não lidas passou a zero. O contador visual limita a exibição a "99+" sem perder o valor acessível completo.
- Corrigido o indicador de conectividade: o estado inicial agora é `checking`, sem declarar "Online" antes da primeira resposta válida. Sem URL de API configurada, o estado é `offline`. O texto, tooltip, região ARIA e cores distinguem verificando/online/offline.
- A sonda de saúde usa `AbortController`, timeout de 5 segundos, `cache: no-store` e agendamento após a conclusão (30 segundos), evitando chamadas sobrepostas e atualizações de estado após desmontagem.
- TopBar mantém menus mutuamente exclusivos, fecha ao clicar fora/Escape e devolve foco ao acionador. Badges de notificação e mensagens limitam o texto visual a 99+.
- Arquivos desta rodada: `src/AuthGate.tsx`, `src/components/StudioRkSidebar.tsx`, `src/components/StudioRkTopBar.tsx`, `src/styles.css`, `tests/studio-rk-fitness-ux-contract.test.mjs`.
- Validação final: `npm run check` aprovado; TypeScript + Vite (1.625 módulos); suíte completa Node **371/371**, zero falhas, zero ignorados; contratos focados Studio RK **11/11**; `validate-platform-contracts.mjs` aprovado (2 produtos canônicos, 5 contratos, 33 módulos); `npm audit --omit=dev --audit-level=low` encontrou **0 vulnerabilidades**; `git diff --check` aprovado.
- Backend não foi alterado nesta rodada. Última verificação integral registrada imediatamente antes: Maven **307 testes, 0 falhas, 0 erros, 4 ignorados, BUILD SUCCESS**. Revalidar após futuras alterações de backend.
- Não foi gerado novo executável/instalador: o host ainda não disponibiliza Cargo, rustc e MSVC. A homologação visual do pacote nativo e ciclo de upgrade continuam gates pendentes.
- Preservação: cada edição foi respaldada em `D:\GitHub\kovian-preservation\edit-backups`; backup adicional de normalização de whitespace criado para `src/styles.css`. Nenhum reset, clean, stash, commit, push, merge, deploy ou operação sobre banco persistente foi executada.
- Percentual geral de referência permanece **92,21%**, média simples dos 24 blocos documentados no roadmap; esta rodada aumenta a evidência de qualidade do frontend, mas não altera o percentual do roadmap sem reclassificação formal dos blocos e critérios de aceite.


## 2026-11-09 — KOVIAN 2.0 Dark Premium / Spacious visual baseline

- Approved visual direction applied to the authenticated Studio RK workspace: Dark Premium, spacious density, premium personality, all operational modules.
- Added scoped design tokens and dark surface, typography, border, accent, focus, form, table, menu, modal, and navigation treatments to `src/styles.css`. The scope intentionally excludes public marketing surfaces.
- Increased workspace content width/padding, panel spacing, navigation target sizes, and list rhythm; retained responsive breakpoints and reduced-motion support.
- Added `tests/kovian-dark-premium-theme.test.mjs` and registered it in the root `npm test` script.
- Verification on `win-ruan-note`: focused theme tests 3/3 passed; frontend TypeScript/Vite production build passed (1,625 modules); full root Node test suite 375/375 passed; `git diff --check` passed (only existing LF/CRLF warnings).
- Repository preservation: branch `feat/kovian-private-windows-desktop`, HEAD `20296a22a1df`; no branch/HEAD movement, commits, resets, cleans, stashes, or deployments. Existing dirty/untracked work remains preserved.
- Separate API Maven job running in parallel reported one MFIT adapter idempotency test error (`TrainerModuleControllerTest.mfitAdapterEnforcesPreviewBeforeHumanApprovalAndRejectsViewerWrites`, HTTP 409 on idempotent reload); this was not caused by the CSS-only visual change and remains a backend item to investigate independently.


## 2026-11-09 — Frontend Dark Premium / Spacious + Command Palette

- Confirmed repository before changes: branch `feat/kovian-private-windows-desktop`, HEAD `20296a22a1df`, worktree already dirty with extensive pre-existing tracked and untracked changes. No reset, clean, stash, commit, push, merge, deployment, or database mutation performed.
- Preserved all existing work. Each edited file was backed up under `D:\GitHub\kovian-preservation\edit-backups` before modification.
- Applied scoped Dark Premium tokens and spacious layout refinements to authenticated workspace surfaces, forms, tables, cards, navigation, dialogs, and responsive breakpoints. Public marketing shell remains outside the theme scope.
- Implemented a searchable Command Palette accessible with `Ctrl+K` / `Cmd+K`, with direct navigation to overview, Student 360, tracking, students, agenda, finance, KOVIAN AI, messages, assessments, nutrition, reports, and management.
- Added automated contract coverage in `tests/kovian-dark-premium-theme.test.mjs` and `tests/kovian-command-palette.test.mjs`, and registered both in `npm test`.
- Verification: TypeScript + Vite production build passed (1,625 modules); focused visual contracts 5/5 passed; full Node test suite 383/383 passed; platform contracts passed (2 canonical products, 5 contracts, 33 registered modules); `git diff --check` passed (existing LF/CRLF warnings only).
- No backend/API contract, database migration, tenant policy, or business rule was changed in this visual iteration. Build output was generated locally; no installer was rebuilt and no release was published.


## 2026-11-09 — Central de Operações do Dashboard

- Continued from the previously verified Dark Premium / Spacious workspace and Command Palette implementation. Repository rechecked first: `feat/kovian-private-windows-desktop`, HEAD `20296a22a1df`, dirty worktree with extensive pre-existing changes. No destructive Git operation, commit, merge, push, or deployment.
- Implemented a new Central de Operações section in `src/components/MyDayPanel.tsx`, using existing live API-derived values only: active students, today's bookings and channel split, overdue receivables, and assessment follow-up alerts. Priority list actions navigate to Finance, Trainer/Evaluations, or Messages; no fake/demo data was added.
- Added responsive dark premium styling in `src/styles.css` and `tests/kovian-operations-center.test.mjs`; registered the new test in `package.json`.
- Verification: focused visual/operations contracts 7/7 passed; TypeScript + Vite production build passed (1,625 modules); full Node suite 386/386 passed; platform contract validation passed (2 canonical products, 5 contracts, 33 modules); `git diff --check` passed (LF/CRLF warnings only).
- Build output is local only. No installer rebuilt, no database migration applied, and no release published. Existing API/MFIT test investigation remains a separate backend concern.


## 2026-11-09 — Student 360° UX and asynchronous data safety

- Revalidated repository before implementation: branch `feat/kovian-private-windows-desktop`, HEAD `20296a22a1df`, dirty worktree with extensive pre-existing changes. No destructive Git operation, commit, merge, push, deployment, or database mutation.
- Improved `src/components/Student360Panel.tsx`: made the previously inert student search field functional (name, phone, e-mail) and retained the selected student option while filtering; synchronized the selected student when the panel receives a new initial customer/tenant; reset the tab and generated-link state on context change.
- Hardened asynchronous Student 360 loading with a monotonically increasing request sequence and effect cleanup. Responses from older student selections are ignored, the previous student's data is cleared while a new profile loads, and a response is accepted only when its `customerId` matches the active selection. This prevents stale profile content appearing under another student's identity.
- Every source edit was backed up under `D:\GitHub\kovian-preservation\edit-backups`.
- Verification: `npm run build` passed (TypeScript + Vite, 1,628 modules); full Node suite **386/386 passed**; platform contract validation passed (2 canonical products, 5 contracts, 33 registered modules); `git diff --check` passed with existing LF/CRLF warnings only.
- No backend/API, schema, tenant policy, or business rule changed. No installer rebuilt and no release published.


## 2026-11-09 — Agenda calendar correctness

- Revalidated the working tree before changes: branch `feat/kovian-private-windows-desktop`, HEAD `20296a22a1df`, 75 unstaged and 195 untracked paths already present. Preserved all pre-existing work; no destructive Git action, commit, merge, push, deployment, or database mutation.
- Fixed month navigation in `src/components/OperationalCalendar.tsx` / `src/lib/operational-calendar.ts`: moving from dates such as January 31 now clamps to the last valid day of the target month (including leap years), instead of overflowing into the following month.
- Fixed the Agenda `Hoje` action to derive the date using the workspace timezone, rather than the Windows machine's local timezone. This prevents selecting the wrong day around midnight when machine and Studio timezone differ.
- Added reusable pure date helpers and automated regression coverage in `tests/studio-rk-ux-redesign-contract.test.mjs`; registered the test file in `npm test`.
- Focused calendar/redesign contracts: 12/12 passed. Production build passed (TypeScript + Vite, 1,628 modules). Full Node suite: **398/398 passed** after registering the new test file. Platform contract validation passed (2 canonical products, 5 contracts, 33 registered modules); `git diff --check` passed with existing LF/CRLF warnings only.
- Source edits backed up under `D:\GitHub\kovian-preservation\edit-backups`. No API/database contract changed; no installer rebuilt or release published.


## 2026-11-09 — Student 360 finance presentation aligned to Velora pilot

- Reworked the student finance tab to present contract amount and outstanding balance using the contract's ISO currency code through `Intl.NumberFormat`, removing the hardcoded BRL prefix that could misrepresent foreign-currency records.
- Translated supported billing intervals and contract states into Portuguese labels.
- Exposed contract status and validity dates alongside the next receivable due date.
- Distinguished an unavailable finance section from a genuine zero balance; the UI now warns the operator not to make decisions from unavailable data.
- Explicitly disclosed that the current receivables total does not represent a fixed-class package balance. The existing membership DTO has a monthly class target but no purchased/consumed/remaining class ledger; the UI does not fabricate an 8-class package count.
- Added `tests/student-360-finance-presentation.test.mjs` to the standard test suite.

### Scope boundary

This is a frontend presentation correction using the existing Student 360 DTO. It does not alter finance calculations, membership contracts, payment state, database schema, Pix configuration, WhatsApp delivery, or the third-party Velora/MFIT systems. A true fixed-class package balance requires a server-owned, tenant-scoped class-credit ledger and atomic attendance/consumption rules before it can safely be displayed.


## 2026-11-09 — Agenda timeline supports the Studio's real operating hours

- Replaced the fixed 07:00–20:00 timeline with a workspace-timezone-aware hour range derived from the actual bookings in the visible day/week.
- Preserves the familiar 07:00–20:00 baseline when there are no out-of-range bookings, while expanding earlier/later when real appointments exist (including overnight UTC boundary cases).
- Invalid booking timestamps are ignored by the range calculation; bookings from dates outside the visible timeline do not expand it.
- Added regression coverage to the already registered `tests/studio-rk-ux-redesign-contract.test.mjs`.
- Source/test edits backed up under `D:\GitHub\kovian-preservation\edit-backups`.
- Scope is presentation only: no appointment times are altered, no bookings are created or moved, and no API/database contract changed.


## 2026-11-09 — Student 360: scheduling metrics now respect section availability

- Removed the implicit fallback of 12 monthly classes when the student has no configured monthly target.
- The attendance card now displays the real attended count and target only when the scheduling section is `AVAILABLE`; otherwise it shows an unavailable state instead of misleading zeros.
- Make-up credits are labeled separately and only displayed as a numeric balance when the API section is available. These credits remain replacement entitlements, not a prepaid class-package balance.
- Added a regression contract in `tests/student-360-contract.test.mjs`.
- All edits backed up in `D:\GitHub\kovian-preservation\edit-backups`.
- No API, database, membership, finance, or third-party MFIT behavior changed.


## 2026-11-10 — Membership contract clarity in Studio management

- The contracts/plans list now displays the configured monthly class target per contract; legacy contracts without a target explicitly show that the monthly target is not defined.
- Kept the contract boundary explicit: creating a membership contract does not create a charge or mutate the finance ledger. This avoids presenting a monthly target as an eight-class prepaid package or as proof of payment.
- Added a regression contract in `tests/student-360-contract.test.mjs`.
- Changes backed up in `D:\GitHub\kovian-preservation\edit-backups`.
- No database, API, finance ledger, payment state, or third-party MFIT integration changed.


## 2026-11-10 — Attendance mutation error handling

- Added guarded async handlers for individual attendance, bulk attendance, enrollment, cancellation and attendance closure.
- Mutation failures are now caught at the component boundary and presented in an accessible assertive live region. Previously these promise rejections could escape the click handlers without actionable feedback.
- Successful enrollment still clears the selected customer; failed enrollment preserves the selection so staff can retry.
- Added regression coverage to `tests/session-attendance.test.mjs`.
- Backups stored in `D:\GitHub\kovian-preservation\edit-backups`.
- No attendance business rule, API endpoint, tenant authorization, payment ledger, database schema or third-party integration was changed.


## 2026-11-10 — Velora parity: cobrança automática e confirmação WhatsApp (primeira entrega)

- Implementado `CustomerPaymentReminderScheduler` para localizar cobranças de clientes ainda não pagas nos marcos de 2 dias antes, no vencimento e 3 dias depois, usando o timezone configurado por workspace (fallback America/Sao_Paulo).
- Cada marco usa chave de idempotência própria por cobrança, evitando duplicação por execuções horárias repetidas. Cobranças pagas/canceladas deixam de ser selecionadas pelo estado atual.
- A baixa manual agora enfileira uma confirmação WhatsApp na mesma transação da atualização para PAID e do evento de auditoria. Sem telefone válido cadastrado não é criada mensagem; falha ao persistir outbox faz rollback da transação de baixa.
- Corrigido o claim do worker WhatsApp: só envia quando a transição PENDING -> PROCESSING atualiza exatamente uma linha. Um worker concorrente que perdeu a reserva não envia.
- Adicionados testes para confirmação, idempotência por estágio e disputa de claim no worker.
- Verificação: Maven backend **314 testes, 0 falhas, 0 erros, 4 ignorados**; compilação backend passou. Frontend TypeScript/Vite build passou; suíte Node **406/406**; contratos da plataforma passaram (2 produtos canônicos, 5 contratos, 33 módulos); `git diff --check` passou com avisos LF/CRLF preexistentes.
- Todos os arquivos editados foram preservados em `D:\GitHub\kovian-preservation\edit-backups`.

### Limites e próximos gates

- As mensagens são apenas enfileiradas. O envio efetivo depende da configuração Evolution/WhatsApp; `send-enabled` permanece desligado por padrão. Não foi enviado WhatsApp real.
- A confirmação é conectada à baixa manual. Baixa automática via Asaas ainda exige integração do provedor, credenciais do estabelecimento, validação de assinatura/webhook e homologação em sandbox.
- O Portal do Cliente já permite solicitar agendamento, mas o pedido é PENDING; a reposição pelo aluno ainda não consome crédito de forma autoritativa no servidor. Não foi habilitado agendamento anônimo.
- Cartão salvo não foi implementado nesta etapa. Depende de tokenização/vault do provedor; KOVIAN não armazenará PAN nem CVV.
- Nenhuma migração ou banco de dados foi executado; nenhum installer/release foi criado; nenhum commit/push/merge/deploy foi realizado.


## 2026-11-10 — Portal do aluno: correção de estado fictício em cancelamentos e reposições

- Auditoria de continuidade confirmou que a API de agendamento pelo portal cria solicitações `PENDING`; não confirma a vaga nem consome crédito. O modal de reposição, porém, apresentava confirmação, descontava 1 crédito apenas no estado local e permitia exportar evento como confirmado. Corrigido: a interface agora informa que a solicitação aguarda confirmação, mantém o saldo original e só permite exportar calendário quando o servidor retornar `CONFIRMED`.
- O cancelamento do portal não possui endpoint server-side. A implementação anterior alterava a reserva localmente e fabricava um evento de crédito sem persistência. Removida essa mutação; a interface agora informa que o aluno deve contatar o estabelecimento até existir fluxo transacional no backend.
- Adicionado contrato de regressão para impedir a volta de créditos/cancelamentos fictícios e falsas confirmações no portal.
- Todas as edições foram respaldadas em `D:\GitHub\kovian-preservation\edit-backups`.
- Limite funcional mantido: não foi implementado consumo atômico de crédito nem cancelamento pelo aluno. Esses fluxos exigem endpoint tenant-scoped, lock transacional, idempotência, política de elegibilidade e auditoria server-side. Nenhuma migração ou alteração de banco foi executada.


## 2026-11-10 — Idempotência e concorrência no autoagendamento do portal

- O endpoint autenticado de solicitação de agendamento agora exige `idempotencyKey` validada (16–160 caracteres, alfabeto restrito) e persiste a chave na coluna já existente `bookings.idempotency_key`; não foi necessária migração.
- Repetições com a mesma chave e mesmo payload retornam a reserva existente. Reutilização da chave com serviço, horário ou observações diferentes retorna HTTP 409. O insert usa `ON CONFLICT (tenant_id, idempotency_key) DO NOTHING`, com leitura e validação do evento vencedor para resolver corrida.
- Horários são normalizados à precisão de microssegundos antes das comparações, compatível com `timestamptz` do PostgreSQL.
- O endpoint bloqueia a linha do cliente (`FOR UPDATE`) antes de verificar conflitos, serializando solicitações concorrentes do mesmo aluno e evitando dupla reserva pessoal por chaves diferentes.
- Dashboard e modal de reposição geram chave criptograficamente aleatória e a reutilizam em tentativas da mesma solicitação; a chave é descartada após resposta bem-sucedida. A API TypeScript agora exige a chave.
- Mantida a separação de estados: pedido do aluno permanece `PENDING`; não há consumo automático de crédito até confirmação server-side. Sem alterações no ledger, no Asaas ou no armazenamento de cartões.
- Backup de cada arquivo alterado em `D:\GitHub\kovian-preservation\edit-backups`. Validação final completa iniciada; registrar o resultado assim que terminar.


### Resultado da validação final desta etapa (10/11/2026)

- Maven backend: 314 testes, 0 falhas, 0 erros, 4 ignorados (relatórios Surefire locais).
- Frontend: 408 testes aprovados, build TypeScript/Vite aprovado.
- Contratos específicos do portal: 17/17 aprovados.
- Validação dos contratos da plataforma: 2 produtos canônicos, 5 contratos, 33 módulos registrados.
- `git diff --check`: aprovado (Git apenas emitiu avisos conhecidos de normalização LF/CRLF).
- Uma execução separada do roteiro de integração PostgreSQL reportou 1 erro em `TenantRlsPostgresIntegrationTest` relativo à tentativa de criar preview de mutação para capability MFIT read-only. Não foi alterado: MFIT permanece integração externa read-only e a regra de segurança deve continuar bloqueando essa mutação. Essa execução não invalida os 314 testes da suíte Maven padrão.

## 2026-11-10 — Continuidade AutoUpdater Studio RK (correção de publicação)

- Diretriz reafirmada: atualizações normais do KOVIAN devem ser entregues pelo Tauri AutoUpdater, sem reinstalação manual a cada release. MSI/NSIS são pacotes de bootstrap/recuperação; o payload normal do atualizador é o ZIP Tauri assinado por Minisign.
- O endpoint local do Update Center foi consultado para `windows-x86_64`, canal BETA, com currentVersion 1.0.1, 1.0.2 e 1.0.3; todos retornaram 204 No Content. Portanto, atualmente não há versão mais nova visível/publicada para o desktop.
- O storage local contém pacotes históricos BETA 1.0.0 e 1.0.1, além de diretórios temporários 1.0.0. Esses arquivos no disco não equivalem a releases registradas, aprovadas e publicadas.
- Corrigida a integração de autorização: `PlatformAdminAuthenticationFilter` também resolve `X-Kovian-Admin-Token` em `/api/platform/releases/**`; `publish-local-release.ps1` registra releases usando somente `KOVIAN_ADMIN_SESSION_TOKEN` e não reutiliza `DESKTOP_LOCAL_OWNER` para ações globais.
- O filtro de administrador e o publicador receberam testes de regressão. Validação: Maven `PlatformAdminControllerTest` 10/10; Node Update Center/storage/desktop updater 17/17; parser PowerShell aprovado; `git diff --check` aprovado.
- O cadastro global de administradores já está inicializado, mas esta sessão do host não tem `KOVIAN_ADMIN_SESSION_TOKEN` nem arquivo DPAPI de sessão administrativa. Nenhuma credencial foi lida, exibida ou solicitada no chat; por segurança, não foi simulada uma aprovação nem publicada uma release.
- O bundle `KOVIAN_1.0.3_x64-setup-reference-20261110-v4.exe`, produzido nesta sessão com perfil `PRIVATE_FIRST_INSTALL` por engano, foi removido do caminho de entrega; backup `.bak` preservado. Não usar esse bundle para atualização.
- O KOVIAN instalado e o backend loopback foram mantidos em execução; nenhum restart, instalador, migration, operação de banco ou alteração em dados do Studio RK ocorreu nesta etapa.
- Próximo gate: autenticar uma sessão real `PLATFORM_ADMIN`, compilar a próxima versão SemVer com `PRIVATE_LOCAL_AUTO_UPDATE` e assinatura Minisign baseada na chave DPAPI já provisionada, registrar/aprovar/publicar o ZIP BETA e confirmar resposta 200 do manifesto. Após essa publicação, o desktop deve detectar, baixar e oferecer a instalação pelo painel nativo, sem MSI/EXE manual.

## Continuidade — monitor global do AutoUpdater (10/11/2026)

- A verificação automática foi movida de `AutoUpdateSettingsPanel` para o serviço `startDesktopAutoUpdateMonitor` em `src/lib/desktopUpdater.ts`, acionado pelo `AuthGate` depois que a sessão desktop autenticada disponibiliza `apiOptions`.
- O monitor consulta imediatamente no startup (respeitando `checkOnStartup`) e periodicamente segundo `periodicCheckIntervalSeconds` do Update Center. Intervalo é limitado defensivamente entre 15 minutos e 24 horas, com fallback de 6 horas.
- Antes de consultar o Tauri, valida o endpoint/chave pública do runtime nativo, o endpoint/chave pública do backend e a política de updater habilitado. Respeita canal STABLE/BETA e `postponedUntil`.
- Quando uma release assinada está disponível, o monitor baixa/verifica o pacote Tauri e mantém a referência do update em memória. Não chama instalação nem reinicia automaticamente.
- Foi criado o evento `kovian:desktop-update-staged`; o painel de Administração apenas acompanha o evento/estado em memória e apresenta a aprovação. Abrir Administração não dispara um segundo timer nem um download duplicado.
- O teste de regressão confirma que o monitor inicia na raiz autenticada, realiza staging pelo updater nativo e não instala sozinho. O painel não mantém `setInterval`.
- Validação após a refatoração: `npm run build` aprovado (TypeScript + Vite, 1.631 módulos); **44/44 testes** das suítes `auto-update-engine`, `kovian-update-center-e2e`, `updater-storage-path` e `studio-rk-updater-e2e-real`; `git diff --check` aprovado.
- A publicação ainda aguarda uma sessão válida `PLATFORM_ADMIN`. A consulta ao manifesto BETA retorna 204, então não há release nova disponível para o monitor detectar. Nenhuma instalação/reinicialização do app em uso, alteração de banco, commit ou publicação foi feita.

## Estado operacional observado na checagem final — 10/11/2026 22:40 BRT

- O processo gráfico `D:\KOVIAN\kovian-desktop.exe` continua aberto e respondendo (PID 37752), mas não há processo `java.exe` filho nem listener loopback em `127.0.0.1:18741` na checagem final.
- O log `C:\Users\Ruan\AppData\Local\KOVIAN\logs\kovian-desktop-backend.log` teve última gravação em 22:14:41. O trecho final mostra o Spring Boot iniciado na porta 18741 às 22:14:10 e depois erros de consulta envolvendo a relação `customer_makeup_credits` ausente e falhas de escrita/listagem em `mcp_connections`.
- Não foi encontrado evento Windows Application Error/Windows Error Reporting correspondente a java.exe ou kovian-desktop.exe no intervalo consultado. A causa do encerramento do processo Java não está comprovada pelo log disponível.
- Nenhuma tentativa de iniciar um segundo backend, executar migration, reparar schema ou reiniciar o aplicativo foi realizada. Exige diagnóstico isolado, backup verificado e reconciliação do schema persistente antes de qualquer ação corretiva.

## Continuidade — 11/11/2026 06:50 BRT

- Retomada via SentinelX no host `win-ruan-note`; revalidado repo `D:\GitHub\kovian`, branch `feat/kovian-private-windows-desktop`, HEAD `20296a22a1df`. Estado inicial: 87 arquivos tracked modificados, 215 untracked; 37.208 inserções / 21.608 remoções reportadas pelo snapshot. Não executar reset/stash/checkout/commit/push/merge nem limpar arquivos existentes.
- O build frontend TypeScript + Vite concluiu com sucesso (1.631 módulos). Suítes direcionadas de updater, UX Studio RK, agenda, alunos, Student 360 e operações: 109/109 testes aprovados. `scripts/validate-platform-contracts.mjs`: 2 produtos, 5 contratos, 33 módulos. `git diff --check` aprovado com avisos LF/CRLF.
- `npm run check` não está verde no estado atual: Vite build passou, mas a descoberta Node executou testes legados fora do conjunto pretendido; falhas observadas incluem `scripts/test-browser-flows.mjs` (landing não renderizou branding no ambiente headless), `tests/authenticated-web-contract.test.mjs` (referencia caminho antigo inexistente `apps/web/src/AuthGate.tsx`), além de expectativas antigas em `platform-admin-contract` e `unified-navigation-contract` que não refletem o filtro/nav atuais. Não mascarar ou remover esses testes sem atualizar seus contratos com evidência.
- Identificada divergência no teste `EnterpriseFinanceControllerTest.managerialSummaryComputesAccrualVsCashMarginAndAverageTicketDeterministically`: a consulta de inadimplência não filtrava moeda BRL. Adicionada condição `d.currency = 'BRL'` em `overdueReceivables`, com backup em `D:\GitHub\kovian-preservation\edit-backups\EnterpriseFinanceController.java.bak.20261111-064547-359304`. Após forçar recompilação da classe, Maven executa 328 testes, 0 erros, 1 falha restante: `openReceivables` esperado 2400.00, obtido 10100.00. Investigar mapeamento/Mockito stubs antes de declarar backend verde; não aplicar lenient nem alterar expectativa sem diagnóstico.
- `cargo` não está no PATH desta sessão, portanto `cargo fmt --check` não foi executado. Não tentar instalar toolchain sem autorização.
- Nenhuma migration, operação no banco persistente, reinicialização do app/backend, instalação, publicação de release, alteração de credenciais ou commit foi feita. AutoUpdater ainda depende de sessão `PLATFORM_ADMIN` real e publicação BETA assinada; não reinstalar manualmente.

## Execução SentinelX — 11/11/2026 10:00–10:06 BRT

### Ambiente e preservação
- SentinelX operacional no host RUAN-NOTE (`win-ruan-note`, agente 0.23.5).
- Repositório `D:\GitHub\kovian`, branch `feat/kovian-private-windows-desktop`, HEAD `20296a22a1df`, 6 commits à frente do remoto.
- Antes desta rodada: working tree com 87 arquivos tracked modificados e 215 untracked. Nenhum reset, clean, stash, checkout, commit ou push.
- Não foi executada migration, acesso de escrita ao banco persistente, restart, instalação ou publicação.
- Inspeção read-only não encontrou processo KOVIAN/Tauri/Java ativo nem listener nas portas 18741, 5173 ou 3000. Nenhuma tentativa de iniciar/reiniciar foi feita para não interromper o ambiente do usuário.

### Validação executada
- `npm run build`: sucesso (TypeScript + Vite, 1.631 módulos).
- `npm test -- --test-reporter=dot`: 440 testes aprovados, 0 falhas, 0 ignorados.
- `node scripts/validate-platform-contracts.mjs`: sucesso; 2 produtos canônicos, 5 contratos, 33 módulos registrados.
- `git diff --check`: sucesso; avisos de normalização LF/CRLF em arquivos já modificados.
- Maven API: 328 testes, 0 falhas, 4 skipped; BUILD SUCCESS.
- Cargo não está instalado/no PATH, portanto validação Rust/Tauri não executada.

### Correção de teste financeiro
- Diagnóstico: o matcher Mockito da consulta de liquidações em `EnterpriseFinanceControllerTest` usava `contains("FROM finance_document_settlements s")`, que também correspondia ao alias `settlement` na consulta de recebíveis abertos. O stub posterior retornava R$ 10.100,00 para o saldo aberto em vez dos R$ 2.400,00 esperados.
- Corrigido o matcher para identificar exclusivamente `SELECT COALESCE(SUM(s.amount), 0)` na consulta de caixa liquidado.
- O teste isolado passou (7/7) após forçar recompilação da classe de teste, evitando falso resultado por timestamps/build incremental.
- Suíte Maven completa passou em seguida: 328 testes executados sem falhas, 4 testes condicionais ignorados.

### Arquivos modificados nesta rodada
- `apps/api/src/test/java/com/kovian/api/finance/EnterpriseFinanceControllerTest.java`: matcher Mockito tornado específico para a consulta de recebimentos liquidados.
- `docs/EXECUTION_STATE.md`: registro desta execução.

### Pendências
- Homologação visual real no WebView2 permanece necessária; testes de contrato não substituem inspeção visual em execução.
- Toolchain Cargo/Rust indisponível.
- Não houve release assinada/publicada nem validação ponta a ponta do AutoUpdater contra canal remoto.
- A lista de 87 modificados/215 untracked permanece sujeita à auditoria histórica; não remover backups/artefatos sem classificação.


## Continuidade SentinelX — validação complementar e proteção pré-update — 11/11/2026 11:10 BRT

### Verificações executadas
- Reconfirmado o repositório `D:\GitHub\kovian`, branch `feat/kovian-private-windows-desktop`, HEAD `20296a22a1df`, 6 commits à frente do remoto. Snapshot final: 87 arquivos tracked modificados, 215 untracked, 0 staged; 38.190 inserções e 22.583 remoções. O estado amplo do working tree foi preservado.
- `npm run lint`: aprovado (`tsc --noEmit`).
- `npm test -- --test-reporter=dot`: suíte configurada no `package.json` concluída com exit code 0; nenhum teste falhou.
- `node scripts/validate-updater-config.mjs`: configuração local identificada como `PRIVATE_FIRST_INSTALL`, com updater explicitamente desabilitado para instalação ainda não provisionada. Isso é comportamento fail-closed esperado; não representa validação de canal de atualização ativo.
- `node scripts/verify-update-db-safety.mjs`: aprovado (`safe: true`, schema persistente V38, versão requerida 30, status `READY_FOR_UPDATE`). A verificação gerou backup PostgreSQL custom format em `tmp/preupdate-backups/kovian-preupdate-2026-11-11T14-09-54-213Z.dump`, SHA-256 `b62c4b6ec51116b66766fb3593c7988c3669d459117dda5475d1a97bab56155f`, 419.040 bytes, 726 entradas TOC; `pg_restore --list` confirmou a integridade estrutural. O backup é artefato de proteção, não uma migration ou alteração dos dados.
- Parser PowerShell aprovou os seis scripts operacionais: build de instalador, publicação local, verificação de instalador, preflight PostgreSQL, backup PostgreSQL e integração PostgreSQL.
- `git diff --check`: aprovado; persistem apenas avisos conhecidos de normalização LF/CRLF.

### Limites mantidos
- Não houve migration, restore, escrita no banco, reinicialização, instalação, publicação, commit, push, reset, clean, stash ou checkout.
- A configuração `PRIVATE_FIRST_INSTALL` não foi convertida para `PRIVATE_LOCAL_AUTO_UPDATE`: ativar atualização remota sem provisionamento/assinatura e aprovação administrativa reais seria inseguro.
- A toolchain Rust/Cargo segue ausente no PATH; validação nativa Tauri e homologação visual WebView2 continuam pendentes.
- Nenhum arquivo-fonte funcional foi alterado nesta rodada; a única atualização documental foi este registro. O backup PostgreSQL recém-validado foi mantido no caminho indicado.


## Continuidade SentinelX — endurecimento da persistência do AutoUpdater — 11/11/2026 11:15 BRT

### Alteração funcional
- `src-tauri/src/main.rs`: a gravação do estado `pending-update.v1.json` agora valida o envelope JSON antes da persistência atômica. Exige schema V1, versões de origem/destino limitadas e com caracteres permitidos, timestamp com estrutura ISO 8601, identificadores de tentativa e idempotência limitados, estado exclusivamente `INSTALL_REQUESTED` e canal `STABLE`/`BETA` quando informado. Mantém o limite de 64 KiB e o comportamento fail-closed.
- Foram adicionados testes unitários Rust para payload válido, tentativa ausente, canal inválido, estado não permitido, versão com path traversal, JSON inválido e payload acima do limite.
- `tests/updater-storage-path-contract.test.mjs`: novo contrato Node verifica a presença da validação e a obrigatoriedade de executá-la antes da gravação.

### Verificações executadas
- `npm run lint`: aprovado (`tsc --noEmit`).
- Testes direcionados do updater: 32/32 aprovados, incluindo o novo contrato de persistência.
- Suíte completa Node: 441/441 aprovados, 0 falhas, 0 ignorados.
- `npm run build`: aprovado (Vite 6.4.5, 1.631 módulos transformados).
- `node scripts/validate-platform-contracts.mjs`: aprovado (2 produtos canônicos, 5 contratos, 33 módulos registrados).
- `git diff --check`: aprovado; somente avisos conhecidos de normalização LF/CRLF.

### Limites e risco residual
- Rust/Cargo não estão disponíveis no PATH desta máquina. Portanto, os testes unitários Rust adicionados ainda não foram compilados/executados; o contrato Node validou a integração textual e o comportamento de guarda esperado, não substitui `cargo test`/`cargo clippy`.
- Nenhuma instalação, migration, alteração de dados, restart, publicação, assinatura, commit ou push foi executado.
- O perfil ativo continua `PRIVATE_FIRST_INSTALL`, intencionalmente sem atualização remota até provisionamento seguro.


## Continuidade SentinelX — validação bidirecional do estado pendente do AutoUpdater — 11/11/2026 11:25 BRT

### Alterações funcionais
- `src-tauri/src/main.rs`: além da validação de entrada na gravação, `desktop_updater_load_pending` agora também valida o conteúdo lido do disco e retorna `None` se o arquivo estiver ausente, ilegível ou fora do contrato. Isso impede que estado local adulterado/incompleto seja reintroduzido no fluxo de atualização após reinício.
- `src-tauri/src/main.rs`: formatação padronizada com `cargo fmt`.
- `tests/updater-storage-path-contract.test.mjs`: o contrato agora cobre também a validação na leitura e tolera formatação idiomática do Rust.

### Verificações executadas nesta rodada
- `npm run lint`: aprovado (`tsc --noEmit`).
- Suíte completa Node: 441 testes aprovados, 0 falhas, 0 ignorados.
- Testes focados do updater: 32/32 aprovados.
- `npm run build`: aprovado, Vite 6.4.5, 1.631 módulos.
- API Maven via `apps/api/mvnw.cmd -B test`: BUILD SUCCESS, 328 testes, 0 falhas, 0 erros, 4 testes condicionais ignorados.
- `node scripts/validate-platform-contracts.mjs`: aprovado (2 produtos canônicos, 5 contratos, 33 módulos registrados).
- `cargo fmt --manifest-path src-tauri/Cargo.toml --all -- --check`: aprovado. A toolchain estava instalada em `%USERPROFILE%\.cargo\bin` embora não estivesse no PATH do processo SentinelX.
- `git diff --check`: aprovado, com avisos preexistentes/recorrentes de normalização LF/CRLF.

### Limitação nativa identificada
- `cargo test --manifest-path src-tauri/Cargo.toml --locked` foi tentado e não pôde compilar: o target `stable-x86_64-pc-windows-msvc` requer `link.exe`, que não foi encontrado. `vswhere` também não encontrou instalação Visual Studio/Build Tools com VC Tools. Não instalei toolchain/Build Tools sem autorização, para evitar downloads e alterações de sistema. Assim, o código Rust está formatado, mas testes e compilação Tauri nativos ainda não estão homologados.
- `mvn` global não existe; o Maven Wrapper do repositório foi usado com sucesso. Uma invocação inicial com `-Dstyle.color=never` foi interpretada pelo wrapper como fase inválida; a execução correta `mvnw.cmd -B test` terminou com sucesso.
- Não houve migration, escrita no banco persistente, restart do aplicativo, instalação, publicação, assinatura de release, commit, push, reset, clean, stash ou checkout.
- O perfil de atualização permanece `PRIVATE_FIRST_INSTALL`, com updater remoto desabilitado até provisionamento e autorização seguros.


## Correção de navegação e visibilidade dos módulos — 2026-11-11

- Diagnóstico: painéis de Financeiro, Serviços, Contratos/Planos e subáreas administrativas não estavam consistentemente vinculados à área principal selecionada. Algumas subáreas da Agenda dependiam apenas de agendaSubArea, podendo permanecer visíveis após a troca do menu principal.
- Correções em src/AuthGate.tsx:
  - Financeiro agora só é exibido quando activeArea === finance.
  - Serviços e Contratos/Planos agora só são exibidos em Administração > Serviços & Planos.
  - Identidade visual e Dados do negócio agora exigem Administração > Studio RK & Marca.
  - Equipe e Auditoria agora exigem Administração e a subárea correspondente.
  - Calendário, lista, turmas, disponibilidade e recursos da Agenda agora exigem simultaneamente Agenda e a subárea selecionada.
  - Navegação contextual da Agenda não permanece exposta quando o usuário troca para outra área.
- Regressão adicionada em tests/unified-navigation-contract.test.mjs para impedir que os painéis escapem de suas áreas principais/contextuais.
- Auditoria estática inicial de botões: não foram encontrados handlers vazios onClick={() => {}}; botões de formulário sem onClick são submit buttons vinculados a onSubmit. A auditoria estática não substitui homologação de cada fluxo na interface.
- Validações após as guardas finais da Agenda: 38/38 testes direcionados de navegação/agenda/UX aprovados; lint TypeScript aprovado; build Vite aprovado (1.631 módulos); validação de contratos aprovada (2 produtos canônicos, 5 contratos, 33 módulos); git diff --check aprovado. A suíte completa repetida após as alterações passou 442/442 testes Node (0 falhas, 0 ignorados).
- Nenhuma migration, escrita no banco, restart, instalação, publicação, commit, push, reset, clean, stash ou checkout foi executado.


## Correções adicionais de navegação e usabilidade — 2026-11-11

- Removida a navegação legada `live-module-nav` de quatro itens que duplicava a sidebar unificada de oito áreas. A sidebar passa a ser a única navegação principal do workspace autenticado.
- Corrigida a navegação da Agenda: as cinco abas (Calendário, Lista de atendimentos, Turmas, Reposições e Configurações) permanecem visíveis inclusive quando Calendário é a subárea ativa. Cada painel continua protegido pela área principal e subárea selecionadas.
- Corrigida a navegação mobile: o componente usa `is-mobile-open`, mas as regras CSS antigas esperavam `is-open`. Adicionadas regras de drawer responsivo, backdrop, rolagem interna, safe-area, estado ARIA `aria-expanded` e respeito a `prefers-reduced-motion`.
- Controle de acesso visual: a opção Administração é exibida na sidebar e na paleta de comandos somente para OWNER/ADMIN. A seleção da área Administração retorna à visão geral das configurações, sem reabrir uma subárea antiga. O perfil exibido no rodapé agora reflete o papel real do membro.
- Auditoria estática via TypeScript AST nos arquivos TSX: nenhum elemento `<button>` sem `onClick` e fora de formulário com `onSubmit` foi encontrado; os botões sem handler explícito são submits de formulários. Não foram encontrados handlers `onClick` vazios. Botões desabilitados por loading, permissões ou pré-condições continuam intencionalmente protegidos; a auditoria estática não substitui teste real de cada operação/API.
- A demonstração `DemoDashboard` é explicitamente isolada em `src/main.tsx` pela variável `VITE_KOVIAN_DEMO_MODE=true`; suas alterações são locais e não substituem operações autenticadas da API. Não foi alterado o modo de demonstração.
- Testes após as correções finais: 63/63 contratos direcionados de navegação, mobile e UX aprovados; suíte Node completa 444/444 (0 falhas, 0 ignorados); `npm run lint` aprovado; `npm run build` aprovado (1.631 módulos); `scripts/validate-platform-contracts.mjs` aprovado (2 produtos canônicos, 5 contratos, 33 módulos); `git diff --check` aprovado. Resultado final: FINAL VALIDATIONS PASSED.
- Limite da homologação: não foi feita navegação visual manual no WebView2 nem chamada real de cada botão com uma sessão autenticada; isso ainda requer execução do aplicativo com backend/API disponível e perfis OWNER, ADMIN, MANAGER, STAFF e VIEWER.
- Nenhuma migration, escrita no banco, restart, instalação, publicação, commit, push, reset, clean, stash ou checkout foi executado.
