# KOVI AI

Camada de inteligência e orquestração do ecossistema KOVIAN. O projeto centraliza a integração com provedores de modelos, ferramentas, memória, RAG e políticas de execução.

## Capacidades documentadas

- Abstração multi-provider e roteamento com fallback.
- Configuração free-first, com OpenAI opcional e explicitamente habilitado.
- Tool calling tipado com limites de RBAC e confirmação.
- Persistência de conversas e memória semântica.
- Ciclo de vida de conhecimento e RAG com versionamento de embeddings.
- Idempotência, rate limiting, telemetria e auditoria.
- API autenticada e chaves de API vinculadas a workspace.
- Integrações governadas com serviços de domínio KOVIAN.

## Arquitetura e stack

Cliente → API KOVI → autenticação e isolamento de workspace → orquestrador → roteador de provedores → ferramentas/memória/RAG → auditoria e telemetria.

- TypeScript e Node.js.
- Supabase/PostgreSQL e pgvector.
- Vitest e scripts locais de validação.

O KOVI é a camada de orquestração generativa. Os produtos de domínio permanecem responsáveis por seus próprios dados e regras de negócio.

## Validação local

Consulte os scripts do projeto e a documentação de QA. A validação de interface inclui Chromium real; a validação completa do ecossistema é executada localmente conforme os comandos documentados no repositório.

GitHub Actions não está disponível para este projeto. Não dependa de workflows hospedados sem confirmação explícita de que o recurso foi habilitado.

## Segurança

- Segredos de provedores e chaves internas somente no ambiente server-side.
- Identidades de serviço devem ser curtas, assinadas, limitadas por domínio/workspace e verificadas antes da execução.
- Contexto enviado por domínios deve ser tratado como dado não confiável.
- Ferramentas com efeitos colaterais exigem autorização explícita e, quando aplicável, confirmação.
- Não publique tokens, chaves, dumps ou dados de usuários.

## Status

Projeto em desenvolvimento. As capacidades listadas refletem a documentação do repositório e devem ser confirmadas por testes e configuração do ambiente antes de qualquer uso operacional.

## Desenvolvimento assistido por IA (Vibecoding)

Este projeto é desenvolvido com Vibecoding, uma abordagem de desenvolvimento assistido por inteligência artificial. Ferramentas de IA apoiam exploração de soluções, implementação, refatoração, documentação e testes. Requisitos, decisões de arquitetura, revisão do código, validação técnica e responsabilidade pelo resultado permanecem sob condução humana. O uso de IA não substitui testes, revisão de segurança ou validação funcional.

## Idiomas

- [English](README.en.md)
- [Português (Brasil)](README.pt-BR.md)

## Índice da documentação

Navegue pelo [índice em português](docs/README.md) ou pela [versão em inglês](docs/README.en.md) para consultar arquitetura, runtime, providers, integrações, segurança, QA e roadmap.
