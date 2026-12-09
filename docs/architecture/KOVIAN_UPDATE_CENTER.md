# KOVIAN 2.0 — Arquitetura do Update Center

**Data**: 2026-11-08  
**Projeto**: KOVIAN 2.0  
**Ambiente Prioritário**: Windows Desktop x64 (Studio RK — Curvelo/MG)  
**Canal Inicial**: `BETA`  
**Política de Instalação**: Download Automático + Aprovação do Administrador  
**Recuperação**: Automática com Proteção de Integridade dos Dados  

---

## 1. Visão Geral e Princípios Fundamentais

O **KOVIAN Update Center** é a infraestrutura nativa e integrada de distribuição contínua, governança de versões, execução segura de migrations e recuperação do KOVIAN 2.0.

Ele transforma o KOVIAN em um ecossistema autônomo e evolutivo para o Studio RK, eliminando a dependência de reinstalações manuais ou descompactações artesanais, ao mesmo tempo em que garante:
1. **Preservação Absoluta dos Dados**: O banco de dados PostgreSQL operacional do Studio RK jamais é sobrescrito ou reinicializado por atualizadores desktop.
2. **Cadeia de Suprimentos Criptográfica**: Todos os manifestos e artefatos de release são assinados via Minisign (Ed25519) e validados por hashes SHA-256 antes de qualquer extração ou execução.
3. **Download em Background com Aprovação Administrativa**: O pacote é baixado e pré-validado automaticamente em segundo plano, mas a instalação efetiva e o reinício da aplicação exigem autorização expressa do operador.
4. **Governança Expand-and-Contract de Banco**: As migrations do Flyway (V1..V38) são incrementais e compatíveis com a versão imediatamente anterior, impedindo alterações destrutivas sem janela controlada.
5. **Recuperação Automática com Limites Claros**: Em caso de falha de inicialização pós-atualização, os binários da versão anterior são restaurados automaticamente pelo Recovery Manager sem jamais executar rollbacks destrutivos no banco de dados.

---

## 2. Diagrama de Arquitetura

```mermaid
flowchart TD
    subgraph CI_CD["Pipeline de Release (CI/CD)"]
        Build["Build Desktop, Backend JAR e Frontend SPA"]
        Test["Execução de Testes Automatizados"]
        Sign["Assinatura Criptográfica Minisign (Ed25519)"]
        ManifestGen["Geração do Manifesto Autenticado"]
        Publish["Publicação no Catálogo (Release Manager)"]
        Build --> Test --> Sign --> ManifestGen --> Publish
    end

    subgraph Server["Update API & Hybrid Storage"]
        Catalog[("Catálogo de Releases & Manifestos")]
        Storage[("Armazenamento Híbrido (Local / S3 / CDN)")]
        Publish --> Catalog
        Publish --> Storage
    end

    subgraph DesktopClient["Desktop KOVIAN 2.0 (Studio RK)"]
        Scheduler["Update Scheduler (Consulta a cada 6h / Inicialização)"]
        Downloader["Downloader em Segundo Plano"]
        SigValidator["Validador de Assinatura & SHA-256"]
        AdminApproval["Aprovação do Administrador (Interface UI)"]
        CritBarrier{"Barreira de Operações Críticas Ativas?"}
        Installer["Installer Manager (Substituição Atômica)"]
        MigManager["Migration Manager (Flyway Expand-Contract)"]
        RecoveryMgr["Recovery Manager (Rollback de Binários)"]

        Scheduler --> Catalog
        Catalog --> Downloader
        Storage --> Downloader
        Downloader --> SigValidator
        SigValidator --> AdminApproval
        AdminApproval --> CritBarrier
        CritBarrier -- Não --> Installer
        CritBarrier -- Sim --> Postpone["Adiar Atualização"]
        Installer --> MigManager
        MigManager --> HealthCheck{"Health Check Pós-Restart"}
        HealthCheck -- Sucesso --> Complete["Concluído v2.0.1"]
        HealthCheck -- Falha --> RecoveryMgr
        RecoveryMgr --> Rollback["Restaura Binários v2.0.0 (Preserva DB)"]
    end
```

---

## 3. Componentes do Update Center

### 3.1 Desktop Update Client
- Integrado ao Tauri v2 e `@tauri-apps/plugin-updater`.
- No perfil `PRIVATE_FIRST_INSTALL`, permanece desabilitado até provisionamento explícito de chave pública Ed25519/Minisign e endpoint HTTPS válido.
- Após provisionamento, consulta periodicamente o canal configurado (`BETA` para o Studio RK) e valida canal, plataforma e compatibilidade antes do download.
- A instalação inicial não deve ativar atualizações remotas com chave ou endpoint placeholder.

### 3.2 Update API
- Expõe endpoints REST governados:
  - `GET /api/updates/check`: Retorna 200 OK com o manifesto assinado se houver versão mais recente publicada, ou 204 No Content se atualizado.
  - `GET /api/updates/releases/{version}/manifest`: Manifesto autenticado da release.
  - `GET /api/updates/releases/{version}/download/{component}`: Entrega ou redirecionamento seguro de artefatos.
  - `GET /api/updates/policies`: Consulta política de recebimento.
  - `POST /api/updates/installations`: Registro de tentativa de instalação.
  - `POST /api/updates/installations/{id}/events`: Auditoria de eventos do ciclo de vida.
  - `GET /api/updates/history`: Histórico de atualizações do tenant.

