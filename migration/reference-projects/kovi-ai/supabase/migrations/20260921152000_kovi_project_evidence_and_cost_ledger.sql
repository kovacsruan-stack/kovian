create table if not exists kovi.project_evidence (
 id uuid primary key default gen_random_uuid(),
 project_id uuid not null references kovi.projects(id) on delete cascade,
 workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
 execution_run_id uuid references kovi.project_execution_runs(id) on delete set null,
 kind text not null check(kind in ('COMMAND','BUILD','TEST','SECURITY','DIFF','ARTIFACT','DEPLOYMENT','ROLLBACK','APPROVAL','REVIEW')),
 uri text,
 checksum text,
 content_summary text,
 metadata jsonb not null default '{}'::jsonb,
 created_by uuid references auth.users(id) on delete set null,
 created_at timestamptz not null default now()
);
create table if not exists kovi.project_cost_ledger (
 id uuid primary key default gen_random_uuid(),
 project_id uuid not null references kovi.projects(id) on delete cascade,
 workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
 source text not null check(source in ('MODEL','SANDBOX','BUILD','HOSTING','DATABASE','STORAGE','INTEGRATION','HUMAN','OTHER')),
 quantity numeric(18,6) not null default 1,
 unit_cost numeric(18,6),
 estimated_cost numeric(18,6),
 actual_cost numeric(18,6),
 currency char(3) not null default 'USD',
 reference_id text,
 metadata jsonb not null default '{}'::jsonb,
 created_at timestamptz not null default now()
);
create index if not exists idx_project_evidence_project on kovi.project_evidence(project_id,created_at desc);
create index if not exists idx_project_cost_ledger_project on kovi.project_cost_ledger(project_id,created_at desc);
alter table kovi.project_evidence enable row level security;
alter table kovi.project_cost_ledger enable row level security;
create policy "project_evidence_member_access" on kovi.project_evidence for all to authenticated using (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_evidence.workspace_id and wm.user_id=(select auth.uid()))) with check (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_evidence.workspace_id and wm.user_id=(select auth.uid())));
create policy "project_cost_ledger_member_access" on kovi.project_cost_ledger for all to authenticated using (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_cost_ledger.workspace_id and wm.user_id=(select auth.uid()))) with check (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_cost_ledger.workspace_id and wm.user_id=(select auth.uid())));
revoke all on kovi.project_evidence,kovi.project_cost_ledger from authenticated;
