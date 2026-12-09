alter table kovi.jobs add column if not exists attempts integer not null default 0;
alter table kovi.jobs add column if not exists max_attempts integer not null default 3;
alter table kovi.jobs add column if not exists available_at timestamptz not null default now();
alter table kovi.jobs add column if not exists last_error_at timestamptz;
create index if not exists jobs_available_idx on kovi.jobs(status,available_at,created_at);
