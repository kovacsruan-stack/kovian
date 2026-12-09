-- Prevent concurrent orchestration starts from creating multiple active runs for the same project.
create unique index if not exists uq_project_orchestration_active_run
  on kovi.project_orchestration_runs(project_id)
  where status in ('QUEUED','RUNNING','BLOCKED');

create index if not exists idx_project_agent_assignments_workspace_status
  on kovi.project_agent_assignments(workspace_id,status,updated_at desc);
