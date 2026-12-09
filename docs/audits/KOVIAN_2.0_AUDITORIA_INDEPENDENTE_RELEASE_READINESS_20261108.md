# KOVIAN 2.0 — Auditoria independente de Release Readiness
**Data:** 08/11/2026  
**Branch:** feat/kovian-private-windows-desktop  
**HEAD auditado:** 8bc9f4b8abc4bc363f5ab748555a6cf3448dd009  
**Escopo:** Prompt 34 / Update Center, segurança de banco, runtime desktop, assinatura, CI/CD e prontidão de instalação Windows.

## 1. Conclusão executiva

**Resultado: APTO PARA HOMOLOGAÇÃO TÉCNICA DO BACKEND E DO UPDATE CENTER EM AMBIENTE DESCARTÁVEL. NÃO APTO PARA INSTALAÇÃO CONTROLADA OU USO OPERACIONAL NO STUDIO RK.**

A validação independente conseguiu executar o backend completo contra PostgreSQL 16 descartável: **300 testes, 0 falhas, 0 erros e 0 ignorados**. As migrations chegaram à V37; as sete tabelas do Update Center ficaram com ENABLE ROW LEVEL SECURITY e FORCE ROW LEVEL SECURITY; as verificações de papéis, associação de papéis e ausência de policies públicas de escrita passaram.

Isso comprova a camada de backend/banco em ambiente isolado. Não comprova o produto desktop instalado. Não foi possível compilar o host Tauri neste Windows porque o linker MSVC link.exe/Visual Studio C++ Build Tools não está disponível. Não existe MSI/EXE atual gerado, assinado, instalado e testado. O JAR em artifacts/private-install continua sendo o artefato anterior à auditoria.

## 2. Segurança operacional da auditoria

- Não executei git reset, git clean, commit ou push.
- Não executei scripts/start-desktop-postgres.ps1 e não alterei os bancos persistentes.
- A validação PostgreSQL usou container e volume descartáveis, com nome exclusivo; o container foi removido ao final.
- Os containers persistentes observados permaneceram em execução: kovian-local-persistent-postgres-1 em 127.0.0.1:5434 e kovian-homolog-postgres em 127.0.0.1:5435.
- O JAR local de instalação não foi sobrescrito.
- O working tree já estava amplamente modificado e não foi limpo. A auditoria manteve as alterações existentes.

## 3. Correções realizadas durante a auditoria

### Backend, assinatura e Update Center
1. Removida a assinatura sintética SIG_ED25519_*. O ReleaseManagerService passou a usar assinatura Ed25519 real via UpdateManifestSigner, assinando o payload do manifesto e os metadados canônicos de cada artefato. A publicação falha se a chave privada não estiver configurada.
2. Corrigida a normalização de PEM com quebras de linha escapadas; foi criado teste que verifica assinatura válida e rejeita payload adulterado.
3. As operações mutáveis do Release Manager ativam kovian_release_manager com SET LOCAL ROLE e verificam o papel efetivo.
4. A verificação de download usa release publicada/aprovada e valida o artefato local por caminho, tamanho e SHA-256.
5. Removido um método de elegibilidade de download redundante que não era usado.
6. Corrigido o contexto de tenant nas operações de policy, instalação, eventos e histórico, usando set_config(..., true) dentro de transação.
7. O controller passou a exigir tenantId nas rotas de policy/histórico que dependem desse contexto.
8. O comentário do endpoint /api/updates/check foi corrigido: seu DTO é o contrato customizado do KOVIAN, não o formato JSON nativo do plugin Tauri.

### Runtime desktop e credenciais
1. O datasource desktop usa kovian_app; o Flyway mantém credencial separada.
2. Foi criado slot DPAPI independente para DATABASE_APP_PASSWORD, com arquivo protegido próprio.
3. O script de inicialização provisiona a senha da role kovian_app, aplica os privilégios restritos e verifica NOSUPERUSER, NOBYPASSRLS, NOCREATEDB e NOCREATEROLE.
4. O post-processor resolve separadamente a credencial de runtime e a credencial de migration e não usa a senha administrativa como fallback do datasource.
5. A resolução da versão do schema agora falha fechada quando não existe DataSource/conexão; o sistema não presume que o banco está na versão mais recente.
6. A verificação de assinatura do artefato ocorre antes de confiar nos metadados de compatibilidade.

