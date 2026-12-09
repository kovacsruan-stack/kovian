# KOVIAN

Plataforma de gestão integrada e white-label para negócios de serviços, como clínicas, estúdios, consultorias, salões e profissionais autônomos.

## Funcionalidades documentadas

- Landing page institucional e apresentação de planos.
- Dashboard operacional.
- CRM e cadastro de clientes.
- Agenda, agendamentos e detecção de conflitos.
- Turmas, sessões em grupo, capacidade e lista de espera.
- Catálogo de serviços, planos e contratos.
- Financeiro básico, recebimentos e despesas.
- Personalização white-label.
- Exportação e importação de backup JSON com validação.
- Fluxo de agendamento público.
- Base de autenticação OIDC com Authorization Code + PKCE.

## Stack e execução

- React, TypeScript e Vite.
- Node.js 22+ e npm.

```bash
npm install
npm run dev
npm run lint
npm run build
```

A URL local padrão documentada é `http://localhost:3000`.

## Limites importantes

O modo de demonstração local não é uma agenda operacional compartilhada entre dispositivos. Antes de usar com clientes reais, configure e valide API, PostgreSQL, OIDC, isolamento entre workspaces, persistência compartilhada, TLS, backups/restauração e fluxos reais de navegador. Consulte `docs/PROJECT_STATUS.md`.

## Segurança

Não use dados reais de clientes em demonstrações públicas. Revise scripts de backup, arquivos de ambiente e histórico Git antes de alterar a visibilidade do repositório.

## Status

Projeto em desenvolvimento. A existência de uma interface ou build bem-sucedido não significa que o SaaS esteja homologado para produção.

## Desenvolvimento assistido por IA (Vibecoding)

Este projeto é desenvolvido com Vibecoding, uma abordagem de desenvolvimento assistido por inteligência artificial. Ferramentas de IA apoiam exploração de soluções, implementação, refatoração, documentação e testes. Requisitos, decisões de arquitetura, revisão do código, validação técnica e responsabilidade pelo resultado permanecem sob condução humana. O uso de IA não substitui testes, revisão de segurança ou validação funcional.

## Idiomas

- [English](README.en.md)
- [Português (Brasil)](README.pt-BR.md)

## Documentação

Consulte o [índice em português](docs/README.md) ou o [índice em inglês](docs/README.en.md) para navegar por arquitetura, contratos, APIs, segurança, desenvolvimento, QA, operação, auditorias e status do projeto.

## Ecossistema KOVIAN centralizado

Os quatro projetos de origem estão organizados neste repositório em [migration/reference-projects/](migration/reference-projects/), sem substituir a aplicação canônica existente:

- [KOVIAN Fitness](migration/reference-projects/kovian-fitness/)
- [KOVIAN Finance](migration/reference-projects/kovian-finance/)
- [KOVI AI](migration/reference-projects/kovi-ai/)
- [KOVIAN Google Studio](migration/reference-projects/kovian-google-studio/)

Consulte o [índice da centralização](migration/README.md), o [plano arquitetural](docs/MONOREPO_MIGRATION_PLAN.md) e a [auditoria de importação](migration/IMPORT_AUDIT_2026-12-09.md). Esses diretórios são snapshots de referência; a integração funcional de cada domínio é validada separadamente.
