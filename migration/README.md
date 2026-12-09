# Centralização do ecossistema KOVIAN

Este repositório é a fonte central do ecossistema. Os quatro projetos foram importados como snapshots de referência em migration/reference-projects/.

| Projeto | Diretório |
|---|---|
| KOVIAN Fitness | [kovian-fitness](reference-projects/kovian-fitness/) |
| KOVIAN Finance | [kovian-finance](reference-projects/kovian-finance/) |
| KOVI AI | [kovi-ai](reference-projects/kovi-ai/) |
| KOVIAN Google Studio | [kovian-google-studio](reference-projects/kovian-google-studio/) |

## Documentos oficiais

- [Plano de centralização e regras arquiteturais](../docs/MONOREPO_MIGRATION_PLAN.md)
- [Auditoria de importação e segurança](IMPORT_AUDIT_2026-12-09.md)
- [Manifesto de origem e arquivos](SOURCE_SNAPSHOT_MANIFEST.json)
- [Índice dos snapshots](reference-projects/README.md)

## O que os snapshots significam

Os snapshots preservam a árvore de trabalho recebida dos ZIPs; não contêm os históricos .git dos repositórios de origem. Os projetos não foram promovidos automaticamente para apps/ e não devem ser considerados integrados, testados ou prontos para produção somente por estarem centralizados.

Os ZIPs originais continuam preservados na raiz do repositório. Os arquivos de ambiente local, perfis de produção/local e artefatos listados no relatório foram excluídos dos snapshots. Consulte o relatório de segurança e realize a rotação preventiva das credenciais de banco potencialmente expostas nos ZIPs públicos.
