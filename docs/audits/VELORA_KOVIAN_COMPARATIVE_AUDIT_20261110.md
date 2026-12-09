# Auditoria comparativa Velora x KOVIAN 2.0

**Data:** 10/11/2026  
**Repositório:** `D:\GitHub\kovian`  
**Branch / HEAD auditados:** `feat/kovian-private-windows-desktop` / `20296a22a1df`  
**Tipo:** auditoria estática e inspeção pública, somente leitura. Nenhuma funcionalidade foi alterada.

## 1. Escopo e limitações

- Velora: inspeção pública de `https://app.velorabrasil.com/`, `/auth` e da página pública de preços.
- A rota interna `/inicio` redireciona para autenticação. A tela pública apresenta login por e-mail e senha. Não foram fornecidas credenciais/sessão autorizada; portanto, não foi possível inspecionar o painel autenticado, os fluxos internos, nem homologar operações reais da Velora.
- KOVIAN: inspeção do checkout local, controladores, serviços, migrações SQL, contratos/documentação e testes existentes. Não foram executados testes nesta auditoria.
- Não houve escrita em banco, envio de WhatsApp, chamadas de mutação, deploy ou alteração de arquivos de produto. Este relatório é o único artefato criado.

## 2. O que a Velora declara publicamente

### Funcionalidades centrais
1. Cobrança no WhatsApp: lembretes 2 dias antes, no dia do vencimento e 3 dias depois, caso não haja pagamento. O texto público informa que o recebimento via Pix direto cai na chave do professor.
2. Agenda: horários fixos, aulas avulsas, presença e falta.
3. Confirmação de pagamento: quando o professor marca como pago, o aluno recebe confirmação pelo WhatsApp.

### Itens declarados como “em breve”
- Agendamento pelo aluno por link.
- Reposição com crédito marcada pelo aluno.
- Baixa automática dos pagamentos.
- Cartão do aluno cadastrado com o professor.

Esses quatro itens não devem ser considerados funcionalidades já disponíveis nem usados como critério de paridade atual sem validação autenticada.

### Oferta pública observada
- R$ 97,00/mês; teste de 14 dias sem cartão; alunos ilimitados.
- Plano fundador por convite: R$ 69,90/mês, preço mantido enquanto a assinatura permanecer ativa.
- Pix direto sem taxa da Velora.
- Tarifas de Asaas são apresentadas para um futuro/opt-in de pagamento integrado; não confundir com tarifa cobrada pela Velora.

## 3. Matriz de paridade observada no KOVIAN

| Capacidade de referência | Evidência no KOVIAN | Estado auditado |
|---|---|---|
| Cadastro central de alunos | Customer API, Student 360°, vínculos de responsáveis | Implementado; validar UX integrada |
| Agenda e aulas avulsas | Bookings, recursos, calendário operacional | Implementado em código |
| Horários fixos/turmas | ScheduledSessionController e sessões agendadas | Implementado em código |
| Presença e faltas | Check-in, chamada individual/em lote e fechamento da chamada | Implementado em código |
| Cobranças/recebimentos | CustomerPaymentController, charges e eventos auditáveis; financeiro gerencial separado | Parcial: lançamento e baixa manual existem |
| Lembretes WhatsApp sob demanda | WhatsAppAutomationService e endpoint de automação | Parcial: gera/enfileira mensagem por solicitação |
| Lembretes automáticos por vencimento (-2/0/+3) | Não foi localizado agendador que selecione cobranças por vencimento e gere as três etapas | Não implementado / não comprovado |
| Confirmação WhatsApp após baixa manual | A baixa manual registra pagamento e evento; não foi encontrado disparo conectado nesse fluxo | Não integrado |
| Envio real de WhatsApp | Outbox, EvolutionApiClient e worker agendado | Condicional; desabilitado por padrão |
| Agendamento pelo aluno por link | Booking público existe no KOVIAN | Capacidade existente, mas não faz parte das funções públicas atuais declaradas pela Velora |
| Reposição pelo aluno com crédito | Makeup Credit Ledger e fluxo de reposição | Capacidade existente no KOVIAN; homologação ponta a ponta não comprovada aqui |
| Baixa automática de pagamentos | Não comprovada no fluxo de cobrança de aluno | Não implementado / não homologado |
| Cartão cadastrado do aluno | Não comprovado | Não implementado / não homologado |

**Conclusão da matriz:** o KOVIAN cobre a base operacional da agenda e da presença. A lacuna de maior impacto para equivalência funcional está na orquestração financeira com WhatsApp: gerar lembretes nos marcos corretos, suprimir lembretes após pagamento e confirmar automaticamente a baixa manual ao aluno.

## 4. Achados técnicos do KOVIAN

