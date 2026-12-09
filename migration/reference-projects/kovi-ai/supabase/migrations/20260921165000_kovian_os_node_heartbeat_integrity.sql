create or replace function kovi.mark_stale_os_nodes() returns integer language plpgsql security definer set search_path = public,kovi as $$
declare changed integer;
begin
 update kovi.os_nodes set status='OFFLINE',updated_at=now()
 where status in ('ONLINE','DEGRADED') and last_heartbeat_at < now() - interval '5 minutes';
 get diagnostics changed = row_count;
 return changed;
end $$;
revoke all on function kovi.mark_stale_os_nodes() from public;
