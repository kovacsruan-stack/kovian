# Diretório de equipe por tenant

## Endpoint

GET /api/tenants/{tenantSlug}/team

Requer token OIDC válido e membership ativo no tenant selecionado. Somente OWNER e ADMIN podem consultar o diretório. O tenantSlug seleciona o workspace, mas não concede acesso; a API resolve o tenant pela identidade validada e filtra todos os registros pelo tenant_id resultante.

### Parâmetros opcionais

| Parâmetro | Valores / limite | Comportamento |
|---|---|---|
| q | Até 160 caracteres | Busca parcial por nome de exibição ou e-mail |
| role | OWNER, ADMIN, MANAGER, STAFF, VIEWER | Filtra pelo papel da membership |
| status | ACTIVE, INVITED | Filtra pelo estado da membership |
| limit | Inteiro de 1 a 100; padrão 100 | Máximo de membros retornados |
| offset | Inteiro de 0 a 10000; padrão 0 | Deslocamento da paginação |

Os filtros de papel e estado ignoram diferenças entre maiúsculas/minúsculas. A pesquisa usa parâmetros SQL vinculados e escapa curingas do LIKE; os valores não são interpolados na consulta. A resposta continua sendo uma lista JSON de membros, sem metadados de paginação.

## Limites deliberados

- A consulta inclui apenas memberships e usuários em estado ACTIVE ou INVITED.
- Não existem operações de convite, criação de usuário ou alteração de papel neste endpoint. Essas operações dependem de um fluxo confiável de provisionamento de identidade, que ainda não está configurado.
- Os testes unitários verificam autorização, filtros, busca com caracteres curingas e limites de paginação. O teste de integração PostgreSQL deve ser executado com as variáveis de banco configuradas.
