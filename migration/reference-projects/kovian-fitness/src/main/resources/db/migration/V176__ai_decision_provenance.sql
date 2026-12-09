create table if not exists ai_decision_provenance (
 id uuid primary key default gen_random_uuid(),
 business_unit_id uuid,
 subject_type varchar(80) not null,
 subject_id uuid,
 decision_type varchar(120) not null,
 model varchar(160),
 policy_version varchar(80),
 input_checksum varchar(128),
 output_checksum varchar(128),
 confidence numeric(6,5),
 human_review_status varchar(30) not null default 'NOT_REQUIRED' check(human_review_status in ('NOT_REQUIRED','PENDING','APPROVED','REJECTED')),
 evidence jsonb not null default '{}'::jsonb,
 created_at timestamptz not null default now()
);
create index if not exists idx_ai_decision_provenance_subject on ai_decision_provenance(subject_type,subject_id,created_at desc);
create index if not exists idx_ai_decision_provenance_review on ai_decision_provenance(human_review_status,created_at desc);