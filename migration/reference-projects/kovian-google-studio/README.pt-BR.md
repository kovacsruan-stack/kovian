# KOVIAN — protótipo Google AI Studio

Repositório relacionado à plataforma KOVIAN, sistema white-label de gestão para negócios de serviços.

## Escopo documentado

- Interface React, TypeScript e Vite.
- Landing page e apresentação de planos.
- Dashboard de demonstração.
- CRM, cadastro de clientes e histórico de contatos.
- Agenda, agendamentos e validação de conflitos.
- Turmas, capacidade e lista de espera.
- Catálogo de serviços, planos e contratos.
- Módulo financeiro de demonstração.
- Personalização white-label.
- Fluxo de agendamento público.
- Fundação de autenticação OIDC com Authorization Code + PKCE.

## Executar localmente

```bash
npm install
npm run dev
npm run lint
npm run build
```

A porta local documentada é 3000. Confira os scripts e a configuração atual antes de executar.

## Relação com outros repositórios

Este repositório aparenta estar relacionado ao projeto [KOVIAN](https://github.com/kovacsruan-stack/kovian). Compare commits, estrutura, integrações e objetivo de cada um antes de unificar, renomear ou arquivar. Nenhuma consolidação automática foi feita.

## Limites e segurança

O modo de demonstração local não deve ser tratado como operação real compartilhada. Não utilize dados reais de clientes. Antes de uso em produção, valide backend, banco, OIDC, isolamento multi-workspace, persistência compartilhada, backups e segurança de borda.

## Status

Protótipo/versão alternativa em desenvolvimento. Consulte o repositório principal e os documentos de status antes de inferir a implementação disponível.

## Desenvolvimento assistido por IA (Vibecoding)

Este projeto é desenvolvido com Vibecoding, uma abordagem de desenvolvimento assistido por inteligência artificial. Ferramentas de IA apoiam exploração de soluções, implementação, refatoração, documentação e testes. Requisitos, decisões de arquitetura, revisão do código, validação técnica e responsabilidade pelo resultado permanecem sob condução humana. O uso de IA não substitui testes, revisão de segurança ou validação funcional.

## Idiomas

- [English](README.en.md)
- [Português (Brasil)](README.pt-BR.md)

## Índice da documentação

Consulte o [índice em português](docs/README.md) ou o [índice em inglês](docs/README.en.md) para navegar por arquitetura de produto, contratos, registros, governança, integrações, desenvolvimento, validação e operação.
