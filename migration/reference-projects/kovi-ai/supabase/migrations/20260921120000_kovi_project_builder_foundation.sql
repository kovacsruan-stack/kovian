create schema if not exists kovi;

create table if not exists kovi.projects (
  id uuid primary key default gen_random_uuid(),
  workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
  owner_user_id uuid not null references auth.users(id) on delete restrict,
  name text not null check (char_length(name) between 1 and 200),
  slug text not null check (slug ~ '^[a-z0-9][a-z0-9-]{0,99}$'),
  client_name text check (client_name is null or char_length(client_name) <= 200),
  description text not null default '' check (char_length(description) <= 20000),
  status text not null default 'DISCOVERY' check (status in ('DISCOVERY','SPECIFICATION','PLANNING','APPROVAL','BUILDING','VERIFYING','PREVIEW','STAGING','RELEASED','PRODUCTION','MAINTENANCE','PAUSED','ARCHIVED','FAILED')),
  blueprint_id text,
  repository text,
  default_branch text,
  metadata jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique(workspace_id,slug)
);

create index if not exists projects_workspace_updated_idx on kovi.projects(workspace_id,updated_at desc);
create index if not exists projects_workspace_status_idx on kovi.projects(workspace_id,status,updated_at desc);

create table if not exists kovi.project_requirements (
  id uuid primary key default gen_random_uuid(),
  project_id uuid not null references kovi.projects(id) on delete cascade,
  workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
  created_by uuid not null references auth.users(id) on delete restrict,
  kind text not null check (kind in ('BUSINESS','FUNCTIONAL','NON_FUNCTIONAL','SECURITY','DATA','INTEGRATION','DEPLOYMENT')),
  title text not null check (char_length(title) between 1 and 300),
  description text not null check (char_length(description) between 1 and 20000),
  priority text not null default 'MEDIUM' check (priority in ('LOW','MEDIUM','HIGH','CRITICAL')),
  status text not null default 'DRAFT' check (status in ('DRAFT','ACCEPTED','IMPLEMENTED','REJECTED')),
  acceptance_criteria jsonb not null default '[]'::jsonb,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists project_requirements_scope_idx on kovi.project_requirements(project_id,created_at desc);

create table if not exists kovi.project_artifacts (
  id uuid primary key default gen_random_uuid(),
  project_id uuid not null references kovi.projects(id) on delete cascade,
  workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
  created_by uuid not null references auth.users(id) on delete restrict,
  kind text not null check (kind in ('REQUIREMENTS','SPECIFICATION','ARCHITECTURE','IMPLEMENTATION_PLAN','CHANGESET','VERIFICATION','SECURITY','APPROVAL','BUILD','DEPLOYMENT','RELEASE','DELIVERY','OTHER')),
  name text not null check (char_length(name) between 1 and 300),
  content jsonb not null default '{}'::jsonb,
  checksum text,
  version integer not null default 1 check (version > 0),
  created_at timestamptz not null default now()
);
create index if not exists project_artifacts_scope_idx on kovi.project_artifacts(project_id,kind,created_at desc);

create table if not exists kovi.project_environments (
  id uuid primary key default gen_random_uuid(),
  project_id uuid not null references kovi.projects(id) on delete cascade,
  workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
  name text not null check (name in ('DEVELOPMENT','PREVIEW','STAGING','PRODUCTION')),
  status text not null default 'NOT_CONFIGURED' check (status in ('NOT_CONFIGURED','READY','DEPLOYING','ACTIVE','FAILED','PAUSED')),
  repository text,
  branch text,
  deployment_url text,
  config jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique(project_id,name)
);
create index if not exists project_environments_scope_idx on kovi.project_environments(project_id,name);

create table if not exists kovi.project_releases (
  id uuid primary key default gen_random_uuid(),
  project_id uuid not null references kovi.projects(id) on delete cascade,
  workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
  created_by uuid not null references auth.users(id) on delete restrict,
  version text not null check (version ~ '^v[0-9]+\\.[0-9]+\\.[0-9]+(?:[-+][0-9A-Za-z.-]+)?$'),
  status text not null default 'DRAFT' check (status in ('DRAFT','APPROVED','DEPLOYING','DEPLOYED','ROLLED_BACK','FAILED')),
  commit_sha text,
  notes text not null default '' check (char_length(notes) <= 10000),
  metadata jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique(project_id,version)
);
create index if not exists project_releases_scope_idx on kovi.project_releases(project_id,created_at desc);

create table if not exists kovi.project_events (
  id uuid primary key default gen_random_uuid(),
  project_id uuid not null references kovi.projects(id) on delete cascade,
  workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
  user_id uuid references auth.users(id) on delete set null,
  event_type text not null check (char_length(event_type) between 1 and 120),
  from_status text,
  to_status text,
  payload jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);
create index if not exists project_events_scope_idx on kovi.project_events(project_id,created_at desc);

create table if not exists kovi.project_blueprints (
  id text primary key,
  name text not null,
  version text not null,
  category text not null,
  description text not null default '',
  capabilities jsonb not null default '[]'::jsonb,
  default_environments jsonb not null default '["DEVELOPMENT","PREVIEW","STAGING","PRODUCTION"]'::jsonb,
  enabled boolean not null default true,
  updated_at timestamptz not null default now()
);

alter table kovi.dev_tasks add column if not exists project_id uuid references kovi.projects(id) on delete set null;
create index if not exists dev_tasks_project_updated_idx on kovi.dev_tasks(project_id,updated_at desc);

alter table kovi.projects enable row level security;
alter table kovi.project_requirements enable row level security;
alter table kovi.project_artifacts enable row level security;
alter table kovi.project_environments enable row level security;
alter table kovi.project_releases enable row level security;
alter table kovi.project_events enable row level security;
alter table kovi.project_blueprints enable row level security;

drop policy if exists "projects_member_access" on kovi.projects;
create policy "projects_member_access" on kovi.projects for all to authenticated using (
  exists(select 1 from kovi.workspace_members wm where wm.workspace_id=projects.workspace_id and wm.user_id=(select auth.uid()))
) with check (
  exists(select 1 from kovi.workspace_members wm where wm.workspace_id=projects.workspace_id and wm.user_id=(select auth.uid()))
);

drop policy if exists "project_requirements_member_access" on kovi.project_requirements;
create policy "project_requirements_member_access" on kovi.project_requirements for all to authenticated using (
  exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_requirements.workspace_id and wm.user_id=(select auth.uid()))
) with check (
  exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_requirements.workspace_id and wm.user_id=(select auth.uid()))
);

