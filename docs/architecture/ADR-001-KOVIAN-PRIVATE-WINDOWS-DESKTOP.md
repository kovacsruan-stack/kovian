# ADR-001: KOVIAN Desktop privado para Windows

- **Estado:** Aceita como direção arquitetural; implementação incremental.
- **Escopo:** uso individual pelo proprietário. Não é SaaS, não é multiusuário e não oferece acesso operacional via navegador.
- **Plataforma-alvo:** Windows 10/11 x64.

## Decisões confirmadas

1. Distribuir KOVIAN como aplicativo desktop Windows usando Tauri 2.
2. Reaproveitar a interface React + TypeScript + Vite existente dentro do WebView do Tauri. O navegador externo não é uma superfície operacional suportada.
3. Executar a camada de aplicação/API localmente no computador. O backend Spring Boot existente será auditado e adaptado para modo single-user local; nenhum endpoint deve escutar em interfaces de rede externas.
4. Persistir dados operacionais localmente. PostgreSQL é o mecanismo existente e permanece durante a fase de compatibilidade. SQLite só poderá substituí-lo após auditoria de SQL/JPA, transações, Flyway, concorrência, backup e testes de migração. Não manter dois bancos como fontes de verdade.
5. KOVI AI terá roteamento híbrido: provedores remotos configuráveis e runtime local opcional. Segredos de provedores remotos ficam no cofre do sistema operacional, nunca no frontend, repositório ou banco em texto puro. Dados pessoais não serão enviados a provedores remotos sem configuração explícita.
6. Backups locais e cópia em nuvem criptografada. Criptografia client-side antes do upload; chaves e credenciais não ficam no mesmo local dos arquivos. Backup deve incluir manifesto, versão de schema, checksum e teste periódico de restauração.
7. Atualizações desktop via releases assinadas. Publicar apenas depois de CI, testes e aprovação. Atualização em segundo plano, instalação segura, migrações compatíveis e rollback do binário; backup pré-migração antes de mudanças destrutivas.
8. MFIT permanece integração externa autenticada. O aplicativo local não reutiliza sessão MCP do ChatGPT; credenciais e tokens são armazenados com proteção do sistema operacional e nunca são embutidos no instalador.

## Topologia alvo

```text
KOVIAN.exe (Tauri 2)
  ├── React UI (WebView2, sem servidor web público)
  ├── Desktop bridge (permissões mínimas)
  ├── KOVIAN API local (loopback / IPC restrito)
  │    ├── módulos internos: treinamento, financeiro, CRM, agenda
  │    ├── KOVI AI Router (remoto + runtime local)
  │    ├── Integration Hub (MFIT e outros conectores)
  │    └── serviços de backup e atualização
  └── Dados locais
       ├── banco operacional canônico
       ├── arquivos e anexos
       ├── logs de auditoria
       └── backups criptografados
```

## Fora de escopo por enquanto

- SaaS, cobrança, planos e provisionamento de tenants.
- Multi-workspace, gestão de equipes e login de múltiplos usuários.
- Portal web, navegador como cliente e acesso remoto à API local.
- Sincronização multi-dispositivo de dados operacionais.
- Migração imediata de PostgreSQL para SQLite.
- Distribuição pública ou auto-update sem chave real de assinatura.

## Segurança obrigatória

- API local vinculada somente a loopback e protegida por segredo/sessão local; não confiar apenas em CORS.
- WebView com CSP restritiva, allowlist de comandos Tauri e sem shell genérico.
- Tokens e chaves no Windows Credential Manager/DPAPI ou mecanismo equivalente.
- Instaladores e atualizações assinados; chave privada de updater fora do GitHub e do código-fonte.
- Backup criptografado antes de sair da máquina; restaurar deve validar integridade e versão.
- Atualizações e migrações devem ser transacionais ou recuperáveis, com backup prévio.
- Telemetria externa desativada por padrão.

## Fases de implementação

1. Inventário de dependências SaaS/OIDC/tenant e auditoria de persistência.
2. Shell Tauri e execução local segura, preservando a UI existente.
3. Modo single-user no backend e banco local.
4. Cofre de credenciais, roteador de IA híbrida e integração MFIT.
5. Backup local + remoto criptografado, com restauração testada.
6. Pipeline Windows MSI/NSIS, assinatura, releases e atualização automática.
7. Homologação em máquina Windows limpa e teste de recuperação.

## Critérios de aceite

- Instalação limpa no Windows sem Node.js, Java ou navegador externo instalados pelo usuário.
- O aplicativo inicia backend e dependências locais, e encerra-os corretamente.
- Nenhuma porta da API fica exposta à LAN.
- Dados persistem entre reinicializações e atualizações.
- Backup criptografado é restaurável em outra instalação autorizada.
- Atualizações rejeitam assinatura inválida e preservam dados.
- Testes existentes do web/API continuam passando.
- Nenhuma funcionalidade é declarada concluída sem execução e evidência de teste.
