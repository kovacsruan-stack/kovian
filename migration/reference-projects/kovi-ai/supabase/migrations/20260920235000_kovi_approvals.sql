create schema if not exists kovi;
create table if not exists kovi.approvals (
  id uuid primary key,
  workspace_id uuid not null,
  user_id uuid not null,
  operation text not null,
  input jsonb not null default '{}'::jsonb,
  risk text not null,
  status text not null check (status in ('PENDING','APPROVED','REJECTED','EXPIRED')),
  expires_at timestamptz not null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists approvals_scope_idx on kovi.approvals(workspace_id,user_id,status,expires_at);
