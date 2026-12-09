# KOVIAN 2.0 — Auditoria Independente Pós-PROMPT 30

- Data: 2026-11-08
- Repositório: D:\GitHub\kovian
- Host: win-ruan-note
- Branch: feat/kovian-private-windows-desktop
- HEAD observado: 8bc9f4b8abc4
- Escopo: código, configuração, Git, PostgreSQL persistente, artefatos e release.
- Alterações de produto nesta auditoria: nenhuma.
- Decisão: NÃO APROVADO PARA RELEASE OU HOMOLOGAÇÃO FINAL.

## 1. Parecer executivo

O PROMPT 30 introduziu mudanças reais: migration V33 aplicada, role kovian_runtime criada, 68 tabelas com RLS e FORCE RLS, JAR e runtime Java presentes, hash do JAR igual ao manifesto.

Entretanto, há bloqueadores que invalidam a declaração de que o isolamento e a inicialização autônoma estão integralmente homologados:

1. TenantTransactionExecutor ignora falhas ao trocar para kovian_runtime.
2. O DataSource desktop continua usando kovian como usuário padrão; no banco, kovian é SUPERUSER e BYPASSRLS.
3. Os testes RLS usam uma role de teste diferente e executam manualmente SET LOCAL ROLE nos callbacks.
4. Quatorze tabelas FORCE RLS não possuem policy, incluindo users e tenants, consultadas no fluxo de membership.
5. O script de primeiro provisionamento não recupera nem persiste a senha no cofre DPAPI no fluxo auditado.
6. Tauri considera qualquer socket aberto na porta 5434 como PostgreSQL pronto e usa caminhos relativos para um script ausente dos recursos do bundle.
7. O cache anti-replay apaga nonces ainda válidos quando excede 4.096 entradas.
8. Não existe instalador MSI/EXE no bundle local.

## 2. Evidências verificadas

### Git
- Branch: feat/kovian-private-windows-desktop.
- HEAD: 8bc9f4b8abc4.
- Staged: 0; unstaged: 58; untracked: 91.
- git diff --check terminou com código 0; houve avisos de normalização LF/CRLF.
- Nenhum comando Git destrutivo, commit ou push foi executado.

### PostgreSQL persistente
- Contêiner kovian-local-persistent-postgres-1: Up / healthy.
- Bind observado: 127.0.0.1:5434.
- Flyway latest: V33, sucesso.
- Tabelas de negócio: 68.
- RLS habilitado: 68.
- FORCE RLS: 68.
- Policies: 54 em 54 tabelas.
- Tabelas sem policy: 14.

Roles consultadas diretamente:
- kovian: LOGIN, SUPERUSER, BYPASSRLS, CREATEDB e CREATEROLE.
- kovian_runtime: NOLOGIN, NOSUPERUSER, NOBYPASSRLS, NOCREATEDB e NOCREATEROLE.
- Associação kovian_runtime concedida a kovian, com SET permitido.
- SET LOCAL ROLE kovian_runtime funcionou em SQL manual; current_user retornou kovian_runtime.

Contagens com conexão administrativa:
- users: 37.
- tenants: 30.
- tenant_memberships: 37.

Após SET LOCAL ROLE kovian_runtime, sem contexto de tenant:
- users visíveis: 0.
- tenants visíveis: 0.
- tenant_memberships visíveis: 0.

TenantAccessService consulta users JOIN tenant_memberships JOIN tenants. Portanto, migrar diretamente a conexão principal para runtime quebraria a resolução de membership sem uma estratégia separada de autenticação/bootstrap.

### Artefatos
JAR:
- Caminho: artifacts/private-install/kovian-api-0.1.0-SNAPSHOT.jar.
- Tamanho: 65.868.351 bytes.
- SHA-256: d8b620296dec5612eb97b562408b6b24472a3e0ab5263864639321a0a19c040e.
- Hash corresponde ao manifesto.
- JAR contém DesktopVaultEnvironmentPostProcessor.class e a migration V33.

Runtime Java existe em artifacts/private-install/runtime/java-runtime/bin/java.exe.

Não foram encontrados src-tauri/target/release nem src-tauri/target/release/bundle. Não há MSI/EXE local. O workflow Windows está configurado, mas não foi comprovada execução concluída ou publicação.

O manifesto declara 567/567 testes; o relatório de remediação declara 568/568. A metodologia de contagem precisa ser uniformizada.

## 3. Achados

### AUD-01 — Falha aberta na troca de role RLS
- Prioridade: P0.
- Status: confirmado.
- Arquivo: apps/api/src/main/java/com/kovian/api/tenant/TenantTransactionExecutor.java, linhas 62–67.
- Evidência: SET LOCAL ROLE kovian_runtime está em try/catch (Exception ignored). A execução continua após qualquer exceção.
- Impacto: se a troca de role falhar, a transação continua com a role anterior. No banco atual, a role padrão é superusuária com BYPASSRLS.
- Esperado: qualquer falha na troca deve abortar a transação.
- Recomendação: fail-closed em runtime; mocks devem usar adaptador explícito de teste.

