# API security package

## Português (Brasil)
Responsável pelas fronteiras de autenticação e autorização da API. Documente filtros, configuração, principals, políticas e integração de identidade. Cada endpoint deve declarar sua regra de acesso; não dependa da proteção do frontend.

Revise validação de tokens, issuer/audience, autorização por tenant e papel, isolamento entre tenants, CORS/CSRF conforme o cliente e testes negativos. Nunca registre tokens ou dados pessoais.

## English
Owns API authentication and authorization boundaries. Document filters, configuration, principals, policies, and identity integration. Every endpoint must declare its access rule; do not rely on frontend protection.

Review token and issuer/audience validation, tenant/role authorization, tenant isolation, CORS/CSRF for the client type, and negative tests. Never log tokens or personal data.
