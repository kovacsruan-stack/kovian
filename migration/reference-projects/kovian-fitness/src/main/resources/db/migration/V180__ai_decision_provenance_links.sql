create table if not exists ai_decision_provenance_link (
 id uuid primary key default gen_random_uuid(),
 provenance_id uuid not null references ai_decision_provenance(id) on delete cascade,
 entity_type varchar(100) not null,
 entity_id uuid not null,
 relation_type varchar(60) not null check(relation_type in ('INPUT','OUTPUT','EVIDENCE','REVIEW','PUBLICATION','ASSIGNMENT')),
 metadata jsonb not null default '{}'::jsonb,
 created_at timestamptz not null default now(),
 unique(provenance_id,entity_type,entity_id,relation_type)
);
create index if not exists idx_ai_provenance_link_entity on ai_decision_provenance_link(entity_type,entity_id,created_at desc);
