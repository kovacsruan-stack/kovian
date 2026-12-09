# KOVIAN 2.0 — Auditoria de Continuidade e Homologação

**Data:** 07/11/2026  
**Ambiente:** Windows win-ruan-note  
**Produto:** KOVIAN 2.0 — instalação privada Studio RK  
**Branch:** feat/kovian-private-windows-desktop  
**HEAD:** 8bc9f4b8abc4bc363f5ab748555a6cf3448dd009

> Esta auditoria registra evidências coletadas diretamente no host Windows. Ela complementa, sem apagar, os relatórios históricos do PROMPT 27.

## 1. Integridade e preservação do repositório

- Branch e HEAD conferidos e mantidos; a branch permanece alinhada à referência origin.
- Estado encontrado: **54 arquivos rastreados modificados, 82 entradas não rastreadas e nenhuma exclusão**.
- Não foram executados git reset, git clean, commits ou pushes.
- Nenhuma alteração preexistente foi descartada.
- git diff --check: código de saída 0. Os avisos apresentados pelo Git referem-se à normalização LF/CRLF do Windows, não a erros de whitespace.

O volume de alterações locais é significativo. Todas as mudanças rastreadas e não rastreadas continuam preservadas e devem ser revisadas como um conjunto antes de qualquer commit.

## 2. PROMPT 27 e backups

O backup original do PROMPT 27 permanece íntegro:

- artifacts/private-install/backups/kovian-backup-pre-p27.dump
- SHA-256: D5E5494E94C19D175352C644A90795C3B9CCFBACC759E7DBED2206ECCAFC5E68

Antes de aplicar V32 no banco persistente, foi criado um novo backup:

- artifacts/private-install/backups/kovian-pre-v32-20261107-205005.dump
- Tamanho: 337.135 bytes
- SHA-256: 3897AD269EE3E42BD1AF4DF1A95ED868E4396F854866E8FAD50B72534D65F848
- pg_restore --list: código de saída 0.

O backup novo é adicional; o backup do PROMPT 27 não foi substituído.

## 3. PostgreSQL e Flyway

### Banco persistente do host

- Contêiner ativo: kovian-local-persistent-postgres-1.
- PostgreSQL: **16.15**.
- Estado: healthy.
- Bind: 127.0.0.1:5434 — não exposto em todas as interfaces.
- Banco e usuário: kovian.
- A versão Flyway anterior era V31.

O serviço nomeado kovian-desktop-postgres do Compose dedicado não estava ativo. O host já possuía o contêiner persistente acima ocupando a porta 5434; o script de inicialização atual reutiliza o serviço existente quando encontra a porta ocupada. Neste ambiente, o serviço existente é PostgreSQL 16 e está saudável. O script ainda precisa validar explicitamente imagem, banco, usuário e bind antes de reutilizar qualquer contêiner encontrado nessa porta.

### Migration V32

V32__membership_monthly_class_target_and_portal_attendance.sql foi validada em PostgreSQL 16 descartável e aplicada ao banco persistente após a criação do backup pré-migração.

Estado final confirmado:

- Flyway: **V32**, success = true.
- membership_contracts.monthly_class_target: integer, nullable.
- A migração é aditiva; contratos antigos permanecem sem meta (NULL), sem conversão para zero.
- Contagens atuais observadas: 20 clientes, 20 reservas, 0 contratos de membership e 0 inscrições em sessões de grupo.

O backend foi iniciado com o perfil desktop e o JAR recém-gerado. /actuator/health respondeu HTTP 200. O backend foi encerrado após o smoke test e a porta 18741 foi liberada.

## 4. Progresso mensal do aluno

A auditoria encontrou a maior parte da implementação já presente no estado local: migration V32, endpoint, consolidação de reservas individuais e presenças em grupo, DTOs e integração no portal.

Foram concluídos/reforçados nesta continuidade:

- Exibição explícita do percentual numérico de conclusão no portal do aluno.
- Teste de contrato frontend para a apresentação do percentual.
- Teste backend para plano com meta configurada.
- Teste backend para contrato legado sem meta: monthlyClassTarget = NULL, remainingCount = NULL e goalReached = false, mantendo a contagem de presenças e faltas.
- Testes verificam os filtros por tenant_id e customer_id nas duas fontes.
- A consulta individual utiliza bookings; a consulta de grupo utiliza session_enrollments vinculada a scheduled_sessions.
- Somente COMPLETED/ATTENDED entram na contagem de realizadas. NO_SHOW é contabilizado separadamente como falta.
- O histórico diferencia eventos INDIVIDUAL e GROUP.

