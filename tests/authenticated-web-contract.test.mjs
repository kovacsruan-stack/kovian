import { readFileSync } from 'node:fs';
import test from 'node:test';
import assert from 'node:assert/strict';

const gate = readFileSync(new URL('../apps/web/src/AuthGate.tsx', import.meta.url), 'utf8');
const client = readFileSync(new URL('../apps/web/src/lib/api.ts', import.meta.url), 'utf8');
const packageJson = JSON.parse(readFileSync(new URL('../apps/web/package.json', import.meta.url), 'utf8'));

test('live web mode fails closed when partially configured and does not fall back to demo', () => {
  assert.match(gate, /liveConfigStarted = Boolean\(config\.authority \|\| config\.clientId \|\| config\.apiBaseUrl\)/);
  assert.match(gate, /if \(!liveConfigComplete\) return <SetupError/);
  assert.match(gate, /if \(!liveConfigStarted\) return isDevelopmentBuild/);
  assert.match(gate, /pathname === "\/demo".*<DemoDashboard \/>/);
  assert.match(gate, /<LandingPage canSubscribe=\{false\}/);
  assert.match(gate, /const isDevelopmentBuild = import\.meta\.env\.DEV/);
  assert.doesNotMatch(gate, /seedCustomers|seedBookings|seedEntries/);
});

test('OIDC browser flow uses authorization code, PKCE-capable library and session-scoped storage', () => {
  assert.ok(packageJson.dependencies['oidc-client-ts']);
  assert.match(gate, /response_type: "code"/);
  assert.match(gate, /callbackParams\.has\("error"\)/);
  assert.match(gate, /providerError\.replace/);
  assert.match(gate, /WebStorageStateStore\(\{ store: window\.sessionStorage \}\)/);
  assert.match(gate, /automaticSilentRenew: false/);
  assert.match(gate, /loadUserInfo: false/);
  assert.doesNotMatch(gate, /loadUserInfo: true/);
  assert.match(gate, /WebStorageStateStore\(\{ store: window\.sessionStorage \}\)/);
  assert.match(gate, /kovian-onboarding:/);
  assert.doesNotMatch(gate, /WebStorageStateStore\(\{ store: window\.localStorage \}\)/);
});

