alter table kovi.project_execution_runs add column if not exists command text;
alter table kovi.project_execution_runs add column if not exists command_args jsonb not null default '[]'::jsonb;
alter table kovi.project_execution_runs add column if not exists result jsonb not null default '{}'::jsonb;
alter table kovi.project_execution_runs add column if not exists error text;
