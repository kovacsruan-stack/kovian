alter table kovi.autonomous_runs
  add column if not exists ai_attempts integer not null default 0;

alter table kovi.autonomous_runs
  drop constraint if exists autonomous_runs_ai_attempts_check;

alter table kovi.autonomous_runs
  add constraint autonomous_runs_ai_attempts_check
  check (ai_attempts >= 0);

create index if not exists autonomous_runs_created_at_ai_attempts_idx
  on kovi.autonomous_runs (created_at, ai_attempts);

create or replace function kovi.consume_autonomous_ai_attempt(
  p_run_id uuid,
  p_daily_budget integer
) returns boolean
language plpgsql
security invoker
set search_path = kovi, public
as $$
declare
  consumed integer;
begin
  if p_daily_budget <= 0 then
    return false;
  end if;

  perform pg_advisory_xact_lock(
    hashtext('kovi.autonomous.ai-budget:' || (current_date at time zone 'UTC')::text)
  );

  select coalesce(sum(ai_attempts), 0)
    into consumed
  from kovi.autonomous_runs
  where created_at >= date_trunc('day', now() at time zone 'UTC')
    and status <> 'CANCELLED';

  if consumed >= p_daily_budget then
    return false;
  end if;

  update kovi.autonomous_runs
     set ai_attempts = ai_attempts + 1,
         updated_at = now()
   where id = p_run_id
     and status not in ('SUCCEEDED', 'FAILED', 'BLOCKED', 'CANCELLED');

  return found;
end;
$$;

revoke all on function kovi.consume_autonomous_ai_attempt(uuid, integer) from public;
grant execute on function kovi.consume_autonomous_ai_attempt(uuid, integer) to service_role;
