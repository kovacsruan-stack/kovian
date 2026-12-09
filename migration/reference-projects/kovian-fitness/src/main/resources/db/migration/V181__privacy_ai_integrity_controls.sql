alter table privacy_data_requests add column if not exists updated_at timestamptz not null default now();
alter table privacy_data_requests add column if not exists resolved_by uuid;
alter table ai_decision_provenance add constraint chk_ai_provenance_confidence check(confidence is null or (confidence>=0 and confidence<=1));
create or replace function touch_privacy_data_request_updated_at() returns trigger language plpgsql as $$
begin new.updated_at=now(); return new; end $$;
drop trigger if exists trg_privacy_data_requests_updated_at on privacy_data_requests;
create trigger trg_privacy_data_requests_updated_at before update on privacy_data_requests for each row execute function touch_privacy_data_request_updated_at();
create table if not exists ai_decision_review_event (
 id uuid primary key default gen_random_uuid(),
 provenance_id uuid not null references ai_decision_provenance(id) on delete cascade,
 from_status varchar(30),
 to_status varchar(30) not null,
 reviewer_user_id uuid,
 reason varchar(4000),
 evidence jsonb not null default '{}'::jsonb,
 created_at timestamptz not null default now()
);
create index if not exists idx_ai_decision_review_event_provenance on ai_decision_review_event(provenance_id,created_at desc);
