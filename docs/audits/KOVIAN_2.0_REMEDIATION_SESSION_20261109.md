# KOVIAN 2.0 — Remediação Full-Stack Incremental

Data: 09/11/2026  
Branch: `feat/kovian-private-windows-desktop`  
HEAD preservado: `8bc9f4b8abc4`  
Escopo: correções de integridade, segurança de formulários públicos, Student 360° e governança do manifesto de release.

## Limites de execução

- Trabalho executado diretamente no repositório local por ferramentas de administração do host, sem Antigravity.
- Nenhum commit, push, merge, troca de branch, reset, clean ou checkout destrutivo.
- Nenhum arquivo anterior foi removido.
- Nenhuma migration foi executada.
- Nenhum banco persistente foi alterado.
- Nenhum deploy, envio real de WhatsApp ou sincronização MFIT foi realizado.
- Backups dos arquivos editados foram gravados em `.sentinel-backups` no repositório.
- O estado Git continua dirty e exige revisão antes de staging ou release.

## Alterações implementadas

### 1. Transições atômicas das recomendações da IA

Arquivo: `apps/api/src/main/java/com/kovian/api/trainer/TrainerRecommendationService.java`

- Aprovação, edição/aprovação e rejeição exigem exatamente uma linha atualizada.
- Aplicação agora usa transição condicional somente de `APPROVED` ou `EDITED_AND_APPROVED` para `APPLIED`.
- Requisições concorrentes que perderem a transição recebem erro de conflito de estado em vez de sobrescrever decisão posterior.

Testes: `TrainerRecommendationServiceTest.java`
- Cobertura de aplicação bem-sucedida.
- Cobertura de aplicação concorrente recusada.

### 2. Robustez de valores nulos no Student 360°

Arquivo: `apps/api/src/main/java/com/kovian/api/customer/Student360Service.java`

- Substituídos 11 mapeamentos `Map.of()` por `nullableMap()`, que preserva valores nulos de colunas opcionais.
- Validação de pares chave/valor e chaves não vazias.
- Mantidos os estados de seção existentes.

Testes: `Student360ServiceTest.java`
- Valores nulos preservados.
- Entradas malformadas rejeitadas.
- Teste de montagem ajustado para não confundir RowMappers de consultas de domínios diferentes.

### 3. Proteção dos formulários públicos de avaliação

Arquivo: `apps/api/src/main/java/com/kovian/api/trainer/PublicAssessmentController.java`

- Reutilizado o rate limiter durável já existente do portal.
- Limites por endereço remoto e por token, com identidades armazenadas como hash pelo serviço de rate limit.
- Limites de faixa para peso e circunferências.
- Enumerações estritas para disposição, frequência e percepção alimentar.
- Obrigatoriedade de descrição quando o aluno declara dor/desconforto.
- Normalização de enumerações com `Locale.ROOT`.
- Mantidos o consumo único de token, transação de persistência e cabeçalhos no-store.

Observação: o limite por IP usa `HttpServletRequest.getRemoteAddr()`; cabeçalhos de proxy não confiáveis não são aceitos. Antes de expor atrás de proxy compartilhado, validar a topologia de rede para evitar que todos os usuários compartilhem o mesmo bucket de IP.

### 4. Governança do schema no manifesto de release

Arquivo: `scripts/publish-local-release.ps1`

- O schema alvo do manifesto foi fixado em V41, escopo aprovado.
- Versões superiores a V41 são explicitamente ignoradas e registradas como warning.
- O publicador falha se V41 não estiver presente.
- V42 não pode ser inferida como schema alvo por detecção automática do maior arquivo.

Teste de contrato atualizado em `tests/kovian-update-center-e2e.test.mjs`.

## Validação executada

| Verificação | Resultado |
|---|---:|
| Node.js tests | 340 aprovados, 0 falhas, 0 ignorados |
| Maven | 306 testes, 0 falhas, 0 erros, 4 ignorados |
| Frontend production build | Aprovado |
| PowerShell AST parse do publicador | Aprovado |
| `git diff --check` | Aprovado |

O build frontend foi executado antes da última rodada de alterações exclusivamente backend/testes; nenhum código frontend foi alterado nesta remediação.

## Pendências e bloqueios