### Banco, testes e CI
1. Criada a migration aditiva V37 para políticas do Update Center e role kovian_release_manager; removida concessão desnecessária de acesso a todas as sequences do schema.
2. O teste de integração foi corrigido para usar artefato descartável real, SHA-256 e tamanho reais, transações explícitas e papel kovian_app, evitando executar os cenários sob o superuser de teste.
3. O harness PostgreSQL agora gera uma chave Ed25519 efêmera por execução, executa o fluxo de publicação e restaura a variável de ambiente ao terminar. A chave não é de produção nem é persistida.
4. Corrigida a comparação booleana das assertions do harness PostgreSQL.
5. O workflow Windows agora passa TAURI_SIGNING_PRIVATE_KEY também à etapa que configura o perfil Tauri e valida a correspondência do par de chaves.
6. Foi adicionada assertion de regressão para essa variável no teste do workflow.

## 4. Evidências de validação

| Verificação | Resultado |
|---|---|
| npm test | **293 aprovados, 0 falhas** |
| Node updater + Update Center E2E | **30 aprovados, 0 falhas** |
| npm run lint | Aprovado |
| vite build em diretório de auditoria | Aprovado |
| Maven test-compile | Aprovado |
| Backend clean verify + PostgreSQL 16 descartável | **300 testes, 0 falhas, 0 erros, 0 ignorados** |
| Flyway no banco descartável | V1–V37 aplicadas |
| FORCE RLS do Update Center | **7/7 tabelas** |
| kovian_app | Login restrito, sem superuser/BYPASSRLS/CREATEDB/CREATEROLE |
| kovian_release_manager | Role restrita NOLOGIN |
| Associação kovian_app → kovian_release_manager | Confirmada |
| Policies públicas de escrita nas 7 tabelas | **0** |
| git diff --check | Aprovado |
| Parse dos scripts PowerShell de inicialização e integração | Sem erros de sintaxe |
| rustfmt --check src-tauri/src/main.rs | Não passou: diferenças de formatação existentes; não reformatei o arquivo inteiro para evitar alteração ampla não necessária |
| cargo check / build Tauri | Bloqueado por ausência do linker MSVC link.exe/Visual Studio C++ Build Tools |
| Validação estrita de release do updater | **Bloqueada**, conforme seção 5 |

O teste PostgreSQL completo executou o fluxo de criação de draft, anexação do artefato, assinatura/publicação, descoberta, anti-downgrade, suspensão e telemetria de instalação sob contexto transacional. A validação foi feita em banco descartável; não foi um teste de instalação do aplicativo Windows.

## 5. Bloqueios encontrados

### P0/P1 — impedem liberar o instalador

1. **Assinatura e endpoint de produção não provisionados.**  
   node scripts/validate-updater-config.mjs --check-release terminou com exit code 1:
   - chave pública do updater vazia;
   - TAURI_SIGNING_PRIVATE_KEY ausente;
   - endpoint configurado com domínio .internal, que não é endpoint público verificável para distribuição.

2. **Nenhum instalador Windows atual.**  
   Não encontrei MSI/EXE de release produzido nesta auditoria. Não houve instalação limpa, atualização real, rollback de binários ou teste pós-reinicialização.

3. **Toolchain Windows incompleta nesta máquina.**  
   cargo check não pôde terminar por falta do linker MSVC. Sem isso, não há prova de compilação do host Rust/Tauri nem do bundle final.

4. **Artefato JAR empacotado está desatualizado em relação às correções.**  
   artifacts/private-install/kovian-api-0.1.0-SNAPSHOT.jar mantém SHA-256 42ba62c17682b5406faae5b668d7c9fe9e7edcd0f6789bac3bb6451799803bb1, tamanho 65.872.296 bytes e timestamp anterior às correções desta auditoria. O Maven gerou um JAR de verificação dentro do diretório temporário descartável, não substituiu o artefato de instalação.

5. **O Update Center customizado ainda não está comprovadamente conectado ao fluxo nativo Tauri.**  
   O desktop usa o plugin updater nativo, configurado por endpoint Tauri latest.json. /api/updates/check retorna ReleaseManifestDto, contrato próprio do KOVIAN. O código documenta agora essa diferença, mas ainda falta provar a ponte entre o Release Manager no banco e a publicação do latest.json que o plugin Tauri consome. Sem essa ponte, o Release Manager pode publicar no banco sem que o cliente nativo receba a mesma release.

