create table if not exists kovi.os_nodes (
 id uuid primary key default gen_random_uuid(),
 workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
 node_key text not null,
 display_name text not null,
 node_type text not null check(node_type in ('CLOUD','DESKTOP','LAPTOP','MOBILE','SERVER','VM','SANDBOX')),
 status text not null default 'REGISTERED' check(status in ('REGISTERED','ONLINE','DEGRADED','OFFLINE','REVOKED')),
 capabilities jsonb not null default '[]'::jsonb,
 resource_capacity jsonb not null default '{}'::jsonb,
 trust_state text not null default 'UNTRUSTED' check(trust_state in ('UNTRUSTED','PENDING','TRUSTED','SUSPENDED')),
 allowed_workloads jsonb not null default '[]'::jsonb,
 metadata jsonb not null default '{}'::jsonb,
 last_heartbeat_at timestamptz,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now(),
 unique(workspace_id,node_key)
);
create index if not exists idx_kovi_os_nodes_workspace_status on kovi.os_nodes(workspace_id,status);
create index if not exists idx_kovi_os_nodes_heartbeat on kovi.os_nodes(last_heartbeat_at);
alter table kovi.os_nodes enable row level security;
drop policy if exists os_nodes_member on kovi.os_nodes;
create policy os_nodes_member on kovi.os_nodes for all using (
 exists(select 1 from kovi.workspace_members wm where wm.workspace_id=os_nodes.workspace_id and wm.user_id=auth.uid())
) with check (
 exists(select 1 from kovi.workspace_members wm where wm.workspace_id=os_nodes.workspace_id and wm.user_id=auth.uid())
);
