create table if not exists kovi.builder_components (
  id text primary key,
  name text not null,
  version text not null,
  category text not null,
  description text not null default '',
  capabilities jsonb not null default '[]'::jsonb,
  compatibility jsonb not null default '{}'::jsonb,
  source_type text not null default 'KOVIAN' check (source_type in ('KOVIAN','CUSTOM','PARTNER')),
  enabled boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists kovi.project_component_bindings (
  project_id uuid not null references kovi.projects(id) on delete cascade,
  component_id text not null references kovi.builder_components(id) on delete restrict,
  component_version text not null,
  config jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now(),
  primary key(project_id,component_id)
);

alter table kovi.builder_components enable row level security;
alter table kovi.project_component_bindings enable row level security;

drop policy if exists "builder_components_read_access" on kovi.builder_components;
create policy "builder_components_read_access" on kovi.builder_components for select to authenticated using (enabled=true);

drop policy if exists "project_component_bindings_member_access" on kovi.project_component_bindings;
create policy "project_component_bindings_member_access" on kovi.project_component_bindings for all to authenticated using (
  exists(select 1 from kovi.projects p join kovi.workspace_members wm on wm.workspace_id=p.workspace_id where p.id=project_component_bindings.project_id and wm.user_id=(select auth.uid()))
) with check (
  exists(select 1 from kovi.projects p join kovi.workspace_members wm on wm.workspace_id=p.workspace_id where p.id=project_component_bindings.project_id and wm.user_id=(select auth.uid()))
);

revoke all on kovi.builder_components,kovi.project_component_bindings from authenticated;

insert into kovi.builder_components(id,name,version,category,description,capabilities,compatibility) values
('auth.standard','Authentication Standard','1.0.0','identity','Governed authentication foundation.','["authentication","sessions","recovery"]'::jsonb,'{"web":true,"api":true}'::jsonb),
('rbac.standard','RBAC Standard','1.0.0','security','Workspace and role-based authorization foundation.','["rbac","permissions","audit"]'::jsonb,'{"web":true,"api":true}'::jsonb),
('audit.standard','Audit Standard','1.0.0','observability','Structured audit trail foundation.','["audit","correlation","evidence"]'::jsonb,'{"web":true,"api":true}'::jsonb),
('dashboard.standard','Dashboard Standard','1.0.0','ui','Responsive dashboard foundation.','["dashboard","responsive","accessibility"]'::jsonb,'{"web":true}'::jsonb)
on conflict (id) do update set name=excluded.name,version=excluded.version,category=excluded.category,description=excluded.description,capabilities=excluded.capabilities,compatibility=excluded.compatibility,enabled=true,updated_at=now();
