# KOVIAN 2.0 — Continuidade técnica e hardening — 09/11/2026

## Identificação e preservação

- Repositório: D:\GitHub\kovian
- Branch preservada: feat/kovian-private-windows-desktop
- HEAD preservado: 8bc9f4b8abc4bc363f5ab748555a6cf3448dd009
- Trabalho realizado diretamente no host Windows win-ruan-note, sem Antigravity.
- Não houve commit, push, merge, checkout, reset, clean ou staging.
- Não houve execução de migration, escrita em banco persistente, instalação, deploy, envio de WhatsApp ou sincronização MFIT.
- Backups pontuais dos arquivos alterados nesta etapa em .sentinel-backups/migration-safety-*.

## Alterações desta etapa

### 1. Governança Flyway no Desktop
- Flyway foi desabilitado no perfil application-desktop.yml.
- O alvo máximo ficou explicitamente fixado em V41.
- validate-on-migrate ficou habilitado para validação quando o mecanismo controlado for utilizado.
- O backend Desktop não deve atualizar schema automaticamente durante o boot.
- A aplicação pode falhar na validação caso o banco esteja atrás do schema exigido; isso é intencionalmente mais seguro que alterar dados sem backup.

### 2. Migration Manager
- Inventário de migrations com SHA-256.
- Limite de schema aprovado V41; V42 é rejeitada.
- Rejeição de downgrade.
- Verificação de sequência completa de versões pendentes.
- Bloqueio de SQL detectado como destrutivo pela política Expand-and-Contract.
- Autorização exige token explícito APPLY_SCHEMA_V41.
- Backup obrigatório em formato PostgreSQL custom, restore isolado verificado, schema correspondente, manifesto correspondente, tamanho e SHA-256 válidos.
- Backup precisa ter no máximo 24 horas.
- A autorização retorna plano imutável e declara executionPerformed=false. O executor que aplicará SQL ainda não existe; nenhuma execução é feita por este módulo.

### 3. Segurança do servidor Vite
- O servidor de desenvolvimento foi restringido a 127.0.0.1.
- Removido allowedHosts=true, que desativava a proteção contra DNS rebinding.
- Contrato automatizado atualizado.

### 4. Performance e carregamento modular
- Os painéis operacionais mais pesados passaram a ser carregados sob demanda com React.lazy: Treinador Ruan, MCP, My Day, Nutrição, Relatórios, Comunicação, Avaliações, Atualizador, Student 360, Tracking Hub, First Access e painéis financeiros.
- A entrada autenticada passou a ter fallback Suspense explícito, evitando tela vazia durante carregamento de módulos.
- Teste de contrato dedicado adicionado para impedir regressão do lazy loading.

### 5. Testes e documentação
- Novos testes para limite V41, V42 bloqueada, sequência incompleta, aprovação explícita, backup recente, restore verificado e checksum.
- Contratos do perfil Desktop atualizados.
- Criado docs/operations/CONTROLLED_MIGRATIONS.md com invariantes, procedimento e bloqueios.

## Validação observada nesta etapa

- Node.js: 344 testes aprovados, 0 falhas.
- Frontend: npm run build aprovado.
- Maven Wrapper: 306 testes, 0 falhas, 0 erros, 4 ignorados.
- git diff --check: aprovado.
- Build frontend aprovado sem aviso de chunk acima de 500 kB. O chunk principal caiu de 613.03 kB (gzip 163.63 kB) para 364.45 kB (gzip 104.51 kB), redução de aproximadamente 40,6% no tamanho minificado.
- Rust: não validado nesta máquina porque cargo não está disponível no PATH.
- PowerShell AST do publicador: validado na etapa anterior; não foi alterado nesta etapa.
- Testes de PostgreSQL real/isolamento não foram reexecutados nesta etapa; quatro testes Maven foram ignorados.

## Bloqueios restantes

1. Implementar e testar executor real de migrations com backup/restauração, lock, aplicação sequencial e verificação pós-migração. O manager atual só autoriza e gera plano.
2. Consultar novamente a versão real e os checksums do banco local imediatamente antes de qualquer migração. O histórico V38 é apenas observação anterior.
3. Gerar backup novo, restaurá-lo em ambiente isolado e homologar V39→V41 com cópia representativa dos dados.
4. Reexecutar integração PostgreSQL real, RLS, grants, FORCE RLS e isolamento entre tenants.
5. Instalar e homologar instalador Windows em máquina limpa e em upgrade, com restauração e atualizador.
6. Disponibilizar toolchain Rust/Cargo para executar fmt e testes Tauri.
7. Monitorar o bundle após novas funcionalidades e manter lazy loading para evitar regressão acima de 500 kB.
8. Revisar topologia de proxy para rate limiting de formulários públicos antes de exposição externa.
9. Revisar o conjunto de alterações Git pré-existentes antes de staging; o working tree já estava amplamente modificado e não foi reorganizado nesta etapa.

## Conclusão

A proteção contra migrations automáticas no Desktop foi aplicada e testada por contrato. O caminho de autorização para migrations foi fortalecido, mas não deve ser confundido com executor pronto ou homologação de banco. O KOVIAN permanece em desenvolvimento/homologação, sem liberação para atualização de banco ou instalação final até fechar os bloqueios acima.
## Complemento — governança de migrations e QA do instalador (09/11/2026)

- MigrationManager agora bloqueia DROP TABLE/COLUMN/SCHEMA/TYPE/SEQUENCE e TRUNCATE, inclusive com IF EXISTS; detecta versões duplicadas; rejeita plano sem migrations; valida identidade do banco, checksum e tamanho do backup, versão Flyway do restore e horário recente da verificação.
- Backups criptografados KVN2 são validados pelo hash e tamanho do artefato cifrado. O verificador só marca verifiedRestore=true depois de pg_restore bem-sucedido em container isolado e consulta de integridade; registra versão Flyway e horário UTC da verificação.
- Criado scripts/preflight-kovian-postgres.ps1: inventário somente leitura de versão Flyway, falhas, tabelas públicas, RLS e FORCE RLS; também distingue banco vazio real de banco sem histórico Flyway mas com tabelas.
- Criado perfil isolado application-desktop-migrate.yml e executor scripts/migrate-kovian-desktop.ps1. Inicialização vazia exige token INITIALIZE_EMPTY_DATABASE_V41; upgrade exige APPLY_SCHEMA_V41, backup restaurado/verificado, app fechado, plano salvo e confirmação PowerShell. O perfil normal desktop permanece com Flyway desabilitado.
- A autorização de produção foi portada para PowerShell no executor instalado, sem dependência de Node.js no computador do usuário. O CLI JavaScript permanece como ferramenta de desenvolvimento/testes; o executor PowerShell gera plano e declara executionPerformed=false antes de aplicar. Nenhuma migration foi executada no banco persistente nesta sessão.
- Preflight somente leitura executado no container local kovian-local-persistent-postgres-1: schema V38, 0 migrations com falha, 76 tabelas públicas, nenhuma tabela sem RLS ou sem FORCE RLS. Nenhum dado de aluno/tenant foi consultado.
- A homologação do instalador passou a exigir que MSI e NSIS contenham o mesmo JAR e os scripts de backup, restore, preflight e migration, além do inventário SQL V1-V42. A suíte inicializa somente o PostgreSQL descartável para V41, excluindo V42, testa o plano do executor empacotado e exercita a criação/replay/conflito do primeiro workspace pela API.