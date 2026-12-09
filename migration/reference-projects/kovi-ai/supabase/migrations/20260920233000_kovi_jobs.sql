create schema if not exists kovi;
create table if not exists kovi.jobs (
  id uuid primary key,
  type text not null,
  status text not null check (status in ('QUEUED','RUNNING','SUCCEEDED','FAILED','CANCELLED')),
  workspace_id uuid not null,
  user_id uuid not null,
  conversation_id uuid not null,
  request_id text not null,
  payload jsonb not null default '{}'::jsonb,
  result jsonb,
  error text,
  created_at timestamptz not null default now(),
  started_at timestamptz,
  finished_at timestamptz
);
create index if not exists jobs_workspace_created_idx on kovi.jobs(workspace_id,created_at desc);
create index if not exists jobs_status_created_idx on kovi.jobs(status,created_at asc);
