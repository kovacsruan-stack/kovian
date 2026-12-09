import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const read = (path) => readFileSync(new URL(path, import.meta.url), "utf8");

const migration = read("../apps/api/src/main/resources/db/migration/V23__platform_admin_authentication_and_audit.sql");
const securityConfig = read("../apps/api/src/main/java/com/kovian/api/security/SecurityConfig.java");
const authService = read("../apps/api/src/main/java/com/kovian/api/admin/PlatformAdminAuthService.java");
const authFilter = read("../apps/api/src/main/java/com/kovian/api/admin/PlatformAdminAuthenticationFilter.java");
const adminController = read("../apps/api/src/main/java/com/kovian/api/admin/PlatformAdminController.java");
const rateLimiter = read("../apps/api/src/main/java/com/kovian/api/admin/PlatformAdminRateLimiter.java");
const adminLoginUi = read("../src/PlatformAdminLoginPage.tsx");
const adminDashboardUi = read("../src/PlatformAdminDashboard.tsx");
const companyLoginUi = read("../src/CompanyLoginPage.tsx");
const authGate = read("../src/AuthGate.tsx");
const apiClient = read("../src/lib/api.ts");

test("V23 migration enforces PLATFORM_ADMIN role, BCrypt hashes, hashed session tokens, and immutable audit trail without default credentials", () => {
  assert.match(migration, /CREATE TABLE platform_admins/);
  assert.match(migration, /CHECK \(password_hash ~ '\^\\\$2\[aby\]\\\$\\d\{2\}\\\$\.\{53\}\$'\)/);
  assert.match(migration, /CHECK \(role IN \('PLATFORM_ADMIN'\)\)/);
  assert.doesNotMatch(migration, /INSERT INTO platform_admins/i);
  assert.match(migration, /CREATE TABLE platform_admin_sessions/);
  assert.match(migration, /token_digest BYTEA NOT NULL UNIQUE CHECK \(octet_length\(token_digest\) = 32\)/);
  assert.match(migration, /CREATE TABLE platform_admin_rate_limits/);
  assert.match(migration, /CREATE TABLE platform_audit_events/);
  assert.match(migration, /CREATE TRIGGER trg_platform_audit_events_immutable/);
  assert.match(migration, /CREATE TABLE platform_settings/);
  assert.match(migration, /authorized_platform_admin_emails[\s\S]*?kovacsruan@gmail\.com/);
});

test("backend SecurityConfig and PlatformAdminAuthService enforce PLATFORM_ADMIN isolation, BCrypt, rate-limiting, and safe bootstrap", () => {
  assert.match(securityConfig, /requestMatchers\("\/api\/admin\/\*\*"\)\.hasRole\("PLATFORM_ADMIN"\)/);
  assert.match(securityConfig, /X-Kovian-Admin-Token/);
  assert.match(authFilter, /path\.equals\("\/api\/admin"\)/);
  assert.match(authFilter, /path\.startsWith\("\/api\/admin\/"\)/);
  assert.match(authFilter, /path\.equals\("\/api\/platform\/releases"\)/);
  assert.match(authFilter, /path\.startsWith\("\/api\/platform\/releases\/"\)/);
  assert.match(authService, /BCryptPasswordEncoder/);
  assert.match(authService, /PRIMARY_PLATFORM_ADMIN_EMAIL = "kovacsruan@gmail\.com"/);
  assert.match(authService, /MessageDigest\.isEqual/);
  assert.match(authService, /pg_advisory_xact_lock/);
  assert.match(authService, /dummyPasswordHash/);
  assert.match(authService, /Global platform administrator \(PLATFORM_ADMIN\) authorization is required/);
  assert.match(rateLimiter, /Propagation\.REQUIRES_NEW/);
});

test("PlatformAdminController exposes overview, tenants, plans, subscriptions, admin users, audit, and settings with audit logging", () => {
  assert.match(adminController, /@RequestMapping\("\/api\/admin"\)/);
  assert.match(adminController, /@GetMapping\("\/overview"\)/);
  assert.match(adminController, /@GetMapping\("\/tenants"\)/);
  assert.match(adminController, /@PatchMapping\("\/tenants\/\{tenantId\}\/status"\)/);
  assert.match(adminController, /@GetMapping\("\/plans"\)/);
  assert.match(adminController, /@PatchMapping\("\/plans\/\{planId\}\/status"\)/);
  assert.match(adminController, /@GetMapping\("\/subscriptions"\)/);
  assert.match(adminController, /@GetMapping\("\/users"\)/);
  assert.match(adminController, /@PostMapping\("\/users"\)/);
  assert.match(adminController, /@PatchMapping\("\/users\/\{adminId\}\/status"\)/);
  assert.match(adminController, /@GetMapping\("\/audit-events"\)/);
  assert.match(adminController, /@GetMapping\("\/settings"\)/);
  assert.match(adminController, /@PutMapping\("\/settings\/\{settingKey\}"\)/);
  assert.match(adminController, /You cannot suspend or revoke your own active platform administrator account/);
  assert.match(adminController, /At least one active PLATFORM_ADMIN must remain on the platform/);
});

