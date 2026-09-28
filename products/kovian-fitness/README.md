# KOVIAN Fitness

O código operacional do KOVIAN Fitness permanece no repositório canônico [`kovacsruan-stack/kovian-fitness`](https://github.com/kovacsruan-stack/kovian-fitness). Esta pasta serve apenas como referência de integração do monorepo; não duplique aqui a aplicação, os dados ou as migrações do produto.

## Integrações previstas
- KOVIAN OS: identidade, organização e permissões compartilhadas.
- KOVIAN Agenda: sessões e disponibilidade.
- KOVIAN Finance: pagamentos e receitas por contratos explícitos.
- KOVI AI: ferramentas autorizadas para apoio operacional.
- KOVIAN Analytics: eventos e indicadores com escopo por organização.

## Regra de segurança
O repositório de domínio continua sendo a fonte de verdade dos dados de Fitness. Integrações devem usar APIs/contratos versionados, nunca acesso direto ao banco operacional.