-- KOVI AI security hardening: close tenant-data direct access through PostgREST.
-- The application uses the Supabase service role for persistence; authenticated clients
-- must never bypass workspace membership by querying these tables directly.

do $$
declare
  t text;
begin
  foreach t in array array[
    'jobs',
    'events',
    'approvals',
    'recommendations',
    'recommendation_events',
    'action_registry'
  ] loop
    if to_regclass('kovi.' || t) is not null then
      execute format('alter table kovi.%I enable row level security', t);
      execute format('drop policy if exists %I on kovi.%I', t || '_member_access', t);
      execute format(
        'create policy %I on kovi.%I for all to authenticated using (exists (select 1 from kovi.workspace_members wm where wm.workspace_id = %I.workspace_id and wm.user_id = (select auth.uid()))) with check (exists (select 1 from kovi.workspace_members wm where wm.workspace_id = %I.workspace_id and wm.user_id = (select auth.uid())))',
        t || '_member_access', t, t, t
      );
      execute format('revoke all on kovi.%I from authenticated', t);
    end if;
  end loop;
end $$;

-- Replay-protection material and domain-identity nonces are server-only.
do $$
declare
  t text;
begin
  foreach t in array array[
    'domain_identity_nonces'
  ] loop
    if to_regclass('kovi.' || t) is not null then
      execute format('alter table kovi.%I enable row level security', t);
      execute format('drop policy if exists %I on kovi.%I', t || '_no_direct_access', t);
      execute format('create policy %I on kovi.%I for all to authenticated using (false) with check (false)', t || '_no_direct_access', t);
      execute format('revoke all on kovi.%I from authenticated', t);
    end if;
  end loop;
end $$;

-- Memory is user/workspace data. If the table exists in the deployed schema,
-- enforce workspace membership without assuming a specific migration order.
do $$
begin
  if to_regclass('kovi.memories') is not null then
    alter table kovi.memories enable row level security;
    drop policy if exists memories_member_access on kovi.memories;
    create policy memories_member_access on kovi.memories
      for all to authenticated
      using (
        exists (
          select 1 from kovi.workspace_members wm
          where wm.workspace_id = memories.workspace_id
            and wm.user_id = (select auth.uid())
        )
      )
      with check (
        exists (
          select 1 from kovi.workspace_members wm
          where wm.workspace_id = memories.workspace_id
            and wm.user_id = (select auth.uid())
        )
      );
    revoke all on kovi.memories from authenticated;
  end if;
end $$;