### AUD-02 — DataSource desktop ainda usa superusuário
- Prioridade: P1.
- Status: confirmado.
- Arquivo: apps/api/src/main/resources/application-desktop.yml, linha 8.
- Evidência: username default kovian; pg_roles confirma rolsuper=true e rolbypassrls=true.
- Impacto: consultas fora de transações protegidas permanecem com privilégios elevados. A role runtime é NOLOGIN e só é assumida em um caminho específico.
- Esperado: separar identidades de runtime, bootstrap/autenticação e migrations.
- Recomendação: conexão normal da aplicação não deve usar superusuário.

### AUD-03 — Teste RLS não valida role de produção
- Prioridade: P1.
- Status: confirmado.
- Arquivo: apps/api/src/test/java/com/kovian/api/tenant/TenantRlsPostgresIntegrationTest.java.
- Evidência: cria kovian_rls_test_runtime e executa SET LOCAL ROLE kovian_rls_test_runtime manualmente dentro dos callbacks de executeForTenant.
- Impacto: os testes podem passar mesmo se a troca de role do TenantTransactionExecutor estiver quebrada ou for ignorada.
- Esperado: verificar current_user = kovian_runtime dentro do callback, sem troca manual.
- Recomendação: testar a role real de produção e garantir rollback se a troca falhar.

### AUD-04 — Quatorze tabelas FORCE RLS sem policies
- Prioridade: P1.
- Status: confirmado; intenção funcional não documentada.
- Tabelas: customer_accounts, customer_password_resets, customer_portal_rate_limits, customer_portal_sessions, platform_admin_rate_limits, platform_admin_sessions, platform_admins, platform_audit_events, platform_settings, saas_plans, stripe_webhook_events, tenant_payment_webhook_events, tenants e users.
- Evidência: consultas pg_policies e pg_class.
- Impacto: ausência de policy nega acesso à role runtime. users e tenants são usadas na resolução de membership. Atualmente essa consulta ocorre antes da troca de role, usando a conexão superusuária.
- Esperado: classificar cada tabela como tenant-scoped, global, auth/bootstrap ou administrativa e implementar policies/interfaces controladas.
- Recomendação: desenhar fluxo de autenticação/bootstrap de menor privilégio.

### AUD-05 — Provisionamento inicial DPAPI incompleto
- Prioridade: P1.
- Status: confirmado por inspeção estática.
- Arquivo: scripts/start-desktop-postgres.ps1, linhas 38–52 e 104–106.
- Evidência: se credentials.vault.json existe, o script apenas registra que o Spring obterá a credencial; não descriptografa o slot nem define KOVIAN_DATABASE_PASSWORD. Se o arquivo não existe, gera segredo aleatório apenas na variável do processo, sem persistir pelo vault. O Compose exige a variável.
- Impacto: o primeiro provisionamento não estabelece uma credencial durável compartilhada entre Docker e backend.
- Esperado: provisionamento atômico e idempotente do segredo DPAPI, usado tanto pelo PostgreSQL quanto pelo backend.
- Recomendação: testar instalação limpa, vault existente, banco existente e reboot.

### AUD-06 — Tauri não comprova identidade/saúde do PostgreSQL
- Prioridade: P1.
- Status: confirmado.
- Arquivo: src-tauri/src/main.rs, linhas 187–204.
- Evidência: ensure_desktop_postgres_service retorna Ok imediatamente quando qualquer processo aceita TCP em 127.0.0.1:5434.
- Impacto: serviço não relacionado pode ser tratado como PostgreSQL pronto; o script de validação nem é executado nesse caminho.
- Esperado: validar identidade do contêiner, versão, banco e autenticação PostgreSQL.
- Recomendação: usar sonda PostgreSQL autenticada e validar contêiner/volume.

### AUD-07 — Inicializador não resolvido de forma portátil no bundle
- Prioridade: P1.
- Status: confirmado por inspeção.
- Arquivos: src-tauri/src/main.rs e src-tauri/tauri.private-first-install.json.
- Evidência: Rust executa scripts/start-desktop-postgres.ps1 e desktop/docker-compose.desktop-postgres.yml por caminhos relativos, sem current_dir nem resolução pelo diretório de recursos. O perfil privado inclui JAR e runtime Java, mas não inclui script PowerShell nem Compose.
- Impacto: em instalação fora da raiz do repositório, Tauri não encontra os arquivos de bootstrap.
- Esperado: recursos de bootstrap incluídos no bundle e caminhos resolvidos pelo diretório de recursos Tauri.
- Recomendação: empacotar explicitamente scripts/configuração ou implementar supervisor nativo.

