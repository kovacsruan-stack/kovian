# KOVIAN 2.0 — RELATÓRIO DE AUDITORIA DE VALIDAÇÃO PÓS-PROMPT 28
## Auditoria Técnica Independente de Segurança, Autonomia, Integridade e Prontidão de Release

**Data:** 07 de Novembro de 2026 (Ambiente Local: 08/11/2026 UTC)  
**Repositório:** `D:\GitHub\kovian`  
**Branch:** `feat/kovian-private-windows-desktop`  
**HEAD:** `8bc9f4b8abc4bc363f5ab748555a6cf3448dd009`  
**Documento de Comparação de Referência:** [`docs/audits/KOVIAN_2.0_FULL_AUDIT_20261108.md`](file:///D:/GitHub/kovian/docs/audits/KOVIAN_2.0_FULL_AUDIT_20261108.md)  
**Parecer Final da Auditoria:** **NÃO APROVADO PARA RELEASE / INSTALAÇÃO DEFINITIVA**

---

## 1. PARECER EXECUTIVO E DECISÃO OBJETIVA

### Decisão: **NÃO APROVADO**

A base de código do **KOVIAN 2.0** apresenta excelente nível de cobertura lógica e integridade formal de testes (561 testes automatizados executados e 100% aprovados, 0 regressões de contratos, 32 migrações Flyway aplicadas).

Contudo, uma inspeção técnica aprofundada confirma que os bloqueios estruturais apontados na auditoria independente `KOVIAN_2.0_FULL_AUDIT_20261108.md` **permanecem ativos**, impedindo a liberação do instalador para o ambiente operacional do Studio RK:

1. **Credencial do Banco com Fallback Versionado e DPAPI Desconectada do DataSource (P1):** A senha fixa anterior foi substituída por um hash fixo nos arquivos YAML/Compose, mas continua sendo um segredo fixo hardcoded. Além disso, embora o slot `DATABASE_PASSWORD` tenha sido adicionado à classe `WindowsDpapiCredentialVault`, o Spring Boot **não** consulta o cofre DPAPI para configurar o `spring.datasource.password`, mantendo o fallback inseguro em tempo de execução.
2. **PostgreSQL com Superusuário e Bypass Total de RLS (P1):** A conexão de produção da aplicação desktop conecta-se como a role `kovian`, cujos atributos no banco são `SUPERUSER` e `BYPASSRLS`. Nenhuma tabela do banco possui `FORCE ROW LEVEL SECURITY` (`relforcerowsecurity = false` em 68 tabelas). Consequentemente, as políticas RLS do PostgreSQL são totalmente ignoradas pela conexão da aplicação.
3. **Ausência de Inicialização do PostgreSQL pelo Tauri (P1):** O código Rust em `src-tauri/src/main.rs` gerencia exclusivamente o subprocesso Java Spring Boot. Não existe nenhuma chamada para Docker, Docker Compose ou para o script `start-desktop-postgres.ps1`. O aplicativo falha ao iniciar se o banco de dados não tiver sido previamente levantado por um operador externo.
4. **Instalador Físico Inexistente (P1):** O compilador C++ / MSVC Linker (`link.exe`), Windows SDK e WiX Toolset não existem na máquina de desenvolvimento local. Nenhum instalador `.msi` ou `.exe` foi compilado no diretório `src-tauri/target/release/bundle`. O instalador não pôde ser testado quanto a instalação limpa, inicialização após reboot, atualização e desinstalação.

---

## 2. SEPARAÇÃO ESTRITA: COMPROVADO vs. DECLARADO vs. NÃO TESTADO

| Categoria | Itens e Evidências |
| :--- | :--- |
| **O QUE FOI COMPROVADO** | 1. Execução de **286/286** testes no frontend via `node --test` (100% aprovados).<br>2. Compilação TypeScript e build de produção Vite em 4.24s sem erros.<br>3. Execução de **275/275** testes no backend com PostgreSQL 16 isolado via `run-postgres-integration.ps1` (100% aprovados).<br>4. Validação de 33 módulos e 5 contratos canônicos via `validate-platform-contracts.mjs`.<br>5. Criação e integridade criptográfica de backup binário real (`pg_dump -Fc`) com SHA-256 verificado (`a7a9ad87911b0f645b0282ca2f3b88cbb90db92c9140ff2644c3e9a23bea4f1c`) e restauração com validação de schema V32.<br>6. Existência da porta loopback restrita `127.0.0.1:5434` no contêiner persistente.<br>7. Testes unitários do cofre Windows DPAPI comprovando cifragem e decifragem com proteção `CurrentUser`. |
| **O QUE FOI APENAS DECLARADO** | 1. Declaração de que o banco de dados está protegido por RLS ativo em tempo de execução: **FALSO** (a role `kovian` é superusuária e tem `BYPASSRLS`).<br>2. Declaração de que a senha do PostgreSQL é obtida do DPAPI no startup: **FALSO** (o Spring Boot utiliza o fallback do `application-desktop.yml`).<br>3. Declaração de que o aplicativo desktop é "autônomo": **FALSO** (o Tauri não inicia nem supervisiona o PostgreSQL).<br>4. Declaração de que headers de Origin, Timestamp e Nonce são obrigatórios: **FALSO** (são opcionais no código do backend). |
| **O QUE NÃO PÔDE SER TESTADO** | 1. Instalação do pacote MSI / NSIS em máquina Windows limpa (os instaladores não foram gerados).<br>2. Comportamento do aplicativo desktop após reboot do Windows sem intervenção manual.<br>3. Atualização automática transparente ponta a ponta com binário compilado.<br>4. Desinstalação limpa com preservação do volume de dados do Studio RK. |

---

## 3. MATRIZ DE ACHADOS TÉCNICOS DETALHADOS

### ACHADO SEC-01 — Senha Padrão Fixa do PostgreSQL e Desconexão do DPAPI no Startup
* **Classificação:** **P1 (Bloqueador de Release)**
* **Arquivo e Linha:** 
  - [`apps/api/src/main/resources/application-desktop.yml`](file:///D:/GitHub/kovian/apps/api/src/main/resources/application-desktop.yml#L9) (linha 9)
  - [`desktop/docker-compose.desktop-postgres.yml`](file:///D:/GitHub/kovian/desktop/docker-compose.desktop-postgres.yml#L8) (linha 8)
  - [`apps/api/src/main/java/com/kovian/api/desktop/WindowsDpapiCredentialVault.java`](file:///D:/GitHub/kovian/apps/api/src/main/java/com/kovian/api/desktop/WindowsDpapiCredentialVault.java)
* **Evidência Concreta:**
  ```yaml
  # application-desktop.yml linha 9:
  password: ${KOVIAN_DATABASE_PASSWORD:${KOVIAN_DB_PASSWORD:EF4D743F71D6FF4BE4C15A6454B953969B2ABF32830DF6A5B3E45ADDF64976C9}}

  # docker-compose.desktop-postgres.yml linha 8:
  POSTGRES_PASSWORD: ${KOVIAN_DATABASE_PASSWORD:-EF4D743F71D6FF4BE4C15A6454B953969B2ABF32830DF6A5B3E45ADDF64976C9}
  ```
  Na inicialização do Spring Boot, o bean `DataSource` é instanciado antes e de forma independente do `WindowsDpapiCredentialVault`. Não existe `EnvironmentPostProcessor` ou customizador que busque a credencial `DATABASE_PASSWORD` no cofre DPAPI e a injete no datasource do Spring.
* **Comando Executado:**
  Busca de referências a `WindowsDpapiCredentialVault` em toda a base Java: a classe é referenciada apenas em controllers de runtime, serviços de update e MCP, **nunca** no ciclo de vida de configuração do banco.
* **Resultado Esperado:** A senha do banco de dados ser lida exclusivamente do cofre DPAPI em tempo de boot, gerando erro com falha fechada se não existir, sem nenhum fallback estático versionado no repositório.
* **Resultado Obtido:** Se `$env:KOVIAN_DATABASE_PASSWORD` não for definido no ambiente externo do processo, a aplicação conecta utilizando o valor fixo `EF4D743F71D6FF4BE4C15A6454B953969B2ABF32830DF6A5B3E45ADDF64976C9`.
* **Status:** **PENDENTE**

---

### ACHADO SEC-02 — Privilégio Excessivo do Usuário de Runtime PostgreSQL (`SUPERUSER` e `BYPASSRLS`)
* **Classificação:** **P1 (Bloqueador de Release)**
* **Arquivo e Linha:** 
  - Catálogo interno PostgreSQL (`pg_roles`, `pg_class`)
  - [`apps/api/src/main/resources/db/migration/V25__lock_down_browser_database_access.sql`](file:///D:/GitHub/kovian/apps/api/src/main/resources/db/migration/V25__lock_down_browser_database_access.sql#L4-L5)
* **Evidência Concreta:**
  Execução do comando `\du kovian` no contêiner em execução:
  ```sql
                               List of roles
   Role name |                         Attributes                         
  -----------+------------------------------------------------------------
   kovian    | Superuser, Create role, Create DB, Replication, Bypass RLS
  ```
  Execução de query de contagem de tabelas com RLS forçado:
  ```sql
   forced_rls | normal_rls | total_tables 
  ------------+------------+--------------
            0 |         68 |           69
  ```
  O comentário da migração V25 confirma expressamente:
  `-- The Java API's database owner currently bypasses RLS; do not switch the API to a non-owner runtime role until tenant policies and SET LOCAL tenant context are implemented and tested.`
* **Comando Executado:**
  `docker exec kovian-local-persistent-postgres-1 psql -U kovian -d kovian -c "\du kovian"`
* **Resultado Esperado:** O usuário de conexão da aplicação de produção ser uma role de privilégios mínimos (`NOSUPERUSER`, `NOCREATEDB`, `NOBYPASSRLS`), e as tabelas com RLS possuírem `FORCE ROW LEVEL SECURITY`.
* **Resultado Obtido:** A aplicação conecta como superusuário do banco com `BYPASSRLS`. Nenhuma política RLS é aplicada pelo PostgreSQL nas conexões da aplicação; o isolamento depende 100% da integridade da camada de aplicação (`@TenantScoped` / `TenantTransactionExecutor`).
* **Status:** **PENDENTE**

---

### ACHADO OPS-01 — Ausência de Gerenciamento do Ciclo de Vida do PostgreSQL pelo Shell Tauri
* **Classificação:** **P1 (Bloqueador de Release)**
* **Arquivo e Linha:** [`src-tauri/src/main.rs`](file:///D:/GitHub/kovian/src-tauri/src/main.rs#L187-L281)
* **Evidência Concreta:**
  A função `maybe_spawn_local_backend` em `main.rs` apenas verifica se o JAR e o executável Java existem e dispara `Command::new(&java_bin).arg("-jar")...`. Não há qualquer referência a `docker`, `docker-compose`, contêiner ou chamada a `start-desktop-postgres.ps1`.
* **Comando Executado:**
  `Select-String -Path "src-tauri/src/main.rs" -Pattern "postgres|docker|start-desktop"` -> 0 ocorrências.
* **Resultado Esperado:** O shell nativo do desktop verificar se o banco de dados está ouvindo em `127.0.0.1:5434` e, se ausente, acionar a inicialização segura do serviço de banco antes de disparar o Spring Boot, garantindo auto-recuperação pós-reinicialização do Windows.
* **Resultado Obtido:** Se o contêiner não estiver previamente levantado no Windows pelo operador, o Spring Boot não encontra o banco e encerra com erro de conexão, quebrando a experiência de inicialização em máquina limpa.
* **Status:** **PENDENTE**

---

### ACHADO SEC-03 — Headers de Replay e Origin Não São Obrigatórios no Backend Desktop
* **Classificação:** **P2 (Melhoria Necessária)**
* **Arquivo e Linha:** [`apps/api/src/main/java/com/kovian/api/desktop/DesktopLocalAuthService.java`](file:///D:/GitHub/kovian/apps/api/src/main/java/com/kovian/api/desktop/DesktopLocalAuthService.java#L168-L184)
* **Evidência Concreta:**
  ```java
  // Linhas 168-174: Origin só é checado SE estiver presente
  String origin = request.getHeader("Origin");
  if (StringUtils.hasText(origin)) {
      if (!ALLOWED_DESKTOP_ORIGINS.contains(normalizedOrigin)) {
          throw new AccessDeniedException("Untrusted Origin...");
      }
  }

  // Linhas 178-184: Timestamp e Nonce são opcionais
  if (!StringUtils.hasText(timestampHeader) && !StringUtils.hasText(nonceHeader)) {
      return; // Requisição aceita sem validação de replay!
  }
  ```
* **Comando Executado:**
  Inspeção do fluxo `authenticate(HttpServletRequest request)` e testes em `DesktopLocalAuthAndVaultTest.java`.
* **Resultado Esperado:** Conforme documentado em `docs/SECURITY.md`, toda requisição ao backend local desktop deveria exigir estritamente o header `Origin`, `X-Kovian-Desktop-Timestamp` e `X-Kovian-Desktop-Nonce` para repelir CSRF e replays locais.
* **Resultado Obtido:** Requisições originadas do loopback que apresentem apenas `X-Kovian-Desktop-Token` e `X-Kovian-Desktop-Client: tauri-v2` sem `Origin`, sem `Timestamp` e sem `Nonce` são autenticadas com sucesso.
* **Status:** **PENDENTE**

---

### ACHADO OPS-02 — Versão Mínima de Schema Desalinhada nos Scripts de Segurança
* **Classificação:** **P2 (Melhoria Necessária)**
* **Arquivo e Linha:**
  - [`scripts/verify-update-db-safety.ps1`](file:///D:/GitHub/kovian/scripts/verify-update-db-safety.ps1#L4) (linha 4)
  - [`scripts/verify-update-db-safety.mjs`](file:///D:/GitHub/kovian/scripts/verify-update-db-safety.mjs#L21) (linha 21)
* **Evidência Concreta:**
  - `verify-update-db-safety.ps1`: `[int]$RequiredSchemaVersion = 30`
  - `verify-update-db-safety.mjs`: `export const MIN_SUPPORTED_FLYWAY_SCHEMA = 30;`
* **Comando Executado:**
  Leitura dos parâmetros padrão dos scripts de pré-atualização segura.
* **Resultado Esperado:** O parâmetro padrão de schema mínimo exigido ser `32`, correspondendo ao estado atual do repositório (`V32__membership_monthly_class_target_and_portal_attendance.sql`).
* **Resultado Obtido:** Os scripts continuam configurados por padrão para exigir apenas a versão `30`, permitindo teoricamente a execução de rotinas de update contra bancos defasados em duas migrações sem falha no default.
* **Status:** **PENDENTE**

---

### ACHADO OPS-03 — Ausência do Toolchain C++ / Linker Local e Instalador Não Gerado
* **Classificação:** **P1 (Bloqueador de Release)**
* **Arquivo e Linha:** 
  - Diretório `src-tauri/target/release/bundle` (inexistente)
  - `PATH` do sistema operacional
* **Evidência Concreta:**
  `Test-Path src-tauri/target/release/bundle` retornou `False`. Comandos `link.exe`, `cl.exe`, `vswhere.exe` e `candle.exe` (WiX) não estão presentes no ambiente Windows local.
* **Comando Executado:**
  Tentativa de localização dos compiladores locais e verificação do diretório de saída do bundle.
* **Resultado Esperado:** Existência de binário instalador `.msi` ou `.exe` assinado, com hash catalogado e validado em ambiente de teste.
* **Resultado Obtido:** Nenhum instalador Windows foi fisicamente gerado nesta máquina de desenvolvimento. O workflow do GitHub Actions existe, mas não foi disparado nem homologado com artefatos baixados.
* **Status:** **PENDENTE**

---

## 4. AUDITORIA DOS SCRIPTS DE BACKUP E DISASTER RECOVERY

| Verificação | Critério | Evidência Obtida | Status |
| :--- | :--- | :--- | :---: |
| **Execução de Backup Real** | `pg_dump -Fc` contra contêiner ativo | Arquivo `kovian-postgres-20261108T001910Z.dump` gerado com 338.393 bytes | **COMPROVADO** |
| **Assinatura SHA-256** | Hash registrado e correspondente | `a7a9ad87911b0f645b0282ca2f3b88cbb90db92c9140ff2644c3e9a23bea4f1c` | **COMPROVADO** |
| **Teste de Restauração** | Restauração em banco descartável | Restauração executada no banco `kovian_safety_verify` com validação de 55 tabelas e Flyway V32 | **COMPROVADO** |
| **Detecção de Contêiner** | Não depender de nome fixo estático | Script detecta contêiner que publica na porta 5434 via `docker ps --filter "publish=5434"` | **COMPROVADO** |
| **Validação de Autenticação no Startup** | `pg_isready` em `start-desktop-postgres.ps1` | `pg_isready` apenas checa aceitação de conexões no socket, **não** valida autenticação com senha ou permissões de usuário | **PARCIAL** |

---

## 5. AUDITORIA DAS SUÍTES DE REGRESSÃO

A auditoria reexecutou integralmente as suítes em modo isolado (sem modificar nenhum arquivo da working tree):

```
1. Frontend & Contratos Unitários (npm test / node --test):
   Total de testes: 286
   Aprovados: 286 (100%)
   Falhas: 0
   Duração: 2.76s

2. Build e Verificação Estática (npm run check: tsc -b && vite build):
   Módulos transformados: 1619
   Erros de tipo: 0
   Sucesso: Sim (Vite v6.4.5 built in 4.24s)

3. Contratos de Plataforma (scripts/validate-platform-contracts.mjs):
   Produtos Canônicos: 2
   Contratos: 5
   Módulos Registrados: 33
   Status: OK

4. Backend Spring Boot & PostgreSQL Integration (scripts/run-postgres-integration.ps1):
   Contêiner de teste: PostgreSQL 16 descartável em porta dinâmica
   Migrações Flyway aplicadas: 32 (V1 a V32)
   Total de testes: 275
   Aprovados: 275 (100%)
   Falhas: 0
   Erros: 0
   Tempo total Maven: 01:03 min
   BUILD SUCCESS
```

**Total Integrado de Testes Aprovados:** **561 / 561 testes (100%)**.  
Não houve nenhuma regressão de lógica, tipagem, contrato de schema ou compilação Java/TypeScript.

---

## 6. CONCLUSÃO E RECOMENDAÇÕES PARA PRÓXIMAS ETAPAS

O projeto **KOVIAN 2.0** possui maturidade e solidez excepcionais em sua camada lógica e funcional. Contudo, a integridade operacional e a segurança de distribuição exigem resolver as pendências arquiteturais antes de instalar em produção no Studio RK.

### Recomendações Priorizadas:

1. **Prioridade 0 (P0/P1 — Segurança e Autonomia):**
   - Implementar `EnvironmentPostProcessor` ou configuração explícita de `DataSource` que obtenha a senha do PostgreSQL a partir do `WindowsDpapiCredentialVault` no boot, eliminando o fallback fixo nos arquivos YAML e falhando de forma segura se a credencial não for resolvida.
   - Definir o ciclo de vida do PostgreSQL no Tauri: fazer com que `main.rs` verifique e invoque a inicialização do contêiner / serviço local de banco antes de iniciar o processo Java.
   - Tratar a segregação de roles no PostgreSQL (role de migração com DDL vs. role de runtime de menor privilégio sem `BYPASSRLS`), alinhando a documentação à realidade do banco.

2. **Prioridade 1 (P1 — Release e Distribuição):**
   - Obter um build do instalador `.msi` / `.exe` (seja instalando o Visual Studio Build Tools localmente como Administrador, seja executando o workflow `.github/workflows/windows-desktop-build.yml` via GitHub Actions).
   - Executar o teste de homologação do instalador gerado em uma máquina Windows limpa.

3. **Prioridade 2 (P2 — Hardening):**
   - Atualizar os defaults dos scripts `verify-update-db-safety.ps1` e `.mjs` para exigir `RequiredSchemaVersion = 32`.
   - Tornar os headers `Origin`, `X-Kovian-Desktop-Timestamp` e `X-Kovian-Desktop-Nonce` estritamente obrigatórios no `DesktopLocalAuthService`.

---
*Relatório concluído com estrita observância das regras de preservação: nenhum arquivo de código foi alterado, nenhum branch foi manipulado e nenhum dado real foi modificado.*
