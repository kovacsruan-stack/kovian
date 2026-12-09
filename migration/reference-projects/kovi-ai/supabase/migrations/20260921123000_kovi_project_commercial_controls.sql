create table if not exists kovi.project_billing_profiles (
  project_id uuid primary key references kovi.projects(id) on delete cascade,
  workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
  plan text not null default 'CUSTOM',
  billing_status text not null default 'NOT_CONFIGURED' check (billing_status in ('NOT_CONFIGURED','ACTIVE','PAUSED','CANCELLED')),
  currency text not null default 'USD' check (currency ~ '^[A-Z]{3}$'),
  spending_limit numeric(18,2),
  external_customer_ref text,
  metadata jsonb not null default '{}'::jsonb,
  updated_at timestamptz not null default now()
);
create index if not exists project_billing_workspace_idx on kovi.project_billing_profiles(workspace_id,billing_status);

create table if not exists kovi.project_usage_events (
  id uuid primary key default gen_random_uuid(),
  project_id uuid not null references kovi.projects(id) on delete cascade,
  workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
  user_id uuid references auth.users(id) on delete set null,
  kind text not null check (char_length(kind) between 1 and 120),
  quantity numeric(20,6) not null default 1,
  estimated_cost numeric(18,8),
  currency text check (currency is null or currency ~ '^[A-Z]{3}$'),
  metadata jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);
create index if not exists project_usage_scope_idx on kovi.project_usage_events(project_id,created_at desc);
create index if not exists project_usage_workspace_idx on kovi.project_usage_events(workspace_id,created_at desc);

create table if not exists kovi.project_execution_policies (
  project_id uuid primary key references kovi.projects(id) on delete cascade,
  workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
  cpu_seconds integer not null default 120 check (cpu_seconds between 1 and 3600),
  memory_mb integer not null default 2048 check (memory_mb between 128 and 32768),
  timeout_seconds integer not null default 600 check (timeout_seconds between 10 and 3600),
  process_limit integer not null default 64 check (process_limit between 1 and 512),
  max_output_bytes integer not null default 1000000 check (max_output_bytes between 1000 and 10000000),
  network_mode text not null default 'DENY' check (network_mode in ('DENY','ALLOWLIST')),
  allowed_hosts jsonb not null default '[]'::jsonb,
  secret_refs jsonb not null default '[]'::jsonb,
  enabled boolean not null default true,
  updated_at timestamptz not null default now()
);
create index if not exists project_execution_policy_workspace_idx on kovi.project_execution_policies(workspace_id);

alter table kovi.project_billing_profiles enable row level security;
alter table kovi.project_usage_events enable row level security;
alter table kovi.project_execution_policies enable row level security;

drop policy if exists "project_billing_member_access" on kovi.project_billing_profiles;
create policy "project_billing_member_access" on kovi.project_billing_profiles for all to authenticated using (
  exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_billing_profiles.workspace_id and wm.user_id=(select auth.uid()))
) with check (
  exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_billing_profiles.workspace_id and wm.user_id=(select auth.uid()))
);

drop policy if exists "project_usage_member_access" on kovi.project_usage_events;
create policy "project_usage_member_access" on kovi.project_usage_events for all to authenticated using (
  exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_usage_events.workspace_id and wm.user_id=(select auth.uid()))
) with check (
  exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_usage_events.workspace_id and wm.user_id=(select auth.uid()))
);

drop policy if exists "project_execution_policy_member_access" on kovi.project_execution_policies;
create policy "project_execution_policy_member_access" on kovi.project_execution_policies for all to authenticated using (
  exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_execution_policies.workspace_id and wm.user_id=(select auth.uid()))
) with check (
  exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_execution_policies.workspace_id and wm.user_id=(select auth.uid()))
);

revoke all on kovi.project_billing_profiles,kovi.project_usage_events,kovi.project_execution_policies from authenticated;
