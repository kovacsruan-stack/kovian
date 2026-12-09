# KOVIAN Desktop — correção da entrada no workspace (09/11/2026)

## Sintoma

Após o primeiro acesso, o aplicativo mostrava a confirmação de criação do negócio e três painéis recolhidos (configuração do negócio, atividade do assistente e assinatura), mas não apresentava menu lateral, barra superior ou botão evidente para continuar.

## Causa raiz

1. A inicialização Tauri já chamava `listWorkspaces` com `auth.mode = desktop-local` e entregava o resultado em `LiveWorkspace` pela propriedade `initialWorkspaces`.
2. `LiveWorkspace` ignorava essa propriedade: inicializava `workspaces` como `[]` e `selectedSlug` como string vazia.
3. O efeito de carregamento seguinte chamava `loadWorkspaces(user)`, que sempre utilizava `accessToken`/OIDC. No perfil Windows local, a autenticação válida é `desktop-local`; portanto a segunda consulta não era compatível com a sessão.
4. Como `selected` permanecia nulo, o JSX ocultava `StudioRkSidebar` e `StudioRkTopBar`, deixando somente a área de configuração sem uma ação evidente para entrar no painel.

## Correção no código

- `LiveWorkspace` agora inicializa `workspaces` com `initialWorkspaces` recebido do bootstrap desktop.
- O `selectedSlug` é inicializado a partir das memberships realmente retornadas pelo backend.
- Para o primeiro acesso privado Studio RK, a preferência inicial seleciona o workspace chamado `Studio RK`; se houver preferência local válida, ela é respeitada; caso contrário, usa o primeiro workspace autorizado.
- `loadWorkspaces` agora mantém a autenticação `desktop-local` quando existe `desktopSession`, usando `sessionToken` e `loopbackPort`; OIDC continua sendo usado apenas no fluxo web.
- O slug do workspace selecionado é salvo localmente como preferência de interface. Nenhum token, credencial ou segredo é armazenado nesse valor.
- O callback do `FirstAccessWizard` persiste o slug recém-criado antes de montar o workspace principal.
- Versão do desktop elevada de 1.0.1 para 1.0.2 em `package.json`, `package-lock.json`, `src-tauri/Cargo.toml`, `src-tauri/Cargo.lock` e `src-tauri/tauri.conf.json`.

## Dados observados (somente leitura)

- O PostgreSQL local contém 47 tenants e 2 solicitações de provisionamento do proprietário atual.
- Os dois espaços criados nessa rodada estão ativos: `Studio RK` (`studio-rk-a7755af8`) e `RK Studio` (`rk-studio-40bff28e`). Ambos têm membership OWNER ativa e perfil FITNESS com fuso America/Sao_Paulo e o telefone fornecido.
- Os 45 tenants anteriores foram preservados. Nenhum dos dois espaços foi removido, renomeado ou mesclado; o workspace de preferência é `Studio RK`.
- O banco local continua no Flyway V38. O JAR de instalação usado nesta atualização é o hotfix com migrações até V38, para impedir aplicação incidental de V39–V41 nesta atualização de interface.

## Testes

- `tests/private-desktop-contract.test.mjs`: 14/14 aprovados.
- `npm test`: 339/339 aprovados, 0 falhas e 0 ignorados.
- `npm run build`: TypeScript e Vite aprovados; 1.625 módulos transformados.
- `git diff --check`: aprovado.

## Distribuição

- Instalador anterior: KOVIAN 1.0.1.
- Pacote corretivo em preparação: KOVIAN 1.0.2, perfil PRIVATE_FIRST_INSTALL, NSIS, com frontend atualizado e JAR V38 hotfix.
- A instalação em uso não foi substituída nesta etapa; o instalador precisa ser verificado e instalado com o aplicativo fechado.
- Nenhuma migração de banco, alteração Supabase, envio WhatsApp, escrita MFIT, commit ou push foi executado.

## Distribuição e instalação 1.0.2 concluídas (09/11/2026)