1. **Flyway no perfil Desktop:** `application.yml` mantém Flyway habilitado por padrão e `application-desktop.yml` não define um alvo de migration. Como V42 está no diretório, uma inicialização futura com o código atual pode tentar aplicá-la. Não alterei essa configuração nesta sessão porque a solução precisa controlar também V39–V41, backup validado e compatibilidade com o banco local V38, sem migrar silenciosamente dados persistentes.
2. **Migração local:** a documentação anterior informa banco local em V38. Não houve ensaio de migração com cópia real dos dados do Studio RK.
3. **Integração PostgreSQL:** a suíte Maven completa passou, mas testes que dependem de PostgreSQL real foram ignorados ou não executados nesta rodada. A execução isolada V1–V41 citada nos relatórios anteriores é evidência documental anterior, não uma nova execução desta sessão.
4. **Desktop/instalador:** não foi gerado ou instalado novo artefato como parte desta remediação.
5. **Rate limiting atrás de proxy:** requer validação de IP real e proxy confiável antes de publicação pública.
6. **Git:** preservar e revisar os arquivos modificados e não rastreados existentes antes de staging. Nenhum arquivo foi staged.

## Decisão

As quatro correções de código acima passaram pelas suítes automatizadas disponíveis. Isso não equivale a homologação de release. O KOVIAN permanece bloqueado para atualização de banco/instalação definitiva até que o fluxo de migrations Desktop seja controlado e ensaiado com backup restaurável.

---

## Adendo de continuidade — 10/11/2026

### Segurança de migrations Desktop

- application-desktop.yml mantém Flyway desabilitado durante a inicialização normal do aplicativo.
- Criado perfil isolado desktop-migrate, com alvo explícito V41 e execução one-shot que encerra o contexto Spring após a migração.
- Criado DesktopMigrationShutdownRunner para evitar deixar uma API de migração ativa.
- Criado scripts/migrate-kovian-desktop.ps1 com modos distintos para banco vazio e upgrade existente, autorização operacional explícita, bloqueio de versões acima de V41, verificação de sequência/checksum, bloqueio de migrations destrutivas, proteção contra API/Desktop em execução e evidências de pré/pós-execução.
- Upgrade existente exige backup e manifesto com restore isolado validado. O backup é revalidado por SHA-256 antes da execução.
- Criados/ajustados scripts de preflight somente leitura, backup PostgreSQL e verificação de restauração. O verificador grava verifiedRestore=true apenas após restauração real em ambiente descartável.
- Documentação operacional e DR atualizadas.
- O banco local persistente kovian-local-persistent-postgres-1 foi consultado somente por preflight: schema V38, 77 relações públicas, 76 tabelas, zero migrations com falha, todas as tabelas com RLS e FORCE RLS. Nenhuma migration foi executada e nenhum dado foi alterado.

### Correção de empacotamento

- A verificação real dos instaladores 1.0.3 detectou que MSI/NSIS continham um JAR diferente do artefato backend validado.
- Causa identificada: configuração Tauri incluía simultaneamente o JAR de apps/api/target e a cópia de artifacts/private-install, ambos com o mesmo nome de destino.
- scripts/configure-tauri-build.mjs foi ajustado para empacotar somente o artefato autoritativo artifacts/private-install/kovian-api-0.1.0-SNAPSHOT.jar.
- Testes de contrato passaram a garantir que exista exatamente um JAR backend na lista de recursos.
- Perfil PRIVATE_FIRST_INSTALL foi regenerado. O atualizador remoto continua desabilitado nesse perfil.
- Rebuild completo do instalador 1.0.3 iniciado sem -SkipBackendVerify, após backup dos instaladores anteriores. A nova verificação MSI/NSIS ainda precisa confirmar hash idêntico ao JAR de origem e concluir o E2E.

### Validação desta continuidade

| Verificação | Resultado |
|---|---:|
| Maven clean verify | 307 testes, 0 falhas, 0 erros, 4 ignorados |
| Node npm run check | 408 testes, 0 falhas |
| PowerShell AST — scripts operacionais | Aprovado |
| Contratos focados após correção de recursos Tauri | 56 testes, 0 falhas |
| Preflight PostgreSQL local | V38, somente leitura, sem migrations aplicadas |
| git diff --check | Aprovado |
| Rust cargo test --locked local | Bloqueado: link.exe do Visual Studio C++ Build Tools ausente; workflow CI Windows já executa cargo test --release --locked |

### Estado e limites

- Branch observada: feat/kovian-private-windows-desktop.
- HEAD observado nesta continuidade: 20296a22a1df299a83ca9ae5603d1af7dd9bc4a8. Não houve checkout, commit, staging, reset ou limpeza.
- Working tree permanece previamente/atualmente extensa e dirty; última contagem observada: 77 arquivos modificados e 200 não rastreados, zero staged.
- Nenhuma instalação definitiva, migração do banco real, deploy, envio WhatsApp, sync MFIT, provisionamento pago ou publicação foi realizada.
- MSI/NSIS 1.0.3 estão sem assinatura Authenticode. A assinatura de release e a homologação de instalação/upgrade/restore permanecem pendentes.