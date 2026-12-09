create table if not exists privacy_data_requests (
 id uuid primary key default gen_random_uuid(),
 business_unit_id uuid,
 requester_user_id uuid not null,
 request_type varchar(40) not null check(request_type in ('ACCESS','EXPORT','CORRECTION','DELETION','RESTRICTION')),
 status varchar(30) not null default 'RECEIVED' check(status in ('RECEIVED','VERIFYING','APPROVED','PROCESSING','COMPLETED','REJECTED','CANCELLED')),
 reason text,
 scope jsonb not null default '{}'::jsonb,
 evidence jsonb not null default '{}'::jsonb,
 requested_at timestamptz not null default now(),
 completed_at timestamptz
);
create index if not exists idx_privacy_data_requests_user_status on privacy_data_requests(requester_user_id,status,requested_at desc);
create index if not exists idx_privacy_data_requests_unit on privacy_data_requests(business_unit_id,requested_at desc);
