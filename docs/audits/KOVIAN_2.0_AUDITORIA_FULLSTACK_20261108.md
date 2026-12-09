# KOVIAN 2.0 — Auditoria Fullstack

Data: 2026-11-08 14:48:30 -03:00
Branch: feat/kovian-private-windows-desktop
HEAD: 8bc9f4b8abc4bc363f5ab748555a6cf3448dd009

## Estado Git
 M .github/workflows/windows-desktop-build.yml  M .gitignore  M README.md  M apps/api/src/main/java/com/kovian/api/billing/SaasBillingController.java  M apps/api/src/main/java/com/kovian/api/billing/StripeBillingController.java  M apps/api/src/main/java/com/kovian/api/customer/CustomerController.java  M apps/api/src/main/java/com/kovian/api/customer/CustomerPortalController.java  M apps/api/src/main/java/com/kovian/api/finance/EnterpriseFinanceController.java  M apps/api/src/main/java/com/kovian/api/kovi/KoviAiAssistantController.java  M apps/api/src/main/java/com/kovian/api/kovi/KoviToolController.java  M apps/api/src/main/java/com/kovian/api/membership/MembershipController.java  M apps/api/src/main/java/com/kovian/api/scheduling/ScheduledSessionController.java  M apps/api/src/main/java/com/kovian/api/security/SecurityConfig.java  M apps/api/src/main/java/com/kovian/api/tenant/TenantAccessService.java  M apps/api/src/main/java/com/kovian/api/tenant/TenantBrandingController.java  M apps/api/src/main/java/com/kovian/api/tenant/TenantTeamInvitationController.java  M apps/api/src/main/java/com/kovian/api/tenant/TenantTransactionExecutor.java  M apps/api/src/main/java/com/kovian/api/trainer/TrainerModuleController.java  M apps/api/src/main/resources/META-INF/spring/org.springframework.boot.env.EnvironmentPostProcessor.imports  M apps/api/src/main/resources/application-desktop.yml  M apps/api/src/main/resources/application.yml  M apps/api/src/test/java/com/kovian/api/customer/CustomerPortalControllerTest.java  M apps/api/src/test/java/com/kovian/api/finance/EnterpriseFinanceControllerTest.java  M apps/api/src/test/java/com/kovian/api/health/HealthControllerTest.java  M apps/api/src/test/java/com/kovian/api/integration/CommercialProductLifecycleIntegrationTest.java  M apps/api/src/test/java/com/kovian/api/integration/TenantAndSessionPostgresIntegrationTest.java  M apps/api/src/test/java/com/kovian/api/tenant/TenantRlsPostgresIntegrationTest.java  M apps/api/src/test/java/com/kovian/api/tenant/TenantTransactionExecutorTest.java  M apps/api/src/test/java/com/kovian/api/trainer/TrainerModuleControllerTest.java  M desktop/README.md  M docs/DR_RUNBOOK.md  M docs/PROJECT_STATUS.md  M docs/architecture/ADR-001-KOVIAN-PRIVATE-WINDOWS-DESKTOP.md  M docs/integrations/TRAINER_RUAN_NATIVE_MODULE.md  M package-lock.json  M package.json  M registry/modules.yaml  M scripts/backup-kovian-postgres.ps1  M scripts/run-postgres-integration.ps1  M scripts/validate-platform-contracts.mjs  M scripts/verify-kovian-postgres-backup.ps1  M src-tauri/Cargo.toml  M src-tauri/src/main.rs  M src-tauri/tauri.conf.json  M src/App.tsx  M src/AuthGate.tsx  M src/CustomerDashboardPage.tsx  M src/CustomerLoginPage.tsx  M src/components/TrainerModulePanel.tsx  M src/lib/api.ts  M src/lib/i18n.ts  M src/styles.css  M tests/customer-csv-import-contract.test.mjs  M tests/customer-portal-contract.test.mjs  M tests/market-pricing.test.mjs  M tests/operational-backup-contract.test.mjs  M tests/platform-admin-contract.test.mjs  M tests/private-desktop-contract.test.mjs  M tests/product-definition-contract.test.mjs  M tests/security-rls-migrations.test.mjs  M tests/trainer-ruan-module-contract.test.mjs  M tests/unified-navigation-contract.test.mjs ?? .env.cloud.example ?? .env.desktop.production.example ?? KOVIAN-TEST-RELEASE ?? apps/api/src/main/java/com/kovian/api/ai/ ?? apps/api/src/main/java/com/kovian/api/desktop/ ?? apps/api/src/main/java/com/kovian/api/mcp/ ?? apps/api/src/main/java/com/kovian/api/trainer/HybridAiRouterService.java ?? apps/api/src/main/java/com/kovian/api/trainer/MfitIntegrationAdapterService.java ?? apps/api/src/main/java/com/kovian/api/trainer/mcp/ ?? apps/api/src/main/java/com/kovian/api/updater/ ?? apps/api/src/main/java/com/kovian/api/whatsapp/ ?? apps/api/src/main/resources/application-cloud.yml ?? apps/api/src/main/resources/db/migration/V29__trainer_ruan_native_domain_and_hybrid_ai.sql ?? apps/api/src/main/resources/db/migration/V30__trainer_evolution_nutrition_and_hybrid_outbox.sql ?? apps/api/src/main/resources/db/migration/V31__mcp_connection_manager_and_tools.sql ?? apps/api/src/main/resources/db/migration/V32__membership_monthly_class_target_and_portal_attendance.sql ?? apps/api/src/main/resources/db/migration/V33__runtime_role_separation_and_force_rls.sql ?? apps/api/src/main/resources/db/migration/V34__database_security_policies_and_bootstrap.sql ?? apps/api/src/main/resources/db/migration/V35__customer_guardians_and_funcional_kids.sql ?? apps/api/src/main/resources/db/migration/V36__kovian_update_center.sql ?? apps/api/src/main/resources/db/migration/V37__secure_update_center_admin_policies.sql ?? apps/api/src/main/resources/db/migration/V38__update_center_release_approval_audit.sql ?? apps/api/src/test/java/com/kovian/api/ai/ ?? apps/api/src/test/java/com/kovian/api/desktop/ ?? apps/api/src/test/java/com/kovian/api/mcp/ ?? apps/api/src/test/java/com/kovian/api/updater/ ?? artifacts/ ?? desktop/docker-compose.desktop-postgres.yml ?? docs/ARCHITECTURE.md ?? docs/EXECUTION_STATE.md ?? docs/KOVIAN_PRODUCTION_READINESS.md ?? docs/ROADMAP_24_BLOCKS.md ?? docs/SECURITY.md ?? docs/TESTING.md ?? docs/WINDOWS_DESKTOP_AND_AUTO_UPDATE.md ?? docs/adr/ ?? docs/architecture/ADR-002-KOVIAN-PRIVATE-HYBRID-V2.md ?? docs/architecture/KOVIAN-HYBRID-MIGRATION-PLAN.md ?? docs/architecture/KOVIAN_UPDATE_CENTER.md ?? docs/architecture/MCP_CONNECTION_MANAGER.md ?? docs/audits/KOVIAN_2.0_ARCHITECTURE_REVIEW.md ?? docs/audits/KOVIAN_2.0_AUDITORIA_INDEPENDENTE_POS_PROMPT30_20261108.md ?? docs/audits/KOVIAN_2.0_AUDITORIA_INDEPENDENTE_RELEASE_READINESS_20261108.md ?? docs/audits/KOVIAN_2.0_AUDITORIA_POS_PROMPT32_20261108.md ?? docs/audits/KOVIAN_2.0_CONTINUITY_AUDIT_20261107.md ?? docs/audits/KOVIAN_2.0_FULL_AUDIT_20261108.md ?? docs/audits/KOVIAN_2.0_INSTALADOR_WINDOWS_ENTREGA.md ?? docs/audits/KOVIAN_2.0_POST_PROMPT28_VALIDATION.md ?? docs/audits/KOVIAN_2.0_PROMPT30_SECURITY_REMEDIATION.md ?? docs/audits/KOVIAN_2.0_RELEASE_READINESS.md ?? docs/audits/KOVIAN_AUDIT_CORRECTIVE_PROMPT_22.md ?? docs/audits/KOVIAN_AUDIT_PROMPT_11.md ?? docs/audits/KOVIAN_AUDIT_PROMPT_12.md ?? docs/audits/KOVIAN_AUDIT_PROMPT_13.md ?? docs/audits/KOVIAN_AUDIT_PROMPT_MESTRE_24_BLOCKS.md ?? docs/audits/KOVIAN_AUTO_UPDATE_PROMPT_23.md ?? docs/audits/KOVIAN_BASELINE_100.md ?? docs/audits/KOVIAN_FINAL_AUDIT_100.md ?? docs/audits/KOVIAN_UPDATE_CENTER_AUDIT.md ?? docs/audits/MCP_CONNECTION_MANAGER_AUDIT.md ?? docs/audits/PROMPT24C1_UPDATE_INTEGRITY_FIX.md ?? docs/audits/PROMPT24C_NATIVE_UPDATER_IMPLEMENTATION.md ?? docs/audits/PROMPT24_DIAGNOSTIC_CONTINUATION.md ?? docs/audits/PROMPT24_FINAL_HOMOLOGATION.md ?? docs/audits/PROMPT24_PROGRESS.md ?? docs/audits/PROMPT25_FINAL_HOMOLOGATION.md ?? docs/audits/PROMPT26_FINAL_HOMOLOGATION.md ?? docs/audits/PROMPT27_FINAL_HOMOLOGATION.md ?? docs/audits/PROMPT28_FINAL_RELEASE_READINESS.md ?? docs/customer-portal/ ?? docs/deployment/STUDIO_RK_GROUP_ATTENDANCE_CALL.md ?? docs/integrations/EVOLUTION_API_STUDIO_RK.md ?? docs/integrations/MFIT_MCP_CONNECTION.md ?? docs/operations/ ?? docs/security/KOVIAN_UPDATE_SECURITY.md ?? scripts/build-windows-installer.ps1 ?? scripts/configure-tauri-build.mjs ?? scripts/desktop-updater-engine.mjs ?? scripts/generate-update-manifest.mjs ?? scripts/manage-homologation-env.ps1 ?? scripts/migration-manager.mjs ?? scripts/mock-update-server.mjs ?? scripts/recovery-manager.mjs ?? scripts/setup-windows-tauri-toolchain.ps1 ?? scripts/start-desktop-postgres.ps1 ?? scripts/tauri-signature-tool.mjs ?? scripts/validate-updater-config.mjs ?? scripts/verify-update-db-safety.mjs ?? scripts/verify-update-db-safety.ps1 ?? src-tauri/Cargo.lock ?? src-tauri/capabilities/ ?? src-tauri/gen/ ?? src-tauri/icons/ ?? src-tauri/tauri.private-first-install.json ?? src/components/AutoUpdateSettingsPanel.tsx ?? src/components/McpConnectionManagerPanel.tsx ?? src/components/MessagesModulePanel.tsx ?? src/components/MyDayPanel.tsx ?? src/components/NutritionModulePanel.tsx ?? src/components/PhysicalAssessmentsPanel.tsx ?? src/components/ReportsModulePanel.tsx ?? src/components/SessionAttendancePanel.tsx ?? src/components/StudioRkSidebar.tsx ?? src/components/StudioRkTopBar.tsx ?? src/lib/criticalOperationsGuard.ts ?? src/lib/desktopBridge.ts ?? src/lib/desktopUpdater.ts ?? tests/auto-update-engine.test.mjs ?? tests/customer-monthly-attendance.test.mjs ?? tests/daily-operations-contract.test.mjs ?? tests/kovian-update-center-e2e.test.mjs ?? tests/mcp-connection-manager-contract.test.mjs ?? tests/session-attendance.test.mjs ?? tests/studio-rk-fitness-ux-contract.test.mjs ?? tmp/

