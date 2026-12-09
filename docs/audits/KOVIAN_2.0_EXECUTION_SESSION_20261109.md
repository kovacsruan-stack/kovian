# KOVIAN 2.0 — Execução Full e Preservação (09/11/2026)

## Resultado desta sessão

- Escopo autorizado: full.
- Proteção: backup integral + checkpoint Git.
- Repositório: `D:\GitHub\kovian`.
- Branch de trabalho: `feat/kovian-private-windows-desktop`.
- HEAD de referência: `8bc9f4b8abc4bc363f5ab748555a6cf3448dd009`.
- HEAD atual após os checkpoints: `d19c703` (4 commits locais; nenhum push).
- Estado inicial: 73 arquivos rastreados modificados, 185 itens não rastreados, 0 staged.
- Nenhum reset, clean, stash, checkout, merge, push, deploy, reinstalação ou alteração no PostgreSQL persistente foi executado.

## Preservação comprovada

Backup integral concluído em:

`D:\GitHub\kovian-preservation\kovian-20261109-143825`

- 18.370 arquivos copiados.
- 7.569 GB copiados.
- Manifesto: `D:\GitHub\kovian-preservation\manifest-20261109-143825.txt` (18.370 entradas).
- Log: `D:\GitHub\kovian-preservation\backup-20261109-143825.log`.
- Bundle Git: `D:\GitHub\kovian-preservation\kovian-history-20261109-143825.bundle`.
- `git bundle verify`: aprovado; histórico completo e HEAD conferido.
- Checkpoint de referência criado: `preservation/base-before-full-remediation-20261109`.
- Backups individuais das edições em `D:\GitHub\kovian-preservation\edit-backups`.
- Backup incremental final: `D:\GitHub\kovian-preservation\post-session-final-20261109-151130` (4 arquivos de projeto + 4 artefatos Windows, manifesto SHA-256 e Git bundle verificado).
- EXE, MSI e NSIS preservados em `D:\GitHub\kovian-preservation\post-session-final-20261109-151130\windows-build`, com `SHA256SUMS.txt`.

O backup inclui o estado local completo, inclusive alterações não rastreadas e arquivos ignorados. Nenhum conteúdo de segredo foi exibido ou copiado para este relatório.

## Alterações implementadas

### Migração V42 — governança nutricional

Arquivo: `apps/api/src/main/resources/db/migration/V42__nutrition_module_governance_and_versions.sql`.

- Adicionada proteção de imutabilidade dos snapshots de versões nutricionais.
- Trigger bloqueia UPDATE e DELETE direto.
- Exclusões em cascata originadas pela remoção do registro pai continuam permitidas para respeitar os fluxos de retenção/remoção de tenant e cliente.
- Mantidos os três novos conjuntos de dados com ENABLE + FORCE ROW LEVEL SECURITY e política por tenant.
- O login `kovian_app` foi configurado como NOINHERIT e sua associação com `kovian_runtime` passou a usar INHERIT FALSE, mantendo a capacidade de `SET LOCAL ROLE kovian_runtime` sem herdar automaticamente as permissões do runtime. O teste PostgreSQL confirmou que o login não possui UPDATE/DELETE na tabela de versões, que a associação de role continua ativa e que o trigger protege também as operações executadas sob o runtime.

### Testes de contrato e integração

Arquivos:
- `tests/fortnightly-nutrition-contract.test.mjs`.
- `apps/api/src/test/java/com/kovian/api/tenant/TenantRlsPostgresIntegrationTest.java` (novo teste condicional V42).

- Incluídas verificações para o trigger UPDATE/DELETE, função de proteção, guarda de cascata, grants e associação de roles.
- O teste PostgreSQL confirma que `kovian_app` não herda UPDATE/DELETE da tabela de versões, mantém a associação necessária para `SET LOCAL ROLE kovian_runtime` e encontra o trigger de imutabilidade.
- Em PostgreSQL real, UPDATE e DELETE diretos de snapshots são rejeitados sob `kovian_runtime`; a exclusão do plano-pai continua funcionando via FK cascade e remove o snapshot relacionado.
- O teste é ignorado por assumption quando V42 não está no schema, mantendo compatibilidade com a suíte de release V1–V41.

## Validação executada

