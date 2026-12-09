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
  '../apps/api/src/main/java/com/kovian/api/tenant/TenantBrandingController.java',
  '../apps/api/src/main/java/com/kovian/api/kovi/KoviAiAssistantController.java',
  '../apps/api/src/main/java/com/kovian/api/kovi/KoviToolController.java',
  '../apps/api/src/main/java/com/kovian/api/trainer/TrainerModuleController.java',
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
  for (const path of [
    '../apps/api/src/main/java/com/kovian/api/tenant/TenantTeamInvitationController.java',
    '../apps/api/src/main/java/com/kovian/api/billing/SaasBillingController.java',
    '../apps/api/src/main/java/com/kovian/api/billing/StripeBillingController.java',
  ]) {
    assert.match(readFileSync(new URL(path, import.meta.url), 'utf8'), /@(?:com\.kovian\.api\.tenant\.)?TenantScoped/);
  }
  for (const controller of tenantControllerPaths) {
    assert.match(controller, /@(?:com\.kovian\.api\.tenant\.)?TenantScoped\s+public class/);
  }
});

const bootstrapSecurity = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V34__database_security_policies_and_bootstrap.sql', import.meta.url), 'utf8');
test('V34 bootstrap functions are backend-only and tenant RLS fails closed without context', () => {
  assert.match(bootstrapSecurity, /SET search_path = pg_catalog, public/);
  assert.match(bootstrapSecurity, /REVOKE ALL ON FUNCTION public\.kovian_resolve_tenant_membership\(text, text, text\) FROM PUBLIC/);
  assert.match(bootstrapSecurity, /GRANT EXECUTE ON FUNCTION public\.kovian_resolve_tenant_membership\(text, text, text\) TO kovian_app/);
  assert.match(bootstrapSecurity, /REVOKE ALL ON FUNCTION public\.kovian_list_active_workspaces\(text, text\) FROM PUBLIC/);
  assert.doesNotMatch(bootstrapSecurity, /CREATE POLICY kovian_tenants_active_read/);
  assert.doesNotMatch(bootstrapSecurity, /kovian\.tenant_id'', true\), ''''\) IS NULL/);
});
const trainerDomain = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V29__trainer_ruan_native_domain_and_hybrid_ai.sql', import.meta.url), 'utf8');
const mcpDomain = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V31__mcp_connection_manager_and_tools.sql', import.meta.url), 'utf8');
const checkinDomain = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V40__nutrition_meal_plans_and_fortnightly_checkins.sql', import.meta.url), 'utf8');
const physicalEvolution = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V41__kovian_ai_physical_evaluation_and_evolution.sql', import.meta.url), 'utf8');

test('trainer and MCP foreign keys prevent cross-tenant membership and connection references', () => {
  assert.match(trainerDomain, /FOREIGN KEY \(tenant_id, confirmed_by_membership_id\) REFERENCES tenant_memberships\(tenant_id, id\)/);
  assert.match(trainerDomain, /FOREIGN KEY \(tenant_id, created_by_membership_id\) REFERENCES tenant_memberships\(tenant_id, id\)/);
  assert.match(trainerDomain, /FOREIGN KEY \(tenant_id, approved_by_membership_id\) REFERENCES tenant_memberships\(tenant_id, id\)/);
  assert.doesNotMatch(trainerDomain.split('CREATE TABLE trainer_ai_routing_ledger')[1], /created_by_membership_id|approved_by_membership_id/);
  assert.match(mcpDomain, /UNIQUE \(tenant_id, id\)/);
  assert.match(mcpDomain, /FOREIGN KEY \(tenant_id, connection_id\) REFERENCES mcp_connections\(tenant_id, id\)/);
  assert.match(mcpDomain, /FOREIGN KEY \(tenant_id, approval_request_id\) REFERENCES mcp_approval_requests\(tenant_id, id\)/);
});

test('physical evolution references keep assessments, check-ins and reviewers inside the tenant', () => {
  assert.match(checkinDomain, /UNIQUE \(tenant_id, id\)/);
  assert.match(physicalEvolution, /FOREIGN KEY \(tenant_id, assessment_id\)[\s\S]*?trainer_physical_assessments\(tenant_id, id\)/);
  assert.match(physicalEvolution, /FOREIGN KEY \(tenant_id, checkin_id\)[\s\S]*?trainer_wellness_checkins\(tenant_id, id\)/);
  assert.match(physicalEvolution, /FOREIGN KEY \(tenant_id, reviewed_by_membership_id\)[\s\S]*?tenant_memberships\(tenant_id, id\)/);
  assert.match(physicalEvolution, /FOREIGN KEY \(tenant_id, generated_by_membership_id\)[\s\S]*?tenant_memberships\(tenant_id, id\)/);
});

const trainerEvolution = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V30__trainer_evolution_nutrition_and_hybrid_outbox.sql', import.meta.url), 'utf8');

test('nutrition approval and sync authorship are constrained to the owning tenant', () => {
  assert.match(trainerEvolution, /FOREIGN KEY \(tenant_id, approved_by_membership_id\) REFERENCES tenant_memberships\(tenant_id, id\)/);
  assert.match(trainerEvolution, /FOREIGN KEY \(tenant_id, applied_by_membership_id\) REFERENCES tenant_memberships\(tenant_id, id\)/);
  assert.doesNotMatch(trainerEvolution, /(?:approved_by|applied_by)_membership_id UUID REFERENCES tenant_memberships\(id\)/);
});

test('first workspace bootstrap establishes and verifies transaction-local tenant context before the FORCE RLS insert', () => {
  const provisioningController = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/tenant/WorkspaceProvisioningController.java', import.meta.url), 'utf8');
  const contextSetup = provisioningController.indexOf("SELECT set_config('kovian.tenant_id', ?, true)");
  const contextVerification = provisioningController.indexOf('if (!tenantId.toString().equals(configuredTenantId))');
  const tenantInsert = provisioningController.indexOf('INSERT INTO tenants (id, slug, display_name, status)');

  assert.ok(contextSetup >= 0, 'Workspace provisioning must establish tenant context on the transaction connection.');
  assert.ok(contextVerification > contextSetup, 'The database must confirm that the expected tenant context was applied.');
  assert.ok(tenantInsert > contextVerification, 'The tenant row must not be inserted before the RLS context is verified.');
  assert.match(provisioningController, /@Transactional\s+public ProvisionedWorkspace createWorkspace/);
});


test('first-access hotfix is process-guarded, checksum-pinned, backed up, and reversible', () => {
  const hotfixScript = readFileSync(new URL('../scripts/apply-first-access-hotfix.ps1', import.meta.url), 'utf8');
  assert.match(hotfixScript, /kovian-desktop\.exe/);
  assert.match(hotfixScript, /kovian-api-0\.1\.0-SNAPSHOT\.jar/);
  assert.match(hotfixScript, /D205E6A5502D8907BA2FBD57B411B04D19A48D2DEC810FB271AEAF8453812150/);
  assert.match(hotfixScript, /F9F2A2713EE8B1399D8262E5975763A5D52E40C32B01240033CB9CA807B28B45/);
  assert.match(hotfixScript, /Move-Item -LiteralPath \$targetJar -Destination \$backupJar/);
  assert.match(hotfixScript, /Move-Item -LiteralPath \$backupJar -Destination \$targetJar/);
  assert.match(hotfixScript, /Database migrations were not changed/);
});
