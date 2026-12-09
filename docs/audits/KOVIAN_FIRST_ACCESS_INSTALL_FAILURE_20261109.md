# KOVIAN 1.0.1 — Diagnóstico e correção do primeiro acesso (09/11/2026)

## Sintoma observado

A tela de primeiro acesso do Studio RK autentica o proprietário localmente e mostra o formulário, mas ao iniciar o provisionamento exibe: `The Kovian service is temporarily unavailable.`

## Causa raiz confirmada

- O processo desktop e o backend Java iniciam normalmente. O endpoint de health respondeu HTTP 200 e o PostgreSQL local estava saudável na porta loopback 5434.
- O backend registrou `BadSqlGrammarException` no pedido de criação. O log PostgreSQL forneceu a causa específica: `new row violates row-level security policy for table tenants`, no `INSERT INTO tenants` ocorrido em 09/11/2026 às 14:41:53 UTC.
- O banco local permanece no Flyway V38. As políticas RLS exigem que `kovian.tenant_id` corresponda ao novo tenant antes do primeiro INSERT.
- O JAR instalado foi inspecionado diretamente. A classe `WorkspaceProvisioningController.class` nele contida não possui qualquer referência a `set_config` nem à chave `kovian.tenant_id`, enquanto o código-fonte atual já define o contexto tenant transaction-local antes do INSERT. Portanto, o instalador 1.0.1 distribuiu uma versão anterior do backend e não incorporou a correção de bootstrap existente no repositório.
- A mensagem mostrada pela interface é o fallback genérico para HTTP 5xx. Não é uma falha de conexão com o PostgreSQL.

## Evidência de preservação dos dados

- Antes e depois do erro: 45 tenants existentes e 0 registros em `workspace_provisioning_requests`.
- A tentativa falhou na primeira inserção do tenant; a transação foi revertida pelo PostgreSQL.
- Um ensaio isolado com `SET LOCAL ROLE kovian_app`, contexto transaction-local e INSERT sob RLS foi aprovado com `ROLLBACK`; nenhum dado foi persistido.
- Flyway permanece em V38. Nenhuma migração, correção de dados, reset ou limpeza foi executada no banco local.

## Correção preparada no repositório

- `WorkspaceProvisioningController` agora captura o valor retornado por `set_config('kovian.tenant_id', ?, true)`, valida que corresponde ao UUID do tenant recém-gerado e só então executa o INSERT protegido por FORCE RLS.
- Criado contrato de regressão em `tests/security-rls-migrations.test.mjs` que exige a definição e verificação do contexto antes do INSERT.
- Criado `scripts/apply-first-access-hotfix.ps1`. O script recusa execução enquanto KOVIAN/Java estiver ativo, valida os hashes do JAR original e do hotfix, cria backup antes da substituição e restaura o original caso a troca falhe.

## Hotfix binário preparado

- Arquivo: `artifacts/private-install-hotfix/kovian-api-0.1.0-SNAPSHOT-first-access-hotfix.jar`.
- O hotfix foi derivado do JAR efetivamente instalado e altera somente `BOOT-INF/classes/com/kovian/api/tenant/WorkspaceProvisioningController.class`.
- Inventário de 702 entradas preservado; todas as demais classes, dependências, configurações e migrações mantêm bytes idênticos ao JAR instalado.
- SHA-256 do JAR original: `D205E6A5502D8907BA2FBD57B411B04D19A48D2DEC810FB271AEAF8453812150`.
- SHA-256 do hotfix: `F9F2A2713EE8B1399D8262E5975763A5D52E40C32B01240033CB9CA807B28B45`.
- O hotfix não inclui V39, V40 ou V41 e não altera o esquema. Continua compatível com o banco local V38.

## Validação

- `npm test`: 334/334 aprovados, 0 falhas, 0 skips.
- `tests/security-rls-migrations.test.mjs`: 13/13 aprovados.
- `scripts/run-postgres-integration.ps1`: PostgreSQL 16.15 descartável, V1–V41, 339 testes Maven executados, 0 falhas, 0 erros e 1 skip; roles restritas e FORCE RLS aprovados.
- `apps/api/mvnw.cmd -Dtest=WorkspaceProvisioningControllerTest test`: 3/3 aprovados.
- `node scripts/validate-platform-contracts.mjs`: aprovado (33 módulos).
- `git diff --check`: aprovado.
- O script de aplicação foi executado como teste de pré-condição e recusou corretamente a atualização porque KOVIAN ainda estava aberto; confirmou que não alteraria arquivos nessa condição.

## Próxima ação operacional

Fechar completamente o KOVIAN para liberar o JAR atualmente carregado pelo processo Java. Depois disso, o script de hotfix pode substituir o backend com backup e hash verificado. Só então reabrir o aplicativo e repetir o primeiro acesso. O banco local deve continuar em V38 durante esse hotfix.

## Limites

Nenhum arquivo instalado foi substituído nesta rodada, porque o aplicativo estava em execução. Nenhum tenant foi criado, nenhum dado existente foi apagado e nenhuma migração local ou remota foi executada. Não houve alteração no Supabase, commit, push ou deploy.

## Complemento — navegação após criação do workspace (09/11/2026)

