create table if not exists kovi.sandbox_runtime_providers (
  id uuid primary key default gen_random_uuid(),
  workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
  provider_id text not null,
  display_name text not null,
  enabled boolean not null default false,
  endpoint text,
  capabilities jsonb not null default '[]'::jsonb,
  health_state text not null default 'UNKNOWN' check(health_state in ('UNKNOWN','HEALTHY','DEGRADED','UNAVAILABLE')),
  last_health_check timestamptz,
  metadata jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique(workspace_id,provider_id)
);
create index if not exists idx_kovi_runtime_providers_workspace on kovi.sandbox_runtime_providers(workspace_id,enabled);
alter table kovi.sandbox_runtime_providers enable row level security;
drop policy if exists sandbox_runtime_providers_member on kovi.sandbox_runtime_providers;
create policy sandbox_runtime_providers_member on kovi.sandbox_runtime_providers for all using (
 exists(select 1 from kovi.workspace_members wm where wm.workspace_id=sandbox_runtime_providers.workspace_id and wm.user_id=auth.uid())
) with check (
 exists(select 1 from kovi.workspace_members wm where wm.workspace_id=sandbox_runtime_providers.workspace_id and wm.user_id=auth.uid())
);