A interface apresenta a mensagem de meta não configurada quando o contrato antigo não possui objetivo mensal. A ausência de meta não é interpretada como objetivo de zero aulas.

O banco persistente atualmente não contém contratos de membership nem inscrições em grupo; por isso, a validação desses cenários reais foi feita por testes automatizados contra os contratos e consultas, e não por registros reais de alunos nesse banco.

## 5. Ajustes feitos nesta continuidade

1. src/CustomerDashboardPage.tsx: percentual numérico visível no progresso mensal.
2. tests/customer-monthly-attendance.test.mjs: regressão para o percentual exibido.
3. apps/api/src/test/java/com/kovian/api/customer/CustomerPortalControllerTest.java: testes para meta configurada e contrato legado sem meta.
4. apps/api/src/test/java/com/kovian/api/tenant/TenantRlsPostgresIntegrationTest.java: fixture esclarecida para três clientes ACTIVE; as expectativas de contagem foram corrigidas para refletir os três registros criados. Nenhuma lógica de produção de CRM/financeiro foi removida.
5. scripts/run-postgres-integration.ps1: execução do Maven via cmd.exe para evitar que o Windows PowerShell 5.1 trate avisos de stderr do Java como falha terminante do script.
6. apps/api/src/main/resources/application-desktop.yml: fallback da credencial alinhado ao Compose desktop. Foi adicionado teste de contrato para impedir divergência entre a credencial do container e a do backend.

**Pendência de segurança:** a credencial fallback continua estática nos arquivos de configuração. A paridade foi corrigida, mas antes de distribuir o produto a terceiros deve ser implementada a geração/rotação por instalação e armazenamento protegido por Windows DPAPI. O valor da credencial não é reproduzido neste relatório.

## 6. Resultados de testes e builds

### Frontend

Comando: npm run check (execução final após alinhamento do atualizador à V32)

- TypeScript: aprovado.
- Vite production build: aprovado.
- Testes: **286/286 aprovados**.
- Falhas: 0.
- Ignorados: 0.
- Código de saída: 0.

### Atualizador e segurança pré-atualização (revalidação final)

- Serviço Java, painel frontend e fallback offline do verificador alinhados à versão Flyway V32.
- Teste de contrato impede regressão para versão V31.
- O script PowerShell de segurança pré-atualização deixou de gerar um dump sintético e passou a consultar a versão Flyway real, executar pg_dump binário e exigir restauração isolada com pg_restore antes de declarar segurança.
- Primeiro ensaio identificou um problema de resolução de caminho relativo fora do diretório do repositório. O caminho foi corrigido para resolver a partir da raiz do projeto.
- Validação real final: Safe=True, schema live V32, backup de 338.393 bytes, SHA-256 21eb228702c38b42e9a3574f9aed2be44f681c07f315ce6ef0dc4f24274c16dd, RestoreVerified=True, Flyway restaurado V32, exit code 0.
- O contêiner temporário de restauração foi removido após a verificação.
- Frontend revalidado depois dessas alterações: 286/286, 0 falhas, 0 ignorados, exit code 0.
- Backend revalidado depois dessas alterações: 274/274, 0 falhas, 0 erros, 0 ignorados, BUILD SUCCESS, exit code 0. As 32 migrações foram validadas e o teste RLS PostgreSQL foi executado.
### Backend e integração PostgreSQL

Comando executado pelo script scripts/run-postgres-integration.ps1, em cópia temporária do backend e PostgreSQL 16.15 descartável:

- Testes: **274/274 aprovados**.
- Falhas: 0.
- Erros: 0.
- Ignorados: 0.
- Flyway: 32 migrações validadas e aplicadas.
- Testes reais de integração multi-tenant/RLS executados.
- Build Maven clean verify: SUCCESS.

A primeira execução revelou divergência em expectativas do fixture de clientes ativos. Após confirmar que o cenário criava três clientes ACTIVE, as expectativas do teste foram corrigidas e a suíte completa passou. Nenhuma funcionalidade foi removida ou desativada.

