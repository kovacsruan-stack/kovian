# Block 58 — Infraestrutura desacoplada do limite do Render

Data: 2026-09-20

## Diagnóstico confirmado

O serviço `fithub-api` continua cadastrado no Render, mas os builds estão sendo cancelados porque o workspace esgotou os minutos de build pipeline do período atual. O serviço não foi removido.

## Estado da nova infraestrutura

Existe um projeto Supabase já disponível:

- projeto: `team-ruan-beta`
- ref: `nfpwtotwgtbltdelcdnb`
- região: `us-east-1`
- PostgreSQL 17
- estado: ACTIVE_HEALTHY

O banco está atualmente vazio. Nenhuma migração foi executada automaticamente neste bloco, evitando criar um banco parcialmente migrado.

## Arquitetura preparada

O backend já utiliza Flyway como fonte de verdade do schema. A configuração de produção continua baseada em variáveis:

- DB_URL (opcional, permite fornecer a URL JDBC completa)
- DB_HOST
- DB_PORT
- DB_NAME
- DB_USERNAME
- DB_PASSWORD
- DB_POOL_MAX_SIZE
- DB_POOL_MIN_IDLE

Isso permite apontar o mesmo backend para PostgreSQL do Supabase sem alterar entidades, repositories ou regras de negócio.

Para o projeto Supabase identificado, o host é:

`db.nfpwtotwgtbltdelcdnb.supabase.co`

A senha do banco não é armazenada no repositório.

## Render

O Render permanece como runtime temporariamente existente. O bloqueio atual é de build pipeline, não uma falha do código da aplicação.

Não serão feitos novos deploys repetidos enquanto o workspace estiver sem minutos, para não desperdiçar tentativas.

## Estratégia de recuperação

1. Manter o código e migrations no GitHub.
2. Usar o PostgreSQL Supabase como destino de produção quando as credenciais estiverem configuradas.
3. Executar todas as migrations Flyway pelo backend em uma inicialização controlada.
4. Validar schema e health checks.
5. Manter R2 para objetos privados.
6. Separar frontend do runtime do backend.
7. Trocar o provedor do backend posteriormente sem alteração do domínio funcional.

## Regra de segurança

O frontend nunca recebe DB_PASSWORD, SERVICE_ROLE ou qualquer secret do backend.

O banco Supabase não será acessado diretamente pelo frontend. O Spring Boot continua sendo a camada de autorização e domínio.

## Não realizado intencionalmente

Não foi criado um segundo schema de banco nem uma segunda implementação de autenticação.

Também não foi feita uma migração parcial do banco, porque isso criaria risco de incompatibilidade entre Flyway e o estado real do PostgreSQL.

## Próximo gate

Com as credenciais do Supabase disponíveis no ambiente de execução, o próximo gate é:

- apontar backend para Supabase;
- executar Flyway completo;
- validar número/versões das migrations;
- criar primeiro usuário administrativo;
- validar login;
- validar CLIENT/TRAINER/ADMIN;
- validar Workout Player;
- validar R2;
- validar health/readiness;
- somente depois escolher o runtime definitivo do backend.
