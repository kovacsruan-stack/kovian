# Render — API de homologação do Studio RK

Este Blueprint descreve um serviço de homologação gratuito e isolado. Ele fica em `deploy/render/studio-rk-pilot.yaml` para preservar intacto o Blueprint de produção em `render.yaml`. O commit do arquivo não cria recursos no Render; a criação só ocorre se o proprietário importar explicitamente `deploy/render/studio-rk-pilot.yaml` como caminho do Blueprint e aprovar sua aplicação.

## Configuração

- Serviço: `kovian-api-studio-rk-pilot`
- Branch: `feat/studio-rk-live-mvp-20261106`
- Runtime: Docker, usando `apps/api/Dockerfile`
- Health check: `/api/health/ready`
- Plano: Free, com suspensão por inatividade
- Deploy automático: desligado
- Banco gerenciado pelo Render: nenhum. O piloto usa o PostgreSQL Supabase já existente.

## Valores obrigatórios no Render

Preencha diretamente no dashboard; não grave valores secretos no Git:

1. `KOVIAN_DATABASE_URL`: JDBC URL PostgreSQL de homologação, com `sslmode=require`. Prefira o Session Pooler do Supabase (porta 5432); evite Transaction Pooler para o backend Spring Boot/Flyway.
2. `KOVIAN_DATABASE_USERNAME` e `KOVIAN_DATABASE_PASSWORD`: credenciais do banco com privilégios para as migrations Flyway. Não reutilize a publishable key ou a service-role key como senha do PostgreSQL.
3. `KOVIAN_OIDC_ISSUER_URI`: issuer HTTPS do provedor de identidade escolhido.
4. `KOVIAN_CORS_ALLOWED_ORIGINS`: origem HTTPS exata do frontend Preview.

Mantenha `KOVIAN_API_AUDIENCE=kovian-api`, salvo se a configuração real do provedor exigir outra audience validada.

## Limites do piloto

- Stripe live, e-mail, Gemini e Swagger permanecem desabilitados.
- Não coloque chave Supabase `service_role` no frontend.
- Não use dados reais até validar login, audience, isolamento multi-tenant, backup e restore.
- O plano Free pode suspender a instância e não é adequado para produção contínua.
- Para operação contínua será necessário aprovar um plano sempre ativo e seus custos.
- O Blueprint não foi aplicado e nenhum serviço Render foi criado nesta alteração.
