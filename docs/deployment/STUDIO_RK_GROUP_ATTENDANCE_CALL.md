# Chamada de presença e falta em turmas

## Acesso
Na área Agenda, abra a seção Turmas e sessões e selecione Abrir chamada na turma desejada.

## Operações disponíveis
- Marcação individual: cada aluno inscrito pode ser marcado como presente ou falta.
- Correção individual: enquanto a turma estiver agendada, é possível trocar ATTENDED por NO_SHOW ou vice-versa.
- Marcação em lote: Todos presentes altera os alunos ainda pendentes para presença; Pendentes como falta exige confirmação e registra falta somente para os pendentes.
- Encerramento: Encerrar chamada exige confirmação, transforma todos os alunos ainda pendentes em falta e conclui a sessão. Inscritos na lista de espera não são convertidos em falta.
- Após a conclusão da turma, a chamada fica somente para consulta. Os estados e eventos de auditoria permanecem persistidos.

## API
- POST /api/tenants/{tenantSlug}/sessions/{sessionId}/enrollments/{enrollmentId}/attendance — altera presença/falta de um aluno.
- POST /api/tenants/{tenantSlug}/sessions/{sessionId}/attendance — altera em lote os IDs informados, aceitando somente inscrições pendentes (BOOKED).
- POST /api/tenants/{tenantSlug}/sessions/{sessionId}/attendance/close — marca pendências como NO_SHOW e muda a sessão para COMPLETED.

Todas as operações exigem associação ativa e papel de agenda autorizado, escopo pelo tenant, bloqueio transacional da sessão (FOR UPDATE) e eventos de auditoria. As atualizações em lote rejeitam IDs repetidos, inscrições fora da turma e estados que não sejam pendentes. A migração existente V16 já permite NO_SHOW, portanto não foi necessária uma migration nova.

## Homologação manual
1. Criar uma turma de teste e inscrever pelo menos três alunos fictícios.
2. Marcar um aluno presente e outro como falta.
3. Corrigir um desses estados individualmente e confirmar a atualização no roster.
4. Aplicar Todos presentes ou Pendentes como falta e conferir o resumo.
5. Deixar um aluno pendente e encerrar a chamada; confirmar que ele vira falta e a turma fica concluída.
6. Reabrir a chamada e confirmar que o histórico permanece, sem permitir novas alterações depois da conclusão.
