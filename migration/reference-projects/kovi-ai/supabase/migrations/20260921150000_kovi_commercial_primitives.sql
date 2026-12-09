create table if not exists kovi.commercial_entitlements (
 id uuid primary key default gen_random_uuid(),
 workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
 subject_id uuid,
 stream_id text not null,
 entitlement_key text not null,
 status text not null default 'ACTIVE',
 quantity numeric not null default 1,
 limits jsonb not null default '{}'::jsonb,
 metadata jsonb not null default '{}'::jsonb,
 starts_at timestamptz not null default now(),
 expires_at timestamptz,
 created_by uuid references auth.users(id) on delete set null,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now(),
 unique(workspace_id,subject_id,stream_id,entitlement_key)
);
create table if not exists kovi.commercial_usage_events (
 id uuid primary key default gen_random_uuid(),
 workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
 subject_id uuid,
 stream_id text not null,
 meter text not null,
 quantity numeric not null default 1,
 unit text not null default 'unit',
 estimated_cost numeric,
 currency text,
 metadata jsonb not null default '{}'::jsonb,
 created_by uuid references auth.users(id) on delete set null,
 created_at timestamptz not null default now()
);create index if not exists commercial_entitlements_scope_idx on kovi.commercial_entitlements(workspace_id,stream_id,status);
create index if not exists commercial_usage_scope_idx on kovi.commercial_usage_events(workspace_id,stream_id,created_at desc);
create table if not exists kovi.commercial_revenue_events (
 id uuid primary key default gen_random_uuid(),
 workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
 subject_id uuid,
 stream_id text not null,
 event_type text not null,
 gross_amount numeric not null default 0,
 fee_amount numeric not null default 0,
 net_amount numeric generated always as (gross_amount-fee_amount) stored,
 currency char(3) not null,
 external_reference text,
 metadata jsonb not null default '{}'::jsonb,
 created_by uuid references auth.users(id) on delete set null,
 created_at timestamptz not null default now(),
 unique(workspace_id,external_reference)
);
create index if not exists commercial_revenue_scope_idx on kovi.commercial_revenue_events(workspace_id,stream_id,created_at desc);alter table kovi.commercial_entitlements enable row level security;
alter table kovi.commercial_usage_events enable row level security;
alter table kovi.commercial_revenue_events enable row level security;
drop policy if exists "commercial_entitlements_member_access" on kovi.commercial_entitlements;
create policy "commercial_entitlements_member_access" on kovi.commercial_entitlements for all to authenticated using (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=commercial_entitlements.workspace_id and wm.user_id=(select auth.uid()))) with check (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=commercial_entitlements.workspace_id and wm.user_id=(select auth.uid())));
drop policy if exists "commercial_usage_member_access" on kovi.commercial_usage_events;
create policy "commercial_usage_member_access" on kovi.commercial_usage_events for all to authenticated using (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=commercial_usage_events.workspace_id and wm.user_id=(select auth.uid()))) with check (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=commercial_usage_events.workspace_id and wm.user_id=(select auth.uid())));drop policy if exists "commercial_revenue_member_access" on kovi.commercial_revenue_events;
create policy "commercial_revenue_member_access" on kovi.commercial_revenue_events for all to authenticated using (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=commercial_revenue_events.workspace_id and wm.user_id=(select auth.uid()))) with check (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=commercial_revenue_events.workspace_id and wm.user_id=(select auth.uid())));
revoke all on kovi.commercial_entitlements,kovi.commercial_usage_events,kovi.commercial_revenue_events from authenticated;
