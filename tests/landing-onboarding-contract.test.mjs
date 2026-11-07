import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const gate = readFileSync(new URL("../src/AuthGate.tsx", import.meta.url), "utf8");
const landing = readFileSync(new URL("../src/LandingPage.tsx", import.meta.url), "utf8");
const styles = readFileSync(new URL("../src/styles.css", import.meta.url), "utf8");
const liveE2e = readFileSync(new URL("./oidc-authenticated-browser-e2e.mjs", import.meta.url), "utf8");

test("public landing exposes product value, plan comparison, demo and a guarded subscription handoff", () => {
  assert.match(gate, /window\.location\.pathname === "\/demo"[\s\S]*?if \(!isDevelopmentBuild\)/);
  assert.match(gate, /return <Suspense fallback=\{<KovianPageLoader \/>\}><DemoDashboard \/><\/Suspense>/);
  assert.match(gate, /allowDemo=\{isDevelopmentBuild\}/);
  assert.match(gate, /CompanyLoginPage/);
  assert.doesNotMatch(gate, /ClientPortalEntry|CustomerPortalPage|CustomerLoginPage|PublicBookingNotice|customerPortalSlug/);
  assert.match(landing, /id="recursos"/);
  assert.match(landing, /id="como-funciona"/);
  assert.match(landing, /id="planos"/);
  assert.match(landing, /STARTER/);
  assert.match(landing, /PRO/);
  assert.match(landing, /BUSINESS/);
  assert.match(landing, /\/demo/);
  assert.match(landing, /contratação só é concluída após o checkout e a confirmação do pagamento/);
  assert.match(gate, /kovian:selected-plan/);
});

test("public header provides complete navigation with accessible mobile drawer and footer preferences", () => {
  const headerBlock = landing.match(/<header className="marketing-nav">([\s\S]*?)<\/header>/)?.[1] ?? "";
  assert.ok(headerBlock, "marketing-nav header must exist");
  assert.match(headerBlock, /href="#recursos"/);
  assert.doesNotMatch(headerBlock, /portal-cliente|Portal do cliente|CompactLanguageSwitch|Idioma/);
  assert.match(headerBlock, /href="#seguranca"/);
  assert.match(headerBlock, /href="#como-funciona"/);
  assert.match(headerBlock, /href="#para-quem-e"/);
  assert.match(headerBlock, /href="#planos"/);
  assert.match(headerBlock, /href="#faq"/);
  assert.match(headerBlock, /t\("Entrar", "Sign in"\)/);
  assert.match(headerBlock, /t\("Começar", "Get started"\)/);
  assert.match(headerBlock, /aria-controls="marketing-mobile-menu"/);
  assert.doesNotMatch(headerBlock, /<select/);
  assert.doesNotMatch(headerBlock, /\/book\/minha-empresa/);
  const footerBlock = landing.match(/<footer className="marketing-footer">([\s\S]*?)<\/footer>/)?.[1] ?? "";
  assert.ok(footerBlock, "marketing-footer must exist");
  assert.doesNotMatch(footerBlock, /\/cliente|Área do Cliente|Portal do Cliente/);
  assert.doesNotMatch(footerBlock, /\/book\/minha-empresa/);
  assert.doesNotMatch(footerBlock, /Agendamento público/);
});

test("authenticated onboarding is tenant-keyed, resumable and based on live workspace data", () => {
  assert.match(gate, /kovian-onboarding:/);
  assert.match(gate, /onboardingTasks/);
  assert.match(gate, /availabilityConfigured/);
  assert.doesNotMatch(gate, /customer_portal|Portal do Cliente|Convide clientes para o portal/);
  assert.match(gate, /guideOpen/);
  assert.match(gate, /Próxima etapa/);
  assert.match(gate, /Mostrar primeiros passos/);
  assert.match(styles, /.live-onboarding-grid/);
  assert.match(styles, /.live-guide-panel/);
});

test("tenant logos are validated, size-limited, tenant-scoped and only public when booking is enabled", () => {
  const branding = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/tenant/TenantBrandingController.java", import.meta.url), "utf8");
  const publicBranding = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/tenant/PublicTenantBrandingController.java", import.meta.url), "utf8");
  const logoMigration = readFileSync(new URL("../apps/api/src/main/resources/db/migration/V22__tenant_branding_logo.sql", import.meta.url), "utf8");
  const publicPage = readFileSync(new URL("../src/PublicBookingPage.tsx", import.meta.url), "utf8");
  assert.match(branding, /@PutMapping\(value = "\/logo", consumes = MediaType\.MULTIPART_FORM_DATA_VALUE\)/);
  assert.match(branding, /file\.getSize\(\) > 524288/);
  assert.match(branding, /Only real PNG and JPEG raster logos are supported/);
  assert.match(branding, /width > 2048 \|\| height > 2048/);
  assert.match(branding, /TENANT_LOGO_UPLOADED/);
  assert.match(branding, /TENANT_LOGO_DELETED/);
  assert.match(publicBranding, /tenant_public_booking_settings p ON p\.tenant_id = t\.id AND p\.enabled = TRUE/);
  assert.match(logoMigration, /octet_length\(logo_data\) BETWEEN 1 AND 524288/);
  assert.match(gate, /uploadTenantLogo/);
  assert.match(gate, /deleteTenantLogo/);
  assert.match(publicPage, /logoAvailable/);
  assert.match(publicPage, /publicBranding\?\.businessName/);
});