### P1 — segurança e governança a resolver antes de Stable

6. **A role de publicação ainda é alcançável pela role de runtime.**  
   V37 concede kovian_release_manager a kovian_app para que o serviço faça SET LOCAL ROLE. Isso separa os privilégios por operação, mas não é uma fronteira forte entre runtime e publicação: uma sessão comprometida como kovian_app também pode tentar assumir a role de release manager. Para SaaS/produção, prefiro datasource/credencial administrativa separada ou funções SECURITY DEFINER estreitas, com auditoria.

7. **A credencial Flyway continua sendo kovian.**  
   O datasource operacional usa kovian_app, mas o mesmo processo Spring recebe a senha de migration para inicializar Flyway. O histórico do projeto identifica kovian como superuser. Portanto, a separação do datasource reduz o privilégio das consultas normais, mas o processo ainda contém uma credencial administrativa de alto impacto. Antes de produção, substituir por migrator dedicado com privilégios DDL estritamente necessários ou mover migrations para uma etapa separada de provisionamento.

8. **O ciclo de aprovação de releases não está completo.**  
   O schema enumera DRAFT, BUILDING, TESTING, READY_FOR_REVIEW, APPROVED e estados finais, mas o controller expõe criação, anexação, publicação, suspensão e retirada; não há fluxo explícito de submissão/aprovação. publishRelease não exige estado APPROVED, e attachComponent não bloqueia alteração de release já publicada. Isso permite pular a governança pretendida e deve ser corrigido antes de releases Stable.

9. **A consulta de release “compatível” não valida todos os limites armazenados.**  
   findLatestCompatibleRelease não aplica de forma comprovada min_schema_version, target_schema_version, min_client_version, max_client_version e valid_until. O endpoint de check também não recebe a versão atual do schema. Não liberar atualizações automáticas com essa compatibilidade incompleta.

### P2 — acabamento e confiabilidade

10. rustfmt --check acusa formatação em src-tauri/src/main.rs. Não alterei o arquivo inteiro apenas para formatar, porque isso geraria um diff amplo; deve ser tratado junto da validação Rust com toolchain completo.
11. A assinatura Authenticode do instalador Windows não foi demonstrada. A assinatura do updater/artefato não substitui necessariamente a assinatura Authenticode do MSI/EXE para reputação e confiança do Windows.

## 6. Estado dos artefatos e do repositório

- Branch: feat/kovian-private-windows-desktop.
- HEAD: 8bc9f4b8abc4bc363f5ab748555a6cf3448dd009.
- Working tree: 170 entradas modificadas/não rastreadas, incluindo muito trabalho anterior à auditoria; nenhuma alteração foi staged, commitada ou enviada.
- O JAR de artifacts/private-install não foi atualizado.
- Não há MSI/EXE novo validado.
- O banco persistente não foi alterado pela auditoria.
- Os containers PostgreSQL descartáveis foram removidos.

## 7. Próxima sequência recomendada

1. Instalar/ativar Visual Studio C++ Build Tools com MSVC linker no ambiente de build.
2. Provisionar chave pública, chave privada correspondente e endpoint HTTPS público; validar o formato de chave que o Tauri CLI realmente consome.
3. Conectar o Release Manager à geração/publicação do latest.json Tauri ou implementar um adaptador com contrato Tauri e teste de ponta a ponta.
4. Implementar transições de release e aprovação explícita; bloquear alteração de componentes após publicação; aplicar limites de schema/cliente/validade.
5. Separar de verdade a credencial de publicação e reduzir a credencial de Flyway.
6. Gerar novo JAR, MSI/EXE e assinaturas; conferir hashes e recursos empacotados.
7. Instalar em Windows limpo e executar atualização BETA real: download, verificação, adiamento, aprovação, instalação, reinício, health check e recovery.
8. Só depois classificar como **APTO PARA USO CONTROLADO NO STUDIO RK**. Stable permanece bloqueado até os mesmos critérios e assinatura de release.

---
**Parecer final:** a camada backend/banco do Update Center passou por uma validação independente forte em ambiente descartável. O produto desktop ainda não passou pelo gate de release. Não recomendo instalar no Studio RK nem usar atualização automática até resolver os bloqueios P0/P1 e concluir a instalação Windows de ponta a ponta.
