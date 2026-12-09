# KOVIAN 2.0 — Segurança e Governança Criptográfica do Update Center

**Data**: 2026-11-08  
**Projeto**: KOVIAN 2.0 — Studio RK  
**Padrão de Segurança**: OWASP ASVS / CIS Benchmark / Princípio do Menor Privilégio  

---

## 1. Modelo Criptográfico e Chaves

O ecossistema do KOVIAN Update Center implementa autenticação e integridade em duas camadas criptográficas independentes:

### 1.1 Assinatura Digital dos Artefatos (Minisign / Ed25519)
- **Algoritmo**: Ed25519 (chave pública de 32 bytes codificada em Base64).
- **Compatibilidade**: Padrão oficial do Tauri v2 Updater (`@tauri-apps/plugin-updater`).
- **Chave Pública**: Embarcada na configuração do cliente desktop (`tauri.conf.json` ou cofre seguro DPAPI).
- **Chave Privada**: Mantida **estritamente fora do repositório**, em segredo protegido de CI/CD (`TAURI_SIGNING_PRIVATE_KEY`). Jamais é incluída no frontend, no executável desktop ou nos pacotes de instalação.

### 1.2 Assinatura e Digest do Manifesto
- O manifesto de atualização JSON contém o SHA-256 e a assinatura do pacote.
- O próprio manifesto é assinado com identificador de publicador, timestamp ISO-8601 e data de validade (`valid_until`).
- Tentativas de ataque por replay ou downgrade são rejeitadas:
  - `targetVersion` deve ser estritamente superior à `installedVersion` segundo a especificação SemVer 2.0.0.

---

## 2. Proteção contra Vetores de Ataque Comuns

### 2.1 Rejeição de Comandos Arbitrários Remotos
- A Update API **não envia scripts PowerShell ou arquivos batch** para execução cega no computador cliente.
- O cliente aceita apenas pacotes pré-definidos (`.zip` contendo o instalador assinado MSI/NSIS).
- A execução do instalador é orquestrada localmente pelo binário nativo do Tauri.

### 2.2 Prevenção de Path Traversal
- Em `ArtifactStorageService.java`, qualquer caminho de arquivo é normalizado (`normalize()`) e verificado contra a raiz permitida (`storageRoot`):
  ```java
  if (!target.startsWith(storageRoot)) {
      throw new SecurityException("Potential path traversal detected for artifact");
  }
  ```

### 2.3 Fail-Closed em Assinaturas ou Hashes Inválidos
- Se o hash SHA-256 do arquivo baixado divergir do manifesto por 1 bit: **bloqueio imediato**.
- Se a assinatura Minisign falhar: **bloqueio imediato**.
- O arquivo é deletado de `staging/` e nenhum binário ativo é substituído.

---

## 3. Segurança no Banco de Dados (PostgreSQL 16)

O modelo de menor privilégio aplicado ao desktop possui quatro identidades distintas:

1. kovian — bootstrap/migrator local. Mantém privilégios de administração para provisionar roles e executar migrations Flyway; não deve ser usado pela API como DataSource de runtime.
2. kovian_app — login da aplicação, NOSUPERUSER, NOBYPASSRLS, NOCREATEDB e NOCREATEROLE.
3. kovian_runtime — role NOLOGIN assumida transacionalmente pelo TenantTransactionExecutor, com RLS obrigatório.
4. kovian_release_manager — role NOLOGIN assumida apenas pelas operações administrativas de publicação, suspensão e retirada de releases.

O perfil desktop usa credenciais separadas:
- spring.datasource conecta como kovian_app com DATABASE_APP_PASSWORD.
- Flyway conecta como kovian com DATABASE_PASSWORD.
- As duas credenciais são armazenadas em arquivos DPAPI CurrentUser separados (database_app_password.dpapi e database_password.dpapi).
- Ausência da senha de runtime não provoca fallback para a senha administrativa.

A Migration V37 substitui as policies permissivas da V36:
- Escrita no catálogo de releases exige kovian_release_manager.
- Leitura pública é limitada a canais ativos e releases publicadas/aprovadas.
- Componentes e manifestos só são visíveis quando associados a releases publicadas/aprovadas.
- Políticas globais são legíveis, mas somente o release manager pode alterá-las.
- Instalações e eventos exigem tenant_id e contexto kovian.tenant_id para escrita pelo runtime.

Importante: a role kovian continua sendo uma identidade administrativa e não deve ser exposta à aplicação. O provisionamento local precisa executar o script de inicialização antes do backend para criar e configurar kovian_app.

## 4. Assinatura Ed25519 do Release Manager

O Release Manager não utiliza mais uma assinatura sintética derivada do hash.

- UpdateManifestSigner assina com Ed25519 usando a chave privada PKCS#8 PEM fornecida por KOVIAN_UPDATER_PRIVATE_KEY.
- A publicação falha fechada se a chave não estiver configurada.
- A assinatura de cada componente cobre o payload canônico KOVIAN-UPDATE-V1|versão|canal|sha256|url.
- KovianAutoUpdateService aceita chave pública X.509, raw Ed25519 ou envelope público Minisign e verifica a assinatura do payload canônico.
- A assinatura Minisign .sig exigida pelo plugin Tauri continua sendo gerada no pipeline nativo de build com TAURI_SIGNING_PRIVATE_KEY.

A chave privada deve existir somente no segredo do backend de release e no cofre de CI. Nunca deve ser provisionada no desktop do Studio RK.

## 5. Limites atuais da distribuição

A validação de artefatos locais agora exige arquivo regular dentro da raiz de armazenamento, tamanho exato e SHA-256 calculado sobre os bytes reais. Caminhos absolutos, traversal, symlinks externos e URLs remotas não verificadas são rejeitados.

O armazenamento remoto S3/R2/CDN ainda não possui um adapter de upload/validação integrado. Até essa integração existir, o modo local privado é o único caminho de publicação suportado pelo backend. A opção HYBRID não deve ser considerada homologada.
