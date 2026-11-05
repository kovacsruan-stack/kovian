# Supabase Auth — runbook de reativação controlada do KOVIAN

## Objetivo

Preparar o projeto Supabase existente do KOVIAN para voltar a servir como provedor oficial de autenticação, sem reativar serviços, gerar custos, modificar dados ou publicar alterações de produção sem autorização explícita.

## Estado verificado em 2026-11-05

- Projeto: `kovian-app`
- Project ref: `rpvxcwhrqezietdmwvqa`
- Região: `sa-east-1` (São Paulo)
- Status retornado pela API de gestão: `INACTIVE`
- Organização: `kovacsruan-stack's Org`
- Plano da organização: `free`
- URL conhecida do projeto: `https://rpvxcwhrqezietdmwvqa.supabase.co`
- O endpoint de gestão não conseguiu recuperar as chaves publicáveis enquanto o projeto está inativo.
- Nenhuma operação de restore/reativação, alteração de Auth, alteração de banco, mudança de secrets ou deploy foi executada.

O status `INACTIVE` não prova que o projeto perdeu dados nem confirma o estado das configurações Auth. Esses pontos precisam ser inspecionados após a reativação autorizada.

## Limite de autorização

A preparação deste documento não autoriza:
- restaurar ou reativar o projeto;
- alterar plano, billing ou add-ons;
- alterar configurações de Auth, URLs ou SMTP;
- executar SQL ou migrações no banco hospedado;
- gerar, rotacionar ou publicar secrets;
- alterar variáveis do Vercel/Render;
- executar deploy ou tráfego de produção.

A reativação altera o estado de um serviço que pode ter implicações de disponibilidade ou cobrança. Exigir confirmação explícita após apresentar qualquer custo/impacto retornado pela plataforma.

## Fase 1 — Reativação, somente após autorização explícita

1. Conferir o estado atual do projeto e qualquer aviso de cobrança/uso exibido pelo Supabase.
2. Confirmar o impacto de reativação, incluindo eventual cobrança e período de retenção/recuperação.
3. Se houver custo, apresentar o valor e a periodicidade antes de continuar.
4. Só restaurar após a autorização explícita do proprietário.
5. Após o restore, consultar o estado do projeto novamente. Não presumir que o restore concluiu até a API confirmar status ativo.

## Fase 2 — Inspeção somente leitura após restore

Antes de mudar qualquer configuração:
1. Ler as tabelas e schemas existentes.
2. Listar migrações registradas e comparar com os arquivos Flyway do repositório.
3. Verificar extensões e políticas RLS, sem aplicar correções automáticas.
4. Ler os avisos dos Supabase Advisors de segurança, performance e saúde.
5. Recuperar a URL e a chave publicável ativa. A chave publicável pode estar no frontend; nunca recuperar nem expor uma secret/service-role key.
6. Verificar a configuração atual de JWT signing keys, issuer e audience. Não rotacionar chaves.

## Fase 3 — Configuração de Auth, ainda sem tráfego de produção

Após a inspeção e aprovação do plano:
1. Confirmar método de login inicial: e-mail/senha.
2. Definir a URL canônica do frontend e URLs de callback permitidas; não adicionar curingas.
3. Configurar a URL de recuperação de senha e o remetente de e-mail. No plano Free, verificar os limites do provedor de e-mail padrão antes de depender dele para usuários externos.
4. Confirmar se o projeto utiliza JWT signing keys assimétricas e validar o issuer/audience com um token de teste.
5. Não alterar o segredo legado nem rotacionar signing keys como parte da reativação.

Valores de integração a validar (não aplicar sem autorização):
- Frontend: `https://kovian-app.vercel.app` e/ou domínio canônico confirmado pelo proprietário.
- Redirect local: `http://localhost:5173/auth/callback` apenas para desenvolvimento.
- API issuer esperado: `https://rpvxcwhrqezietdmwvqa.supabase.co/auth/v1`, a confirmar com a configuração real após restore.
- API audience: confirmar o claim `aud` de um token real de teste; não assumir automaticamente que seja `authenticated`.

## Fase 4 — Integração de aplicação

O código do repositório ainda utiliza `oidc-client-ts` no fluxo de login do navegador. A PR #49 adiciona um endpoint de identidade na API, mas sua própria descrição informa que o fluxo Supabase não está integrado ponta a ponta.

A integração deverá ser feita em uma branch isolada e testada antes de qualquer merge:
1. Adicionar `@supabase/supabase-js` com versão fixa e lockfile atualizado.
2. Criar um cliente Supabase tipado que falhe de forma explícita quando URL/chave pública estiverem ausentes.
3. Migrar login, sessão, refresh, logout e recuperação de senha para Supabase Auth.
4. Injetar o access token atual nas chamadas da API; nunca confiar em perfil ou tenant guardado no navegador como autorização.
5. Configurar Spring Security para validar issuer, assinatura, expiração e audience do JWT real.
6. Resolver a associação do usuário ao workspace exclusivamente no backend e negar acesso se não houver membership.
7. Remover o fluxo local de recuperação de login para a conta de produção; não criar sessões autenticadas a partir de e-mail fixo, localStorage ou sessionStorage.
8. Manter os caminhos de administração de plataforma separados e autorizados no backend.

## Fase 5 — Verificação antes do release

- Testes unitários de login, logout, refresh e estados de erro.
- Testes de API com JWT válido, expirado, audience incorreta e usuário sem membership.
- Testes de isolamento entre tenants e de acesso negado por padrão.
- Teste de navegador usando o projeto restaurado, sem dados de clientes reais.
- Confirmar CORS para origens exatas e HTTPS.
- Confirmar que nenhum secret/service-role key foi incorporado ao bundle.
- Só depois de aprovação explícita configurar secrets de produção, publicar API/frontend e habilitar tráfego real.

## Critério de pronto

A reativação é apenas infraestrutura disponível. O KOVIAN não deve ser considerado autenticado ou pronto para produção até que o frontend, API, membership de workspace, persistência e testes ponta a ponta estejam comprovados.