## Resumo diff
 .github/workflows/windows-desktop-build.yml        |  118 +-  .gitignore                                         |    2 +  README.md                                          |   97 +-  .../kovian/api/billing/SaasBillingController.java  |    6 +  .../api/billing/StripeBillingController.java       |    4 +  .../kovian/api/customer/CustomerController.java    |  173 +++  .../api/customer/CustomerPortalController.java     |  119 ++  .../api/finance/EnterpriseFinanceController.java   |  115 ++  .../kovian/api/kovi/KoviAiAssistantController.java |  131 +-  .../com/kovian/api/kovi/KoviToolController.java    |    1 +  .../api/membership/MembershipController.java       |   25 +-  .../api/scheduling/ScheduledSessionController.java |  201 ++-  .../com/kovian/api/security/SecurityConfig.java    |   35 +-  .../com/kovian/api/tenant/TenantAccessService.java |  118 +-  .../api/tenant/TenantBrandingController.java       |    1 +  .../api/tenant/TenantTeamInvitationController.java |    3 +  .../api/tenant/TenantTransactionExecutor.java      |   17 +-  .../api/trainer/TrainerModuleController.java       | 1444 +++++++++++++++++++-  ...ework.boot.env.EnvironmentPostProcessor.imports |    1 +  .../api/src/main/resources/application-desktop.yml |   40 +-  apps/api/src/main/resources/application.yml        |    2 +-  .../api/customer/CustomerPortalControllerTest.java |  129 ++  .../finance/EnterpriseFinanceControllerTest.java   |   57 +  .../kovian/api/health/HealthControllerTest.java    |   12 +  .../CommercialProductLifecycleIntegrationTest.java |    6 +-  .../TenantAndSessionPostgresIntegrationTest.java   |    6 +-  .../tenant/TenantRlsPostgresIntegrationTest.java   |  682 ++++++++-  .../api/tenant/TenantTransactionExecutorTest.java  |   54 +-  .../api/trainer/TrainerModuleControllerTest.java   |  298 +++-  desktop/README.md                                  |   99 +-  docs/DR_RUNBOOK.md                                 |   24 +  docs/PROJECT_STATUS.md                             |  192 +++  .../ADR-001-KOVIAN-PRIVATE-WINDOWS-DESKTOP.md      |  108 +-  docs/integrations/TRAINER_RUAN_NATIVE_MODULE.md    |  189 +--  package-lock.json                                  |   27 +-  package.json                                       |    4 +-  registry/modules.yaml                              |    4 +  scripts/backup-kovian-postgres.ps1                 |   81 +-  scripts/run-postgres-integration.ps1               |   55 +-  scripts/validate-platform-contracts.mjs            |   16 +-  scripts/verify-kovian-postgres-backup.ps1          |  104 +-  src-tauri/Cargo.toml                               |    3 +  src-tauri/src/main.rs                              |  767 ++++++++++-  src-tauri/tauri.conf.json                          |   23 +-  src/App.tsx                                        |    2 +-  src/AuthGate.tsx                                   |  239 +++-  src/CustomerDashboardPage.tsx                      |  111 +-  src/CustomerLoginPage.tsx                          |    2 -  src/components/TrainerModulePanel.tsx              |  574 +++++++-  src/lib/api.ts                                     | 1347 +++++++++++++++++-  src/lib/i18n.ts                                    |   18 +-  src/styles.css                                     | 1296 +++++++++++++++++-  tests/customer-csv-import-contract.test.mjs        |   21 +-  tests/customer-portal-contract.test.mjs            |   36 +-  tests/market-pricing.test.mjs                      |   19 +-  tests/operational-backup-contract.test.mjs         |   79 +-  tests/platform-admin-contract.test.mjs             |    5 +-  tests/private-desktop-contract.test.mjs            |  175 ++-  tests/product-definition-contract.test.mjs         |   19 +-  tests/security-rls-migrations.test.mjs             |   13 +-  tests/trainer-ruan-module-contract.test.mjs        |   82 +-  tests/unified-navigation-contract.test.mjs         |   13 +-  62 files changed, 9093 insertions(+), 551 deletions(-)

