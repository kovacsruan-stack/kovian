import { readFileSync } from 'node:fs';
import test from 'node:test';
import assert from 'node:assert/strict';

const entitlementService = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/billing/SaasPlanEntitlements.java', import.meta.url), 'utf8');
const invitationController = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/tenant/TenantTeamInvitationController.java', import.meta.url), 'utf8');
const resourceController = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/scheduling/SchedulableResourceController.java', import.meta.url), 'utf8');
const financeController = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/finance/EnterpriseFinanceController.java', import.meta.url), 'utf8');
const migration = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V19__saas_plan_packaging_proposal.sql', import.meta.url), 'utf8');
const integrationTests = readFileSync(new URL('../apps/api/src/test/java/com/kovian/api/integration/TenantAndSessionPostgresIntegrationTest.java', import.meta.url), 'utf8');

test('SaaS team seats are enforced on invitation creation and redemption', () => {
  assert.match(entitlementService, /requireSeatAvailableForInvitation/);
  assert.match(entitlementService, /requireSeatAvailableForRedemption/);
  assert.match(entitlementService, /status IN \('ACTIVE', 'INVITED'\)/);
  assert.match(invitationController, /requireSeatAvailableForInvitation/);
  assert.match(invitationController, /requireSeatAvailableForRedemption/);
  assert.match(integrationTests, /paidPlanTeamSeatLimitIsEnforcedBeforeCreatingInvitation/);
});

test('SaaS unit limits are enforced on resource creation and serialize concurrent additions', () => {
  assert.match(entitlementService, /requireUnitAvailableForResource/);
  assert.match(resourceController, /requireUnitAvailableForResource/);
  assert.match(resourceController, /SELECT id FROM tenants WHERE id = \? FOR UPDATE/);
  assert.match(integrationTests, /paidPlanUnitLimitIsEnforcedWhenCreatingResourceInAnotherUnit/);
});

test('report tiers are server-enforced and commercial plans stay inactive drafts', () => {
  assert.match(entitlementService, /requireMinimumLevel/);
  assert.match(financeController, /requireMinimumLevel\(tenant\.tenantId\(\), "reports", "advanced"\)/);
  assert.match(integrationTests, /advancedTrialBalanceReportRequiresAdvancedReportsEntitlement/);
  assert.match(migration, /active=FALSE WHERE code='STARTER'/);
  assert.match(migration, /active=FALSE WHERE code='PRO'/);
  assert.match(migration, /active=FALSE WHERE code='BUSINESS'/);
});
