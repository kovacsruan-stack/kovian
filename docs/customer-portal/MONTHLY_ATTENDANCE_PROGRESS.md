# Portal do aluno: presença e meta mensal

## Configuração do plano

Ao registrar um contrato em Contratos e planos, o gestor pode informar Meta de aulas por mês (1 a 500). O campo é opcional para preservar contratos antigos e planos sem limite mensal. A meta fica no próprio contrato e é apresentada ao cliente quando o contrato está ativo e cobre o mês consultado.

## O que o portal contabiliza

- Aulas individuais com agendamento em estado COMPLETED.
- Aulas em grupo com matrícula em estado ATTENDED.
- Faltas de aulas individuais (NO_SHOW) e em grupo (NO_SHOW) aparecem separadas e não aumentam a quantidade realizada.
- Cancelamentos, reservas pendentes e alunos em lista de espera não contam como presença.

O resumo usa o fuso horário configurado no perfil do estabelecimento para determinar o mês civil, e permite consultar meses anteriores. A API soma os dois domínios de atendimento sem duplicar registros: agendamentos individuais e matrículas de sessões em grupo são fontes separadas.

## Endpoint

GET /api/portal/{tenantSlug}/attendance?month=YYYY-MM

A autenticação é a mesma do portal (X-Kovian-Customer-Token ou JWT validado). O tenant e o cliente são resolvidos exclusivamente pelo vínculo autenticado, nunca recebidos como identificadores livres na query. A resposta inclui meta, realizadas, faltas, saldo até a meta, indicador de conclusão, fuso e registros do mês.

## Migration e implantação

A migration V32__membership_monthly_class_target_and_portal_attendance.sql adiciona a coluna opcional e índices parciais para consultas mensais de presença. Não é necessário preencher dados históricos; contratos existentes permanecem com meta NULL e o portal informa que a meta ainda não foi definida.
