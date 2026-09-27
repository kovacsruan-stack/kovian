# KOVIAN Gestão — contratos de integração

Status: especificação inicial. Não representa integração ativa nem autoriza chamadas a serviços externos.

## Propriedade dos dados

- **KOVIAN Gestão:** matrícula operacional, turma, calendário, presença, cobrança e saldo a receber.
- **KOVIAN Fitness:** avaliação física, ficha de treino, exercícios, progresso e histórico de treinamento.
- **KOVIAN Finance:** contas, transações, conciliação e fluxo de caixa.
- **KOVI AI:** camada de consulta/orquestração autorizada; não é fonte canônica de dados de domínio.

Não compartilhar bancos entre produtos. Toda integração deve passar por API autenticada e autorização de escopo.

## Identificadores

- Preservar IDs canônicos do sistema proprietário.
- O vínculo do aluno no Gestão deve ser referenciado pelo `studentId` do Gestão; o ID do Fitness deve ser armazenado separadamente como `fitnessStudentId` quando a API de Fitness confirmar esse contrato.
- Nunca associar pessoas apenas pelo nome. Usar vínculo explícito e validado.
- Toda operação de integração deve carregar um `correlationId` e uma chave idempotente estável.

## Eventos propostos

### Gestão → Finance: cobrança recebida

Disparar somente quando o recebimento for confirmado no Gestão, nunca ao criar a cobrança.

Campos conceituais:
- `eventId`: identificador único do evento.
- `eventType`: `management.payment_received`.
- `occurredAt`: timestamp ISO-8601.
- `managementPaymentId`: ID canônico da cobrança no Gestão.
- `studentId`: ID do aluno no Gestão.
- `amountReceived`: valor efetivamente recebido, decimal em formato de string.
- `currency`: `BRL`.
- `receivedAt`: data efetiva do recebimento.
- `idempotencyKey`: `management-payment:{managementPaymentId}:receipt:{receiptId}`.

O Finance decide a conta de destino e cria a transação uma única vez. Não enviar o valor nominal da cobrança como recebido quando houve pagamento parcial. Estornos/correções devem ser eventos compensatórios, nunca edição silenciosa da transação original.

### Gestão ↔ Fitness: vínculo do aluno

- O Gestão mantém matrícula, turma e presença.
- O Fitness mantém avaliações, treino e evolução.
- Criar vínculo somente após confirmação explícita entre IDs canônicos.
- Sincronizar apenas dados mínimos necessários; não copiar prontuários, avaliações ou observações sensíveis para o Gestão.
- O contrato de autenticação, permissões e endpoints deve ser confirmado no código atual do Fitness antes de implementar o cliente.

### KOVI AI: consultas e ações

- Consultas devem respeitar a identidade e as permissões do usuário.
- Respostas financeiras e de frequência devem vir de APIs canônicas, com período e origem explícitos.
- Ações que alterem cobranças, matrículas, presença ou transações exigem confirmação e trilha de auditoria.
- Não enviar dados pessoais a provedores externos sem base, configuração e consentimento apropriados.

## Requisitos técnicos antes de ativar

1. Confirmar endpoints, schemas, autenticação e autorização no código de cada produto.
2. Definir armazenamento seguro de credenciais e rotação; nunca incluir tokens no frontend ou no repositório.
3. Implementar outbox/retry e idempotência no servidor.
4. Definir timeouts, tratamento de indisponibilidade e reconciliação de eventos pendentes.
5. Registrar auditoria sem incluir segredos ou dados pessoais desnecessários.
6. Testar com contas e dados isolados; não usar a base de produção para testes destrutivos.
7. Habilitar por feature flag e manter desligado até concluir QA.

## Bloqueios atuais

- Não há integração ativa neste módulo.
- Os endpoints e contratos de autenticação do Fitness e Finance precisam ser confirmados e alinhados.
- O backend do Gestão usa atualmente consultas limitadas; paginação e garantias transacionais devem ser resolvidas antes de depender de eventos financeiros em escala.
- Nenhuma credencial, segredo, conta de destino ou publicação foi configurada por esta especificação.
