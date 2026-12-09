# KOVIAN 2.0 — Auditoria Técnica Completa
**Data:** 08/11/2026  
**Ambiente:** Windows 11 — RUAN-NOTE  
**Repositório:** `D:\GitHub\kovian`  
**Branch:** `feat/kovian-private-windows-desktop`  
**HEAD:** `8bc9f4b8abc4bc363f5ab748555a6cf3448dd009`  
**Escopo:** arquitetura, código, testes, banco, segurança, integrações, desktop Windows, atualização, backup/restore e prontidão de instalação.

## 1. Parecer executivo

**Status: NÃO APROVADO PARA INSTALAÇÃO DEFINITIVA / DISTRIBUIÇÃO.**

A base de desenvolvimento apresenta boa cobertura automatizada e os testes executados nesta auditoria passaram. Entretanto, foram confirmados bloqueios de segurança e operação que impedem declarar o produto pronto para o Studio RK:

1. Credencial padrão fixa do PostgreSQL versionada no código de configuração.
2. O shell Tauri inicia o backend Java, mas não inicializa nem gerencia o PostgreSQL.
3. O usuário de runtime PostgreSQL `kovian` é superusuário e possui `BYPASSRLS`; portanto, as políticas RLS não constituem uma barreira efetiva para as conexões atuais da aplicação.
4. O build local Windows não dispõe de MSVC/Windows SDK/linker, e não foi gerado MSI/NSIS nesta auditoria.
5. A homologação em instalação limpa, reboot, atualização e recuperação ainda não foi concluída.

Nenhum código de produto foi alterado durante esta auditoria. Foi criado somente este relatório. Não houve reset, clean, commit, push, descarte de alterações ou alteração de dados.

## 2. Integridade e estado do repositório

| Verificação | Resultado |
|---|---|
| Branch / HEAD | Confirmados conforme cabeçalho |
| Arquivos rastreados modificados | 54 |
| Arquivos não rastreados | 85 |
| Arquivos staged | 0 |
| Arquivos rastreados | 464 |
| `git diff --check` | Exit 0; avisos apenas de normalização LF/CRLF |
| Exclusões observadas | Nenhuma na listagem de status |

O working tree contém trabalho significativo e deve ser tratado como estado de desenvolvimento não consolidado. Há diretório `tmp/` não rastreado com artefatos e chave privada de assinatura de teste. Não incluir esse conteúdo em commits, releases ou instaladores.

## 3. Testes e validações executados

| Área | Evidência | Resultado |
|---|---|---|
| Frontend | `npm run check` | **286/286**, 0 falhas, 0 ignorados; build TypeScript/Vite aprovado |
| Backend | `scripts/run-postgres-integration.ps1` | **274/274**, 0 falhas, 0 erros, 0 ignorados; Maven BUILD SUCCESS |
| Banco de integração | PostgreSQL 16 descartável | Migrações e testes de integração executados |
| Contratos da plataforma | `node scripts/validate-platform-contracts.mjs` | `ok: true`, 2 produtos canônicos, 5 contratos, 33 módulos |
| Backup/restore | Auditoria de continuidade anterior e execução do safety hook | Backup real e restauração isolada foram validados anteriormente; artefatos preservados |

A suíte backend terminou com sucesso em job assíncrono, sem tocar no JAR local. Os testes automatizados aprovados não equivalem a homologação operacional de uma instalação Windows.

## 4. Banco de dados e persistência

Estado observado no host:

- PostgreSQL 16.15, imagem `postgres:16-alpine`.
- Contêiner persistente `kovian-local-persistent-postgres-1`, estado healthy.
- Porta publicada somente em `127.0.0.1:5434`.
- Volume Docker nomeado persistente.
- Flyway mais recente: V32, sucesso; nenhuma migration com `success=false`.
- 69 tabelas públicas; 68 com RLS habilitado.

### 4.1 Achado crítico — privilégio excessivo do usuário de runtime

Consulta efetiva no banco confirmou:

- Role `kovian`: `rolsuper=true`.
- `rolbypassrls=true`.
- Tabelas com RLS habilitado: 68.
- Tabelas com FORCE ROW LEVEL SECURITY: 0.

O Compose define `POSTGRES_USER=kovian`, e o perfil desktop conecta como `kovian`. Logo, a aplicação usa uma role superusuária que ignora as políticas RLS.

A migration V25 documenta deliberadamente esse estado transitório: o backend owner ainda bypassa RLS e a troca para uma role não proprietária deve aguardar a cobertura das tabelas filhas e dos fluxos de identidade/bootstrap. A V27 cria políticas baseadas em `kovian.tenant_id`; existe `TenantTransactionExecutor` que define esse contexto transacional e um aspecto para controllers `@TenantScoped`.

**Conclusão:** existe isolamento na camada de aplicação e contexto tenant preparado, mas RLS não é atualmente uma barreira efetiva no banco para o runtime. A documentação `docs/SECURITY.md` afirma que FORCE RLS está ativo, o que contradiz o estado real. Corrigir a documentação e planejar role de runtime de privilégio mínimo, com testes de regressão abrangentes antes de ativar essa role.