drop policy if exists "project_artifacts_member_access" on kovi.project_artifacts;
create policy "project_artifacts_member_access" on kovi.project_artifacts for all to authenticated using (
  exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_artifacts.workspace_id and wm.user_id=(select auth.uid()))
) with check (
  exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_artifacts.workspace_id and wm.user_id=(select auth.uid()))
);

drop policy if exists "project_environments_member_access" on kovi.project_environments;
create policy "project_environments_member_access" on kovi.project_environments for all to authenticated using (
  exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_environments.workspace_id and wm.user_id=(select auth.uid()))
) with check (
  exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_environments.workspace_id and wm.user_id=(select auth.uid()))
);

drop policy if exists "project_releases_member_access" on kovi.project_releases;
create policy "project_releases_member_access" on kovi.project_releases for all to authenticated using (
  exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_releases.workspace_id and wm.user_id=(select auth.uid()))
) with check (
  exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_releases.workspace_id and wm.user_id=(select auth.uid()))
);

drop policy if exists "project_events_member_access" on kovi.project_events;
create policy "project_events_member_access" on kovi.project_events for all to authenticated using (
  exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_events.workspace_id and wm.user_id=(select auth.uid()))
) with check (
  exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_events.workspace_id and wm.user_id=(select auth.uid()))
);

drop policy if exists "project_blueprints_read_access" on kovi.project_blueprints;
create policy "project_blueprints_read_access" on kovi.project_blueprints for select to authenticated using (enabled=true);

revoke all on kovi.projects,kovi.project_requirements,kovi.project_artifacts,kovi.project_environments,kovi.project_releases,kovi.project_events,kovi.project_blueprints from authenticated;

insert into kovi.project_blueprints(id,name,version,category,description,capabilities) values
('saas.standard','SaaS Standard','1.0.0','saas','Multi-tenant web SaaS foundation with authentication, organizations, RBAC, API and audit.', '["authentication","organizations","rbac","api","audit","dashboard"]'::jsonb),
('fitness.platform','Fitness Platform','1.0.0','fitness','Fitness product foundation for trainers, students, training, progress and communication.', '["students","trainers","training","progress","communication","payments"]'::jsonb),
('finance.platform','Finance Platform','1.0.0','finance','Financial product foundation with accounts, transactions, reconciliation and reporting.', '["accounts","transactions","reconciliation","forecast","reports","audit"]'::jsonb),
('business.crm','Business CRM','1.0.0','business','CRM foundation with leads, customers, pipeline, tasks and analytics.', '["leads","customers","pipeline","tasks","analytics","automation"]'::jsonb)
on conflict (id) do update set name=excluded.name,version=excluded.version,category=excluded.category,description=excluded.description,capabilities=excluded.capabilities,enabled=true,updated_at=now();
