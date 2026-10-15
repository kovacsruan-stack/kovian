# Auditoria de migração FitHub → KOVIAN
Data: 2026-10-14
Host: RUAN-NOTE
Checkout principal: `D:\GitHub\kovian`
Checkout de referência: `D:\GitHub\kovian\integrations\FitHub`

## Resumo executivo

**Conclusão:** o FitHub foi clonado localmente e está preservado como referência de código; não foi incorporado integralmente ao KOVIAN. O produto KOVIAN já tem uma base própria de frontend, API, contratos, identidade/tenant e fluxos genéricos. A migração é parcial e seletiva. O frontend do FitHub não deve ser copiado por cima da interface KOVIAN e o banco/histórico de migrações do FitHub não deve ser importado para o banco canônico.

A comparação realizada em 2026-10-14 confirmou que o HEAD local do FitHub e a referência remota `origin/master` apontam para o mesmo commit: `77552f1a58715875c57aab3fad700b99caf35af3` (`feat(nutrition): add food management with CRUD operations`). O clone é shallow. Existem arquivos locais não rastreados de documentação e backup (`AUTHORIZATION_NOTE.md`, `KOVIAN_MIGRATION.md` e backups); eles foram preservados. Nenhum fetch, pull, reset, checkout ou alteração de arquivos versionados do FitHub foi feito nesta auditoria.

## Evidências da base doadora

- 24 controllers Java no FitHub.
- 29 arquivos de migração SQL Flyway, incluindo migrações de schema e dados de seed.
- 51 arquivos de teste Java no diretório de testes.
- Frontend React separado em `integrations/FitHub/frontend`.
- API própria em Spring Boot, com autenticação JWT, perfis e papéis próprios.
- Domínios do FitHub incluem autenticação/usuários, clientes e treinadores, sessões, lista de espera e presença, exercícios/treinos, contratos/membership, pagamentos, nutrição, progresso corporal, avaliações, notificações, dashboard e uploads.

Esses números descrevem arquivos encontrados, não uma afirmação de que todos os testes foram executados nesta rodada.

## Estado canônico observado no KOVIAN

- Frontend canônico: `apps/web`, React/Vite, com modo de demonstração e uma implementação separada de workspace autenticado.
- API canônica: `apps/api`, Spring Boot.
- Migrações canônicas: cinco migrações Flyway para fundação de tenant/CRM/agendamento, vínculo de identidade externa, contratos e sessões em grupo, branding white-label e eventos de auditoria.
- Endpoints observados: clientes, serviços, agendamentos, sessões e inscrições, memberships/contratos, workspaces do usuário, equipe, branding e auditoria, além de health.
- A configuração da API nega requisições não públicas quando issuer OIDC ou audience não estão configurados; quando configurados, valida JWT, issuer e audience.
- O frontend live usa fluxo OIDC Authorization Code, access token em sessão e chamadas tenant-scoped. Sem configuração live, a demonstração local só é usada em desenvolvimento; uma configuração parcial não deve cair silenciosamente em demo.
- A interface ainda contém modo de demonstração com dados locais. Isso não é persistência multi-tenant e não deve ser apresentado como operação real.
- O módulo financeiro canônico não tem controller de domínio financeiro exposto na API `apps/api` nesta base auditada.

## Matriz de migração

| Capacidade do FitHub | Estado no KOVIAN | Decisão / lacuna |
| --- | --- | --- |
| Autenticação, JWT e papéis FitHub | Parcial, com OIDC no frontend KOVIAN e validação de JWT na API | Não migrar o login JWT do FitHub. Falta validar um provedor OIDC real, mapeamento de claims/identidade externa, provisionamento e ciclo de vida de membros de tenant. |
| Perfis de cliente | Parcial | O CRUD canônico tem listagem e criação. O controller auditado não expõe update de cliente embora o frontend/API client tenham fluxo de edição; confirmar e corrigir o contrato antes de declarar edição live completa. |
| Treinadores, especializações e perfis Fitness | Parcial / não portado como domínio próprio | Representar funcionários como equipe e capacidades como serviços. Não recriar o sistema de usuários e papéis do FitHub. |
| Sessões em grupo, capacidade, inscrições, lista de espera e check-in | Fundação presente | O KOVIAN já possui endpoints canônicos e migração PostgreSQL para sessões/inscrições. Completar testes de concorrência, limites, isolamento por tenant e fluxos de cancelamento/lista de espera. |
| Serviços e agendamentos individuais | Fundação presente | API canônica possui catálogo de serviços e bookings. Continuar validação ponta a ponta com autenticação real e persistência. |
| Memberships, congelamento, renovação e cancelamento | Parcial | KOVIAN tem contratos/memberships e alteração de status; paridade de estados e histórico do FitHub não foi demonstrada. Cobranças não devem ser criadas pelo módulo de contratos. |
| Pagamentos, saldo, receita e TRON/cripto | Não migrado para o núcleo canônico | Financeiro deve ser dono de transações, saldos, pagamentos, estornos e conciliação. Não copiar helpers TRON nem criar lançamentos diretamente a partir do FitHub. Exige API de domínio financeiro e idempotência. |
| Dashboard e analytics | Demo/parcial, sem API de analytics canônica nesta API | Extrair métricas de serviços canônicos quando os domínios e regras estiverem definidos; não reutilizar consultas agregadas do schema antigo. |
| Notificações, e-mail, Telegram e SSE | Não migrado | Implementar serviço compartilhado com preferências por tenant, autorização, auditoria, retries e idempotência. Não importar tokens/segredos do FitHub. |
| Arquivos e uploads | Não migrado | Adotar armazenamento compartilhado com autorização, limites de tamanho/tipo, caminhos por tenant e política de retenção. |
| Avaliações/reviews | Não migrado | Decidir se é funcionalidade compartilhada de CRM/equipe ou específica do vertical Fitness antes de criar tabelas/endpoints. |
| Exercícios, planos de treino e logs | Excluído do core compartilhado | Manter fora do produto SaaS operacional genérico; só reabrir como produto vertical de coaching com decisão explícita. |
| Nutrição, medidas corporais, fotos de progresso e recordes pessoais | Excluído do core compartilhado | Não importar migrations, dados ou navegação para o KOVIAN core. |
| Schema, migrações e dados seed do FitHub | Não migrar diretamente | As 29 migrations do FitHub pertencem ao schema do doador; não executar no banco canônico nem importar seed/dados de teste. |
| Frontend e navegação FitHub | Mantido como referência, não montado no shell | Continuar com uma única navegação KOVIAN; portar apenas comportamentos e componentes necessários, depois de revisar acessibilidade e design system. |

