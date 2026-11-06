# Studio RK — verificação de prontidão operacional

**Data da auditoria:** 2026-11-05  
**Atualização de código:** 2026-11-06  
**Escopo:** leitura de GitHub, Vercel, Render e Supabase; alteração isolada no código-fonte da branch de trabalho.

## Resultado executivo

O Preview anterior ainda executava uma demonstração local. Não havia API KOVIAN implantada no workspace Render consultado, e o Vercel não tinha URL de API configurada. Portanto, não é possível habilitar cadastros reais apenas removendo o aviso do dashboard.

## Evidências da auditoria anterior

### Vercel — projeto kovian-app

Variáveis encontradas:

| Variável | Targets | Branch |
|---|---|---|
| VITE_KOVIAN_PRIVATE_PILOT=true | Preview | feat/private-studio-rk-pilot-access-20261105 |
| VITE_SUPABASE_URL | Production, Preview, Development | Todas |
| VITE_SUPABASE_PUBLISHABLE_KEY | Production, Preview, Development | Todas |

Não foi encontrada VITE_KOVIAN_API_BASE_URL, nem as variáveis OIDC esperadas pelo frontend atual (VITE_KOVIAN_OIDC_AUTHORITY, VITE_KOVIAN_OIDC_CLIENT_ID).

### Render

A listagem consultada não retornou serviço associado ao repositório kovacsruan-stack/kovian nem uma API KOVIAN. Nenhum serviço foi criado ou implantado.

### Backend

- SecurityConfig exige issuer e audience OIDC configurados; sem isso, as rotas autenticadas são negadas.
- O decoder atual usa issuer discovery/JWKS via Nimbus.
- TenantAccessService resolve membership ativa usando issuer e subject validados do JWT.
- WorkspaceProvisioningController provisiona workspace e membership OWNER de forma transacional e idempotente, exigindo JWT válido e email_verified=true.
- CustomerController implementa listagem, criação, edição e importação tenant-scoped.
- A interface precisa ser conectada à API e testada ponta a ponta.

### Supabase

A auditoria anterior encontrou o projeto ativo, mas sem usuários Auth, tenants, memberships ou registros operacionais. A integração disponível não permitiu confirmar toda a configuração privada do Auth/JWT nem criar usuário Auth com segurança.

## Alteração aplicada na branch de trabalho — 2026-11-06

O ponto de entrada do frontend foi corrigido para evitar que a variável antiga VITE_KOVIAN_PRIVATE_PILOT=true force o Preview a abrir o dashboard local.

- O modo operacional (AuthGate) agora é o padrão.
- A demonstração local só abre com VITE_KOVIAN_DEMO_MODE=true, variável separada e explícita.
- O aviso de demonstração continua visível quando o modo demo é habilitado.
- Foi atualizado o teste de contrato para garantir que a variável antiga não controla mais o modo de execução.

Essa alteração não cria autenticação, não configura a API e não habilita cadastros reais. Sem OIDC e URL da API configurados, o modo operacional deve continuar bloqueando o acesso e não deve recorrer a dados locais.

## Bloqueios para operação real

1. Confirmar o provedor de identidade e claims JWT reais: issuer, audience, algoritmo e chaves de assinatura.
2. Disponibilizar API Spring Boot em homologação privada com PostgreSQL e variáveis de runtime corretas.
3. Configurar URL de API Preview e identidade no Vercel, sem colocar segredos no bundle Vite.
4. Provisionar uma identidade OWNER por procedimento administrativo controlado.
5. Integrar e testar CRUD de alunos primeiro; depois agenda, presença/reposições e financeiro.
6. Validar autorização, isolamento tenant, backup/restore e rollback antes de dados reais.

## Restrições mantidas

- Nenhum merge em main.
- Nenhum deploy de produção.
- Nenhuma alteração em variáveis remotas Vercel/Render.
- Nenhuma alteração em Auth, usuários, schema, migrations ou dados Supabase hospedados.
- Nenhum dado real de aluno inserido.


## Validação da alteração de 2026-11-06

- PR de trabalho: https://github.com/kovacsruan-stack/kovian/pull/57 (draft, empilhada sobre a PR #56; não mergeada).
- O check Vercel retornou falha apontando para o limite de builds/plano (URL com `upgradeToPro=build-rate-limit`). Isso não comprova falha de compilação nem sucesso de compilação.
- Os workflows GitHub Actions existentes filtram eventos `pull_request` para a branch `main`; como esta PR é intencionalmente empilhada sobre `feat/studio-rk-mvp-foundation-20261105`, não houve execução automática dos workflows de CI para esta PR.
- Consequentemente, o build TypeScript/Vite e a suíte Node não foram executados nesta sessão. A alteração deve ser considerada **ainda não validada por execução** até um ambiente de CI ou execução local produzir resultados verificáveis.

## Atualização após autorização do workspace Render — 2026-11-06

### API e CI
- Confirmada a existência de uma API Spring Boot 3.5.16 / Java 21 com PostgreSQL, Flyway, Docker e endpoints tenant-scoped para clientes.
- A documentação da API dizia Spring Boot 3.4.x; corrigida para 3.5.16, alinhada ao `pom.xml`.
- O workflow `Validate KOVIAN Control Plane` executou com sucesso no commit `8b1db056cd8d1b039860346f0e83fc9b450bb638`.
- O workflow de aplicação `kovian-apps.yml` estava limitado a PRs destinadas à `main`. Atualizado para também executar nos branches `feat/studio-rk-mvp-foundation-20261105` e `feat/studio-rk-live-mvp-20261106`.
- O novo workflow de validação está em andamento no commit `0f7864860f254b242f10f36220a358ef730fbb53`; build de aplicação, testes API e frontend ainda aguardam resultado.

### Render — bloqueio de acesso
- O usuário autorizou explicitamente o workspace My Workspace.
- `list_workspaces` retornou o identificador `tea-daht8q7qj5pc73afbrt0`.
- As chamadas read-only `list_services` e `list_postgres_instances`, assim como `select_workspace`, retornaram HTTP 404: owner não encontrado para esse identificador.
- Nenhum serviço, banco ou recurso foi criado; nenhuma variável remota foi alterada; nenhum deploy foi iniciado.
- Não houve cobrança nem recurso pago criado nesta etapa. A criação fica suspensa até a integração Render resolver o acesso ao workspace e os custos dos planos serem exibidos/confirmados.

### Próximas ações
1. Resolver o erro de identificação/acesso do workspace Render.
2. Listar serviços e bancos existentes para evitar duplicação.
3. Revisar Dockerfile, health checks e variáveis obrigatórias.
4. Somente após inventário e confirmação explícita de custo, criar recursos de homologação.
5. Validar autenticação OIDC e persistência PostgreSQL antes de dados reais.
