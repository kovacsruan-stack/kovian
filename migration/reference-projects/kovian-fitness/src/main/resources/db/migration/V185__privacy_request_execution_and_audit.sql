create table if not exists privacy_request_actions (
 id uuid primary key default gen_random_uuid(),
 request_id uuid not null references privacy_data_requests(id) on delete cascade,
 action_type varchar(50) not null check(action_type in ('IDENTITY_VERIFICATION','DATA_DISCOVERY','EXPORT_GENERATION','CORRECTION_APPLIED','DELETION_APPLIED','RESTRICTION_APPLIED','NOTIFICATION','REVIEW')),
 status varchar(24) not null default 'STARTED' check(status in ('STARTED','COMPLETED','FAILED','SKIPPED')),
 actor_user_id uuid,
 evidence jsonb not null default '{}'::jsonb,
 error_code varchar(120),
 started_at timestamptz not null default now(),
 completed_at timestamptz
);
create index if not exists idx_privacy_request_actions_request on privacy_request_actions(request_id,started_at desc);
create table if not exists privacy_request_exports (
 id uuid primary key default gen_random_uuid(),
 request_id uuid not null references privacy_data_requests(id) on delete cascade,
 format varchar(20) not null check(format in ('JSON','CSV','ZIP')),
 storage_reference varchar(1000),
 checksum varchar(128),
 expires_at timestamptz,
 generated_at timestamptz,
 downloaded_at timestamptz,
 status varchar(24) not null default 'GENERATING' check(status in ('GENERATING','READY','EXPIRED','REVOKED','FAILED'))
);
create index if not exists idx_privacy_request_exports_request on privacy_request_exports(request_id,status);
