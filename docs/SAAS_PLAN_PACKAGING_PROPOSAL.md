# KOVIAN — proposta comercial dos planos

**Status:** proposta interna para validação. Não publicar como promessa de funcionalidades antes de confirmar disponibilidade e enforcement técnico.

## Preços de teste

| Plano | Preço mensal sugerido | Perfil | Limite proposto |
|---|---:|---|---|
| STARTER | R$ 49,90 | Autônomos e pequenos negócios | 2 usuários, 1 unidade |
| PRO | R$ 99,90 | Negócios em crescimento | 5 usuários, 2 unidades |
| BUSINESS | R$ 199,90 | Equipes e operações multiunidade | 15 usuários, 5 unidades |

Os preços são hipóteses de posicionamento, não uma média estatística garantida. Os limites também são hipóteses e devem ser testados com clientes.

## Empacotamento proposto

### STARTER
- Cadastro de clientes, histórico básico e catálogo de serviços.
- Agenda, cancelamento e reagendamento.
- Página pública de agendamento.
- Relatórios básicos e personalização visual simples.
- Suporte padrão.
- Sem franquia de IA incluída; sem automações avançadas.

### PRO
Tudo do STARTER, mais:
- CRM e histórico completo de atendimentos.
- Agenda por profissional, sala ou equipamento e lista de espera, quando implementados.
- Relatórios gerenciais e exportação.
- Automações básicas, permissões por função e uso limitado do Kovi AI.
- Recursos financeiros apenas quando o módulo correspondente estiver completo e validado.

### BUSINESS
Tudo do PRO, mais:
- Administração centralizada de até cinco unidades.
- Relatórios comparativos por unidade e profissional.
- Permissões avançadas, automações avançadas e franquia maior do Kovi AI.
- Branding ampliado, integrações via API quando disponíveis e suporte prioritário.
- Recursos financeiros avançados somente quando implementados, testados e documentados.

## Itens a cobrar à parte ou limitar
- Custos de WhatsApp/SMS e outros provedores de mensagens.
- Consumo extra de IA, com franquia e limites transparentes.
- Migração de dados e implantação assistida.
- Domínio próprio, integrações especiais e desenvolvimento sob medida.
- Usuários/unidades adicionais, caso o modelo de custo justifique.

## Guardrails
1. Não ativar estes planos até concluir testes de autorização multi-tenant, enforcement de limites no servidor, fluxo de checkout/webhook, cancelamento, faturas e migração.
2. Os limites de usuários, unidades e nível do balancete têm gates server-side implementados, mas exigem execução de integração PostgreSQL antes de serem considerados verificados. Demais campos `entitlements` seguem como metadados até serem ligados a endpoints reais.
3. Manter os planos inativos (`active = FALSE`) até aprovação comercial e operacional.
4. Separar cobrança da assinatura KOVIAN do financeiro operacional de cada cliente.
5. Não incluir custos variáveis ilimitados de IA ou mensagens em mensalidade fixa sem medição e limites.

## Plano de validação comercial
- Entrevistar 10–15 potenciais clientes dos segmentos iniciais: salões/barbearias, estética/spas e profissionais/estúdios de treinamento.
- Mostrar a tabela de planos sem induzir respostas; perguntar qual escolheriam, o que falta e qual preço considerariam justo.
- Testar interesse real por STARTER, PRO e BUSINESS, não apenas intenção verbal.
- Fazer piloto com 5–10 empresas e medir ativação, uso semanal, retenção, suporte e custo por tenant.
- Reavaliar após 20–30 clientes pagantes: conversão, churn, custo de infraestrutura, consumo de IA/mensagens, margem bruta e migração de plano.

## Critérios para aprovar lançamento
- Recursos apresentados no site existem e funcionam.
- Limites de usuários/unidades são aplicados no servidor, não apenas escondidos na interface.
- Checkout e webhook passam por testes em sandbox, incluindo notificações repetidas, falhas, cancelamento e divergência de valor/moeda.
- Custos variáveis e margem por plano foram calculados.
- Termos, política de cancelamento, privacidade, suporte e emissão fiscal foram revisados.

## Enforcement técnico adicionado (2026-10-14)
- Limite de usuários aplicado no backend ao criar e resgatar convites. Membros ativos/convites já existentes e convites pendentes não expirados reservam vagas; criação e resgate bloqueiam a linha do tenant para serializar concorrência.
- O plano FREE recebe limite proposto de 3 usuários na migração V19, evitando remover o limite quando uma assinatura é cancelada.
- O relatório avançado de balancete exige entitlement `reports=advanced`; planos sem esse nível recebem HTTP 403.
- A criação de recursos também valida o limite de unidades distintas a partir de `unit_name`; a linha do tenant é bloqueada durante a checagem para serializar criações concorrentes. Recursos sem unidade explícita contam como uma unidade padrão.
- Build e testes unitários da API passaram após as alterações; testes de contrato Node passaram. Os testes de integração que exigem PostgreSQL não foram executados nesta rodada, e a migração V19 não foi aplicada.
- Cotas de IA e níveis de automação ainda não foram ligados a serviços reais de IA/automação. Não anunciar essas franquias como disponíveis. Os planos pagos continuam inativos.
