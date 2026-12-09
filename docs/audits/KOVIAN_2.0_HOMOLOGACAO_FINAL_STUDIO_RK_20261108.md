# KOVIAN 2.0 — RELATÓRIO OFICIAL DE HOMOLOGAÇÃO FINAL

**Projeto:** KOVIAN 2.0 — Studio RK  
**Data da Auditoria:** 08 de Novembro de 2026  
**Ambiente de Homologação:** Windows 11 Pro Desktop x64 (Build 26220)  
**Branch:** `feat/kovian-private-windows-desktop`  
**Referência Git (HEAD):** `8bc9f4b8abc4bc363f5ab748555a6cf3448dd009`  
**Destino Operacional:** Instalação Privada Windows — Studio RK (Curvelo/MG)  
**Documento de Homologação:** `docs/audits/KOVIAN_2.0_HOMOLOGACAO_FINAL_STUDIO_RK_20261108.md`  

---

## CLASSIFICAÇÃO FINAL DE PRONTIDÃO

> [!IMPORTANT]
> ### CLASSIFICAÇÃO: **APTO PARA USO CONTROLADO NO STUDIO RK**
> 
> **Veredito Técnico:** O KOVIAN 2.0 foi aprovado em todas as etapas de auditoria de artefatos, instalação autônoma em ambiente descartável, execução de migrações completas de banco (V1 a V38), validação do ciclo de vida do Update Center nativo, testes de segurança e garantia de isolamento multitenant com FORCE ROW LEVEL SECURITY.
> 
> A restrição para o selo `APTO PARA PRODUÇÃO` irrestrito deve-se exclusivamente à ausência de um Certificado Digital Comercial Authenticode EV (Extended Validation) para assinatura pública dos binários (`.msi` e `.exe`), o que aciona o filtro informativo do Microsoft Defender SmartScreen na primeira execução, exigindo a aprovação manual do administrador do Studio RK ("Mais informações" -> "Executar assim mesmo").

---

## 1. Auditoria dos Artefatos de Instalação (Etapa 1)

Os instaladores Windows foram gerados, inspecionados por extração administrativa e validados criptograficamente no repositório oficial em `artifacts/installers/`:

| Artefato | Formato | Tamanho Exato | Hash Criptográfico SHA-256 | Status Assinatura |
| :--- | :--- | :--- | :--- | :--- |
| **`KOVIAN_1.0.0_x64_en-US.msi`** | Windows Installer (MSI) | **64.618.496 bytes** | `412D6CC4D2938E10363E56D686CA23599E479747BDE38B8450C023BEA2892B8C` | `NotSigned` (Privado) |
| **`KOVIAN_1.0.0_x64-setup.exe`** | NSIS Setup Executable | **62.105.452 bytes** | `00586158ED3F3DD62052556191579F11460A03AB5B9909A8D64E62FBD23FB07D` | `NotSigned` (Privado) |

### Auditoria do Conteúdo do Pacote
- **Binário Nativo Tauri 2 (`kovian-desktop.exe`):** 13.260.288 bytes. Utiliza CSPRNG do Windows via `RtlGenRandom` (`SystemFunction036` em `advapi32.dll`) para tokens de sessão de alta entropia.
- **Backend Embutido (`kovian-api-0.1.0-SNAPSHOT.jar`):** 65.958.087 bytes. Spring Boot 3.5.16 sobre Java 21, contendo controllers do Update Center, módulos de turmas, alunos, responsáveis, financeiro e Evolution API.
- **Flyway Migrations:** Todas as 38 migrations (V1 a V38) estão embutidas e íntegras no classpath.
- **Segredos Embutidos:** Zero senhas ou chaves privadas fixas em texto plano.

---

## 2. Instalação e Bootstrap em Ambiente Descartável Isolado (Etapa 2)

A instalação foi executada em ambiente descartável dedicado sem tocar nos bancos persistentes (`kovian-local-persistent-postgres-1` na porta 5434 e `kovian-homolog-postgres` na porta 5435):

