# KOVIAN — Plano de centralização do ecossistema

**Repositório canônico:** https://github.com/kovacsruan-stack/kovian  
**Branch:** main  
**Estado da centralização de arquivos:** concluída em 2026-12-09  
**Estado da integração funcional:** em andamento; não declarada como concluída.

## Objetivo

Manter o ecossistema KOVIAN em um único repositório GitHub, com uma aplicação canônica e limites explícitos entre domínios. Os projetos recebidos foram centralizados como snapshots de referência, preservando a aplicação atual e evitando sobrescrever código existente.

## Projetos importados

| Projeto de origem | Diretório central | Papel arquitetural |
|---|---|---|
| KOVIAN Fitness | migration/reference-projects/kovian-fitness/ | Referência de funcionalidades fitness, operação e gestão de alunos. Não deve ser fundido ao core genérico sem análise de domínio. |
| KOVIAN Finance | migration/reference-projects/kovian-finance/ | Referência do domínio financeiro. O ledger empresarial deve manter uma fonte de verdade única e contratos explícitos. |
| KOVI AI | migration/reference-projects/kovi-ai/ | Camada de inteligência, agentes e orquestração governada; deve permanecer integrada ao ecossistema, não gerar uma segunda shell de produto. |
| KOVIAN Google Studio | migration/reference-projects/kovian-google-studio/ | Referência de arquitetura, protótipos e implementação produzida no Google AI Studio; não é fonte de verdade automática. |

O inventário oficial, a origem dos ZIPs, os caminhos e as exclusões estão documentados em:
- migration/SOURCE_SNAPSHOT_MANIFEST.json
- migration/IMPORT_AUDIT_2026-12-09.md
- migration/reference-projects/README.md

## Estrutura no monorepo

- apps/: aplicação e serviços canônicos já existentes. Não foram substituídos pelos snapshots.
- packages/ e contracts/: contratos e código reutilizável aprovado.
- products/ e registry/: manifests, capacidades e definições de produto/ecossistema.
- migration/reference-projects/: snapshots de referência dos quatro projetos importados.
- docs/, governance/, scripts/ e .github/: documentação, políticas, automação e governança.

## O que foi feito em 2026-12-09

- [x] Importados quatro projetos a partir dos ZIPs já existentes na raiz do repositório.
- [x] Publicados 2.880 arquivos, totalizando 37.183.880 bytes nos quatro snapshots.
- [x] Preservadas as estruturas originais dos projetos dentro de diretórios próprios.
- [x] Mantidos os ZIPs originais na raiz do repositório, sem exclusão.
- [x] Incluídos 12 arquivos de exemplo de configuração de ambiente.
- [x] Excluídos arquivos de ambiente local, perfis de produção/local, chaves privadas, certificados, bancos locais, dumps e backups.
- [x] Excluídos 20 arquivos temporários de QA/typecheck em KOVI AI e 47 bundles hashed acumulados na pasta app/app.
- [x] Criados manifesto e relatório de auditoria.
- [x] Executado o workflow de centralização com sucesso.
- [x] Executado o workflow Gitleaks no commit da centralização com conclusão success.

### Evidências de execução

- Workflow: https://github.com/kovacsruan-stack/kovian/actions/runs/48341402386
- Gitleaks: https://github.com/kovacsruan-stack/kovian/actions/runs/48341402380
- Diretórios: https://github.com/kovacsruan-stack/kovian/tree/main/migration/reference-projects

## Limites importantes desta importação

A operação utilizou os ZIPs e produziu snapshots de working tree. Arquivos ZIP não contêm o diretório .git; portanto, os históricos de commit, branches e tags dos repositórios de origem não foram importados. Os repositórios originais e as pastas locais extraídas foram preservados.

A centralização de arquivos não comprova integração funcional, build, testes, deploy, migração de bancos ou prontidão para produção. Cada domínio exige auditoria e validação independente antes da promoção de código para apps/, packages/ ou contracts/.

## Segurança e exposição de credenciais

Os ZIPs públicos de KOVIAN Fitness e KOVIAN Finance contêm perfis application-prod com campos de conexão estáticos não vazios. Os perfis foram excluídos dos snapshots, mas os ZIPs permanecem na raiz do repositório público e no histórico Git.

**Trate as credenciais de banco associadas a esses perfis como potencialmente expostas e rotacione-as nos respectivos provedores.** A remoção dos arquivos na nova estrutura não invalida credenciais nem limpa objetos já publicados no histórico. Não foram exibidos valores no relatório.

A auditoria Gitleaks da execução acima terminou com sucesso, mas isso não substitui a rotação preventiva, a análise completa do histórico dos ZIPs nem a revisão de Actions artifacts/logs.

## Regras arquiteturais para evolução

1. A aplicação KOVIAN atual continua sendo a plataforma canônica.
2. Não copiar snapshots completos sobre apps/api, apps/web, packages, contracts ou products.
3. Promover código somente após mapear bounded context, ownership, autenticação, isolamento multi-tenant, migrations e dependências.
4. Finance mantém a autoridade do ledger, transações, recebíveis, pagamentos, estornos e conciliação.
5. Fitness mantém regras específicas do domínio fitness; funcionalidades de treino e avaliação não devem vazar para o core genérico.
6. KOVI AI deve usar ferramentas allowlisted, tenant context, autorização, audit trail e confirmação para ações consequenciais; não pode receber acesso irrestrito ao banco.
7. Google Studio deve ser tratado como referência; comparar rotas, tipos, contratos, manifests e testes antes de promover implementação.
8. Compartilhar código em packages somente quando houver contrato estável e consumidores reais.
9. Manter builds, testes, configurações e deploys independentes por domínio até existir decisão arquitetural validada.
10. Nenhum arquivo de credencial, dado real de cliente, dump de produção ou artefato local deve entrar no monorepo.

## Próximas etapas

- [ ] Rotacionar as credenciais de banco potencialmente expostas nos ZIPs públicos de Fitness e Finance.
- [ ] Decidir, após rotação e revisão, o tratamento dos ZIPs públicos e do histórico; não reescrever histórico sem backup e autorização específica.
- [ ] Auditar o histórico Git completo das fontes antes de importar commits, branches ou tags.
- [ ] Mapear comandos de build/teste, deploys, migrations, bancos e dependências externas por snapshot.
- [ ] Comparar variantes e duplicatas, escolhendo implementações canônicas com evidências.
- [ ] Integrar capacidades selecionadas em PRs pequenos, sem cópia cega.
- [ ] Criar CI por caminhos afetados, CODEOWNERS e regras de proteção de branch.
- [ ] Manter os repositórios originais como fontes/backup até que a integração funcional seja validada.

## Critérios para declarar integração funcional concluída

- Código promovido para a estrutura canônica com proveniência documentada.
- Builds e testes por domínio executados e aprovados.
- Contratos de integração versionados e testados.
- Isolamento multi-tenant e autorização validados.
- Migrations e dados tratados com plano de backup/restore.
- Deploys independentes documentados e testados.
- Segredos geridos somente por ambientes e secret stores.
- Repositórios de origem só são arquivados mediante autorização após validação.