test("frontend routes /admin/login and /admin, provides password visibility toggle, discreet login link, and preserves company login", () => {
  assert.match(authGate, /currentPath === "\/admin\/login"[\s\S]*?<PlatformAdminLoginPage/);
  assert.match(authGate, /currentPath === "\/admin"[\s\S]*?<PlatformAdminDashboard/);
  assert.match(authGate, /currentPath === "\/login"[\s\S]*?<CompanyLoginPage/);
  assert.match(companyLoginUi, /\/admin\/login/);
  assert.match(adminLoginUi, /showPassword \? "text" : "password"/);
  assert.match(adminLoginUi, /Mostrar senha/);
  assert.match(adminLoginUi, /Ocultar senha/);
  assert.match(adminLoginUi, /onNavigate\("\/admin"\)/);
  assert.match(adminDashboardUi, /getPlatformAdminOverview/);
  assert.match(adminDashboardUi, /listPlatformAdminTenants/);
  assert.match(adminDashboardUi, /listPlatformAdminPlans/);
  assert.match(adminDashboardUi, /listPlatformAdminUsers/);
  assert.match(adminDashboardUi, /listPlatformAdminAuditEvents/);
  assert.match(adminDashboardUi, /getPlatformAdminSettings/);
  assert.match(apiClient, /X-Kovian-Admin-Token/);
});

test("platform admin first access supports /api/admin/auth/status, pre-authorized kovacsruan@gmail.com bootstrap, and clear 503 error handling", () => {
  const errorHandler = read("../apps/api/src/main/java/com/kovian/api/errors/ApiExceptionHandler.java");
  const viteConfig = read("../vite.config.ts");
  const applicationYml = read("../apps/api/src/main/resources/application.yml");
  assert.match(securityConfig, /"\/api\/admin\/auth\/status",\s*"\/api\/admin\/auth\/bootstrap-status"/);
  assert.match(adminController, /@GetMapping\(\{"\/auth\/status",\s*"\/auth\/bootstrap-status"\}\)/);
  assert.match(authService, /bootstrapTokenRequired/);
  assert.match(authService, /authorizedBootstrapEmail/);
  assert.match(authService, /isAuthorizedAdminEmail/);
  assert.match(apiClient, /\/api\/admin\/auth\/status/);
  assert.match(apiClient, /invalid cors request/i);
  assert.match(adminLoginUi, /if \(!status\.initialized\)[\s\S]*?clearPlatformAdminSession\(\)/);
  assert.match(adminLoginUi, /getPlatformAdminMe\(\{ baseUrl: apiBaseUrl, adminToken: existing\.token \}\)/);
  assert.match(applicationYml, /KOVIAN_CORS_ALLOWED_ORIGINS[\s\S]*?http:\/\/localhost:3000,http:\/\/127\.0\.0\.1:3000/);
  assert.match(errorHandler, /@ExceptionHandler\(DataAccessException\.class\)/);
  assert.match(errorHandler, /DATABASE_UNAVAILABLE/);
  assert.match(viteConfig, /API_UNAVAILABLE/);
  assert.match(viteConfig, /host:\s*"127\.0\.0\.1"/);
  assert.doesNotMatch(viteConfig, /allowedHosts:\s*true/);
});

test("company login never fabricates a real user in browser storage or redirects business accounts into demo", () => {
  assert.doesNotMatch(companyLoginUi, /kovian_active_role|kovian_user_profile|kovian-demo-branding/);
  assert.doesNotMatch(companyLoginUi, /onNavigate\("\/demo"\)/);
  assert.match(companyLoginUi, /Never create a local identity or silently route a real account to \/demo/);
  assert.match(companyLoginUi, /oidcConfigured && onOidcLogin/);
  assert.match(companyLoginUi, /No account will be created only in this browser/);
  assert.match(companyLoginUi, /Real sign-in is not configured in this environment/);
});
