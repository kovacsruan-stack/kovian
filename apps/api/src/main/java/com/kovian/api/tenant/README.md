# Tenant isolation package

## Português (Brasil)
Centraliza contexto e regras de isolamento multi-tenant. Consultas e comandos que acessam dados de clientes devem derivar o tenant do contexto autenticado, não de um valor arbitrário enviado pelo navegador.

Exija tenant onde aplicável; aplique filtros consistentes em leitura e escrita; escopo correto para chaves únicas; testes de acesso cruzado; logs sem dados sensíveis.

## English
Centralizes multi-tenant context and isolation rules. Queries and commands accessing customer data must derive tenant identity from authenticated context, not arbitrary browser input.

Require tenant context where applicable; apply consistent read/write filters; scope unique keys correctly; test cross-tenant access; keep sensitive data out of logs.
