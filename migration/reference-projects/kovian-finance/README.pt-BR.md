# KOVIAN Finance

Plataforma de finanças pessoais do ecossistema KOVIAN, voltada à organização de contas, transações, planejamento e inteligência financeira.

## Domínio e módulos

O projeto documenta módulos para contas, transações, categorias, orçamentos, metas, recorrências, cartões, dívidas, ativos e passivos, snapshots financeiros, previsões e insights de IA. A integração com KOVI AI e KOVIAN Fitness deve respeitar os limites de propriedade de cada domínio.

## Stack

- Java 21 e Spring Boot 4.
- Spring Web MVC, Spring Data JPA e Spring Security.
- PostgreSQL e Flyway.
- Redis, Actuator e OpenAPI.
- Frontend React.

## Validação local

Backend:

```bash
./mvnw test
```

Frontend:

```bash
cd frontend
npm ci
npm run lint
npm run build
npm run test
npm run test:e2e
npm run qa:chromium
```

GitHub Actions não está disponível para este projeto; use os quality gates locais documentados.

## Segurança e dados

Registros financeiros devem permanecer server-side. Persistência no navegador deve limitar-se a preferências e estado transitório de interface. Antes de publicar, revise migrations, fixtures, logs e histórico para garantir que não existam dados financeiros reais ou segredos.

A fundação de planejamento utiliza como referência um projeto open source sob licença MIT; consulte os documentos de atribuição e mapeamento upstream antes de redistribuir.

## Status

Projeto em desenvolvimento. Build e testes locais não equivalem a homologação de produção ou autorização para uso com dados financeiros reais.

## Desenvolvimento assistido por IA (Vibecoding)

Este projeto é desenvolvido com Vibecoding, uma abordagem de desenvolvimento assistido por inteligência artificial. Ferramentas de IA apoiam exploração de soluções, implementação, refatoração, documentação e testes. Requisitos, decisões de arquitetura, revisão do código, validação técnica e responsabilidade pelo resultado permanecem sob condução humana. O uso de IA não substitui testes, revisão de segurança ou validação funcional.

## Idiomas

- [English](README.en.md)
- [Português (Brasil)](README.pt-BR.md)

## Índice da documentação

Consulte o [índice em português](docs/README.md) ou a [versão em inglês](docs/README.en.md) para navegar por arquitetura, domínio financeiro, integrações, segurança, QA e operação.
