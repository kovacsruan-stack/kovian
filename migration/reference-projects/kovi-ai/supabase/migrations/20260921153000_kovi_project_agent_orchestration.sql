create table if not exists kovi.project_agent_assignments (
 id uuid primary key default gen_random_uuid(),
 project_id uuid not null references kovi.projects(id) on delete cascade,
 workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
 agent_id text not null,
 specialty text not null,
 phase text not null,
 status text not null default 'ASSIGNED' check(status in ('ASSIGNED','ACTIVE','BLOCKED','COMPLETED','CANCELLED')),
 priority integer not null default 100,
 input_artifact_id uuid references kovi.project_artifacts(id) on delete set null,
 output_artifact_id uuid references kovi.project_artifacts(id) on delete set null,
 metadata jsonb not null default '{}'::jsonb,
 assigned_by uuid references auth.users(id) on delete set null,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now()
);
create table if not exists kovi.project_orchestration_runs (
 id uuid primary key default gen_random_uuid(),
 project_id uuid not null references kovi.projects(id) on delete cascade,
 workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
 trigger_type text not null check(trigger_type in ('DISCOVERY','SPECIFICATION','PLANNING','BUILD','VERIFY','SECURITY','DELIVERY','MAINTENANCE')),
 status text not null default 'QUEUED' check(status in ('QUEUED','RUNNING','BLOCKED','SUCCEEDED','FAILED','CANCELLED')),
 current_phase text,
 active_agent_id text,
 input_artifact_ids jsonb not null default '[]'::jsonb,
 output_artifact_ids jsonb not null default '[]'::jsonb,
 execution_run_id uuid references kovi.project_execution_runs(id) on delete set null,
 error_summary text,
 created_at timestamptz not null default now(),
 started_at timestamptz,
 finished_at timestamptz,
 updated_at timestamptz not null default now()
);
create index if not exists idx_project_agent_assignments_project on kovi.project_agent_assignments(project_id,status,priority);
create index if not exists idx_project_orchestration_runs_project on kovi.project_orchestration_runs(project_id,created_at desc);
alter table kovi.project_agent_assignments enable row level security;
alter table kovi.project_orchestration_runs enable row level security;
create policy "project_agent_assignments_member_access" on kovi.project_agent_assignments for all to authenticated using (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_agent_assignments.workspace_id and wm.user_id=(select auth.uid()))) with check (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_agent_assignments.workspace_id and wm.user_id=(select auth.uid())));
create policy "project_orchestration_runs_member_access" on kovi.project_orchestration_runs for all to authenticated using (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_orchestration_runs.workspace_id and wm.user_id=(select auth.uid()))) with check (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_orchestration_runs.workspace_id and wm.user_id=(select auth.uid())));
revoke all on kovi.project_agent_assignments,kovi.project_orchestration_runs from authenticated;