| Verificação | Resultado |
|---|---:|
| Frontend TypeScript + Vite | Aprovado |
| Suíte Node completa | 356/356 aprovados |
| Contratos nutricionais direcionados | 4/4 aprovados |
| Maven API | 307 testes, 0 falhas, 0 erros, 4 skips |
| PostgreSQL 16 descartável — escopo V1–V41 | 348 testes, 0 falhas, 0 erros, 1 skip |
| PostgreSQL 16 descartável — V1–V42 | 349 testes, 0 falhas, 0 erros, 1 skip |
| Migrações Flyway V1–V42 | Aplicadas e validadas no banco descartável |
| FORCE RLS das três tabelas V42 | Aprovado |
| Trigger UPDATE/DELETE V42 e guarda de cascata | Aprovados |
| Rust/Tauri unit tests | 4/4 aprovados |
| Rust formatting | Aprovado |
| Tauri Windows release build | Aprovado; build nativo no-bundle e build com bundle |
| Desktop EXE 1.0.3 | Gerado; 13.386.752 bytes; SHA-256 `629AC0206C85ED67B6F6C0C7195D62BB716B1F3A8BBE723634CFFA7BB8BFCE27` |
| MSI 1.0.3 | Gerado; 100.164.546 bytes; SHA-256 `20E394E80402123320E56B2708675C84A0FCA90372AFD939DDAC9603C31EE6A6` |
| NSIS 1.0.3 | Gerado; 94.591.678 bytes; SHA-256 `EDABEFD8F3E70CD7666F6666068F42AF01378238130E931A48EB615E64135A7E` |
| MSI administrative extraction | Aprovado; EXE desktop, API JAR e Java runtime encontrados no payload extraído |
| Platform contracts | 33 módulos registrados; aprovado |
| npm audit de dependências de produção | 0 vulnerabilidades |
| git diff --check | Aprovado |

A integração V1–V42 foi executada em cópia temporária do projeto e PostgreSQL descartável. O banco persistente do Studio RK e o JAR instalado não foram tocados.

## Limitações e riscos ainda abertos

1. V42 continua fora do escopo oficial de migração de release (V1–V41) até concluir a revisão independente e aprovar a janela de atualização. A validação descartável não autoriza aplicar a migração no banco persistente.
2. O schema V42 está testado, mas o ciclo completo de escrita/leitura das versões nutricionais, perfis e histórico de análises ainda precisa ser conectado aos endpoints e à interface antes de declarar o módulo concluído.
3. Os três artefatos 1.0.3 gerados (EXE, MSI e NSIS) retornaram `Authenticode=NotSigned`. Assinaturas Minisign de atualização são uma proteção distinta e não substituem a assinatura Windows confiável; é necessário certificado Code Signing confiável antes de distribuir o instalador.
4. Os bundles NSIS/MSI 1.0.3 foram gerados em diretório temporário isolado, e o MSI passou por administrative extraction com os três componentes principais encontrados. Nenhum instalador foi executado para instalar/atualizar o KOVIAN atual. Instalação limpa em VM, upgrade N→N+1, rollback e recuperação continuam pendentes. A compilação emitiu avisos LNK4099 por PDBs ausentes do CRT do toolchain privado, mas concluiu com sucesso. Os testes Rust passaram usando a toolchain privada do KOVIAN; o primeiro teste sem essa configuração falhou pela ausência de `link.exe`, não por falha do código.
5. MFIT, WhatsApp Evolution e provedores de IA ainda dependem de configuração e validação operacional real; contratos e testes não comprovam credenciais ou conexão de produção.
6. A homologação final no Studio RK ainda precisa validar todos os fluxos com dados de teste controlados.

## Progresso estimado

**82% de maturidade técnica global**, estimativa ponderada por áreas e evidências (não por quantidade de arquivos).

- Frontend e experiência: 92%.
- API e regras de negócio: 92%.
- Banco e segurança: 90%.
- IA e integrações: 70%.
- Desktop Windows e instaladores: 82% (build nativo, MSI/NSIS e extração validados; instalação real ainda pendente).
- Operação, release e homologação: 60% (empacotamento validado; assinatura, instalação/upgrade e aceite final pendentes).

O percentual restante concentra-se principalmente em integração funcional completa da V42, conexões reais de provedores, assinatura Authenticode, ciclo de atualização Windows e aceite operacional do Studio RK.

## Próxima sequência recomendada

