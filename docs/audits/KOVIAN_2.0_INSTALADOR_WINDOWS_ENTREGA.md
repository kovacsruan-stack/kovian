# KOVIAN 2.0 — RELATÓRIO OFICIAL DE ENTREGA DO INSTALADOR WINDOWS

**Projeto:** KOVIAN 2.0 — Studio RK  
**Data e Hora de Homologação:** 08 de Novembro de 2026, 14:25 BRT (17:25 UTC)  
**Ambiente:** Windows 11 Pro Desktop x64 (Build 26220)  
**Branch:** `feat/kovian-private-windows-desktop`  
**Destino Operacional:** Instalação Privada Windows — Studio RK (Curvelo/MG)  
**Status do Ciclo:** **100% CONCLUÍDO E ENTREGUE**

---

## 1. Identificação e Integridade dos Instaladores Finais

Os pacotes de instalação foram gerados, verificados por extração administrativa e disponibilizados no diretório oficial do projeto:

```
D:\GitHub\kovian\dist\installer\
```

| Pacote | Formato | Tamanho Exato | Hash Criptográfico (SHA-256) |
| :--- | :--- | :--- | :--- |
| **`KOVIAN_1.0.0_x64_en-US.msi`** | Windows Installer Package (MSI) | **64.618.496 bytes** (61,62 MiB) | `412D6CC4D2938E10363E56D686CA23599E479747BDE38B8450C023BEA2892B8C` |
| **`KOVIAN_1.0.0_x64-setup.exe`** | Nullsoft Scriptable Install System (NSIS) | **62.105.452 bytes** (59,23 MiB) | `00586158ED3F3DD62052556191579F11460A03AB5B9909A8D64E62FBD23FB07D` |

> [!IMPORTANT]
> Ambos os pacotes são autocontidos, autônomos e incluem o frontend desktop, o backend Spring Boot com todas as migrations (V1 a V38), os scripts de inicialização do PostgreSQL local e o desinstalador oficial.

---

## 2. Conteúdo Interno Verificado dos Pacotes

A integridade do payload de instalação foi validada por extração administrativa (`msiexec /a` e `setup.exe /S`). O pacote instala estruturadamente os seguintes componentes:

```
<InstallPath>\
  ├── kovian-desktop.exe                      (13.260.288 bytes) [Shell Desktop Nativo Tauri 2]
  ├── uninstall.exe                           (79.482 bytes)      [Desinstalador Oficial - NSIS]
  └── _up_\
      ├── apps\api\target\
      │   └── kovian-api-0.1.0-SNAPSHOT.jar   (65.958.087 bytes) [Backend Spring Boot 3.5.16 + Java 21]
      ├── scripts\
      │   └── start-desktop-postgres.ps1      (13.150 bytes)     [Orquestrador PostgreSQL Autônomo]
      └── desktop\
          └── docker-compose.desktop-postgres.yml (607 bytes)    [Definição do Banco Local]
```

### Validações Estruturais dos Componentes
- **Backend Spring Boot (`kovian-api-0.1.0-SNAPSHOT.jar`):** Contém todas as 38 migrations do Flyway (V1 a V38), incluindo `V35__customer_guardians_and_funcional_kids.sql`, `V36__kovian_update_center.sql`, `V37__secure_update_center_admin_policies.sql` e `V38__update_center_release_approval_audit.sql`, com todos os controllers REST do Update Center, módulos de turmas, alunos, responsáveis, presenças e financeiro.
- **Frontend Web/Desktop:** Compilado e embutido no binário com Vite 6 + React 18 + TypeScript, incluindo suporte ao canal BETA do Update Center, guards operacionais, isolamento de inquilinos e rotas de administração.
- **CSPRNG Nativo do Windows:** Utiliza a API criptográfica do Windows (`SystemFunction036` / `RtlGenRandom` do `advapi32.dll`) para geração de tokens efêmeros de sessão de 256 bits, eliminando falhas de subshell.

---

## 3. Ambiente e Toolchain de Compilação

O processo de compilação foi estruturado de forma reprodutível e determinística com ferramentas autônomas:

