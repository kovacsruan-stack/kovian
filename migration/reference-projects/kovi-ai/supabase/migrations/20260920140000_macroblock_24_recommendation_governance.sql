-- KOVI AI Macroblock 24: Recommendation lifecycle and Action Registry.
create extension if not exists pgcrypto;

create table if not exists kovi.recommendations (
  id uuid primary key default gen_random_uuid(),
  workspace_id uuid not null,
  conversation_id uuid not null,
  user_id uuid not null,
  type varchar(120) not null,
  title varchar(240) not null,
  summary text not null,
  severity varchar(20) not null check (severity in ('LOW','MEDIUM','HIGH','CRITICAL')),
  evidence jsonb not null default '[]'::jsonb,
  action jsonb,
  status varchar(30) not null default 'PROPOSED' check (status in ('DRAFT','PROPOSED','UNDER_REVIEW','APPROVED','REJECTED','EXPIRED','CANCELLED','EXECUTED')),
  idempotency_key varchar(200),
  expires_at timestamptz,
  approved_by uuid,
  approved_at timestamptz,
  executed_at timestamptz,
  decision_reason text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (workspace_id,idempotency_key)
);

create index if not exists idx_kovi_recommendations_workspace_status on kovi.recommendations(workspace_id,status,created_at desc);
create index if not exists idx_kovi_recommendations_workspace_user on kovi.recommendations(workspace_id,user_id,created_at desc);
create index if not exists idx_kovi_recommendations_expiry on kovi.recommendations(status,expires_at);

create table if not exists kovi.recommendation_events (
  id uuid primary key default gen_random_uuid(),
  workspace_id uuid not null,
  recommendation_id uuid not null references kovi.recommendations(id) on delete cascade,
  user_id uuid not null,
  from_status varchar(30),
  to_status varchar(30) not null,
  reason text,
  metadata jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);
create index if not exists idx_kovi_recommendation_events_recommendation on kovi.recommendation_events(recommendation_id,created_at desc);

create table if not exists kovi.action_registry (
  id uuid primary key default gen_random_uuid(),
  workspace_id uuid not null,
  recommendation_id uuid not null references kovi.recommendations(id) on delete restrict,
  user_id uuid not null,
  conversation_id uuid not null,
  tool_name varchar(120) not null,
  input jsonb not null,
  input_hash varchar(64) not null,
  idempotency_key varchar(200),
  status varchar(20) not null default 'PENDING' check (status in ('PENDING','EXECUTING','SUCCEEDED','FAILED','EXPIRED','CANCELLED')),
  expires_at timestamptz not null,
  confirmed_at timestamptz,
  completed_at timestamptz,
  output jsonb,
  error_code varchar(80),
  error_message text,
  created_at timestamptz not null default now(),
  unique (workspace_id,idempotency_key)
);
create index if not exists idx_kovi_action_registry_workspace_status on kovi.action_registry(workspace_id,status,created_at desc);
create index if not exists idx_kovi_action_registry_recommendation on kovi.action_registry(recommendation_id);
create index if not exists idx_kovi_action_registry_expiry on kovi.action_registry(status,expires_at);

create or replace function kovi.transition_recommendation(
  p_workspace_id uuid,
  p_recommendation_id uuid,
  p_user_id uuid,
  p_to_status varchar,
  p_reason text default null
) returns kovi.recommendations
language plpgsql
security definer
set search_path = kovi, public
as $$
declare r kovi.recommendations;
begin
  update kovi.recommendations
     set status=p_to_status,
         approved_by=case when p_to_status='APPROVED' then p_user_id else approved_by end,
         approved_at=case when p_to_status='APPROVED' then now() else approved_at end,
         executed_at=case when p_to_status='EXECUTED' then now() else executed_at end,
         decision_reason=coalesce(p_reason,decision_reason),
         updated_at=now()
   where id=p_recommendation_id and workspace_id=p_workspace_id
   returning * into r;
  if not found then raise exception 'recommendation_not_found'; end if;
  return r;
end $$;

create or replace function kovi.record_recommendation_event(
  p_workspace_id uuid,
  p_recommendation_id uuid,
  p_user_id uuid,
  p_from_status varchar,
  p_to_status varchar,
  p_reason text default null
) returns void
language sql
security definer
set search_path = kovi, public
as $$
  insert into kovi.recommendation_events(workspace_id,recommendation_id,user_id,from_status,to_status,reason)
  values(p_workspace_id,p_recommendation_id,p_user_id,p_from_status,p_to_status,p_reason);
$$;