## Scripts npm
{
    "dev":  "vite --host 127.0.0.1 --port 3000",
    "build":  "tsc -b \u0026\u0026 vite build",
    "lint":  "tsc --noEmit",
    "preview":  "vite preview --host 127.0.0.1 --port 3000",
    "test":  "node --test tests/security-rls-migrations.test.mjs tests/demo-dashboard-features.test.mjs tests/api-foundation-contract.test.mjs tests/autonomous-project-contract.test.mjs tests/product-definition-contract.test.mjs tests/kovian-universal-platform-contract.test.mjs tests/market-pricing.test.mjs tests/booking-api-contract.test.mjs tests/makeup-credit-api-contract.test.mjs tests/customer-portal-contract.test.mjs tests/customer-payment-ledger-contract.test.mjs tests/secure-id-contract.test.mjs tests/web-demo-domain.test.mjs tests/operational-backup-contract.test.mjs tests/local-postgres-integration-contract.test.mjs tests/public-booking-regression-contract.test.mjs tests/saas-billing-contract.test.mjs tests/saas-plan-entitlements-contract.test.mjs tests/landing-onboarding-contract.test.mjs tests/unified-navigation-contract.test.mjs tests/platform-admin-contract.test.mjs tests/customer-csv-import-contract.test.mjs tests/kovi-governed-ai-contract.test.mjs tests/private-pilot-mode.test.mjs tests/studio-rk-pilot.test.mjs tests/setup-error-diagnostics.test.mjs tests/render-studio-rk-pilot-contract.test.mjs tests/pwa-install-contract.test.mjs tests/trainer-ruan-module-contract.test.mjs tests/private-desktop-contract.test.mjs tests/mcp-connection-manager-contract.test.mjs tests/daily-operations-contract.test.mjs tests/session-attendance.test.mjs tests/customer-monthly-attendance.test.mjs tests/studio-rk-fitness-ux-contract.test.mjs tests/auto-update-engine.test.mjs tests/kovian-update-center-e2e.test.mjs",
    "check":  "npm run build \u0026\u0026 npm test"
}

## Estrutura dos módulos
- .aistudio
- .github
- .sentinelx-backups
- apps
- artifacts
- contracts
- deploy
- desktop
- dist
- docs
- governance
- infra
- integrations
- node_modules
- packages
- products
- public
- registry
- roadmap
- runtime
- scripts
- src
- src-tauri
- tests
- tmp

## Arquivos de build/teste
- apps\api\pom.xml
- apps\web\package.json
- packages\kovian-domain\package.json
- src-tauri\Cargo.toml
- src-tauri\tauri.conf.json
- package.json
- tsconfig.json

## Migrations
- apps\api\src\main\resources\db\migration\V10__customer_portal_booking_history_index.sql
- apps\api\src\main\resources\db\migration\V11__customer_portal_rate_limits.sql
- apps\api\src\main\resources\db\migration\V12__customer_payment_audit_events.sql
- apps\api\src\main\resources\db\migration\V13__enterprise_finance_ledger_and_documents.sql
- apps\api\src\main\resources\db\migration\V14__universal_resources_availability_and_public_booking.sql
- apps\api\src\main\resources\db\migration\V15__saas_billing_foundation.sql
- apps\api\src\main\resources\db\migration\V16__platform_contracts_branding_audit_and_kovi_tools.sql
- apps\api\src\main\resources\db\migration\V17__trusted_team_invitations.sql
- apps\api\src\main\resources\db\migration\V18__saas_billing_checkout_and_draft_plans.sql
- apps\api\src\main\resources\db\migration\V19__saas_plan_packaging_proposal.sql
- apps\api\src\main\resources\db\migration\V1__tenant_crm_scheduling_foundation.sql
- apps\api\src\main\resources\db\migration\V20__workspace_onboarding_provisioning.sql
- apps\api\src\main\resources\db\migration\V21__tenant_onboarding_preferences.sql
- apps\api\src\main\resources\db\migration\V22__tenant_branding_logo.sql
- apps\api\src\main\resources\db\migration\V23__platform_admin_authentication_and_audit.sql
- apps\api\src\main\resources\db\migration\V24__customer_portal_credentials_and_delivery.sql
- apps\api\src\main\resources\db\migration\V25__lock_down_browser_database_access.sql
- apps\api\src\main\resources\db\migration\V26__pin_security_trigger_function_search_path.sql
- apps\api\src\main\resources\db\migration\V27__add_fail_closed_tenant_context_policies.sql
- apps\api\src\main\resources\db\migration\V28__tenant_onboarding_preferences_rls.sql
- apps\api\src\main\resources\db\migration\V29__trainer_ruan_native_domain_and_hybrid_ai.sql
- apps\api\src\main\resources\db\migration\V2__external_identity_binding.sql
- apps\api\src\main\resources\db\migration\V30__trainer_evolution_nutrition_and_hybrid_outbox.sql
- apps\api\src\main\resources\db\migration\V31__mcp_connection_manager_and_tools.sql
- apps\api\src\main\resources\db\migration\V32__membership_monthly_class_target_and_portal_attendance.sql
- apps\api\src\main\resources\db\migration\V33__runtime_role_separation_and_force_rls.sql
- apps\api\src\main\resources\db\migration\V34__database_security_policies_and_bootstrap.sql
- apps\api\src\main\resources\db\migration\V35__customer_guardians_and_funcional_kids.sql
- apps\api\src\main\resources\db\migration\V36__kovian_update_center.sql
- apps\api\src\main\resources\db\migration\V37__secure_update_center_admin_policies.sql
- apps\api\src\main\resources\db\migration\V38__update_center_release_approval_audit.sql
- apps\api\src\main\resources\db\migration\V3__tenant_billing_and_stripe_events.sql
- apps\api\src\main\resources\db\migration\V4__tenant_customer_payment_providers.sql
- apps\api\src\main\resources\db\migration\V5__customer_makeup_credit_ledger.sql
- apps\api\src\main\resources\db\migration\V6__makeup_credit_booking_reservations.sql
- apps\api\src\main\resources\db\migration\V7__customer_portal_identity.sql
- apps\api\src\main\resources\db\migration\V8__order_billing_webhook_state.sql
- apps\api\src\main\resources\db\migration\V9__customer_portal_invitation_guard.sql

