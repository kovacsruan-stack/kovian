-- Align autonomous evidence writes with the append-only project evidence contract.
alter table kovi.project_evidence add column if not exists commit_sha text;

alter table kovi.project_evidence drop constraint if exists project_evidence_kind_check;
alter table kovi.project_evidence add constraint project_evidence_kind_check
  check(kind in (
    'COMMAND','BUILD','TEST','SECURITY','DIFF','ARTIFACT','DEPLOYMENT','ROLLBACK','APPROVAL','REVIEW',
    'RUNTIME_EXECUTION','AUTONOMOUS_IMPLEMENTATION','AUTONOMOUS_VERIFICATION'
  ));

create index if not exists idx_project_evidence_commit_sha on kovi.project_evidence(commit_sha);