## Lacunas prioritárias

### P0 — antes de tratar os fluxos como produção

1. Configurar e testar um provedor OIDC real ponta a ponta, incluindo callbacks, audience da API, mapeamento de identidade e membership/provisionamento de tenant.
2. A operação PATCH de edição de clientes já existe no controller e é usada pelo frontend live. Testes unitários cobrem edição tenant-scoped e bloqueio quando o cliente não pertence ao tenant; ainda é necessário manter essa evidência alinhada com a auditoria e executar a suíte integrada após mudanças.
3. Executar testes HTTP autenticados com PostgreSQL para confirmar isolamento entre dois tenants e negação de acesso cruzado em todos os endpoints tenant-scoped.
4. Confirmar a execução real do workflow no GitHub Actions. O workflow local contém serviço PostgreSQL e variáveis de teste, e a suíte agora falha em CI se a configuração do banco estiver ausente; ainda falta evidência de uma execução remota bem-sucedida.
5. Não ativar escrita financeira real antes de existir API de domínio financeiro, idempotência, autorização, auditoria e testes de reconciliação.

### P1 — completar as fatias compartilhadas

1. Paridade de estados de contratos/memberships e histórico, sem duplicar cobranças.
2. Testes concorrentes de agendamento, capacidade, lista de espera, check-in e cancelamento.
3. Definir contrato de notificações e entrega idempotente.
4. Definir contrato de analytics com fonte de dados canônica.
5. Definir storage multi-tenant e política de upload/retention.

### P2 — apenas se aprovadas para o produto

1. Reviews/feedback.
2. Integrações de e-mail e canais de notificação.
3. Funcionalidades Fitness excluídas do core, somente em produto vertical explicitamente aprovado.

## Validações executadas nesta auditoria

- Referência remota `origin/master` comparada com HEAD local: mesmo SHA `77552f1a58715875c57aab3fad700b99caf35af3`.
- Build de produção do frontend KOVIAN: aprovado (`npm run build` em `apps/web`).
- Testes Node de contratos e domínio: 23 aprovados, 0 falhas.
- A suíte API/PostgreSQL foi validada separadamente nesta sessão de trabalho: 42 testes aprovados, incluindo 9 testes de integração PostgreSQL e 5 migrações Flyway aplicadas em banco descartável.
- Não foi executada a suíte completa de 51 arquivos de teste do FitHub nesta auditoria.
- Não foi feito teste manual de navegador nem autenticação com um provedor OIDC real.
- Não foi realizada implantação.

## Próxima sequência recomendada

1. Resolver a lacuna de edição de cliente entre o contrato frontend e o controller.
2. Fortalecer testes de integração multi-tenant (dois tenants, permissões e tentativas de acesso cruzado).
3. Validar OIDC real e provisionamento/membership em ambiente de teste.
4. Completar a fatia de contratos e agenda com testes de ponta a ponta.
5. Criar a API financeira canônica com idempotência antes de conectar pagamentos.
6. Só então selecionar funcionalidades secundárias do FitHub para migração.

## Limites desta auditoria

Esta é uma auditoria estática de repositórios e uma validação local de build/testes do KOVIAN, não uma auditoria de segurança independente. “Presente” significa que foram encontrados arquivos/endpoints ou testes correspondentes; não significa paridade funcional total, disponibilidade em produção ou certificação de segurança.
