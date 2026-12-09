alter table kovi.approvals drop constraint if exists approvals_status_check;
alter table kovi.approvals add constraint approvals_status_check check (status in ('PENDING','APPROVED','REJECTED','EXPIRED','CONSUMED'));