### JAR e runtime Java

- mvnw -B -ntp -DskipTests package: SUCCESS.
- JAR: apps/api/target/kovian-api-0.1.0-SNAPSHOT.jar.
- Tamanho: 65.864.678 bytes.
- SHA-256: 7F3EB0055F5FDAB76D84985B9569472E700E84582861D3BE9FA3692937C219ED.
- O JAR contém a migration V32 e CustomerPortalController.
- Runtime privado: Eclipse Temurin **21.0.12.1**.

O JAR histórico em artifacts/private-install foi preservado. O Tauri private-first-install aponta para o JAR de apps/api/target, que foi reconstruído.

## 7. Instalação privada Windows

A configuração e o workflow de build Windows foram revisados. O workflow prevê Java 21, Rust, jlink, Tauri CLI e bundles MSI/NSIS.

**O instalador final ainda não foi gerado neste host.**

Motivo comprovado:

- O target Rust x86_64-pc-windows-msvc está configurado.
- cargo check --target x86_64-pc-windows-msvc falhou antes de compilar o projeto porque link.exe não foi encontrado.
- Visual Studio C++ Build Tools/Windows SDK não estão instalados/disponíveis no PATH.
- Não foram encontrados bundles MSI/NSIS no repositório.

A geração do instalador precisa ocorrer em um host com MSVC/Windows SDK ou no workflow Windows CI. A existência do workflow não substitui a evidência de um pacote efetivamente gerado e instalado.

Dependências operacionais ainda necessárias:

- Docker Desktop instalado e iniciado; PostgreSQL não está embutido no instalador.
- O script scripts/start-desktop-postgres.ps1 precisa validar a identidade do serviço existente antes de reutilizar a porta 5434.
- Credencial de banco por instalação, protegida por DPAPI, antes de distribuição externa.
- Smoke test do MSI/NSIS: instalação limpa, primeiro start, backup/restore, atualização e desinstalação.
- Assinatura de código Windows e segredos oficiais de release, quando houver distribuição fora do host privado.
- Autorização oficial MFIT e gateway externo de mensageria continuam dependências externas.

## 8. Estimativa de conclusão

A matriz de 24 blocos foi recalculada a partir dos pesos e percentuais por bloco. Nesta revisão, os blocos de UI/UX (15), Agenda/Check-in (17) e Homologação/Release Candidate (24) foram atualizados com as evidências acima.

**Estimativa ponderada atual:**

- Implementação técnica: **97,53%**.
- Homologação operacional: **90,23%**.

Os valores agregados publicados anteriormente (97,70% e 90,65%) não reproduziam exatamente a soma ponderada dos valores e pesos da própria matriz. Esta revisão registra o recálculo. A implementação está muito avançada, mas o produto **ainda não deve ser declarado release-ready** enquanto não houver pacote Windows real, smoke test de instalação e hardening da credencial local.

## 9. Próximas ações prioritárias

1. Disponibilizar MSVC Build Tools e Windows SDK, ou executar o workflow Windows CI com o estado atual preservado.
2. Gerar MSI e NSIS e executar instalação limpa no Windows.
3. Migrar o fallback estático de PostgreSQL para segredo único por instalação protegido por DPAPI, com procedimento seguro para volumes já existentes.
4. Endurecer scripts/start-desktop-postgres.ps1 para validar imagem, versão, banco, usuário, credencial e bind antes de reutilizar a porta 5434.
5. Executar restore completo em banco isolado a partir do novo backup e documentar RTO/RPO.
6. Finalizar credenciais externas MFIT/mensageria e assinatura de release.
7. Fazer smoke test de ponta a ponta no portal com contratos reais e presenças individuais e em grupo.

---

**Política de preservação aplicada:** nenhuma alteração local preexistente foi descartada; não houve commit, push, reset ou clean.


---

## 10. Evolução Técnica da Continuidade (Sessão Noturna - 07/11/2026)

### 10.1. Auditoria Sistemática dos 13 Componentes da Toolchain
Realizada inspeção direta e automatizada no host Windows:

