# KOVIAN: integração controlada

KOVIAN será uma única plataforma multi-tenant. FitHub é a base e referência; KOVIAN Fitness, Finance e Gestão são fontes de capacidades a consolidar, não aplicações separadas. Kovi AI é a camada inteligente embutida no workspace.

## Navegação canônica
1. Visão geral: indicadores reais, alertas e atividade recente.
2. Clientes: CRM, contatos, notas e ciclo de vida.
3. Agenda: atendimentos, sessões em grupo, capacidade, lista de espera e presença.
4. Serviços: catálogo, duração, preços e responsáveis.
5. Planos e contratos: assinaturas, vigência, renovação e direitos de uso. Não cria cobranças.
6. Financeiro: recebíveis, pagamentos, estornos e conciliação. O domínio Financeiro é a única fonte de verdade monetária.
7. Gestão: equipe, permissões, configurações, integrações, auditoria e marca branca, conforme o papel.

Não criar menus separados para Fitness, Finance, Gestão ou FitHub. Reutilizar páginas e componentes canônicos. Exibir somente a área selecionada, não todos os formulários ao mesmo tempo.

## Kovi AI integrado
Kovi AI não terá item de menu, chatbot separado nem botão global permanente. Será uma camada contextual dentro dos fluxos existentes, acionada onde a pergunta ou recomendação ajuda a tarefa atual. Cada chamada deve herdar o tenant e a identidade autenticada e ser autorizada novamente no servidor. Ferramentas explicitamente permitidas chamam APIs de domínio; o agente não acessa bancos diretamente nem escreve no ledger.

Ações que alteram dados, contratos ou dinheiro exigem prévia, confirmação explícita, idempotência e auditoria. Aplicar limites de custo/frequência, timeout e proteção de dados sensíveis. Até a orquestração e as ferramentas reais estarem conectadas, a interface deve dizer claramente que a IA ainda não está operacional; não simular respostas nem ações.

## Donos de domínio
- Identidade, tenant, papéis e auditoria: núcleo KOVIAN.
- Clientes e equipe: CRM/equipe canônicos; sem segundo sistema de usuários.
- Serviços e agenda: catálogo e agendamento canônicos, incluindo sessões em grupo e presença.
- Contratos: status, vigência e direitos de uso; nunca lança pagamento diretamente.
- Financeiro: transações, recebíveis, pagamentos, saldos, estornos e conciliação.
- Notificações, relatórios e integrações: serviços compartilhados tenant-scoped.
- Treinos, exercícios, planos nutricionais, medidas corporais e fotos de progresso ficam fora do núcleo genérico, salvo aprovação explícita de produto vertical.

## Critérios de integração
1. CRM: preservar PATCH de clientes e update de serviços; testar papéis, auditoria e isolamento entre dois tenants com PostgreSQL.
2. Agenda: testar conflitos concorrentes, capacidade, lista de espera, cancelamento e presença.
3. Contratos: testar estados e permissões sem criar lançamentos financeiros.
4. Financeiro: API tipada, idempotência, autorização, auditoria, estornos e reconciliação; proibir escrita direta no ledger por outros módulos.
5. Interface: uma navegação; apenas a área selecionada; busca escopada; estados distintos de carregamento, vazio, indisponível e erro; nenhum dado demo misturado com API real.
6. Kovi AI: ferramentas allowlisted, tipadas, auditadas e autorizadas no servidor; confirmação de ações consequentes; testes de acesso cruzado e prompt injection.
7. Produção: OIDC real, issuer/audience, provisionamento de tenant, CI com PostgreSQL, revisão de segurança, observabilidade, backup, rollback e QA de navegador.

## Estado observado em 2026-10-14
A API tem endpoints tenant-scoped para clientes, serviços, agendamentos, sessões, inscrições, contratos, branding, equipe e auditoria. O frontend autenticado carrega dados da API, mas anteriormente mostrava muitas áreas no mesmo fluxo de página. O controller de clientes já implementa PATCH e o frontend já o chama; não duplicar. A API financeira canônica e as ferramentas reais de Kovi AI ainda não estão conectadas. A interface autenticada tem navegação focada. O launcher e o painel flutuante do Kovi AI foram removidos para adotar IA contextual sem menu próprio.

Testes locais aprovados não equivalem a implantação em produção.

## Diretriz de produto: SaaS white label multi-segmento

O KOVIAN atende clínicas, spas, salões, estúdios e centros de treinamento a partir de um núcleo comum. A diferenciação deve vir de capabilities e extensões de domínio, não de aplicações duplicadas. Configuração por tenant: logotipo, nome, cores, domínio/subdomínio, idioma, moeda, fuso horário, unidades, políticas, catálogo, profissionais e recursos agendáveis.