test("workspace self-service is verified, idempotent, tenant-scoped and audited", () => {
  const provisioning = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/tenant/WorkspaceProvisioningController.java", import.meta.url), "utf8");
  const profile = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/tenant/TenantBusinessProfileController.java", import.meta.url), "utf8");
  const migration = readFileSync(new URL("../apps/api/src/main/resources/db/migration/V20__workspace_onboarding_provisioning.sql", import.meta.url), "utf8");
  assert.match(provisioning, /@PostMapping\("\/workspaces"\)/);
  assert.match(provisioning, /email_verified/);
  assert.match(provisioning, /instanceof Boolean verified && verified/);
  assert.match(provisioning, /@Transactional/);
  assert.match(provisioning, /WORKSPACE_SELF_SERVICE_CREATED/);
  assert.match(provisioning, /saas_plans WHERE code = 'FREE' AND active = TRUE/);
  assert.match(provisioning, /INSERT INTO saas_subscriptions/);
  assert.match(provisioning, /tenant_timezone_settings/);
  assert.match(provisioning, /workspace_provisioning_requests/);
  assert.match(provisioning, /MessageDigest\.isEqual/);
  assert.match(provisioning, /pg_advisory_xact_lock/);
  assert.match(provisioning, /VALUES \(\?, \?, \?, 'OWNER', 'ACTIVE'\)/);
  assert.match(profile, /resolveActiveMembership/);
  assert.match(profile, /Set\.of\("OWNER", "ADMIN"\)/);
  assert.match(profile, /TENANT_BUSINESS_PROFILE_UPDATED/);
  assert.match(migration, /UNIQUE \(identity_issuer, external_subject, idempotency_key\)/);
  assert.match(migration, /tenant_business_profiles/);
  assert.match(gate, /submitWorkspaceCreation/);
  assert.match(gate, /Criar workspace e continuar/);
  assert.match(gate, /submitBusinessProfile/);
  const preferences = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/tenant/TenantOnboardingPreferencesController.java", import.meta.url), "utf8");
  assert.match(preferences, /resolveActiveMembership/);
  assert.match(preferences, /member\.membershipId\(\)/);
  assert.match(preferences, /@Min\(0\) @Max\(4\)/);
  const preferencesMigration = readFileSync(new URL("../apps/api/src/main/resources/db/migration/V21__tenant_onboarding_preferences.sql", import.meta.url), "utf8");
  assert.match(preferencesMigration, /tenant_membership_onboarding_preferences/);
});


test("OIDC callback exchanges a one-time authorization code only once under React StrictMode", () => {
  assert.match(gate, /redirectCallbackPromise: Promise<User> \| null/);
  assert.match(gate, /function consumeRedirectCallback\(manager: UserManager\)/);
  assert.match(gate, /consumeRedirectCallback\(manager\)/);
  assert.doesNotMatch(gate, /await manager\.signinRedirectCallback\(\)/);
});


test("workspace creation selects the new tenant before applying a preserved package choice", () => {
  assert.match(gate, /const created = await provisionWorkspace\(apiOptions/);
  assert.match(gate, /setSelectedSlug\(created\.tenantSlug\)/);
  assert.match(gate, /kovian:selected-plan/);
});


test("authenticated browser E2E covers workspace creation through the UI and verifies the selected tenant", () => {
  assert.match(liveE2e, /form\.live-workspace-create/);
  assert.match(liveE2e, /Criar workspace e continuar/);
  assert.match(liveE2e, /document\.querySelector\('#workspace-choice'\)\?\.value === slug/);
  assert.match(gate, /setSelectedSlug\(created\.tenantSlug\)/);
});


test("demo workspace backup exports all local modules and validates restore before replacing state", () => {
  const app = readFileSync(new URL("../src/App.tsx", import.meta.url), "utf8");
  assert.match(app, /format: "kovian-demo-backup", version: 2/);
  assert.match(app, /exportWorkspaceBackup/);
  assert.match(app, /importWorkspaceBackup/);
  assert.match(app, /file\.size > 5 \* 1024 \* 1024/);
  assert.match(app, /data\.format !== "kovian-demo-backup" \|\| !\[1, 2\]\.includes\(Number\(data\.version\)\)/);
  assert.match(app, /window\.confirm\(/);
  assert.match(app, /Nenhum dado foi alterado/);
  assert.match(app, /const uniqueIds =/);
  assert.match(app, /const validDate =/);
  assert.match(app, /const validTime =/);
  assert.match(app, /IDs duplicados/);
  assert.match(app, /referências a clientes ou serviços inexistentes/);
  assert.match(app, /Restaurar backup JSON/);
  assert.match(app, /backup-tools/);
});
