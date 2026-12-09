create table if not exists kovi.pricing_quotes (
 id uuid primary key default gen_random_uuid(),
 workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
 project_id uuid references kovi.projects(id) on delete set null,
 created_by uuid not null references auth.users(id) on delete restrict,
 title text not null check (char_length(title) between 1 and 300),
 currency text not null default 'BRL' check (currency ~ '^[A-Z]{3}$'),
 model text not null check (model in ('FIXED','HOURLY','MILESTONE','SUBSCRIPTION','IMPLEMENTATION_SUPPORT','USAGE','HYBRID','RETAINER','MAINTENANCE','SAAS')),
 status text not null default 'DRAFT' check (status in ('DRAFT','PROPOSED','ACCEPTED','REJECTED','EXPIRED')),
 input jsonb not null default '{}'::jsonb,
 calculation jsonb not null default '{}'::jsonb,
 proposal jsonb,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now()
);
create table if not exists kovi.pricing_quote_lines (
 id uuid primary key default gen_random_uuid(),
 quote_id uuid not null references kovi.pricing_quotes(id) on delete cascade,
 workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
 name text not null check (char_length(name) between 1 and 200),
 hours numeric(12,2) not null default 0 check (hours >= 0),
 cost_rate numeric(18,2) not null default 0 check (cost_rate >= 0),
 bill_rate numeric(18,2) check (bill_rate is null or bill_rate >= 0),
 created_at timestamptz not null default now()
);
create index if not exists pricing_quotes_workspace_idx on kovi.pricing_quotes(workspace_id,updated_at desc);
create index if not exists pricing_quotes_project_idx on kovi.pricing_quotes(project_id,updated_at desc);
create index if not exists pricing_quote_lines_quote_idx on kovi.pricing_quote_lines(quote_id);
alter table kovi.pricing_quotes enable row level security;
alter table kovi.pricing_quote_lines enable row level security;
drop policy if exists "pricing_quotes_member_access" on kovi.pricing_quotes;
create policy "pricing_quotes_member_access" on kovi.pricing_quotes for all to authenticated using (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=pricing_quotes.workspace_id and wm.user_id=(select auth.uid()))) with check (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=pricing_quotes.workspace_id and wm.user_id=(select auth.uid())));
drop policy if exists "pricing_quote_lines_member_access" on kovi.pricing_quote_lines;
create policy "pricing_quote_lines_member_access" on kovi.pricing_quote_lines for all to authenticated using (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=pricing_quote_lines.workspace_id and wm.user_id=(select auth.uid()))) with check (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=pricing_quote_lines.workspace_id and wm.user_id=(select auth.uid())));
revoke all on kovi.pricing_quotes,kovi.pricing_quote_lines from authenticated;
