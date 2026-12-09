create table if not exists kovi.autonomous_runs (
 id uuid primary key default gen_random_uuid(),
 workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
 project_id uuid not null references kovi.projects(id) on delete cascade,
 user_id uuid not null references auth.users(id) on delete restrict,
 repository text not null,
 base_ref text not null,
 branch text not null,
 status text not null default 'QUEUED' check(status in ('QUEUED','RUNNING','VERIFYING','REPAIRING','SUCCEEDED','FAILED','BLOCKED','CANCELLED')),
 cycle integer not null default 0 check(cycle >= 0),
 max_cycles integer not null default 3 check(max_cycles between 1 and 10),
 commit_sha text,
 agent_execution_id text,
 last_error text,
 metadata jsonb not null default '{}'::jsonb,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now()
);
create index if not exists autonomous_runs_workspace_updated_idx on kovi.autonomous_runs(workspace_id,updated_at desc);
create index if not exists autonomous_runs_project_updated_idx on kovi.autonomous_runs(project_id,updated_at desc);
create unique index if not exists autonomous_runs_active_project_idx on kovi.autonomous_runs(project_id) where status in ('QUEUED','RUNNING','VERIFYING','REPAIRING');
alter table kovi.autonomous_runs enable row level security;
drop policy if exists "autonomous_runs_member_access" on kovi.autonomous_runs;
create policy "autonomous_runs_member_access" on kovi.autonomous_runs for all to authenticated using (
 exists(select 1 from kovi.workspace_members wm where wm.workspace_id=autonomous_runs.workspace_id and wm.user_id=(select auth.uid()))
) with check (
 exists(select 1 from kovi.workspace_members wm where wm.workspace_id=autonomous_runs.workspace_id and wm.user_id=(select auth.uid()))
);
revoke all on kovi.autonomous_runs from authenticated;
