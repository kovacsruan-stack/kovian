# Supabase Auth — runbook de prontidão e integração do KOVIAN

## Objetivo

Restaurar de forma controlada o projeto Supabase existente e preparar o Supabase Auth como provedor oficial do KOVIAN. A restauração foi solicitada e aceita; a integração da aplicação, configuração de Auth, mudanças no banco, secrets e deploy continuam sendo etapas separadas.

## Estado verificado em 2026-11-05

- Projeto: `kovian-app`
- Project ref: `rpvxcwhrqezietdmwvqa`
- Região: `sa-east-1` (São Paulo)
- Organização: `kovacsruan-stack's Org` (plano Free observado anteriormente)
- URL do projeto: `https://rpvxcwhrqezietdmwvqa.supabase.co`
- A operação de restore foi aceita pela plataforma.
- O último status consultado pela API de gestão é `COMING_UP`; a inicialização ainda não foi concluída.
- A API de gestão informa PostgreSQL 17.11.0.003 e status `ACTIVE_HEALTHY` após a inicialização.
- A URL do projeto e as chaves publicáveis foram recuperadas via ferramenta; os valores das chaves não são reproduzidos neste documento ou na conversa.
- Consultas de tabelas e extensões falharam com “Database is possibly not accessible at the moment”.
- A listagem de migrations retornou vazia enquanto o banco não estava acessível. Isso não comprova que o banco está vazio nem que não há histórico de migrations.
- Os Advisors de segurança, desempenho e saúde retornaram listas sem alertas, mas a auditoria ainda é inconclusiva enquanto os serviços não terminam de inicializar.
- Nenhuma alteração de schema, Auth, secret, migration hospedada, dado real ou deploy foi executada.

## Limites de autorização

A confirmação de restauração não autoriza automaticamente:
- alterar plano, billing ou add-ons;
- alterar configurações de Auth, URLs, SMTP ou templates;
- executar SQL ou migrações no banco hospedado;
- criar, excluir ou modificar usuários reais;
- gerar, rotacionar ou publicar secrets;
- alterar variáveis do Vercel/Render;
- executar deploy ou habilitar tráfego de produção.

Antes de qualquer ação que possa gerar custo, conferir o preço/impacto informado pela plataforma e solicitar nova confirmação se o custo não estiver claramente delimitado. Não presumir que o plano Free elimine toda possibilidade de cobrança.

## Fase 1 — conclusão da inicialização

1. Consultar o estado do projeto novamente quando houver uma mudança de contexto/tempo razoável; não fazer polling em loop.
2. Prosseguir somente quando o status indicar que os serviços estão ativos e as consultas ao banco funcionarem.
3. Se continuar em `COMING_UP` ou houver falha, consultar logs/estado disponível e interromper tentativas repetitivas.
4. Não executar restauração adicional, upgrade de plano ou nova operação de ciclo de vida sem necessidade comprovada.

## Fase 2 — inspeção somente leitura

**Atenção ao Supabase CLI v3:** desde novembro de 2026, comandos de banco e migrations usam o stack local por padrão; operações hospedadas exigem o sinalizador explícito `--remote`. Antes de qualquer comando, consultar `supabase --help` e o help do subcomando, confirmar o projeto-alvo e nunca depender de defaults. Essa observação não autoriza operações hospedadas.

Antes de mudar qualquer configuração:
1. Listar schemas, tabelas, colunas, chaves, índices e políticas RLS.
2. Listar migrations registradas e comparar com as migrations Flyway do repositório.
3. Verificar extensões instaladas e permissões de roles.
4. Consultar Advisors de segurança, desempenho e saúde após o banco estar acessível.
5. Conferir a URL e identificar apenas a existência/estado da chave publicável ativa; nunca exibir secrets ou service-role keys.
6. Verificar issuer, audience e tipo de assinatura JWT sem rotacionar chaves.
7. Produzir relatório de divergências antes de propor SQL ou migrações.

## Resultado da auditoria read-only — 2026-11-05

O projeto ficou `ACTIVE_HEALTHY` e o PostgreSQL tornou-se acessível. Foram feitas apenas consultas de leitura.

- PostgreSQL: 17.11.0.003.
- Schema `public`: 54 tabelas; todas com RLS habilitado.
- Histórico Supabase de migrations: 28 entradas, com nomes correspondentes às versões V1–V28 existentes no repositório.
- `auth.users`: 0 usuários.
- Contagens exatas verificadas nas tabelas principais (`tenants`, `users`, `tenant_memberships`, `customers`, `services`, `bookings`, `scheduled_sessions`, `session_enrollments`, `membership_contracts`, `finance_documents`, `finance_journals`, `platform_admins` e `customer_accounts`): 0 registros em cada.
- Políticas RLS em `public`: 40, cobrindo 40 tabelas. Outras 14 tabelas estão com RLS habilitado e sem política, coerente com a intenção de mantê-las restritas ao backend, mas isso deve ser confirmado pela revisão das permissões e do caminho de acesso.
- Privilégios de tabela para os roles `anon` e `authenticated` em `public`: 0 concessões encontradas. Isso é compatível com a migration V25 de bloqueio de acesso direto pelo navegador.
- Extensões: a listagem da plataforma reporta 78 disponíveis e 5 instaladas (`plpgsql`, `supabase_vault`, `pg_stat_statements`, `pgcrypto`, `uuid-ossp`). Disponíveis não significa instaladas.
- Supabase Advisors: sem alertas de saúde no momento da consulta. Segurança informa 14 tabelas com RLS sem política (nível INFO). Desempenho informa 32 chaves estrangeiras sem índice de cobertura, 40 avisos `auth_rls_initplan` (nível WARN) e 53 índices ainda não utilizados. Como as tabelas estão vazias, índices não utilizados não devem ser removidos sem carga representativa e análise de consultas.

