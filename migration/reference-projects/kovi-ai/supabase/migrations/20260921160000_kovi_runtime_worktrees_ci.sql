create table if not exists kovi.project_ci_feedback (
  id uuid primary key default gen_random_uuid(),
  project_id uuid not null references kovi.projects(id) on delete cascade,
  workspace_id uuid not null references kovi.workspaces(id) on delete cascade,
  commit_sha text not null,
  provider text not null,
  check_name text not null,
  status text not null check(status in ('SUCCESS','FAILURE','CANCELLED','PENDING')),
  state text not null check(state in ('RECEIVED','ANALYZING','ACTIONABLE','IGNORED','RESOLVED')),
  summary text,
  details jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique(project_id,commit_sha,provider,check_name)
);
create index if not exists idx_kovi_project_ci_feedback_project on kovi.project_ci_feedback(project_id,created_at desc);
alter table kovi.project_ci_feedback enable row level security;
drop policy if exists project_ci_feedback_member on kovi.project_ci_feedback;
create policy project_ci_feedback_member on kovi.project_ci_feedback for all using (
  exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_ci_feedback.workspace_id and wm.user_id=auth.uid())
) with check (
  exists(select 1 from kovi.workspace_members wm where wm.workspace_id=project_ci_feedback.workspace_id and wm.user_id=auth.uid())
);

alter table kovi.project_workspaces add column if not exists branch_name text;
alter table kovi.project_workspaces add column if not exists path text;
alter table kovi.project_workspaces add column if not exists state text default 'REQUESTED';
alter table kovi.project_workspaces add column if not exists updated_at timestamptz default now();
