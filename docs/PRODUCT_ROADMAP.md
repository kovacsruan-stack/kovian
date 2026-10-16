# Roadmap executável do KOVIAN SaaS

**Branch de trabalho:** `sync/google-studio-ui-updates-20261015`  
**Escopo:** produto SaaS KOVIAN para negócios de serviços, começando por personal trainers no Brasil.  
**Estimativa atual:** **39% concluído** (estimativa ponderada provisória; não representa prontidão para produção).  
**Validação:** GitHub Actions está bloqueado pelo limite de gastos da conta; compilação, suíte automatizada, migrações em banco e jornada ponta a ponta não estão confirmadas nesta revisão.

## Como calcular o percentual

**Recalibração documentada (2026-10-16):** a estimativa anterior ficou congelada em 35% porque a decomposição estava desatualizada. A revisão desta rodada corrige um erro importante: o portal do cliente já tem código integrado de convite, vinculação OIDC, perfil, consulta de agendamentos/créditos e revogação, então atribuir 0% a essa área não refletia o estado do repositório. A área recebe provisoriamente 25% de entrega (5 pontos percentuais ponderados), mantendo desconto significativo por entrega de convites por e-mail, contratos/faturas, fluxos de autosserviço e validação executável ainda ausentes. A soma passa a 39%. É uma estimativa de implementação em código, não uma aprovação de qualidade ou prontidão para produção; os testes continuam sem execução nesta sessão.

O percentual é uma estimativa ponderada da entrega funcional, não da quantidade de código. Uma capacidade só conta como concluída quando o caminho de uso está implementado e validado; arquivos, interfaces, mocks, configuração e documentação isolados contam como zero. Parcial significa que existe um caminho funcional limitado, mas falta uma parte importante ou validação de execução.

| Área do produto | Peso | Estimativa entregue | Contribuição |
|---|---:|---:|---:|
| Fluxo do personal trainer | 35% | 55% | 19,25 p.p. |
| Portal e identidade do cliente | 20% | 25% | 5 p.p. |
| Financeiro e pagamentos do negócio | 20% | 35% | 7 p.p. |
| White label e mercados | 10% | 35% | 3,5 p.p. |
| Kovi AI operacional | 10% | 20% | 2 p.p. |
| Segurança, operação e recuperação | 5% | 45% | 2,25 p.p. |
| **Total estimado recalibrado** | **100%** |  | **39%** |

O número deve subir somente com evidência verificável. Uma execução de teste bloqueada por orçamento não é teste aprovado. A estimativa não deve ser apresentada como selo de segurança, conformidade ou prontidão comercial.

## Entrega por etapas

### 1. Personal trainer — primeiro piloto

**Já existe parcialmente:** cadastro de clientes e serviços, agendamento avulso e ciclo de status, resumo mensal, ledger de créditos append-only, concessão manual, consulta de saldo/histórico e uso pela equipe ao confirmar uma aula de reposição; devolução manual e auditável após cancelamento (implementação de fonte; aguardando validação de execução).

**Falta para fechar o fluxo:**
- planos/pacotes de aulas e contratos vinculados a cliente;
- agenda recorrente e gestão de profissional/recursos;
- política por plano para prazo de cancelamento, faltas, validade e concessão/estorno de créditos;
- portal autenticado do cliente e relação segura entre conta e perfil do cliente;
- integração entre fatura, recebimento, baixa e reconciliação;
- teste ponta a ponta com tenant de teste e evidência persistida.

**Critério de aceite:** criar cliente e plano, agendar aulas recorrentes, registrar presença, cancelar uma aula conforme a política, ver o crédito correto, marcar reposição usando esse crédito, cobrar e consultar fatura, com cada evento auditável e sem duplicação ao repetir uma requisição.

### 2. Portal do cliente

- Convite e vinculação de conta a um único perfil de cliente, com recuperação e revogação de acesso.
- Cliente só vê seus próprios horários, presença, créditos e validade, contratos, faturas e pagamentos.
- Solicitações de cancelamento/reposição obedecem às regras configuradas e exibem o resultado antes da confirmação.
- Ações e documentos têm auditoria, proteção contra enumeração de IDs e testes de acesso cruzado entre clientes/tenants.

### 3. Financeiro e pagamentos

- Manter livros separados para a assinatura do KOVIAN, financeiro do negócio cliente e finanças pessoais do profissional.
- Vincular fatura e serviço/contrato; registrar pagamentos manuais e automatizados com chave idempotente.
- Processar webhooks assinados, repetição e fora de ordem; reconciliar estado do provedor antes de marcar fatura como paga.
- Cobrir reembolso, falha, chargeback, inadimplência, exportação e trilha de auditoria.
- Confirmar por região se o KOVIAN apenas integra um provedor escolhido pelo negócio ou se atua como plataforma de pagamentos; não ativar cobrança real sem testes e revisão.

### 4. White label e expansão geográfica

- Uma configuração validada por tenant para nome, logo, cores, domínio, fuso, idioma, moeda, país e recursos do plano.
- Mensagens e formatos localizados sem bifurcar código ou misturar moedas.
- Começar no Brasil. Liberar Europa e EUA só após validar pagamentos, impostos/documentos, suporte, privacidade, retenção e exportação em cada mercado.
- Oferecer presets de linguagem e fluxo para fitness e salão sem duplicar modelo de dados. Clínicas entram depois de revisão de dados sensíveis e controles específicos.

### 5. Kovi AI

- Primeira fase: respostas e resumos somente com dados que o usuário pode acessar; incluir período, fonte e tenant em cada resultado.
- Depois: sugestões de ação com prévia e confirmação humana.
- Cobrança, estorno, cancelamento, alteração contratual, concessão de crédito e envio de mensagens exigem autorização explícita e idempotência.
- Medir respostas corretas, fontes verificáveis, ações aprovadas/recusadas, custo por tarefa e reversões. Não usar dados entre tenants para respostas ou aprendizado.
- Nenhuma ação de IA deve declarar sucesso sem confirmar o resultado pela API.

### 6. Segurança, operação e qualidade

- Testes automatizados executados para autorização, isolamento entre tenants/clientes, repetição de requisição, transições inválidas e migrações.
- Teste E2E da jornada piloto em ambiente controlado; verificar logs, eventos de auditoria e evidências da alteração.
- Backups e restauração ensaiados, exportação e exclusão de dados, tratamento de falhas, limites de taxa e observabilidade.
- Resolver o bloqueio de gastos do GitHub Actions antes de usar CI como gate; até lá, não substituir execução por afirmações de aprovação.

## Ordem de trabalho recomendada

1. Corrigir e validar o contrato do ledger de reposição: crédito precisa poder ser aplicado ao agendamento da aula de reposição, com regras claras para cancelamento/estorno.
2. Entregar plano/pacote com saldo e política configurável e vincular às aulas.
3. Construir identidade e portal do cliente com isolamento testado no servidor.
4. Fechar fatura → pagamento → webhook → reconciliação em modo de teste.
5. Rodar a jornada real de ponta a ponta e registrar evidências.
6. Fechar white label/localização para Brasil; depois validar novos países.
7. Expandir Kovi AI com permissões graduais e avaliações.
8. Só então replicar o fluxo para salão e, após controles de dados sensíveis, clínicas.

## Regra de atualização

Ao completar uma etapa, registrar o commit da branch, arquivos, testes que realmente executaram, evidências obtidas, bloqueios e nova pontuação por área. Não aumentar o percentual por scaffold, texto ou checks que não foram executados. Não fazer merge, deploy ou ativar pagamentos reais como efeito automático deste roadmap.