- Após o hotfix do backend, a criação dos espaços foi confirmada no banco. A tela de sucesso continuava sem menu porque `LiveWorkspace` não consumia a propriedade `initialWorkspaces` e tentava recarregar a lista usando OIDC em vez da autenticação `desktop-local`.
- Corrigida a inicialização da lista e do tenant selecionado, corrigido o modo de autenticação do recarregamento e persistida somente a preferência não sensível do slug do workspace. O fluxo dá preferência ao workspace Studio RK no primeiro acesso privado e respeita uma escolha previamente salva.
- Os dois novos workspaces existentes foram confirmados como ativos com OWNER: `Studio RK` e `RK Studio`. Nenhum foi excluído/mesclado; o painel deve abrir com Studio RK selecionado.
- Versão de pacote preparada para 1.0.2. O novo pacote preservará o JAR V38 do hotfix para não disparar V39–V41 neste update de interface.
- Contratos desktop: 14/14 aprovados; suíte Node: 339/339; build frontend 1.625 módulos; `git diff --check` aprovado.
- Instalador 1.0.2 NSIS está em processo de compilação. Ainda não foi instalado nem substituiu o app 1.0.1 em execução.


## Fechamento da navegação e instalação 1.0.2 (09/11/2026)

- A correção da seleção de workspace foi empacotada no KOVIAN 1.0.2 NSIS e instalada com sucesso via `/S /P /UPDATE` depois de confirmar que nenhum processo KOVIAN/Java estava ativo.
- SHA-256 do instalador distribuído: `55367C295BC100B7AF5BB9E00DFA21287D7A87AE95C218F3A1AEFF6BC04E91F8`. Executável instalado ProductVersion/FileVersion 1.0.2.
- Antes da atualização, cópias do executável 1.0.1 e do JAR V38 hotfixed foram preservadas em `artifacts/installers/historical-first-install/`.
- JAR instalado após o update continua com SHA `F9F2A2713EE8B1399D8262E5975763A5D52E40C32B01240033CB9CA807B28B45`; nenhum V39–V41 foi introduzido pelo update.
- App 1.0.2 iniciado; health HTTP 200, readiness UP e banco UP. Flyway registrou V38 e nenhuma migração necessária.
- PostgreSQL local confirma 47 tenants, 2 solicitações de provisionamento e versão V38. Os 45 tenants anteriores e os dois novos workspaces foram mantidos sem remoção/merge. Studio RK é a preferência de abertura; RK Studio permanece intacto.
- Validação final após instalação: 339 testes Node aprovados, 0 falhas/0 skips; `git diff --check` aprovado.
- A tela deve agora abrir no painel com navegação lateral e barra superior. A confirmação visual final permanece dependente da observação da interface pelo usuário, pois não foi coletada captura automatizada do WebView nesta rodada.


## Segunda causa raiz confirmada: listagem inicial de workspaces sob FORCE RLS (09/11/2026)

A versão 1.0.2 ainda apresentava o `FirstAccessWizard` porque `TenantWorkspaceController` consultava diretamente `users`, `tenant_memberships` e `tenants`. A aplicação usa `kovian_app`; antes de selecionar um tenant, o RLS permite visualizar a identidade, mas oculta as memberships (reprodução: 1 usuário visível, 0 memberships visíveis). A função `public.kovian_list_active_workspaces(text,text)`, SECURITY DEFINER e com search_path fixo, retorna corretamente as 3 memberships OWNER da identidade local.

Correção: o controller agora delega a listagem a `TenantAccessService.listActiveMemberships(jwt)`, que utiliza a função segura. O controller não faz mais joins diretos nas tabelas protegidas. Os testes Java e Node foram atualizados para proteger esse contrato.

Validação até este ponto: Maven clean verify passou (298 testes, 0 falhas, 0 erros, 4 skips); teste Java do controller 2/2; contrato Node específico 9/9; suíte Node 339/339; frontend build passou. O instalador 1.0.3 está sendo gerado, ainda não aplicado. O backend empacotado preserva V38 e contém somente o patch de classes necessário; não deve aplicar V39–V41 neste update.

Workspaces preservados: `studio-rk-a7755af8`, `rk-studio-40bff28e` e `studio-rk-107ccc98`. Nenhum foi removido ou mesclado.


## Confirmação operacional após hotfix direto (09/11/2026)

- O backend V38 corrigido foi instalado diretamente na pasta privada do KOVIAN 1.0.2, com backup do JAR anterior e verificação SHA-256 antes/depois. Nenhum executável foi removido nem atualização de schema foi executada.
- Executável permanece 1.0.2; o novo JAR instalado tem SHA-256 `ACBB9A9EE044EFBEFB2916F63CB53EA96F3217FBEF93F43FFC00FF6DF509945E` e contém somente V1–V38.
- App iniciado; backend HTTP 200, liveness/readiness/database UP, Flyway V38 e `No migration necessary`. Banco: 48 tenants, 3 memberships do owner atual, schema V38.
- Árvore de acessibilidade do WebView confirma o dashboard principal aberto, sem FirstAccessWizard: menu lateral Início, Alunos, Agenda, Treinos, Avaliações, Nutrição, Financeiro, Relatórios, Mensagens e Configurações; barra superior e conteúdo do dia visíveis.
- A seleção atual é o workspace `RK Studio`, enquanto a identidade visual principal é Studio RK. Todos os workspaces Studio RK/RK Studio permanecem preservados, sem exclusão ou merge.
- Node suite atual: 340/340 aprovados, zero falhas. Build frontend aprovado; Maven clean verify anterior: 298 testes, zero falhas/erros, 4 skipped; testes Java direcionados de serviço: 11/11.
- O usuário já pode utilizar o dashboard instalado. A geração da distribuição NSIS 1.0.3 permanece independente e não bloqueia o uso imediato da versão 1.0.2 corrigida.