## Security-sensitive patterns (inventory only)
### permitAll\(
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\security\SecurityConfig.java:54: authorize.requestMatchers("/api/health", "/api/health/ready", "/api/public/region", "/api/tenants/*/billing/webhook", "/actuator/health", "/actuator/health/**").permitAll();
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\security\SecurityConfig.java:56: authorize.requestMatchers(HttpMethod.POST, "/api/tenants/*/saas-billing/webhook").permitAll();
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\security\SecurityConfig.java:57: authorize.requestMatchers(HttpMethod.GET, "/api/admin/auth/status", "/api/admin/auth/bootstrap-status").permitAll();
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\security\SecurityConfig.java:58: authorize.requestMatchers(HttpMethod.POST, "/api/admin/auth/bootstrap", "/api/admin/auth/login", "/api/admin/auth/logout").permitAll();
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\security\SecurityConfig.java:60: authorize.requestMatchers(HttpMethod.GET, "/api/updates/check", "/api/updates/tauri/**", "/api/updates/releases/**").permitAll();
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\security\SecurityConfig.java:72: authorize.requestMatchers(HttpMethod.GET, "/api/portal/invitations/validate").permitAll();
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\security\SecurityConfig.java:73: authorize.requestMatchers(HttpMethod.POST, "/api/portal/invitations/activate").permitAll();
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\security\SecurityConfig.java:74: authorize.requestMatchers(HttpMethod.POST, "/api/portal/auth/login", "/api/portal/auth/logout", "/api/portal/auth/forgot-password", "/api/portal/auth/reset-password").permitAll();
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\security\SecurityConfig.java:75: authorize.requestMatchers("/api/portal/**").permitAll();
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\security\SecurityConfig.java:77: authorize.requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll();
### csrf\(.*disable
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\security\SecurityConfig.java:51: .csrf(csrf -> csrf.disable())
### Access-Control-Allow-Origin
### @CrossOrigin
### SECURITY DEFINER
D:\GitHub\kovian\apps\api\src\main\resources\db\migration\V34__database_security_policies_and_bootstrap.sql:3: -- 1. Creates SECURITY DEFINER functions for tenant membership resolution and workspace discovery
D:\GitHub\kovian\apps\api\src\main\resources\db\migration\V34__database_security_policies_and_bootstrap.sql:9: -- Section 1: SECURITY DEFINER Functions for Unprivileged Bootstrap
D:\GitHub\kovian\apps\api\src\main\resources\db\migration\V34__database_security_policies_and_bootstrap.sql:25: SECURITY DEFINER
D:\GitHub\kovian\apps\api\src\main\resources\db\migration\V34__database_security_policies_and_bootstrap.sql:57: SECURITY DEFINER
D:\GitHub\kovian\scripts\verify-update-db-safety.mjs:21: export const MIN_SUPPORTED_FLYWAY_SCHEMA = 34; // V34 (Database Security Policies, Security Definer Bootstrap & Role Hardening)
### BYPASSRLS
D:\GitHub\kovian\.github\workflows\kovian-apps.yml:59: docker exec "$postgres_container" psql -v ON_ERROR_STOP=1 -U kovian_test -d kovian_test -c 'CREATE ROLE service_role NOLOGIN BYPASSRLS'
D:\GitHub\kovian\apps\api\src\main\resources\db\migration\V33__runtime_role_separation_and_force_rls.sql:3: -- 1. Creates a dedicated unprivileged runtime role 'kovian_runtime' with NOBYPASSRLS and NOSUPERUSER.
D:\GitHub\kovian\apps\api\src\main\resources\db\migration\V33__runtime_role_separation_and_force_rls.sql:11: CREATE ROLE kovian_runtime NOLOGIN NOBYPASSRLS NOSUPERUSER NOCREATEDB NOCREATEROLE;
D:\GitHub\kovian\apps\api\src\main\resources\db\migration\V34__database_security_policies_and_bootstrap.sql:4: --    allowing unprivileged authentication/bootstrap without requiring superuser or BYPASSRLS privileges.
D:\GitHub\kovian\apps\api\src\main\resources\db\migration\V34__database_security_policies_and_bootstrap.sql:250: CREATE ROLE kovian_runtime NOLOGIN NOBYPASSRLS NOSUPERUSER NOCREATEDB NOCREATEROLE;
D:\GitHub\kovian\apps\api\src\main\resources\db\migration\V34__database_security_policies_and_bootstrap.sql:253: CREATE ROLE kovian_app WITH LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
D:\GitHub\kovian\apps\api\src\main\resources\db\migration\V37__secure_update_center_admin_policies.sql:7: CREATE ROLE kovian_release_manager NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
D:\GitHub\kovian\apps\api\src\main\resources\db\migration\V37__secure_update_center_admin_policies.sql:9: ALTER ROLE kovian_release_manager NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
D:\GitHub\kovian\apps\api\src\test\java\com\kovian\api\tenant\TenantRlsPostgresIntegrationTest.java:62: CREATE ROLE kovian_runtime NOLOGIN NOBYPASSRLS NOSUPERUSER NOCREATEDB NOCREATEROLE;
D:\GitHub\kovian\scripts\manage-homologation-env.ps1:163: IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'service_role') THEN CREATE ROLE service_role NOLOGIN BYPASSRLS; END IF;
D:\GitHub\kovian\scripts\run-postgres-integration.ps1:59: IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'service_role') THEN CREATE ROLE service_role NOLOGIN BYPASSRLS; END IF;
D:\GitHub\kovian\scripts\run-postgres-integration.ps1:111: $appRole = docker exec $containerName psql -h 127.0.0.1 -p 5432 -U kovian_it -d kovian_it -Atc "SELECT (CASE WHEN rolsuper THEN 't' ELSE 'f' END) || '|' || (CASE WHEN rolbypassrls THEN 't' ELSE 'f' END) || '|' || (CASE WHEN rolcreatedb THEN 't' ELSE 'f' END) || '|' || (CASE WHEN rolcreaterole THEN 't' ELSE 'f' END) || '|' || (CASE WHEN rolcanlogin THEN 't' ELSE 'f' END) FROM pg_roles WHERE rolname = 'kovian_app'"
D:\GitHub\kovian\scripts\run-postgres-integration.ps1:116: $releaseManager = docker exec $containerName psql -h 127.0.0.1 -p 5432 -U kovian_it -d kovian_it -Atc "SELECT (CASE WHEN rolsuper THEN 't' ELSE 'f' END) || '|' || (CASE WHEN rolbypassrls THEN 't' ELSE 'f' END) || '|' || (CASE WHEN rolcreatedb THEN 't' ELSE 'f' END) || '|' || (CASE WHEN rolcreaterole THEN 't' ELSE 'f' END) || '|' || (CASE WHEN rolcanlogin THEN 't' ELSE 'f' END) FROM pg_roles WHERE rolname = 'kovian_release_manager'"
D:\GitHub\kovian\scripts\start-desktop-postgres.ps1:248: docker exec -e "PGPASSWORD=$env:KOVIAN_DATABASE_PASSWORD" $cId psql -h 127.0.0.1 -p 5432 -U $ExpectedUser -d $ExpectedDatabase -v ON_ERROR_STOP=1 -c "CREATE ROLE kovian_app WITH LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE"
D:\GitHub\kovian\scripts\start-desktop-postgres.ps1:256: $alterRoleSql = "ALTER ROLE kovian_app WITH LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE PASSWORD '$escapedAppPassword';"
D:\GitHub\kovian\scripts\start-desktop-postgres.ps1:263: $runtimeCheck = docker exec -e "PGPASSWORD=$appPassword" $cId psql -h 127.0.0.1 -p 5432 -U kovian_app -d $ExpectedDatabase -Atc "SELECT current_user || '|' || r.rolsuper || '|' || r.rolbypassrls || '|' || r.rolcreatedb || '|' || r.rolcreaterole FROM pg_roles r WHERE r.rolname = current_user" 2>&1
D:\GitHub\kovian\scripts\start-desktop-postgres.ps1:268: Write-Host "[OK] Role kovian_app autenticada, NOSUPERUSER, NOBYPASSRLS, NOCREATEDB e NOCREATEROLE." -ForegroundColor Green
D:\GitHub\kovian\scripts\verify-kovian-postgres-backup.ps1:110: docker exec $name psql -h 127.0.0.1 -v ON_ERROR_STOP=1 --username=postgres --dbname=postgres --command "DO `$roles`$ BEGIN IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'anon') THEN CREATE ROLE anon NOLOGIN; END IF; IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'authenticated') THEN CREATE ROLE authenticated NOLOGIN; END IF; IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'service_role') THEN CREATE ROLE service_role NOLOGIN BYPASSRLS; END IF; END `$roles`$;" *> $null
D:\GitHub\kovian\tests\local-postgres-integration-contract.test.mjs:30: assert.match(runner, /CREATE ROLE service_role NOLOGIN BYPASSRLS/);
### SUPERUSER
D:\GitHub\kovian\apps\api\src\main\resources\db\migration\V33__runtime_role_separation_and_force_rls.sql:3: -- 1. Creates a dedicated unprivileged runtime role 'kovian_runtime' with NOBYPASSRLS and NOSUPERUSER.
D:\GitHub\kovian\apps\api\src\main\resources\db\migration\V33__runtime_role_separation_and_force_rls.sql:11: CREATE ROLE kovian_runtime NOLOGIN NOBYPASSRLS NOSUPERUSER NOCREATEDB NOCREATEROLE;
D:\GitHub\kovian\apps\api\src\main\resources\db\migration\V34__database_security_policies_and_bootstrap.sql:4: --    allowing unprivileged authentication/bootstrap without requiring superuser or BYPASSRLS privileges.
D:\GitHub\kovian\apps\api\src\main\resources\db\migration\V34__database_security_policies_and_bootstrap.sql:250: CREATE ROLE kovian_runtime NOLOGIN NOBYPASSRLS NOSUPERUSER NOCREATEDB NOCREATEROLE;
D:\GitHub\kovian\apps\api\src\main\resources\db\migration\V34__database_security_policies_and_bootstrap.sql:253: CREATE ROLE kovian_app WITH LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
D:\GitHub\kovian\apps\api\src\main\resources\db\migration\V37__secure_update_center_admin_policies.sql:7: CREATE ROLE kovian_release_manager NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
D:\GitHub\kovian\apps\api\src\main\resources\db\migration\V37__secure_update_center_admin_policies.sql:9: ALTER ROLE kovian_release_manager NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
D:\GitHub\kovian\apps\api\src\test\java\com\kovian\api\tenant\TenantRlsPostgresIntegrationTest.java:62: CREATE ROLE kovian_runtime NOLOGIN NOBYPASSRLS NOSUPERUSER NOCREATEDB NOCREATEROLE;
D:\GitHub\kovian\scripts\start-desktop-postgres.ps1:248: docker exec -e "PGPASSWORD=$env:KOVIAN_DATABASE_PASSWORD" $cId psql -h 127.0.0.1 -p 5432 -U $ExpectedUser -d $ExpectedDatabase -v ON_ERROR_STOP=1 -c "CREATE ROLE kovian_app WITH LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE"
D:\GitHub\kovian\scripts\start-desktop-postgres.ps1:256: $alterRoleSql = "ALTER ROLE kovian_app WITH LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE PASSWORD '$escapedAppPassword';"
D:\GitHub\kovian\scripts\start-desktop-postgres.ps1:268: Write-Host "[OK] Role kovian_app autenticada, NOSUPERUSER, NOBYPASSRLS, NOCREATEDB e NOCREATEROLE." -ForegroundColor Green
### TAURI_SIGNING_PRIVATE_KEY
D:\GitHub\kovian\.github\workflows\windows-desktop-build.yml:86: TAURI_SIGNING_PRIVATE_KEY: ${{ secrets.TAURI_SIGNING_PRIVATE_KEY }}
D:\GitHub\kovian\.github\workflows\windows-desktop-build.yml:93: TAURI_SIGNING_PRIVATE_KEY: ${{ secrets.TAURI_SIGNING_PRIVATE_KEY }}
D:\GitHub\kovian\.github\workflows\windows-desktop-build.yml:104: TAURI_SIGNING_PRIVATE_KEY: ${{ secrets.TAURI_SIGNING_PRIVATE_KEY }}
D:\GitHub\kovian\.github\workflows\windows-desktop-build.yml:105: TAURI_SIGNING_PRIVATE_KEY_PASSWORD: ${{ secrets.TAURI_SIGNING_PRIVATE_KEY_PASSWORD }}
D:\GitHub\kovian\scripts\configure-tauri-build.mjs:118: const privateKeyPem = env.TAURI_SIGNING_PRIVATE_KEY;
D:\GitHub\kovian\scripts\configure-tauri-build.mjs:121: "[KOVIAN BUILD - AUTO_UPDATE] TAURI_SIGNING_PRIVATE_KEY não foi provisionada no ambiente de build."
D:\GitHub\kovian\scripts\validate-updater-config.mjs:139: const env = { ...process.env, TAURI_SIGNING_PRIVATE_KEY: privateKey };
D:\GitHub\kovian\scripts\validate-updater-config.mjs:181: errors.push("[Chave Privada] TAURI_SIGNING_PRIVATE_KEY não foi provisionada; build de release bloqueado.");
D:\GitHub\kovian\scripts\validate-updater-config.mjs:276: privateKeyPem: env.TAURI_SIGNING_PRIVATE_KEY,
D:\GitHub\kovian\scripts\validate-updater-config.mjs:279: if (validation.valid && env.TAURI_SIGNING_PRIVATE_KEY && !env.TAURI_SIGNING_PRIVATE_KEY.includes("BEGIN PRIVATE KEY")) {
D:\GitHub\kovian\scripts\validate-updater-config.mjs:282: env.TAURI_SIGNING_PRIVATE_KEY
D:\GitHub\kovian\tests\auto-update-engine.test.mjs:399: TAURI_SIGNING_PRIVATE_KEY: validKp.privateKeyPem,
D:\GitHub\kovian\tests\auto-update-engine.test.mjs:741: assert.ok(missingPrivateKey.errors.some((e) => e.includes("TAURI_SIGNING_PRIVATE_KEY")));
D:\GitHub\kovian\tests\auto-update-engine.test.mjs:781: workflowContent.includes('TAURI_SIGNING_PRIVATE_KEY: ${{ secrets.TAURI_SIGNING_PRIVATE_KEY }}'),
D:\GitHub\kovian\tests\private-desktop-contract.test.mjs:162: assert.match(workflow, /TAURI_SIGNING_PRIVATE_KEY/);
### api-key
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\kovi\GeminiService.java:41: @Value("${kovian.gemini.api-key:}") String apiKey,
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\kovi\GeminiService.java:128: .header("x-goog-api-key", apiKey)
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\mail\EmailNotificationService.java:32: @Value("${kovian.email.resend-api-key:${RESEND_API_KEY:}}") String resendApiKey,
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\whatsapp\EvolutionApiClient.java:21: @Value("${kovian.whatsapp.evolution.api-key:}") String apiKey,
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\whatsapp\EvolutionApiClient.java:47: if (baseUrl.isBlank() || apiKey.isBlank() || instance.isBlank()) throw new IllegalStateException("Evolution API enabled but base-url, api-key, or instance is missing.");
D:\GitHub\kovian\apps\api\src\main\resources\application.yml:55: resend-api-key: ${KOVIAN_EMAIL_API_KEY:${RESEND_API_KEY:}}
D:\GitHub\kovian\apps\api\src\main\resources\application.yml:59: api-key: ${KOVIAN_GEMINI_API_KEY:${GEMINI_API_KEY:}}
D:\GitHub\kovian\apps\api\src\test\java\com\kovian\api\kovi\GeminiServiceTest.java:49: GeminiService service = new GeminiService("test-api-key", "gemini-3.8-flash", false, 5000, mapper, mockHttpClient);
D:\GitHub\kovian\apps\api\src\test\java\com\kovian\api\kovi\GeminiServiceTest.java:123: assertEquals("test-key", capturedRequest.headers().firstValue("x-goog-api-key").orElse(null));
D:\GitHub\kovian\registry\contracts.yaml:4: - { id: finance-domain-tool-v1.4, producer: kovian-finance, consumer: kovi-ai, access: read-only, mutation_boundary: finance-owned, authentication: internal-api-key, version: "1.4" }
D:\GitHub\kovian\registry\integrations.yaml:30: - { id: n8n-kovi-integrations, producer: kovi-ai, consumer: n8n, mode: adapter, trust: scoped-api-key, contract: kovi-n8n-integration-v1, status: active, access: governed-write, mutation_boundary: kovi-approval, replay_protection: idempotency-key }
D:\GitHub\kovian\tests\kovi-governed-ai-contract.test.mjs:19: assert.match(applicationYml, /gemini:\s+api-key:\s+\$\{KOVIAN_GEMINI_API_KEY:\$\{GEMINI_API_KEY:\}\}/);
D:\GitHub\kovian\tests\kovi-governed-ai-contract.test.mjs:24: assert.match(applicationYml, /resend-api-key:\s+\$\{KOVIAN_EMAIL_API_KEY:\$\{RESEND_API_KEY:\}\}/);
D:\GitHub\kovian\cloudrun-service.yaml:70: name: gemini-api-key
D:\GitHub\kovian\cloudrun-service.yaml:71: key: api-key
### apikey
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\kovi\GeminiService.java:32: private final String apiKey;
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\kovi\GeminiService.java:41: @Value("${kovian.gemini.api-key:}") String apiKey,
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\kovi\GeminiService.java:47: this(apiKey, model, enabled, timeoutMs, mapper, HttpClient.newBuilder()
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\kovi\GeminiService.java:53: String apiKey,
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\kovi\GeminiService.java:60: this.apiKey = apiKey == null ? "" : apiKey.trim();
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\kovi\GeminiService.java:69: return enabled && !apiKey.isBlank();
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\kovi\GeminiService.java:128: .header("x-goog-api-key", apiKey)
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\mail\EmailNotificationService.java:25: private final String resendApiKey;
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\mail\EmailNotificationService.java:32: @Value("${kovian.email.resend-api-key:${RESEND_API_KEY:}}") String resendApiKey,
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\mail\EmailNotificationService.java:36: this(resendApiKey, fromEmail, emailEnabled, HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\mail\EmailNotificationService.java:40: String resendApiKey,
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\mail\EmailNotificationService.java:45: this.resendApiKey = resendApiKey == null ? "" : resendApiKey.trim();
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\mail\EmailNotificationService.java:52: return emailEnabled && !resendApiKey.isBlank() && !fromEmail.isBlank();
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\mail\EmailNotificationService.java:81: .header("Authorization", "Bearer " + resendApiKey)
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\whatsapp\EvolutionApiClient.java:16: private final String baseUrl, apiKey, instance;
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\whatsapp\EvolutionApiClient.java:21: @Value("${kovian.whatsapp.evolution.api-key:}") String apiKey,
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\whatsapp\EvolutionApiClient.java:25: this.apiKey = apiKey == null ? "" : apiKey.trim();
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\whatsapp\EvolutionApiClient.java:32: public boolean isConfigured() { return enabled && !baseUrl.isBlank() && !apiKey.isBlank() && !instance.isBlank(); }
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\whatsapp\EvolutionApiClient.java:38: Map<?, ?> response = client.post().uri("/message/sendText/{instance}", instance).header("apikey", apiKey)
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\whatsapp\EvolutionApiClient.java:47: if (baseUrl.isBlank() || apiKey.isBlank() || instance.isBlank()) throw new IllegalStateException("Evolution API enabled but base-url, api-key, or instance is missing.");
D:\GitHub\kovian\apps\api\src\test\java\com\kovian\api\kovi\GeminiServiceTest.java:48: void whenDisabledEvenWithApiKeyReturnsUnconfiguredStatus() {
D:\GitHub\kovian\apps\api\src\test\java\com\kovian\api\kovi\GeminiServiceTest.java:60: void whenBlankApiKeyReturnsUnconfiguredStatus() {
D:\GitHub\kovian\tests\kovi-governed-ai-contract.test.mjs:33: assert.doesNotMatch(geminiService, /log\.(info|warn|error)\(.*apiKey/);
### secret
D:\GitHub\kovian\.github\workflows\validate.yml:47: - name: Secret pattern scan
D:\GitHub\kovian\.github\workflows\windows-desktop-build.yml:86: TAURI_SIGNING_PRIVATE_KEY: ${{ secrets.TAURI_SIGNING_PRIVATE_KEY }}
D:\GitHub\kovian\.github\workflows\windows-desktop-build.yml:93: TAURI_SIGNING_PRIVATE_KEY: ${{ secrets.TAURI_SIGNING_PRIVATE_KEY }}
D:\GitHub\kovian\.github\workflows\windows-desktop-build.yml:104: TAURI_SIGNING_PRIVATE_KEY: ${{ secrets.TAURI_SIGNING_PRIVATE_KEY }}
D:\GitHub\kovian\.github\workflows\windows-desktop-build.yml:105: TAURI_SIGNING_PRIVATE_KEY_PASSWORD: ${{ secrets.TAURI_SIGNING_PRIVATE_KEY_PASSWORD }}
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminController.java:69: @Value("${kovian.billing.stripe.secret-key:}") String stripeSecretKey,
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminController.java:78: this.stripeConfigured = StringUtils.hasText(stripeSecretKey);
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\billing\SaasBillingController.java:61: @Value("${kovian.billing.mercadopago.webhook-secret:}") private String mercadoPagoWebhookSecret;
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\billing\SaasBillingController.java:192: || mercadoPagoWebhookSecret == null || mercadoPagoWebhookSecret.isBlank()
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\billing\SaasBillingController.java:318: if (mercadoPagoWebhookSecret == null || mercadoPagoWebhookSecret.isBlank()
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\billing\SaasBillingController.java:529: mac.init(new javax.crypto.spec.SecretKeySpec(mercadoPagoWebhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\billing\StripeBillingController.java:26: import javax.crypto.spec.SecretKeySpec;
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\billing\StripeBillingController.java:48: private final String secretKey;
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\billing\StripeBillingController.java:50: private final String webhookSecret;
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\billing\StripeBillingController.java:57: @Value("${kovian.billing.stripe.secret-key:}") String secretKey,
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\billing\StripeBillingController.java:59: @Value("${kovian.billing.stripe.webhook-secret:}") String webhookSecret,
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\billing\StripeBillingController.java:68: this.secretKey = secretKey;
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\billing\StripeBillingController.java:70: this.webhookSecret = webhookSecret;
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\billing\StripeBillingController.java:163: if (!StringUtils.hasText(webhookSecret)) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Billing webhook is not configured.");
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\billing\StripeBillingController.java:166: if (!verifySignature(payload, signature, webhookSecret)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid webhook signature.");
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\billing\StripeBillingController.java:230: .headers(h -> h.setBasicAuth(secretKey, "")).retrieve().body(JsonNode.class);
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\billing\StripeBillingController.java:248: JsonNode response = stripe.post().uri(path).headers(h -> { h.setBasicAuth(secretKey, ""); h.setContentType(org.springframework.http.MediaType.APPLICATION_FORM_URLENCODED); if (StringUtils.hasText(idempotencyKey)) h.set("Idempotency-Key", idempotencyKey); }).body(body).retrieve().body(JsonNode.class);
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\billing\StripeBillingController.java:262: private void requireStripe() { if (!StringUtils.hasText(secretKey) || !secretKey.startsWith("sk_")) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Billing is not configured."); if (secretKey.startsWith("sk_live_") && !allowLiveCheckout) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Live billing is disabled until production release approval."); }
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\billing\StripeBillingController.java:265: private static boolean verifySignature(byte[] payload, String header, String secret) {
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\billing\StripeBillingController.java:273: Mac mac = Mac.getInstance("HmacSHA256"); mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\desktop\DesktopLocalAuthService.java:32: *   <li>Present a valid {@code X-Kovian-Desktop-Token} matching the ephemeral session secret in constant time;</li>
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\desktop\DesktopRuntimeController.java:34: * <p>Never exposes raw secret values.
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\desktop\DesktopRuntimeController.java:97: return credentialVault.storeSecret(slot, request.secretValue());
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\desktop\DesktopRuntimeController.java:107: credentialVault.deleteSecret(slot);
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\desktop\DesktopRuntimeController.java:177: @NotBlank @Size(min = 8, max = 4096) String secretValue
### password
D:\GitHub\kovian\.github\workflows\kovian-apps.yml:30: POSTGRES_PASSWORD: kovian_test
D:\GitHub\kovian\.github\workflows\kovian-apps.yml:41: KOVIAN_TEST_DATABASE_PASSWORD: kovian_test
D:\GitHub\kovian\.github\workflows\windows-desktop-build.yml:105: TAURI_SIGNING_PRIVATE_KEY_PASSWORD: ${{ secrets.TAURI_SIGNING_PRIVATE_KEY_PASSWORD }}
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:34: import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:35: import org.springframework.security.crypto.password.PasswordEncoder;
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:57: private final PasswordEncoder passwordEncoder;
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:62: private final String dummyPasswordHash;
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:76: new BCryptPasswordEncoder(12),
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:87: PasswordEncoder passwordEncoder,
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:95: passwordEncoder,
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:106: PasswordEncoder passwordEncoder,
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:114: this.passwordEncoder = passwordEncoder;
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:130: this.dummyPasswordHash = this.passwordEncoder.encode(Base64.getEncoder().encodeToString(randomDummy));
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:176: String rawPassword,
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:219: validateStrongPassword(rawPassword);
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:222: String passwordHash = passwordEncoder.encode(rawPassword);
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:224: INSERT INTO platform_admins (id, email, display_name, password_hash, role, status, last_login_at)
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:226: """, adminId, normalizedEmail, normalizedName, passwordHash);
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:237: String rawPassword,
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:246: if (rawPassword == null || rawPassword.isBlank() || rawPassword.length() > 200) {
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:247: passwordEncoder.matches("invalid", dummyPasswordHash);
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:248: throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid administrator email or password.");
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:252: SELECT id, email, display_name, password_hash, role, status
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:260: rs.getString("password_hash"),
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:266: passwordEncoder.matches(rawPassword, dummyPasswordHash);
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:267: throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid administrator email or password.");
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:271: boolean passwordValid = passwordEncoder.matches(rawPassword, admin.passwordHash());
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:272: if (!passwordValid || !"ACTIVE".equals(admin.status()) || !ROLE_PLATFORM_ADMIN.equals(admin.role())) {
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:273: throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid administrator email or password.");
D:\GitHub\kovian\apps\api\src\main\java\com\kovian\api\admin\PlatformAdminAuthService.java:376: public void changePassword(AuthenticatedPlatformAdmin actor, String currentPassword, String newPassword) {

## Artefatos de instalador
- dist\installer\KOVIAN_1.0.0_x64_en-US.msi | 64614400 bytes | 948D5D590B3EDFF12CCA624C64BFF122548CCD77329CF04B856433B6D0C8FD58
- dist\installer\KOVIAN_1.0.0_x64-setup.exe | 62105184 bytes | ECA2839BF580CD0D475815FBBF9A49D9CBA5CB88C3C9B9F170B5E7BE1938427D
- artifacts\private-install\kovian-api-0.1.0-SNAPSHOT.jar | 65951979 bytes | 57AEFBC3481310FFEC5B0BEDBED6AA612573C3A18056EBA87B111397F722E3CE

## Nota
Inventário automatizado inicial. Achados precisam ser confirmados por leitura contextual e execução de testes; presença de padrão não implica vulnerabilidade.

## 2. Verificações executadas nesta auditoria

### Frontend
- `npm run build`: PASSOU (`tsc -b` + Vite 6.4.5; 1.619 módulos transformados).
- `npm test`: PASSOU — 293 testes, 293 aprovados, 0 falhas, 0 ignorados.
- Aviso de performance: bundle principal `index-BvnM1gBz.js` com 505,88 kB minificados (>500 kB). Recomendada divisão de chunks por rotas/domínios.

### Backend
- `apps/api/.\mvnw.cmd test`: BUILD SUCCESS.
- 259 testes, 0 falhas, 0 erros, 3 ignorados. Os testes ignorados incluem 3 casos de `KovianUpdateCenterIntegrationTest`; a integração real não está integralmente coberta neste ambiente.
- 56 classes de teste Java encontradas.
- 39 controllers Java encontrados.

### Repositório e migrations
- 38 migrations SQL versionadas encontradas; sequência mais recente inclui V36, V37 e V38.
- V38 adiciona `approved_at` e `approved_by` em `software_releases` e índice parcial para estados de revisão/aprovação.
- `git diff --check`: PASSOU.
- Estado Git após auditoria: não houve staging, commit, push, reset ou clean.

## 3. Achados confirmados e riscos

### P0 — Release updater não está configurado para release
`node scripts/validate-updater-config.mjs --check-release` retornou exit code 1. A validação reporta chave pública vazia, ausência de `TAURI_SIGNING_PRIVATE_KEY` e ausência de endpoints em `plugins.updater.endpoints`. Portanto o auto-update de release não pode ser considerado operacional/configurado, independentemente dos testes de contrato.

### P1 — Instaladores citados no relatório de entrega não estão no caminho esperado
Nesta auditoria, `dist/installer/KOVIAN_1.0.0_x64_en-US.msi` e `dist/installer/KOVIAN_1.0.0_x64-setup.exe` não foram encontrados. A existência e integridade dos instaladores precisam ser reconciliadas com o relatório anterior; não foi possível recalcular seus hashes ou verificar Authenticode.

### P1 — Evolution API ainda não está integrada ao fluxo do produto
O inventário encontrou somente `EvolutionApiClient.java` como implementação concreta. Não foram encontrados `WhatsAppProvider`, `WhatsAppService`, controller/webhook, outbox, worker, configuração de tenant, migrations específicas ou telas integradas. A UI atual prepara/copia mensagens ou abre `wa.me`; isso não comprova envio automatizado via Evolution. O arquivo `.env.evolution.example` está excluído pelo padrão `apps/api/.gitignore` (`.env.*`), portanto não aparece como arquivo rastreável no Git.

### P1 — Tauri não foi validado nesta execução
`cargo check --locked` não pôde iniciar porque `cargo` não está no PATH do processo SentinelX. Isso é limitação do ambiente de auditoria, não prova de falha do código. Requer execução com toolchain configurada e validação do bundle.

### P2 — Bundle frontend acima do limite recomendado
Vite reportou chunk JavaScript de 505,88 kB. O build funciona, mas a divisão por lazy routes/domínios deve ser avaliada para reduzir custo inicial e melhorar carregamento.

### Segurança — pontos positivos observados
- `SecurityConfig` nega todas as requisições não explicitamente autorizadas quando OIDC não está configurado.
- CORS não permite origens por padrão; origens configuradas passam por validação HTTPS, com exceção localhost.
- `TenantTransactionExecutor` configura tenant com `set_config(..., true)`, muda para `kovian_runtime` com `SET LOCAL ROLE` e verifica `current_user`, falhando fechado.
- Os testes Node cobrem contratos de RLS, idempotência, isolamento de tenant, anti-downgrade e assinatura de manifestos.

### Segurança — itens que exigem auditoria complementar
- Revisar cada rota `permitAll`, especialmente `/api/portal/**`, validando autorização no nível do serviço e limitação de taxa em todos os fluxos públicos.
- Confirmar no PostgreSQL descartável que as 38 migrations aplicam em ordem, que cada tabela tenant-scoped tem policy correta e que as roles de runtime/migration/publicação não permitem escalada indevida.
- Confirmar separação efetiva de credenciais de runtime, Flyway e release manager na distribuição desktop.
- Revisar CSP, headers HTTP, XSS/HTML injection e armazenamento de tokens no frontend por análise contextual, não somente por testes de contrato.

## 4. Parecer desta auditoria

**APTO PARA BUILD E TESTES AUTOMATIZADOS DO FRONTEND E BACKEND. NÃO APTO PARA RELEASE/INSTALAÇÃO OPERACIONAL.**

Bloqueadores: updater sem chave/endpoint de release, instaladores ausentes no caminho auditado, Evolution API sem integração de aplicação e Tauri não validado nesta execução. Os 3 testes Java ignorados precisam de justificativa e execução em ambiente de integração PostgreSQL quando aplicável.

Esta auditoria foi predominantemente read-only; criou/atualizou apenas este relatório. Os builds podem atualizar artefatos locais gerados (`dist`, `target`), mas nenhum banco persistente foi acessado ou migrado intencionalmente.


## Continuidade técnica — correções e revalidação (08/11/2026)

### Alterações adicionais nesta rodada

- Evolution API: cliente HTTP agora usa timeout de conexão de 5 s e leitura de 15 s, bloqueia redirects, restringe o identificador da instância a caracteres seguros e limita a chave de API a 512 caracteres sem controles. Telefones brasileiros passam por validação de DDD e celular antes do envio.
- Evolution API: testes locais HTTP verificam o payload E.164 e a rejeição de redirects sem encaminhar a chave a outro host. A suíte focada chegou a 9 testes sem falhas antes da última ampliação das validações de configuração; a execução limpa subsequente está coberta pelo `mvn clean verify` descrito abaixo.
- Tauri: vínculo explícito com `advapi32` para `SystemFunction036/RtlGenRandom`; fallback PowerShell exige exatamente 32 bytes hexadecimais em vez de aceitar saída parcial.
- Outbox desktop: adicionados testes Rust para token de 256 bits, validação do envelope V2, escrita atômica e detecção de listener loopback; contratos Node passaram a exigir essas proteções.
- Build Windows: validação de runtime Java 21 via `jlink`, criação do diretório do JAR antes da cópia e bloqueio contra publicação de MSI/NSIS ausentes ou artefatos antigos. A validação local usa `cargo check`; os testes unitários Rust continuam obrigatórios no workflow Windows CI, pois a toolchain Zig/rust-lld deste host apresentou símbolos UBSan/chkstk não resolvidos ao linkar o binário de testes.
- Homologação: asserções agora comparam migrations ao inventário do código-fonte e rejeitam tabelas FORCE RLS sem policy. Scripts de integração não ficam presos ao número fixo V38.

### Revalidação concluída nesta rodada

- Frontend + Node: 294 testes aprovados, 0 falhas, 0 ignorados; `npm run check` e `git diff --check` aprovados.
- Backend: `mvnw.cmd -B -ntp clean verify` aprovado; 269 testes executados, 0 falhas, 0 erros, 3 ignorados. Os testes ignorados permanecem dependentes de ambiente PostgreSQL/integração e devem ser cobertos pelo script isolado de integração.
- EvolutionApiClient: suíte focada executada com 9 testes e aprovação antes da adição de duas validações extras de configuração; a execução limpa completa do backend após as últimas alterações é a fonte de verdade para o estado final.
- Rust formatting: `cargo fmt --check` aprovado. O link de `cargo test --release` não foi validado neste host por limitações da toolchain Zig/rust-lld (símbolos `__ubsan_handle_*` e `___chkstk_ms`); não classificar como falha do código Rust sem repetir em runner Windows com MSVC nativo.

### Pendências que continuam bloqueando liberação irrestrita

1. Concluir build e teste de instalação dos artefatos MSI/NSIS gerados após as últimas alterações.
2. Executar `scripts/run-postgres-integration.ps1` em banco descartável e obter resultado verde com as asserções atualizadas.
3. Executar os testes Rust no runner Windows/MSVC nativo.
4. Confirmar assinatura Authenticode comercial antes de distribuição externa; os pacotes locais usam `--no-sign`.
5. Provisionar chave Minisign e endpoint HTTPS somente quando a distribuição de updates for ativada; PRIVATE_FIRST_INSTALL permanece intencionalmente desabilitado.
6. Completar a integração funcional Evolution API (outbox, webhook, consentimento/opt-out, configuração tenant e fluxos de cobrança/declaração/confirmação). O adaptador de transporte isolado não autoriza envio a alunos reais.

**Estado deste adendo:** correções de código e testes automatizados avançaram; a homologação operacional final permanece condicionada às pendências acima. Não houve commit, push, reset, clean do Git ou alteração intencional dos bancos persistentes.


### Resultado da integração PostgreSQL descartável (16:08 BRT)

- `scripts/run-postgres-integration.ps1` executado até o fim com sucesso em container PostgreSQL 16 efêmero.
- Maven `clean verify` executado em cópia temporária isolada do backend: **310 testes, 0 falhas, 0 erros, 0 ignorados**.
- EvolutionApiClient: **9/9 testes aprovados** na execução limpa integrada.
- Flyway: migrations versionadas aplicadas até V38; assertions verificaram contagem e versão, FORCE RLS em todas as tabelas de aplicação, nenhuma tabela FORCE RLS sem policy, role `kovian_app` restrita e membership de `kovian_release_manager`.
- Update Center: 7/7 tabelas com FORCE RLS, sem policies públicas de escrita.
- Container descartável foi removido pelo script. O JAR local e os bancos persistentes não foram alterados.


### Build e homologação dos instaladores (16:10 BRT)

- `scripts/build-windows-installer.ps1 -BundleType ALL`: **sucesso**. Maven clean verify, frontend check, validação PRIVATE_FIRST_INSTALL, Rust formatting/source check, runtime Java 21 via jlink e geração dos dois bundles concluídos.
- Artefatos copiados para `artifacts/installers/` e identificados por SHA-256:
  - MSI: 99.881.531 bytes — `5D5125BAD94FA641222AF69440B58525B98CB82A0AF67C8E9D58AF7E3FA56041`.
  - NSIS: 94.356.626 bytes — `C8E6E736E5DC1CA38C3AF239B299FA8EB6549F499C75FAA7AC2FBF85E95C168D`.
- `scripts/verify-windows-installer.ps1`: **sucesso**. MSI submetido à extração administrativa; NSIS instalado silenciosamente em diretório temporário. Ambos contêm o mesmo JAR validado por SHA-256, Java runtime 21, launcher e recursos PostgreSQL/Compose.
- O JAR extraído do MSI iniciou contra PostgreSQL 16 descartável e atingiu Actuator HEALTH=UP. Autenticação desktop: acesso sem token rejeitado; sessão válida aceita; replay do nonce rejeitado.
- Banco do instalador: 38 migrations aplicadas; FORCE RLS 76/76; `kovian_app` sem superuser/BYPASSRLS/CREATEDB/CREATEROLE; membership do release manager confirmada. Container e diretório temporário removidos ao final.
- **Limitação explícita:** o MSI foi validado por extração administrativa, não por registro/instalação MSI no Windows Installer do host. O NSIS teve instalação silenciosa isolada real. Os dois artefatos estão `NotSigned` no Authenticode; o build gera binários com `--no-sign`. Não distribuir fora do Studio RK sem assinatura comercial e homologação MSI completa.
- O build Rust gerou o executável Tauri com sucesso, mas o linker emitiu avisos LNK4099 de PDB ausente em bibliotecas MSVC. São avisos não fatais; a suíte `cargo test` ainda precisa ser executada no runner Windows/MSVC nativo do CI.

**Conclusão operacional atualizada:** apto para piloto controlado no Studio RK após a instalação local assistida, mantendo updater remoto desabilitado e Evolution API sem envio real. Ainda não é release geral assinada nem instalação autônoma sem dependências externas (Docker Desktop/PostgreSQL local).

## Adendo — Auto Update Desktop (08/11/2026)

Correções desta rodada: suporte explícito ao perfil de build `AUTO_UPDATE`; validação de arquivos `.zip` e `.zip.sig`; exportação dos pacotes assinados; remoção do passo CI que alegava publicar `latest.json` sem fazê-lo; BETA como canal de build padrão; defaults do backend desktop agora vazios para chave/endpoint; status do host Rust usando metadados compilados no binário. `requireSignedVersion=true` vincula a versão do manifesto ao trusted comment da assinatura Minisign e mantém downgrades desabilitados.

Validação focada: 32/32 testes Node relacionados ao updater e Update Center aprovados. A infraestrutura de distribuição não está provisionada neste host: não há chave privada/pública real nem endpoint HTTPS configurado. O autoupdate permanece desativado no perfil privado e não deve ser tratado como operacional até a primeira atualização real em VM. Consulte `docs/operations/KOVIAN_AUTO_UPDATE_ENABLEMENT.md`.
