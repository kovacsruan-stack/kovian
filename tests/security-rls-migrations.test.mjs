import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';

const lockdown = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V25__lock_down_browser_database_access.sql', import.meta.url), 'utf8');
const searchPath = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V26__pin_security_trigger_function_search_path.sql', import.meta.url), 'utf8');
const apiSecurity = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/security/SecurityConfig.java', import.meta.url), 'utf8');

 test('browser roles lose direct access and RLS is enabled for all existing public tables', () => {
  assert.match(lockdown, /ALTER TABLE %I\.%I ENABLE ROW LEVEL SECURITY/i);
  assert.match(lockdown, /tablename <> 'flyway_schema_history'/i);
  assert.match(lockdown, /REVOKE ALL PRIVILEGES ON TABLE %I\.%I FROM anon, authenticated/i);
  assert.match(lockdown, /REVOKE ALL PRIVILEGES ON SEQUENCE %I\.%I FROM anon, authenticated/i);
  assert.match(lockdown, /REVOKE EXECUTE ON ALL FUNCTIONS IN SCHEMA public FROM anon, authenticated/i);
  assert.match(lockdown, /ALTER DEFAULT PRIVILEGES IN SCHEMA public REVOKE ALL ON TABLES FROM anon, authenticated/i);
 });

 test('sensitive trigger functions pin their search_path', () => {
  assert.match(searchPath, /ALTER FUNCTION %s SET search_path = pg_catalog, public/i);
  for (const name of [
    'reject_customer_makeup_credit_mutation',
    'validate_customer_makeup_credit_booking_event',
    'reject_customer_payment_event_mutation',
    'reject_platform_audit_event_mutation',
  ]) assert.ok(searchPath.includes(name), `missing protected function ${name}`);
 });

 test('API fails closed when OIDC issuer/audience is not configured and does not require browser DB access', () => {
  assert.match(apiSecurity, /if \(!oidcConfigured\)[\s\S]*?authorize\.anyRequest\(\)\.denyAll\(\)/);
  assert.doesNotMatch(readFileSync(new URL('../package.json', import.meta.url), 'utf8'), /supabase-js/);
 });

const tenantPolicies = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V27__add_fail_closed_tenant_context_policies.sql', import.meta.url), 'utf8');

test('tenant RLS policies fail closed without transaction-local tenant context', () => {
  assert.match(tenantPolicies, /current_setting\(''kovian\.tenant_id'', true\)/);
  assert.match(tenantPolicies, /nullif\(current_setting/);
  assert.match(tenantPolicies, /CREATE POLICY %I ON public\.%I FOR ALL USING/);
  assert.match(tenantPolicies, /WITH CHECK/);
  assert.match(tenantPolicies, /a\.attname = 'tenant_id'/);
  assert.match(tenantPolicies, /t\.typname = 'uuid'/);
  assert.match(tenantPolicies, /kovian_tenant_isolation/);
});
const tenantExecutor = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/tenant/TenantTransactionExecutor.java', import.meta.url), 'utf8');
const tenantExecutorTests = readFileSync(new URL('../apps/api/src/test/java/com/kovian/api/tenant/TenantTransactionExecutorTest.java', import.meta.url), 'utf8');

test('tenant context is transaction-local and derived from validated active membership', () => {
  assert.match(tenantExecutor, /new TransactionTemplate/);
  assert.match(tenantExecutor, /resolveActiveMembership\(authentication, tenantSlug\)/);
  assert.match(tenantExecutor, /set_config\('kovian\.tenant_id', \?, true\)/);
  assert.match(tenantExecutor, /membership\.tenantId\(\)/);
  assert.match(tenantExecutor, /membership\.membershipId\(\)/);
  assert.match(tenantExecutorTests, /doesNotExecuteWorkWhenMembershipResolutionFails/);
  assert.match(tenantExecutorTests, /rejectsIncompleteMembershipBeforeSettingContext/);
});