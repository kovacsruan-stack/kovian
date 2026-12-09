-- Runtime/worktree compatibility and evidence kind hardening.
alter table kovi.project_workspaces add column if not exists repository_id text;
alter table kovi.project_workspaces add column if not exists environment_name text;
alter table kovi.project_workspaces add column if not exists branch_name text;
alter table kovi.project_workspaces add column if not exists path text;
alter table kovi.project_workspaces add column if not exists updated_at timestamptz default now();
create unique index if not exists uq_project_workspaces_project_environment on kovi.project_workspaces(project_id,environment_name);

alter table kovi.project_evidence drop constraint if exists project_evidence_kind_check;
alter table kovi.project_evidence add constraint project_evidence_kind_check check(kind in ('COMMAND','BUILD','TEST','SECURITY','DIFF','ARTIFACT','DEPLOYMENT','ROLLBACK','APPROVAL','REVIEW','RUNTIME_EXECUTION'));