Capacidades recomendadas:
- Núcleo comum: clientes, agenda, recursos, serviços, permissões, notificações, auditoria e relatórios.
- Spa/salão: cadeiras/salas, profissionais, duração, pacotes, depósitos, recorrência e comissões.
- Clínicas: especialidades, salas, formulários e controles adicionais para dados sensíveis. Prontuário clínico não deve ser presumido como escopo do MVP.
- Fitness/treinamento: turmas, capacidade, presença, planos e lista de espera; treinos e medidas corporais ficam em extensão opcional.
- SaaS Billing: assinatura e cobrança do KOVIAN separadas do financeiro que cada empresa usa para gerir o próprio negócio.

## Kovi AI contextual

Kovi AI é uma camada de inteligência transversal, não um módulo de navegação. Deve responder perguntas personalizadas com dados autorizados, período, moeda, fuso e fonte claros. Deve diferenciar fatos, estimativas e recomendações e admitir quando não há dados suficientes. Exemplos: ocupação e horários ociosos, clientes com frequência em queda, serviços mais rentáveis quando houver custos, variação de receita e proposta de organização da agenda.

A IA não deve inventar números, acessar banco diretamente, receber credenciais ou executar ações livres. Ferramentas allowlisted e tipadas chamam APIs oficiais. A autorização é revalidada no servidor. Escritas sensíveis exigem prévia, confirmação, idempotência e auditoria. Conteúdo de clientes/documentos é dado não confiável contra prompt injection. Respeitar minimização, retenção e controles de dados pessoais. Até as ferramentas estarem conectadas, não simular respostas nem afirmar que a IA está operacional.

## Roadmap recomendado

1. Fundação: inventário de funcionalidades e ownership por domínio; remover duplicações com testes de regressão.
2. Segurança multi-tenant: testar tenants e papéis distintos em todas as rotas, buscas, exports, cache, jobs e ferramentas de IA.
3. Agenda universal: recursos, disponibilidade, conflitos concorrentes, buffers, fusos, feriados, cancelamentos, lista de espera e reserva pública.
4. Financeiro canônico: recebíveis, despesas, pagamentos, estornos, taxas, comissões e conciliação, com idempotência. Separar o caixa dos clientes da cobrança SaaS do KOVIAN.
5. White label: onboarding, identidade visual, domínio verificado, limites de plano e feature flags sem substituir autorização.
6. Kovi AI: primeiro leitura de indicadores com proveniência; depois recomendações; por último ações confirmadas.
7. Verticais e integrações: adaptadores de pagamento/mensagens/calendários, extensões de segmento, testes de carga e recuperação.

## Sugestões de produto prioritárias

- Onboarding guiado que configura segmento, serviços, equipe, horários, política de cancelamento e marca em poucos passos.
- Página pública de agendamento com link compartilhável e, depois, domínio próprio.
- Lembretes e confirmação de presença com consentimento, opt-out e prevenção de mensagens duplicadas.
- Lista de espera e preenchimento de cancelamentos.
- Relatórios com definições consistentes, período comparável e atualização visível.
- Permissões por função e por ação, com auditoria de alterações.
- Planos SaaS com limites transparentes, período de teste e controle de consumo da IA.
- Importação/exportação com validação, trilha de auditoria e proteção contra duplicatas.
- Backups restauráveis, logs estruturados, monitoramento, suporte e procedimento de incidentes desde antes do lançamento.

## Critérios de aceitação adicionais

- Nenhum tenant acessa dados de outro, inclusive por IA, exportação, busca, cache ou tarefas assíncronas.
- Toda métrica de negócio tem definição, período e fonte reproduzíveis.
- Contrato não significa pagamento; previsão não significa receita recebida.
- Cada recurso aparece apenas quando habilitado e permitido.
- Domínio personalizado exige verificação de propriedade e TLS.
- Não declarar produção pronta sem OIDC real, testes de autorização, QA de navegador, backups testados e observabilidade.

## Especificação universal da plataforma

A especificação detalhada de segmentos, agenda universal, CRM/retencao, financeiro, billing SaaS separado, white label e Kovi AI contextual está em `docs/KOVIAN_UNIVERSAL_PLATFORM_SPEC.md`, com contrato verificável em `contracts/kovian-universal-platform-v1.json` e testes em `tests/kovian-universal-platform-contract.test.mjs`.

Esses artefatos estabelecem requisitos e gates, não significam que todas as capacidades já foram implementadas. Em particular, recursos agendáveis com conflitos transacionais, agendamento público, notificações automáticas, API financeira canônica, verificação de domínio personalizado e ferramentas reais do Kovi AI precisam ser implementados e testados antes de serem anunciados como disponíveis.