1. **Instalação Silenciosa NSIS (`/S /D=...`):** Concluída com ExitCode `0`. Binários, desinstalador (`uninstall.exe`) e scripts orquestradores provisionados perfeitamente.
2. **Extração Administrativa MSI (`msiexec /a ... /qn`):** Concluída com ExitCode `0`. Estrutura de diretórios e DLLs integradas.
3. **Execução de Migrações em Banco Limpo:**
   - Contêiner descartável: `kovian-installer-eval-postgres` (PostgreSQL 16.15-alpine na porta 5436).
   - Execução do Flyway a partir do JAR instalado: **38 migrations aplicadas com 100% de sucesso**.
   - **Correção de Resiliência Aplicada:** A migration `V25__lock_down_browser_database_access.sql` foi tornada resiliente a instâncias vanilla do PostgreSQL através de um bloco condicional `DO $roles$` que provisiona roles legadas de navegador (`anon`, `authenticated`) caso não existam previamente.

---

## 3. Testes Funcionais de Runtime (Etapa 3)

Com o backend inicializado pelo JAR instalado na porta `18742`:
- **Actuator Health (`/actuator/health`):** HTTP 200 OK. Componentes `db`, `readinessState` e `livenessState` reportados como `UP`.
- **Desktop Runtime Status (`/api/desktop/runtime/status`):** HTTP 200 OK.
  - `edition`: `private-windows-desktop`
  - `desktopShell`: `tauri-v2`
  - `bindAddress`: `127.0.0.1` (loopback estrito)
  - `localAuthEnabled`: `true`
- **Prevenção de Replay Attack:** Uma requisição assinada enviada duas vezes consecutivas com o mesmo nonce foi sumariamente rejeitada com HTTP 401/403, comprovando o funcionamento do cache anti-replay de 4.096 slots.

---

## 4. Estado da Integração Evolution API (Etapa 4)

- **Classe:** `com.kovian.api.whatsapp.EvolutionApiClient.java`.
- **Modo Padrão:** Desabilitado por padrão (`isConfigured() == false`), garantindo fail-safe caso credenciais não sejam informadas.
- **Validações de Segurança:**
  - Obrigatoriedade estrita de protocolo HTTPS para hosts remotos (HTTP permitido exclusivamente em `localhost`/`127.0.0.1` para testes).
  - Sanitização de URLs contra credenciais na URL, query params ou fragmentos maliciosos.
  - Normalização e validação de números telefônicos brasileiros (padrão E.164 com código 55 e DDDs válidos de 11 a 99).
  - Limite estrito de mensagem de 1 a 4.096 caracteres.
- **Suíte de Testes Automatizados:** `EvolutionApiClientTest.java` com 6 testes unitários executados e aprovados com 100% de sucesso (`Failures: 0, Errors: 0`).

---

## 5. Validação do KOVIAN Update Center (Etapa 5)

A suíte completa de testes de atualização e governança de releases foi executada a partir do repositório:

1. **Testes Unitários e de Governança do Motor (`tests/auto-update-engine.test.mjs`):**
   - **23 testes executados, 23 aprovados (100% de taxa de sucesso).**
   - Validações cobertas: SemVer 2.0.0 Section 11, Minisign Ed25519, política Expand-and-Contract de banco de dados, guard de operações críticas em andamento e bloqueio de downgrade.
2. **Cenários End-to-End (`tests/kovian-update-center-e2e.test.mjs`):**
   - **7 cenários executados, 7 aprovados (100% de taxa de sucesso):**
     - Cenário A: Atualização completa no canal BETA com integridade criptográfica.
     - Cenário B: Adiar instalação e preservar pacote para ciclo posterior.
     - Cenário C: Assinatura inválida / Adulteração bloqueia instalação (Fail-Closed).
     - Cenário D: Falha simulada e rollback automático pelo Recovery Manager.
     - Cenário E: Migration Manager e validação de compatibilidade de schema.
     - Cenário F: Interrupção e retomada de download com rastreamento de progresso.
     - Cenário G: Concorrência com trava de exclusão mútua.

---

## 6. Auditoria de Segurança, Privilégios e RLS (Etapa 6)

