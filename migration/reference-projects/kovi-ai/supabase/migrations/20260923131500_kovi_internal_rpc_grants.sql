-- KOVI AI security hardening: restrict internal RPCs to trusted callers.
-- is_member is used by authenticated RLS policies; keep it available there.
-- Rate-limit and vector-search RPCs are backend operations and must not be callable
-- by anon/authenticated clients directly.

revoke execute on function kovi.consume_rate_limit(text,integer,integer,bigint,bigint) from public;
revoke execute on function kovi.reconcile_rate_limit_tokens(text,integer,bigint) from public;
revoke execute on function kovi.reserve_rate_limit_tokens(text,integer,bigint,bigint) from public;
revoke execute on function kovi.match_knowledge_chunks(uuid,vector,double precision,integer,text) from public;
revoke execute on function kovi.match_memories(uuid,uuid,vector,double precision,integer) from public;

revoke execute on function kovi.is_member(uuid) from public;
grant execute on function kovi.is_member(uuid) to authenticated;
grant execute on function kovi.is_member(uuid) to service_role;

grant execute on function kovi.consume_rate_limit(text,integer,integer,bigint,bigint) to service_role;
grant execute on function kovi.reconcile_rate_limit_tokens(text,integer,bigint) to service_role;
grant execute on function kovi.reserve_rate_limit_tokens(text,integer,bigint,bigint) to service_role;
grant execute on function kovi.match_knowledge_chunks(uuid,vector,double precision,integer,text) to service_role;
grant execute on function kovi.match_memories(uuid,uuid,vector,double precision,integer) to service_role;
