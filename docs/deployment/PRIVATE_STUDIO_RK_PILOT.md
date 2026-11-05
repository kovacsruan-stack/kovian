# KOVIAN — acesso privado do piloto Studio RK

## Objetivo

Permitir que o proprietário explore o painel online sem apresentar o login interno do KOVIAN durante a fase de desenvolvimento, sem abrir a API ou o banco de dados.

## Camadas de proteção

- O projeto Vercel `kovian-app` exige Vercel Authentication (SSO) em todos os alvos de deployment, incluindo domínios customizados.
- No momento da configuração, o time Vercel tinha somente um membro confirmado, com papel OWNER. A proteção concede acesso a membros autenticados desse time; revisar a lista de membros antes de convidar qualquer pessoa.
- A variável pública de build `VITE_KOVIAN_PRIVATE_PILOT=true` é aplicada somente ao Preview da branch `feat/private-studio-rk-pilot-access-20261105`. Ela seleciona a interface demonstrativa, mas não é um mecanismo de autenticação nem um segredo; a restrição de acesso é feita exclusivamente pelo Vercel SSO.
- Sem a variável explícita, a aplicação mantém o fluxo normal de autenticação OIDC.
- A API Spring Boot e o PostgreSQL não recebem autorização anônima por causa deste modo. Não adicionar bypass de segurança, endpoint público, token fixo ou segredo no bundle do frontend.

## Limites funcionais do painel atual

O painel demonstrativo ainda usa dados de exemplo e `localStorage`. Os registros ficam no navegador atual e não são sincronizados com a API, Supabase ou outros dispositivos. O banner visível informa essa limitação. Não cadastrar dados pessoais/financeiros reais de alunos nem usar os números demonstrativos para a operação do Studio RK.

## Ativação

1. Confirmar que a branch e o deployment Preview foram gerados e que o status está READY.
2. Confirmar no Vercel que SSO Protection continua habilitado para `all`.
3. Confirmar que somente o proprietário permanece como membro do time Vercel.
4. Confirmar que `VITE_KOVIAN_PRIVATE_PILOT=true` está limitada à branch Preview do piloto.
5. Abrir o Preview autenticando-se pela conta Vercel do proprietário.

## Desativação / retorno ao login

Remover a variável `VITE_KOVIAN_PRIVATE_PILOT` do escopo Preview desta branch e gerar novo deployment. O entrypoint volta a renderizar `AuthGate`. Não desativar SSO Protection para reverter o modo.

## Fora do escopo

Esta configuração não representa homologação para dados reais, não integra Supabase Auth, não provisiona usuário OWNER, não altera migrations nem configurações de banco, e não publica produção.
