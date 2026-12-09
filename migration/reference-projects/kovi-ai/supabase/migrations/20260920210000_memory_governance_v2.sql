-- KOVI AI Memory 2.0 governance
alter table if exists kovi.memories
  add column if not exists source text not null default 'manual',
  add column if not exists confidence numeric(4,3) not null default 0.500,
  add column if not exists consent_required boolean not null default false,
  add column if not exists consent_granted_at timestamptz,
  add column if not exists version integer not null default 1,
  add column if not exists updated_at timestamptz not null default now(),
  add column if not exists deleted_at timestamptz;

create index if not exists memories_workspace_user_active_idx
  on kovi.memories(workspace_id,user_id,deleted_at,expires_at);

create or replace function kovi.touch_memory_updated_at()
returns trigger language plpgsql as $$
begin new.updated_at=now(); new.version=coalesce(old.version,1)+1; return new; end; $$;

drop trigger if exists memories_touch_updated_at on kovi.memories;
create trigger memories_touch_updated_at before update on kovi.memories
for each row execute function kovi.touch_memory_updated_at();

create or replace function kovi.delete_user_memories(p_workspace_id uuid,p_user_id uuid)
returns integer language plpgsql security definer set search_path=kovi,public as $$
declare n integer;
begin
 update kovi.memories set deleted_at=now(), updated_at=now()
 where workspace_id=p_workspace_id and user_id=p_user_id and deleted_at is null;
 get diagnostics n=row_count; return n;
end; $$;

revoke all on function kovi.delete_user_memories(uuid,uuid) from public;
grant execute on function kovi.delete_user_memories(uuid,uuid) to service_role;