- `scripts/build-windows-installer.ps1 -BundleType NSIS -Profile PRIVATE_FIRST_INSTALL -Channel BETA -SkipBackendVerify` terminou com exit code 0. Build Tauri/Rust release e NSIS concluídos; instalador gerado em `artifacts/installers/KOVIAN_1.0.2_x64-setup.exe` (94.383.154 bytes; SHA-256 `55367C295BC100B7AF5BB9E00DFA21287D7A87AE95C218F3A1AEFF6BC04E91F8`). Perfil PRIVATE_FIRST_INSTALL manteve o updater desligado e usou `--no-sign`; não é uma release assinada de distribuição pública.
- A execução `npm run check` dentro do build passou: TypeScript/Vite e 339 testes Node, 339 aprovados, 0 falhas, 0 ignorados. Rust release build concluiu; linker emitiu warnings LNK4099 de PDBs ausentes para bibliotecas MSVC, sem impedir o link ou o bundle.
- Antes da instalação foram guardados backups do executável 1.0.1 e do JAR V38 hotfixed. Atualização NSIS foi executada no modo privado corrente `/S /P /UPDATE`, após confirmar que KOVIAN/Java estavam fechados. Exit code 0.
- Executável instalado agora reporta ProductVersion/FileVersion `1.0.2`. JAR instalado mantém SHA-256 `F9F2A2713EE8B1399D8262E5975763A5D52E40C32B01240033CB9CA807B28B45`, preservando exatamente o backend corrigido e as migrações até V38.
- KOVIAN 1.0.2 foi iniciado após atualização; backend retornou HTTP 200 com readiness UP e banco UP. Logs confirmaram Flyway V38 e `No migration necessary`.
- Pós-instalação: banco local continua com 47 tenants, 2 solicitações de provisionamento e schema V38. Nenhum tenant foi removido/mesclado; nenhum dado foi apagado; Supabase não foi acessado.
- A navegação corrigida é entregue pela nova versão instalada. A aplicação foi iniciada, mas não há captura automatizada/inspeção visual do WebView nesta auditoria; a confirmação visual final é a presença do menu lateral e barra superior no painel Studio RK.


## Segunda causa raiz — listagem inicial bloqueada por RLS (09/11/2026)

### Sintoma reproduzido

A versão 1.0.2 continuou exibindo `FirstAccessWizard`. O banco local continha workspaces ativos e memberships OWNER ativas, mas a chamada inicial `/api/me/workspaces` retornava uma lista vazia.

### Evidência técnica

- A API executa com o papel PostgreSQL `kovian_app` e o owner autenticado tem issuer `https://desktop.local.kovian`, subject `desktop-owner-ruan`.
- Sob `SET LOCAL ROLE kovian_app`, uma consulta direta a `users` encontra o usuário, porém `tenant_memberships` retorna zero linhas sem tenant context. Esse é o comportamento esperado das políticas FORCE RLS antes de um workspace ser selecionado.
- A função existente `public.kovian_list_active_workspaces(text,text)` é SECURITY DEFINER, tem `search_path` fixo e retorna corretamente 3 memberships ACTIVE ao mesmo papel `kovian_app` para a identidade autenticada.
- `TenantWorkspaceController` ignorava a camada `TenantAccessService` e consultava `users JOIN tenant_memberships JOIN tenants` diretamente. O RLS ocultava as associações; o frontend interpretava a resposta vazia como primeiro acesso e voltava a mostrar o wizard.

### Correção implementada

- `TenantWorkspaceController` agora recebe `TenantAccessService` por injeção de dependência e delega a listagem a `listActiveMemberships(jwt)`.
- A resposta mantém os mesmos campos públicos (`tenantId`, `tenantSlug`, `displayName`, `role`, `membershipId`), mas usa a função de banco já desenhada para descobrir workspaces antes da seleção de tenant.
- O teste `TenantWorkspaceControllerTest` agora verifica a delegação para o serviço e a rejeição de chamadas sem JWT.
- O teste `api-foundation-contract.test.mjs` foi atualizado para exigir o uso do resolver SECURITY DEFINER e proibir joins diretos nas tabelas protegidas no controller.
- O JAR V38 foi atualizado apenas com as classes compiladas `TenantWorkspaceController` e `TenantWorkspaceController$WorkspaceMembershipView`. O `TenantAccessService.class` foi verificado byte a byte como idêntico ao baseline V38. O JAR resultante mantém exatamente as migrações V1–V38; nenhuma V39–V41 é incluída.

