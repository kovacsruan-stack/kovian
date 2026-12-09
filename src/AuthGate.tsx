import { Suspense, lazy, useCallback, useEffect, useMemo, useState } from "react";
import { LogOut, ShieldCheck, Building2, Users, CalendarDays, Activity, AlertTriangle, LayoutDashboard, Wallet, ChevronRight, Settings } from "lucide-react"
import { User, UserManager, WebStorageStateStore } from "oidc-client-ts";
import { createStripeCheckoutSession, getStripeBillingStatus, createStripeBillingPortal, type StripeBillingStatus } from "./lib/api";
import { getMarketByCurrency, SUPPORTED_CHECKOUT_CURRENCIES, type SupportedCheckoutCurrency } from "./lib/market";
const DemoDashboard = lazy(() => import("./App").then(m => ({ default: m.DemoDashboard })));
const LandingPage = lazy(() => import("./LandingPage").then(m => ({ default: m.LandingPage })));
const CompanyLoginPage = lazy(() => import("./CompanyLoginPage").then(m => ({ default: m.CompanyLoginPage })));
const PlatformAdminLoginPage = lazy(() => import("./PlatformAdminLoginPage").then(m => ({ default: m.PlatformAdminLoginPage })));
const PlatformAdminDashboard = lazy(() => import("./PlatformAdminDashboard").then(m => ({ default: m.PlatformAdminDashboard })));
const PublicBookingPage = lazy(() => import("./PublicBookingPage").then(m => ({ default: m.PublicBookingPage })));
import { MakeupCreditsPanel } from "./MakeupCreditsPanel";
import { CustomerPaymentsPanel } from "./CustomerPaymentsPanel";
import { TrainerModulePanel } from "./components/TrainerModulePanel";
import { McpConnectionManagerPanel } from "./components/McpConnectionManagerPanel";
import { MyDayPanel } from "./components/MyDayPanel";
import { StudioRkSidebar, type StudioNavArea } from "./components/StudioRkSidebar";
import { StudioRkTopBar } from "./components/StudioRkTopBar";
import { NutritionModulePanel } from "./components/NutritionModulePanel";
import { ReportsModulePanel } from "./components/ReportsModulePanel";
import { MessagesModulePanel } from "./components/MessagesModulePanel";
import { PhysicalAssessmentsPanel } from "./components/PhysicalAssessmentsPanel";
import { AutoUpdateSettingsPanel } from "./components/AutoUpdateSettingsPanel";
import { bootstrapDesktopUpdater } from "./lib/desktopUpdater";
import { isTauriDesktopRuntime, bootstrapDesktopSession, type DesktopBootstrapSession } from "./lib/desktopBridge";
import { FirstAccessWizard } from "./components/FirstAccessWizard";

function KovianPageLoader() {
  return (
    <div style={{ minHeight: "100vh", display: "grid", placeItems: "center", backgroundColor: "#f7f8fb" }}>
      <div style={{ textAlign: "center" }}>
        <div style={{ width: "40px", height: "40px", borderRadius: "12px", background: "linear-gradient(135deg, #00D9A9 0%, #008F78 100%)", color: "#fff", display: "grid", placeItems: "center", fontSize: "18px", fontWeight: 800, margin: "0 auto 12px" }}>
          K
        </div>
        <span style={{ fontSize: "12px", color: "#667085", fontWeight: 500 }}>Carregando...</span>
      </div>
    </div>
  );
}
import { KovianLogo } from "./components/KovianLogo";
import { SessionAttendancePanel } from "./components/SessionAttendancePanel";
import { useKovianLanguage } from "./lib/i18n";
import { createSecureIdempotencyKey } from "./lib/secure-id";
import { listBookings, listCustomers, listServices, listWorkspaces, getTenantBranding, createCustomer, updateCustomer, createService, updateService, updateTenantBranding, createBooking, updateBookingStatus, cancelBooking, listSessions, createSession, listEnrollments, enrollCustomer, cancelEnrollment, updateEnrollmentAttendance, updateSessionAttendanceBulk, closeSessionAttendance, type SessionAttendanceStatus, listMembershipContracts, createMembershipContract, updateMembershipContractStatus, listTeamMembers, listTeamInvitations, createTeamInvitation, revokeTeamInvitation, redeemTeamInvitation, listAuditEvents, listKoviTools, listKoviToolRuns, requestKoviCustomerCreate, approveKoviToolRun, rejectKoviToolRun, listSaasPlans, listSaasSubscription, startSaasSubscription, createSaasCheckout, cancelSaasSubscription, listSchedulableResources, createSchedulableResource, assignSchedulableResourcesToBooking, listBookingResourceAssignments, clearBookingResourceAssignments, getRetentionInsights, getTenantTimezone, setTenantTimezone, getPublicBookingSettings, updatePublicBookingSettings, type PublicBookingSettings, listBusinessHours, replaceBusinessHours, listCalendarExceptions, upsertCalendarException, getAvailableSlots, type BusinessHours, type BusinessHoursInput, type CalendarException, type CalendarExceptionInput, type AvailableSlot, listFinanceAccounts, listFinanceJournals, getFinanceJournalDetails, getFinanceTrialBalance, getFinanceAccountBalance, listFinanceDocuments, createFinanceDocument, settleFinanceDocument, voidFinanceDocument, createFinanceAccount, postFinanceJournal, reverseFinanceJournal, type FinanceAccount, type FinanceJournal, type FinanceJournalDetail, type FinanceDocument, type FinanceDocumentKind, type FinanceTrialBalanceReport, type FinanceAccountBalance, type FinanceAccountType, type Booking, type Customer, type Service, type TenantBranding, type WorkspaceMembership, type TeamMember, type TeamInvitation, type CreatedTeamInvitation, type TenantAuditEvent, type KoviToolDefinition, type KoviToolRun, type SaasPlan, type SaasSubscription, type ScheduledSession, type EnrollmentRosterEntry, type MembershipContract, type MembershipBillingInterval, type SchedulableResource, type SchedulableResourceType, type RetentionOverview, provisionWorkspace, type CreateWorkspaceRequest, getTenantBusinessProfile, updateTenantBusinessProfile, type TenantBusinessProfile, getTenantOnboardingPreferences, updateTenantOnboardingPreferences, type TenantOnboardingPreferences, uploadTenantLogo, fetchTenantLogo, deleteTenantLogo, type ApiClientOptions } from "./lib/api";

type LiveConfig = { authority: string; clientId: string; apiBaseUrl: string; redirectUri: string; postLogoutRedirectUri: string };
const env = import.meta.env;
const config: LiveConfig = {
  authority: (env.VITE_KOVIAN_OIDC_AUTHORITY ?? "").trim(),
  clientId: (env.VITE_KOVIAN_OIDC_CLIENT_ID ?? "").trim(),
  apiBaseUrl: (env.VITE_KOVIAN_API_BASE_URL ?? "").trim(),
  redirectUri: (env.VITE_KOVIAN_OIDC_REDIRECT_URI ?? `${window.location.origin}/auth/callback`).trim(),
  postLogoutRedirectUri: (env.VITE_KOVIAN_OIDC_POST_LOGOUT_REDIRECT_URI ?? window.location.origin).trim(),
};
const liveConfigStarted = Boolean(config.authority || config.clientId || config.apiBaseUrl);
const isDevelopmentBuild = import.meta.env.DEV;

