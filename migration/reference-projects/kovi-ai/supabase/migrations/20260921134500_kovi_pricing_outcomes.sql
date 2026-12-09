create table if not exists kovi.pricing_outcomes (
 id uuid primary key default gen_random_uuid(),
 quote_id uuid not null references kovi.pricing_quotes(id) on delete cascade,
 project_id uuid references kovi.projects(id) on delete set null,
 workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
 outcome jsonb not null default '{}'::jsonb,
 created_at timestamptz not null default now()
);
create index if not exists pricing_outcomes_workspace_idx on kovi.pricing_outcomes(workspace_id,created_at desc);
create index if not exists pricing_outcomes_project_idx on kovi.pricing_outcomes(project_id,created_at desc);
alter table kovi.pricing_outcomes enable row level security;
drop policy if exists "pricing_outcomes_member_access" on kovi.pricing_outcomes;
create policy "pricing_outcomes_member_access" on kovi.pricing_outcomes for all to authenticated using (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=pricing_outcomes.workspace_id and wm.user_id=(select auth.uid()))) with check (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=pricing_outcomes.workspace_id and wm.user_id=(select auth.uid())));
revoke all on kovi.pricing_outcomes from authenticated;