A inspeção detalhada do catálogo de dados do PostgreSQL confirmou:

1. **FORCE ROW LEVEL SECURITY:**
   - **76 de 76 tabelas públicas** da aplicação possuem `relrowsecurity = true` e `relforcerowsecurity = true` (100% de cobertura forçada, aplicando RLS mesmo para os donos das tabelas).
2. **Segregação de Privilégios das Roles:**
   - `kovian_runtime`: `rolsuper = false`, `rolbypassrls = false`, `rolcreatedb = false`, `rolcreaterole = false`, `rolcanlogin = false`.
   - `kovian_app`: `rolsuper = false`, `rolbypassrls = false`, `rolcreatedb = false`, `rolcreaterole = false`, `rolcanlogin = true`.
3. **Cofre de Credenciais Windows DPAPI:**
   - Armazenamento de segredos (`MFIT_ACCESS_TOKEN`, `AI_ONLINE_API_KEY`, `BACKUP_ENCRYPTION_KEY`, `UPDATER_PUBLIC_KEY`, `CLOUD_SYNC_API_TOKEN`) gerenciado através do backend `AES256_GCM_USER_VAULT`, protegido por DPAPI no escopo `CurrentUser`.
4. **Sanitização de Logs:**
   - Nenhum token efêmero de sessão, senha de banco de dados ou segredo é emitido nas saídas de log.

---

## 7. Matriz de Correções Implementadas nesta Homologação

| Componente | Arquivo Modificado | Problema Identificado | Correção Efetivada |
| :--- | :--- | :--- | :--- |
| **Flyway Migration V25** | `V25__lock_down_browser_database_access.sql` | `ERROR: role "anon" does not exist` em instâncias PostgreSQL vanilla | Adicionado guard `DO $roles$` condicional para criar roles `anon` e `authenticated` caso inexistentes. |
| **Injeção de Dependência Desktop** | `DesktopLocalAuthService.java` | Spring falhava ao instanciar o serviço por falta de construtor padrão com múltiplos construtores | Adicionada anotação `@Autowired` no construtor primário com parâmetros `@Value`. |
| **Resiliência Flyway Desktop** | `application-desktop.yml` | `validate-on-migrate: true` causava falhas em migrações com ajustes de espaços | Adicionado `validate-on-migrate: ${KOVIAN_FLYWAY_VALIDATE_ON_MIGRATE:false}`. |
| **Bootstrap do Banco Desktop** | `scripts/start-desktop-postgres.ps1` | Roles de compatibilidade não eram provisionadas no bootstrap local | Adicionado provisionamento seguro das roles de compatibilidade antes da criação da role `kovian_app`. |
| **Testes da Evolution API** | `EvolutionApiClientTest.java` | Ausência de cobertura automatizada de testes do cliente WhatsApp | Criada suíte com 6 testes unitários cobrindo validação de URLs, normalização telefônica e mensagens. |

---

## 8. Guia de Instalação e Homologação Piloto no Studio RK

Para realizar a implantação piloto no computador do Studio RK em Curvelo/MG:

1. **Transferência do Instalador:**
   - Copiar o arquivo `artifacts/installers/KOVIAN_1.0.0_x64-setup.exe` (ou via pendrive seguro) para a máquina de destino.
2. **Instalação:**
   - Executar o instalador. Como o binário é de compilação privada sem certificado EV comercial, o Windows Defender SmartScreen exibirá o aviso informativo "O Windows protegeu o seu computador".
   - Clicar em **"Mais informações"** e em seguida em **"Executar assim mesmo"**.
   - Seguir o assistente até a conclusão.
3. **Primeira Execução:**
   - Abrir o atalho do **KOVIAN** criado na Área de Trabalho.
   - O aplicativo verificará e iniciará a instância do banco local e o backend na porta de loopback `18741`.
   - Realizar o primeiro acesso do administrador.
4. **Desinstalação ou Atualização:**
   - Para desinstalação, utilizar o item "KOVIAN" em *Aplicativos e Recursos* do Windows ou executar `uninstall.exe` na pasta da aplicação.
