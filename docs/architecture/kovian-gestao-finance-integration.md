# KOVIAN Gestão + Finance — plano de integração

## Objetivo

Entregar um único produto chamado **KOVIAN Gestão**, com os módulos Operação e Financeiro na mesma experiência. O Finance continua sendo a fonte de verdade para contas, transações, cartões, orçamento, dívidas, patrimônio e previsões. O Gestão continua sendo a fonte de verdade para alunos, modalidades, aulas e pagamentos de mensalidades.

## Estado atual confirmado

- `products/kovian-gestao` é uma aplicação React/Vite com backend AppDeploy e autenticação Google administrativa.
- `products/kovian-finance` é apenas uma referência documental no monorepo; o código operacional está em `kovacsruan-stack/kovian-finance`.
- O Finance independente usa React Router e uma API própria com bearer token em `localStorage`.
- Portanto, não é seguro apenas copiar telas ou compartilhar o token do Gestão com a API Finance. Os mecanismos de autenticação e os backends são diferentes.

## Arquitetura alvo

1. **Um shell de produto**: marca, navegação, cabeçalho, responsividade e preferências compartilhadas.
2. **Módulos separados por domínio**: Gestão (alunos, modalidades, aulas, mensalidades) e Finance (contas, transações, cartões, orçamento, metas, dívidas, patrimônio, previsões e relatórios).
3. **Identidade unificada**: um provedor de sessão e um identificador estável de usuário/organização. Não reutilizar tokens de um serviço em outro sem validação explícita de audiência, emissor e permissões.
4. **Persistência sem duplicação**: o Finance mantém o livro financeiro; o Gestão mantém os registros operacionais. Eventos de mensalidade geram uma referência financeira idempotente, em vez de duplicar valores em duas tabelas.
5. **Vínculos explícitos**: cada recebimento financeiro originado de mensalidade deve guardar uma referência externa estável para o pagamento/aluno do Gestão, sem expor dados pessoais desnecessários.
6. **Migração gradual**: manter os aplicativos atuais disponíveis até que autenticação, leitura, escrita, reconciliação e recuperação de falhas sejam validadas.

## Contrato inicial: mensalidade → financeiro

Evento lógico `management.payment.paid`:

- `eventId`: identificador idempotente do evento
- `organizationId`: organização/estúdio
- `studentRef`: identificador interno do aluno, não o nome como chave
- `paymentRef`: identificador do pagamento no Gestão
- `amountMinor`: valor inteiro em centavos
- `currency`: código ISO 4217 (inicialmente BRL)
- `paidAt`: data/hora ISO 8601
- `description`: descrição curta para o extrato

O adaptador financeiro deve aceitar o evento uma única vez, registrar a transação e devolver o identificador financeiro. Repetições com o mesmo `eventId` não podem criar lançamentos duplicados. Cancelamentos/estornos devem ser eventos explícitos e auditáveis.

## Critérios de aceite antes de substituir os apps

- Uma sessão inicia e encerra os dois módulos.
- Usuário sem permissão não consegue ler nem escrever dados de outro usuário/organização.
- Criar/editar/excluir aluno e aula continua funcionando.
- Pagamentos de mensalidade geram lançamento financeiro idempotente.
- Estorno/cancelamento mantém trilha de auditoria.
- Contas, transações, cartões e previsões do Finance continuam acessíveis.
- Testes de API, integração e navegação passam; build de produção concluído.
- Nenhum dado de produção é migrado ou apagado sem backup e plano de rollback.

## Direção visual

Usar uma experiência de dashboard de gestão fitness: navegação lateral no desktop, navegação compacta no celular, hierarquia visual clara, cartões de indicadores, listas/tabelas responsivas e ações primárias consistentes. A referência FitHub é inspiração de organização e fluxo, não para copiar código, marca ou assets.

## Fora do escopo desta etapa

- Não remover a autenticação existente.
- Não publicar nem alterar produção.
- Não afirmar que os módulos já compartilham sessão ou banco.
- Não migrar dados reais antes dos critérios de aceite.