1. Concluir endpoints/UI para perfil nutricional, versionamento e histórico de análises sem ativar V42 no banco persistente.
2. Fechar a revisão de segurança e atualizar formalmente o escopo de migração quando aprovado.
3. Obter certificado Code Signing confiável, assinar os três artefatos 1.0.3 e validar instalação limpa, upgrade e rollback em VM isolada.
4. Homologar MFIT, WhatsApp e IA com credenciais de ambiente de teste.
5. Executar checklist de aceite do Studio RK e só então declarar 100%.

---

Registro criado em 09/11/2026. As alterações originais do usuário permanecem preservadas no working tree.


## Continuidade de produto e hardening nutricional — 09/11/2026 18:00 BRT

### Fronteira de propriedade e integração externa
- MFIT permanece uma plataforma de terceiros, independente do KOVIAN. O KOVIAN não controla nem modifica código, banco, infraestrutura ou regras internas do MFIT.
- Treinador Ruan IA continua como módulo nativo do KOVIAN. A integração MFIT é somente um adaptador externo desacoplado, acessível por MCP/API oficial e autorização independente.
- Nenhuma sessão MCP do ChatGPT foi reutilizada pelo backend; nenhuma chamada ou escrita externa no MFIT foi executada nesta etapa.
- A indisponibilidade do MFIT não deve impedir o uso dos módulos nativos do KOVIAN.

### Correção de segurança funcional no módulo Nutrição
- Removidos valores antropométricos presumidos da calculadora: peso, altura, idade, sexo biológico, nível de atividade e objetivo precisam ser informados explicitamente.
- O cálculo fica vinculado a um aluno selecionado; o plano só pode ser criado para o mesmo aluno usado na calculadora.
- Qualquer alteração dos dados de cálculo invalida a estimativa anterior, impedindo reutilização de resultados desatualizados.
- Removidos os fallbacks artificiais de peso de 70 kg, altura de 170 cm, idade de 28 anos e peso de 75 kg.
- BMR, TDEE, meta calórica ajustada ao objetivo, macronutrientes e hidratação usam a resposta da calculadora; alterações manuais de calorias/proteína/gordura recalculam carboidratos quando não informados, com bloqueio quando proteína + gordura já excedem a meta energética. O objetivo gravado acompanha a opção escolhida.
- Adicionada validação de limites para peso alvo, calorias, proteínas, carboidratos, gorduras e hidratação antes do envio.
- Adicionado teste de regressão de contrato para origem dos dados e vínculo do aluno.
- Corrigida a interpretação do objetivo FAT_LOSS no backend: agora aplica o ajuste energético de déficit previsto, coberto por teste unitário junto com manutenção.

### Validação executada
| Verificação | Resultado |
|---|---:|
| npm run build | Aprovado |
| npm test | 386/386 aprovados |
| Maven (apps/api/mvnw.cmd -q test) | 308 testes, 0 falhas, 0 erros, 4 ignorados |
| Contratos da plataforma | 5/5 contratos; 33 módulos |
| git diff --check | Aprovado; apenas avisos existentes de conversão LF/CRLF |
| API local /api/health | HTTP 200, status ok |
| Preflight PostgreSQL persistente | V38; 0 migrations com falha; 76 tabelas; 0 sem RLS; 0 sem FORCE RLS |

### Limites preservados
- Nenhuma migration foi executada. V42 continua fora do limite operacional aprovado V1–V41; banco persistente permanece em V38.
- Nenhum dado persistente foi alterado, nenhum instalador foi executado e o KOVIAN Desktop não foi reinstalado.
- O backend atualmente em execução não foi reiniciado; o HTTP 200 confirma a saúde do processo atual, não o carregamento das alterações locais desta etapa.
- Nenhum commit, push, merge, checkout, reset, clean ou stash foi executado.
- Estado Git ao final: branch feat/kovian-private-windows-desktop, HEAD 20296a22a1df299a83ca9ae5603d1af7dd9bc4a8, 75 arquivos rastreados modificados e 190 itens não rastreados. Todas as alterações preexistentes foram preservadas.

### Progresso
- A estimativa global anterior de 82% não foi recalculada nesta etapa.
- O fluxo de integração MFIT permanece em 48%, sem incluir o trabalho nativo do KOVIAN; a conexão real depende de autorização independente do provedor.
- A correção nutricional reduz risco de dados presumidos, mas não substitui homologação clínica, validação por nutricionista habilitado nem ativação de V42 no banco de produção.
