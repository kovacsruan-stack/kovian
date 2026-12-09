import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const read = (path) => readFileSync(new URL(path, import.meta.url), "utf8");
const security = read("../apps/api/src/main/java/com/kovian/api/security/SecurityConfig.java");
const tenantAccess = read("../apps/api/src/main/java/com/kovian/api/tenant/TenantAccessService.java");
const customers = read("../apps/api/src/main/java/com/kovian/api/customer/CustomerController.java");
const services = read("../apps/api/src/main/java/com/kovian/api/service/ServiceController.java");
const application = read("../apps/api/src/main/resources/application.yml");
const schema = read("../apps/api/src/main/resources/db/migration/V1__tenant_crm_scheduling_foundation.sql");
const identityMigration = read("../apps/api/src/main/resources/db/migration/V2__external_identity_binding.sql");
const apiClient = read("../src/lib/api.ts");
const workspaces = read("../apps/api/src/main/java/com/kovian/api/tenant/TenantWorkspaceController.java");

test("API fails closed when OIDC issuer is absent", () => {
  assert.match(security, /boolean oidcConfigured = issuerUri != null && !issuerUri\.isBlank\(\)/);
  assert.match(security, /authorize\.anyRequest\(\)\.denyAll\(\)/);
  assert.match(security, /oauth2ResourceServer/);
  assert.match(security, /JwtClaimValidator/);
  assert.match(security, /values\.contains\(expectedAudience\)/);
  assert.match(security, /expectedAudience != null && !expectedAudience\.isBlank\(\)/);
  assert.match(security, /if \(!oidcConfigured\)/);
  assert.match(security, /if \(oidcConfigured\)/);
});

test("tenant access binds issuer, subject, tenant slug and active membership", () => {
  for (const token of ["identity_issuer = ?", "external_subject = ?", "t.slug = ?", "u.status = 'ACTIVE'", "m.status = 'ACTIVE'", "t.status = 'ACTIVE'"]) {
    assert.ok(tenantAccess.includes(token), token);
  }
  assert.match(tenantAccess, /memberships\.size\(\) != 1/);
});

test("customer and service SQL always scopes reads and writes to resolved tenant", () => {
  assert.match(customers, /WHERE tenant_id = \?/);
  assert.match(customers, /membership\.tenantId\(\), customerId/);
  assert.match(services, /WHERE tenant_id = \?/);
  assert.match(services, /membership\.tenantId\(\), serviceId/);
  assert.match(services, /Only workspace owners, admins or managers/);
});

test("database password has no application-level fallback and schema enforces tenant ownership", () => {
  assert.match(application, /password: \$\{KOVIAN_DATABASE_PASSWORD\}/);
  assert.doesNotMatch(application, /KOVIAN_DATABASE_PASSWORD:[^}]+/);
  assert.match(schema, /UNIQUE \(tenant_id, id\)/);
  assert.match(schema, /FOREIGN KEY \(tenant_id, customer_id\)/);
  assert.match(schema, /FOREIGN KEY \(tenant_id, service_id\)/);
});


test("availability requests reject malformed dates and blank identifiers before network access", () => {
  assert.match(apiClient, /function isValidCalendarDate\(value: string\): boolean/);
  assert.match(apiClient, /Availability date must be a real calendar date in YYYY-MM-DD format/);
  assert.match(apiClient, /A valid service ID is required to check availability/);
  assert.match(apiClient, /date\.getUTCFullYear\(\) === year/);
  assert.match(apiClient, /date\.getUTCMonth\(\) === month - 1/);
  assert.match(apiClient, /tenantPath\(tenantSlug, "\/availability\/slots\?/);
  assert.match(apiClient, /!import\.meta\.env\.DEV && parsed\.protocol !== "https:"/);
  assert.match(apiClient, /Production Kovian builds require an HTTPS API endpoint/);
});


test("OIDC identity binding is complete, paired and unique before tenant membership resolution", () => {
  assert.match(identityMigration, /ADD COLUMN identity_issuer VARCHAR\(500\)/);
  assert.match(identityMigration, /ADD COLUMN external_subject VARCHAR\(255\)/);
  assert.match(identityMigration, /chk_users_external_identity_pair/);
  assert.match(identityMigration, /identity_issuer IS NULL AND external_subject IS NULL/);
  assert.match(identityMigration, /identity_issuer IS NOT NULL AND external_subject IS NOT NULL/);
  assert.match(identityMigration, /CREATE UNIQUE INDEX uq_users_external_identity/);
  assert.match(identityMigration, /ON users\(identity_issuer, external_subject\)/);
});


test("customer write access fails closed for unknown roles instead of denying only VIEWER", () => {
  assert.match(customers, /!List\.of\("OWNER", "ADMIN", "MANAGER", "STAFF"\)\.contains\(membership\.role\(\)\)/);
  assert.match(customers, /not allowed to modify customers/);
});

test("service updates reject a missing price and currency normalization is locale-independent", () => {
  assert.match(services, /@NotNull @DecimalMin\("0\.00"\) BigDecimal price,[\s\S]*?@NotBlank @Pattern\(regexp = "\[A-Za-z\]\{3\}"\) String currency,[\s\S]*?boolean active/);
  assert.equal((services.match(/toUpperCase\(java\.util\.Locale\.ROOT\)/g) || []).length, 2);
});


test("workspace discovery delegates to the tenant security-definer membership resolver", () => {
  const bootstrapSecurity = read("../apps/api/src/main/resources/db/migration/V34__database_security_policies_and_bootstrap.sql");

  assert.match(apiClient, /export function listWorkspaces\(/);
  assert.match(workspaces, /@GetMapping\("\/workspaces"\)/);
  assert.match(workspaces, /instanceof JwtAuthenticationToken/);
  assert.match(workspaces, /tenantAccess\.listActiveMemberships\(jwt\)/);
  assert.doesNotMatch(workspaces, /FROM users|JOIN tenant_memberships/);
  assert.doesNotMatch(workspaces, /@RequestParam|@PathVariable/);

  assert.match(tenantAccess, /FROM public\.kovian_list_active_workspaces\(\?, \?\)/);
  assert.match(bootstrapSecurity, /CREATE OR REPLACE FUNCTION public\.kovian_list_active_workspaces/);
  assert.match(bootstrapSecurity, /SECURITY DEFINER/);
  assert.match(bootstrapSecurity, /REVOKE ALL ON FUNCTION public\.kovian_list_active_workspaces\(text, text\) FROM PUBLIC/);
});
