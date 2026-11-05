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

const tenantOnboardingRls = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V28__tenant_onboarding_preferences_rls.sql', import.meta.url), 'utf8');
const tenantAspect = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/tenant/TenantTransactionAspect.java', import.meta.url), 'utf8');
const tenantScopedAnnotation = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/tenant/TenantScoped.java', import.meta.url), 'utf8');
const tenantControllerPaths = [
  '../apps/api/src/main/java/com/kovian/api/billing/CustomerPaymentController.java',
  '../apps/api/src/main/java/com/kovian/api/billing/TenantPaymentSettingsController.java',
  '../apps/api/src/main/java/com/kovian/api/booking/BookingController.java',
  '../apps/api/src/main/java/com/kovian/api/booking/MakeupCreditController.java',
  '../apps/api/src/main/java/com/kovian/api/crm/RetentionInsightsController.java',
  '../apps/api/src/main/java/com/kovian/api/customer/CustomerController.java',
  '../apps/api/src/main/java/com/kovian/api/finance/EnterpriseFinanceController.java',
  '../apps/api/src/main/java/com/kovian/api/finance/FinanceDocumentController.java',
  '../apps/api/src/main/java/com/kovian/api/membership/MembershipController.java',
  '../apps/api/src/main/java/com/kovian/api/scheduling/SchedulableResourceController.java',
  '../apps/api/src/main/java/com/kovian/api/scheduling/ScheduledSessionController.java',
  '../apps/api/src/main/java/com/kovian/api/scheduling/TenantAvailabilityController.java',
  '../apps/api/src/main/java/com/kovian/api/service/ServiceController.java',
  '../apps/api/src/main/java/com/kovian/api/tenant/TenantAuditController.java',
  '../apps/api/src/main/java/com/kovian/api/tenant/TenantBusinessProfileController.java',
  '../apps/api/src/main/java/com/kovian/api/tenant/TenantOnboardingPreferencesController.java',
  '../apps/api/src/main/java/com/kovian/api/tenant/TenantTeamController.java',
].map(path => readFileSync(new URL(path, import.meta.url), 'utf8'));

test('tables without tenant_id derive onboarding preference access through the active tenant membership', () => {
  assert.match(tenantOnboardingRls, /ENABLE ROW LEVEL SECURITY/i);
  assert.match(tenantOnboardingRls, /kovian_membership_onboarding_tenant_isolation/);
  assert.match(tenantOnboardingRls, /current_setting\('kovian\.tenant_id', true\)/);
  assert.match(tenantOnboardingRls, /m\.tenant_id = NULLIF/);
  assert.match(tenantOnboardingRls, /WITH CHECK/);
});

test('tenant database controllers establish a validated transaction-local RLS context', () => {
  assert.match(tenantScopedAnnotation, /RetentionPolicy\.RUNTIME/);
  assert.match(tenantAspect, /@Around\("@within/);
  assert.match(tenantAspect, /JwtAuthenticationToken/);
  assert.match(tenantAspect, /URI_TEMPLATE_VARIABLES_ATTRIBUTE/);
  assert.match(tenantAspect, /executeForTenant\(jwt, tenantSlug/);
  for (const controller of tenantControllerPaths) {
    assert.match(controller, /@TenantScoped\s+public class/);
  }
});

const optimizedTenantRls = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V29__optimize_tenant_rls_context_evaluation.sql', import.meta.url), 'utf8');

test('tenant RLS predicates use initplan-safe context lookup without weakening isolation', () => {
  assert.match(optimizedTenantRls, /DROP POLICY %I ON public\.%I/);
  assert.match(optimizedTenantRls, /CREATE POLICY %I ON public\.%I FOR ALL USING/);
  assert.match(optimizedTenantRls, /\(SELECT NULLIF\(current_setting\(''kovian\.tenant_id'', true\), ''\)\:\:uuid\)/);
  assert.match(optimizedTenantRls, /WITH CHECK/);
  assert.match(optimizedTenantRls, /kovian_tenant_isolation/);
  assert.match(optimizedTenantRls, /kovian_membership_onboarding_tenant_isolation/);
  assert.match(optimizedTenantRls, /m\.tenant_id = \(SELECT NULLIF\(current_setting/);
});