### P1 — Cobrança e WhatsApp não estão fechando o ciclo
- `CustomerPaymentController.recordManualPayment` altera a cobrança para `PAID` e grava `customer_payment_events`.
- O método não chama `WhatsAppAutomationService` nem cria mensagem de confirmação.
- `WhatsAppAutomationService.schedulePaymentReminder` monta uma mensagem e a coloca na outbox, mas depende de chamada explícita.
- Não foi encontrado job que programe os marcos -2, 0 e +3 dias com base em vencimento e estado atual da cobrança.
- A entidade de contrato/membership não gera cobrança automaticamente: o próprio `MembershipController` documenta que criar contrato não cria pagamento nem altera o ledger financeiro.
- Consequência: os componentes existem isoladamente, mas o comportamento principal da Velora não está completo no fluxo integrado.

### P1 — Worker da outbox pode duplicar envio em execução multi-instância
- `WhatsAppOutboxService.processOutboxQueue` consulta itens PENDING e depois tenta mudar cada item para PROCESSING.
- A atualização usa `WHERE id = ? AND status = 'PENDING'`, mas o código não verifica se exatamente uma linha foi atualizada antes de enviar.
- Duas instâncias concorrentes podem selecionar o mesmo item; a segunda pode obter atualização zero e ainda assim prosseguir para o envio.
- Para o desktop local de instância única o risco é menor, mas o serviço e a arquitetura não devem presumir execução única se houver mais de uma instância.
- Recomendação: claim atômico (por exemplo, UPDATE ... WHERE ... RETURNING, ou SELECT FOR UPDATE SKIP LOCKED), lease/timeout de PROCESSING e teste concorrente. Manter idempotência também no limite do provedor quando disponível.

### P2 — Contratos, cobranças e limites de aulas são domínios separados
- Membership registra plano, vigência, preço e meta mensal opcional.
- Customer payment charges mantém cobranças manuais e eventos de recebimento.
- Financeiro gerencial mantém documentos/lançamentos.
- Makeup credits representam reposições e não devem ser reutilizados como saldo de pacote pré-pago.
- Falta comprovar uma ligação transacional entre contrato, competência/cobrança e eventual regra de aulas incluídas. Não criar saldo de pacote no frontend nem inferir que meta mensal é pacote pago.

### P2 — Outbox é confiável como estrutura, mas envio depende de configuração
- `kovian.whatsapp.evolution.send-enabled` tem default `false`.
- O worker retorna sem enviar quando envio está desabilitado ou cliente Evolution não está configurado.
- A fila persiste mensagens pendentes; isso não significa que o aluno recebeu a mensagem.
- A homologação precisa separar estados enfileirado, enviado pelo provedor e entregue/lido quando o provedor disponibilizar confirmação.

### P2 — Política de segurança e operação de WhatsApp precisa de homologação
- Há autenticação de webhook por headers e armazenamento persistente de instâncias, mensagens, outbox e eventos.
- A documentação de consolidação já registra pendência de substituir autenticação global compartilhada por segredo/assinatura verificável por instância, além de validar retries, opt-out, consentimento e observabilidade.
- Não habilitar envio real até comprovar segredo por instância, isolamento tenant, opt-out/consentimento, rate limit, tratamento de falhas e reconciliação de status.

## 5. Pontos fortes encontrados no KOVIAN

- Fonte canônica de aluno e Student 360°; evita cadastro paralelo.
- Agenda, turmas, chamadas e registro de faltas já possuem endpoints e persistência.
- Cobranças manuais possuem idempotência, eventos de auditoria, lock da cobrança e controle de tenant.
- Membership não finge liquidar pagamento; a separação explícita evita falsa confirmação bancária.
- Outbox de WhatsApp já possui persistência, idempotência por tenant, retries e configuração de envio desligada por padrão.
- Reposição por créditos possui domínio próprio; deve continuar separado de pacote pré-pago.
- A documentação de consolidação define o WhatsApp como canal, e o KOVIAN como fonte de verdade.

## 6. Recomendações priorizadas

1. **Fechar o ciclo de pagamento:** ao confirmar recebimento manual, gravar evento e enfileirar confirmação WhatsApp na mesma transação/outbox, com chave idempotente por cobrança/evento. Não enviar se a transação falhar.
2. **Criar o agendador de cobrança:** processar cobranças pendentes nos marcos -2, 0 e +3 dias, com timezone do Studio, deduplicação por cobrança+marco, supressão imediata após PAID/cancelada/estornada e janela de recuperação para falhas.
3. **Corrigir claim concorrente da outbox:** claim atômico, lease de processamento, retry seguro e teste com duas instâncias concorrentes.
4. **Conectar Membership a Finance sem duplicar fontes:** definir regra comercial e ciclo de competência; criar cobrança apenas por comando de domínio transacional e preservar ledger/auditoria. Não confundir contrato, meta mensal, créditos de reposição e pacote pré-pago.
5. **Homologar canal WhatsApp:** instância por tenant, segredo por instância, consentimento/opt-out, templates, delivery receipts, dead-letter e painel de falhas.
6. **Homologação comparativa autenticada:** obter acesso autorizado à conta Velora ou gravações/capturas dos fluxos internos; mapear cada tela, regra, estado e exceção antes de declarar paridade.

## 7. Parecer final