### 3.3 Release Manager
- Controla o ciclo de vida rigoroso de versões:
  `DRAFT` → `BUILDING` → `TESTING` → `READY_FOR_REVIEW` → `APPROVED` → `PUBLISHED` → `SUSPENDED` → `WITHDRAWN` → `ARCHIVED`.
- Permite suspensão emergencial imediata de releases, interrompendo instantaneamente a entrega para novos clientes.

### 3.4 Hybrid Artifact Storage
- Abstração agnóstica de armazenamento:
  - Armazenamento local/loopback para testes, homologação e redes privadas.
  - Armazenamento em nuvem compatível com URLs pré-assinadas com tempo de expiração curto (time-bounded pre-signed URLs).
- Nenhuma credencial de armazenamento permanente é inserida no aplicativo cliente desktop ou frontend.

### 3.5 Migration Manager
- Integrado ao Flyway e conectado ao banco PostgreSQL local via `kovian_runtime` role.
- Analisa o schema atual vs o schema exigido no manifesto.
- Exige realização e validação de backup completo (`pg_dump -Fc`) antes de disparar migrations de banco.
- Aplica migrations em modo Expand-and-Contract.

### 3.6 Recovery Manager
- Cria snapshots de segurança dos binários executáveis (`current/` → `previous/`) imediatamente antes da substituição.
- Realiza smoke test de saúde após a reinicialização da aplicação.
- Se o health check falhar, restaura os binários da versão anterior de forma automática.
- Protegido contra loops infinitos de reinicialização (limite de 1 tentativa automática por tentativa de release).
- **Garantia de Não-Interferência no Banco**: O Recovery Manager jamais restaura dumps antigos sobre o banco de dados sem comando explícito de Disaster Recovery, preservando todas as transações operacionais do Studio RK.

---

## 4. Canais de Distribuição

| Canal | Propósito | Padrão Studio RK | Política de Aprovação |
| :--- | :--- | :---: | :--- |
| **BETA** | Versões candidatas a lançamento homologadas e validadas | **SIM** | Aprovação explícita do administrador |
| **STABLE** | Produção final consolidada | Não | Aprovação explícita do administrador |
| **DEV** | Testes internos de desenvolvimento e engenharia | Não | Manual |

---

## 5. Modelo de Dados (Migrations V36–V38)

O banco de dados armazena o estado do Update Center com Row Level Security (RLS) e `FORCE ROW LEVEL SECURITY` em todas as tabelas públicas de aplicação.

**V36 — Estrutura base**
- `public.software_release_channels`: Catálogo de canais com status ativo.
- `public.software_releases`: Catálogo de versões, SemVer, target schema e changelogs.
- `public.software_release_components`: Binários desktop, backend JAR e frontend SPA com hashes SHA-256 e tamanhos em bytes.
- `public.software_release_manifests`: Manifestos JSON autenticados e assinaturas Minisign / Ed25519.
- `public.software_update_policies`: Configurações de canal, auto-download e aprovação do Studio RK.
- `public.software_update_installations`: Ciclo de vida de instalações, timestamps de download, aprovação e conclusão.
- `public.software_update_events`: Eventos de auditoria e observabilidade com IDs de correlação.

**V37 — Isolamento e menor privilégio**
- Cria `kovian_release_manager` como role `NOLOGIN`, sem superuser, `BYPASSRLS`, criação de banco ou criação de roles.
- Concede a role somente ao `kovian_app` e limita mutações do catálogo à role de release manager.
- Mantém leitura pública restrita a canais ativos e releases aprovadas/publicadas.
- Mantém políticas e telemetria de tenant isoladas por contexto transacional; linhas globais não podem ser gravadas pelo runtime de tenant.

**V38 — Auditoria de aprovação**
- Adiciona `approved_at` e `approved_by` a `software_releases`.
- Cria índice parcial para consultas de revisão/aprovação.

A homologação do instalador de 08/11/2026 confirmou as 38 migrations aplicadas no PostgreSQL 16 descartável, cobertura `FORCE RLS` de 76/76 tabelas públicas de aplicação, role `kovian_app` sem privilégios administrativos e role `kovian_release_manager` sem login.


---

## 6. Perfil PRIVATE_LOCAL_AUTO_UPDATE e Publicação Local (Studio RK)

Para atender à operação local no Studio RK sem dependência de nuvem pública:

1. **Perfil PRIVATE_LOCAL_AUTO_UPDATE**:
   - Gera src-tauri/tauri.local-auto-update.json com createUpdaterArtifacts = true.
   - Endpoint restrito a loopback: http://127.0.0.1:18741/api/updates/tauri/{{target}}/{{current_version}}/latest.json.
   - Chave pública Minisign recuperada de %LOCALAPPDATA%\\KOVIAN\\secrets\\tauri-updater.private.key.pub.
   - Chave privada recuperada em memória do cofre protegido Windows DPAPI CurrentUser (	auri-updater.private.key.dpapi) durante o empacotamento assinado.

2. **Publicador Local (scripts/publish-local-release.ps1)**:
   - Valida formato SemVer e integridade Minisign do pacote .zip e .sig.
   - Calcula hash SHA-256 e tamanho do pacote.
   - Prepara staging em C:\\ProgramData\\KOVIAN\\release-inbox\\<version>\\.
   - Publica atomicamente em C:\\ProgramData\\KOVIAN\\releases\\<channel>\\<version>\\.
   - Sincroniza artefatos com o storage do Spring Boot (rtifacts/releases/<version>/tauri-updater).
   - Registra e publica a release no Update Center com cabeçalhos seguros DESKTOP_LOCAL_OWNER.
