# Supabase Auth — auditoria somente leitura para o MVP Studio RK

**Data da consulta:** 2026-11-05  
**Projeto:** `kovian-app` (`rpvxcwhrqezietdmwvqa`)  
**Objetivo:** verificar, usando as integrações disponíveis, o que pode ser confirmado sem alterar configuração, autenticação, usuários ou dados hospedados.

## 1. O que foi confirmado por leitura do projeto

| Item | Resultado |
|---|---|
| Projeto | `kovian-app` |
| Estado | `ACTIVE_HEALTHY` |
| Região | `sa-east-1` |
| PostgreSQL | 17.11.0.003 |
| URL pública do projeto | `https://rpvxcwhrqezietdmwvqa.supabase.co` |
| API key disponível | Existe uma chave publishable ativa; não é segredo e não foi gravada neste documento |
| Migrations registradas | 28 (V1–V28) |
| RLS | As tabelas públicas consultadas estão com RLS habilitado |

## 2. Contagens verificadas com consultas SELECT

Consulta estritamente somente leitura em 2026-11-05:

| Relação | Registros |
|---|---:|
| `auth.users` | 0 |
| `public.tenants` | 0 |
| `public.users` | 0 |
| `public.tenant_memberships` | 0 |
| `public.customers` | 0 |
| `public.bookings` | 0 |
| `public.scheduled_sessions` | 0 |
| `public.finance_documents` | 0 |

**Conclusão:** ainda não existe identidade Auth nem workspace/membership provisionados para o piloto. Não há uma conta OWNER que possa ser usada para validar login real.

## 3. O que as integrações disponíveis não permitem confirmar

A integração Supabase disponível permite consultar metadados do projeto, tabelas, migrations, chaves publishable, advisors, logs e executar SQL. Ela não expõe uma operação de leitura para obter a configuração privada do Auth/JWT (provedores habilitados, confirmação de e-mail, signup, issuer efetivo, audience e algoritmo/chave de assinatura ativa).

A tentativa de consultar o navegador conectado não foi autorizada. Nenhuma nova tentativa foi feita.

Portanto, **não é tecnicamente seguro declarar que a API Spring Boot já consegue validar os tokens emitidos por este projeto** apenas com base na URL do projeto.

## 4. Evidência de código existente

A configuração da API em `apps/api/src/main/java/com/kovian/api/security/SecurityConfig.java`:

- cria o decoder Nimbus por issuer discovery (`NimbusJwtDecoder.withIssuerLocation`);
- exige o audience configurado (`KOVIAN_API_AUDIENCE`, default `kovian-api`);
- falha fechada quando issuer/audience não estão configurados;
- valida assinatura, issuer, timestamps e audience.

A documentação da PR #49 descreve o perfil Supabase esperado como:

- issuer: `https://<project-ref>.supabase.co/auth/v1`;
- audience: `authenticated`.

Esses valores são uma hipótese de configuração que precisa ser confrontada com o token real e com o algoritmo ativo. A API Nimbus com discovery/JWKS é apropriada para chaves assimétricas publicadas no JWKS. Não se deve assumir compatibilidade com assinatura legacy HS256 sem verificar a configuração de assinatura e definir uma estratégia segura de validação no backend.

A API já possui resolução de membership por `identity_issuer + external_subject`; o slug enviado pelo frontend não concede autorização. Ainda falta provisionar o vínculo `auth.users` → `public.users` → `public.tenant_memberships` por procedimento administrativo controlado.

## 5. Decisão de segurança

Não executar neste lote:

- criar usuário em `auth.users`;
- alterar providers, signup, confirmação de e-mail, redirect URLs, JWT settings ou signing keys;
- criar tenant, user mapping ou membership;
- aplicar migrations no Supabase hospedado;
- alterar variáveis Vercel/Render ou publicar API/frontend;
- colocar qualquer service-role/secret key no frontend.

## 6. Próxima etapa segura

1. Obter confirmação de leitura dos parâmetros Auth/JWT (provider, issuer, audience, algoritmo e signing key ativa) por uma sessão autorizada no dashboard ou por uma API de gerenciamento com escopo somente leitura.
2. Implementar no branch isolado o cliente Supabase Auth e o ciclo de sessão no frontend, sem gravar access tokens manualmente em `localStorage`/ `sessionStorage`.
3. Validar o JWT contra o issuer, audience e algoritmo reais usando testes de integração locais.
4. Preparar um procedimento administrativo idempotente para criar a primeira identidade OWNER e membership, mas só executá-lo após autorização específica para alterar dados hospedados.
5. Conectar a interface aos endpoints existentes para alunos, agenda, presença/reposições e financeiro, mantendo fail-closed em qualquer falha de autenticação/autorização.

**Status:** auditoria de metadados e dados concluída; leitura da configuração Auth/JWT bloqueada pela ausência de uma operação disponível/autorizada; nenhuma alteração hospedada foi realizada.
