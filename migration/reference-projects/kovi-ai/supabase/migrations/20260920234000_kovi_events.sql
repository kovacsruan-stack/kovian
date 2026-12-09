create schema if not exists kovi;
create table if not exists kovi.events (
  id uuid primary key,
  type text not null,
  version integer not null,
  occurred_at timestamptz not null,
  workspace_id uuid not null,
  actor_id uuid not null,
  correlation_id text not null,
  payload jsonb not null default '{}'::jsonb
);
create index if not exists events_workspace_occurred_idx on kovi.events(workspace_id,occurred_at desc);
create index if not exists events_type_occurred_idx on kovi.events(type,occurred_at desc);