const liveConfigComplete = Boolean(config.authority && config.clientId && config.apiBaseUrl);
const missingLiveConfiguration = [
  !config.authority ? "VITE_KOVIAN_OIDC_AUTHORITY" : null,
  !config.clientId ? "VITE_KOVIAN_OIDC_CLIENT_ID" : null,
  !config.apiBaseUrl ? "VITE_KOVIAN_API_BASE_URL" : null,
].filter((key): key is string => key !== null);
function csvCell(value: string | number | null | undefined): string {
  let text = String(value ?? "");
  if (/^[\u0000-\u0020]*[=+\-@]/.test(text)) text = "'" + text;
  return "\"" + text.replace(/"/g, '""') + "\"";
}

function downloadCsv(filename: string, headers: string[], rows: Array<Array<string | number | null | undefined>>) {
  const content = "\uFEFF" + [headers, ...rows].map(row => row.map(csvCell).join(";")).join("\r\n");
  const blob = new Blob([content], { type: "text/csv;charset=utf-8" });
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement("a");
  anchor.href = url;
  anchor.download = filename;
  anchor.style.display = "none";
  document.body.appendChild(anchor);
  anchor.click();
  anchor.remove();
  window.setTimeout(() => URL.revokeObjectURL(url), 0);
}

function exportName(prefix: string) {
  return prefix + "-" + new Date().toISOString().slice(0, 10) + ".csv";
}


const CHECKOUT_HOST_SUFFIXES = [
  "stripe.com",
  "mercadopago.com",
  "mercadopago.com.br",
  "mercadopago.com.mx",
  "mercadopago.com.ar",
  "mercadopago.cl",
  "mercadopago.com.co",
  "mercadopago.com.uy",
  "mercadopago.com.pe",
] as const;

/** Accept only HTTPS hosted-checkout URLs from the configured payment provider family. */
export function validateHostedCheckoutUrl(value: string): string {
  let url: URL;
  try {
    url = new URL(value);
  } catch {
    throw new Error("O provedor retornou um endereço de checkout inválido.");
  }
  const host = url.hostname.toLowerCase();
  const trustedHost = CHECKOUT_HOST_SUFFIXES.some(
    domain => host === domain || host.endsWith(`.${domain}`),
  );
  if (
    url.protocol !== "https:" ||
    !trustedHost ||
    url.username ||
    url.password ||
    (url.port !== "" && url.port !== "443") ||
    url.hash
  ) {
    throw new Error("O endereço de checkout não corresponde a um destino HTTPS confiável do provedor de pagamento.");
  }
  return url.toString();
}


function formatExactLedgerAmount(value: string, currency: string, locale = "pt-BR"): string {
  const match = /^(-?)(\d+)(?:\.(\d+))?$/.exec(value);
  if (!match) return currency + " " + value;
  const whole = new Intl.NumberFormat(locale, { maximumFractionDigits: 0 }).format(BigInt(match[2]));
  const fraction = (match[3] ?? "").padEnd(2, "0").slice(0, 4);
  const decimalSeparator = new Intl.NumberFormat(locale).formatToParts(1.1).find(part => part.type === "decimal")?.value ?? ",";
  return match[1] + currency + " " + whole + decimalSeparator + fraction;
}

function localDateTimeInput(): string {
  const now = new Date();
  return new Date(now.getTime() - now.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
}

// React StrictMode replays mount effects in development. OIDC authorization codes are
// single-use, so concurrent callback effects must share one token exchange.
let redirectCallbackPromise: Promise<User> | null = null;
function consumeRedirectCallback(manager: UserManager): Promise<User> {
  if (!redirectCallbackPromise) {
    redirectCallbackPromise = manager.signinRedirectCallback().finally(() => {
      redirectCallbackPromise = null;
    });
  }
  return redirectCallbackPromise;
}

// StrictMode may replay the callback effect. Consume the saved portal return target once
// so a second callback continuation cannot replace the restored route with "/".
function validateConfig(value: LiveConfig): string | null {
  try {
    const issuer = new URL(value.authority);
    const api = new URL(value.apiBaseUrl);
    const redirect = new URL(value.redirectUri);
    const logout = new URL(value.postLogoutRedirectUri);
    if (!['https:', 'http:'].includes(issuer.protocol) || !issuer.hostname || issuer.username || issuer.password || issuer.search || issuer.hash) return "A autoridade OIDC deve ser uma URL HTTP(S) válida, sem credenciais ou parâmetros.";
    if (!['https:', 'http:'].includes(api.protocol) || !api.hostname || api.username || api.password || api.search || api.hash) return "A URL da API deve ser absoluta e não pode conter credenciais, query ou fragmento.";
    if (!['https:', 'http:'].includes(redirect.protocol) || !redirect.hostname) return "A URL de redirect OIDC deve ser absoluta e válida.";
    if (redirect.username || redirect.password || redirect.search || redirect.hash) return "Os redirects OIDC não podem conter credenciais, query ou fragmento.";
    if (!['https:', 'http:'].includes(logout.protocol) || !logout.hostname) return "A URL de logout OIDC deve ser absoluta e válida.";
    if (logout.username || logout.password || logout.search || logout.hash) return "Os redirects OIDC não podem conter credenciais, query ou fragmento.";
    if (!isDevelopmentBuild && (issuer.protocol !== "https:" || api.protocol !== "https:" || redirect.protocol !== "https:" || logout.protocol !== "https:")) return "Em builds de produção, a autoridade OIDC, a API e os redirects precisam usar HTTPS.";
    if (window.location.protocol === "https:" && (issuer.protocol !== "https:" || api.protocol !== "https:" || redirect.protocol !== "https:" || logout.protocol !== "https:")) return "Em produção HTTPS, o provedor, a API e os redirects também precisam usar HTTPS.";
    if (redirect.username || redirect.password || redirect.search || redirect.hash || logout.username || logout.password || logout.search || logout.hash) return "Os redirects OIDC não podem conter credenciais, query ou fragmento.";
    if (redirect.origin !== window.location.origin || logout.origin !== window.location.origin) return "Os redirects OIDC devem permanecer na origem atual do aplicativo.";
    if (!value.clientId || value.clientId.length > 200) return "O client ID OIDC é obrigatório e deve ter até 200 caracteres.";
    return null;
  } catch { return "Configure URLs absolutas válidas para autoridade OIDC, API e redirects."; }
}

export function AuthGate() {
  const { t } = useKovianLanguage();
  const isDesktop = useMemo(() => isTauriDesktopRuntime(), []);
  const [desktopSession, setDesktopSession] = useState<DesktopBootstrapSession | null>(null);
  const [desktopWorkspaces, setDesktopWorkspaces] = useState<WorkspaceMembership[] | null>(null);
  const [desktopLoading, setDesktopLoading] = useState(() => isTauriDesktopRuntime());
  const [desktopError, setDesktopError] = useState<string | null>(null);

  const initDesktopSession = useCallback(async () => {
    try {
      setDesktopLoading(true);
      setDesktopError(null);
      const session = await bootstrapDesktopSession();
      if (!session) {
        throw new Error(t("Não foi possível conectar ao backend local do KOVIAN. O processo pode ainda estar iniciando.", "Could not connect to the local KOVIAN backend. The process may still be starting."));
      }
      setDesktopSession(session);
      const ws = await listWorkspaces({
        baseUrl: session.apiBaseUrl,
        auth: {
          mode: "desktop-local",
          sessionToken: session.sessionToken,
          loopbackPort: session.port,
        },
      });
      setDesktopWorkspaces(ws);
    } catch (err) {
      setDesktopError(err instanceof Error ? err.message : t("Falha na inicialização da sessão desktop.", "Desktop session initialization failed."));
    } finally {
      setDesktopLoading(false);
    }
  }, [t]);

  useEffect(() => {
    if (!isDesktop) return;
    void initDesktopSession();
  }, [isDesktop, initDesktopSession]);
  const [currentPath, setCurrentPath] = useState(() => {
    if (typeof window !== "undefined") {
      const hash = window.location.hash;
      if (hash.startsWith("#/")) return hash.slice(1);
      return window.location.pathname;
    }
    return "/";
  });

  useEffect(() => {
    const handleLocation = () => {
      const hash = window.location.hash;
      if (hash.startsWith("#/")) {
        setCurrentPath(hash.slice(1));
      } else {
        setCurrentPath(window.location.pathname);
      }
    };
    window.addEventListener("popstate", handleLocation);
    window.addEventListener("hashchange", handleLocation);
    return () => {
      window.removeEventListener("popstate", handleLocation);
      window.removeEventListener("hashchange", handleLocation);
    };
  }, []);

  const navigateTo = (path: string) => {
    window.history.pushState({}, "", path);
    window.dispatchEvent(new Event("popstate"));
  };

  const [landingPreferred, setLandingPreferred] = useState(() => {
    if (typeof window !== "undefined") {
      const params = new URLSearchParams(window.location.search);
      if (params.get("view") === "landing" || window.location.pathname === "/landing") return true;
      try {
        return window.sessionStorage.getItem("kovian_landing_preferred") === "true";
      } catch {
        return false;
      }
    }
    return false;
  });

  const handleOpenLanding = () => {
    try { window.sessionStorage.setItem("kovian_landing_preferred", "true"); } catch { /* Ignore storage errors */ }
    setLandingPreferred(true);
    navigateTo("/");
  };

  const handleResetLandingPreference = () => {
    try { window.sessionStorage.removeItem("kovian_landing_preferred"); } catch { /* Ignore storage errors */ }
    setLandingPreferred(false);
  };

  const publicBookingMatch = currentPath.match(/^\/(?:book|booking|agendar)\/([a-z0-9-]+)\/?$/i);
  if (publicBookingMatch) return <Suspense fallback={<KovianPageLoader />}><PublicBookingPage tenantSlug={publicBookingMatch[1]} /></Suspense>;
  if (window.location.pathname === "/demo" || currentPath === "/demo" || currentPath === "/demo/") {
    if (!isDevelopmentBuild) {
      return <SetupError
        message={t("Este ambiente ainda não está pronto para uso. O acesso aos seus dados será liberado quando a configuração estiver concluída.", "This environment is not ready yet. Access to your data will be available when setup is complete.")}
        missingConfiguration={missingLiveConfiguration.length ? missingLiveConfiguration : ["VITE_KOVIAN_OIDC_AUTHORITY", "VITE_KOVIAN_OIDC_CLIENT_ID", "VITE_KOVIAN_API_BASE_URL"]}
        allowDemo={false}
      />;
    }
    return <Suspense fallback={<KovianPageLoader />}><DemoDashboard /></Suspense>;
  }
  if (currentPath === "/admin/login" || currentPath === "/admin/login/") {
    return (
      <Suspense fallback={<KovianPageLoader />}>
        <PlatformAdminLoginPage
          apiBaseUrl={config.apiBaseUrl || window.location.origin}
          onNavigate={navigateTo}
        />
      </Suspense>
    );
  }
  if (currentPath === "/admin" || currentPath === "/admin/") {
    return (
      <Suspense fallback={<KovianPageLoader />}>
        <PlatformAdminDashboard
          apiBaseUrl={config.apiBaseUrl || window.location.origin}
          onNavigate={navigateTo}
        />
      </Suspense>
    );
  }
  if (currentPath === "/login" || currentPath === "/login/") {
    return (
      <Suspense fallback={<KovianPageLoader />}>
        <CompanyLoginPage
          onNavigate={navigateTo}
          oidcConfigured={liveConfigComplete}
          onOidcLogin={liveConfigComplete ? () => navigateTo("/auth") : undefined}
        />
      </Suspense>
    );
  }
  if (isDesktop) {
    if (desktopLoading) {
      return <KovianPageLoader />;
    }
    if (desktopError) {
      return (
        <main className="auth-shell">
          <section className="auth-card">
            <span className="auth-mark"><AlertTriangle size={24} color="#ef4444" /></span>
            <p className="auth-eyebrow">KOVIAN 2.0 | STUDIO RK</p>
            <h1>{t("Falha na Inicialização Desktop", "Desktop Initialization Failed")}</h1>
            <p>{desktopError}</p>
            <div style={{ marginTop: "20px" }}>
              <button
                type="button"
                className="primary-button auth-primary"
                onClick={() => void initDesktopSession()}
              >
                {t("Tentar novamente", "Retry")}
              </button>
            </div>
          </section>
        </main>
      );
    }
    if (desktopSession && desktopWorkspaces) {
      if (desktopWorkspaces.length === 0) {
        return (
          <FirstAccessWizard
            apiOptions={{
            baseUrl: desktopSession.apiBaseUrl,
            auth: {
              mode: "desktop-local",
              sessionToken: desktopSession.sessionToken,
              loopbackPort: desktopSession.port,
            },
          }}
            onSuccess={(created) => {
              const membership: WorkspaceMembership = {
                tenantId: created.tenantId,
                tenantSlug: created.tenantSlug,
                displayName: created.displayName,
                role: created.role,
                membershipId: created.membershipId,
              };
              setDesktopWorkspaces([membership]);
            }}
          />
        );
      }
      return (
        <LiveWorkspace
          config={{
            authority: "",
            clientId: "",
            apiBaseUrl: desktopSession.apiBaseUrl,
            redirectUri: "",
            postLogoutRedirectUri: "",
          }}
          desktopSession={desktopSession}
          initialWorkspaces={desktopWorkspaces}
          onOpenLanding={handleOpenLanding}
        />
      );
    }
    return <KovianPageLoader />;
  }

  if (landingPreferred && (currentPath === "/" || currentPath === "" || currentPath === "/landing")) {
    return <Suspense fallback={<KovianPageLoader />}><LandingPage
      canSubscribe={false}
      notice={t("Você pode explorar a demonstração enquanto preparamos este ambiente.", "Explore the demo while we prepare this environment.")}
      onSignIn={handleResetLandingPreference}
    /></Suspense>;
  }
  if (!liveConfigStarted) return isDevelopmentBuild
    ? <Suspense fallback={<KovianPageLoader />}><LandingPage canSubscribe={false} /></Suspense>
    : <Suspense fallback={<KovianPageLoader />}><LandingPage canSubscribe={false} notice={t("A contratação estará disponível em breve neste ambiente.", "Subscriptions will be available soon in this environment.")} /></Suspense>;
  if (!liveConfigComplete) return <SetupError
    message={t("O acesso ao seu negócio ainda está sendo preparado. Tente novamente mais tarde.", "Access to your business is still being prepared. Please try again later.")}
    missingConfiguration={missingLiveConfiguration}
    onOpenLanding={handleOpenLanding}
    onOpenDemo={isDevelopmentBuild ? () => navigateTo("/demo") : undefined}
    allowDemo={isDevelopmentBuild}
  />;
  return <LiveWorkspace
    config={config}
    onOpenLanding={handleOpenLanding}
    onOpenDemo={isDevelopmentBuild ? () => navigateTo("/demo") : undefined}
  />;
}

function SetupError({
  message,
  onOpenLanding,
  onOpenDemo,
  missingConfiguration = [],
  allowDemo = false,
}: {
  message: string;
  missingConfiguration?: string[];
  allowDemo?: boolean;
  onOpenLanding?: () => void;
  onOpenDemo?: () => void;
}) {
  const { t } = useKovianLanguage();
  const navigateTo = (path: string) => {
    window.history.pushState({}, "", path);
    window.dispatchEvent(new Event("popstate"));
  };

  return (
    <main className="auth-shell">
      <section className="auth-card">
        <span className="auth-mark"><ShieldCheck size={24}/></span>
        <p className="auth-eyebrow">KOVIAN | {t("ACESSO AO SEU NEGÓCIO", "ACCESS TO YOUR BUSINESS")}</p>
        <h1>{t("Estamos preparando seu acesso", "We are preparing your access")}</h1>
        <p>{message}</p>
        <details className="live-advanced-settings"><summary>Detalhes técnicos</summary>
        {missingConfiguration.length > 0 && (
          <div role="status" aria-live="polite" style={{ marginTop: 14, padding: 14, borderRadius: 12, background: "#fff7ed", border: "1px solid #fed7aa", color: "#7c2d12", fontSize: 13 }}>
            <strong>{t("Variáveis de ambiente ausentes no Vercel Preview:", "Environment variables missing from the Vercel Preview:")}</strong>
            <ul style={{ margin: "8px 0 0", paddingLeft: 20 }}>
              {missingConfiguration.map(key => <li key={key}><code>{key}</code></li>)}
            </ul>
            <p style={{ margin: "8px 0 0" }}>{t("Esses valores devem ser configurados no ambiente Preview do projeto. Não adicione chaves secretas ao frontend.", "Configure these values in the project's Preview environment. Never add secret keys to frontend variables.")}</p>
          </div>
        )}

        <div style={{ marginTop: "18px", padding: "14px", borderRadius: "12px", background: "#f8f9fc", border: "1px solid #e2e5ec", fontSize: "12px", color: "#475467", lineHeight: "1.6" }}>
          <strong>{t("Validação de segurança em ambiente HTTPS:", "Security validation in an HTTPS environment:")}</strong>
          <p style={{ margin: "6px 0 0" }}>
            {t("A autenticação OIDC real (Keycloak) e a API Spring Boot exigem URLs HTTPS válidas e acessíveis para esta origem. O frontend rejeita endpoints HTTP e URLs de exemplo para evitar falhas de conteúdo misto ou exposição de credenciais.", "Real OIDC authentication (Keycloak) and the Spring Boot API require valid HTTPS URLs accessible from this origin. The frontend rejects HTTP endpoints and example URLs to prevent mixed-content failures or credential exposure.")}
          </p>
        </div>

        <p className="auth-help" style={{ marginTop: "20px" }}>
          {t("Use o arquivo apps/web/.env.example como referência para produção. Não coloque segredos de cliente confidencial no frontend. No modo de demonstração, os dados são salvos apenas no seu navegador e não são enviados ao servidor.", "Use apps/web/.env.example as a production reference. Do not put confidential client secrets in the frontend. In demo mode, data is stored only in your browser and is not sent to the server.")}
        </p>
        </details>

        <div style={{ display: "grid", gap: "10px", marginTop: "22px" }}>
          {allowDemo && (
            <button
              type="button"
              className="primary-button auth-primary"
              onClick={() => (onOpenDemo ? onOpenDemo() : navigateTo("/demo"))}
            >
              {t("Acessar painel no modo de demonstração local", "Open local demo dashboard")}
            </button>
          )}

          <button
            type="button"
            className="secondary-button"
            style={{ width: "100%", justifyContent: "center", minHeight: "42px" }}
            onClick={() => (onOpenLanding ? onOpenLanding() : navigateTo("/"))}
          >
            {t("Voltar ao início", "Back to start")}
          </button>
        </div>


      </section>
    </main>
  );
}

function LiveWorkspace({
  config: live,
  desktopSession,
  initialWorkspaces,
  onOpenLanding,
  onOpenDemo,
}: {
  config: LiveConfig;
  desktopSession?: DesktopBootstrapSession | null;
  initialWorkspaces?: WorkspaceMembership[];
  onOpenLanding?: () => void;
  onOpenDemo?: () => void;
}) {
  const { language, locale, t } = useKovianLanguage();
  const formatLedgerAmount = (value: string, currency: string) => formatExactLedgerAmount(value, currency, locale);

  const localizedLiveValue = (value: string) => language === "en"
    ? (({
        ACTIVE: "Active", INACTIVE: "Inactive", PENDING: "Pending",
        CONFIRMED: "Confirmed", COMPLETED: "Completed", CANCELLED: "Cancelled",
        CANCELED: "Cancelled", NO_SHOW: "No-show", SCHEDULED: "Scheduled",
        BOOKED: "Booked", WAITLISTED: "Waitlisted", ARCHIVED: "Archived",
        OWNER: "Owner", ADMIN: "Administrator", MANAGER: "Manager",
        STAFF: "Staff", VIEWER: "Read-only", WEEKLY: "Weekly",
        MONTHLY: "Monthly", QUARTERLY: "Quarterly", YEARLY: "Yearly",
        ONE_TIME: "One-time", RECEIVABLE: "Receivable", PAYABLE: "Payable",
        OPEN: "Open", PARTIALLY_SETTLED: "Partially settled", SETTLED: "Settled",
        POSTED: "Posted", FROZEN: "Frozen", DEBIT: "Debit", CREDIT: "Credit",
        GENERAL: "General services", FITNESS: "Fitness and physical activity",
        BEAUTY: "Beauty and aesthetics", HEALTH: "Healthcare", EDUCATION: "Education",
        CONSULTING: "Consulting", OTHER: "Other",
      } as Record<string, string>)[value] ?? value)
    : value;

  const [manager] = useState<UserManager | null>(() => {
    if (desktopSession) return null;
    return new UserManager({
      authority: live.authority,
      client_id: live.clientId,
      redirect_uri: live.redirectUri,
      post_logout_redirect_uri: live.postLogoutRedirectUri,
      response_type: "code",
      scope: "openid profile email",
      loadUserInfo: false,
      automaticSilentRenew: false,
      monitorSession: false,
      userStore: new WebStorageStateStore({ store: window.sessionStorage }),
      stateStore: new WebStorageStateStore({ store: window.sessionStorage }),
    });
  });
  const [user, setUser] = useState<User | null>(() => {
    if (desktopSession) {
      const now = Math.floor(Date.now() / 1000);
      return new User({
        access_token: desktopSession.sessionToken,
        token_type: "Bearer",
        profile: {
          iss: "kovian-desktop-local",
          aud: "kovian-api",
          sub: "desktop-local-owner",
          name: "Ruan Kovacs",
          email: "kovacsruan@gmail.com",
          preferred_username: "studio-rk-owner",
          exp: now + 86400 * 365,
          iat: now,
        },
        expires_at: now + 86400 * 365,
      });
    }
    return null;
  });
  const [workspaces, setWorkspaces] = useState<WorkspaceMembership[]>([]);
  const [selectedSlug, setSelectedSlug] = useState("");
  const [showCreateWorkspace, setShowCreateWorkspace] = useState(false);
  const [workspaceForm, setWorkspaceForm] = useState({ businessName: "", businessType: "GENERAL" as CreateWorkspaceRequest["businessType"], timezone: "America/Sao_Paulo", phone: "", website: "" });
  const [businessProfile, setBusinessProfile] = useState<TenantBusinessProfile>({ businessType: "GENERAL", phone: null, website: null, timezone: "America/Sao_Paulo" });
  const [businessProfileLoading, setBusinessProfileLoading] = useState(false);
  const [customers, setCustomers] = useState<Customer[]>([]);
  const [services, setServices] = useState<Service[]>([]);
  const [bookings, setBookings] = useState<Booking[]>([]);
  const [schedulableResources, setSchedulableResources] = useState<SchedulableResource[]>([]);
  const [resourceForm, setResourceForm] = useState({ name: '', type: 'ROOM' as SchedulableResourceType, unitName: '' });
  const [retentionInsights, setRetentionInsights] = useState<RetentionOverview | null>(null);
  const [retentionUnavailable, setRetentionUnavailable] = useState(false);
  const [financeAccounts, setFinanceAccounts] = useState<FinanceAccount[]>([]);
  const [financeJournals, setFinanceJournals] = useState<FinanceJournal[]>([]);
  const [financeDocuments, setFinanceDocuments] = useState<FinanceDocument[]>([]);
  const [financeJournalDetails, setFinanceJournalDetails] = useState<Record<string, FinanceJournalDetail>>({});
  const [financeJournalDetailLoading, setFinanceJournalDetailLoading] = useState<string | null>(null);
  const [financeBalances, setFinanceBalances] = useState<Record<string, FinanceAccountBalance>>({});
  const [financeTrialBalance, setFinanceTrialBalance] = useState<FinanceTrialBalanceReport | null>(null);
  const [financeUnavailable, setFinanceUnavailable] = useState(false);
  const [businessHours, setBusinessHours] = useState<BusinessHours[]>([]);
  const [availabilityConfigured, setAvailabilityConfigured] = useState(false);
  const [tenantTimezone, setTenantTimezoneState] = useState("UTC");
  const [calendarExceptions, setCalendarExceptions] = useState<CalendarException[]>([]);
  const [exceptionForm, setExceptionForm] = useState({ date: "", isClosed: true, opensAt: "09:00", closesAt: "17:00", reason: "" });
  const [slotSearch, setSlotSearch] = useState({ date: "", serviceId: "", resourceId: "" });
  const [availableSlots, setAvailableSlots] = useState<AvailableSlot[]>([]);
  const [availabilityLoading, setAvailabilityLoading] = useState(false);
  const [selectedSlotResourceId, setSelectedSlotResourceId] = useState<string | null>(null);
  const [slotsUnavailable, setSlotsUnavailable] = useState(false);
  const [financeAccountForm, setFinanceAccountForm] = useState({ code: "", name: "", accountType: "ASSET" as FinanceAccountType, currency: "BRL" });
  const [financeJournalForm, setFinanceJournalForm] = useState({ description: "", debitAccountId: "", creditAccountId: "", amount: "" });
  const [financeDocumentForm, setFinanceDocumentForm] = useState({ kind: "RECEIVABLE" as FinanceDocumentKind, reference: "", counterpartyName: "", customerId: "", description: "", currency: "BRL", amount: "", dueDate: "", occurredAt: localDateTimeInput(), controlAccountId: "", offsetAccountId: "" });
  const [financeSettlementForm, setFinanceSettlementForm] = useState({ documentId: "", amount: "", cashAccountId: "", occurredAt: localDateTimeInput() });
  const [financeDocumentIdempotencyKey, setFinanceDocumentIdempotencyKey] = useState(() => createSecureIdempotencyKey());
  const [financeSettlementIdempotencyKey, setFinanceSettlementIdempotencyKey] = useState(() => createSecureIdempotencyKey());
  const [journalToCorrect, setJournalToCorrect] = useState<string | null>(null);
  const [correctionReason, setCorrectionReason] = useState("");
  const [resourcesUnavailable, setResourcesUnavailable] = useState(false);
  const [assignmentSelections, setAssignmentSelections] = useState<Record<string, string[]>>({});
  const [bookingResourceAssignments, setBookingResourceAssignments] = useState<Record<string, SchedulableResource[]>>({});
  const [sessions, setSessions] = useState<ScheduledSession[]>([]);
  const [contracts, setContracts] = useState<MembershipContract[]>([]);
  const [sessionRosters, setSessionRosters] = useState<Record<string, EnrollmentRosterEntry[]>>({});
  const [team, setTeam] = useState<TeamMember[]>([]);
  const [teamInvitations, setTeamInvitations] = useState<TeamInvitation[]>([]);
  const [teamInvitationForm, setTeamInvitationForm] = useState({ email: "", role: "STAFF" as CreatedTeamInvitation["role"] });
  const [createdTeamInvitation, setCreatedTeamInvitation] = useState<CreatedTeamInvitation | null>(null);
  const [invitationTokenToRedeem, setInvitationTokenToRedeem] = useState("");
  const [auditEvents, setAuditEvents] = useState<TenantAuditEvent[]>([]);
  const [auditLoadedTenantSlug, setAuditLoadedTenantSlug] = useState("");
  const [auditSearch, setAuditSearch] = useState("");
  const [auditSearchQuery, setAuditSearchQuery] = useState("");
  const [auditAction, setAuditAction] = useState("ALL");
  const [auditActions, setAuditActions] = useState<string[]>([]);
  const [auditDateFrom, setAuditDateFrom] = useState("");
  const [auditDateTo, setAuditDateTo] = useState("");
  const [auditOffset, setAuditOffset] = useState(0);
  const [auditHasMore, setAuditHasMore] = useState(false);
  const [auditLoading, setAuditLoading] = useState(false);
  const [koviTools, setKoviTools] = useState<KoviToolDefinition[]>([]);
  const [koviRuns, setKoviRuns] = useState<KoviToolRun[]>([]);
  const [koviLoadedTenantSlug, setKoviLoadedTenantSlug] = useState("");
  const [koviUnavailable, setKoviUnavailable] = useState(false);
  const [koviLoading, setKoviLoading] = useState(false);
  const [koviCustomerForm, setKoviCustomerForm] = useState({ fullName: "", email: "", phone: "", notes: "" });
  const [koviRequestIdempotencyKey, setKoviRequestIdempotencyKey] = useState(() => createSecureIdempotencyKey());
  const [koviDecisionToConfirm, setKoviDecisionToConfirm] = useState<{ runId: string; decision: "approve" | "reject" } | null>(null);
  const [saasPlans, setSaasPlans] = useState<SaasPlan[]>([]);
  const [saasSubscription, setSaasSubscription] = useState<SaasSubscription[]>([]);
  const [saasLoadedTenantSlug, setSaasLoadedTenantSlug] = useState("");
  const [saasUnavailable, setSaasUnavailable] = useState(false);
  const [saasLoading, setSaasLoading] = useState(false);
  const [saasIdempotencyKey, setSaasIdempotencyKey] = useState(() => createSecureIdempotencyKey());
  const [stripeBillingStatus, setStripeBillingStatus] = useState<StripeBillingStatus | null>(null);
  const [stripeSelectedPlan, setStripeSelectedPlan] = useState<"STARTER" | "PRO" | "BUSINESS">(() => {
    try {
      const saved = window.sessionStorage.getItem("kovian:selected-plan");
      if (saved === "STARTER" || saved === "PRO" || saved === "BUSINESS") return saved;
    } catch { /* Optional preselection only. */ }
    return "PRO";
  });
  const [stripeSelectedCurrency, setStripeSelectedCurrency] = useState<SupportedCheckoutCurrency>(() => {
    try {
      const saved = window.sessionStorage.getItem("kovian:selected-currency");
      if (saved === "BRL" || saved === "EUR" || saved === "USD") return saved;
    } catch { /* Optional preselection only. */ }
    return "BRL";
  });
  const [stripeSelectedInterval, setStripeSelectedInterval] = useState<"month" | "year">(() => {
    try {
      const saved = window.sessionStorage.getItem("kovian:selected-interval");
      if (saved === "month" || saved === "year") return saved;
    } catch { /* Optional preselection only. */ }
    return "month";
  });
  const [branding, setBranding] = useState<TenantBranding | null>(null);
  const [loading, setLoading] = useState(() => !desktopSession);
  const [dataLoading, setDataLoading] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [customerForm, setCustomerForm] = useState({ fullName: "", email: "", phone: "" });
  const [editingCustomer, setEditingCustomer] = useState<Customer | null>(null);
  const [editCustomerForm, setEditCustomerForm] = useState({ fullName: "", email: "", phone: "", notes: "", status: "ACTIVE" as Customer["status"] });
  const [serviceForm, setServiceForm] = useState({ name: "", durationMinutes: "30", price: "0", currency: "BRL" });
  const [editingService, setEditingService] = useState<Service | null>(null);
  const [editServiceForm, setEditServiceForm] = useState({ name: "", description: "", durationMinutes: "30", price: "0", currency: "BRL", active: true });
  const [bookingForm, setBookingForm] = useState({ customerId: "", serviceId: "", startsAt: "", notes: "", resourceIds: [] as string[] });
  const [sessionForm, setSessionForm] = useState({ serviceId: "", title: "", startsAt: "", endsAt: "", capacity: "10" });
  const [contractForm, setContractForm] = useState({ customerId: "", planName: "", billingInterval: "MONTHLY" as MembershipBillingInterval, agreedPrice: "0", monthlyClassTarget: "", currency: "BRL", startsOn: new Date(Date.now() - new Date().getTimezoneOffset() * 60000).toISOString().slice(0,10), endsOn: "" });
  const [brandingForm, setBrandingForm] = useState({ businessName: "", shortName: "", accentColor: "#008F78" });
  const [logoFile, setLogoFile] = useState<File | null>(null);
  const [logoFilePreviewUrl, setLogoFilePreviewUrl] = useState("");
  const [logoPreviewUrl, setLogoPreviewUrl] = useState("");
  const [publicBookingSettings, setPublicBookingSettings] = useState<PublicBookingSettings>({ enabled: false, maxDaysAhead: 90, minimumNoticeMinutes: 60, holdMinutes: 5 });
  const [publicBookingSettingsUnavailable, setPublicBookingSettingsUnavailable] = useState(false);
  const [saving, setSaving] = useState(false);
  const [activeArea, setActiveArea] = useState<StudioNavArea | "services" | "plans">("overview");
  const [isMobileMenuOpen, setIsMobileMenuOpen] = useState(false);
  const [globalSearch, setGlobalSearch] = useState("");
  const [onboarding, setOnboarding] = useState({ tenantSlug: "", dismissed: false, guideOpen: false, guideStep: 0 });
  const [onboardingHydratedTenant, setOnboardingHydratedTenant] = useState("");
  const [dataRefresh, setDataRefresh] = useState(0);
  const [searchInput, setSearchInput] = useState("");
  const [searchQuery, setSearchQuery] = useState("");
  const configError = useMemo(() => (desktopSession ? null : validateConfig(live)), [live, desktopSession]);
  const selected = workspaces.find(item => item.tenantSlug === selectedSlug) ?? null;
  const canManageWorkspace = Boolean(selected && ["OWNER", "ADMIN"].includes(selected.role));
  const onboardingTasks = [
    { id: "brand", title: "Personalize nome e cores", description: "Dê a cara do seu negócio ao workspace.", done: Boolean(branding?.customized), area: "management" as const },
    { id: "service", title: "Cadastre um serviço", description: "Defina nome, duração e preço.", done: services.some(item => item.active), area: canManageWorkspace ? "management" as const : "services" as const },
    { id: "hours", title: "Configure a disponibilidade", description: "Ajuste fuso horário e expediente.", done: availabilityConfigured, area: "agenda" as const },
    { id: "customer", title: "Cadastre o primeiro cliente", description: "Comece seu histórico de relacionamento.", done: customers.length > 0, area: "customers" as const },
    { id: "booking", title: "Crie o primeiro agendamento", description: "Conecte cliente, serviço e horário.", done: bookings.length > 0, area: "agenda" as const },
  ].filter(task => canManageWorkspace || task.id !== "brand");
  const onboardingCompleteCount = onboardingTasks.filter(task => task.done).length;
  const guideSteps = canManageWorkspace ? [
    { title: "1. Identidade do seu negócio", description: "Abra Gestão para configurar nome, nome curto e cor principal. A alteração é salva na API do workspace.", area: "management" as const },
    { title: "2. Seus serviços", description: "Cadastre ao menos um serviço com duração e preço. Só serviços ativos podem ser usados nos agendamentos.", area: "management" as const },
    { title: "3. Agenda e horários", description: "Defina o fuso horário e o expediente. Depois, use o formulário de agendamento para testar o fluxo com um cliente.", area: "agenda" as const },
    { title: "4. Seus clientes", description: "Cadastre o primeiro cliente e mantenha os contatos e o histórico organizados.", area: "customers" as const },
  ] : [
    { title: "1. Seus serviços", description: "Confira o catálogo de serviços ativos disponíveis neste workspace.", area: "services" as const },
    { title: "2. Agenda e horários", description: "Confira os horários disponíveis e use a agenda de acordo com sua permissão.", area: "agenda" as const },
    { title: "3. Seus clientes", description: "Consulte e organize os contatos autorizados para seu papel.", area: "customers" as const },
  ];
  const filteredAuditEvents = auditLoadedTenantSlug === selected?.tenantSlug ? auditEvents : [];
  const visibleAuditActions = auditLoadedTenantSlug === selected?.tenantSlug ? auditActions : [];
  const visibleAuditHasMore = auditLoadedTenantSlug === selected?.tenantSlug && auditHasMore;
  const visibleKoviRuns = koviLoadedTenantSlug === selected?.tenantSlug ? koviRuns : [];
  const visibleKoviUnavailable = koviLoadedTenantSlug === selected?.tenantSlug && koviUnavailable;
  const visibleSaasPlans = saasLoadedTenantSlug === selected?.tenantSlug ? saasPlans : [];
  const visibleSaasSubscription = saasLoadedTenantSlug === selected?.tenantSlug ? saasSubscription : [];
  const visibleSaasUnavailable = saasLoadedTenantSlug === selected?.tenantSlug && saasUnavailable;
  useEffect(() => {
    const timeoutId = window.setTimeout(() => {
      setAuditSearchQuery(auditSearch.trim());
      setAuditOffset(0);
    }, 250);
    return () => window.clearTimeout(timeoutId);
  }, [auditSearch]);
  const [connectionStatus, setConnectionStatus] = useState<"online" | "offline" | "checking">("online");

  useEffect(() => {
    const timer = setTimeout(() => {
      setSearchQuery(globalSearch.trim());
      setSearchInput(globalSearch);
    }, 250);
    return () => clearTimeout(timer);
  }, [globalSearch]);

  useEffect(() => {
    if (!live.apiBaseUrl) return;
    const checkHealth = async () => {
      try {
        const res = await fetch(`${live.apiBaseUrl}/actuator/health`, { method: "GET" });
        if (res.ok) {
          setConnectionStatus("online");
        } else {
          setConnectionStatus("offline");
        }
      } catch {
        setConnectionStatus("offline");
      }
    };
    void checkHealth();
    const interval = setInterval(checkHealth, 30000);
    return () => clearInterval(interval);
  }, [live.apiBaseUrl]);

  const dynamicNotifications = useMemo(() => {
    const list: { id: string; title: string; desc: string; time: string }[] = [];
    const now = new Date();

    const unconfirmedToday = bookings.filter((b) => {
      const d = new Date(b.startsAt);
      return b.status === "PENDING" && d.toDateString() === now.toDateString();
    });
    if (unconfirmedToday.length > 0) {
      list.push({
        id: "unconfirmed-today",
        title: "Atendimentos pendentes",
        desc: `${unconfirmedToday.length} agendamento(s) para hoje aguardando confirmação.`,
        time: "Hoje",
      });
    }

    const noShows = bookings.filter((b) => b.status === "NO_SHOW");
    if (noShows.length > 0) {
      list.push({
        id: "recent-noshows",
        title: "Alunos com faltas",
        desc: `${noShows.length} falta(s) registrada(s). Envie uma mensagem de acompanhamento.`,
        time: "Recente",
      });
    }

    const inactive = customers.filter((c) => c.status === "INACTIVE");
    if (inactive.length > 0) {
      list.push({
        id: "inactive-students",
        title: "Alunos inativos",
        desc: `${inactive.length} aluno(s) inativo(s) disponíveis para plano de reativação.`,
        time: "Workspace",
      });
    }

    return list;
  }, [bookings, customers]);

  const apiOptions = useMemo<ApiClientOptions | null>(() => {
    if (desktopSession) {
      return {
        baseUrl: desktopSession.apiBaseUrl,
        auth: {
          mode: "desktop-local",
          sessionToken: desktopSession.sessionToken,
          loopbackPort: desktopSession.port,
        },
      };
    }
    return user?.access_token ? {
      baseUrl: live.apiBaseUrl,
      auth: { mode: "oidc", accessToken: user.access_token },
    } : null;
  }, [desktopSession, live.apiBaseUrl, user]);

  // Central bootstrap for desktop auto-updater reconciliation
  useEffect(() => {
    void bootstrapDesktopUpdater(apiOptions ?? undefined);
  }, [apiOptions]);
  useEffect(() => {
    if (!selected) { setOnboardingHydratedTenant(""); return; }
    let cancelled = false;
    const restoreLocal = () => {
      let saved: { dismissed?: boolean; guideOpen?: boolean; guideStep?: number } = {};
      try { saved = JSON.parse(window.localStorage.getItem("kovian-onboarding:" + selected.tenantSlug) ?? "{}"); } catch { /* Start with a clean guide if storage is unavailable. */ }
      if (cancelled) return;
      setOnboarding({ tenantSlug: selected.tenantSlug, dismissed: Boolean(saved.dismissed), guideOpen: Boolean(saved.guideOpen), guideStep: Number.isInteger(saved.guideStep) ? Math.min(guideSteps.length - 1, Math.max(0, saved.guideStep ?? 0)) : 0 });
      setOnboardingHydratedTenant(selected.tenantSlug);
    };
    setOnboardingHydratedTenant("");
    if (!apiOptions) { restoreLocal(); return () => { cancelled = true; }; }
    void getTenantOnboardingPreferences(selected.tenantSlug, apiOptions)
      .then(preferences => {
        if (cancelled) return;
        // If the server has no saved row yet, preserve any offline/local progress instead
        // of overwriting it with API defaults; first-time users still get the guided tour.
        if (!preferences.initialized) { restoreLocal(); return; }
        setOnboarding({ tenantSlug: selected.tenantSlug, dismissed: preferences.dismissed, guideOpen: preferences.guideOpen, guideStep: Math.min(guideSteps.length - 1, Math.max(0, preferences.guideStep)) });
        setOnboardingHydratedTenant(selected.tenantSlug);
      })
      .catch(restoreLocal);
    return () => { cancelled = true; };
  }, [selected?.tenantSlug, selected?.role, apiOptions]);
  useEffect(() => {
    if (!selected || onboarding.tenantSlug !== selected.tenantSlug) return;
    try { window.localStorage.setItem("kovian-onboarding:" + selected.tenantSlug, JSON.stringify(onboarding)); } catch { /* Local fallback only. */ }
    if (!apiOptions || onboardingHydratedTenant !== selected.tenantSlug) return;
    const preferences: TenantOnboardingPreferences = { dismissed: onboarding.dismissed, guideOpen: onboarding.guideOpen, guideStep: onboarding.guideStep };
    void updateTenantOnboardingPreferences(selected.tenantSlug, preferences, apiOptions).catch(() => { /* Local progress remains available if the API is offline. */ });
  }, [selected?.tenantSlug, onboarding, apiOptions, onboardingHydratedTenant]);

  useEffect(() => {
    if (!selected || !apiOptions || !["OWNER", "ADMIN"].includes(selected.role)) return;
    let cancelled = false;
    setBusinessProfileLoading(true);
    void getTenantBusinessProfile(selected.tenantSlug, apiOptions)
      .then(profile => { if (!cancelled) { setBusinessProfile(profile); setTenantTimezoneState(profile.timezone); } })
      .catch(() => { if (!cancelled) setBusinessProfile({ businessType: "GENERAL", phone: null, website: null, timezone: tenantTimezone }); })
      .finally(() => { if (!cancelled) setBusinessProfileLoading(false); });
    return () => { cancelled = true; };
  }, [selected?.tenantSlug, selected?.role, apiOptions, dataRefresh]);
  useEffect(() => {
    if (!logoFile) { setLogoFilePreviewUrl(""); return; }
    const objectUrl = URL.createObjectURL(logoFile);
    setLogoFilePreviewUrl(objectUrl);
    return () => URL.revokeObjectURL(objectUrl);
  }, [logoFile]);
  useEffect(() => {
    if (!selected || !apiOptions || branding?.tenantSlug !== selected.tenantSlug || !branding.logoUploaded) {
      setLogoPreviewUrl("");
      return;
    }
    let cancelled = false;
    let objectUrl = "";
    void fetchTenantLogo(selected.tenantSlug, apiOptions)
      .then(blob => {
        if (cancelled) return;
        objectUrl = URL.createObjectURL(blob);
        setLogoPreviewUrl(objectUrl);
      })
      .catch(() => { if (!cancelled) setLogoPreviewUrl(""); });
    return () => { cancelled = true; if (objectUrl) URL.revokeObjectURL(objectUrl); };
  }, [selected?.tenantSlug, apiOptions, branding?.tenantSlug, branding?.logoUploaded]);
  useEffect(() => { if (activeArea === "management" && (!selected || !["OWNER", "ADMIN"].includes(selected.role))) setActiveArea("overview"); }, [activeArea, selected]);

  const refreshKoviRuns = useCallback(async () => {
    if (!selected || !apiOptions) return;
    setKoviRuns(await listKoviToolRuns(selected.tenantSlug, apiOptions));
    setKoviLoadedTenantSlug(selected.tenantSlug);
  }, [selected, apiOptions]);

  useEffect(() => {
    if (!selected || !apiOptions) { setKoviTools([]); setKoviRuns([]); setKoviLoadedTenantSlug(""); setKoviUnavailable(false); return; }
    let cancelled = false; setKoviTools([]); setKoviRuns([]); setKoviUnavailable(false); setKoviLoading(true);
    void Promise.all([listKoviTools(selected.tenantSlug, apiOptions), listKoviToolRuns(selected.tenantSlug, apiOptions)])
      .then(([tools, runs]) => { if (!cancelled) { setKoviTools(tools); setKoviRuns(runs); setKoviLoadedTenantSlug(selected.tenantSlug); setKoviUnavailable(false); } })
      .catch(() => { if (!cancelled) { setKoviTools([]); setKoviRuns([]); setKoviLoadedTenantSlug(selected.tenantSlug); setKoviUnavailable(true); } })
      .finally(() => { if (!cancelled) setKoviLoading(false); });
    return () => { cancelled = true; };
  }, [selected, apiOptions, dataRefresh]);

  useEffect(() => {
    if (!selected || !apiOptions) { setSaasPlans([]); setSaasSubscription([]); setStripeBillingStatus(null); setSaasLoadedTenantSlug(""); setSaasUnavailable(false); return; }
    let cancelled = false; setSaasPlans([]); setSaasSubscription([]); setStripeBillingStatus(null); setSaasUnavailable(false); setSaasLoading(true);
    void getStripeBillingStatus(selected.tenantSlug, apiOptions)
      .then(status => { if (!cancelled) setStripeBillingStatus(status); })
      .catch(() => { if (!cancelled) setStripeBillingStatus(null); });
    void Promise.all([listSaasPlans(selected.tenantSlug, apiOptions), listSaasSubscription(selected.tenantSlug, apiOptions)])
      .then(([plans, subscriptions]) => { if (!cancelled) { setSaasPlans(plans); setSaasSubscription(subscriptions); setSaasLoadedTenantSlug(selected.tenantSlug); setSaasUnavailable(false); } })
      .catch(() => { if (!cancelled) { setSaasPlans([]); setSaasSubscription([]); setSaasLoadedTenantSlug(selected.tenantSlug); setSaasUnavailable(true); } })
      .finally(() => { if (!cancelled) setSaasLoading(false); });
    return () => { cancelled = true; };
  }, [selected, apiOptions, dataRefresh]);

  useEffect(() => {
    if (!selected || saasLoadedTenantSlug !== selected.tenantSlug || saasLoading) return;
    let chosen = "";
    try { chosen = window.sessionStorage.getItem("kovian:selected-plan") ?? ""; } catch { /* Optional convenience only. */ }
    if (!chosen) return;
    if (chosen === "STARTER" || chosen === "PRO" || chosen === "BUSINESS") {
      setStripeSelectedPlan(chosen);
    }
    const plan = saasPlans.find(item => item.code === chosen);
    if (!plan) {
      setNotice("Você escolheu o pacote " + chosen + ". Revise o preço regional na seção Plano e assinatura KOVIAN para iniciar o checkout internacional ou confira os planos exibidos pela API.");
      return;
    }
    setActiveArea("overview");
    setNotice("Pacote selecionado: " + plan.displayName + ". Revise o preço e clique em Assinar plano na seção Plano e assinatura KOVIAN para abrir o checkout hospedado. Nenhuma cobrança foi iniciada.");
  }, [selected?.tenantSlug, saasLoadedTenantSlug, saasLoading, saasPlans]);

  const startInternationalStripeCheckout = async () => {
    if (!selected || !apiOptions || saving || !["OWNER", "ADMIN"].includes(selected.role)) return;
    setSaving(true); setError("");
    try {
      const session = await createStripeCheckoutSession(selected.tenantSlug, apiOptions, {
        plan: stripeSelectedPlan,
        currency: stripeSelectedCurrency,
        interval: stripeSelectedInterval,
        email: typeof user?.profile?.email === "string" ? user.profile.email : undefined,
        idempotencyKey: saasIdempotencyKey,
      });
      setSaasIdempotencyKey(createSecureIdempotencyKey());
      window.location.assign(validateHostedCheckoutUrl(session.url));
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : t("Não foi possível iniciar o checkout internacional.", "Could not start international checkout."));
    } finally {
      setSaving(false);
    }
  };

  const openStripePortal = async () => {
    if (!selected || !apiOptions || saving || !["OWNER", "ADMIN"].includes(selected.role)) return;
    setSaving(true); setError("");
    try {
      const portal = await createStripeBillingPortal(selected.tenantSlug, apiOptions);
      window.location.assign(validateHostedCheckoutUrl(portal.url));
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : t("Não foi possível abrir o portal de cobrança.", "Could not open the billing portal."));
    } finally {
      setSaving(false);
    }
  };

  const startSaasPlan = async (plan: SaasPlan) => {
    if (!selected || !apiOptions || saving || !["OWNER", "ADMIN"].includes(selected.role)) return;
    setSaving(true); setError("");
    try {
      if (plan.priceAmount > 0) {
        const checkout = await createSaasCheckout(selected.tenantSlug, apiOptions, plan.code, saasIdempotencyKey);
        setSaasIdempotencyKey(createSecureIdempotencyKey());
        window.location.assign(validateHostedCheckoutUrl(checkout.checkoutUrl));
        return;
      }
      const subscription = await startSaasSubscription(selected.tenantSlug, apiOptions, plan.code, saasIdempotencyKey);
      setSaasSubscription([subscription]); setSaasLoadedTenantSlug(selected.tenantSlug); setSaasUnavailable(false); setSaasIdempotencyKey(createSecureIdempotencyKey());
      setNotice("Plano gratuito ativado. Nenhuma cobrança foi criada.");
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Não foi possível iniciar a assinatura."); }
    finally { setSaving(false); }
  };

  const cancelSaasPlan = async () => {
    if (!selected || !apiOptions || saving || !["OWNER", "ADMIN"].includes(selected.role)) return;
    setSaving(true); setError("");
    try {
      const cancelledSubscription = await cancelSaasSubscription(selected.tenantSlug, apiOptions);
      setSaasSubscription([]); setSaasLoadedTenantSlug(selected.tenantSlug);
      setNotice(cancelledSubscription.billingProvider === "MERCADO_PAGO" ? `Assinatura ${cancelledSubscription.planName} cancelada no Mercado Pago.` : `Plano ${cancelledSubscription.planName} cancelado. Nenhum pagamento foi processado.`);
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Não foi possível cancelar o plano."); }
    finally { setSaving(false); }
  };

  const submitKoviCustomerRequest = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault(); if (!selected || !apiOptions || saving) return;
    setSaving(true); setError("");
    try {
      const run = await requestKoviCustomerCreate(selected.tenantSlug, apiOptions, koviRequestIdempotencyKey, {
        fullName: koviCustomerForm.fullName.trim(), email: koviCustomerForm.email.trim() || null,
        phone: koviCustomerForm.phone.trim() || null, notes: koviCustomerForm.notes.trim() || null,
      });
      setKoviCustomerForm({ fullName: "", email: "", phone: "", notes: "" }); setKoviRequestIdempotencyKey(createSecureIdempotencyKey()); await refreshKoviRuns().catch(() => undefined);
      setNotice(run.status === "PENDING_APPROVAL" ? "Solicitação enviada. Outro proprietário ou administrador precisa aprovar." : "Solicitação KOVI registrada.");
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Não foi possível solicitar a operação KOVI."); }
    finally { setSaving(false); }
  };

  const decideKoviRun = async (run: KoviToolRun, decision: "approve" | "reject") => {
    if (!selected || !apiOptions || saving) return;
    setKoviDecisionToConfirm(null);
    setSaving(true); setError("");
    try {
      const updated = decision === "approve" ? await approveKoviToolRun(selected.tenantSlug, apiOptions, run.id) : await rejectKoviToolRun(selected.tenantSlug, apiOptions, run.id);
      await refreshKoviRuns().catch(() => undefined); setNotice(decision === "approve" ? `Operação aprovada. Status: ${updated.status}.` : "Operação rejeitada e auditada.");
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Não foi possível concluir a decisão KOVI."); }
    finally { setSaving(false); }
  };

  const loadWorkspaces = useCallback(async (activeUser: User) => {
    if (!activeUser.access_token) throw new Error("O provedor não retornou access token. Verifique o escopo e a configuração do cliente OIDC.");
    const options = { baseUrl: live.apiBaseUrl, accessToken: activeUser.access_token };
    const result = await listWorkspaces(options);
    setWorkspaces(result);
    setSelectedSlug(current => result.some(item => item.tenantSlug === current) ? current : (result[0]?.tenantSlug ?? ""));
  }, [live.apiBaseUrl]);

  useEffect(() => {
    if (desktopSession || !manager) {
      setLoading(false);
      return;
    }
    
    let mounted = true;
    const boot = async () => {
      try {
        if (configError) throw new Error(configError);
        const callbackParams = new URLSearchParams(window.location.search);
        if (callbackParams.has("error")) {
          const providerError = callbackParams.get("error") ?? "authentication_error";
          window.history.replaceState({}, document.title, window.location.pathname);
          throw new Error(`O provedor OIDC não concluiu o login (${providerError.replace(/[^a-zA-Z0-9_-]/g, "").slice(0, 48)}). Confira as configurações do cliente e tente novamente.`);
        }
        if (window.location.pathname === "/auth/callback" || (callbackParams.has("code") && callbackParams.has("state"))) {
          const callbackUser = await consumeRedirectCallback(manager);
          const callbackDestination = window.location.pathname === "/auth/callback" ? "/" : `${window.location.pathname}${window.location.hash}`;
          window.history.replaceState({}, document.title, callbackDestination);
          if (mounted) setUser(callbackUser);
        } else {
          const existing = await manager.getUser();
          if (existing && !existing.expired && existing.access_token) { if (mounted) setUser(existing); }
          else if (existing) await manager.removeUser();
        }
      } catch (cause) { if (mounted) setError(cause instanceof Error ? cause.message : "Não foi possível concluir a autenticação OIDC."); }
      finally { if (mounted) setLoading(false); }
    };
    const onLoaded = (next: User) => { if (mounted) setUser(next); };
    const onUnloaded = () => { if (mounted) { setUser(null); setWorkspaces([]); setSelectedSlug(""); } };
    manager.events.addUserLoaded(onLoaded);
    manager.events.addUserUnloaded(onUnloaded);
    void boot();
    return () => { mounted = false; manager.events.removeUserLoaded(onLoaded); manager.events.removeUserUnloaded(onUnloaded); };
  }, [configError, manager, desktopSession]);

  useEffect(() => {
    if (!user || !user.access_token) return;
    let cancelled = false;
    setLoading(true); setError("");
    void loadWorkspaces(user).catch(cause => { if (!cancelled) setError(cause instanceof Error ? cause.message : "Falha ao carregar workspaces autorizados."); }).finally(() => { if (!cancelled) setLoading(false); });
    return () => { cancelled = true; };
  }, [user, loadWorkspaces]);

  useEffect(() => {
    if (!selected || !apiOptions) { setCustomers([]); setServices([]); setBookings([]); setSessions([]); setContracts([]); setSessionRosters({}); setTeam([]); setTeamInvitations([]); setCreatedTeamInvitation(null); setAuditEvents([]); setBranding(null); return; }
    let cancelled = false;
    setDataLoading(true); setError(""); setNotice("");
    const slug = selected.tenantSlug;
    const load = async () => {
      const outcomes = await Promise.allSettled([
        listCustomers(slug, apiOptions, { q: searchQuery, limit: 20 }),
        listServices(slug, apiOptions, { q: searchQuery, limit: 20 }),
        listBookings(slug, apiOptions, { q: searchQuery, limit: 20 }),
        getTenantBranding(slug, apiOptions),
        listSessions(slug, apiOptions, { q: searchQuery, limit: 20 }),
        listMembershipContracts(slug, apiOptions),
        ["OWNER", "ADMIN"].includes(selected.role) ? listTeamMembers(slug, apiOptions) : Promise.resolve([] as TeamMember[]),
        ["OWNER", "ADMIN"].includes(selected.role) ? listTeamInvitations(slug, apiOptions) : Promise.resolve([] as TeamInvitation[]),
      ] as const);
      if (cancelled) return;
      const failures = outcomes.filter(result => result.status === "rejected");
      if (outcomes[0].status === "fulfilled") setCustomers(outcomes[0].value); else setCustomers([]);
      if (outcomes[1].status === "fulfilled") setServices(outcomes[1].value); else setServices([]);
      if (outcomes[2].status === "fulfilled") setBookings(outcomes[2].value); else setBookings([]);
      if (outcomes[3].status === "fulfilled") { setBranding(outcomes[3].value); setBrandingForm({ businessName: outcomes[3].value.businessName, shortName: outcomes[3].value.shortName, accentColor: outcomes[3].value.accentColor }); } else setBranding(null);
      if (outcomes[4].status === "fulfilled") setSessions(outcomes[4].value); else setSessions([]);
      if (outcomes[5].status === "fulfilled") setContracts(outcomes[5].value); else setContracts([]);
      if (outcomes[6].status === "fulfilled") setTeam(outcomes[6].value); else setTeam([]);
      if (outcomes[7].status === "fulfilled") setTeamInvitations(outcomes[7].value); else setTeamInvitations([]);
      if (failures.length) setNotice(`${failures.length} módulo(s) não puderam ser carregados. As seções afetadas aparecem vazias; nenhum dado de demonstração foi usado.`);
    };
    void load().catch(cause => { if (!cancelled) setError(cause instanceof Error ? cause.message : "Falha ao consultar a API."); }).finally(() => { if (!cancelled) setDataLoading(false); });
    return () => { cancelled = true; };
  }, [selected, apiOptions, dataRefresh, searchQuery]);

  useEffect(() => {
    if (!selected || !apiOptions || !["OWNER", "ADMIN"].includes(selected.role)) {
      setAuditEvents([]); setAuditActions([]); setAuditLoadedTenantSlug(""); setAuditHasMore(false); setAuditLoading(false); return;
    }
    let cancelled = false;
    setAuditLoading(true);
    const action = auditAction === "ALL" ? undefined : auditAction;
    const q = auditSearchQuery || undefined;
    const from = auditDateFrom ? new Date(`${auditDateFrom}T00:00:00`).toISOString() : undefined;
    const endDate = auditDateTo ? new Date(`${auditDateTo}T00:00:00`) : null;
    if (endDate) endDate.setDate(endDate.getDate() + 1);
    const to = endDate ? endDate.toISOString() : undefined;
    if (auditDateFrom && auditDateTo && auditDateFrom > auditDateTo) {
      setAuditEvents([]); setAuditHasMore(false); setAuditLoading(false); return;
    }
    void listAuditEvents(selected.tenantSlug, apiOptions, { limit: 100, offset: auditOffset, action, q, from, to })
      .then(events => {
        if (cancelled) return;
        setAuditEvents(events);
        setAuditLoadedTenantSlug(selected.tenantSlug);
        if (auditAction === "ALL" && !q && !from && !to && auditOffset === 0) {
          setAuditActions([...new Set(events.map(event => event.action))].sort());
        }
        setAuditHasMore(events.length === 100 && auditOffset < 10_000);
      })
      .catch(() => { if (!cancelled) { setAuditEvents([]); setAuditActions([]); setAuditLoadedTenantSlug(selected.tenantSlug); setAuditHasMore(false); } })
      .finally(() => { if (!cancelled) setAuditLoading(false); });
    return () => { cancelled = true; };
  }, [selected, apiOptions, dataRefresh, auditAction, auditSearchQuery, auditDateFrom, auditDateTo, auditOffset]);

  useEffect(() => {
    if (!selected || !apiOptions) {
      setSchedulableResources([]); setRetentionInsights(null);
      setResourcesUnavailable(false); setRetentionUnavailable(false); return;
    }
    let cancelled = false;
    const slug = selected.tenantSlug;
    void Promise.allSettled([
      listSchedulableResources(slug, apiOptions),
      getRetentionInsights(slug, apiOptions, { inactiveDays: 60, lookbackDays: 90, limit: 20 }),
    ]).then(results => {
      if (cancelled) return;
      if (results[0].status === "fulfilled") { setSchedulableResources(results[0].value); setResourcesUnavailable(false); }
      else { setSchedulableResources([]); setResourcesUnavailable(true); }
      if (results[1].status === "fulfilled") { setRetentionInsights(results[1].value); setRetentionUnavailable(false); }
      else { setRetentionInsights(null); setRetentionUnavailable(true); }
    });
    return () => { cancelled = true; };
  }, [selected, apiOptions, dataRefresh]);
  useEffect(() => {
    if (!selected || !apiOptions || activeArea !== "agenda") return;
    let cancelled = false;
    void Promise.allSettled([
      listBusinessHours(selected.tenantSlug, apiOptions),
      listCalendarExceptions(selected.tenantSlug, apiOptions),
      getTenantTimezone(selected.tenantSlug, apiOptions),
    ]).then(results => {
      if (cancelled) return;
      if (results[0].status === "fulfilled" && results[1].status === "fulfilled" && results[2].status === "fulfilled") {
        setBusinessHours(results[0].value);
        setAvailabilityConfigured(results[0].value.length > 0);
        setCalendarExceptions(results[1].value);
        setTenantTimezoneState(results[2].value.timezoneId);
      } else {
        setAvailabilityConfigured(false);
      }
    });
    return () => { cancelled = true; };
  }, [selected, apiOptions, activeArea, dataRefresh]);

  useEffect(() => {
    if (!selected || !apiOptions || !["OWNER", "ADMIN", "MANAGER"].includes(selected.role)) {
      setPublicBookingSettings({ enabled: false, maxDaysAhead: 90, minimumNoticeMinutes: 60, holdMinutes: 5 });
      setPublicBookingSettingsUnavailable(false);
      return;
    }
    let cancelled = false;
    void getPublicBookingSettings(selected.tenantSlug, apiOptions)
      .then(value => { if (!cancelled) { setPublicBookingSettings(value); setPublicBookingSettingsUnavailable(false); } })
      .catch(() => { if (!cancelled) setPublicBookingSettingsUnavailable(true); });
    return () => { cancelled = true; };
  }, [selected, apiOptions, dataRefresh]);
  const saveTenantTimezone = async () => {
    if (!selected || !apiOptions || saving) return;
    setSaving(true); setError("");
    try {
      const saved = await setTenantTimezone(selected.tenantSlug, tenantTimezone, apiOptions);
      setTenantTimezoneState(saved.timezoneId);
      setNotice("Fuso horário da empresa salvo. Novas pesquisas usarão este fuso.");
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Não foi possível salvar o fuso horário."); }
    finally { setSaving(false); }
  };

  const saveBusinessHours = async () => {
    if (!selected || !apiOptions || saving) return;
    setSaving(true); setError("");
    try {
      const normalized: BusinessHoursInput[] = Array.from({length:7}, (_, index) => {
        const weekday = index + 1;
        const item = businessHours.find(hour => hour.weekday === weekday);
        return item ?? { weekday, isOpen:false, opensAt:null, closesAt:null, slotIntervalMinutes:30, bufferMinutes:0 };
      }).map(hour => ({ ...hour, opensAt:hour.isOpen ? hour.opensAt ?? "09:00" : null, closesAt:hour.isOpen ? hour.closesAt ?? "17:00" : null }));
      const saved = await replaceBusinessHours(selected.tenantSlug, normalized, apiOptions);
      setBusinessHours(saved); setAvailabilityConfigured(true);
      setNotice("Horários semanais salvos e auditados.");
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Não foi possível salvar os horários."); }
    finally { setSaving(false); }
  };

  const saveCalendarException = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!selected || !apiOptions || saving) return;
    setSaving(true); setError("");
    try {
      const payload: CalendarExceptionInput = {
        date: exceptionForm.date, isClosed: exceptionForm.isClosed,
        opensAt: exceptionForm.isClosed ? null : exceptionForm.opensAt,
        closesAt: exceptionForm.isClosed ? null : exceptionForm.closesAt,
        reason: exceptionForm.reason.trim() || null,
      };
      const saved = await upsertCalendarException(selected.tenantSlug, payload, apiOptions);
      setCalendarExceptions(old => [...old.filter(item => item.date !== saved.date), saved].sort((a,b)=>a.date.localeCompare(b.date)));
      setNotice("Exceção de calendário salva e auditada.");
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Não foi possível salvar a exceção."); }
    finally { setSaving(false); }
  };

  const searchAvailableSlots = async (event?: React.FormEvent<HTMLFormElement>) => {
    event?.preventDefault();
    if (!selected || !apiOptions) return;
    const date = slotSearch.date || bookingForm.startsAt.slice(0,10);
    const serviceId = slotSearch.serviceId || bookingForm.serviceId;
    const resourceId = slotSearch.resourceId;
    if (!date || !serviceId) { setError("Selecione uma data e um serviço antes de pesquisar horários."); return; }
    setSaving(true); setAvailabilityLoading(true); setError(""); setSlotsUnavailable(false);
    try {
      const slots = await getAvailableSlots(selected.tenantSlug, date, serviceId, apiOptions, resourceId || undefined);
      setAvailableSlots(slots);
      setNotice(slots.length ? "Horários disponíveis carregados pela API." : "Nenhum horário disponível para os filtros informados.");
    } catch (cause) { setAvailableSlots([]); setSlotsUnavailable(true); setError(cause instanceof Error ? cause.message : "Não foi possível pesquisar horários."); }
    finally { setSaving(false); setAvailabilityLoading(false); }
  };

  const chooseAvailableSlot = (slot: AvailableSlot) => {
    const instant = new Date(slot.startsAt);
    if (!Number.isFinite(instant.getTime())) return;
    const localInput = new Date(instant.getTime() - instant.getTimezoneOffset() * 60000).toISOString().slice(0,16);
    setBookingForm(old => ({ ...old, startsAt: localInput, serviceId: slotSearch.serviceId || old.serviceId }));
    setSelectedSlotResourceId(slot.resourceId);
    setNotice(slot.resourceId
      ? "Horário e profissional selecionados. Após criar o agendamento, confirme a associação na seção Recursos da agenda."
      : "Horário selecionado. Escolha o cliente para concluir o agendamento.");
  };

  useEffect(() => {
    if (!selected || !apiOptions) { setFinanceAccounts([]); setFinanceJournals([]); setFinanceDocuments([]); setFinanceBalances({}); setFinanceTrialBalance(null); setFinanceUnavailable(false); return; }
    let cancelled = false;
    void Promise.allSettled([
      listFinanceAccounts(selected.tenantSlug, apiOptions),
      listFinanceJournals(selected.tenantSlug, apiOptions, 30),
      getFinanceTrialBalance(selected.tenantSlug, apiOptions),
      listFinanceDocuments(selected.tenantSlug, apiOptions, 100),
    ]).then(results => {
      if (cancelled) return;
      if (results[0].status === "fulfilled" && results[1].status === "fulfilled" && results[3].status === "fulfilled") {
        const accounts = results[0].value;
        const journals = results[1].value;
        // The advanced trial-balance report is a separately entitled feature. A 403 there
        // must not hide ordinary finance accounts, journals or documents on the FREE plan.
        setFinanceTrialBalance(results[2].status === "fulfilled" ? results[2].value : null);
        setFinanceDocuments(results[3].value);
        setFinanceAccounts(accounts);
        setFinanceJournals(journals);
        setFinanceUnavailable(false);
        void Promise.allSettled(accounts.map(account => getFinanceAccountBalance(selected.tenantSlug, account.id, apiOptions)))
          .then(balanceResults => {
            if (cancelled) return;
            const balances: Record<string, FinanceAccountBalance> = {};
            balanceResults.forEach((result, index) => {
              if (result.status === "fulfilled") balances[accounts[index].id] = result.value;
            });
            setFinanceBalances(balances);
          });
      } else {
        setFinanceAccounts([]);
        setFinanceJournals([]);
        setFinanceDocuments([]);
        setFinanceTrialBalance(null);
        setFinanceUnavailable(true);
      }
    });
    return () => { cancelled = true; };
  }, [selected, apiOptions, dataRefresh]);

  const toggleFinanceJournalDetails = async (journalId: string) => {
    if (financeJournalDetails[journalId]) {
      setFinanceJournalDetails(old => { const next = {...old}; delete next[journalId]; return next; });
      return;
    }
    if (!selected || !apiOptions) return;
    setFinanceJournalDetailLoading(journalId);
    try {
      const details = await getFinanceJournalDetails(selected.tenantSlug, journalId, apiOptions);
      setFinanceJournalDetails(old => ({...old, [journalId]: details}));
    } catch (error) {
      setNotice(error instanceof Error ? error.message : "Não foi possível carregar os detalhes do lançamento.");
    } finally {
      setFinanceJournalDetailLoading(null);
    }
  };

  const submitFinanceAccount = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!selected || !apiOptions || saving) return;
    const code = financeAccountForm.code.trim().toUpperCase();
    const name = financeAccountForm.name.trim();
    if (!/^[A-Z0-9._-]{1,40}$/.test(code) || !name || name.length > 160 || !/^[A-Z]{3}$/.test(financeAccountForm.currency)) {
      setError("Informe código, nome e moeda válida para a conta.");
      return;
    }
    setSaving(true); setError("");
    try {
      const created = await createFinanceAccount(selected.tenantSlug, { ...financeAccountForm, code, name }, apiOptions);
      setFinanceAccounts(old => [...old.filter(account => account.id !== created.id), created].sort((a,b) => a.code.localeCompare(b.code)));
      setFinanceAccountForm({ code: "", name: "", accountType: "ASSET", currency: "BRL" });
      setNotice("Conta financeira criada e auditada pela API.");
      setDataRefresh(value => value + 1);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível criar a conta financeira.");
    } finally { setSaving(false); }
  };

  const submitWorkspaceCreation = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!user || !apiOptions || saving) return;
    const businessName = workspaceForm.businessName.trim();
    if (!businessName) { setError("Informe o nome do negócio."); return; }
    setSaving(true); setError(""); setNotice("");
    try {
      const created = await provisionWorkspace(apiOptions, {
        businessName,
        businessType: workspaceForm.businessType,
        timezone: workspaceForm.timezone,
        phone: workspaceForm.phone.trim() || undefined,
        website: workspaceForm.website.trim() || undefined,
        idempotencyKey: createSecureIdempotencyKey(),
      });
      await loadWorkspaces(user);
      // The selected package must apply to the workspace just created, not an older workspace.
      setSelectedSlug(created.tenantSlug);
      setWorkspaceForm({ businessName: "", businessType: "GENERAL", timezone: "America/Sao_Paulo", phone: "", website: "" });
      setShowCreateWorkspace(false);
      setNotice("Seu negócio foi criado. Agora vamos organizar os serviços e horários.");
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível criar o workspace.");
    } finally { setSaving(false); }
  };

  const submitBusinessProfile = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!selected || !apiOptions || saving) return;
    setSaving(true); setError("");
    try {
      const saved = await updateTenantBusinessProfile(selected.tenantSlug, businessProfile, apiOptions);
      setBusinessProfile(saved);
      setTenantTimezoneState(saved.timezone);
      setNotice("Dados do negócio salvos com segurança.");
      setDataRefresh(value => value + 1);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível salvar os dados do negócio.");
    } finally { setSaving(false); }
  };

  const submitInvitationRedemption = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!user || !apiOptions || saving) return;
    setSaving(true); setError("");
    try {
      await redeemTeamInvitation(invitationTokenToRedeem, apiOptions);
      setInvitationTokenToRedeem("");
      await loadWorkspaces(user);
      setNotice("Convite aceito. Seu acesso ao workspace foi ativado.");
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível aceitar o convite.");
    } finally { setSaving(false); }
  };

  const submitTeamInvitation = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!selected || !apiOptions || saving) return;
    setSaving(true); setError(""); setCreatedTeamInvitation(null);
    try {
      const created = await createTeamInvitation(selected.tenantSlug, teamInvitationForm, apiOptions);
      setCreatedTeamInvitation(created);
      setTeamInvitationForm({ email: "", role: "STAFF" });
      setNotice("Convite criado. Copie o token e envie por um canal confiável; ele não será exibido novamente.");
      setDataRefresh(value => value + 1);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível criar o convite.");
    } finally { setSaving(false); }
  };

  const revokeTeamInvitationAction = async (invitation: TeamInvitation) => {
    if (!selected || !apiOptions || saving) return;
    if (!window.confirm(`Revogar o convite de ${invitation.email}? O token deixará de funcionar.`)) return;
    setSaving(true); setError("");
    try {
      await revokeTeamInvitation(selected.tenantSlug, invitation.id, apiOptions);
      setTeamInvitations(old => old.filter(item => item.id !== invitation.id));
      setNotice("Convite revogado.");
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível revogar o convite.");
    } finally { setSaving(false); }
  };

  const submitFinanceJournal = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!selected || !apiOptions || saving) return;
    const debitAccount = financeAccounts.find(account => account.id === financeJournalForm.debitAccountId && account.active);
    const creditAccount = financeAccounts.find(account => account.id === financeJournalForm.creditAccountId && account.active);
    const amount = financeJournalForm.amount.trim();
    if (!debitAccount || !creditAccount || debitAccount.id === creditAccount.id
        || debitAccount.currency !== creditAccount.currency
        || !/^(?:0|[1-9]\d*)(?:\.\d{1,4})?$/.test(amount)
        || !/[1-9]/.test(amount) || !financeJournalForm.description.trim()) {
      setError("Informe duas contas ativas e diferentes, na mesma moeda, uma descrição e um valor positivo com até 4 casas decimais.");
      return;
    }
    setSaving(true); setError("");
    try {
      const created = await postFinanceJournal(selected.tenantSlug, {
        idempotencyKey: createSecureIdempotencyKey(),
        description: financeJournalForm.description.trim(),
        currency: debitAccount.currency,
        occurredAt: new Date().toISOString(),
        lines: [
          { accountId: debitAccount.id, direction: "DEBIT", amount },
          { accountId: creditAccount.id, direction: "CREDIT", amount },
        ],
      }, apiOptions);
      setFinanceJournals(old => [created, ...old.filter(journal => journal.id !== created.id)].slice(0, 30));
      setFinanceJournalForm({ description: "", debitAccountId: "", creditAccountId: "", amount: "" });
      setNotice("Lançamento balanceado registrado no livro-razão. Isso não representa uma confirmação de pagamento bancário.");
      setDataRefresh(value => value + 1);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível registrar o lançamento.");
    } finally { setSaving(false); }
  };

  const submitFinanceDocument = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!selected || !apiOptions || saving) return;
    const form = financeDocumentForm;
    const control = financeAccounts.find(account => account.id === form.controlAccountId && account.active);
    const offset = financeAccounts.find(account => account.id === form.offsetAccountId && account.active);
    const expectedControl = form.kind === "RECEIVABLE" ? "ASSET" : "LIABILITY";
    const expectedOffset = form.kind === "RECEIVABLE" ? "REVENUE" : "EXPENSE";
    const amount = form.amount.trim().replace(",", ".");
    if (!form.counterpartyName.trim() || !form.description.trim() || !form.dueDate
        || !Number.isFinite(Date.parse(form.occurredAt)) || !/^[0-9]+(?:[.][0-9]{1,4})?$/.test(amount)
        || Number(amount) <= 0 || !control || !offset || control.accountType !== expectedControl
        || offset.accountType !== expectedOffset || control.id === offset.id
        || control.currency !== form.currency || offset.currency !== form.currency
        || (form.customerId && form.kind !== "RECEIVABLE")) {
      setError("Confira contraparte, valor, datas e contas contábeis compatíveis com o tipo do documento.");
      return;
    }
    setSaving(true); setError("");
    try {
      await createFinanceDocument(selected.tenantSlug, {
        kind: form.kind, idempotencyKey: financeDocumentIdempotencyKey, reference: form.reference || null,
        counterpartyName: form.counterpartyName, customerId: form.customerId || null,
        description: form.description, currency: form.currency, amount, dueDate: form.dueDate,
        occurredAt: new Date(form.occurredAt).toISOString(), controlAccountId: control.id, offsetAccountId: offset.id,
      }, apiOptions);
      setFinanceDocumentForm(old => ({...old, reference:"", counterpartyName:"", customerId:"", description:"", amount:"", dueDate:""}));
      setFinanceDocumentIdempotencyKey(createSecureIdempotencyKey());
      setNotice("Documento criado e competência lançada no livro-razão. Nenhum pagamento bancário foi processado.");
      setDataRefresh(value => value + 1);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível registrar o documento financeiro.");
    } finally { setSaving(false); }
  };

  const voidFinanceDocumentAction = async (document: FinanceDocument) => {
    if (!selected || !confirm("Estornar a competência deste documento? Esta ação é auditada e não pode ser apagada.")) return;
    setSaving(true); setError("");
    try {
      await voidFinanceDocument(selected.tenantSlug, document.id, {
        occurredAt: document.occurredAt, reason: "Cancelamento do documento financeiro",
      }, apiOptions!);
      setDataRefresh(value => value + 1);
      setNotice("Documento cancelado e competência estornada no livro-razão.");
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível cancelar o documento financeiro.");
    } finally { setSaving(false); }
  };

  const submitFinanceSettlement = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!selected || !apiOptions || saving) return;
    const document = financeDocuments.find(item => item.id === financeSettlementForm.documentId
      && (item.status === "OPEN" || item.status === "PARTIALLY_SETTLED"));
    const cash = financeAccounts.find(account => account.id === financeSettlementForm.cashAccountId && account.active);
    const amount = financeSettlementForm.amount.trim().replace(",", ".");
    if (!document || !cash || cash.accountType !== "ASSET" || cash.currency !== document.currency
        || !/^[0-9]+(?:[.][0-9]{1,4})?$/.test(amount) || Number(amount) <= 0
        || !Number.isFinite(Date.parse(financeSettlementForm.occurredAt))) {
      setError("Selecione documento aberto, conta de caixa na mesma moeda, valor positivo e data válida.");
      return;
    }
    setSaving(true); setError("");
    try {
      await settleFinanceDocument(selected.tenantSlug, document.id, {
        idempotencyKey: financeSettlementIdempotencyKey, amount, occurredAt: new Date(financeSettlementForm.occurredAt).toISOString(),
        cashAccountId: cash.id,
      }, apiOptions);
      setFinanceSettlementForm(old => ({...old, amount:"", documentId:""}));
      setFinanceSettlementIdempotencyKey(createSecureIdempotencyKey());
      setNotice("Baixa parcial/total registrada no livro-razão. Isso não confirma liquidação bancária.");
      setDataRefresh(value => value + 1);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível registrar a baixa do documento.");
    } finally { setSaving(false); }
  };

  const submitJournalCorrection = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!selected || !apiOptions || !journalToCorrect || saving) return;
    setSaving(true); setError("");
    try {
      const corrected = await reverseFinanceJournal(selected.tenantSlug, journalToCorrect, {
        idempotencyKey: createSecureIdempotencyKey(), occurredAt: new Date().toISOString(), reason: correctionReason.trim() || null,
      }, apiOptions);
      setFinanceJournals(old => [
        corrected,
        ...old.map(journal => journal.id === journalToCorrect ? { ...journal, status: "REVERSED" as const } : journal)
          .filter(journal => journal.id !== corrected.id),
      ].slice(0,30));
      setJournalToCorrect(null); setCorrectionReason("");
      setNotice("Lançamento corrigido por uma entrada inversa auditada. O registro original foi preservado.");
      setDataRefresh(value => value + 1);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível corrigir o lançamento.");
    } finally { setSaving(false); }
  };

  const signIn = async () => {
    if (!manager) return;
    setError("");
    try { await manager.signinRedirect(); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Não foi possível iniciar o login."); }
  };
  const signOut = async () => {
    setError("");
    if (!manager) {
      setNotice(t("Modo desktop autônomo (Studio RK). Para sair, feche o aplicativo.", "Autonomous desktop mode (Studio RK). To exit, close the application."));
      return;
    }
    try { await manager.signoutRedirect(); } catch (cause) { setError(cause instanceof Error ? cause.message : "Não foi possível iniciar o encerramento da sessão no provedor."); }
  };
  const refresh = async () => { if (!user) return; setLoading(true); setDataRefresh(value => value + 1); try { await loadWorkspaces(user); } catch (cause) { setError(cause instanceof Error ? cause.message : "Falha ao atualizar workspaces."); } finally { setLoading(false); } };
  const submitCustomer = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault(); if (!selected || !apiOptions || saving) return;
    const fullName = customerForm.fullName.trim();
    if (!fullName) { setError("Informe o nome completo do cliente."); return; }
    setSaving(true); setError("");
    try { const created = await createCustomer(selected.tenantSlug, { fullName, email: customerForm.email.trim() || null, phone: customerForm.phone.trim() || null }, apiOptions); setCustomers(old => [created, ...old.filter(item => item.id !== created.id)].slice(0, 20)); setCustomerForm({ fullName: "", email: "", phone: "" }); setNotice("Cliente salvo na API do workspace."); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Não foi possível criar o cliente."); }
    finally { setSaving(false); }
  };
  const submitService = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault(); if (!selected || !apiOptions || saving) return;
    const name = serviceForm.name.trim(); const durationMinutes = Number(serviceForm.durationMinutes); const price = Number(serviceForm.price);
    if (!name || !Number.isInteger(durationMinutes) || durationMinutes < 5 || durationMinutes > 1440 || !Number.isFinite(price) || price < 0 || !/^[A-Z]{3}$/.test(serviceForm.currency)) { setError("Confira nome, duração de 5 a 1440 minutos, preço não negativo e moeda ISO de 3 letras."); return; }
    setSaving(true); setError("");
    try { const created = await createService(selected.tenantSlug, { name, durationMinutes, price, currency: serviceForm.currency }, apiOptions); setServices(old => [created, ...old.filter(item => item.id !== created.id)].slice(0, 20)); setServiceForm({ name: "", durationMinutes: "30", price: "0", currency: "BRL" }); setNotice("Serviço salvo na API do workspace."); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Não foi possível criar o serviço."); }
    finally { setSaving(false); }
  };

  const submitBooking = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault(); if (!selected || !apiOptions || saving) return;
    const service = services.find(item => item.id === bookingForm.serviceId && item.active);
    const start = new Date(bookingForm.startsAt);
    if (!bookingForm.customerId || !service || !Number.isFinite(start.getTime()) || start.getTime() <= Date.now()) { setError("Selecione um cliente e um serviço ativo, com início futuro."); return; }
    const selectedResourceIds = selectedSlotResourceId
      ? [...new Set([selectedSlotResourceId, ...bookingForm.resourceIds.filter(id=>schedulableResources.find(resource=>resource.id===id)?.type!=="PROFESSIONAL")])]
      : [...new Set(bookingForm.resourceIds)];
    const activeProfessionalExists = schedulableResources.some(resource=>resource.active&&resource.type==="PROFESSIONAL");
    const selectedProfessional = selectedResourceIds.some(id=>schedulableResources.some(resource=>resource.id===id&&resource.active&&resource.type==="PROFESSIONAL"));
    if (activeProfessionalExists && !selectedProfessional) { setError("Selecione um profissional ou escolha um horário disponível para reservar a capacidade correta."); return; }
    setSaving(true); setError("");
    try { const created = await createBooking(selected.tenantSlug, { customerId: bookingForm.customerId, serviceId: service.id, startsAt: start.toISOString(), notes: bookingForm.notes.trim() || null, idempotencyKey: createSecureIdempotencyKey(), resourceIds: selectedResourceIds }, apiOptions); setBookings(old => [created,...old.filter(item=>item.id!==created.id)].slice(0,20)); setBookingForm({customerId:"",serviceId:"",startsAt:"",notes:"",resourceIds:[]}); setSelectedSlotResourceId(null); setNotice("Agendamento criado e auditado pela API."); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Não foi possível criar o agendamento."); }
    finally { setSaving(false); }
  };
  const assignResourcesToBooking = async (booking: Booking) => {
    if (!selected || !apiOptions || saving) return;
    const resourceIds = assignmentSelections[booking.id] ?? [];
    if (!resourceIds.length) { setError("Selecione ao menos um recurso para este agendamento."); return; }
    setSaving(true); setError("");
    try {
      const assigned = await assignSchedulableResourcesToBooking(selected.tenantSlug, booking.id, resourceIds, apiOptions);
      setBookingResourceAssignments(old => ({...old, [booking.id]: assigned}));
      setNotice("Recursos associados ao agendamento. A API validou conflitos e permissões.");
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Nao foi possivel associar os recursos."); }
    finally { setSaving(false); }
  };

  const loadBookingResources = async (bookingId: string) => {
    if (!selected || !apiOptions) return;
    try {
      const assigned = await listBookingResourceAssignments(selected.tenantSlug, bookingId, apiOptions);
      setBookingResourceAssignments(old => ({...old, [bookingId]: assigned}));
      setAssignmentSelections(old => ({...old, [bookingId]: assigned.map(item => item.id)}));
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Nao foi possivel consultar recursos associados."); }
  };
  const clearResourcesFromBooking = async (booking: Booking) => {
    if (!selected || !apiOptions || saving) return;
    if (!window.confirm("Remover todos os recursos associados a este agendamento?")) return;
    setSaving(true); setError("");
    try {
      await clearBookingResourceAssignments(selected.tenantSlug, booking.id, apiOptions);
      setBookingResourceAssignments(old => ({...old, [booking.id]: []}));
      setAssignmentSelections(old => ({...old, [booking.id]: []}));
      setNotice("Recursos removidos do agendamento. A alteração foi auditada.");
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Não foi possível remover os recursos."); }
    finally { setSaving(false); }
  };

  const submitSchedulableResource = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!selected || !apiOptions || saving) return;
    const name = resourceForm.name.trim();
    if (!name) { setError("Informe o nome do recurso."); return; }
    setSaving(true); setError("");
    try {
      const created = await createSchedulableResource(selected.tenantSlug,
        { name, type: resourceForm.type, unitName: resourceForm.unitName.trim() || null }, apiOptions);
      setSchedulableResources(old => [created, ...old.filter(item => item.id !== created.id)]);
      setResourceForm({ name: "", type: resourceForm.type, unitName: "" });
      setNotice("Recurso de agenda cadastrado pela API.");
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Nao foi possivel cadastrar o recurso."); }
    finally { setSaving(false); }
  };
  const submitSession = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault(); if (!selected || !apiOptions || saving) return;
    const start = new Date(sessionForm.startsAt), end = new Date(sessionForm.endsAt), capacity = Number(sessionForm.capacity);
    if (!sessionForm.title.trim() || !sessionForm.serviceId || !Number.isFinite(start.getTime()) || !Number.isFinite(end.getTime()) || start <= new Date() || end <= start || !Number.isInteger(capacity) || capacity < 1 || capacity > 500) { setError("Confira serviço, título, início futuro, término posterior e capacidade de 1 a 500."); return; }
    setSaving(true); setError("");
    try { const created = await createSession(selected.tenantSlug, { serviceId: sessionForm.serviceId, title: sessionForm.title.trim(), startsAt: start.toISOString(), endsAt: end.toISOString(), capacity }, apiOptions); setSessions(old=>[created,...old.filter(item=>item.id!==created.id)]); setSessionForm({serviceId:"",title:"",startsAt:"",endsAt:"",capacity:"10"}); setNotice("Turma criada pela API."); }
    catch(cause){setError(cause instanceof Error?cause.message:"Não foi possível criar a turma.");} finally{setSaving(false);}
  };
  const submitContract = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault(); if (!selected || !apiOptions || saving) return;
    const price=Number(contractForm.agreedPrice);
    const monthlyClassTarget=contractForm.monthlyClassTarget.trim()===""?null:Number(contractForm.monthlyClassTarget);
    if (!contractForm.customerId || !contractForm.planName.trim() || !Number.isFinite(price) || price<0 || !/^[A-Z]{3}$/.test(contractForm.currency) || (monthlyClassTarget!==null && (!Number.isInteger(monthlyClassTarget)||monthlyClassTarget<1||monthlyClassTarget>500)) || (contractForm.endsOn && contractForm.endsOn<contractForm.startsOn)) { setError("Confira cliente, plano, preço, meta mensal (1 a 500, se informada), moeda e período do contrato."); return; }
    setSaving(true); setError("");
    try { const created=await createMembershipContract(selected.tenantSlug,{customerId:contractForm.customerId,planName:contractForm.planName.trim(),billingInterval:contractForm.billingInterval,agreedPrice:price,monthlyClassTarget,currency:contractForm.currency,startsOn:contractForm.startsOn,endsOn:contractForm.endsOn||null},apiOptions); setContracts(old=>[created,...old]); setContractForm(old=>({...old,customerId:"",planName:"",agreedPrice:"0",monthlyClassTarget:"",endsOn:""})); setNotice("Contrato registrado pela API. Isso não executa cobrança."); }
    catch(cause){setError(cause instanceof Error?cause.message:"Não foi possível criar o contrato.");} finally{setSaving(false);}
  };
  const savePublicBookingSettings = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!selected || !apiOptions || saving) return;
    setSaving(true); setError("");
    try {
      const updated = await updatePublicBookingSettings(selected.tenantSlug, publicBookingSettings, apiOptions);
      setPublicBookingSettings(updated);
      setPublicBookingSettingsUnavailable(false);
      setNotice(updated.enabled ? `Agendamento público ativado: ${window.location.origin}/book/${selected.tenantSlug}` : "Agendamento público desativado.");
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível salvar as configurações de agendamento público.");
    } finally { setSaving(false); }
  };
  const saveBranding = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault(); if(!selected || !apiOptions || saving) return;
    if(!brandingForm.businessName.trim() || !/^[A-Z0-9]{1,3}$/.test(brandingForm.shortName.trim().toUpperCase()) || !/^#[0-9a-fA-F]{6}$/.test(brandingForm.accentColor)){setError("Informe nome, nome curto e uma cor hexadecimal válida.");return;}
    setSaving(true);setError("");try{const updated=await updateTenantBranding(selected.tenantSlug,{businessName:brandingForm.businessName.trim(),shortName:brandingForm.shortName.trim().toUpperCase(),accentColor:brandingForm.accentColor},apiOptions);setBranding(updated);setNotice("Identidade visual salva no workspace.");}catch(cause){setError(cause instanceof Error?cause.message:"Não foi possível salvar a identidade visual.");}finally{setSaving(false);}
  };
  const submitLogoUpload = async () => {
    if (!selected || !apiOptions || !logoFile || saving) return;
    if (!["image/png", "image/jpeg"].includes(logoFile.type)) {
      setError("Escolha um arquivo PNG ou JPEG. SVG e outros formatos não são aceitos.");
      return;
    }
    if (logoFile.size < 1 || logoFile.size > 524288) {
      setError("O logotipo deve ter até 512 KiB.");
      return;
    }
    setSaving(true); setError("");
    try {
      await uploadTenantLogo(selected.tenantSlug, logoFile, apiOptions);
      setLogoFile(null);
      setBranding(old => old && old.tenantSlug === selected.tenantSlug ? { ...old, logoUploaded: true } : old);
      setNotice("Logotipo salvo no workspace. Ele será exibido no agendamento público quando essa página estiver ativada.");
      setDataRefresh(value => value + 1);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível enviar o logotipo.");
    } finally { setSaving(false); }
  };
  const removeLogo = async () => {
    if (!selected || !apiOptions || saving || !branding?.logoUploaded) return;
    setSaving(true); setError("");
    try {
      await deleteTenantLogo(selected.tenantSlug, apiOptions);
      setLogoFile(null);
      setBranding(old => old && old.tenantSlug === selected.tenantSlug ? { ...old, logoUploaded: false } : old);
      setLogoPreviewUrl("");
      setNotice("Logotipo removido do workspace.");
      setDataRefresh(value => value + 1);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível remover o logotipo.");
    } finally { setSaving(false); }
  };

  const setContractStatus = async (contract: MembershipContract, status: "ACTIVE"|"FROZEN"|"CANCELLED") => {
    if(!selected || !apiOptions || saving) return; setSaving(true);setError("");
    try{const updated=await updateMembershipContractStatus(selected.tenantSlug,contract.id,{status},apiOptions);setContracts(old=>old.map(item=>item.id===updated.id?updated:item));setNotice("Status do contrato atualizado. Nenhuma cobrança foi executada.");}catch(cause){setError(cause instanceof Error?cause.message:"Não foi possível atualizar o contrato.");}finally{setSaving(false);}
  };
  const loadRoster = async (sessionId: string) => { if (!selected || !apiOptions) throw new Error("Selecione seu negócio antes de continuar."); const roster = await listEnrollments(selected.tenantSlug, sessionId, apiOptions); setSessionRosters(old => ({ ...old, [sessionId]: roster })); };
  const addEnrollment = async (session: ScheduledSession, customerId: string) => { if(!selected || !apiOptions || !customerId || saving) return; setSaving(true);setError(""); try{await enrollCustomer(selected.tenantSlug,session.id,customerId,apiOptions);await loadRoster(session.id);const fresh=await listSessions(selected.tenantSlug,apiOptions);setSessions(fresh);setNotice("Matrícula processada pela API, incluindo lista de espera quando aplicável.");}catch(cause){setError(cause instanceof Error?cause.message:"Não foi possível matricular o cliente.");}finally{setSaving(false);} };
  const cancelRosterEnrollment = async (session: ScheduledSession, enrollment: EnrollmentRosterEntry) => { if(!selected || !apiOptions || saving) return; setSaving(true);setError("");try{await cancelEnrollment(selected.tenantSlug,session.id,enrollment.id,apiOptions);await loadRoster(session.id);setSessions(await listSessions(selected.tenantSlug,apiOptions));setNotice("Inscrição cancelada.");}catch(cause){setError(cause instanceof Error?cause.message:"Não foi possível cancelar a inscrição.");}finally{setSaving(false);} };
  const setRosterAttendance = async (session: ScheduledSession, enrollment: EnrollmentRosterEntry, status: SessionAttendanceStatus) => { if(!selected || !apiOptions || saving) return; setSaving(true);setError("");try{await updateEnrollmentAttendance(selected.tenantSlug,session.id,enrollment.id,status,apiOptions);await loadRoster(session.id);setSessions(await listSessions(selected.tenantSlug,apiOptions));setNotice(status==="ATTENDED"?"Presença registrada.":"Falta registrada.");}catch(cause){setError(cause instanceof Error?cause.message:"Não foi possível atualizar a presença.");}finally{setSaving(false);} };
  const setBulkRosterAttendance = async (session: ScheduledSession, status: SessionAttendanceStatus) => { if(!selected || !apiOptions || saving) return; const pendingIds=(sessionRosters[session.id]??[]).filter(item=>item.status==="BOOKED").map(item=>item.id);if(!pendingIds.length)return;setSaving(true);setError("");try{const result=await updateSessionAttendanceBulk(selected.tenantSlug,session.id,pendingIds,status,apiOptions);await loadRoster(session.id);setSessions(await listSessions(selected.tenantSlug,apiOptions));setNotice(result.updatedCount+" "+(result.updatedCount===1?"aluno atualizado":"alunos atualizados")+" como "+(status==="ATTENDED"?"presente":"falta")+".");}catch(cause){setError(cause instanceof Error?cause.message:"Não foi possível aplicar a chamada em lote.");}finally{setSaving(false);} };
  const finishSessionAttendance = async (session: ScheduledSession) => { if(!selected || !apiOptions || saving)return;const pending=(sessionRosters[session.id]??[]).filter(item=>item.status==="BOOKED").length;const message=pending>0?"Encerrar a chamada? Os "+pending+" aluno(s) ainda pendentes serão registrados como falta. Esta ação concluirá a turma.":"Encerrar a chamada e concluir esta turma?";if(!window.confirm(message))return;setSaving(true);setError("");try{const result=await closeSessionAttendance(selected.tenantSlug,session.id,apiOptions);setSessions(old=>old.map(item=>item.id===result.session.id?result.session:item));await loadRoster(session.id);setNotice("Chamada encerrada. "+result.markedAbsent+" "+(result.markedAbsent===1?"falta foi registrada.":"faltas foram registradas."));}catch(cause){setError(cause instanceof Error?cause.message:"Não foi possível encerrar a chamada.");}finally{setSaving(false);} };
  const editCustomer = (customer: Customer) => {
    setEditingCustomer(customer);
    setEditCustomerForm({ fullName: customer.fullName, email: customer.email ?? "", phone: customer.phone ?? "", notes: customer.notes ?? "", status: customer.status });
    setError("");
  };
  const submitCustomerEdit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault(); if (!selected || !apiOptions || !editingCustomer || saving) return;
    if (!editCustomerForm.fullName.trim()) { setError("O nome do cliente é obrigatório."); return; }
    setSaving(true); setError("");
    try { const updated = await updateCustomer(selected.tenantSlug, editingCustomer.id, { fullName: editCustomerForm.fullName.trim(), email: editCustomerForm.email.trim() || null, phone: editCustomerForm.phone.trim() || null, notes: editCustomerForm.notes.trim() || null, status: editCustomerForm.status }, apiOptions); setCustomers(old => old.map(item => item.id === updated.id ? updated : item)); setEditingCustomer(null); setNotice("Cliente atualizado pela API."); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Não foi possível atualizar o cliente."); }
    finally { setSaving(false); }
  };
  const changeCustomerStatus = async (customer: Customer, status: Customer["status"]) => { if(!selected || !apiOptions || saving)return;setSaving(true);setError("");try{const updated=await updateCustomer(selected.tenantSlug,customer.id,{fullName:customer.fullName,email:customer.email,phone:customer.phone,notes:customer.notes,status},apiOptions);setCustomers(old=>old.map(item=>item.id===updated.id?updated:item));setNotice("Status do cliente atualizado.");}catch(cause){setError(cause instanceof Error?cause.message:"Não foi possível alterar o status do cliente.");}finally{setSaving(false);} };
  const changeService = async (service: Service) => { if(!selected || !apiOptions || saving)return;const active=!service.active;setSaving(true);setError("");try{const updated=await updateService(selected.tenantSlug,service.id,{name:service.name,description:service.description,durationMinutes:service.durationMinutes,price:service.price,currency:service.currency,active},apiOptions);setServices(old=>old.map(item=>item.id===updated.id?updated:item));setNotice(active?"Serviço reativado.":"Serviço desativado; hist?rico preservado.");}catch(cause){setError(cause instanceof Error?cause.message:"Não foi possível alterar o serviço.");}finally{setSaving(false);} };
  const editService = (service: Service) => {
    setEditingService(service);
    setEditServiceForm({ name: service.name, description: service.description ?? "", durationMinutes: String(service.durationMinutes), price: String(service.price), currency: service.currency, active: service.active });
    setError("");
  };
  const submitServiceEdit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault(); if (!selected || !apiOptions || !editingService || saving) return;
    const durationMinutes = Number(editServiceForm.durationMinutes), amount = Number(editServiceForm.price);
    if (!editServiceForm.name.trim() || !Number.isInteger(durationMinutes) || durationMinutes < 5 || durationMinutes > 1440 || !Number.isFinite(amount) || amount < 0 || !/^[A-Z]{3}$/.test(editServiceForm.currency)) { setError("Confira nome, duração de 5 a 1440 minutos, preço não negativo e moeda ISO de 3 letras."); return; }
    setSaving(true); setError("");
    try { const updated = await updateService(selected.tenantSlug, editingService.id, { name: editServiceForm.name.trim(), description: editServiceForm.description.trim() || null, durationMinutes, price: amount, currency: editServiceForm.currency, active: editServiceForm.active }, apiOptions); setServices(old => old.map(item => item.id === updated.id ? updated : item)); setEditingService(null); setNotice("Serviço atualizado pela API."); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Não foi possível editar o serviço."); }
    finally { setSaving(false); }
  };
  const changeBookingStatus = async (booking: Booking, status: Booking["status"]) => {
    if (!selected || !apiOptions || saving) return;
    setSaving(true); setError("");
    try { const updated = status === "CANCELLED" ? await cancelBooking(selected.tenantSlug, booking.id, apiOptions) : await updateBookingStatus(selected.tenantSlug, booking.id, { status }, apiOptions); setBookings(old => old.map(item => item.id === updated.id ? updated : item)); setNotice("Status do agendamento atualizado pela API."); }
    catch (cause) { setError(cause instanceof Error ? cause.message : "Não foi possível atualizar o agendamento."); }
    finally { setSaving(false); }
  };

  if (configError) return <SetupError
    message={t("A configuração do acesso precisa de ajustes. Consulte os detalhes técnicos ou peça ajuda.", "Access setup needs attention. Check the technical details or ask for help.")}
    onOpenLanding={onOpenLanding}
    onOpenDemo={isDevelopmentBuild ? onOpenDemo : undefined}
        allowDemo={isDevelopmentBuild}
  />;
  if (loading && !user) return <main className="auth-shell"><section className="auth-card"><span className="auth-mark"><ShieldCheck size={24}/></span><h1>Verificando sessão</h1><p>Validando a sessão OIDC e preparando o acesso seguro.</p></section></main>;
  if (!user) return <Suspense fallback={<KovianPageLoader />}><LandingPage
    canSubscribe
    notice={error}
    onSignIn={(planCode, planOptions) => {
      if (planCode) {
        try {
          window.sessionStorage.setItem("kovian:selected-plan", planCode);
          if (planOptions?.currency) window.sessionStorage.setItem("kovian:selected-currency", planOptions.currency);
          if (planOptions?.interval) window.sessionStorage.setItem("kovian:selected-interval", planOptions.interval);
        } catch { /* Plan selection can be repeated after sign-in. */ }
      }
      void signIn();
    }}
  /></Suspense>;

  return (
    <div className="studio-app-shell">
      {selected && (
        <StudioRkSidebar
          activeArea={activeArea as StudioNavArea}
          onSelectArea={(area) => setActiveArea(area)}
          userName={branding?.businessName || selected?.displayName || "Ruan Kruger"}
          userRole="Treinador"
          onSignOut={() => void signOut()}
          unreadMessagesCount={3}
          isMobileOpen={isMobileMenuOpen}
          onCloseMobile={() => setIsMobileMenuOpen(false)}
        />
      )}
      <div className="studio-main-viewport">
        {selected && (
          <StudioRkTopBar
            searchQuery={globalSearch}
            onSearchChange={setGlobalSearch}
            onToggleMobileMenu={() => setIsMobileMenuOpen((v) => !v)}
            notifications={dynamicNotifications}
            pendingActionsCount={dynamicNotifications.length}
            connectionStatus={connectionStatus}
            onSelectAction={(actionKey) => {
              if (actionKey === "avaliacao") {
                setActiveArea("assessments");
              } else if (
                actionKey === "presencial" ||
                actionKey === "online" ||
                actionKey === "funcional_adulto" ||
                actionKey === "funcional_kids" ||
                actionKey === "retorno"
              ) {
                setActiveArea("agenda");
              }
            }}
          />
        )}
        <main className="live-shell"><header className="live-header" style={{ display: "none" }}><div className="live-brand"><span className="auth-mark"><ShieldCheck size={21}/></span><div><strong>{branding?.businessName || selected?.displayName || "Kovian"}</strong><small>{t("Seu negócio organizado", "Your business, organized")}</small></div></div><div className="live-actions">{selected && ["OWNER", "ADMIN"].includes(selected.role) && <button type="button" className="secondary-button" aria-pressed={activeArea === "management"} onClick={() => setActiveArea("management")}><Settings size={15}/> {t("Configurações", "Settings")}</button>}<button type="button" className="secondary-button" onClick={() => void signOut()}><LogOut size={15}/> {t("Sair", "Sign out")}</button></div></header>
    <section className="live-content" data-active-area={activeArea}>{activeArea !== "overview" ? <div className="live-welcome"><div><p className="auth-eyebrow">{t("SEU ESPAÇO", "YOUR SPACE")}</p><h1>{activeArea === "customers" ? t("Alunos", "Students") : activeArea === "agenda" ? t("Agenda", "Schedule") : activeArea === "finance" ? t("Financeiro", "Finances") : activeArea === "trainer" ? "Treinador Ruan IA" : t("Configurações", "Settings")}</h1><p>{activeArea === "customers" ? "Cadastros e relacionamento com seus alunos." : activeArea === "agenda" ? "Organize horários, atendimentos e turmas." : activeArea === "finance" ? "Acompanhe pagamentos e movimentações do Studio." : activeArea === "trainer" ? "Organize treinos, avaliações e acompanhamento com o Treinador Ruan." : "Serviços, planos, equipe e integrações do seu negócio."}</p></div></div> : <div className="sr-only"><h1>{t("O que vamos organizar hoje?", "What would you like to organize today?")}</h1><p>Meu dia de trabalho</p></div>}
    {selected && <nav className="live-module-nav" aria-label={t("Navegação principal do KOVIAN", "KOVIAN main navigation")}>
      <button type="button" className={activeArea==="overview"?"active":""} aria-current={activeArea==="overview"?"page":undefined} onClick={()=>setActiveArea("overview")}><LayoutDashboard size={18}/>{t("Início", "Home")}</button>
      <button type="button" className={activeArea==="customers"?"active":""} aria-current={activeArea==="customers"?"page":undefined} onClick={()=>setActiveArea("customers")}><Users size={18}/>{t("Alunos", "Students")}</button>
      <button type="button" className={activeArea==="agenda"?"active":""} aria-current={activeArea==="agenda"?"page":undefined} onClick={()=>setActiveArea("agenda")}><CalendarDays size={18}/>{t("Agenda", "Schedule")}</button>
      <button type="button" className={activeArea==="finance"?"active":""} aria-current={activeArea==="finance"?"page":undefined} onClick={()=>setActiveArea("finance")}><Wallet size={18}/>{t("Dinheiro", "Money")}</button>
    </nav>}
    {selected && apiOptions && activeArea === "overview" && (
      <MyDayPanel
        tenantSlug={selected.tenantSlug}
        apiOptions={apiOptions}
        timeZone={tenantTimezone}
        onNavigateToTrainer={() => setActiveArea("trainer")}
        onNavigateToAgenda={() => setActiveArea("agenda")}
        onNavigateToFinance={() => setActiveArea("finance")}
      />
    )}
    {selected && apiOptions && activeArea === "trainer" && <TrainerModulePanel tenantSlug={selected.tenantSlug} apiOptions={apiOptions} />}
    {selected && activeArea === "assessments" && (
      <div data-module="assessments" style={{ width: "100%" }}>
        <PhysicalAssessmentsPanel customers={customers} tenantSlug={selected.tenantSlug} apiOptions={apiOptions} />
      </div>
    )}
    {selected && apiOptions && activeArea === "nutrition" && (
      <div data-module="nutrition" style={{ width: "100%" }}>
        <NutritionModulePanel tenantSlug={selected.tenantSlug} apiOptions={apiOptions} />
      </div>
    )}
    {selected && activeArea === "reports" && (
      <div data-module="reports" style={{ width: "100%" }}>
        <ReportsModulePanel
          customers={customers}
          bookings={bookings}
          services={services}
          tenantSlug={selected.tenantSlug}
          apiOptions={apiOptions ?? undefined}
        />
      </div>
    )}
    {selected && activeArea === "messages" && (
      <div data-module="messages" style={{ width: "100%" }}>
        <MessagesModulePanel customers={customers} tenantSlug={selected.tenantSlug} apiOptions={apiOptions} />
      </div>
    )}
    {selected && apiOptions && activeArea === "management" && ["OWNER", "ADMIN"].includes(selected.role) && (
      <>
        <AutoUpdateSettingsPanel tenantSlug={selected.tenantSlug} apiOptions={apiOptions} />
        <details className="live-panel live-advanced-settings live-settings-integrations" data-module="management">
        <summary>Integrações e conexões avançadas</summary>
        <p className="live-help-note">Área técnica para conectar serviços externos. Não é necessária para cadastrar alunos, organizar a agenda ou controlar o financeiro.</p>
        <McpConnectionManagerPanel tenantSlug={selected.tenantSlug} apiOptions={apiOptions} />
      </details>
      </>
    )}
    {error && <p className="auth-error" role="alert"><AlertTriangle size={16}/>{error}</p>}{notice && <p className="auth-notice" role="status">{notice}</p>}
    {!selected && <details className="live-workspace-switcher">
      <summary>{t("Configurar meu negócio", "Set up my business")} <small>{t("Escolher negócio", "Choose business")}</small></summary>
    <section className="live-panel"><label className="live-label" htmlFor="workspace-choice">{t("Meu negócio", "My business")}</label><div className="workspace-select-row"><Building2 size={18}/><select id="workspace-choice" value={selectedSlug} onChange={event => setSelectedSlug(event.target.value)} disabled={!workspaces.length || loading}>{workspaces.map(item => <option key={item.membershipId} value={item.tenantSlug}>{item.displayName} · {item.role}</option>)}</select></div>{!loading && workspaces.length === 0 && <p>{t("Ainda não encontramos seu negócio. Se você recebeu um convite da equipe, aceite abaixo.", "We could not find your business yet. If you received a team invitation, accept it below.")}</p>}{!loading && <form className="live-inline-form" onSubmit={submitInvitationRedemption}><h3>{t("Entrar em outro negócio por convite", "Join another business by invitation")}</h3><label>{t("Código do convite", "Invitation code")}<input required minLength={32} maxLength={128} autoComplete="off" value={invitationTokenToRedeem} onChange={event=>setInvitationTokenToRedeem(event.target.value)} placeholder={t("Cole o código recebido", "Paste the invitation code")}/></label><button className="primary-button" disabled={saving||!invitationTokenToRedeem.trim()}>{t("Aceitar convite", "Accept invitation")}</button><p className="live-help-note">{t("Entre com o e-mail verificado que recebeu o convite. O token é usado apenas nesta solicitação; a associação só é ativada após a validação pelo servidor.", "Sign in with the verified email that received the invitation. The token is used only for this request; membership is activated only after server validation.")}</p></form>}{!loading && workspaces.length > 0 && <button type="button" className="secondary-button" onClick={() => setShowCreateWorkspace(value => !value)}>{showCreateWorkspace ? t("Cancelar", "Cancel") : t("Criar outro negócio", "Create another business")}</button>}{!loading && (showCreateWorkspace || workspaces.length === 0) && <form className="live-inline-form live-workspace-create" onSubmit={submitWorkspaceCreation}><h3>{t("Vamos configurar seu negócio", "Let’s set up your business")}</h3><p className="live-help-note">{t("Cria o espaço do negócio e sua associação de proprietário. Use o e-mail verificado da conta conectada; não é necessário informar senha ou dados de cartão aqui.", "Creates the business workspace and owner membership. Use the verified email of the connected account; you do not need to enter a password or card details here.")}</p><label>{t("Nome do negócio", "Business name")}<input required minLength={2} maxLength={180} value={workspaceForm.businessName} onChange={event => setWorkspaceForm(old => ({...old,businessName:event.target.value}))} placeholder={t("Ex.: Studio Movimento", "e.g. Movement Studio")}/></label><label>{t("Segmento", "Business type")}<select required value={workspaceForm.businessType} onChange={event => setWorkspaceForm(old => ({...old,businessType:event.target.value as CreateWorkspaceRequest["businessType"]}))}><option value="GENERAL">{t("Serviços em geral", "General services")}</option><option value="FITNESS">{t("Fitness e atividade física", "Fitness and physical activity")}</option><option value="BEAUTY">{t("Beleza e estética", "Beauty and aesthetics")}</option><option value="HEALTH">{t("Saúde", "Healthcare")}</option><option value="EDUCATION">{t("Educação", "Education")}</option><option value="CONSULTING">{t("Consultoria", "Consulting")}</option><option value="OTHER">{t("Outro", "Other")}</option></select></label><label>{t("Fuso horário", "Time zone")}<select required value={workspaceForm.timezone} onChange={event => setWorkspaceForm(old => ({...old,timezone:event.target.value}))}><option value="America/Sao_Paulo">Brasília (America/Sao_Paulo)</option><option value="America/Manaus">Manaus (America/Manaus)</option><option value="America/Belem">Belém (America/Belem)</option><option value="America/Fortaleza">Fortaleza (America/Fortaleza)</option><option value="America/Rio_Branco">Rio Branco (America/Rio_Branco)</option><option value="Europe/Lisbon">Lisboa (Europe/Lisbon)</option><option value="UTC">UTC</option></select></label><label>{t("Telefone comercial", "Business phone")}<input type="tel" maxLength={40} value={workspaceForm.phone} onChange={event => setWorkspaceForm(old => ({...old,phone:event.target.value}))} placeholder={t("Opcional", "Optional")}/></label><label>{t("Site do negócio", "Business website")}<input type="url" maxLength={500} value={workspaceForm.website} onChange={event => setWorkspaceForm(old => ({...old,website:event.target.value}))} placeholder="https://yourwebsite.com"/></label><button className="primary-button" disabled={saving||!workspaceForm.businessName.trim()}>{saving ? t("Criando seu negócio…", "Creating your business…") : t("Criar meu negócio", "Create my business")}</button></form>}</section>
    </details>}
    {selected && activeArea === "overview" && onboarding.dismissed && <div className="live-onboarding-restore"><button type="button" className="secondary-button" onClick={() => setOnboarding(old => ({ ...old, dismissed: false }))}>{t("Mostrar primeiros passos", "Show getting started")} </button></div>}
    {selected && <>
      {activeArea === "overview" && !onboarding.dismissed && <section className="live-panel live-onboarding" aria-labelledby="onboarding-title">
        <div className="live-panel-title"><div><p className="auth-eyebrow">{t("PRIMEIROS PASSOS", "GETTING STARTED")}</p><h2 id="onboarding-title">{t("Vamos organizar seu negócio", "Let’s organize your business")}</h2><p className="live-help-note">{t("Conclua as etapas no seu ritmo. Seu progresso fica salvo na sua conta.", "Complete the steps at your own pace. Your progress is saved to your account.")}</p></div><span>{onboardingCompleteCount}/{onboardingTasks.length}</span></div>
        <div className="live-onboarding-progress" role="progressbar" aria-label={t("Progresso da configuração", "Setup progress")} aria-valuemin={0} aria-valuemax={onboardingTasks.length} aria-valuenow={onboardingCompleteCount}><span style={{ width: (onboardingCompleteCount / onboardingTasks.length * 100) + "%" }}/></div>
        <div className="live-onboarding-grid">{onboardingTasks.map((task, index) => <button type="button" key={task.id} className={task.done ? "live-onboarding-task is-done" : "live-onboarding-task"} onClick={() => setActiveArea(task.area)}><span className="live-onboarding-check">{task.done ? <ShieldCheck size={16}/> : String(index + 1).padStart(2, "0")}</span><span><strong>{task.title}</strong><small>{task.done ? t("Concluído", "Completed") : task.description}</small></span><ChevronRight size={16}/></button>)}</div>
        <div className="live-onboarding-actions"><button type="button" className="primary-button" onClick={() => { setOnboarding(old => ({ ...old, guideOpen: true })); setActiveArea(guideSteps[onboarding.guideStep]?.area ?? "management"); }}>{onboarding.guideOpen ? t("Continuar tutorial", "Continue tutorial") : t("Iniciar tutorial guiado", "Start guided tour")} <ChevronRight size={15}/></button><button type="button" className="secondary-button" onClick={() => setOnboarding(old => ({ ...old, dismissed: true, guideOpen: false }))}>{t("Dispensar checklist", "Dismiss checklist")}</button></div>
        {onboardingCompleteCount === onboardingTasks.length && <p className="live-onboarding-success" role="status"><ShieldCheck size={16}/> {t("Configuração inicial concluída. Você já pode explorar os módulos do Kovian.", "Initial setup is complete. You can now explore Kovian modules.")}</p>}
      </section>}
      {activeArea === "overview" && onboarding.guideOpen && onboarding.tenantSlug === selected.tenantSlug && <section className="live-panel live-guide-panel" aria-labelledby="live-guide-title">
        <div className="live-panel-title"><div><p className="auth-eyebrow">{t("TUTORIAL INTERATIVO", "INTERACTIVE TOUR")} · {t("ETAPA", "STEP")} {onboarding.guideStep + 1} {t("DE", "OF")} {guideSteps.length}</p><h2 id="live-guide-title">{guideSteps[onboarding.guideStep]?.title}</h2></div><button type="button" className="secondary-button" onClick={() => setOnboarding(old => ({ ...old, guideOpen: false }))}>{t("Pausar", "Pause")}</button></div>
        <p>{guideSteps[onboarding.guideStep]?.description}</p>
        <div className="live-guide-actions"><button type="button" className="secondary-button" disabled={onboarding.guideStep === 0} onClick={() => { const next = Math.max(0, onboarding.guideStep - 1); setOnboarding(old => ({ ...old, guideStep: next })); setActiveArea(guideSteps[next].area); }}>{t("Voltar", "Back")}</button><button type="button" className="primary-button" onClick={() => { if (onboarding.guideStep >= guideSteps.length - 1) { setOnboarding(old => ({ ...old, guideOpen: false, dismissed: true })); setNotice(t("Tutorial concluído. Você pode retomar os primeiros passos pela seção de configuração.", "Tutorial complete. You can resume the getting-started steps in the setup section.")); } else { const next = onboarding.guideStep + 1; setOnboarding(old => ({ ...old, guideStep: next })); setActiveArea(guideSteps[next].area); } }}>{onboarding.guideStep >= guideSteps.length - 1 ? t("Concluir tutorial", "Finish tutorial") : t("Próxima etapa", "Next step")} <ChevronRight size={15}/></button></div>
      </section>}
      <div className="live-metrics">
        <article><span><Users size={18}/></span><small>{t("Clientes carregados", "Customers loaded")}</small><strong>{customers.length}</strong><p>{t("Até 20 registros da API", "Up to 20 API records")}</p></article>
        <article><span><Activity size={18}/></span><small>{t("Serviços carregados", "Services loaded")}</small><strong>{services.length}</strong><p>{t("Serviços cadastrados", "Registered services")}</p></article>
        <article><span><CalendarDays size={18}/></span><small>{t("Agendamentos", "Appointments")}</small><strong>{bookings.length}</strong><p>{t("Registros retornados pela API", "Records returned by the API")}</p></article>
      </div>
      <div className="live-data-grid">
        <section className="live-panel live-panel-wide" data-module="overview"><div className="live-panel-title"><h2>{t("Pesquisar dados", "Search data")}</h2><span>{t("Busca rápida", "Quick search")}</span></div><form className="live-search-form" onSubmit={event=>{event.preventDefault();setSearchQuery(searchInput.trim());}}><input aria-label={t("Pesquisar clientes, serviços e agenda", "Search customers, services, and schedule")} value={searchInput} onChange={event=>setSearchInput(event.target.value)} placeholder={t("Nome, e-mail, telefone ou serviço", "Name, email, phone, or service")}/><button className="primary-button" type="submit" disabled={dataLoading}>{t("Pesquisar", "Search")}</button><button className="secondary-button" type="button" disabled={dataLoading&&!searchQuery} onClick={()=>{setSearchInput("");setSearchQuery("");}}>{t("Limpar", "Clear")}</button></form><p className="live-help-note">{t("A busca procura alunos, serviços e horários, mostrando apenas os dados do seu negócio.", "Search finds students, services, and schedules, showing only your business data.")}</p></section>
        <section className="live-panel live-panel-wide" data-module="agenda">
          <div className="live-panel-title"><h2>{t("Disponibilidade da agenda", "Schedule availability")}</h2><span>{availabilityConfigured ? t("Configurada", "Configured") : t("Ainda não configurada", "Not configured yet")}</span></div>
          <p className="live-help-note">{t("Configure o fuso IANA da empresa, horários por dia, intervalo entre inícios e buffer entre reservas. O fuso será usado para interpretar o expediente local e calcular horários disponíveis.", "Configure the company IANA time zone, daily business hours, start intervals, and booking buffers. The time zone is used to interpret local hours and calculate available slots.")}</p>
          {["OWNER","ADMIN","MANAGER"].includes(selected?.role ?? "") && <details className="live-advanced-settings"><summary>{t("Configurar expediente e exceções", "Configure business hours and exceptions")}</summary><>
            <div className="live-inline-form"><div className="live-panel-title"><h3>{t("Fuso horário da empresa", "Company time zone")}</h3></div><label>{t("Fuso IANA", "IANA time zone")}<select value={tenantTimezone} onChange={event=>setTenantTimezoneState(event.target.value)}>{[["UTC","UTC"],["America/Sao_Paulo","Brasília (São Paulo)"],["America/Manaus","Manaus"],["America/Rio_Branco","Rio Branco"],["America/Fortaleza","Fortaleza"],["Europe/Lisbon","Lisboa"],["Europe/London","Londres"],["America/New_York","Nova York"],["America/Los_Angeles","Los Angeles"]].map(([value,label])=><option key={value} value={value}>{label}</option>)}</select></label><button className="secondary-button" type="button" disabled={saving} onClick={saveTenantTimezone}>{t("Salvar fuso horário", "Save time zone")}</button></div>
            <div className="live-data-grid">{Array.from({length:7},(_,index)=>index+1).map(weekday=>{
              const current=businessHours.find(item=>item.weekday===weekday) ?? {weekday,isOpen:false,opensAt:null,closesAt:null,slotIntervalMinutes:30,bufferMinutes:0};
              const labels=language==="en"?["Monday","Tuesday","Wednesday","Thursday","Friday","Saturday","Sunday"]:["Segunda-feira","Terça-feira","Quarta-feira","Quinta-feira","Sexta-feira","Sábado","Domingo"];
              return <section className="live-panel" key={weekday}><div className="live-panel-title"><h3>{labels[weekday-1]}</h3><label><input type="checkbox" checked={current.isOpen} onChange={event=>setBusinessHours(old=>[...old.filter(item=>item.weekday!==weekday),{...current,isOpen:event.target.checked,opensAt:event.target.checked?(current.opensAt ?? "09:00"):null,closesAt:event.target.checked?(current.closesAt ?? "17:00"):null}].sort((a,b)=>a.weekday-b.weekday))}/> {t("Aberto", "Open")}</label></div>
                {current.isOpen && <><div className="live-form-pair"><label>{t("Abre", "Opens")}<input type="time" value={current.opensAt ?? "09:00"} onChange={event=>setBusinessHours(old=>[...old.filter(item=>item.weekday!==weekday),{...current,opensAt:event.target.value}].sort((a,b)=>a.weekday-b.weekday))}/></label><label>{t("Fecha", "Closes")}<input type="time" value={current.closesAt ?? "17:00"} onChange={event=>setBusinessHours(old=>[...old.filter(item=>item.weekday!==weekday),{...current,closesAt:event.target.value}].sort((a,b)=>a.weekday-b.weekday))}/></label></div><div className="live-form-pair"><label>{t("Intervalo (min)", "Interval (min)")}<input type="number" min={5} max={480} step={5} value={current.slotIntervalMinutes} onChange={event=>setBusinessHours(old=>[...old.filter(item=>item.weekday!==weekday),{...current,slotIntervalMinutes:Number(event.target.value)}].sort((a,b)=>a.weekday-b.weekday))}/></label><label>{t("Buffer (min)", "Buffer (min)")}<input type="number" min={0} max={240} step={5} value={current.bufferMinutes} onChange={event=>setBusinessHours(old=>[...old.filter(item=>item.weekday!==weekday),{...current,bufferMinutes:Number(event.target.value)}].sort((a,b)=>a.weekday-b.weekday))}/></label></div></>}
              </section>;
            })}</div>
            <button className="primary-button" type="button" disabled={saving||dataLoading} onClick={saveBusinessHours}>{t("Salvar horários semanais", "Save weekly hours")}</button>
            <form className="live-inline-form" onSubmit={saveCalendarException}><div className="live-panel-title"><h3>{t("Exceção de data", "Date exception")}</h3></div><div className="live-form-pair"><label>{t("Data", "Date")}<input type="date" required value={exceptionForm.date} onChange={event=>setExceptionForm(old=>({...old,date:event.target.value}))}/></label><label><input type="checkbox" checked={exceptionForm.isClosed} onChange={event=>setExceptionForm(old=>({...old,isClosed:event.target.checked}))}/> {t("Fechado o dia todo", "Closed all day")}</label></div>{!exceptionForm.isClosed&&<div className="live-form-pair"><label>{t("Abre", "Opens")}<input type="time" required value={exceptionForm.opensAt} onChange={event=>setExceptionForm(old=>({...old,opensAt:event.target.value}))}/></label><label>{t("Fecha", "Closes")}<input type="time" required value={exceptionForm.closesAt} onChange={event=>setExceptionForm(old=>({...old,closesAt:event.target.value}))}/></label></div>}<label>{t("Motivo", "Reason")}<input maxLength={240} value={exceptionForm.reason} onChange={event=>setExceptionForm(old=>({...old,reason:event.target.value}))} placeholder={t("Feriado, evento, horário especial", "Holiday, event, special hours")}/></label><button className="secondary-button" disabled={saving}>{t("Salvar exceção", "Save exception")}</button></form>
            <section className="live-panel"><div className="live-panel-title"><h3>{t("Exceções cadastradas", "Saved exceptions")}</h3><span>{calendarExceptions.length}</span></div>{calendarExceptions.length?<ul className="live-list">{calendarExceptions.map(item=><li key={item.id}><div><strong>{item.date} · {item.isClosed?t("Fechado", "Closed"):((item.opensAt ?? "")+"–"+(item.closesAt ?? ""))}</strong><small>{item.reason||t("Sem motivo informado", "No reason provided")}</small></div></li>)}</ul>:<p>{t("Nenhuma exceção cadastrada.", "No exceptions saved.")}</p>}</section>
          </></details>}
          <form className="live-inline-form" onSubmit={searchAvailableSlots}><div className="live-panel-title"><h3>{t("Pesquisar horários disponíveis", "Search available time slots")}</h3><span>{availableSlots.length} resultados</span></div><div className="live-form-pair"><label>{t("Data", "Date")}<input type="date" required value={slotSearch.date} onChange={event=>{setSelectedSlotResourceId(null);setSlotSearch(old=>({...old,date:event.target.value}));}}/></label><label>{t("Serviço", "Service")}<select required value={slotSearch.serviceId} onChange={event=>{setSelectedSlotResourceId(null);setSlotSearch(old=>({...old,serviceId:event.target.value}));}}><option value="">{t("Selecione", "Select")}</option>{services.filter(item=>item.active).map(item=><option key={item.id} value={item.id}>{item.name} · {item.durationMinutes} min</option>)}</select></label></div><label>{t("Profissional específico (opcional)", "Specific professional (optional)")}<select value={slotSearch.resourceId} onChange={event=>{setSelectedSlotResourceId(null);setSlotSearch(old=>({...old,resourceId:event.target.value}));}}><option value="">{t("Qualquer profissional disponível", "Any available professional")}</option>{schedulableResources.filter(item=>item.active&&item.type==="PROFESSIONAL").map(item=><option key={item.id} value={item.id}>{item.name}</option>)}</select></label><button className="secondary-button" disabled={saving||dataLoading||availabilityLoading}>{availabilityLoading?t("Consultando...", "Checking..."):t("Pesquisar horários", "Search times")}</button></form>
          {slotsUnavailable&&<p>{t("Não foi possível consultar os horários. Verifique se a migração V7 e a API estão atualizadas.", "Could not load available times. Check that migration V7 and the API are up to date.")}</p>}
          {availableSlots.length>0&&<ul className="live-list">{availableSlots.map(slot=><li key={slot.startsAt}><div><strong>{new Date(slot.startsAt).toLocaleString(locale,{timeZone:tenantTimezone,dateStyle:"short",timeStyle:"short"})} {tenantTimezone}</strong><small>{t("Até", "Until")} {new Date(slot.endsAt).toLocaleTimeString(locale,{timeZone:tenantTimezone,hour:"2-digit",minute:"2-digit"})} {tenantTimezone}</small><button type="button" className="secondary-button" onClick={()=>chooseAvailableSlot(slot)}>{t("Usar este horário", "Use this time")}</button></div></li>)}</ul>}
        </section>
        <details className="live-panel live-panel-wide live-collapsible-panel" data-module="agenda"><summary><span>Recursos associados aos agendamentos</span><small>{bookings.filter(item=>["PENDING","CONFIRMED"].includes(item.status)).length} ativos</small></summary>
          {bookings.filter(item=>["PENDING","CONFIRMED"].includes(item.status)).map(booking=><article className="live-record" key={booking.id}>
            <div><strong>{booking.customerName} · {booking.serviceName}</strong><small>{new Date(booking.startsAt).toLocaleString(locale,{dateStyle:"short",timeStyle:"short"})}</small></div>
            <button type="button" className="secondary-button" disabled={saving} onClick={()=>void loadBookingResources(booking.id)}>Carregar recursos</button>
            <label>Recursos<select multiple value={assignmentSelections[booking.id]??[]} onChange={event=>setAssignmentSelections(old=>({...old,[booking.id]:Array.from(event.target.selectedOptions,option=>option.value)}))}>{schedulableResources.filter(resource=>resource.active).map(resource=><option key={resource.id} value={resource.id}>{resource.name} · {resource.type}</option>)}</select></label>
            {(bookingResourceAssignments[booking.id]??[]).map(resource=><small key={resource.id}>{resource.name} · {resource.type}</small>)}
            <div className="live-row-actions"><button type="button" className="primary-button" disabled={saving||!(assignmentSelections[booking.id]??[]).length} onClick={()=>void assignResourcesToBooking(booking)}>Salvar recursos</button>{(bookingResourceAssignments[booking.id]??[]).length>0&&<button type="button" className="secondary-button" disabled={saving} onClick={()=>void clearResourcesFromBooking(booking)}>Remover recursos</button>}</div>
          </article>)}
        </details>
        <section className="live-panel" data-module="customers">
          <div className="live-panel-title"><h2>Retenção de clientes</h2><span>{retentionInsights ? retentionInsights.atRisk : "—"} em atenção</span></div>
          {retentionUnavailable ? <p>Insights de retenção indisponíveis no momento. Nenhuma campanha foi enviada.</p> : retentionInsights ? <>
            <div className="live-metrics">
              <article><small>Clientes ativos</small><strong>{retentionInsights.activeCustomers}</strong></article>
              <article><small>Retornaram recentemente</small><strong>{retentionInsights.recentlyReturned}</strong></article>
              <article><small>Sem retorno recente</small><strong>{retentionInsights.atRisk}</strong></article>
              <article><small>Sem visita concluída registrada</small><strong>{retentionInsights.neverCompleted}</strong></article>
            </div>
            <p className="live-help-note">{retentionInsights.methodology} Janela de análise: {retentionInsights.lookbackDays} dias. Estes sinais não enviam mensagens automaticamente.</p>
            {retentionInsights.candidates.length>0&&<ul className="live-list">{retentionInsights.candidates.slice(0,8).map(candidate=><li key={candidate.customerId}><div><strong>{candidate.customerName}</strong><small>{candidate.completedVisits} visita(s) concluída(s) · {candidate.inactiveDays} dias sem retorno · {candidate.noShowsInLookback} falta(s)</small></div><span>{candidate.signal==="NO_COMPLETED_VISIT_RECORDED"?"Sem visita concluída":"Sem retorno recente"}</span></li>)}</ul>}
          </> : <p>Carregando indicadores reais de retenção do workspace.</p>}
        </section>
        {selected && apiOptions && <MakeupCreditsPanel tenantSlug={selected.tenantSlug} role={selected.role} customers={customers} apiOptions={apiOptions} />}
        <details className="live-panel live-collapsible-panel" data-module="agenda"><summary><span>Profissionais e recursos</span><small>{schedulableResources.length} cadastrados</small></summary>
          {resourcesUnavailable&&<p>Não foi possível carregar recursos. Verifique a migração de recursos e a API.</p>}
          <form className="live-inline-form" onSubmit={submitSchedulableResource}>
            <label>Nome do recurso<input required maxLength={160} value={resourceForm.name} onChange={event=>setResourceForm(old=>({...old,name:event.target.value}))} placeholder="Ex.: Sala 2 ou Profissional"/></label>
            <div className="live-form-pair"><label>Tipo<select value={resourceForm.type} onChange={event=>setResourceForm(old=>({...old,type:event.target.value as SchedulableResourceType}))}>{[["PROFESSIONAL","Profissional"],["ROOM","Sala"],["CHAIR","Cadeira"],["EQUIPMENT","Equipamento"],["OTHER","Outro"]].map(([value,label])=><option key={value} value={value}>{label}</option>)}</select></label><label>Unidade (opcional)<input maxLength={100} value={resourceForm.unitName} onChange={event=>setResourceForm(old=>({...old,unitName:event.target.value}))} placeholder="Ex.: Unidade Centro"/></label></div>
            <button className="primary-button" disabled={saving||dataLoading}>Cadastrar recurso</button>
          </form>
          {schedulableResources.length>0&&<ul className="live-list">{schedulableResources.map(resource=><li key={resource.id}><div><strong>{resource.name}</strong><small>{resource.type}{resource.unitName?" · "+resource.unitName:""}</small></div><span>{resource.active?"Ativo":"Inativo"}</span></li>)}</ul>}
        </details>
        <section className="live-panel live-panel-wide" data-module="agenda">
          <div className="live-panel-title"><h2>Novo agendamento</h2><span>Agenda</span></div>
          <form className="live-inline-form" onSubmit={submitBooking}>
            <div className="live-form-pair">
              <label>{t("Cliente", "Customer")}<select required value={bookingForm.customerId} onChange={event=>setBookingForm(old=>({...old,customerId:event.target.value}))}><option value="">{t("Selecione", "Select")}</option>{customers.filter(item=>item.status==="ACTIVE"||item.status==="LEAD").map(item=><option key={item.id} value={item.id}>{item.fullName}</option>)}</select></label>
              <label>{t("Serviço", "Service")}<select required value={bookingForm.serviceId} onChange={event=>{setSelectedSlotResourceId(null);setBookingForm(old=>({...old,serviceId:event.target.value}));}}><option value="">{t("Selecione", "Select")}</option>{services.filter(item=>item.active).map(item=><option key={item.id} value={item.id}>{item.name} · {item.durationMinutes} min</option>)}</select></label>
            </div>
            <div className="live-form-pair"><label>{t("Data e hora", "Date and time")}<input required type="datetime-local" value={bookingForm.startsAt} onChange={event=>{setSelectedSlotResourceId(null);setBookingForm(old=>({...old,startsAt:event.target.value}));}}/></label><label>{t("Observações", "Notes")}<input maxLength={1000} value={bookingForm.notes} onChange={event=>setBookingForm(old=>({...old,notes:event.target.value}))} placeholder={t("Opcional", "Optional")}/></label></div>
            <label>{t("Profissional e recursos (selecione ao menos um profissional)", "Staff and resources (select at least one staff member)")}<select multiple value={bookingForm.resourceIds} onChange={event=>setBookingForm(old=>({...old,resourceIds:Array.from(event.target.selectedOptions,option=>option.value)}))}>{schedulableResources.filter(resource=>resource.active).map(resource=><option key={resource.id} value={resource.id}>{resource.name} · {resource.type}</option>)}</select></label>
            <p className="live-help-note">{t("O término é calculado pela duração do serviço. O sistema evita conflitos de horário e mantém sua agenda organizada.", "The end time is calculated from the service duration. The API validates conflicts, permissions, and idempotency.")}</p>
            <button className="primary-button" disabled={saving||dataLoading||!customers.length||!services.some(item=>item.active)}><CalendarDays size={14}/> {t("Criar agendamento", "Create booking")}</button>
          </form>
        </section>
        <section className="live-panel" data-module="customers">
          <div className="live-panel-title"><h2>Clientes</h2><div className="live-title-actions"><span>{customers.length}</span></div></div>
          <form className="live-inline-form" onSubmit={submitCustomer}>
            <label>{t("Nome", "Name")}<input required maxLength={180} value={customerForm.fullName} onChange={event => setCustomerForm(old => ({...old,fullName:event.target.value}))} placeholder={t("Nome completo", "Full name")}/></label>
            <div className="live-form-pair"><label>{t("E-mail", "Email")}<input type="email" maxLength={254} value={customerForm.email} onChange={event => setCustomerForm(old => ({...old,email:event.target.value}))} placeholder="cliente@empresa.com"/></label><label>{t("Telefone", "Phone")}<input maxLength={40} value={customerForm.phone} onChange={event => setCustomerForm(old => ({...old,phone:event.target.value}))} placeholder="Telefone"/></label></div>
            <button className="primary-button" disabled={saving || dataLoading}><Users size={14}/> {t("Adicionar cliente", "Add customer")}</button>
          </form>

          {dataLoading ? <p>{t("Carregando dados reais…", "Loading live data…")}</p> : customers.length ? <ul className="live-list">{customers.map(item => <li key={item.id}>
            <div className="live-record-main"><strong>{item.fullName}</strong><small>{item.email || item.phone || t("Sem contato informado", "No contact information")}</small><div className="live-row-actions"><button type="button" disabled={saving} onClick={()=>void editCustomer(item)}>{t("Editar", "Edit")}</button>{item.status!=="ARCHIVED"&&<button type="button" disabled={saving} onClick={()=>void changeCustomerStatus(item,item.status==="INACTIVE"?"ACTIVE":"INACTIVE")}>{item.status==="INACTIVE"?t("Ativar", "Activate"):t("Inativar", "Deactivate")}</button>}{item.status!=="ARCHIVED"&&<button type="button" disabled={saving} onClick={()=>void changeCustomerStatus(item,"ARCHIVED")}>{t("Arquivar", "Archive")}</button>}</div></div>
            <span>{localizedLiveValue(item.status)}</span>
          </li>)}</ul> : <p>{t("Nenhum cliente retornado ou módulo indisponível.", "No customers returned or the module is unavailable.")}</p>}
        </section>
        <section className="live-panel" data-module="services">
          <div className="live-panel-title"><h2>{t("Serviços", "Services")}</h2><div className="live-title-actions"><span>{services.length}</span></div></div>
          <form className="live-inline-form" onSubmit={submitService}><label>{t("Nome do serviço", "Service name")}<input required maxLength={180} value={serviceForm.name} onChange={event => setServiceForm(old => ({...old,name:event.target.value}))} placeholder="Ex.: Atendimento individual"/></label><div className="live-form-pair"><label>{t("Duração (min)", "Duration (min)")}<input required type="number" min="5" max="1440" step="5" value={serviceForm.durationMinutes} onChange={event => setServiceForm(old => ({...old,durationMinutes:event.target.value}))}/></label><label>{t("Preço", "Price")}<input required type="number" min="0" step="0.01" value={serviceForm.price} onChange={event => setServiceForm(old => ({...old,price:event.target.value}))}/></label></div><button className="primary-button" disabled={saving || dataLoading}><Activity size={14}/> {t("Adicionar serviço", "Add service")}</button></form>
          {dataLoading ? <p>{t("Carregando dados reais…", "Loading live data…")}</p> : services.length ? <ul className="live-list">{services.map(item => <li key={item.id}><div className="live-record-main"><strong>{item.name}</strong><small>{item.durationMinutes} min · {item.currency} {Number(item.price).toLocaleString(locale, {minimumFractionDigits:2})}</small><div className="live-row-actions"><button type="button" disabled={saving} onClick={()=>void editService(item)}>{t("Editar", "Edit")}</button><button type="button" disabled={saving} onClick={()=>void changeService(item)}>{item.active?t("Desativar", "Deactivate"):t("Reativar", "Reactivate")}</button></div></div><span>{item.active ? t("Ativo", "Active") : t("Inativo", "Inactive")}</span></li>)}</ul> : <p>{t("Nenhum serviço retornado ou módulo indisponível.", "No services returned or the module is unavailable.")}</p>}
        </section>
        <section className="live-panel live-panel-wide" data-module="agenda"><div className="live-panel-title"><h2>{t("Agenda recente", "Recent schedule")}</h2><div className="live-title-actions"><span>{bookings.length}</span></div></div>{dataLoading ? <p>{t("Carregando dados reais…", "Loading live data…")}</p> : bookings.length ? <ul className="live-list">{bookings.map(item => <li key={item.id}><div className="live-record-main"><strong>{item.customerName} · {item.serviceName}</strong><small>{new Date(item.startsAt).toLocaleString(locale, {dateStyle:"short",timeStyle:"short"})}</small><div className="live-row-actions">{item.status === "PENDING" && <button type="button" disabled={saving} onClick={() => void changeBookingStatus(item,"CONFIRMED")}>{t("Confirmar", "Confirm")}</button>}{item.status === "CONFIRMED" && <><button type="button" disabled={saving} onClick={() => void changeBookingStatus(item,"COMPLETED")}>{t("Concluir", "Complete")}</button><button type="button" disabled={saving} onClick={() => void changeBookingStatus(item,"NO_SHOW")}>{t("Não compareceu", "No-show")}</button></>}{["PENDING","CONFIRMED"].includes(item.status) && <button type="button" disabled={saving} onClick={() => void changeBookingStatus(item,"CANCELLED")}>{t("Cancelar", "Cancel")}</button>}</div></div><span>{localizedLiveValue(item.status)}</span></li>)}</ul> : <p>{t("Nenhum agendamento retornado ou módulo indisponível.", "No bookings returned or the module is unavailable.")}</p>}</section>
      </div>
    </>}
    <div className="live-data-grid"><section className="live-panel" data-module="agenda"><div className="live-panel-title"><h2>{t("Turmas e sessões", "Classes and sessions")}</h2><span>{sessions.length}</span></div><form className="live-inline-form" onSubmit={submitSession}><label>{t("Serviço", "Service")}<select required value={sessionForm.serviceId} onChange={event=>setSessionForm(old=>({...old,serviceId:event.target.value}))}><option value="">{t("Selecione", "Select")}</option>{services.filter(item=>item.active).map(item=><option key={item.id} value={item.id}>{item.name}</option>)}</select></label><label>{t("Título", "Title")}<input required maxLength={180} value={sessionForm.title} onChange={event=>setSessionForm(old=>({...old,title:event.target.value}))}/></label><div className="live-form-pair"><label>{t("Início", "Start date")}<input required type="datetime-local" value={sessionForm.startsAt} onChange={event=>setSessionForm(old=>({...old,startsAt:event.target.value}))}/></label><label>{t("Término", "End time")}<input required type="datetime-local" value={sessionForm.endsAt} onChange={event=>setSessionForm(old=>({...old,endsAt:event.target.value}))}/></label></div><label>{t("Capacidade", "Capacity")}<input required type="number" min="1" max="500" value={sessionForm.capacity} onChange={event=>setSessionForm(old=>({...old,capacity:event.target.value}))}/></label><button className="primary-button" disabled={saving||dataLoading||!services.some(item=>item.active)}>{t("Criar turma", "Create class")}</button></form>{sessions.map(session=>(
          <SessionAttendancePanel
            key={session.id}
            session={session}
            timeZone={tenantTimezone}
            customers={customers}
            roster={sessionRosters[session.id]}
            busy={saving}
            onLoadRoster={()=>loadRoster(session.id)}
            onEnroll={(customerId)=>addEnrollment(session,customerId)}
            onCancel={(enrollment)=>cancelRosterEnrollment(session,enrollment)}
            onAttendance={(enrollment,status)=>setRosterAttendance(session,enrollment,status)}
            onBulkAttendance={(status)=>setBulkRosterAttendance(session,status)}
            onCloseAttendance={()=>finishSessionAttendance(session)}
          />
        ))}</section>
    <section className="live-panel" data-module="plans"><div className="live-panel-title"><h2>{t("Contratos e planos", "Contracts and plans")}</h2><div className="live-title-actions"><span>{contracts.length}</span></div></div><form className="live-inline-form" onSubmit={submitContract}><label>{t("Cliente", "Customer")}<select required value={contractForm.customerId} onChange={event=>setContractForm(old=>({...old,customerId:event.target.value}))}><option value="">{t("Selecione", "Select")}</option>{customers.filter(item=>item.status!=="ARCHIVED").map(item=><option key={item.id} value={item.id}>{item.fullName}</option>)}</select></label><label>{t("Nome do plano", "Plan name")}<input required maxLength={180} value={contractForm.planName} onChange={event=>setContractForm(old=>({...old,planName:event.target.value}))}/></label><div className="live-form-pair"><label>{t("Periodicidade", "Billing interval")}<select value={contractForm.billingInterval} onChange={event=>setContractForm(old=>({...old,billingInterval:event.target.value as MembershipBillingInterval}))}>{[["ONE_TIME",t("Única", "One-time")],["WEEKLY","Semanal"],["MONTHLY","Mensal"],["QUARTERLY","Trimestral"],["YEARLY","Anual"]].map(([value,label])=><option key={value} value={value}>{label}</option>)}</select></label><label>{t("Preço acordado", "Agreed price")}<input required type="number" min="0" step="0.01" value={contractForm.agreedPrice} onChange={event=>setContractForm(old=>({...old,agreedPrice:event.target.value}))}/></label></div><div className="live-form-pair"><label>{t("Moeda", "Currency")}<input required maxLength={3} minLength={3} value={contractForm.currency} onChange={event=>setContractForm(old=>({...old,currency:event.target.value.toUpperCase()}))}/></label><label>{t("Início", "Start date")}<input required type="date" value={contractForm.startsOn} onChange={event=>setContractForm(old=>({...old,startsOn:event.target.value}))}/></label></div><label>{t("Fim (opcional)", "End date (optional)")}<input type="date" value={contractForm.endsOn} min={contractForm.startsOn} onChange={event=>setContractForm(old=>({...old,endsOn:event.target.value}))}/></label><label>{t("Meta de aulas por mês (opcional)", "Monthly class target (optional)")}<input type="number" min="1" max="500" step="1" inputMode="numeric" value={contractForm.monthlyClassTarget} onChange={event=>setContractForm(old=>({...old,monthlyClassTarget:event.target.value}))} placeholder={t("Ex.: 12", "e.g. 12")}/></label><button className="primary-button" disabled={saving||dataLoading||!customers.length}>Registrar contrato</button><p className="live-help-note">{t("Registro contratual não inicia cobranças nem altera o livro-razão.", "Contract registration does not start billing or change the ledger.")}</p></form>{contracts.map(contract=><article className="live-record" key={contract.id}><div><strong>{contract.customerName} · {contract.planName}</strong><small>{localizedLiveValue(contract.billingInterval)} · {contract.currency} {contract.agreedPrice.toLocaleString(locale,{minimumFractionDigits:2})} · {contract.startsOn}{contract.endsOn ? ` · ${t("até", "to")} ${contract.endsOn}` : ""}</small></div><span>{localizedLiveValue(contract.status)}</span>{["ACTIVE","FROZEN"].includes(contract.status)&&<div className="live-row-actions">{contract.status==="ACTIVE"&&<button type="button" disabled={saving} onClick={()=>void setContractStatus(contract,"FROZEN")}>Congelar</button>}{contract.status==="FROZEN"&&<button type="button" disabled={saving} onClick={()=>void setContractStatus(contract,"ACTIVE")}>Reativar</button>}<button type="button" disabled={saving} onClick={()=>void setContractStatus(contract,"CANCELLED")}>Cancelar contrato</button></div>}</article>)}</section>
    <section className="live-panel" data-module="management"><div className="live-panel-title"><h2>{t("Identidade visual", "Brand identity")}</h2><span>{branding?.customized?"Personalizada":"Padrão"}</span></div><form className="live-inline-form" onSubmit={saveBranding}><label>{t("Nome da empresa", "Business name")}<input required maxLength={120} value={brandingForm.businessName} onChange={event=>setBrandingForm(old=>({...old,businessName:event.target.value}))}/></label><label>{t("Nome curto (1 a 3 letras/números)", "Short name (1–3 letters/numbers)")}<input required maxLength={3} pattern="[A-Za-z0-9]{1,3}" value={brandingForm.shortName} onChange={event=>setBrandingForm(old=>({...old,shortName:event.target.value.toUpperCase()}))}/></label><label>{t("Cor principal", "Primary color")}<input required type="color" value={brandingForm.accentColor} onChange={event=>setBrandingForm(old=>({...old,accentColor:event.target.value}))}/></label><div className="live-logo-editor"><div><strong>{t("Logotipo do negócio", "Business logo")}</strong><small>{t("PNG ou JPEG, até 512 KiB e 2048 × 2048 pixels. SVG não é aceito.", "PNG or JPEG, up to 512 KiB and 2048 × 2048 pixels. SVG is not supported.")}</small></div>{(logoFilePreviewUrl || logoPreviewUrl) && <img className="live-logo-preview" src={logoFilePreviewUrl || logoPreviewUrl} alt={t("Prévia do logotipo do negócio", "Business logo preview")}/>}<label>{t("Selecionar arquivo de logotipo", "Select logo file")}<input type="file" accept="image/png,image/jpeg" onChange={event=>setLogoFile(event.target.files?.[0] ?? null)} disabled={saving}/></label><div className="live-logo-actions"><button type="button" className="secondary-button" disabled={saving||!logoFile} onClick={()=>void submitLogoUpload()}>{saving ? t("Enviando…", "Uploading…") : t("Enviar logotipo", "Upload logo")}</button>{branding?.logoUploaded && <button type="button" className="secondary-button" disabled={saving} onClick={()=>void removeLogo()}>{t("Remover logotipo", "Remove logo")}</button>}<span>{branding?.logoUploaded ? t("Logotipo salvo", "Logo saved") : t("Sem logotipo enviado", "No logo uploaded")}</span></div><p className="live-help-note">{t("O logotipo será usado na identidade visual do seu negócio.", "Your logo will be used in your business identity.")}</p></div><button className="primary-button" disabled={saving||dataLoading}>{t("Salvar identidade visual", "Save brand identity")}</button></form></section><section className="live-panel live-business-profile" data-module="management"><div className="live-panel-title"><h2>{t("Dados do negócio", "Business details")}</h2><span>{businessProfileLoading ? t("Carregando…", "Loading…") : "Workspace"}</span></div><p className="live-help-note">{t("Esses dados ajudam a organizar a agenda e o atendimento. Defina os horários na seção Agenda.", "These details help organize appointments and customer service. Set your hours in Schedule.")}</p><form className="live-inline-form" onSubmit={submitBusinessProfile}><label>{t("Segmento", "Business type")}<select required value={businessProfile.businessType} onChange={event=>setBusinessProfile(old=>({...old,businessType:event.target.value as TenantBusinessProfile["businessType"]}))}><option value="GENERAL">{t("Serviços em geral", "General services")}</option><option value="FITNESS">{t("Fitness e atividade física", "Fitness and physical activity")}</option><option value="BEAUTY">{t("Beleza e estética", "Beauty and aesthetics")}</option><option value="HEALTH">{t("Saúde", "Health")}</option><option value="EDUCATION">{t("Educação", "Education")}</option><option value="CONSULTING">{t("Consultoria", "Consulting")}</option><option value="OTHER">{t("Outro", "Other")}</option></select></label><label>{t("Telefone comercial", "Business phone")}<input type="tel" maxLength={40} value={businessProfile.phone ?? ""} onChange={event=>setBusinessProfile(old=>({...old,phone:event.target.value||null}))} placeholder={t("Opcional", "Optional")}/></label><label>{t("Site do negócio", "Business website")}<input type="url" maxLength={500} value={businessProfile.website ?? ""} onChange={event=>setBusinessProfile(old=>({...old,website:event.target.value||null}))} placeholder="https://seusite.com"/></label><label>{t("Fuso horário", "Time zone")}<select required value={businessProfile.timezone} onChange={event=>setBusinessProfile(old=>({...old,timezone:event.target.value}))}><option value="America/Sao_Paulo">Brasília (America/Sao_Paulo)</option><option value="America/Manaus">Manaus (America/Manaus)</option><option value="America/Belem">Belém (America/Belem)</option><option value="America/Fortaleza">Fortaleza (America/Fortaleza)</option><option value="America/Rio_Branco">Rio Branco (America/Rio_Branco)</option><option value="Europe/Lisbon">Lisboa (Europe/Lisbon)</option><option value="UTC">UTC</option></select></label><button className="primary-button" disabled={saving||businessProfileLoading}>{saving ? "Salvando…" : "Salvar dados do negócio"}</button></form></section></div>
    {editingCustomer && <div className="live-modal-backdrop"><section className="live-modal" role="dialog" aria-modal="true" aria-labelledby="edit-customer-title"><div className="live-panel-title"><h2 id="edit-customer-title">Editar cliente</h2></div><form className="live-inline-form" onSubmit={submitCustomerEdit}><label>Nome completo<input required maxLength={180} value={editCustomerForm.fullName} onChange={event=>setEditCustomerForm(old=>({...old,fullName:event.target.value}))}/></label><div className="live-form-pair"><label>{t("E-mail", "Email")}<input type="email" maxLength={254} value={editCustomerForm.email} onChange={event=>setEditCustomerForm(old=>({...old,email:event.target.value}))}/></label><label>{t("Telefone", "Phone")}<input maxLength={40} value={editCustomerForm.phone} onChange={event=>setEditCustomerForm(old=>({...old,phone:event.target.value}))}/></label></div><label>Observações<textarea rows={3} maxLength={2000} value={editCustomerForm.notes} onChange={event=>setEditCustomerForm(old=>({...old,notes:event.target.value}))}/></label><label>Status<select value={editCustomerForm.status} onChange={event=>setEditCustomerForm(old=>({...old,status:event.target.value as Customer["status"]}))}>{[["LEAD","Lead"],["ACTIVE","Ativo"],["INACTIVE","Inativo"],["ARCHIVED","Arquivado"]].map(([value,label])=><option key={value} value={value}>{label}</option>)}</select></label><div className="live-modal-actions"><button type="button" className="secondary-button" onClick={()=>setEditingCustomer(null)} disabled={saving}>{t("Cancelar", "Cancel")}</button><button className="primary-button" disabled={saving}>Salvar cliente</button></div></form></section></div>}
    {editingService && <div className="live-modal-backdrop"><section className="live-modal" role="dialog" aria-modal="true" aria-labelledby="edit-service-title"><div className="live-panel-title"><h2 id="edit-service-title">Editar serviço</h2></div><form className="live-inline-form" onSubmit={submitServiceEdit}><label>{t("Nome", "Name")}<input required maxLength={180} value={editServiceForm.name} onChange={event=>setEditServiceForm(old=>({...old,name:event.target.value}))}/></label><label>{t("Descrição", "Description")}<textarea rows={2} maxLength={2000} value={editServiceForm.description} onChange={event=>setEditServiceForm(old=>({...old,description:event.target.value}))}/></label><div className="live-form-pair"><label>{t("Duração (min)", "Duration (min)")}<input required type="number" min="5" max="1440" step="5" value={editServiceForm.durationMinutes} onChange={event=>setEditServiceForm(old=>({...old,durationMinutes:event.target.value}))}/></label><label>{t("Preço", "Price")}<input required type="number" min="0" step="0.01" value={editServiceForm.price} onChange={event=>setEditServiceForm(old=>({...old,price:event.target.value}))}/></label></div><label>Moeda<input required maxLength={3} minLength={3} pattern="[A-Z]{3}" value={editServiceForm.currency} onChange={event=>setEditServiceForm(old=>({...old,currency:event.target.value.toUpperCase()}))}/></label><label className="live-toggle"><input type="checkbox" checked={editServiceForm.active} onChange={event=>setEditServiceForm(old=>({...old,active:event.target.checked}))}/> {t("Serviço ativo", "Service active")}</label><div className="live-modal-actions"><button type="button" className="secondary-button" onClick={()=>setEditingService(null)} disabled={saving}>{t("Cancelar", "Cancel")}</button><button className="primary-button" disabled={saving}>Salvar serviço</button></div></form></section></div>}
    {selected && ["OWNER", "ADMIN"].includes(selected.role) && <div className="live-data-grid live-admin-grid"><section className="live-panel" data-module="management"><div className="live-panel-title"><h2>{t("Equipe do seu negócio", "Your business team")}</h2><span>{team.length}</span></div>{team.length ? <ul className="live-list">{team.map(member => <li key={member.membershipId}><div><strong>{member.displayName}</strong><small>{member.email} ? {member.role}</small></div><span>{localizedLiveValue(member.membershipStatus)}</span></li>)}</ul> : <p>Nenhum membro retornado ou acesso indisponível.</p>}<form className="live-inline-form" onSubmit={submitTeamInvitation}><h3>{t("Convidar integrante", "Invite team member")}</h3><label>E-mail verificado<input required type="email" maxLength={320} value={teamInvitationForm.email} onChange={event=>setTeamInvitationForm(old=>({...old,email:event.target.value}))} placeholder="pessoa@empresa.com"/></label><label>Permissão<select value={teamInvitationForm.role} onChange={event=>setTeamInvitationForm(old=>({...old,role:event.target.value as CreatedTeamInvitation["role"]}))}><option value="STAFF">Equipe</option><option value="MANAGER">Gerente</option><option value="VIEWER">Somente leitura</option></select></label><button className="primary-button" disabled={saving||dataLoading||!teamInvitationForm.email.trim()}>{t("Criar convite", "Create invitation")}</button><p className="live-help-note">O convite expira em 7 dias. O integrante precisa entrar com uma conta OIDC cujo e-mail esteja verificado e corresponda ao convite. A entrega por e-mail ainda não está configurada.</p></form>{createdTeamInvitation && <div className="live-record" role="status"><div><strong>Convite criado para {createdTeamInvitation.email}</strong><small>Permissão {createdTeamInvitation.role} · válido até {new Date(createdTeamInvitation.expiresAt).toLocaleString(locale)}</small><code>{createdTeamInvitation.invitationToken}</code></div><button type="button" className="secondary-button" onClick={()=>void navigator.clipboard.writeText(createdTeamInvitation.invitationToken).then(()=>setNotice("Token copiado. Envie-o apenas ao destinatário correto.")).catch(()=>setError("Não foi possível copiar automaticamente. Selecione e copie o token manualmente."))}>{t("Copiar token", "Copy token")}</button></div>}<h3>{t("Convites pendentes ou expirados", "Pending or expired invitations")}</h3>{teamInvitations.length ? <ul className="live-list">{teamInvitations.map(invitation=><li key={invitation.id}><div><strong>{invitation.email}</strong><small>{invitation.role} · {invitation.status} · expira {new Date(invitation.expiresAt).toLocaleDateString(locale)}</small></div>{invitation.status==="PENDING"&&<button type="button" className="secondary-button" disabled={saving} onClick={()=>void revokeTeamInvitationAction(invitation)}>{t("Revogar", "Revoke")}</button>}</li>)}</ul> : <p>Nenhum convite pendente ou expirado.</p>}<p className="live-help-note">Convites são restritos ao workspace. Somente OWNER/ADMIN podem criá-los ou revogá-los; OWNER/ADMIN não podem ser atribuídos por este fluxo.</p></section><section className="live-panel" data-module="management"><div className="live-panel-title"><h2>{t("Auditoria recente", "Recent audit events")}</h2><div className="live-title-actions"><span>{auditLoading ? "Buscando…" : `${filteredAuditEvents.length} eventos · página ${Math.floor(auditOffset / 100) + 1}`}</span></div></div><div className="live-audit-filters"><label>Filtrar ação<select aria-label="Filtrar ação da auditoria" value={auditAction} onChange={event => {setAuditAction(event.target.value);setAuditOffset(0);}}><option value="ALL">Todas as ações</option>{[...new Set([...visibleAuditActions, ...(auditAction === "ALL" ? [] : [auditAction])])].sort().map(action => <option key={action} value={action}>{action}</option>)}</select></label><label>Pesquisar nos eventos<input aria-label="Pesquisar eventos de auditoria" value={auditSearch} onChange={event => {setAuditSearch(event.target.value);setAuditOffset(0);}} maxLength={160} placeholder="Ação, recurso ou identificador"/></label><label>Data inicial<input aria-label="Data inicial da auditoria" type="date" value={auditDateFrom} onChange={event => {setAuditDateFrom(event.target.value);setAuditOffset(0);}}/></label><label>Data final<input aria-label="Data final da auditoria" type="date" value={auditDateTo} onChange={event => {setAuditDateTo(event.target.value);setAuditOffset(0);}}/></label><button type="button" className="secondary-button" onClick={() => {setAuditAction("ALL");setAuditSearch("");setAuditDateFrom("");setAuditDateTo("");setAuditOffset(0);}} disabled={auditAction === "ALL" && !auditSearch && !auditDateFrom && !auditDateTo}>Limpar filtros</button></div>{auditLoading ? <p role="status">Carregando eventos de auditoria…</p> : filteredAuditEvents.length ? <ul className="live-list">{filteredAuditEvents.map(event => <li key={event.id} className="live-audit-event"><div><strong>{event.action} · {event.resourceType}</strong><small>{new Date(event.occurredAt).toLocaleString(locale, {dateStyle:"short",timeStyle:"short"})} · {event.actorMembershipId ? `Associação ${event.actorMembershipId.slice(0,8)}` : "Ator não informado"}</small><details className="live-audit-details"><summary>Ver metadados e identificadores</summary><small>Evento: {event.id}</small><small>Recurso: {event.resourceId ?? "Não informado"}</small><pre>{event.metadata}</pre></details></div><span>{event.resourceId ? event.resourceId.slice(0,8) : "Evento"}</span></li>)}</ul> : <p>{auditDateFrom && auditDateTo && auditDateFrom > auditDateTo ? "A data inicial deve ser anterior ou igual à data final." : auditSearch || auditAction !== "ALL" || auditDateFrom || auditDateTo ? "Nenhum evento corresponde aos filtros." : "Nenhum evento retornado ou acesso indisponível."}</p>}<div className="live-row-actions"><button type="button" className="secondary-button" disabled={auditLoading || auditOffset === 0} onClick={() => setAuditOffset(offset => Math.max(0, offset - 100))}>Eventos mais recentes</button><button type="button" className="secondary-button" disabled={auditLoading || !visibleAuditHasMore} onClick={() => setAuditOffset(offset => Math.min(10_000, offset + 100))}>Eventos anteriores</button></div><p className="live-help-note">A busca e os filtros mostram apenas os dados do seu negócio.</p></section></div>}
<details className="live-advanced-settings"><summary>Atividade do assistente</summary><section className="live-panel live-panel-wide" data-module="overview" aria-labelledby="kovi-tools-title">
      <div className="live-panel-title"><h2 id="kovi-tools-title">Kovi AI · operações controladas</h2><span>{visibleKoviUnavailable ? "Indisponível" : `${visibleKoviRuns.length} solicitações`}</span></div>
      <p className="live-help-note">O assistente só realiza ações importantes após a aprovação de uma pessoa autorizada.</p>
      {visibleKoviUnavailable ? <p>O assistente ainda não está pronto para executar ações por aqui.</p> : <>
        {koviTools.map(tool => <p key={tool.key}><strong>{tool.name}</strong> · {tool.risk} · {tool.effect} — {tool.description}</p>)}
        <form className="live-inline-form" onSubmit={submitKoviCustomerRequest}>
          <div className="live-panel-title"><h3>Solicitar criação de cliente</h3><span>Requer aprovação</span></div>
          <label>Nome completo<input required maxLength={180} value={koviCustomerForm.fullName} onChange={event=>setKoviCustomerForm(old=>({...old,fullName:event.target.value}))}/></label>
          <div className="live-form-pair"><label>{t("E-mail", "Email")}<input type="email" maxLength={320} value={koviCustomerForm.email} onChange={event=>setKoviCustomerForm(old=>({...old,email:event.target.value}))}/></label><label>{t("Telefone", "Phone")}<input maxLength={40} value={koviCustomerForm.phone} onChange={event=>setKoviCustomerForm(old=>({...old,phone:event.target.value}))}/></label></div>
          <label>Observações<textarea rows={2} maxLength={2000} value={koviCustomerForm.notes} onChange={event=>setKoviCustomerForm(old=>({...old,notes:event.target.value}))}/></label>
          <button className="primary-button" disabled={saving||koviLoading||koviLoadedTenantSlug!==selected?.tenantSlug||koviUnavailable||!koviTools.some(tool=>tool.key==="customer.create")}>Enviar para aprovação</button>
        </form>
        <div className="live-panel-title"><h3>Fila de operações</h3><button type="button" className="secondary-button" disabled={koviLoading||saving} onClick={()=>void refreshKoviRuns().catch(cause=>setError(cause instanceof Error?cause.message:"Não foi possível atualizar a fila KOVI."))}>Atualizar</button></div>
        {koviLoading || koviLoadedTenantSlug !== selected?.tenantSlug ? <p role="status">Carregando operações KOVI…</p> : visibleKoviRuns.length ? <ul className="live-list">{visibleKoviRuns.map(run => <li key={run.id}><div className="live-record-main"><strong>{run.toolKey} · {run.status}</strong><small>Solicitada em {new Date(run.createdAt).toLocaleString(locale,{dateStyle:"short",timeStyle:"short"})}</small><details className="live-audit-details" open={run.status === "PENDING_APPROVAL"}><summary>Revisar dados da solicitação e resultado</summary><pre>{run.arguments}</pre>{run.result && <pre>{run.result}</pre>}<small>Solicitante: {run.requestedByMembershipId.slice(0,8)}{run.approvedByMembershipId ? ` · Aprovador: ${run.approvedByMembershipId.slice(0,8)}` : " · Aguardando aprovação"}</small></details>{run.status === "PENDING_APPROVAL" && ["OWNER","ADMIN"].includes(selected?.role ?? "") && run.requestedByMembershipId !== selected?.membershipId && <div className="live-row-actions"><button type="button" className="primary-button" disabled={saving} onClick={()=>setKoviDecisionToConfirm({runId:run.id,decision:"approve"})}>Revisar aprovação</button><button type="button" className="secondary-button" disabled={saving} onClick={()=>setKoviDecisionToConfirm({runId:run.id,decision:"reject"})}>Revisar rejeição</button></div>}{koviDecisionToConfirm?.runId === run.id && <div className="live-help-note" role="group" aria-label="Confirmar decisão KOVI"><strong>{koviDecisionToConfirm.decision === "approve" ? "Confirmação de execução" : "Confirmação de rejeição"}</strong><p>{koviDecisionToConfirm.decision === "approve" ? "Ao confirmar, um novo cliente será criado neste workspace e a ação ficará registrada na auditoria. Confira os dados acima antes de continuar." : "Ao confirmar, a solicitação será encerrada como rejeitada e a decisão ficará registrada na auditoria."}</p><div className="live-row-actions"><button type="button" className="primary-button" disabled={saving} onClick={()=>void decideKoviRun(run,koviDecisionToConfirm.decision)}>{koviDecisionToConfirm.decision === "approve" ? "Confirmar e executar" : "Confirmar rejeição"}</button><button type="button" className="secondary-button" disabled={saving} onClick={()=>setKoviDecisionToConfirm(null)}>{t("Cancelar", "Cancel")}</button></div></div>}</div></li>)}</ul> : <p>Nenhuma operação KOVI solicitada neste workspace.</p>}
      </>}
    </section></details>
    <details className="live-advanced-settings"><summary>Assinatura da plataforma</summary><section className="live-panel live-panel-wide" data-module="overview" aria-labelledby="saas-billing-title">
      <div className="live-panel-title"><h2 id="saas-billing-title">{t("Plano e assinatura KOVIAN", "KOVIAN plan and subscription")}</h2><span>{stripeBillingStatus && stripeBillingStatus.status !== "not_subscribed" ? stripeBillingStatus.status : visibleSaasUnavailable ? "API indisponível" : visibleSaasSubscription[0]?.status === "PENDING" ? "Aguardando pagamento" : visibleSaasSubscription[0]?.status ?? "Sem assinatura"}</span></div>
      <p className="live-help-note">Esta é a assinatura da plataforma KOVIAN, separada do financeiro do seu negócio. Planos pagos usam checkout hospedado do Mercado Pago ou checkout internacional do Stripe (/billing/checkout-session) e aguardam confirmação do provedor.</p>
      {["OWNER", "ADMIN"].includes(selected?.role ?? "") && (() => {
        const regionalMarket = getMarketByCurrency(stripeSelectedCurrency);
        const regionalPrice = (stripeSelectedInterval === "year" ? regionalMarket.annualPrices : regionalMarket.prices)[stripeSelectedPlan];
        const formattedRegionalPrice = new Intl.NumberFormat(locale, { style: "currency", currency: stripeSelectedCurrency }).format(regionalPrice);
        return (
          <div className="live-inline-form" aria-label={t("Checkout internacional (BRL, EUR, USD)", "International checkout (BRL, EUR, USD)")}>
            <div className="live-panel-title"><h3>{t("Contratação internacional por região (BRL, EUR, USD)", "Regional international subscription (BRL, EUR, USD)")}</h3><span>{formattedRegionalPrice} / {stripeSelectedInterval === "year" ? t("ano", "year") : t("mês", "month")}</span></div>
            {stripeBillingStatus && stripeBillingStatus.status !== "not_subscribed" && (
              <p className="live-help-note">{t("Status no Stripe:", "Stripe status:")} <strong>{stripeBillingStatus.plan ?? stripeSelectedPlan}</strong> · {stripeBillingStatus.currency ?? stripeSelectedCurrency} · {stripeBillingStatus.status}</p>
            )}
            <div className="live-form-pair">
              <label>{t("Plano", "Plan")}
                <select value={stripeSelectedPlan} onChange={event => setStripeSelectedPlan(event.target.value as "STARTER" | "PRO" | "BUSINESS")}>
                  <option value="STARTER">Starter</option>
                  <option value="PRO">Pro</option>
                  <option value="BUSINESS">Business</option>
                </select>
              </label>
              <label>{t("Moeda regional", "Regional currency")}
                <select value={stripeSelectedCurrency} onChange={event => setStripeSelectedCurrency(event.target.value as SupportedCheckoutCurrency)}>
                  {SUPPORTED_CHECKOUT_CURRENCIES.map(curr => <option key={curr} value={curr}>{curr}</option>)}
                </select>
              </label>
              <label>{t("Periodicidade", "Billing interval")}
                <select value={stripeSelectedInterval} onChange={event => setStripeSelectedInterval(event.target.value as "month" | "year")}>
                  <option value="month">{t("Mensal", "Monthly")}</option>
                  <option value="year">{t("Anual", "Annual")}</option>
                </select>
              </label>
            </div>
            <div className="live-row-actions">
              <button type="button" className="primary-button" disabled={saving} onClick={() => void startInternationalStripeCheckout()}>
                {t("Assinar com checkout internacional", "Subscribe with international checkout")} ({formattedRegionalPrice})
              </button>
              {stripeBillingStatus && stripeBillingStatus.status !== "not_subscribed" && (
                <button type="button" className="secondary-button" disabled={saving} onClick={() => void openStripePortal()}>
                  {t("Gerenciar no portal de cobrança", "Manage in billing portal")}
                </button>
              )}
            </div>
            <p className="live-help-note">{t("O navegador envia apenas o código do plano, a moeda e a periodicidade. O backend valida a assinatura e resolve o valor oficial configurado no provedor.", "The browser sends only the plan code, currency, and interval. The backend validates the subscription and resolves the official price configured in the provider.")}</p>
          </div>
        );
      })()}
      {visibleSaasUnavailable ? <p>O catálogo de planos não está disponível. Confira se a API e a migração V15 estão instaladas.</p> : saasLoading ? <p role="status">Carregando planos…</p> : <>
        {visibleSaasSubscription[0] && <article className="live-record"><div><strong>{visibleSaasSubscription[0].planName}</strong><small>{visibleSaasSubscription[0].currency} {visibleSaasSubscription[0].priceAmount.toLocaleString(locale,{minimumFractionDigits:2})} · {visibleSaasSubscription[0].billingInterval}</small></div><span>{visibleSaasSubscription[0].status === "PENDING" ? "Aguardando pagamento" : visibleSaasSubscription[0].status}</span></article>}
        {!visibleSaasSubscription.length && <p>Nenhuma assinatura ativa neste workspace.</p>}
        {visibleSaasPlans.map(plan => <article className="live-record" key={plan.id}><div><strong>{plan.displayName} · {plan.code}</strong><small>{plan.description} · {new Intl.NumberFormat(locale,{style:"currency",currency:plan.currency}).format(plan.priceAmount)} / {plan.billingInterval === "MONTHLY" ? "mês" : plan.billingInterval === "YEARLY" ? "ano" : "pagamento único"}</small></div>{["OWNER","ADMIN"].includes(selected?.role ?? "") && ((!visibleSaasSubscription.length && plan.priceAmount === 0) || plan.priceAmount > 0 && (!visibleSaasSubscription.length || visibleSaasSubscription[0]?.priceAmount === 0 || visibleSaasSubscription[0]?.status === "PENDING" && visibleSaasSubscription[0]?.planCode === plan.code)) && <button type="button" className="primary-button" disabled={saving} onClick={()=>void startSaasPlan(plan)}>{plan.priceAmount === 0 ? "Ativar plano gratuito" : visibleSaasSubscription[0]?.status === "PENDING" ? "Continuar checkout" : "Assinar plano"}</button>}</article>)}
        {visibleSaasSubscription.length > 0 && ["OWNER","ADMIN"].includes(selected?.role ?? "") && <button type="button" className="secondary-button" disabled={saving} onClick={()=>void cancelSaasPlan()}>{visibleSaasSubscription[0]?.billingProvider === "MERCADO_PAGO" ? "Cancelar assinatura paga" : "Cancelar plano gratuito"}</button>}
      </>}
    </section></details>
    <section className="live-panel live-panel-wide" data-module="finance">
      <div className="live-panel-title"><h2>Dinheiro</h2><span>{financeUnavailable ? "Dados indisponíveis" : financeDocuments.length + " contas a pagar/receber"}</span></div>
      {selected && apiOptions && <CustomerPaymentsPanel key={selected.tenantId + ":" + selected.tenantSlug} tenantSlug={selected.tenantSlug} role={selected.role} customers={customers} apiOptions={apiOptions}/>}

      {financeUnavailable ? <p>Não foi possível carregar seus dados financeiros. Nenhum saldo fictício foi exibido. Tente novamente mais tarde.</p> : <>
        <p className="live-help-note">Acompanhe valores a receber, pagar e os movimentos do seu negócio. Conciliação bancária, provedores para cobrar os clientes e tributos ainda não estão integrados.</p>
        {["OWNER","ADMIN","MANAGER"].includes(selected?.role ?? "") && <form className="live-inline-form" onSubmit={submitFinanceAccount}>
          <div className="live-panel-title"><h3>Nova conta contábil</h3></div>
          <div className="live-form-pair"><label>Código<input required maxLength={40} pattern="[A-Za-z0-9._-]+" value={financeAccountForm.code} onChange={event=>setFinanceAccountForm(old=>({...old,code:event.target.value.toUpperCase()}))} placeholder="Ex.: 1000"/></label><label>{t("Nome", "Name")}<input required maxLength={160} value={financeAccountForm.name} onChange={event=>setFinanceAccountForm(old=>({...old,name:event.target.value}))} placeholder="Ex.: Caixa"/></label></div>
          <div className="live-form-pair"><label>Tipo<select value={financeAccountForm.accountType} onChange={event=>setFinanceAccountForm(old=>({...old,accountType:event.target.value as FinanceAccountType}))}>{[["ASSET","Ativo"],["LIABILITY","Passivo"],["EQUITY","Patrimônio líquido"],["REVENUE","Receita"],["EXPENSE","Despesa"]].map(([value,label])=><option key={value} value={value}>{label}</option>)}</select></label><label>Moeda<input required maxLength={3} minLength={3} pattern="[A-Za-z]{3}" value={financeAccountForm.currency} onChange={event=>setFinanceAccountForm(old=>({...old,currency:event.target.value.toUpperCase()}))}/></label></div>
          <button className="primary-button" disabled={saving||dataLoading}>Criar conta</button>
        </form>}
        {["OWNER","ADMIN","MANAGER"].includes(selected?.role ?? "") && financeAccounts.filter(account => account.active).length >= 2 && <form className="live-inline-form" onSubmit={submitFinanceJournal}>
          <div className="live-panel-title"><h3>Novo lançamento balanceado</h3></div>
          <label>Descrição<input required maxLength={500} value={financeJournalForm.description} onChange={event=>setFinanceJournalForm(old=>({...old,description:event.target.value}))} placeholder="Ex.: Aporte inicial"/></label>
          <div className="live-form-pair"><label>Conta de débito<select required value={financeJournalForm.debitAccountId} onChange={event=>setFinanceJournalForm(old=>({...old,debitAccountId:event.target.value}))}><option value="">{t("Selecione", "Select")}</option>{financeAccounts.filter(account=>account.active).map(account=><option key={account.id} value={account.id}>{account.code} · {account.name} ({account.currency})</option>)}</select></label><label>Conta de crédito<select required value={financeJournalForm.creditAccountId} onChange={event=>setFinanceJournalForm(old=>({...old,creditAccountId:event.target.value}))}><option value="">{t("Selecione", "Select")}</option>{financeAccounts.filter(account=>account.active).map(account=><option key={account.id} value={account.id}>{account.code} · {account.name} ({account.currency})</option>)}</select></label></div>
          <label>Valor<input required inputMode="decimal" maxLength={24} value={financeJournalForm.amount} onChange={event=>setFinanceJournalForm(old=>({...old,amount:event.target.value.replace(",", ".")}))} placeholder="0.00"/></label>
          <button className="primary-button" disabled={saving||dataLoading}>Registrar débito e crédito</button>
          <p className="live-help-note">O sistema registra os dois lados com a mesma quantia. Lançamento contábil não movimenta dinheiro nem confirma uma transação bancária.</p>
        </form>}
        {["OWNER","ADMIN","MANAGER"].includes(selected?.role ?? "") && <form className="live-inline-form" onSubmit={submitFinanceDocument}>
          <div className="live-panel-title"><h3>Nova conta a receber/pagar</h3></div>
          <div className="live-form-pair"><label>Tipo<select value={financeDocumentForm.kind} onChange={event=>setFinanceDocumentForm(old=>({...old,kind:event.target.value as FinanceDocumentKind,controlAccountId:"",offsetAccountId:"",customerId:event.target.value==="PAYABLE"?"":old.customerId}))}><option value="RECEIVABLE">A receber</option><option value="PAYABLE">A pagar</option></select></label><label>Referência<input maxLength={80} value={financeDocumentForm.reference} onChange={event=>setFinanceDocumentForm(old=>({...old,reference:event.target.value}))} placeholder="Ex.: INV-2026-001"/></label></div>
          <div className="live-form-pair"><label>Cliente/fornecedor<input required maxLength={160} value={financeDocumentForm.counterpartyName} onChange={event=>setFinanceDocumentForm(old=>({...old,counterpartyName:event.target.value}))}/></label>{financeDocumentForm.kind==="RECEIVABLE"&&<label>Vincular cliente (opcional)<select value={financeDocumentForm.customerId} onChange={event=>setFinanceDocumentForm(old=>({...old,customerId:event.target.value}))}><option value="">Sem vínculo</option>{customers.filter(customer=>customer.status==="ACTIVE").map(customer=><option key={customer.id} value={customer.id}>{customer.fullName}</option>)}</select></label>}</div>
          <label>Descrição<input required maxLength={500} value={financeDocumentForm.description} onChange={event=>setFinanceDocumentForm(old=>({...old,description:event.target.value}))}/></label>
          <div className="live-form-pair"><label>Valor<input required inputMode="decimal" maxLength={24} value={financeDocumentForm.amount} onChange={event=>setFinanceDocumentForm(old=>({...old,amount:event.target.value.replace(",",".")}))} placeholder="0.00"/></label><label>Moeda<select value={financeDocumentForm.currency} onChange={event=>setFinanceDocumentForm(old=>({...old,currency:event.target.value,controlAccountId:"",offsetAccountId:""}))}>{[...new Set(financeAccounts.filter(account=>account.active).map(account=>account.currency))].sort().map(currency=><option key={currency} value={currency}>{currency}</option>)}{financeAccounts.filter(account=>account.active).length===0&&<option value="BRL">BRL</option>}</select></label></div>
          <div className="live-form-pair"><label>Vencimento<input required type="date" value={financeDocumentForm.dueDate} onChange={event=>setFinanceDocumentForm(old=>({...old,dueDate:event.target.value}))}/></label><label>Data do lançamento<input required type="datetime-local" value={financeDocumentForm.occurredAt} onChange={event=>setFinanceDocumentForm(old=>({...old,occurredAt:event.target.value}))}/></label></div>
          <div className="live-form-pair"><label>Conta de controle<select required value={financeDocumentForm.controlAccountId} onChange={event=>setFinanceDocumentForm(old=>({...old,controlAccountId:event.target.value}))}><option value="">{t("Selecione", "Select")}</option>{financeAccounts.filter(account=>account.active&&account.currency===financeDocumentForm.currency&&account.accountType===(financeDocumentForm.kind==="RECEIVABLE"?"ASSET":"LIABILITY")).map(account=><option key={account.id} value={account.id}>{account.code} · {account.name}</option>)}</select></label><label>Conta de {financeDocumentForm.kind==="RECEIVABLE"?"receita":"despesa"}<select required value={financeDocumentForm.offsetAccountId} onChange={event=>setFinanceDocumentForm(old=>({...old,offsetAccountId:event.target.value}))}><option value="">{t("Selecione", "Select")}</option>{financeAccounts.filter(account=>account.active&&account.currency===financeDocumentForm.currency&&account.accountType===(financeDocumentForm.kind==="RECEIVABLE"?"REVENUE":"EXPENSE")).map(account=><option key={account.id} value={account.id}>{account.code} · {account.name}</option>)}</select></label></div>
          <button className="primary-button" disabled={saving||dataLoading||financeAccounts.filter(account=>account.active).length<2}>Registrar documento</button>
          <p className="live-help-note">A criação lança competência contábil balanceada. Registrar uma conta não realiza pagamento nem cobrança automaticamente.</p>
        </form>}
        <section className="live-panel"><div className="live-panel-title"><h3>Contas a receber e pagar</h3><div><span>{financeDocuments.length}</span> </div></div>
          {financeDocuments.length ? <div className="live-table-wrap"><table className="live-table"><thead><tr><th>Tipo / referência</th><th>Contraparte</th><th>Vencimento</th><th>Total</th><th>Baixado</th><th>Em aberto</th><th>Status</th></tr></thead><tbody>{financeDocuments.map(document=><tr key={document.id}><td>{document.kind==="RECEIVABLE"?"A receber":"A pagar"} · {document.reference||document.id.slice(0,8)}<small>{document.description}</small></td><td>{document.counterpartyName}</td><td>{document.dueDate}</td><td>{formatLedgerAmount(document.totalAmount,document.currency)}</td><td>{formatLedgerAmount(document.settledAmount,document.currency)}</td><td>{formatLedgerAmount(document.outstandingAmount,document.currency)}</td><td><span>{document.status}</span>{["OPEN","PARTIALLY_SETTLED"].includes(document.status)&&["OWNER","ADMIN","MANAGER"].includes(selected?.role??"")&&<button type="button" className="secondary-button" disabled={saving} onClick={()=>{const cash=financeAccounts.find(account=>account.active&&account.accountType==="ASSET"&&account.currency===document.currency&&account.id!==document.controlAccountId);setFinanceSettlementForm({documentId:document.id,amount:document.outstandingAmount,cashAccountId:cash?.id??"",occurredAt:localDateTimeInput()});setFinanceSettlementIdempotencyKey(createSecureIdempotencyKey());}}>Registrar baixa</button>}{document.status==="OPEN"&&document.settledAmount==="0"&&["OWNER","ADMIN","MANAGER"].includes(selected?.role??"")&&<button type="button" className="secondary-button" disabled={saving} onClick={()=>voidFinanceDocumentAction(document)}>Cancelar e estornar</button>}</td></tr>)}</tbody></table></div> : <p>Nenhuma conta a receber ou pagar foi registrada neste workspace.</p>}
          {financeSettlementForm.documentId&&<form className="live-inline-form" onSubmit={submitFinanceSettlement}>
            <div className="live-panel-title"><h3>Registrar baixa parcial ou total</h3><button type="button" className="secondary-button" onClick={()=>setFinanceSettlementForm(old=>({...old,documentId:""}))} disabled={saving}>{t("Cancelar", "Cancel")}</button></div>
            <p className="live-help-note">{(()=>{const doc=financeDocuments.find(item=>item.id===financeSettlementForm.documentId);return doc?((doc.kind==="RECEIVABLE"?"Recebimento":"Pagamento")+" · "+doc.counterpartyName+" · em aberto "+formatLedgerAmount(doc.outstandingAmount,doc.currency)):"Documento não disponível";})()}</p>
            <div className="live-form-pair"><label>Valor da baixa<input required inputMode="decimal" maxLength={24} value={financeSettlementForm.amount} onChange={event=>setFinanceSettlementForm(old=>({...old,amount:event.target.value.replace(",",".")}))}/></label><label>Conta de caixa/banco<select required value={financeSettlementForm.cashAccountId} onChange={event=>setFinanceSettlementForm(old=>({...old,cashAccountId:event.target.value}))}><option value="">{t("Selecione", "Select")}</option>{financeAccounts.filter(account=>{const doc=financeDocuments.find(item=>item.id===financeSettlementForm.documentId);return account.active&&account.accountType==="ASSET"&&account.currency===doc?.currency&&account.id!==doc?.controlAccountId;}).map(account=><option key={account.id} value={account.id}>{account.code} · {account.name} ({account.currency})</option>)}</select></label></div>
            <label>Data da baixa<input required type="datetime-local" value={financeSettlementForm.occurredAt} onChange={event=>setFinanceSettlementForm(old=>({...old,occurredAt:event.target.value}))}/></label>
            <button className="primary-button" disabled={saving||!financeSettlementForm.cashAccountId}>Registrar baixa contábil</button>
            <p className="live-help-note">A baixa gera partidas contábeis e reduz o saldo em aberto. Não confirma movimento bancário externo.</p>
          </form>}
        </section>
        {!financeSettlementForm.documentId && ["OWNER","ADMIN","MANAGER"].includes(selected?.role ?? "") && financeDocuments.some(document=>document.status==="OPEN"||document.status==="PARTIALLY_SETTLED") && <form className="live-inline-form" onSubmit={submitFinanceSettlement}>
          <div className="live-panel-title"><h3>Registrar baixa parcial/total</h3></div>
          <label>Documento<select required value={financeSettlementForm.documentId} onChange={event=>{const document=financeDocuments.find(item=>item.id===event.target.value);const cash=financeAccounts.find(account=>account.active&&account.accountType==="ASSET"&&account.currency===document?.currency);setFinanceSettlementForm(old=>({...old,documentId:event.target.value,amount:document?.outstandingAmount??"",cashAccountId:cash?.id??""}));}}><option value="">{t("Selecione", "Select")}</option>{financeDocuments.filter(document=>document.status==="OPEN"||document.status==="PARTIALLY_SETTLED").map(document=><option key={document.id} value={document.id}>{document.kind==="RECEIVABLE"?"Receber":"Pagar"} · {document.reference||document.id.slice(0,8)} · em aberto {formatLedgerAmount(document.outstandingAmount,document.currency)}</option>)}</select></label>
          <div className="live-form-pair"><label>Valor da baixa<input required inputMode="decimal" maxLength={24} value={financeSettlementForm.amount} onChange={event=>setFinanceSettlementForm(old=>({...old,amount:event.target.value.replace(",",".")}))}/></label><label>Conta de caixa/banco<select required value={financeSettlementForm.cashAccountId} onChange={event=>setFinanceSettlementForm(old=>({...old,cashAccountId:event.target.value}))}><option value="">{t("Selecione", "Select")}</option>{financeAccounts.filter(account=>account.active&&account.accountType==="ASSET"&&account.currency===financeDocuments.find(document=>document.id===financeSettlementForm.documentId)?.currency).map(account=><option key={account.id} value={account.id}>{account.code} · {account.name} ({account.currency})</option>)}</select></label></div>
          <label>Data da baixa<input required type="datetime-local" value={financeSettlementForm.occurredAt} onChange={event=>setFinanceSettlementForm(old=>({...old,occurredAt:event.target.value}))}/></label>
          <button className="primary-button" disabled={saving||dataLoading}>Registrar baixa</button>
          <p className="live-help-note">A baixa atualiza o saldo em aberto e gera lançamento contábil balanceado. Não processa PIX, cartão ou transferência real.</p>
        </form>}
        {!financeTrialBalance && !financeUnavailable && <p className="live-help-note">O balancete avançado não está disponível neste plano ou não pôde ser carregado agora. As contas, os lançamentos e os documentos financeiros continuam disponíveis.</p>}
        {financeTrialBalance && <section className="live-panel"><div className="live-panel-title"><h3>{t("Balancete do livro-razão", "General ledger trial balance")}</h3><div><span>{new Date(financeTrialBalance.generatedAt).toLocaleString(locale)}</span> <button type="button" className="secondary-button" onClick={()=>downloadCsv(exportName("kovian-balancete"),["Código","Conta","Tipo","Moeda","Débitos","Créditos","Saldo líquido devedor"],financeTrialBalance.accounts.map(account=>[account.code,account.name,account.accountType,account.currency,account.totalDebits,account.totalCredits,account.netDebit]))}>Exportar contas</button> <button type="button" className="secondary-button" onClick={()=>downloadCsv(exportName("kovian-balancete-moedas"),["Moeda","Total de débitos","Total de créditos","Diferença"],financeTrialBalance.currencyTotals.map(total=>[total.currency,total.totalDebits,total.totalCredits,total.difference]))}>Exportar moedas</button></div></div><p className="live-help-note">Totais por moeda, sem somar moedas diferentes. Diferença zero indica igualdade entre débitos e créditos registrados.</p><div className="live-data-grid">{financeTrialBalance.currencyTotals.map(total=><article className="live-panel" key={total.currency}><strong>{total.currency}</strong><small>Débitos: {formatLedgerAmount(total.totalDebits,total.currency)}</small><small>Créditos: {formatLedgerAmount(total.totalCredits,total.currency)}</small><small>Diferença: {formatLedgerAmount(total.difference,total.currency)}</small></article>)}</div><div className="live-table-wrap"><table className="live-table"><thead><tr><th>Conta</th><th>Tipo</th><th>Moeda</th><th>Débitos</th><th>Créditos</th><th>Saldo líquido devedor</th></tr></thead><tbody>{financeTrialBalance.accounts.map(account=><tr key={account.accountId}><td>{account.code} · {account.name}</td><td>{account.accountType}</td><td>{account.currency}</td><td>{formatLedgerAmount(account.totalDebits,account.currency)}</td><td>{formatLedgerAmount(account.totalCredits,account.currency)}</td><td>{formatLedgerAmount(account.netDebit,account.currency)}</td></tr>)}</tbody></table></div></section>}
        <div className="live-data-grid"><section className="live-panel"><div className="live-panel-title"><h3>Plano de contas</h3><span>{financeAccounts.length}</span></div>{financeAccounts.length ? <ul className="live-list">{financeAccounts.map(account=><li key={account.id}><div><strong>{account.code} · {account.name}</strong><small>{account.accountType} · {account.currency}</small><small>{financeBalances[account.id] ? "Saldo líquido devedor: " + formatLedgerAmount(financeBalances[account.id].netDebit,account.currency) : "Saldo indisponível"}</small></div><span>{account.active?"Ativa":"Inativa"}</span></li>)}</ul> : <p>Nenhuma conta cadastrada neste workspace.</p>}</section>
        <section className="live-panel"><div className="live-panel-title"><h3>{t("Livro-razão recente", "Recent general ledger")}</h3><div><span>{financeJournals.length}</span> <button type="button" className="secondary-button" disabled={!financeJournals.length} onClick={()=>downloadCsv(exportName("kovian-lancamentos"),["Data","Descrição","Moeda","Status","Chave de idempotência","ID"],financeJournals.map(journal=>[journal.occurredAt,journal.description,journal.currency,journal.status,journal.idempotencyKey,journal.id]))}>Exportar CSV</button></div></div>{financeJournals.length ? <ul className="live-list">{financeJournals.map(journal=><li key={journal.id}><div><strong>{journal.description}</strong><small>{new Date(journal.occurredAt).toLocaleString(locale,{dateStyle:"short",timeStyle:"short"})} · {journal.currency} · chave {journal.idempotencyKey}</small></div><div><span>{journal.status}</span><button type="button" className="secondary-button" disabled={financeJournalDetailLoading===journal.id} onClick={()=>void toggleFinanceJournalDetails(journal.id)}>{financeJournalDetailLoading===journal.id?"Carregando…":financeJournalDetails[journal.id]?"Ocultar partidas":"Ver partidas"}</button>{journal.status==="POSTED"&&["OWNER","ADMIN","MANAGER"].includes(selected?.role??"")&&<button type="button" className="secondary-button" disabled={saving} onClick={()=>{setJournalToCorrect(journal.id);setCorrectionReason("");}}>{t("Corrigir", "Correct")}</button>}</div>{financeJournalDetails[journal.id]&&<div className="live-journal-lines"><strong>Partidas contábeis</strong><ul className="live-list">{financeJournalDetails[journal.id].lines.map((line,index)=><li key={line.accountId+":"+line.direction+":"+index}><div><strong>{line.accountCode} · {line.accountName}</strong><small>{line.direction==="DEBIT"?"Débito":"Crédito"}{line.memo?" · "+line.memo:""}</small></div><span>{formatLedgerAmount(line.amount,journal.currency)}</span></li>)}</ul>{financeJournalDetails[journal.id].reversesJournalId&&<small>Entrada inversa de {financeJournalDetails[journal.id].reversesJournalId}</small>}{financeJournalDetails[journal.id].reversedByJournalId&&<small>Corrigido por {financeJournalDetails[journal.id].reversedByJournalId}</small>}</div>}{journalToCorrect===journal.id&&<form className="live-inline-form" onSubmit={submitJournalCorrection}><label>Motivo da correção<input maxLength={500} value={correctionReason} onChange={event=>setCorrectionReason(event.target.value)} placeholder="Ex.: valor lançado incorretamente"/></label><button className="primary-button" disabled={saving}>{t("Confirmar entrada inversa", "Confirm reversal entry")}</button><button type="button" className="secondary-button" onClick={()=>setJournalToCorrect(null)}>{t("Cancelar", "Cancel")}</button></form>}</li>)}</ul> : <p>Nenhum lançamento contábil registrado.</p>}</section></div>
      </>}
    </section>
    <p className="live-footnote">Seu negócio reúne alunos, agenda, serviços e financeiro. Ações externas só acontecem após confirmação.</p>
  </section></main></div></div>);
}
