# KOVIAN 2.0 — Reconciliação pós-Antigravity
**Data:** 08/11/2026  
**Produto:** KOVIAN 2.0 — Studio RK, Windows privado  
**Repositório:** D:\GitHub\kovian  
**Branch:** feat/kovian-private-windows-desktop  
**HEAD preservado:** 8bc9f4b8abc4bc363f5ab748555a6cf3448dd009

## 1. Resultado executivo

O retorno do Antigravity foi conferido contra o estado real do repositório, os testes e os artefatos. Foram encontradas e corrigidas divergências entre a pasta onde o publicador gravava os pacotes e a pasta lida pelo backend desktop, bem como a URL do Tauri Updater, que não incluía a arquitetura Windows.

O instalador PRIVATE_LOCAL_AUTO_UPDATE foi recompilado após essas correções. Os artefatos MSI, NSIS EXE e NSIS updater ZIP foram regenerados em 08/11/2026 entre 21:16 e 21:18, e as três assinaturas Minisign Ed25519 foram verificadas com sucesso.

**Classificação atual:** pacote Windows recompilado e criptograficamente validado; fluxo local de armazenamento/publicação corrigido e coberto por testes. Ainda não classificar como homologação operacional completa de atualização em produção: não foi realizado um ciclo instalado 1.0.0 → 1.0.1, nem uma instalação/aceitação interativa no computador do Studio RK.

## 2. Alterações desta continuidade

1. **Armazenamento local unificado**
   - O Tauri resolve o diretório de dados em %LOCALAPPDATA%\KOVIAN.
   - O processo Java recebe KOVIAN_DESKTOP_UPDATER_DIR apontando para %LOCALAPPDATA%\KOVIAN\releases.
   - application-desktop.yml configura kovian.updater.storage.root com a mesma variável.
   - Isso elimina a divergência entre o caminho usado pelo publicador e o caminho do ArtifactStorageService.

2. **URI do componente corrigida**
   - A referência do componente agora é relativa à raiz de armazenamento: <versão>/tauri-updater.
   - Foi removido o prefixo duplicado artifacts/releases do artifactUri.

3. **Endpoint Tauri corrigido**
   - O formato agora é /api/updates/tauri/{{target}}-{{arch}}/{{current_version}}/latest.json.
   - O gerador, os dois valores default do script de build e o JSON final usam o mesmo contrato.
   - O gerador rejeita explicitamente endpoints que não contenham {{target}}-{{arch}}.
   - O transporte HTTP não seguro permanece permitido somente no perfil privado com host loopback 127.0.0.1; não é uma configuração para distribuição remota.

4. **Publicador endurecido**
   - A pasta padrão do Spring Boot passou a ser %LOCALAPPDATA%\KOVIAN\releases.
   - Versões publicadas são imutáveis: duplicatas são recusadas e -Force agora falha fechado.
   - A cópia no armazenamento do backend é preparada em diretório temporário, tem SHA-256 conferido e é movida para o destino sem sobrescrever uma versão existente.
   - Falha de registro na API não termina mais com banner verde de publicação concluída; retorna erro explícito FILES_STAGED_API_REGISTRATION_FAILED.

5. **Cobertura de regressão**
   - Adicionado teste Java para resolução do artefato versionado dentro da raiz configurada.
   - Adicionado tests/updater-storage-path-contract.test.mjs, incluído em npm test.
   - Atualizado o cenário H de tests/kovian-update-center-e2e.test.mjs para verificar imutabilidade, rejeição de -Force e publicação temporária com hash conferido.

## 3. Validações executadas

| Área | Resultado | Evidência |
|---|---:|---|
| Frontend / TypeScript / Vite | **307/307** | npm run check — build e testes aprovados |
| Update Center E2E de contrato | **8/8** | Cenários A–H aprovados |
| Contrato storage/endpoint | **1/1** | Teste de integração de caminhos aprovado |
| Maven local | **270 executados; 267 aprovados; 3 ignorados** | mvnw.cmd -B clean verify, 0 falhas/erros |
| Backend + PostgreSQL descartável | **311/311** | PostgreSQL 16 temporário; 0 falhas, 0 erros, 0 ignorados |
| Migrações e segurança PostgreSQL | **Aprovado** | V38, roles restritas, membership e FORCE RLS em 7 tabelas do Update Center |
| Rust | **4/4** | cargo test --release; cargo fmt --check aprovado |
| Perfil Tauri privado | **Aprovado** | Gerador e validador executados com chave DPAPI descriptografada apenas em memória |
| Publicador local | **Aprovado em diretório temporário** | Publicação válida, hash correspondente; duplicata e -Force recusados |
| Artefatos MSI/EXE/ZIP | **3/3 assinaturas válidas** | node scripts/verify-installers-sig.mjs |
| Endpoint Tauri | **Aprovado** | JSON final e scripts sem URL antiga {{target}}/{{current_version}} |

