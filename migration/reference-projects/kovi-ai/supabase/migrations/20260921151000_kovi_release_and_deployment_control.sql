create table if not exists kovi.project_release_gates (
 id uuid primary key default gen_random_uuid(),
 project_id uuid not null references kovi.projects(id) on delete cascade,
 workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
 release_id uuid references kovi.project_releases(id) on delete cascade,
 gate_type text not null check(gate_type in ('BUILD','VERIFY','SECURITY','PREVIEW','STAGING','PRODUCTION')),
 status text not null default 'PENDING' check(status in ('PENDING','PASSED','FAILED','WAIVED','EXPIRED')),
 evidence_artifact_id uuid references kovi.project_artifacts(id) on delete set null,
 approval_id uuid references kovi.approvals(id) on delete set null,
 evaluated_by uuid references auth.users(id) on delete set null,
 evaluated_at timestamptz,
 notes text,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now()
);
create index if not exists idx_project_release_gates_release on kovi.project_release_gates(project_id,release_id,gate_type,status);
create table if not exists kovi.project_deployments (
 id uuid primary key default gen_random_uuid(),
 project_id uuid not null references kovi.projects(id) on delete cascade,
 workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
 release_id uuid references kovi.project_releases(id) on delete set null,
 environment_name text not null check(environment_name in ('PREVIEW','STAGING','PRODUCTION')),
 status text not null default 'REQUESTED' check(status in ('REQUESTED','APPROVED','RUNNING','SUCCEEDED','FAILED','ROLLED_BACK','CANCELLED')),
 deployment_url text,
 commit_sha text,
 execution_run_id uuid references kovi.project_execution_runs(id) on delete set null,
 previous_release_id uuid references kovi.project_releases(id) on delete set null,
 evidence_artifact_id uuid references kovi.project_artifacts(id) on delete set null,
 requested_by uuid references auth.users(id) on delete set null,
 approved_by uuid references auth.users(id) on delete set null,
 started_at timestamptz,
 finished_at timestamptz,
 metadata jsonb not null default '{}'::jsonb,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now()
);
create index if not exists idx_project_deployments_project_env on kovi.project_deployments(project_id,environment_name,created_at desc);
alter table kovi.project_release_gates enable row level security;
alter table kovi.project_deployments enable row level security;
create policy "project_release_gates_member_access" on kovi.project_release_gates for all to authenticated using (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_release_gates.workspace_id and wm.user_id=(select auth.uid()))) with check (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_release_gates.workspace_id and wm.user_id=(select auth.uid())));
create policy "project_deployments_member_access" on kovi.project_deployments for all to authenticated using (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_deployments.workspace_id and wm.user_id=(select auth.uid()))) with check (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_deployments.workspace_id and wm.user_id=(select auth.uid())));
revoke all on kovi.project_release_gates,kovi.project_deployments from authenticated;
