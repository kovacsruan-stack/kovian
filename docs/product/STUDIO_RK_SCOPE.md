# KOVIAN — escopo do piloto Studio RK

**Status:** proposta de escopo para revisão; não representa funcionalidades já implementadas nem autorização de produção.  
**Objetivo:** estabilizar o KOVIAN como sistema de gestão do Studio RK, sem incluir prescrição ou gestão de fichas de treino.

## Princípios

1. O Studio RK é o primeiro e único contexto de uso operacional deste piloto.
2. Preservar a arquitetura atual React/TypeScript, Spring Boot/Java 21 e PostgreSQL, integrando Supabase Auth como provedor de identidade após validação técnica.
3. O backend é a autoridade para autorização, membership, regras de negócio e acesso a dados.
4. Nenhuma migração, configuração hospedada, secret, deploy ou alteração de dados reais é feita como parte deste documento.
5. Toda capacidade é considerada pronta apenas depois de testes executados e evidência de persistência e autorização.

## Incluído no escopo

- Cadastro e gestão de alunos/clientes.
- Agenda, agendamentos e disponibilidade.
- Turmas, capacidade e lista de espera, quando aplicável à operação do Studio RK.
- Presença, faltas, reposições e créditos de reposição com histórico auditável.
- Catálogo de serviços e planos/contratos.
- Mensalidades, pagamentos, contas a receber, inadimplência e relatórios financeiros.
- Avaliações e histórico de acompanhamento não prescritivo.
- Relatórios de frequência, ocupação, faturamento e retenção.
- Comunicação e notificações operacionais, após configuração segura do canal de entrega.
- Usuários, papéis, permissões e trilha de auditoria.
- Exportação e tratamento de dados pessoais compatíveis com a LGPD.

## Explicitamente fora do escopo

- Fichas de treino.
- Montagem, prescrição ou periodização de exercícios.
- Biblioteca de exercícios ou vídeos demonstrativos.
- Planejamento de séries, repetições, cargas ou progressão de treinamento.
- Módulo nutricional.
- Comercialização do KOVIAN como SaaS para terceiros durante o piloto.

Avaliações podem registrar medidas ou evolução operacionalmente necessárias, mas não devem virar um sistema de prescrição de exercícios.

## Arquitetura-alvo

- **React + TypeScript:** interface e apresentação; sem tratar estado local como fonte de verdade para dados reais.
- **Supabase Auth:** identidade, sessão, recuperação de senha e emissão de JWT.
- **Spring Boot:** validação de JWT (assinatura, issuer, expiração e audience), membership, autorização, regras de negócio e APIs.
- **PostgreSQL:** persistência transacional, restrições e histórico.
- **RLS:** defesa em profundidade conforme o modelo real de acesso; não substitui a autorização do backend.
- **CI e observabilidade:** testes repetíveis, logs sanitizados, monitoramento e plano de recuperação.

## Ordem de implementação

### Fase 0 — auditoria e prontidão

- Aguardar o projeto Supabase terminar a inicialização.
- Inspecionar schema, extensões, migrations hospedadas, RLS, Auth, chaves publicáveis e Advisors em modo de leitura.
- Comparar o banco hospedado com as migrations versionadas do repositório.
- Registrar divergências antes de propor qualquer SQL.

### Fase 1 — identidade e autorização

- Integrar login, logout, refresh e recuperação de senha do frontend ao Supabase Auth.
- Validar tokens reais na API, incluindo issuer, assinatura, timestamps e audience.
- Resolver membership exclusivamente no backend.
- Cobrir token inválido/expirado, usuário sem membership e tentativas de acesso cruzado.

### Fase 2 — operação

- Conectar o frontend às APIs reais de alunos, serviços, agenda, turmas e presença.
- Validar conflitos, idempotência, capacidade, faltas e reposições.
- Eliminar fallback silencioso para dados de demonstração em modo real.

### Fase 3 — financeiro

- Definir contratos, mensalidades e estados de pagamento.
- Garantir idempotência, auditoria e reconciliação.
- Manter cobrança real desabilitada até testes, revisão e autorização específica.

### Fase 4 — qualidade e liberação gradual

- Executar testes unitários, integração com PostgreSQL descartável e browser E2E.
- Validar isolamento, autorização, migrations e recuperação de backup.
- Homologar com dados controlados e só liberar dados reais após aprovação explícita.

## Critérios mínimos de aceite

- Um usuário não acessa dados de outro usuário ou workspace alterando IDs.
- A API rejeita JWT inválido, expirado, com issuer incorreto ou audience incorreta.
- A interface não apresenta dados de demonstração como dados reais.
- Operações financeiras e de reposição são idempotentes e auditáveis.
- As migrations executam em banco descartável limpo e não são aplicadas ao banco hospedado sem revisão.
- Build, testes, segurança e fluxo de navegador têm resultados verificáveis.
- Há procedimento de backup, recuperação e rollback documentado.

## Bloqueios conhecidos em 2026-11-05

- O projeto Supabase foi solicitado para restauração e a API de gestão retornou `COMING_UP`; o PostgreSQL ainda não estava acessível durante a última auditoria.
- A listagem de migrations hospedadas retornou vazia, mas isso **não** comprova banco vazio; as consultas de tabelas/extensões falharam porque o banco estava indisponível.
- Os Advisors retornaram listas sem alertas nesse momento; isso não é um atestado de segurança enquanto a auditoria do banco não puder ser concluída.
- Não foram feitas alterações de schema, Auth, secrets, deploy ou dados reais.
- PRs de CI e runbook seguem propostas separadas; não presumir que estejam incorporadas em `main`.

## Regra de mudança de escopo

Qualquer nova área precisa ser aprovada explicitamente antes de entrar no backlog. Fichas de treino permanecem excluídas do produto.