| Ferramenta / Componente | Versão / Caminho Identificado | Status no Host |
| :--- | :--- | :---: |
| **Node.js** | v24.21.0 | **OPERACIONAL** |
| **npm** | 11.19.0 | **OPERACIONAL** |
| **Java 21 LTS** | OpenJDK Temurin 21.0.12.1 LTS | **OPERACIONAL** |
| **jlink** | 21.0.12.1 (`C:\Program Files\Eclipse Adoptium\jdk-21.0.12.101-hotspot\bin\jlink.exe`) | **OPERACIONAL** |
| **Maven Wrapper** | Maven 3.9 / Spring Boot 3.5.16 (`apps/api/mvnw.cmd`) | **OPERACIONAL** |
| **Rust Compiler** | rustc 1.99.1 (`C:\Users\Ruan\.cargo\bin\rustc.exe`) | **OPERACIONAL** |
| **Cargo** | cargo 1.99.1 (`C:\Users\Ruan\.cargo\bin\cargo.exe`) | **OPERACIONAL** |
| **Rust Targets** | `x86_64-pc-windows-msvc`, `x86_64-pc-windows-gnu` | **CONFIGURADO** |
| **Docker Desktop** | Docker version 29.8.0 (Linux daemon ativo e saudável) | **OPERACIONAL** |
| **Tauri CLI** | `@tauri-apps/cli` v2.12.4 | **OPERACIONAL** |
| **Visual Studio Build Tools / MSVC** | vswhere não localizado; diretórios MSVC ausentes | **BLOQUEADO LOCAL** |
| **Windows SDK** | `C:\Program Files (x86)\Windows Kits` ausente | **BLOQUEADO LOCAL** |
| **Linker (link.exe / cl.exe)** | Não disponível no PATH | **BLOQUEADO LOCAL** |
| **WiX Toolset / NSIS** | Diretórios WiX/NSIS ausentes no host local | **BLOQUEADO LOCAL** |

**Espaço em Disco:**
- Unidade `C:`: 96,54 GB livres (Total 237,7 GB) — Amplo espaço para instalação dos compiladores.
- Unidade `D:`: 179,59 GB livres (Total 476,92 GB).

### 10.2. Proteção de Credenciais e DPAPI
- O cofre `WindowsDpapiCredentialVault` foi expandido para suportar formalmente o slot `DATABASE_PASSWORD`.
- Teste unitário dedicado `storesAndResolvesDatabasePasswordInVaultWithDpapiProtection` adicionado em `DesktopLocalAuthAndVaultTest.java`, validando criptografia AES-256-GCM sob DPAPI `CurrentUser`.
- Suíte `DesktopLocalAuthAndVaultTest` aprovada com 9/9 testes verdes.

### 10.3. Endurecimento do Inicializador do PostgreSQL
- `scripts/start-desktop-postgres.ps1` foi endurecido com validações rigorosas:
  * Verificação de bind: bloqueio imediato se o mapeamento não for estritamente restrito a `127.0.0.1`.
  * Validação de imagem: exige padrão `postgres:16-alpine`.
  * Verificação ativa de saúde: validação com `docker exec ... pg_isready -U kovian -d kovian`.
  * Teste executado com sucesso reutilizando o contêiner persistente `kovian-local-persistent-postgres-1`.

### 10.4. Verificação de Segurança de Atualização e Restauração Isolada
- `scripts/verify-update-db-safety.ps1` foi atualizado para auto-detectar o contêiner ativo na porta 5434.
- Teste de segurança executado com sucesso:
  * Schema live detectado: V32.
  * Backup gerado: `artifacts/private-install/backups/kovian-postgres-20261108T001910Z.dump`.
  * Restauração validada em banco descartável com Flyway V32 comprovada (`Safe = True`, `RestoreVerified = True`).

### 10.5. Recompilação do JAR e Testes Globais
- JAR Spring Boot reconstruído e empacotado:
  * `apps/api/target/kovian-api-0.1.0-SNAPSHOT.jar`
  * SHA-256: `AD868F1E9F10B290A5B03D52C923F2959E233F8A821259BA5439ADC1DD734931`.
  * Copiado para `artifacts/private-install/kovian-api-0.1.0-SNAPSHOT.jar`.
- **Resultados de Testes:**
  * Frontend & Contratos (`npm test`): **286/286 aprovados (100%)**.
  * Backend & Integração PostgreSQL descartável (`scripts/run-postgres-integration.ps1`): **275/275 aprovados (100%)**.
  * Total de testes automatizados válidos: **561 / 561 aprovados**.

---
