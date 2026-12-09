# KOVIAN Fitness

Sistema de gestão do domínio fitness do ecossistema KOVIAN. O projeto mantém os dados e as regras de negócio de alunos, treinadores, treinos, avaliações e operações fitness.

## Arquitetura

- Java 21 e Spring Boot 4.
- PostgreSQL e Flyway para persistência e migrações.
- Redis para recursos de cache/coordenação.
- Spring Security e APIs REST/OpenAPI.
- React no frontend.
- Integração governada com KOVI AI: o domínio Fitness continua sendo a fonte oficial dos dados fitness.

## Princípios de engenharia

- Regras e fatos do domínio permanecem sob responsabilidade do Fitness.
- Autorização deve ser aplicada na fronteira da aplicação.
- Integrações com IA não devem contornar os controles do domínio.
- Mudanças devem ser pequenas, explícitas e cobertas por regressão.
- Não enfraquecer validações ou controles de segurança para fazer testes passarem.

## Validação local

Backend:

```bash
./mvnw -DskipTests compile
./mvnw test
```

Frontend:

```bash
cd frontend
npm ci
npm run lint
npm run build
npm run qa:chromium
```

O projeto documenta que GitHub Actions não está disponível para este repositório; execute os quality gates localmente e não dependa de workflows hospedados.

## Segurança e dados

Antes de qualquer publicação, mantenha credenciais apenas em variáveis de ambiente e revise seeds, fixtures e histórico do Git. Arquivos de bootstrap com contas reais, e-mails, hashes de senha ou dados de produção não devem ser expostos. Nunca use dados reais de alunos em exemplos públicos.

## Status

Projeto em desenvolvimento. Os comandos e testes descritos são os mecanismos de validação local; não representam, isoladamente, homologação de produção. Consulte a documentação interna do projeto para o estado operacional atualizado.

## Desenvolvimento assistido por IA (Vibecoding)

Este projeto é desenvolvido com Vibecoding, uma abordagem de desenvolvimento assistido por inteligência artificial. Ferramentas de IA apoiam exploração de soluções, implementação, refatoração, documentação e testes. Requisitos, decisões de arquitetura, revisão do código, validação técnica e responsabilidade pelo resultado permanecem sob condução humana. O uso de IA não substitui testes, revisão de segurança ou validação funcional.

## Idiomas

- [English](README.en.md)
- [Português (Brasil)](README.pt-BR.md)

## Índice da documentação

Consulte o [índice da documentação em português](docs/README.md) ou a [versão em inglês](docs/README.en.md) para navegar por arquitetura, domínio, IA, segurança, operações, QA e roadmap.
