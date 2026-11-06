import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const appCode = readFileSync(new URL("../src/App.tsx", import.meta.url), "utf8");
const publicBookingCss = readFileSync(new URL("../src/public-booking.css", import.meta.url), "utf8");

test("published environments cannot enter local demo mode through auth or setup-error fallbacks", () => {
  assert.match(authGateCode, /if \(!isDevelopmentBuild\)/);
  assert.match(authGateCode, /allowDemo=\{false\}/);
  assert.match(authGateCode, /allowDemo = false/);
  assert.match(authGateCode, /allowDemo=\{isDevelopmentBuild\}/);
  assert.match(authGateCode, /onOpenDemo=\{isDevelopmentBuild \? onOpenDemo : undefined\}/);
  assert.match(authGateCode, /onOpenDemo=\{isDevelopmentBuild \? \(\) => navigateTo\("\/demo"\) : undefined\}/);
});

test("DemoDashboard supports Day, Week and List views with date navigation", () => {
  assert.match(appCode, /agendaView === "list"/);
  assert.match(appCode, /agendaView === "day"/);
  assert.match(appCode, /agendaView === "week"/);
  assert.match(appCode, /shiftDate\(-1\)/);
  assert.match(appCode, /shiftDate\(1\)/);
});

test("DemoDashboard enables customer editing, detail view, and restoration", () => {
  assert.match(appCode, /setCustomerDetail/);
  assert.match(appCode, /setEditingCustomer/);
  assert.match(appCode, /restoreCustomer/);
  assert.match(appCode, /saveEditedCustomer/);
});

test("DemoDashboard supports group sessions creation, waitlist, and attendance check-in", () => {
  assert.match(appCode, /enrollInGroupSession/);
  assert.match(appCode, /checkInGroupSession/);
  assert.match(appCode, /modal === "groupSession"/);
  assert.match(appCode, /groupCapacity/);
});

test("DemoDashboard supports service catalog editing and active/inactive toggle", () => {
  assert.match(appCode, /setEditingService/);
  assert.match(appCode, /saveEditedService/);
  assert.match(appCode, /toggleServiceStatus/);
});