## 5. Segurança — achados priorizados

### SEC-01 — P1: senha padrão fixa do PostgreSQL

O arquivo `apps/api/src/main/resources/application-desktop.yml` contém fallback fixo para a senha do banco. O arquivo `desktop/docker-compose.desktop-postgres.yml` repete o mesmo valor como default.

Impacto: todas as instalações que utilizarem os defaults compartilham a mesma credencial. Como o usuário configurado é superusuário PostgreSQL, a exposição permite acesso privilegiado ao banco por processos locais que conheçam a configuração.

Correção exigida:
- remover defaults de senha do repositório;
- falhar na inicialização quando a credencial não estiver provisionada;
- gerar segredo exclusivo por instalação;
- proteger e recuperar a credencial via DPAPI/vault;
- fornecer a credencial ao Compose e ao backend sem persistir texto puro em arquivos, logs ou argumentos;
- migrar a instalação atual com backup e teste de restore.

### SEC-02 — P1: runtime PostgreSQL superusuário / RLS bypass

Evidência efetiva: `kovian` é superusuário e `BYPASSRLS`; 0 tabelas estão com FORCE RLS. As políticas atuais não protegem contra uma consulta executada pela conexão da aplicação.

Correção exigida:
- separar role proprietária/migradora e role de runtime;
- conceder ao runtime apenas os privilégios necessários;
- validar `SET LOCAL`/contexto transacional em todos os caminhos tenant-scoped;
- cobrir fluxos públicos, portal, identidade, bootstrap, jobs e integrações;
- ativar FORCE RLS somente depois de testes completos de compatibilidade e recuperação;
- alinhar `docs/SECURITY.md` à realidade.

### SEC-03 — P2: anti-replay e Origin não são obrigatórios no backend

O frontend desktop constrói timestamp e nonce nos headers. Porém, `DesktopLocalAuthService` aceita requisição sem ambos os headers e também não rejeita a ausência do header Origin. Isso diverge da documentação que descreve timestamp, nonce e origem como controles obrigatórios.

Correção: tornar os headers obrigatórios para o fluxo desktop, validar origem exata e testar ausência, replay, expiração, nonce duplicado e cache cheio. Preservar os fluxos de health/public explicitamente permitidos.

### SEC-04 — P2: chave privada de teste em diretório não rastreado

Existe `tmp/test-key.key` (348 bytes), junto a artefatos de teste de assinatura. Não há evidência de que seja chave de produção; ainda assim, é uma chave privada de teste dentro do diretório do projeto e `tmp/` não está coberto pelo `.gitignore`.

Correção: manter a chave fora do repositório, excluir `tmp/` do versionamento e dos artefatos de release, sem apagar o material existente antes de confirmar se algum teste depende dele. Nunca reutilizar essa chave em release.

### SEC-05 — P2: validação de contêiner insuficiente no bootstrap

`scripts/start-desktop-postgres.ps1` valida bind loopback e prefixo de imagem postgres, mas `pg_isready` não comprova autenticação com a credencial esperada, identidade do banco, role efetiva, versão exata do servidor ou volume persistente esperado.

Correção: validar versão major 16, autenticação real, database, role, privilégios, bind e volume antes de reutilizar um contêiner preexistente. Recusar conflito de identidade e nunca adotar silenciosamente banco desconhecido na porta 5434.

## 6. Desktop Windows e instalação

### 6.1 Inicialização do PostgreSQL ausente no shell

O `src-tauri/src/main.rs` localiza o JAR e o Java e inicia o backend Spring Boot. A inspeção não encontrou chamada ao Docker, Compose ou `start-desktop-postgres.ps1`.

O PostgreSQL depende de um contêiner iniciado externamente. O workflow empacota JAR e runtime Java, mas não instala Docker Desktop nem inclui um servidor PostgreSQL gerenciado.

**Impacto:** em uma máquina limpa sem Docker e sem banco já iniciado, o backend não tem dependência de dados disponível. O pacote atual não é autossuficiente.

Decisão arquitetural necessária:
- instalar/gerenciar PostgreSQL como serviço Windows nativo; ou
- declarar Docker Desktop como pré-requisito obrigatório, validar instalação/daemon e iniciar o Compose automaticamente; ou
- adotar outra distribuição suportada e testada do PostgreSQL.

A decisão precisa ser refletida no instalador, onboarding, atualização, backup e recuperação.

### 6.2 Toolchain de build

- Node 24.21.0 e npm 11.19.0 disponíveis.
- Java Temurin 21.0.12.1 disponível.
- Docker disponível.
- Executáveis Rust existem em `C:\Users\Ruan\.cargo\bin`, mas não são encontrados pelo PATH atual.
- `cargo`, `rustc`, `rustup`, `cl.exe`, `link.exe`, `msbuild`, Visual Studio Installer/Build Tools, WiX/NSIS e SignTool não foram encontrados pelos comandos de ambiente.
- Não foi possível gerar MSI/NSIS nesta auditoria.

A CI usa Windows runner e instala toolchain Rust, mas o build da CI precisa ser executado e os artefatos precisam ser instalados e testados no host/VM alvo.