Os três testes Maven ignorados pertencem aos testes de integração do Update Center que dependem do banco. A rodada separada de integração com PostgreSQL descartável executou os 311 testes sem skips.

## 4. Artefatos recompilados

Diretório: artifacts/installers/

| Arquivo | Bytes | SHA-256 |
|---|---:|---|
| KOVIAN_1.0.0_x64-setup.exe | 94.370.374 | F69728168004B81E4C3F79ECCFF9C40C034C2143E6BDA91FEFA2E1B98AFD9BB8 |
| KOVIAN_1.0.0_x64-setup.nsis.zip | 94.379.136 | C012C86454A1B60B80D5DAFE34FB2EF21926597A8FB8ED32917C89A2FC7DA787 |
| KOVIAN_1.0.0_x64_en-US.msi | 99.898.182 | 72A5895CC0FD0E4571D89E62934DD2C865917054928A8C957FCE1695D6515286 |

Assinaturas correspondentes: .exe.sig (436 bytes), .nsis.zip.sig (424 bytes) e .msi.sig (436 bytes). Todas as três verificações Minisign Ed25519 passaram após a recompilação.

**Importante:** Get-AuthenticodeSignature retorna NotSigned para o EXE e MSI. Minisign do Tauri protege a autenticidade do pacote de atualização; não substitui Authenticode do Windows.

Os artefatos anteriores foram preservados em D:\GitHub\_kovian-chatgpt-snapshots\20261108-pre-updater-storage-fix\artifacts\installers.

## 5. Limitações e gates ainda abertos

1. **Atualização real N → N+1:** o produto e os pacotes atuais continuam em 1.0.0. Um cliente 1.0.0 não receberá 1.0.0 como atualização. É necessário definir e compilar uma versão superior (por exemplo, 1.0.1), publicá-la e validar o ciclo instalado de detecção, download, verificação, instalação e recuperação.
2. **Instalação / aceite operacional:** há uma entrada de desinstalação HKCU e binários em D:\GitHub\KOVIAN, mas não foi comprovado o primeiro acesso operacional após as correções mais recentes nem o aceite do computador de produção do Studio RK. Na inspeção final não havia processo KOVIAN nem API local ativa; ver seção 8.
3. **Authenticode:** continua pendente certificado de assinatura de código Windows para EXE/MSI.
4. **Registro DB-backed do Update Center:** UpdateManifestSigner espera KOVIAN_UPDATER_PRIVATE_KEY em PEM PKCS#8. Essa chave é diferente da chave Minisign DPAPI do Tauri; a variável não está provisionada no runtime desktop. A publicação local por disco e o fallback local são separados do fluxo de assinatura/publicação de manifestos pelo banco.
5. **Separação de canais no fallback local:** o fallback em disco procura versões na raiz compartilhada e não recebe o canal como critério. O uso atual do Studio RK é BETA; antes de operar BETA e STABLE simultaneamente, os diretórios/consultas precisam ser segregados por canal.
6. **Dependência de PostgreSQL/Docker:** o host desktop inicia PostgreSQL local por Docker. A instalação precisa validar Docker Desktop e o serviço local no computador de destino.
7. **Integrações:** MFIT server-to-server e WhatsApp/Evolution API continuam pendentes de credenciais e homologação próprias.
8. **Otimização frontend:** o build ainda emite aviso de chunk principal acima de 500 kB minificados; separar módulos por carregamento dinâmico permanece uma melhoria de performance.

## 6. Integridade do repositório

