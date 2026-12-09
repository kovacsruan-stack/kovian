# Pacotes da API KOVIAN

## Português (Brasil)

A API Spring Boot organiza os endpoints por capacidade de negócio e responsabilidade técnica. O ponto de entrada é `KovianApiApplication.java`; os pacotes abaixo agrupam controllers, serviços, contratos e validações relacionadas.

| Pacote | Responsabilidade |
|---|---|
| `admin/` | Operações administrativas e controles de plataforma. |
| `billing/` | Planos, cobranças e ciclo de billing. |
| `booking/` | Agendamentos e disponibilidade. |
| `config/` | Configuração e composição de infraestrutura Spring. |
| `crm/` | Operações de relacionamento e gestão de clientes. |
| `customer/` | Cadastro e operações de clientes. |
| `errors/` | Exceções e respostas padronizadas de erro. |
| `finance/` | Operações financeiras e integração com o domínio Finance. |
| `health/` | Health checks e diagnósticos de disponibilidade. |
| `kovi/` | Integração permissionada com a camada KOVI AI. |
| `mail/` | Serviços de envio e integração de email. |
| `membership/` | Matrículas, contratos e assinaturas. |
| `publicapi/` | Endpoints públicos com escopo explicitamente limitado. |
| `scheduling/` | Regras e serviços de agenda e disponibilidade. |
| `security/` | Autenticação, autorização e controles de segurança. |
| `service/` | Catálogo e operações de serviços. |
| `tenant/` | Contexto, isolamento e associação multi-tenant. |

### Regras arquiteturais

- Controllers devem delegar regras de negócio a serviços/casos de uso.
- A autorização deve ser aplicada no backend e considerar identidade e membership do tenant.
- Consultas e alterações financeiras devem respeitar a propriedade do domínio Finance; evite gravações diretas no ledger fora do domínio.
- Operações mutáveis devem considerar idempotência, validação, transações e auditoria.
- Não confie em tenant informado pelo cliente sem validar membership.
- Migrations e testes ficam em `src/main/resources/db/` e `src/test/`; consulte os READMEs locais.

Este índice descreve a organização do código. A presença de um pacote não garante que todas as rotas estejam completas ou homologadas para produção.

## English

The Spring Boot API organizes endpoints by business capability and technical responsibility. The entry point is `KovianApiApplication.java`; the following packages group related controllers, services, contracts, and validation.

| Package | Responsibility |
|---|---|
| `admin/` | Administrative operations and platform controls. |
| `billing/` | Plans, charges, and billing lifecycle. |
| `booking/` | Appointments and availability. |
| `config/` | Spring infrastructure configuration and composition. |
| `crm/` | Relationship management and customer operations. |
| `customer/` | Customer records and operations. |
| `errors/` | Exceptions and standardized error responses. |
| `finance/` | Financial operations and Finance-domain integration. |
| `health/` | Health checks and availability diagnostics. |
| `kovi/` | Permissioned integration with the KOVI AI layer. |
| `mail/` | Email sending and integration services. |
| `membership/` | Memberships, contracts, and subscriptions. |
| `publicapi/` | Public endpoints with explicitly limited scope. |
| `scheduling/` | Agenda and availability rules/services. |
| `security/` | Authentication, authorization, and security controls. |
| `service/` | Service catalog and operations. |
| `tenant/` | Multi-tenant context, isolation, and membership. |

### Architecture rules

- Controllers should delegate business rules to services/use cases.
- Authorization must be enforced server-side and account for identity and tenant membership.
- Financial reads/writes must respect Finance domain ownership; avoid direct ledger writes outside that domain.
- Mutating operations should account for idempotency, validation, transactions, and audit.
- Never trust a client-provided tenant without validating membership.
- Migrations and tests live under `src/main/resources/db/` and `src/test/`; see their local READMEs.

This index describes code organization. The presence of a package does not guarantee every route is complete or production-homologated.