### 6.3 Atualizador

- Perfil `PRIVATE_FIRST_INSTALL` desabilita updater de forma explícita e segura.
- Perfil `AUTO_UPDATE` gera configuração própria e exige chave pública válida e endpoint HTTPS.
- No estado base, endpoints e chave pública estão vazios; isso é esperado para first install, não para uma release de atualização.
- A geração de artefatos e a assinatura de release ainda precisam de validação em pipeline real com segredos provisionados.
- O script PowerShell `verify-update-db-safety.ps1` mantém default `RequiredSchemaVersion=30`, enquanto o schema atual e o serviço Java estão em V32. Revisar e alinhar o mínimo exigido por release, evitando que o default permita combinação incompatível de binário e banco.

## 7. Arquitetura e cobertura funcional

Pontos positivos confirmados:
- Frontend React/TypeScript com build de produção e testes aprovados.
- Backend Spring Boot/Java 21 com suíte PostgreSQL aprovada.
- 32 migrations Flyway no repositório.
- 33 módulos registrados e validação de contratos aprovada.
- Controllers de domínio usam validação de membership e a anotação `@TenantScoped` em grande parte dos endpoints tenant-scoped.
- Shell Tauri gerencia processo filho Java, sessão efêmera, outbox durável e histórico de update.
- Vault utiliza AES-GCM e DPAPI CurrentUser no Windows, com falha fechada quando DPAPI não consegue proteger/desproteger a chave mestra.
- Backup PostgreSQL e validação de restore isolado já foram executados.

Limitações e dependências:
- O banco persistente atual não tem contratos membership nem inscrições em sessões de grupo; cenários de presença mensal foram validados por testes, não por dados reais desses casos.
- Integração MFIT real depende de credenciais/API oficiais; adaptador permanece em modo controlado/mock quando não configurado.
- IA em nuvem depende de credenciais de provedor.
- Mensageria/WhatsApp depende de provedor e credenciais externas.
- Assinatura de release requer chave de assinatura oficial provisionada e protegida.

## 8. Plano de correção recomendado

### P0 — antes de qualquer instalação em dados reais
1. Eliminar senha padrão fixa e provisionar credencial individual por instalação.
2. Definir e implementar o ciclo de vida do PostgreSQL no Windows (pré-requisito ou serviço gerenciado).
3. Validar o bootstrap do banco com identidade/autenticação/versão/volume, recusando bancos desconhecidos.
4. Resolver o modelo de privilégios PostgreSQL e fechar a divergência entre documentação e RLS efetivo.
5. Gerar instalador assinado ou pacote interno controlado e testar em VM limpa.

### P1 — antes de considerar release operacional
1. Tornar Origin, timestamp e nonce obrigatórios no fluxo desktop.
2. Alinhar versão mínima de schema nos scripts de segurança e manifests de release.
3. Testar instalação, primeiro start, reboot, atualização, rollback e desinstalação.
4. Validar backup e restore com banco contendo dados reais anonimizados/de teste representativos.
5. Confirmar isolamento tenant com role runtime não-superusuária.

### P2 — hardening e qualidade
1. Remover `tmp/` dos artefatos e versionamento; manter chave de teste isolada.
2. Fixar versões de toolchain e ações CI para builds reproduzíveis.
3. Acrescentar timeout e tratamento de processo para invocações PowerShell do DPAPI.
4. Executar análise de dependências/CVEs e revisão OWASP completa antes de release pública.
5. Atualizar documentação de instalação, operação, suporte e recuperação.

## 9. Critérios de aceite para instalação no Studio RK

- [ ] Senha PostgreSQL exclusiva, sem fallback versionado.
- [ ] Role runtime não-superusuária e RLS efetivamente validada.
- [ ] Banco inicializado automaticamente ou pré-requisito formalmente instalado e verificado.
- [ ] MSI/NSIS gerado e hash SHA-256 registrado.
- [ ] Instalação limpa aprovada em Windows sem ambiente de desenvolvimento.
- [ ] Primeiro start e health check aprovados.
- [ ] Persistência confirmada após reboot.
- [ ] Login, alunos, agenda, sessões, contratos, financeiro e Treinador Ruan validados.
- [ ] Backup automático, restore isolado e recuperação aprovados.
- [ ] Atualização assinada, anti-downgrade e rollback aprovados.
- [ ] Logs sem segredos e permissões de arquivos validadas.
- [ ] Documentação e matriz de release atualizadas.

## 10. Conclusão

O KOVIAN 2.0 está em estágio avançado de implementação e as suítes automatizadas executadas passaram. Porém, **não está pronto para instalação definitiva**. Os bloqueios não são quantidade de funcionalidades ou testes: são credencial compartilhada, privilégio excessivo no banco, ausência de gerenciamento do PostgreSQL pelo aplicativo e falta de instalador Windows homologado.

A próxima etapa deve ser uma rodada corretiva concentrada nos itens P0, sem reescrever módulos já funcionais e sem descartar qualquer alteração local. Após as correções, repetir as suítes, gerar o instalador e executar homologação em ambiente limpo antes de migrar dados reais do Studio RK.