### AUD-08 — Cache anti-replay apaga nonces válidos
- Prioridade: P1.
- Status: confirmado.
- Arquivo: apps/api/src/main/java/com/kovian/api/desktop/DesktopLocalAuthService.java, linhas 46–47 e 205–216.
- Evidência: acima de 4.096 entradas, remove expirados e, se ainda exceder o limite, chama seenNonces.clear().
- Impacto: nonces válidos são esquecidos; requisições já processadas podem ser reapresentadas dentro da janela temporal.
- Esperado: nunca apagar entradas válidas para recuperar capacidade.
- Recomendação: cache bounded concorrente que rejeite novas requisições quando cheio, sem clear global, com testes de overflow e concorrência.

### AUD-09 — Janela temporal diverge da documentação
- Prioridade: P2.
- Status: confirmado.
- Arquivos: DesktopLocalAuthService.java, linha 46 e 196; docs/SECURITY.md, linhas 14, 29 e 32.
- Evidência: código aceita timestamp dentro de cinco minutos em qualquer direção; documentação declara 60 segundos no passado e 5 segundos no futuro.
- Impacto: comportamento e contrato de segurança inconsistentes.
- Recomendação: alinhar código, testes e documentação.

### AUD-10 — Release readiness declara homologação sem instalador
- Prioridade: P1.
- Status: confirmado.
- Arquivo: docs/audits/KOVIAN_2.0_RELEASE_READINESS.md.
- Evidência: declara RELEASE CANDIDATE HOMOLOGADO, mas src-tauri/target/release/bundle não existe. Workflow configurado não comprova execução.
- Impacto: status documental não corresponde ao estado verificável dos artefatos.
- Recomendação: distinguir build configurado, build executado, instalador gerado e instalação homologada.

### AUD-11 — Verificação do script PostgreSQL é superficial
- Prioridade: P2.
- Status: confirmado.
- Arquivo: scripts/start-desktop-postgres.ps1.
- Evidência: pg_isready e TCP são usados como disponibilidade; divergência de versão e ausência de volume geram warnings, não bloqueio.
- Impacto: pode aceitar instância incorreta ou não persistente.
- Recomendação: validar autenticação, server_version, database, role, volume, migration e ownership; divergências críticas devem falhar.

### AUD-12 — Contagem de testes divergente
- Prioridade: P2.
- Status: confirmado.
- Evidência: manifesto declara 567/567; relatório PROMPT 30 declara 568/568.
- Recomendação: separar testes automatizados de drills operacionais e regenerar manifesto a partir da execução real.

## 4. Pontos positivos comprovados

- V33 aplicada no banco persistente.
- kovian_runtime existe com atributos restritos.
- Associação da role runtime está presente.
- 68/68 tabelas possuem RLS e FORCE RLS.
- SET LOCAL ROLE kovian_runtime funciona em SQL manual.
- JAR e runtime Java existem.
- SHA-256 do JAR corresponde ao manifesto.
- JAR contém a classe do EnvironmentPostProcessor e a migration V33.
- git diff --check terminou sem erro.
- Nenhum código de produto foi alterado nesta auditoria.

## 5. Limitações

- Não reexecutei npm test, npm run check ou Maven; 286/281 foram tratados como resultados declarados pelo PROMPT 30, não reexecução independente.
- Não executei primeiro provisionamento, pois isso criaria/alteraria credenciais, contêiner ou volume.
- Não executei instalação, atualização ou desinstalação; não há bundle MSI/EXE local.
- Não executei testes destrutivos nem modifiquei dados persistentes.
- Não realizei pentest de rede/processos locais.

## 6. Matriz de decisão

| Área | Resultado |
|---|---|
| Migration V33 e catálogo RLS | Parcialmente aprovado |
| Isolamento efetivo em produção | Não aprovado |
| Role base do DataSource | Não aprovado |
| Testes RLS representativos | Não aprovado |
| DPAPI no startup Spring | Parcialmente comprovado |
| Provisionamento inicial DPAPI + Docker | Não aprovado |
| Inicialização Tauri autônoma | Não aprovado |
| Anti-replay | Não aprovado |
| Backup/restore V33 | Declarado aprovado; não reexecutado |
| JAR e hash | Verificado |
| Instalador Windows | Não gerado |
| Homologação Windows limpa | Não executada |

## 7. Decisão final

NÃO APROVADO PARA RELEASE.

Não recomendo iniciar homologação do instalador antes de corrigir os achados P0/P1.

Ordem recomendada:
1. Corrigir fail-open no TenantTransactionExecutor.
2. Redesenhar separação entre runtime, bootstrap/autenticação e migrator.
3. Classificar e tratar as 14 tabelas sem policy, especialmente users e tenants.
4. Reescrever testes para validar a role kovian_runtime sem SET ROLE manual nos callbacks.
5. Corrigir provisionamento DPAPI e primeiro start PostgreSQL.
6. Corrigir resolução/empacotamento do bootstrap Tauri e validar identidade PostgreSQL.
7. Corrigir overflow do cache anti-replay.
8. Alinhar documentação, manifesto e status de release.
9. Executar regressão completa e só então gerar instalador.

Não foi atribuído percentual de conclusão, pois os bloqueadores encontrados impedem uma métrica de prontidão confiável.
