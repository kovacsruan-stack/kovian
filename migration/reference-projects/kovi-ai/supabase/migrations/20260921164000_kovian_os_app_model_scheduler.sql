create table if not exists kovi.os_app_manifests (
 id uuid primary key default gen_random_uuid(),
 workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
 app_id text not null,
 version text not null,
 display_name text not null,
 description text not null default '',
 capabilities jsonb not null default '[]'::jsonb,
 permissions jsonb not null default '[]'::jsonb,
 agent_capabilities jsonb not null default '[]'::jsonb,
 status text not null default 'DRAFT' check(status in ('DRAFT','ACTIVE','SUSPENDED','REVOKED')),
 metadata jsonb not null default '{}'::jsonb,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now(),
 unique(workspace_id,app_id,version)
);
create table if not exists kovi.os_workload_requests (
 id uuid primary key default gen_random_uuid(),
 workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
 project_id uuid references kovi.projects(id) on delete set null,
 requested_by uuid not null,
 workload_type text not null,
 required_capabilities jsonb not null default '[]'::jsonb,
 preferred_node_type text,
 policy jsonb not null default '{}'::jsonb,
 status text not null default 'QUEUED' check(status in ('QUEUED','ASSIGNED','RUNNING','SUCCEEDED','FAILED','CANCELLED')),
 node_id uuid references kovi.os_nodes(id) on delete set null,
 result jsonb,
 created_at timestamptz not null default now(),
 assigned_at timestamptz,
 finished_at timestamptz
);
create index if not exists idx_kovi_os_workloads_queue on kovi.os_workload_requests(workspace_id,status,created_at);
create index if not exists idx_kovi_os_workloads_node on kovi.os_workload_requests(node_id,status);
alter table kovi.os_app_manifests enable row level security;
alter table kovi.os_workload_requests enable row level security;
drop policy if exists os_app_manifests_member on kovi.os_app_manifests;
create policy os_app_manifests_member on kovi.os_app_manifests for all using (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=os_app_manifests.workspace_id and wm.user_id=auth.uid())) with check (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=os_app_manifests.workspace_id and wm.user_id=auth.uid()));
drop policy if exists os_workload_requests_member on kovi.os_workload_requests;
create policy os_workload_requests_member on kovi.os_workload_requests for all using (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=os_workload_requests.workspace_id and wm.user_id=auth.uid())) with check (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=os_workload_requests.workspace_id and wm.user_id=auth.uid()));