### Tratamento recomendado dos achados

1. Não inserir dados de produção nem criar o primeiro usuário até o fluxo de identidade e membership estar definido.
2. Manter as 14 tabelas sem política inacessíveis aos roles de navegador; não adicionar políticas genéricas apenas para silenciar o Advisor.
3. Criar migration versionada e testes para envolver o contexto de tenant nas expressões RLS com `(SELECT ...)`, visando corrigir o aviso `auth_rls_initplan`. Não aplicar diretamente ao banco hospedado.
4. Avaliar índices de chaves estrangeiras por workload e plano de execução; priorizar relações usadas nas consultas de alunos, agenda e financeiro. Não remover os índices que ainda aparecem como não utilizados sem evidência de tráfego.
5. Reexecutar Advisors e testes PostgreSQL depois da migration proposta, em ambiente descartável.

Esses resultados não comprovam que o Supabase Auth está configurado. O inventário de configurações Auth e o teste de emissão/validação de JWT permanecem pendentes; nenhum usuário ou configuração foi alterado.

## Fase 3 — configuração de Auth, ainda sem tráfego de produção

Após concluir a inspeção e aprovar o plano:
1. Confirmar o método inicial de login; a proposta padrão é e-mail/senha.
2. Manter cadastro público desabilitado para o piloto privado; criar o primeiro OWNER por fluxo administrativo controlado e verificado. Nunca permitir que um usuário escolha o próprio tenant ou papel privilegiado.
3. Definir a URL canônica do frontend e URLs de callback exatas; não adicionar curingas.
3. Planejar recuperação de senha e remetente de e-mail. Verificar os limites de envio do plano Free antes de depender do remetente padrão.
4. Confirmar issuer e audience com um token de teste real, sem registrar o token em logs.
5. Não alterar segredos legados nem rotacionar signing keys como parte da restauração.

Valores candidatos a validar, não aplicar automaticamente:
- Frontend: confirmar o domínio canônico vigente antes de incluí-lo.
- Redirect local: `http://localhost:5173/auth/callback`, somente para desenvolvimento.
- API issuer candidato: `https://rpvxcwhrqezietdmwvqa.supabase.co/auth/v1`; confirmar com a configuração real.
- API audience: ler o claim `aud` de um token de teste; não assumir automaticamente que seja `authenticated`.

## Fase 4 — integração da aplicação

O frontend usa `oidc-client-ts` atualmente; o fluxo Supabase não está integrado ponta a ponta. A implementação deve ser feita em branch isolada:
1. Adicionar `@supabase/supabase-js` com versão fixada e lockfile atualizado.
2. Criar um cliente tipado que falhe explicitamente quando URL/chave publicável estiver ausente.
3. Migrar login, sessão, refresh, logout e recuperação de senha para Supabase Auth, mantendo rotas administrativas e de portal com suas regras de segurança próprias.
4. Enviar o access token atual nas chamadas da API; não confiar em perfil ou tenant armazenado no navegador para autorização.
5. Configurar Spring Security para validar assinatura, issuer, expiração e audience do JWT real.
6. Resolver membership/workspace exclusivamente no backend e negar acesso sem associação válida.
7. Não criar sessões autenticadas a partir de e-mail fixo, localStorage ou sessionStorage.
8. Manter service-role keys e secrets exclusivamente no servidor, nunca no bundle frontend.

## Fase 5 — verificação antes do release

- Testes de login, logout, refresh, recuperação e estados de erro.
- Testes de API com JWT válido, expirado, assinatura inválida, issuer/audience incorretos e usuário sem membership.
- Testes de isolamento entre tenants e de acesso negado por padrão.
- Teste de navegador usando dados controlados, sem dados reais de alunos.
- CORS restrito às origens HTTPS exatas.
- Verificação de que nenhuma secret/service-role key aparece no bundle, logs ou artefatos.
- Build, suíte automatizada, migrações em PostgreSQL descartável e browser E2E com evidência.
- Secrets de produção, deploy e tráfego real somente após autorização específica.

## Critério de pronto

A restauração da infraestrutura não significa que a aplicação está autenticada ou pronta para produção. O release depende de frontend, API, membership, persistência e testes ponta a ponta comprovados.
