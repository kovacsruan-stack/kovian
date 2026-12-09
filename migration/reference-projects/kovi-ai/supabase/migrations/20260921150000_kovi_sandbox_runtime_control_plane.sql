create table if not exists kovi.sandbox_policies (
 id uuid primary key default gen_random_uuid(),
 project_id uuid not null references kovi.projects(id) on delete cascade,
 workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
 cpu_seconds integer not null default 120 check(cpu_seconds between 1 and 3600),
 memory_mb integer not null default 2048 check(memory_mb between 128 and 32768),
 disk_mb integer not null default 4096 check(disk_mb between 256 and 102400),
 timeout_seconds integer not null default 600 check(timeout_seconds between 1 and 3600),
 process_limit integer not null default 32 check(process_limit between 1 and 256),
 max_output_bytes integer not null default 1000000 check(max_output_bytes between 1024 and 10000000),
 network_mode text not null default 'DENY' check(network_mode in ('DENY','ALLOWLIST')),
 allowed_hosts jsonb not null default '[]'::jsonb,
 allowed_commands jsonb not null default '[]'::jsonb,
 filesystem_mode text not null default 'WORKSPACE_ONLY' check(filesystem_mode in ('WORKSPACE_ONLY','READ_ONLY','EPHEMERAL')),
 enabled boolean not null default true,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now(),
 unique(project_id)
);
create table if not exists kovi.sandbox_sessions (
 id uuid primary key default gen_random_uuid(),
 project_id uuid not null references kovi.projects(id) on delete cascade,
 workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
 execution_run_id uuid references kovi.project_execution_runs(id) on delete set null,
 sandbox_id text,
 state text not null default 'REQUESTED' check(state in ('REQUESTED','PROVISIONING','READY','RUNNING','STOPPING','SUCCEEDED','FAILED','EXPIRED','REVOKED')),
 base_commit_sha text,
 started_at timestamptz,
 finished_at timestamptz,
 exit_code integer,
 evidence_artifact_id uuid references kovi.project_artifacts(id) on delete set null,
 resource_usage jsonb not null default '{}'::jsonb,
 metadata jsonb not null default '{}'::jsonb,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now()
);
create index if not exists idx_sandbox_sessions_project on kovi.sandbox_sessions(project_id,created_at desc);
create index if not exists idx_sandbox_sessions_state on kovi.sandbox_sessions(workspace_id,state,updated_at desc);
alter table kovi.sandbox_policies enable row level security;
alter table kovi.sandbox_sessions enable row level security;
create policy "sandbox_policies_member_access" on kovi.sandbox_policies for all to authenticated using (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=sandbox_policies.workspace_id and wm.user_id=(select auth.uid()))) with check (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=sandbox_policies.workspace_id and wm.user_id=(select auth.uid())));
create policy "sandbox_sessions_member_access" on kovi.sandbox_sessions for all to authenticated using (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=sandbox_sessions.workspace_id and wm.user_id=(select auth.uid()))) with check (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=sandbox_sessions.workspace_id and wm.user_id=(select auth.uid())));
revoke all on kovi.sandbox_policies,kovi.sandbox_sessions from authenticated;
