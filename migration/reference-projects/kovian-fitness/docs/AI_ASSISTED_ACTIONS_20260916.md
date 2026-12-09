# Ações assistidas de IA

As ações assistidas do Aluno 360° são protegidas por papel e vínculo operacional. O backend permanece como autoridade para qualquer execução.

## Regra operacional

IA sugere → usuário autorizado revisa → backend valida → resultado é retornado.

Nesta etapa, nenhuma ação altera matrícula, sessão, financeiro ou comunicação externa. Os endpoints de execução são deliberadamente reversíveis/sem efeito externo até que cada fluxo de domínio tenha contrato transacional próprio.

## Endpoint

`POST /api/v1/ai/students/{client-id}/actions/{code}/execute`

Papéis: `TRAINER` e `ADMIN`.

Para `TRAINER`, o aluno precisa estar vinculado a uma sessão do treinador. Ações desconhecidas são rejeitadas e não produzem alteração.

## Observabilidade

As execuções são contabilizadas em `fithub.ai.assisted_actions` por código e status. Não registrar prompts, segredos ou conteúdo do aluno nas métricas.
