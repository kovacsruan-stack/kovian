create unique index if not exists autonomous_runs_active_project_uidx
  on kovi.autonomous_runs (project_id)
  where status in ('QUEUED','RUNNING','VERIFYING','REPAIRING');

create unique index if not exists jobs_autonomous_active_run_uidx
  on kovi.jobs (type, ((payload->>'runId')))
  where type = 'autonomous.development'
    and status in ('QUEUED','RUNNING')
    and payload ? 'runId';