- Branch e HEAD permanecem inalterados.
- Não foi realizado commit, push, merge, reset, clean ou deploy.
- A árvore de trabalho contém alterações anteriores do Antigravity e alterações desta continuidade; elas foram preservadas.
- Não houve alteração de banco persistente. A integração usou PostgreSQL 16 descartável, removido ao final.
- A chave privada Tauri foi lida via DPAPI apenas durante o processo de build/validação, em memória; não foi incluída neste relatório.

## 7. Próximas etapas recomendadas

1. Instalar o MSI ou NSIS em ambiente de homologação controlado e validar primeiro acesso, inicialização do backend local e módulos operacionais.
2. Definir a política de versionamento e gerar 1.0.1 para provar o ciclo N → N+1 no aplicativo instalado.
3. Provisionar Authenticode antes de distribuição fora do Studio RK.
4. Provisionar/validar separadamente a chave PEM PKCS#8 do Update Center se o registro de releases pelo banco for necessário.
5. Separar armazenamento BETA/STABLE antes de ativar o segundo canal.
## 8. Snapshot adicional do runtime instalado

Foi encontrada uma entrada de desinstalação no registro HKCU para KOVIAN apontando para D:\GitHub\KOVIAN, com o binário kovian-desktop.exe presente. Isso indica um registro/arquivo de instalação local no host, mas não demonstra que o aplicativo esteja operacional agora nem que tenha sido aceito no computador de produção do Studio RK.

Na verificação final não havia processo KOVIAN ativo nem API ouvindo em 127.0.0.1:18741. O log local kovian-desktop-backend.log, gravado pela última vez às 20:56, contém erros de uma inicialização anterior: JAR não encontrado no caminho esperado, chamada a Convert.ToHexString indisponível no runtime PowerShell/.NET e comparação booleana de privilégios que rejeitou o texto f|false. O código-fonte atual de start-desktop-postgres.ps1 aceita os formatos f|f|f|f e false|false|false|false, e não foi encontrada chamada ToHexString nos scripts-fonte.

O PostgreSQL persistente kovian-local-persistent-postgres-1 estava ativo em 127.0.0.1:5434. Como o bootstrap atual executa ALTER ROLE kovian_app ... PASSWORD, não foi feita nova inicialização do aplicativo contra esse banco. Nenhum dado ou credencial do banco persistente foi alterado. A homologação de runtime deve ser repetida com um banco/volume descartável ou em janela explicitamente autorizada para a base persistente.

## 9. Instalação relatada pelo usuário e divergência de payload

O usuário informou que instalou o KOVIAN 1.0.0 e nenhuma janela foi aberta. O Windows Installer registrou instalação concluída com status 0 às 21:17:08, e há atalhos no Desktop e no Start Menu para D:\GitHub\KOVIAN\kovian-desktop.exe. Na inspeção posterior não havia processo KOVIAN nem API em 127.0.0.1:18741. O log local do backend não era atualizado desde 20:56:52, antes da instalação mais recente, portanto não documenta uma tentativa de abertura após essa instalação.

A extração administrativa do MSI atual foi feita para uma pasta temporária, sem executar o aplicativo ou tocar no banco. O MSI contém o JAR atualizado (65.963.028 bytes; SHA-256 25F50B711A91266B3C0E9834D93D03C5529B4E0AFD4BD24E73E3467FC1A7E1AB). Já a pasta instalada D:\GitHub\KOVIAN\_up_ contém um JAR anterior (65.962.997 bytes; SHA-256 0C2AF5DB501D0DF2EC8A89F797D87F33C07FCFF9057586AF546D066B4701A18D). O script de inicialização instalado corresponde ao fonte atual, mas os dois JARs não correspondem.

Isso confirma uma divergência entre o pacote MSI e recursos já instalados. A hipótese principal é que uma reinstalação/manutenção MSI na mesma versão 1.0.0 não substituiu todos os recursos não versionados. Não é seguro declarar que a aplicação abriu ou que a instalação atual está operacional.

O executável não foi iniciado nesta inspeção porque o bootstrap acessa o PostgreSQL persistente e executa ALTER ROLE kovian_app ... PASSWORD. O banco persistente foi preservado. Próxima etapa: confirmar se o usuário clicou no atalho depois da instalação ou esperava autoabertura; preparar homologação isolada e corrigir a estratégia de upgrade/versionamento antes de nova instalação. Não desinstalar nem sobrescrever D:\GitHub\KOVIAN, que também contém o repositório de trabalho.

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