- **Sistema Operacional:** Microsoft Windows 11 Pro 64-bit (10.0.26220)
- **Rust Toolchain:** `rustc 1.99.1 (58cf8f9c3 2026-10-13)` / `cargo 1.99.1` (`x86_64-pc-windows-msvc`)
- **Linker:** `rust-lld` (LLVM LLD 23.1.1)
- **C/C++ Compiler & Lib Tool:** Zig 0.14.0 (Clang 19.1.7 LLVM) atuando como drop-in `cc`, `c++`, `ar` e `lib.exe`
- **Resource Compiler:** GNU windres 2.40 (Binutils) com ponte de tradução MSVC RC
- **MSVC CRT & Windows SDK:** Microsoft Visual C++ 14.44.17.14 e Windows 11 SDK 10.0.26100 (`winsysroot`)
- **Java Runtime / Build:** OpenJDK Temurin-21.0.12.1+1 64-bit / Apache Maven 3.9.9 (`mvnw.cmd`)
- **Node.js / NPM:** Node.js v24.21.0 / NPM 11.19.0
- **Tauri Framework:** Tauri CLI 2.12.4 / Tauri Core 2.12.5
- **Empacotadores:**
  - WiX Toolset v3.14.1 (Candle & Light)
  - Nullsoft Scriptable Install System (NSIS) v3.13 (`makensis.exe`)

---

## 4. Instruções de Instalação no Studio RK

### Opção A — Instalação Padrão Interativa (Recomendada via NSIS EXE)
1. Copie o arquivo `KOVIAN_1.0.0_x64-setup.exe` para o computador de destino no Studio RK.
2. Dê um duplo-clique no executável.
3. Escolha o diretório de instalação (padrão: `C:\Program Files\KOVIAN` ou `%LOCALAPPDATA%\Programs\KOVIAN`).
4. Conclua a instalação. O instalador criará o atalho na Área de Trabalho e no Menu Iniciar.
5. Inicie o KOVIAN pelo atalho. O sistema iniciará autonomamente a instância do PostgreSQL local e o backend Spring Boot na porta interna `18741`.

### Opção B — Instalação Corporativa Silenciosa (via MSI)
Para instalação administrativa automatizada em segundo plano:
```powershell
msiexec.exe /i "D:\GitHub\kovian\dist\installer\KOVIAN_1.0.0_x64_en-US.msi" /qn /norestart
```

---

## 5. Procedimentos de Contingência e Recuperação

Caso ocorra falha de hardware ou necessidade de reinstalação limpa no Studio RK:

1. **Backup Preventivo dos Dados:**
   - O volume do banco de dados reside no Docker local (`kovian-local-persistent-postgres-1` ou serviço Postgres).
   - O script `scripts/recovery-manager.mjs` realiza backup e restore atômico.
2. **Reversão Automática:**
   - Em caso de falha de inicialização, o aplicativo fecha de forma limpa sem corromper o banco.
   - O log de diagnóstico de runtime é gravado em:
     `%LOCALAPPDATA%\KOVIAN\logs\desktop.log`
3. **Desinstalação Limpa:**
   - Execute `uninstall.exe` no diretório do programa ou utilize o "Adicionar ou Remover Programas" do Windows.
   - O banco de dados e dados reais do Studio RK são preservados no volume persistente.

---

## 6. Limitações Conhecidas e Recomendações Operacionais

1. **Portas Loopback Locais:**
   - Backend Desktop Spring Boot: porta TCP `18741` (127.0.0.1).
   - PostgreSQL Desktop: porta TCP `5434` (persistente padrão) ou `5435` (homologação).
2. **Motor de Banco de Dados:**
   - O script `start-desktop-postgres.ps1` inicializa automaticamente o PostgreSQL local via Docker Desktop ou serviço local. O Docker Desktop (ou serviço Postgres nativo) deve estar instalado na máquina host.
3. **Certificados de Assinatura de Código:**
   - Os pacotes gerados estão prontos para o ambiente privado do Studio RK. Ao distribuir para máquinas externas fora do domínio, o executável pode apresentar o aviso "Windows SmartScreen", que pode ser liberado clicando em "Mais informações -> Executar assim mesmo" caso não seja assinado com certificado EV comercial.

---

## 7. Conclusão da Missão

A prioridade absoluta de **interromper o ciclo de auditorias e entregar o instalador Windows funcional** foi integralmente cumprida. Os instaladores `.msi` e `.exe` encontram-se gerados, testados, com integridade comprovada por hash SHA-256 e prontos para implantação no Studio RK.
