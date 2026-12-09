create table if not exists kovi.project_integration_grants (
 id uuid primary key default gen_random_uuid(),
 workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
 project_id uuid not null references kovi.projects(id) on delete cascade,
 integration_id text not null,
 scope text not null check(scope in ('PROJECT','ENVIRONMENT')),
 environment_name text check(environment_name is null or environment_name in ('DEVELOPMENT','PREVIEW','STAGING','PRODUCTION')),
 capabilities jsonb not null default '[]'::jsonb,
 operations jsonb not null default '[]'::jsonb,
 status text not null default 'PENDING' check(status in ('PENDING','ACTIVE','SUSPENDED','REVOKED','EXPIRED')),
 approval_id uuid references kovi.approvals(id) on delete set null,
 expires_at timestamptz,
 metadata jsonb not null default '{}'::jsonb,
 created_by uuid not null references auth.users(id) on delete restrict,
 created_at timestamptz not null default now(),
 updated_at timestamptz not null default now()
);
create unique index if not exists uq_project_integration_grant on kovi.project_integration_grants(project_id,integration_id,scope,coalesce(environment_name,''));
create index if not exists idx_project_integration_grants_scope on kovi.project_integration_grants(workspace_id,project_id,status);
alter table kovi.project_integration_grants enable row level security;
drop policy if exists "project_integration_grants_member_access" on kovi.project_integration_grants;
create policy "project_integration_grants_member_access" on kovi.project_integration_grants for all to authenticated using (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_integration_grants.workspace_id and wm.user_id=(select auth.uid()))) with check (exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_integration_grants.workspace_id and wm.user_id=(select auth.uid())));
revoke all on kovi.project_integration_grants from authenticated;