### Validação

- PostgreSQL local sob `kovian_app`: usuário visível = 1; memberships por SELECT direto = 0; função segura = 3 memberships (OWNER) — causa e correção reproduzidas.
- Maven `clean verify`: BUILD SUCCESS, 298 testes, 0 falhas, 0 erros, 4 skipped. `TenantWorkspaceControllerTest`: 2/2 aprovados.
- Contrato `api-foundation-contract.test.mjs`: 9/9 aprovados.
- Node suite após atualização do contrato: 339/339 aprovados, 0 falhas e 0 skipped.
- Frontend Vite/TypeScript: 1.625 módulos transformados, build aprovado.
- Nova distribuição 1.0.3 em compilação; ainda não instalada nesta validação.

### Workspaces existentes

No momento da auditoria há três memberships ACTIVE do mesmo proprietário: `Studio RK` (`studio-rk-a7755af8`), `RK Studio` (`rk-studio-40bff28e`) e `Studio RK` (`studio-rk-107ccc98`). Não foram excluídos, renomeados ou mesclados. A nova tela usará o workspace `Studio RK` retornado pelo resolver; a preferência local salva permanece prioritária quando existir.


## Hotfix aplicado diretamente na instalação existente — confirmação operacional (09/11/2026)

- Para não depender do instalador 1.0.3, foi aplicado o JAR V38 corrigido diretamente na instalação já existente KOVIAN 1.0.2. O executável permaneceu em versão 1.0.2; apenas o backend empacotado foi substituído.
- Antes da substituição, guardado backup do JAR instalado em `artifacts/installers/historical-first-install/kovian-api-v38-installed-1.0.2-pre-workspace-list-hotfix.jar` (SHA-256 `F9F2A2713EE8B1399D8262E5975763A5D52E40C32B01240033CB9CA807B28B45`).
- Novo JAR instalado: `C:\Users\Ruan\AppData\Local\Programs\KOVIAN\_up_\artifacts\private-install\kovian-api-0.1.0-SNAPSHOT.jar`, SHA-256 `ACBB9A9EE044EFBEFB2916F63CB53EA96F3217FBEF93F43FFC00FF6DF509945E`; contém exatamente V1–V38 e o patch do `TenantWorkspaceController` usando `TenantAccessService`/função SECURITY DEFINER.
- KOVIAN 1.0.2 foi iniciado após a troca. Backend health HTTP 200, liveness/readiness/database UP. Log Flyway: versão 38 e `No migration necessary`.
- Contagem pós-start: 48 tenants, 3 memberships do owner atual, Flyway V38. Não houve exclusão, merge ou migração V39–V41.
- Inspeção da árvore de acessibilidade da janela WebView (read-only) confirmou que o `FirstAccessWizard` não está mais renderizado e o dashboard foi carregado: menu lateral com Início, Alunos, Agenda, Treinos, Avaliações, Nutrição, Financeiro, Relatórios, Mensagens e Configurações; barra superior com busca, notificações e Novo Atendimento; conteúdo Meu dia de trabalho e Primeiros Passos.
- A preferência de workspace atualmente selecionada aparece como `RK Studio` (a marca visual principal continua Studio RK). Os registros `Studio RK` originais também foram mantidos; a seleção atual é uma escolha de preferência local e pode ser ajustada sem apagar nenhum workspace.
- Testes atuais: Node 340/340 aprovados; Maven `clean verify` anterior: 298 testes, zero falhas/erros, 4 skips; Maven targeted service tests: 11/11; `git diff --check` aprovado.
- Instalador NSIS 1.0.3 permanece separado/em preparação e não foi instalado. O usuário já pode iniciar e usar o dashboard da versão 1.0.2 com o backend corrigido.
