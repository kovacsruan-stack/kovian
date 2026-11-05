# Studio RK — verificação de prontidão operacional

**Data:** 2026-11-05  
**Escopo:** somente leitura em GitHub, Vercel, Render e Supabase. Nenhuma configuração foi alterada nesta verificação.

## Resultado executivo

O Preview atual ainda é uma demonstração local. Não há uma API KOVIAN implantada no workspace Render consultado, e o ambiente Vercel do projeto não tem URL de API configurada. Portanto, não é possível habilitar cadastros reais de alunos e horários apenas removendo o aviso do dashboard.

## Evidências

### Vercel — projeto `kovian-app`

Variáveis encontradas:

| Variável | Targets | Branch |
|---|---|---|
| `VITE_KOVIAN_PRIVATE_PILOT=true` | Preview | `feat/private-studio-rk-pilot-access-20261105` |
| `VITE_SUPABASE_URL` | Production, Preview, Development | Todas |
| `VITE_SUPABASE_PUBLISHABLE_KEY` | Production, Preview, Development | Todas |

Não foi encontrada `VITE_KOVIAN_API_BASE_URL`, nem as variáveis OIDC esperadas pelo frontend atual (`VITE_KOVIAN_OIDC_AUTHORITY`, `VITE_KOVIAN_OIDC_CLIENT_ID`). A publishable key é pública e não substitui credenciais administrativas.

O flag de piloto ainda direciona `src/main.tsx` para `DemoDashboard`, com armazenamento em `localStorage`. Não foi alterado.

### Render — workspace consultado

A listagem de serviços não retornou serviço associado ao repositório `kovacsruan-stack/kovian` nem uma API KOVIAN. Os serviços encontrados pertencem a outros projetos. Nenhum serviço foi criado, atualizado ou implantado.

### Backend no GitHub

- `SecurityConfig` exige issuer e audience OIDC configurados; sem isso, as rotas autenticadas são negadas.
- O decoder atual usa issuer discovery/JWKS via Nimbus.
- `TenantAccessService` resolve a membership ativa usando issuer e subject validados do JWT.
- `WorkspaceProvisioningController` cria workspace e membership OWNER de forma transacional e idempotente, mas exige JWT válido e claim `email_verified=true`.
- `CustomerController` já implementa listagem, criação, edição e importação tenant-scoped.
- A interface atual de piloto não chama a API; o dashboard demonstra dados locais.

### Supabase

- Projeto ativo, mas `auth.users`, `tenants`, `users`, `tenant_memberships`, `customers` e tabelas operacionais verificadas estavam vazias.
- A integração disponível não expõe uma operação administrativa de convite/criação de usuário Auth nem leitura completa das configurações privadas de Auth/JWT.
- Não foi criado usuário nem workspace e não foi aplicada migration.

## Consequência técnica

Antes de cadastrar dados reais, há três dependências de infraestrutura:

1. Definir e confirmar o provedor de identidade e os claims JWT reais (issuer, audience, algoritmo/chave, e-mail verificado).
2. Disponibilizar a API Spring Boot em ambiente de homologação privado, com PostgreSQL/Supabase e variáveis de runtime corretas. O frontend precisa de uma URL de API Preview/staging; ela não existe hoje na configuração Vercel consultada.
3. Integrar a UI a essa API e remover o modo demo somente depois que login, membership OWNER e health check da API estiverem verificados.

## Limites respeitados

- Não alterar produção nem deploy de produção.
- Não alterar variáveis Vercel/Render.
- Não criar serviço Render nem iniciar deploy.
- Não alterar Auth, usuários, schema, migrations ou dados Supabase hospedados.
- Não desabilitar o aviso de demonstração.
- Não registrar dados reais no browser/localStorage.

## Próxima execução

A próxima fatia de código deve ser preparada em branch isolada: autenticação e seleção de workspace com fail-closed, depois CRUD de alunos contra `CustomerController`. A UI de agenda e financeiro deve entrar após a API de homologação estar disponível e os contratos correspondentes serem testados. Não habilitar cadastros reais enquanto qualquer dependência acima estiver pendente.
