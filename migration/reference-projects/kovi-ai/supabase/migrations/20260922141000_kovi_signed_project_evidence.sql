alter table kovi.project_evidence add column if not exists checksum text;
create index if not exists idx_project_evidence_checksum on kovi.project_evidence(checksum);

-- Integrity metadata is application-signed; the database remains append-oriented for auditability.
alter table kovi.project_evidence add column if not exists integrity_version integer not null default 1;