- **Velora:** referência pública de produto identificada; auditoria interna incompleta por ausência de sessão autenticada. Não há evidência suficiente para afirmar como funcionam internamente os detalhes de agenda, regras de cobrança, exceções e estados de pagamento.
- **KOVIAN:** base de domínio e operação significativamente mais ampla, mas paridade com o núcleo público da Velora ainda é parcial. A principal lacuna não é criar mais telas: é integrar cobrança, vencimento, WhatsApp e confirmação de recebimento com consistência transacional.
- **Prioridade recomendada:** concluir o ciclo financeiro/WhatsApp antes de ampliar funcionalidades exclusivas do KOVIAN. Preservar o restante do produto e não alterar integrações externas sem autorização.
- **Percentual de paridade:** não atribuído nesta auditoria. Sem acesso autenticado à Velora e sem teste ponta a ponta comparável, um número seria precisão artificial.

## 8. Integridade do repositório e limites desta auditoria

- Branch: `feat/kovian-private-windows-desktop`.
- HEAD: `20296a22a1df`.
- Antes da auditoria: 75 arquivos tracked modificados, 196 untracked, 0 staged; árvore de trabalho já estava muito alterada.
- Nenhum arquivo de produto foi modificado. Nenhum teste foi executado nesta rodada.
- Nenhum commit, push, merge, deploy, migração, instalação ou envio real de WhatsApp foi realizado.


---

## 9. Implementação posterior à auditoria — 10/11/2026

Foi iniciada a correção das lacunas P1 sem ativar cobranças online nem alterar as funcionalidades independentes do KOVIAN:

- Agendador de lembretes de cobrança nos marcos D-2, vencimento e D+3, com timezone do workspace e idempotência por cobrança/marco.
- Confirmação WhatsApp enfileirada na mesma transação da baixa manual.
- Claim do worker corrigido para não enviar item cuja reserva concorrente falhou.
- Testes focados adicionados para os novos contratos.

**Validação posterior:** backend Maven 314 testes (0 falhas, 0 erros, 4 ignorados); build frontend aprovado; Node 406/406; contratos da plataforma aprovados; diff check aprovado.

**Ainda não entregue:** agendamento por link totalmente self-service no fluxo privado, reposição com consumo atômico de crédito pelo aluno, liquidação automática via provedor (Asaas) e cadastro de cartão tokenizado. Esses itens continuam como trabalho pendente e dependem de regras operacionais e credenciais/homologação do provedor. O envio real do WhatsApp continua desativado por padrão.

Não foi executada migração, não foi enviado WhatsApp real e não foi criado release/instalador.


## 10. Portal do aluno — correção de consistência (10/11/2026)

A inspeção do fluxo confirmou uma diferença importante entre interface e backend: `POST /api/portal/{tenantSlug}/bookings` cria registros `PENDING`. O frontend da reposição tratava a resposta como confirmação, reduzia o saldo somente em memória e gerava convite de calendário como `CONFIRMED`. Isso não representava consumo real do ledger nem reserva confirmada. A interface foi corrigida para manter o saldo, comunicar estado pendente e só exportar evento confirmado se o backend efetivamente retornar `CONFIRMED`.

Também foi removida a simulação de cancelamento no dashboard do aluno: não havia endpoint de cancelamento do portal, mas o frontend alterava o status local e fabricava crédito. Agora a interface informa a indisponibilidade e orienta contato com o estabelecimento. Foi criado teste de regressão no contrato do portal.

**Estado após correção:** reduzido o risco de inconsistência visual/financeira. Agendamento com confirmação real, consumo atômico de crédito e cancelamento self-service continuam pendentes de implementação server-side. Não houve alteração de banco ou migração.


## 11. Autoagendamento autenticado — idempotência e concorrência (10/11/2026)

O fluxo de solicitação pelo portal autenticado foi endurecido sem reativar a superfície pública anônima. Agora cada tentativa tem chave de idempotência persistida na coluna já existente `bookings.idempotency_key`, replay validado por payload, conflito HTTP 409 em reutilização divergente e serialização por bloqueio da linha do cliente antes da verificação de sobreposição. Frontend normaliza a tentativa e reutiliza a chave após falha transitória; tanto agendamento comum quanto pedido de reposição usam o mesmo contrato.

O pedido continua `PENDING`, por desenho: o aluno ainda não consome crédito nem obtém confirmação de vaga. A confirmação final de disponibilidade depende do fluxo staff e das regras de agenda/recursos. Não declarar self-booking completo. Não foi adicionada migração.


### Validação de código e contratos (10/11/2026)

A suíte Maven padrão foi concluída com 314 testes, 0 falhas, 0 erros e 4 ignorados. Frontend: 408/408 testes; build TypeScript/Vite aprovado; contratos do portal 17/17; contratos da plataforma aprovados (2 produtos, 5 contratos, 33 módulos). `git diff --check` aprovado. A execução separada do roteiro de integração PostgreSQL encontrou um erro preexistente de homologação: o teste `TenantRlsPostgresIntegrationTest` espera criar preview de mutação para capability MFIT read-only, bloqueado corretamente pela política de segurança. O bloqueio foi preservado e o teste de integração permanece pendente de alinhamento com o contrato read-only, não de enfraquecimento da segurança.
