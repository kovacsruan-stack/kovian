# Plano de Migração e Transição: KOVIAN Private Hybrid V2

Este plano detalha o roteiro técnico por lotes para realizar a transição arquitetural do KOVIAN do modelo desktop-local exclusivo para o modelo **Private Hybrid V2** (Backend Cloud + PostgreSQL Cloud + Windows Desktop + Web Privada), garantindo preservação integral de funcionalidades e zero regressão.

---

## 1. Diretrizes Inegociáveis da Migração
1. **Sem Big-Bang**: o sistema atual deve continuar executando localmente e compilando com zero falhas em todos os passos.
2. **Sem Regressão de Domínio**: Alunos, Treinos, Avaliações, Financeiro, Agenda e Treinador Ruan IA mantêm suas regras e contratos de API inalterados.
3. **Escopo Bloqueado**: Proibido adicionar multi-tenant público, franquias ou marketplace.
4. **Segurança Prioritária**: Criptografia de segredos e backups deve ser elevada para padrões de autenticação formal (`AES-256-GCM` e DPAPI).

---

## 2. Divisão em Lotes Executáveis (Work Batches)

### Lote 1 — Blindagem de Segurança Local e Preparação do Backend Independente (CONCLUÍDO)
- **Cofre Windows DPAPI**:
  - [`WindowsDpapiCredentialVault.java`](file:///D:/GitHub/kovian/apps/api/src/main/java/com/kovian/api/desktop/WindowsDpapiCredentialVault.java) atualizado para proteger a chave mestra utilizando Windows DPAPI real (`[Security.Cryptography.ProtectedData]::Protect` / `Unprotect` no escopo `CurrentUser` em `master.key.dpapi`), com migração transparente de qualquer `master.key.bin` legado.
- **Backup Criptografado com AES-256-GCM**:
  - [backup-kovian-postgres.ps1](file:///D:/GitHub/kovian/scripts/backup-kovian-postgres.ps1) e [verify-kovian-postgres-backup.ps1](file:///D:/GitHub/kovian/scripts/verify-kovian-postgres-backup.ps1) migrados para `AES-256-GCM-PBKDF2-SHA256` autenticado com cabeçalho versionado `KVN2`, nonce único de 12 bytes, tag de autenticação de 16 bytes e compatibilidade retroativa com arquivos legados em `AES-256-CBC`.
- **Desacoplamento do Backend do Launcher Tauri**:
  - Criado perfil [`application-cloud.yml`](file:///D:/GitHub/kovian/apps/api/src/main/resources/application-cloud.yml) e `.env.cloud.example`; launcher Rust [`src-tauri/src/main.rs`](file:///D:/GitHub/kovian/src-tauri/src/main.rs) suporta `KOVIAN_HYBRID_REMOTE_API_URL` (`hybrid-cloud` vs `desktop-local`).
- **Evolução de Domínio (`V30`)**:
  - Criada migração [`V30__trainer_evolution_nutrition_and_hybrid_outbox.sql`](file:///D:/GitHub/kovian/apps/api/src/main/resources/db/migration/V30__trainer_evolution_nutrition_and_hybrid_outbox.sql) com `trainer_exercise_catalog`, `trainer_nutrition_plans` (com bloqueio `chk_nutrition_plan_approved_requires_nutritionist`), `hybrid_client_sync_ledger` e políticas RLS `kovian_tenant_isolation`.

### Lote 2 — Provisão de Infraestrutura Cloud Econômica
- **Seleção de Provedor**:
  - Opção recomendada: VPS Linux (Hetzner / DigitalOcean / Linode) com Docker Compose rodando API Spring Boot e PostgreSQL 16 com volume persistente e TLS automatizado (Caddy ou Nginx com Let's Encrypt), OU serviço gerenciado econômico (Neon / Supabase para PostgreSQL + Render / Railway para Spring Boot).
- **Hardening e Migrações Cloud**:
  - Execução de Flyway `V1`–`V29` no banco cloud.
  - Testes de isolamento RLS e trigger immutability no ambiente remoto.

### Lote 3 — Autenticação Privada Web & Desktop
- **Gateway de Acesso Unificado**:
  - Implementar login privado para o único administrador com proteção contra brute-force (já existente via `PlatformAdminRateLimiter` ou serviço de sessão com cookie `HttpOnly` / `SameSite=Strict`).
  - Bridge no desktop para conectar à URL cloud configurada, com fallback automático para loopback caso o desktop rode em modo offline.

### Lote 4 — Cache Persistente e Transactional Outbox no Desktop
- **Leitura Resiliente (Cache Local)**:
  - Armazenamento local leve (IndexedDB ou SQLite embutido via plugin Tauri) para listagem instantânea de alunos, histórico de treinos e agenda.
- **Fila Offline de Escrita**:
  - Criação de atendimentos, notas de sessões e rascunhos de treino enfileirados localmente com UUID e `Idempotency-Key`, sincronizados automaticamente quando houver conectividade.

### Lote 5 — Interface Web Privada Responsiva
- **Reutilização da UI**:
  - Ajustes de layout responsivo em [TrainerModulePanel.tsx](file:///D:/GitHub/kovian/src/components/TrainerModulePanel.tsx) e [AuthGate.tsx](file:///D:/GitHub/kovian/src/AuthGate.tsx) para visualização confortável em telas de smartphones e tablets.
  - Build do frontend SPA servido sob HTTPS restrito.

### Lote 6 — Homologação Integrada e DR Drill
- **Ensaio de Restauração**:
  - Validação de backup diário cloud com download e restauração em banco isolado.
- **Auditoria de Conectividade MFIT e IA**:
  - Validação dos endpoints de IA e MFIT operando a partir da nuvem com chaves armazenadas em variáveis de ambiente da nuvem.
