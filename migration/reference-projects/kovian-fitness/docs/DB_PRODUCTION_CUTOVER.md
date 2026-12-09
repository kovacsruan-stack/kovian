# FitHub — Cutover de banco para Flyway

## Objetivo

A produção atualmente mantém `ddl-auto: update` e Flyway desativado no perfil `prod` por causa do histórico inicial do schema. O projeto agora possui um perfil separado, `prod-flyway`, para fazer a transição de forma controlada.

## O que foi implementado

- `application-prod-flyway.yaml` usa Hibernate `validate`.
- Flyway fica habilitado nesse perfil.
- `baseline-on-migrate=false` evita criar uma falsa linha de base automaticamente.
- `clean-disabled=true` impede operações destrutivas de `clean` pelo Flyway.
- `V36__schema_integrity_guard.sql` verifica a presença das tabelas e colunas críticas antes de considerar o schema válido.

## Procedimento seguro

1. Fazer backup completo do PostgreSQL de produção.
2. Confirmar que o backup pode ser restaurado em uma instância separada.
3. Inspecionar `flyway_schema_history` em produção.
4. Confirmar que as migrations V1–V61 correspondem ao estado real do banco.
5. Se o banco foi criado originalmente por `ddl-auto:update` e não possui histórico Flyway confiável, não ativar `prod-flyway` ainda.
6. Criar a linha de base de forma controlada somente depois de validar que o schema atual corresponde às migrations.
7. Ativar o perfil `prod-flyway` em uma implantação controlada.
8. Confirmar que Flyway conclui sem erro e que Hibernate `validate` inicia normalmente.
9. Executar smoke test de login, alunos, turmas, agenda, reserva, cancelamento, financeiro, contratos, notificações e Aluno 360°.
10. Só depois considerar a produção definitivamente migrada para Flyway.

## Importante

O perfil `prod` existente não foi alterado para evitar uma quebra automática de produção. A ativação de `prod-flyway` deve acontecer somente depois da conferência do banco real e do backup/restore.

Não executar `flyway clean` em produção.

## Verificações SQL úteis

```sql
SELECT installed_rank, version, description, success, installed_on
FROM flyway_schema_history
ORDER BY installed_rank;
```

```sql
SELECT table_name
FROM information_schema.tables
WHERE table_schema = 'public'
ORDER BY table_name;
```

```sql
SELECT table_name, column_name, data_type
FROM information_schema.columns
WHERE table_schema = 'public'
  AND table_name IN (
    'payments',
    'training_sessions',
    'replacement_credits',
    'contracts'
  )
ORDER BY table_name, ordinal_position;
```

## Critério de conclusão

A migração só está concluída quando:

- backup foi realizado;
- restore foi testado;
- histórico Flyway foi reconciliado;
- V1–V61 executam/validam corretamente;
- Hibernate `validate` inicia sem divergências;
- smoke tests funcionam;
- produção deixa de depender de `ddl-auto:update`.
