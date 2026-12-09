create table if not exists kovi.project_workspaces (
 id uuid primary key default gen_random_uuid(),
 project_id uuid not null references kovi.projects(id) on delete cascade,
 workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
 repository text,
 branch text,
 worktree_path text,
 state text not null default 'PROVISIONING' check(state in ('PROVISIONING','READY','LOCKED','BUSY','ARCHIVED','FAILED')),
 sandbox_id text,
 base_commit_sha text,
 metadata jsonb not null default '{}'::jsonb,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now()
);
create unique index if not exists uq_project_workspaces_project_branch on kovi.project_workspaces(project_id,branch);
create index if not exists idx_project_workspaces_state on kovi.project_workspaces(workspace_id,state,updated_at desc);
create table if not exists kovi.project_execution_runs (
 id uuid primary key default gen_random_uuid(),
 project_id uuid not null references kovi.projects(id) on delete cascade,
 workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
 environment_name text not null check(environment_name in ('DEVELOPMENT','PREVIEW','STAGING','PRODUCTION')),
 run_type text not null check(run_type in ('INSPECT','BUILD','VERIFY','SECURITY','PREVIEW','DEPLOY','ROLLBACK')),
 status text not null default 'QUEUED' check(status in ('QUEUED','RUNNING','SUCCEEDED','FAILED','CANCELLED','REQUIRES_APPROVAL')),
 command_summary text not null default '',
 commit_sha text,
 evidence_artifact_id uuid references kovi.project_artifacts(id) on delete set null,
 resource_usage jsonb not null default '{}'::jsonb,
 output_summary text,
 started_at timestamptz,
 finished_at timestamptz,
 created_at timestamptz not null default now()
);
create index if not exists idx_project_execution_runs_project on kovi.project_execution_runs(project_id,created_at desc);
create index if not exists idx_project_execution_runs_workspace_status on kovi.project_execution_runs(workspace_id,status,created_at desc);
alter table kovi.project_workspaces enable row level security;
alter table kovi.project_execution_runs enable row level security;
drop policy if exists "project_workspaces_member_access" on kovi.project_workspaces;
create policy "project_workspaces_member_access" on kovi.project_workspaces for all to authenticated using (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_workspaces.workspace_id and wm.user_id=(select auth.uid()))) with check (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_workspaces.workspace_id and wm.user_id=(select auth.uid())));
drop policy if exists "project_execution_runs_member_access" on kovi.project_execution_runs;
create policy "project_execution_runs_member_access" on kovi.project_execution_runs for all to authenticated using (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_execution_runs.workspace_id and wm.user_id=(select auth.uid()))) with check (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_execution_runs.workspace_id and wm.user_id=(select auth.uid())));
revoke all on kovi.project_workspaces,kovi.project_execution_runs from authenticated;
alter table kovi.project_execution_runs add column if not exists metadata jsonb not null default '{}'::jsonb;
alter table kovi.project_execution_runs add column if not exists updated_at timestamptz not null default now();
