# Block 57 — Production Hardening

Data: 2026-09-20

## Implementação

O perfil base da aplicação passou a adotar defaults mais seguros para ambientes reais:

- mensagens de erro não são expostas;
- stacktrace não é retornado pela API;
- exceção interna não é exposta;
- detalhes do Actuator ficam restritos a usuários autorizados;
- forward headers é tratado pelo Spring para operação atrás de proxy/load balancer;
- health probes continuam disponíveis para o ambiente de deploy;
- logs SQL e detalhes excessivos permanecem responsabilidade do perfil de desenvolvimento;
- a geração automática de JWT fica explicitamente desativada quando o ambiente usa configuração de produção;
- CORS continua dependente de `APP_CORS_ALLOWED_ORIGINS`, sem introduzir origem pública por padrão.

## Objetivo operacional

Evitar que uma publicação real do backend mantenha configurações de desenvolvimento, detalhes de exceções ou observabilidade excessivamente aberta.

## Próximo gate

Antes do primeiro teste externo, ainda deve ser executada a validação no ambiente de deploy com:

1. banco PostgreSQL real;
2. Redis, se habilitado;
3. R2/S3 configurado;
4. domínio HTTPS;
5. CORS do domínio real;
6. secrets reais;
7. health/readiness;
8. login CLIENT/TRAINER/ADMIN;
9. criação de atribuição;
10. execução completa de um treino;
11. upload/download de mídia;
12. validação de permissões entre usuários.

O repositório não possui checks de CI reportados pelo GitHub neste momento, portanto não é declarado build/teste aprovado apenas por commit.
