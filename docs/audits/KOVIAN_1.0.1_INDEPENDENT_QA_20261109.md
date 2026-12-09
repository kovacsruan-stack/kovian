# KOVIAN 2.0 — Homologação independente do instalador 1.0.1
Data: 2026-11-09
Host: win-ruan-note
Repositório: D:\GitHub\kovian
Branch: feat/kovian-private-windows-desktop
HEAD preservado: 8bc9f4b8abc4bc363f5ab748555a6cf3448dd009

## Resultado

A validação independente dos artefatos 1.0.1 passou nos testes de build frontend, suíte backend, integridade criptográfica e instalação isolada do pacote Windows.

### Evidências

- Frontend: npm run check — build TypeScript/Vite concluído; 307 testes aprovados, zero falhas.
- Backend: mvnw -B -ntp clean verify — BUILD SUCCESS; 275 testes, zero falhas, quatro skips condicionados a infraestrutura externa/ambiente.
- CORS: SecurityConfigCorsTest — 3 testes aprovados.
- PowerShell: parser aceitou build, publisher, verifier e bootstrap scripts.
- Node: --check passou para scripts de configuração e verificação de assinaturas.
- Instalador: verify-windows-installer.ps1 -Version 1.0.1 concluiu com WINDOWS_INSTALLER_END_TO_END=SUCCESS.
- O teste de instalador usou instalação NSIS em diretório temporário e PostgreSQL 16 descartável, sem dados do Studio RK.
- Java 21.0.12.1 iniciou o JAR empacotado; Spring Boot atingiu HEALTH=UP.
- 38 migrations Flyway aplicadas no banco descartável; 76/76 tabelas de aplicação com RLS habilitado e forçado.
- Testes de autenticação negativa/positiva e replay passaram.
- JAR em apps/api/target e JAR em artifacts/private-install têm 647 entradas idênticas, sem diferenças de conteúdo.
- Verificação Minisign vinculada à versão 1.0.1 passou para EXE, MSI e ZIP (3/3).

### Artefatos verificados

| Artefato | Bytes | SHA-256 |
|---|---:|---|
| KOVIAN_1.0.1_x64-setup.exe | 94,370,062 | 144927FAD4F00823D2EDC0F42147A03A71F7FFF3DD54B25E3FB7383964946F02 |
| KOVIAN_1.0.1_x64_en-US.msi | 99,906,374 | E74BF59ED72F16FFA66C698CDD2FD2A225618AE9C57281293969745F021267A9 |
| KOVIAN_1.0.1_x64-setup.nsis.zip | 94,378,831 | 4217968313DBFC50D863973B5D077C0C7C87AEBCF4317F5E048F5F6A17AFAF32 |

### Estado do Auto Update

- O perfil tauri.local-auto-update.json está configurado com versão 1.0.1, endpoint local BETA, chave pública e instalação NSIS currentUser.
- O perfil tauri.private-first-install.json continua deliberadamente sem updater habilitado; não deve ser usado para produzir um bootstrap que precise receber atualizações.
- ZIP e assinatura foram copiados para C:\ProgramData\KOVIAN\releases\BETA\1.0.1 e C:\Users\Ruan\AppData\Local\KOVIAN\releases\1.0.1.
- O Update Center API não estava em execução na validação; não há confirmação de registro/aprovação/publicação do manifesto no banco. A publicação física local não equivale a uma release servida pelo endpoint latest.json.
- A instalação 1.0.0 anterior não tem updater nativo habilitado. O caminho suportado é instalar o bootstrap 1.0.1 e depois homologar 1.0.1 → 1.0.2.

## Bloqueios e ressalvas

1. EXE e MSI estão NotSigned em Authenticode. Minisign é válido para o updater, mas não substitui a assinatura Authenticode do Windows/SmartScreen.
2. A compilação Rust local não foi validada neste host porque link.exe (MSVC Build Tools) não está disponível no ambiente de shell usado para cargo check.
3. O teste isolado não abre a janela Tauri/WebView2. A tela branca só pode ser considerada corrigida após instalação bootstrap em diretório separado e teste visual real de inicialização.
4. O ciclo real de atualização automática 1.0.1 → 1.0.2 ainda não foi executado.
5. O endpoint local do updater depende do Update Center Spring Boot e do manifesto publicado. A API não foi iniciada contra o banco persistente nesta homologação, para preservar dados e credenciais existentes.

## Integridade operacional

- Branch e HEAD preservados.
- Nenhum commit, push, merge ou deploy executado.
- Nenhuma limpeza/reset do repositório.
- Instalação antiga em D:\GitHub\KOVIAN preservada.
- Nenhum banco persistente iniciado, migrado ou alterado.
- Nenhum recurso pago provisionado.