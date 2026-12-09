-- Security hardening: privileged RPCs must never be callable by public API roles.
-- Application access is intentionally performed through the service role.

revoke all on function kovi.cleanup_expired_domain_identity_nonces() from public;
revoke all on function kovi.cleanup_expired_domain_identity_nonces() from anon;
revoke all on function kovi.cleanup_expired_domain_identity_nonces() from authenticated;
grant execute on function kovi.cleanup_expired_domain_identity_nonces() to service_role;

revoke all on function kovi.transition_recommendation(uuid,uuid,uuid,varchar,text) from public;
revoke all on function kovi.transition_recommendation(uuid,uuid,uuid,varchar,text) from anon;
revoke all on function kovi.transition_recommendation(uuid,uuid,uuid,varchar,text) from authenticated;
grant execute on function kovi.transition_recommendation(uuid,uuid,uuid,varchar,text) to service_role;

revoke all on function kovi.record_recommendation_event(uuid,uuid,uuid,varchar,varchar,text) from public;
revoke all on function kovi.record_recommendation_event(uuid,uuid,uuid,varchar,varchar,text) from anon;
revoke all on function kovi.record_recommendation_event(uuid,uuid,uuid,varchar,varchar,text) from authenticated;
grant execute on function kovi.record_recommendation_event(uuid,uuid,uuid,varchar,varchar,text) to service_role;