test("DemoDashboard formats tabular metrics and preserves safe CSV export", () => {
  assert.match(appCode, /tabular-nums/);
  assert.match(appCode, /isCsvFormulaLike/);
  assert.match(appCode, /exportCsv\("kovian-clientes-demo\.csv"/);
  assert.match(appCode, /exportCsv\("kovian-agenda-demo\.csv"/);
  assert.match(appCode, /exportCsv\("kovian-financeiro-demo\.csv"/);
  assert.match(appCode, /exportCsv\("kovian-servicos-demo\.csv"/);
  assert.match(appCode, /exportCsv\("kovian-contratos-demo\.csv"/);
});


const publicBookingCode = readFileSync(new URL("../src/PublicBookingPage.tsx", import.meta.url), "utf8");

test("Public booking labels local-only reservations as demo and never claims real confirmation", () => {
  assert.match(publicBookingCode, /MODO DEMONSTRAÇÃO: este horário é fictício e não bloqueia a agenda real/);
  assert.match(publicBookingCode, /DEMO-\$\{Math\.floor/);
  assert.match(publicBookingCode, /CONFIRMAÇÃO DE DEMONSTRAÇÃO/);
  assert.match(publicBookingCode, /Nenhum atendimento real foi marcado/);
  assert.match(publicBookingCode, /DEMONSTRAÇÃO: confirmação fictícia salva apenas neste navegador\. Nenhum agendamento real foi criado/);
  assert.match(publicBookingCode, /Reserva fictícia da demonstração cancelada\. Nenhum horário real foi liberado/);
});


const apiClientCode = readFileSync(new URL("../src/lib/api.ts", import.meta.url), "utf8");
const nginxConfig = readFileSync(new URL("../deploy/nginx.conf", import.meta.url), "utf8");

test("Live API requests have bounded timeouts and preserve caller cancellation", () => {
  assert.match(apiClientCode, /timeoutMs\?: number/);
  assert.match(apiClientCode, /AbortSignal\.timeout\(timeoutMs\)/);
  assert.match(apiClientCode, /AbortSignal\.any\(\[options\.signal, timeoutSignal\]\)/);
  assert.match(apiClientCode, /credentials: "omit"/);
  assert.match(apiClientCode, /redirect: "error"/);
  assert.match(apiClientCode, /request timed out/i);
});

test("Public booking clearly distinguishes local demo data from server-confirmed bookings", () => {
  assert.match(publicBookingCode, /DEMONSTRAÇÃO · sem agenda real/);
  assert.match(publicBookingCode, /não bloqueiam a agenda de nenhum estabelecimento/);
  assert.match(publicBookingCode, /AbortSignal\.timeout\(15_000\)/);
  assert.match(publicBookingCode, /createSecureIdempotencyKey\(\)/);
  assert.match(publicBookingCode, /const holdRequestKey = useRef<{ fingerprint: string; key: string } \| null>\(null\)/);
  assert.match(publicBookingCode, /const fingerprint = JSON\.stringify\(\{ tenantSlug, \.\.\.bookingRequest \}\)/);
  assert.match(publicBookingCode, /holdRequestKey\.current\.fingerprint !== fingerprint/);
  assert.match(publicBookingCode, /idempotencyKey: holdRequestKey\.current\.key/);
  assert.match(publicBookingCode, /holdRequestKey\.current = null/);
  assert.doesNotMatch(publicBookingCode, /idempotencyKey: crypto\.randomUUID\(\)/);
});

test("Web container ships baseline CSP and browser security headers", () => {
  assert.match(nginxConfig, /Content-Security-Policy/);
  assert.match(nginxConfig, /frame-ancestors 'none'/);
  assert.match(nginxConfig, /X-Content-Type-Options nosniff/);
  assert.match(nginxConfig, /X-Frame-Options DENY/);
  assert.match(nginxConfig, /Permissions-Policy/);
});


const i18nCode = readFileSync(new URL("../src/lib/i18n.ts", import.meta.url), "utf8");
const authGateCode = readFileSync(new URL("../src/AuthGate.tsx", import.meta.url), "utf8");
const landingCode = readFileSync(new URL("../src/LandingPage.tsx", import.meta.url), "utf8");

test("Language preference defaults to Brazilian Portuguese and safely persists English selection", () => {
  assert.match(i18nCode, /const savedLocale = window\.localStorage\.getItem\(LOCALE_STORAGE_KEY\)/);
  assert.match(i18nCode, /savedLanguage === "en"/);
  assert.match(i18nCode, /savedLanguage === "pt"/);
  assert.match(i18nCode, /localeFromBrowser\(navigator\.language\)/);
  assert.match(i18nCode, /next === "en" \? "en-US" : "pt-BR"/);
  assert.match(i18nCode, /setItem\(LOCALE_STORAGE_KEY, normalized\)/);
  assert.match(i18nCode, /setItem\(STORAGE_KEY, languageForLocale\(normalized\)\)/);
  assert.match(i18nCode, /catch \{[\s\S]*?Keep the current session usable even if the preference cannot be persisted/);
  assert.match(i18nCode, /window\.addEventListener\("storage", synchronize\)/);
  assert.match(i18nCode, /window\.dispatchEvent\(new Event\(LANGUAGE_EVENT\)\)/);
});

test("Language changes synchronize components and use locale-aware formatters", () => {
  assert.match(i18nCode, /window\.addEventListener\(LANGUAGE_EVENT, synchronize\)/);
  assert.match(i18nCode, /function languageForLocale\(locale: KovianLocale\)/);
  assert.match(i18nCode, /new Intl\.NumberFormat\(locale/);
  assert.match(i18nCode, /new Intl\.DateTimeFormat\(locale/);
  assert.match(appCode, /useKovianLanguage/);
  assert.match(publicBookingCode, /useKovianLanguage/);
  assert.match(publicBookingCode, /YOUR NEXT APPOINTMENT/);
  assert.match(publicBookingCode, /Reserve time slot/);
  assert.match(publicBookingCode, /publicMessageTranslations/);
  assert.match(publicBookingCode, /DEMO MODE: this time slot is fictional and does not block the real schedule/);
  assert.match(publicBookingCode, /Initial consultation/);
  assert.match(landingCode, /useKovianLanguage/);
  assert.doesNotMatch(landingCode, /localStorage\.setItem\("kovian-language"/);
  assert.match(landingCode, /planFeatureTranslations/);
  assert.match(landingCode, /\(billingInterval === "year" \? market\.annualPrices : market\.prices\)\[plan\.code as keyof typeof market\.prices\]/);
  assert.match(landingCode, /market\.currency/);
  assert.match(appCode, /localizedDemoValue/);
  assert.match(appCode, /No customers match the current filters/);
  assert.match(appCode, /Appointments and time slots/);
  assert.match(appCode, /toLocaleDateString\(locale/);
  assert.match(appCode, /localizedDemoValue\(b\.status\)/);
  assert.match(appCode, /demoMessageTranslations/);
  assert.match(appCode, /An active customer already uses this email/);
  assert.match(appCode, /United States \(\+1\)/);
  assert.match(authGateCode, /GETTING STARTED/);
  assert.match(authGateCode, /Let’s get your workspace ready/);
  assert.match(authGateCode, /Accept invitation/);
  assert.match(authGateCode, /useKovianLanguage/);
  assert.match(authGateCode, /Authenticated workspace · API data/);
  assert.match(authGateCode, /t\("Início", "Home"\)/);
  assert.match(authGateCode, /t\("Workspace autorizado", "Authorized workspace"\)/);
  assert.match(authGateCode, /t\("Criar workspace e continuar", "Create workspace and continue"\)/);
  assert.match(authGateCode, /validateHostedCheckoutUrl\(checkout\.checkoutUrl\)/);
  assert.match(authGateCode, /url\.protocol !== "https:"/);
  assert.match(authGateCode, /CHECKOUT_HOST_SUFFIXES/);
  assert.match(authGateCode, /url\.username/);
  assert.match(authGateCode, /url\.password/);
  assert.match(authGateCode, /host\.endsWith\(\x60\.\$\{domain\}\x60\)/);
  assert.match(authGateCode, /formatExactLedgerAmount\(value: string, currency: string, locale = "pt-BR"\)/);
  assert.match(authGateCode, /toLocaleString\(locale/);
  assert.match(authGateCode, /new Intl\.NumberFormat\(locale/);
  assert.match(authGateCode, /formatToParts\(1\.1\)\.find\(part => part\.type === "decimal"\)/);
  assert.match(authGateCode, /localizedLiveValue/);
  assert.match(authGateCode, /value={locale} onChange={event => changeLocale/);
  assert.match(authGateCode, /!isDevelopmentBuild && \(issuer\.protocol !== "https:"/);
  assert.match(authGateCode, /Em builds de produção, a autoridade OIDC, a API e os redirects precisam usar HTTPS/);
  assert.match(authGateCode, /redirect\.username \|\| redirect\.password \|\| redirect\.search \|\| redirect\.hash/);
  assert.match(authGateCode, /Os redirects OIDC não podem conter credenciais, query ou fragmento/);
});

test("centralized i18n contract preserves locale safety and exposes consistent formatters", () => {
  assert.match(i18nCode, /export type KovianLanguage = "pt" \| "en"/);
  assert.match(i18nCode, /const STORAGE_KEY = "kovian-language"/);
  assert.match(i18nCode, /savedLanguage === "en"/);
  assert.match(i18nCode, /savedLanguage === "pt"/);
  assert.match(i18nCode, /localeFromBrowser\(navigator\.language\)/);
  assert.match(i18nCode, /setItem\(LOCALE_STORAGE_KEY, normalized\)/);
  assert.match(i18nCode, /setItem\(STORAGE_KEY, languageForLocale\(normalized\)\)/);
  assert.match(i18nCode, /catch \{/);
  assert.match(i18nCode, /window\.addEventListener\("storage", synchronize\)/);
  assert.match(i18nCode, /window\.dispatchEvent\(new Event\(LANGUAGE_EVENT\)\)/);
  assert.match(i18nCode, /new Intl\.NumberFormat\(locale/);
  assert.match(i18nCode, /new Intl\.DateTimeFormat\(locale/);
});

test("language controls stay visible and keyboard-accessible on landing and authenticated workspace", () => {
  assert.match(landingCode, /<select aria-label={t\("Idioma", "Language"\)}/);
  assert.match(landingCode, /value={locale} onChange={event => changeLocale/);
  assert.match(authGateCode, /aria-label={t\("Idioma", "Language"\)}/);
  assert.match(authGateCode, /value={locale} onChange={event => changeLocale/);
  assert.match(authGateCode, /<option value="pt-BR">Português \(Brasil\)<\/option>/);
  assert.match(authGateCode, /<option value="en-US">English \(United States\)<\/option>/);
});

test("public booking localizes public actions and communicates demo status without false confirmation", () => {
  assert.match(publicBookingCode, /useKovianLanguage/);
  assert.match(publicBookingCode, /YOUR NEXT APPOINTMENT/);
  assert.match(publicBookingCode, /Reserve time slot/);
  assert.match(publicBookingCode, /publicMessageTranslations/);
  assert.match(publicBookingCode, /DEMO MODE: this time slot is fictional/);
  assert.match(publicBookingCode, /DEMO: fictional confirmation saved only in this browser/);
  assert.match(publicBookingCode, /createSecureIdempotencyKey\(\)/);
});

test("public booking language layout has responsive safeguards for longer English labels", () => {
  assert.match(publicBookingCss, /@media\s*\(max-width:\s*480px\)/);
  assert.match(publicBookingCss, /overflow-wrap:\s*anywhere/);
  assert.match(publicBookingCss, /minmax\(0,1fr\)/);
});

test("make-up credit operator panel uses shared language preference and locale-aware formatting", () => {
  const creditsPanel = readFileSync(new URL("../src/MakeupCreditsPanel.tsx", import.meta.url), "utf8");
  assert.match(creditsPanel, /useKovianLanguage/);
  assert.match(creditsPanel, /t\("Créditos de reposição", "Make-up credits"\)/);
  assert.match(creditsPanel, /t\("Conceder créditos", "Grant credits"\)/);
  assert.match(creditsPanel, /t\("Restaurar crédito", "Restore credit"\)/);
  assert.match(creditsPanel, /formatDateTime\(booking\.startsAt\)/);
  assert.match(creditsPanel, /formatDateTime\(entry\.createdAt\)/);
  assert.doesNotMatch(creditsPanel, /new Date\((?:booking\.startsAt|entry\.createdAt)\)\.toLocaleString\(\)/);
});


test("authenticated workspace labels preserve UTF-8 and localize live service and contract actions", () => {
  const authGate = readFileSync(new URL("../src/AuthGate.tsx", import.meta.url), "utf8");
  assert.doesNotMatch(authGate, /configura[?][?]es|associa[?][?]es|usu[?]rio|Sess[?]o OIDC|At[?] 20|Servi[?]os carregados|Cat[?]logo do workspace|Descri[?][?]o|Dura[?][?]o|Pre[?]o|In[?]cio|n[?]o inicia cobran[?]as|[?]nica|poss[?]vel|cobran[?]as|t[?]tulo|t[?]rmino|permiss[?]es|idempot[?]ncia|v[?]lida|Matr[?]cula|aplic[?]vel|Presen[?]a|obrigat[?]rio|per[?]odo|m[?]dulo|indispon[?]vel|sess[?]es|Padr[?]o|n[?]meros|Observa[?][?]es/);
  assert.match(authGate, /t\("Serviços", "Services"\)/);
  assert.match(authGate, /t\("Nome do serviço", "Service name"\)/);
  assert.match(authGate, /t\("Duração \(min\)", "Duration \(min\)"\)/);
  assert.match(authGate, /t\("Adicionar serviço", "Add service"\)/);
  assert.match(authGate, /Contract registration does not start billing or change the ledger[.]/);
  assert.match(authGate, /t\("Create booking", "Criar agendamento"\)|t\("Criar agendamento", "Create booking"\)/);
  assert.match(authGate, /t\("Add customer", "Adicionar cliente"\)|t\("Adicionar cliente", "Add customer"\)/);
  assert.match(authGate, /t\("Classes and sessions", "Turmas e sessões"\)|t\("Turmas e sessões", "Classes and sessions"\)/);
  assert.doesNotMatch(authGate, /t\("[^"]+", "[^"]+"\)<(?:input|select|textarea)/);
  assert.match(authGate, /t\("Business logo", "Logotipo do negócio"\)|t\("Logotipo do negócio", "Business logo"\)/);
  assert.match(authGate, /t\("Primary color", "Cor principal"\)|t\("Cor principal", "Primary color"\)/);
  assert.match(authGate, /Business details/);
});