test('live dashboard derives tenant scope from authorized workspaces and uses bearer-token API client', () => {
  assert.match(gate, /listWorkspaces\(options\)/);
  assert.match(gate, /listCustomers\(slug, apiOptions/);
  assert.match(gate, /listServices\(slug, apiOptions/);
  assert.match(gate, /listBookings\(slug, apiOptions/);
  assert.match(gate, /createCustomer\(selected\.tenantSlug/);
  assert.match(gate, /createService\(selected\.tenantSlug/);
  assert.match(gate, /updateBookingStatus\(selected\.tenantSlug/);
  assert.match(gate, /listTeamMembers\(slug, apiOptions\)/);
  assert.match(gate, /listAuditEvents\(selected\.tenantSlug, apiOptions, \{ limit: 100, offset: auditOffset, action, q, from, to \}\)/);
  assert.match(client, /headers\.set\("Authorization", `Bearer \$\{accessToken\}`\)/);
});

test('live dashboard uses tenant finance APIs without presenting demo balances or claiming bank execution', () => {
  assert.match(gate, /listFinanceAccounts/);
  assert.match(gate, /listFinanceDocuments/);
  assert.match(gate, /getFinanceTrialBalance/);
  assert.match(gate, /Financeiro opera por API tenant-scoped/);
  assert.match(gate, /provedores para cobrar os clientes e tributos ainda não estão integrados ao financeiro operacional/);
  assert.match(gate, /Nenhum saldo fictício foi exibido/);
});

test('live workspace exposes booking, session enrollment, contract and branding workflows through tenant-scoped API calls', () => {
  assert.match(gate, /createBooking\(selected\.tenantSlug/);
  assert.match(gate, /createSession\(selected\.tenantSlug/);
  assert.match(gate, /createMembershipContract\(selected\.tenantSlug/);
  assert.match(gate, /updateMembershipContractStatus\(selected\.tenantSlug/);
  assert.match(gate, /updateTenantBranding\(selected\.tenantSlug/);
  assert.match(gate, /shortName:brandingForm\.shortName\.trim\(\)\.toUpperCase\(\)/);
  assert.match(gate, /maxLength=\{3\}/);
  assert.match(gate, /pattern="\[A-Za-z0-9\]\{1,3\}"/);
  assert.match(gate, /const editService = \(service: Service\) =>/);
  assert.match(gate, /const submitServiceEdit = async/);
  assert.match(gate, /const submitCustomerEdit = async/);
  assert.match(gate, /role="dialog" aria-modal="true"/);
  assert.doesNotMatch(gate, /window\.prompt/);
  assert.match(gate, /enrollCustomer\(selected\.tenantSlug/);
  assert.match(gate, /checkInEnrollment\(selected\.tenantSlug/);
  assert.match(gate, /cancelEnrollment\(selected\.tenantSlug/);
});

test('live mutations validate user input and keep finance execution separate from contracts', () => {
  assert.match(gate, /start\.getTime\(\) <= Date\.now\(\)/);
  assert.match(gate, /end <= start/);
  assert.match(gate, /capacity < 1 \|\| capacity > 500/);
  assert.match(gate, /No demo financial values are shown/);
  assert.match(gate, /does not execute charges|n?o executa cobran?a|n??o executa cobran/i);
});

test('server-side search is tenant-scoped and team/audit UI is restricted to owner/admin', () => {
  assert.match(gate, /listCustomers\(slug, apiOptions, \{ q: searchQuery, limit: 20 \}\)/);
  assert.match(gate, /listServices\(slug, apiOptions, \{ q: searchQuery, limit: 20 \}\)/);
  assert.match(gate, /listBookings\(slug, apiOptions, \{ q: searchQuery, limit: 20 \}\)/);
  assert.match(gate, /listSessions\(slug, apiOptions, \{ q: searchQuery, limit: 20 \}\)/);
  assert.match(gate, /\["OWNER", "ADMIN"\]\.includes\(selected\.role\) \? listTeamMembers/);
  assert.match(gate, /!\["OWNER", "ADMIN"\]\.includes\(selected\.role\)/);
});

test('finance settlement form switches between document context and general selection without duplicating controls', () => {
  assert.match(gate, /!financeSettlementForm\.documentId && \["OWNER","ADMIN","MANAGER"\]\.includes\(selected\?\.role \?\? ""\) && financeDocuments\.some/);
  assert.match(gate, /Registrar baixa parcial ou total/);
  assert.match(gate, /Registrar baixa parcial\/total/);
});

test('SaaS subscription UI separates platform billing and starts paid checkout through the provider API', () => {
  assert.match(gate, /listSaasPlans\(selected\.tenantSlug, apiOptions\)/);
  assert.match(gate, /listSaasSubscription\(selected\.tenantSlug, apiOptions\)/);
  assert.match(gate, /startSaasSubscription\(selected\.tenantSlug, apiOptions, plan\.code, saasIdempotencyKey\)/);
  assert.match(gate, /plan\.priceAmount > 0/);
  assert.match(gate, /createSaasCheckout\(selected\.tenantSlug, apiOptions, plan\.code, saasIdempotencyKey\)/);
  assert.match(gate, /window\.location\.assign\(checkout\.checkoutUrl\)/);
  assert.match(client, /export function createSaasCheckout/);
  assert.match(client, /\/saas-billing\/checkout/);
  assert.match(gate, /Nenhuma cobrança foi criada/);
  assert.match(client, /export function cancelSaasSubscription/);
});

test('KOVI mutation tools require a different owner/admin approval and expose only tenant-scoped runs', () => {
  assert.match(gate, /listKoviTools\(selected\.tenantSlug, apiOptions\)/);
  assert.match(gate, /requestKoviCustomerCreate\(selected\.tenantSlug, apiOptions, koviRequestIdempotencyKey/);
  assert.match(gate, /koviLoadedTenantSlug!==selected\?\.tenantSlug/);
  assert.match(gate, /setKoviRequestIdempotencyKey\(createIdempotencyKey\(\)\)/);
  assert.match(gate, /approveKoviToolRun\(selected\.tenantSlug, apiOptions, run\.id\)/);
  assert.match(gate, /rejectKoviToolRun\(selected\.tenantSlug, apiOptions, run\.id\)/);
  assert.match(gate, /run\.requestedByMembershipId !== selected\?\.membershipId/);
  assert.match(gate, /koviDecisionToConfirm\?\.runId === run\.id/);
  assert.match(gate, /Confirmar e executar/);
  assert.match(gate, /Confirmar rejeição/);
  assert.match(gate, /Revisar dados da solicitação e resultado/);
  assert.match(gate, /Confira os dados acima antes de continuar/);
  assert.match(gate, /Nenhuma integra\S+o externa \S+ acionada/);
  assert.match(client, /export function listKoviToolRuns/);
  assert.match(client, /export function requestKoviCustomerCreate/);
  assert.match(client, /export function approveKoviToolRun/);
  assert.match(client, /export function rejectKoviToolRun/);
});

test('tenant audit viewer filters safely, discloses metadata on demand and exports only visible events', () => {
  assert.match(gate, /const filteredAuditEvents = auditLoadedTenantSlug === selected\?\.tenantSlug \? auditEvents : \[\]/);
  assert.match(gate, /koviLoadedTenantSlug === selected\?\.tenantSlug/);
  assert.match(gate, /saasLoadedTenantSlug === selected\?\.tenantSlug/);
  assert.match(gate, /const action = auditAction === "ALL" \? undefined : auditAction/);
  assert.match(gate, /window\.setTimeout\(\(\) => \{/);
  assert.match(gate, /setAuditSearchQuery\(auditSearch\.trim\(\)\)/);
  assert.match(gate, /setAuditActions\(\[\.\.\.new Set\(events\.map\(event => event\.action\)\)\]\.sort\(\)\)/);
  assert.match(gate, /visibleAuditActions, \...\(auditAction === "ALL"/);
  assert.match(gate, /setAuditHasMore\(events\.length === 100/);
  assert.match(gate, /Data inicial da auditoria/);
  assert.match(gate, /Data final da auditoria/);
  assert.match(gate, /auditDateFrom > auditDateTo/);
  assert.match(gate, /const to = endDate \? endDate\.toISOString\(\) : undefined/);
  assert.match(client, /export type AuditEventQuery/);
  assert.match(client, /params\.set\("action", query\.action\.trim\(\)\)/);
  assert.match(client, /params\.set\("q", query\.q\.trim\(\)\)/);
  assert.match(gate, /Pesquisar eventos de auditoria/);
  assert.match(gate, /Ver metadados e identificadores/);
  assert.match(gate, /downloadCsv\(exportName\("kovian-auditoria"\)/);
  assert.match(gate, /filteredAuditEvents\.map\(event => \[event\.occurredAt, event\.action, event\.resourceType/);
  assert.match(gate, /Paginação de 100 eventos por página/);
  assert.match(gate, /Eventos anteriores/);
  assert.match(gate, /Eventos mais recentes/);
  const css = readFileSync(new URL('../apps/web/src/styles.css', import.meta.url), 'utf8');
  assert.match(css, /\.live-audit-filters/);
  assert.match(css, /@media\(max-width:700px\)\{\.live-audit-filters\{grid-template-columns:1fr\}/);
});

test('live CSV exports include UTF-8 BOM, semicolon delimiter, escaping and spreadsheet formula protection', () => {
  assert.match(gate, /function csvCell\(/);
  assert.ok(gate.includes(String.raw`[\u0000-\u0020]*[=+\-@]`));
  assert.ok(gate.includes('text.replace(/"/g'));
  assert.ok(gate.includes(String.raw`\uFEFF`));
  assert.ok(gate.includes('join(";")'));
  assert.match(gate, /kovian-clientes/);
  assert.match(gate, /kovian-servicos/);
  assert.match(gate, /kovian-agenda/);
  assert.match(gate, /kovian-contratos/);
});



test('container deployment assets use a minimal unprivileged web runtime and fail-closed OIDC defaults', () => {
  const dockerfile = readFileSync(new URL('../apps/web/Dockerfile', import.meta.url), 'utf8');
  const nginx = readFileSync(new URL('../apps/web/nginx.conf', import.meta.url), 'utf8');
  const compose = readFileSync(new URL('../apps/api/docker-compose.yml', import.meta.url), 'utf8');
  const webIgnore = readFileSync(new URL('../apps/web/.dockerignore', import.meta.url), 'utf8');
  const apiIgnore = readFileSync(new URL('../apps/api/.dockerignore', import.meta.url), 'utf8');
  assert.ok(dockerfile.includes('RUN npm ci'));
  assert.ok(dockerfile.includes('RUN npm run build'));
  assert.ok(dockerfile.includes('nginxinc/nginx-unprivileged'));
  assert.ok(dockerfile.includes('HEALTHCHECK'));
  assert.ok(nginx.includes('X-Content-Type-Options'));
  assert.ok(nginx.includes('Referrer-Policy'));
  assert.ok(nginx.includes('X-Frame-Options'));
  assert.ok(nginx.includes('Cache-Control "no-store, max-age=0"'));
  assert.ok(nginx.includes('max-age=31536000, immutable'));
  assert.ok(compose.includes('4173:8080'));
  assert.ok(compose.includes('VITE_KOVIAN_OIDC_AUTHORITY'));
  assert.ok(compose.includes('KOVIAN_OIDC_AUDIENCE'));
  assert.ok(webIgnore.includes('node_modules'));
  assert.ok(webIgnore.includes('.env.*'));
  assert.ok(apiIgnore.includes('target'));
  assert.ok(apiIgnore.includes('.env.*'));
});


test('team invitation provisioning is tenant-scoped, time-limited and requires verified OIDC email', () => {
  const invitationApi = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/tenant/TenantTeamInvitationController.java', import.meta.url), 'utf8');
  const migration = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V17__trusted_team_invitations.sql', import.meta.url), 'utf8');
  assert.match(invitationApi, /@PostMapping\("\/api\/tenants\/\{tenantSlug\}\/team\/invitations"\)/);
  assert.match(invitationApi, /@PostMapping\("\/api\/team\/invitations\/redeem"\)/);
  assert.match(invitationApi, /email_verified/);
  assert.match(invitationApi, /MessageDigest\.isEqual/);
  assert.match(invitationApi, /INVITABLE_ROLES = Set\.of\("MANAGER", "STAFF", "VIEWER"\)/);
  assert.match(invitationApi, /plusDays\(INVITATION_DAYS\)/);
  assert.match(invitationApi, /sha256\(token\)/);
  assert.match(invitationApi, /TEAM_INVITATION_ACCEPTED/);
  assert.match(invitationApi, /TEAM_INVITATION_REVOKED/);
  assert.match(migration, /token_hash CHAR\(64\) NOT NULL UNIQUE/);
  assert.match(migration, /uq_team_invites_pending_email/);
  assert.match(gate, /submitInvitationRedemption/);
  assert.match(gate, /submitTeamInvitation/);
  assert.match(gate, /revokeTeamInvitationAction/);
  assert.match(client, /export function createTeamInvitation/);
  assert.match(client, /export function redeemTeamInvitation/);
  assert.match(client, /requestJson\("\/api\/team\/invitations\/redeem"/);
  assert.match(client, /export async function revokeTeamInvitation/);
});

test('local Vite development proxies API routes for same-origin authenticated browser flows', () => {
  const viteConfig = readFileSync(new URL('../apps/web/vite.config.ts', import.meta.url), 'utf8');
  assert.match(viteConfig, /proxy:\s*\{/);
  assert.match(viteConfig, /["']\/api["']\s*:\s*\{/);
  assert.match(viteConfig, /target:\s*["']http:\/\/127\.0\.0\.1:8080["']/);
  assert.match(viteConfig, /changeOrigin:\s*true/);
  assert.match(viteConfig, /Production builds still use the explicitly configured absolute API URL/);
});


const billingController = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/billing/SaasBillingController.java', import.meta.url), 'utf8');
const billingMigration = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V18__saas_billing_checkout_and_draft_plans.sql', import.meta.url), 'utf8');
const securityConfig = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/security/SecurityConfig.java', import.meta.url), 'utf8');

test('Mercado Pago checkout and webhook require server credentials and verified provider-side payment data', () => {
  assert.match(billingController, /PostMapping\("\/checkout"\)/);
  assert.match(billingController, /api\.mercadopago\.com/);
  assert.match(billingController, /X-Idempotency-Key/);
  assert.match(billingController, /trustedCheckoutUrl/);
  assert.match(billingController, /mercadoPagoRequest\("PUT", "\/preapproval\//);
  assert.match(billingController, /Cancelar assinatura paga|MERCADO_PAGO/);
  assert.match(billingController, /validMercadoPagoSignature/);
  assert.match(billingController, /MessageDigest\.isEqual/);
  assert.match(billingController, /seconds < now - 300 \|\| seconds > now \+ 300/);
  assert.match(billingController, /\/v1\/payments\//);
  assert.match(billingController, /AMOUNT_OR_CURRENCY_MISMATCH/);
  assert.match(billingController, /INSERT INTO saas_invoices/);
  assert.match(billingController, /status='ACTIVE'/);
  assert.match(securityConfig, /\/api\/tenants\/\*\/saas-billing\/webhook/);
});

test('commercial draft plans stay inactive until prices and entitlements are approved', () => {
  assert.match(billingMigration, /'STARTER'.*FALSE/s);
  assert.match(billingMigration, /'PRO'.*FALSE/s);
  assert.match(billingMigration, /'BUSINESS'.*FALSE/s);
  assert.match(billingMigration, /ON CONFLICT \(code, version\) DO NOTHING/);
});
