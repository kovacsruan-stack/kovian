import { useEffect, useState, type FormEvent } from "react";
import {
  AlertCircle,
  ArrowLeft,
  CheckCircle2,
  Eye,
  EyeOff,
  Globe2,
  HelpCircle,
  KeyRound,
  Loader2,
  Lock,
  ShieldAlert,
  ShieldCheck,
} from "lucide-react";
import { KovianLogo } from "./components/KovianLogo";
import {
  bootstrapPlatformAdmin,
  getPlatformAdminBootstrapStatus,
  getPlatformAdminMe,
  KovianApiError,
  loginPlatformAdmin,
  type PlatformAdminSessionResponse,
} from "./lib/api";
import { useKovianLanguage } from "./lib/i18n";

export const PLATFORM_ADMIN_SESSION_STORAGE_KEY = "kovian:platform-admin-session";
export const PRIMARY_PLATFORM_ADMIN_EMAIL = "kovacsruan@gmail.com";
export const AUTHORIZED_PLATFORM_ADMIN_EMAILS = [PRIMARY_PLATFORM_ADMIN_EMAIL] as const;

export function isAuthorizedPlatformAdminEmail(email: string | null | undefined): boolean {
  if (!email) return false;
  const normalized = email.trim().toLowerCase();
  return (AUTHORIZED_PLATFORM_ADMIN_EMAILS as readonly string[]).includes(normalized);
}

export function readStoredPlatformAdminSession(): PlatformAdminSessionResponse | null {
  try {
    const raw = window.sessionStorage.getItem(PLATFORM_ADMIN_SESSION_STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as Partial<PlatformAdminSessionResponse>;
    if (
      typeof parsed?.token !== "string" ||
      !parsed.token.trim() ||
      typeof parsed?.expiresAt !== "string" ||
      !parsed?.admin ||
      parsed.admin.role !== "PLATFORM_ADMIN"
    ) {
      window.sessionStorage.removeItem(PLATFORM_ADMIN_SESSION_STORAGE_KEY);
      return null;
    }
    if (Number.isFinite(Date.parse(parsed.expiresAt)) && Date.parse(parsed.expiresAt) <= Date.now()) {
      window.sessionStorage.removeItem(PLATFORM_ADMIN_SESSION_STORAGE_KEY);
      return null;
    }
    return parsed as PlatformAdminSessionResponse;
  } catch {
    return null;
  }
}

export function savePlatformAdminSession(session: PlatformAdminSessionResponse): void {
  try {
    window.sessionStorage.setItem(PLATFORM_ADMIN_SESSION_STORAGE_KEY, JSON.stringify(session));
  } catch {
    // Session storage may be blocked in restricted contexts.
  }
}

export function clearPlatformAdminSession(): void {
  try {
    window.sessionStorage.removeItem(PLATFORM_ADMIN_SESSION_STORAGE_KEY);
  } catch {
    // Ignore storage cleanup errors.
  }
}

type PlatformAdminLoginPageProps = {
  apiBaseUrl?: string;
  onNavigate: (path: string) => void;
  onAuthenticated?: (session: PlatformAdminSessionResponse) => void;
};

export function PlatformAdminLoginPage({
  apiBaseUrl,
  onNavigate,
  onAuthenticated,
}: PlatformAdminLoginPageProps) {
  const { t } = useKovianLanguage();
  const [mode, setMode] = useState<"login" | "bootstrap">("login");
  const [email, setEmail] = useState(PRIMARY_PLATFORM_ADMIN_EMAIL);
  const [password, setPassword] = useState("");
  const [displayName, setDisplayName] = useState("Ruan Kovacs");
  const [bootstrapToken, setBootstrapToken] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [showRecoveryInfo, setShowRecoveryInfo] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState("");
  const [statusMessage, setStatusMessage] = useState("");
  const [bootstrapAvailable, setBootstrapAvailable] = useState(false);
  const [bootstrapTokenRequired, setBootstrapTokenRequired] = useState(false);
  const [platformInitialized, setPlatformInitialized] = useState<boolean | null>(null);
  const [backendUnavailableMessage, setBackendUnavailableMessage] = useState("");

  useEffect(() => {
    let cancelled = false;
    const existing = readStoredPlatformAdminSession();
    void getPlatformAdminBootstrapStatus({ baseUrl: apiBaseUrl })
      .then(async (status) => {
        if (cancelled) return;
        setBackendUnavailableMessage("");
        setPlatformInitialized(status.initialized);
        setBootstrapAvailable(status.bootstrapAvailable);
        setBootstrapTokenRequired(Boolean(status.bootstrapTokenRequired));
        if (status.authorizedBootstrapEmail) {
          setEmail((prev) => prev || status.authorizedBootstrapEmail!);
        }
        if (status.authorizedBootstrapDisplayName) {
          setDisplayName((prev) => prev || status.authorizedBootstrapDisplayName!);
        }
        if (!status.initialized) {
          if (existing) {
            clearPlatformAdminSession();
          }
          if (status.bootstrapAvailable) {
            setMode("bootstrap");
          }
          return;
        }
        if (existing) {
          try {
            await getPlatformAdminMe({ baseUrl: apiBaseUrl, adminToken: existing.token });
            if (!cancelled) {
              onNavigate("/admin");
            }
          } catch {
            clearPlatformAdminSession();
          }
        }
      })
      .catch((error) => {
        if (!cancelled) {
          setPlatformInitialized(null);
          setBackendUnavailableMessage(
            error instanceof Error && error.message
              ? error.message
              : t(
                  "A API administrativa (porta 8080) ou o banco PostgreSQL não está acessível no momento.",
                  "The administrative API (port 8080) or PostgreSQL database is not reachable right now.",
                ),
          );
        }
      });
    return () => {
      cancelled = true;
    };
  }, [apiBaseUrl, onNavigate, t]);

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setErrorMessage("");
    setStatusMessage("");
    setSubmitting(true);
    try {
      let session: PlatformAdminSessionResponse;
      if (mode === "bootstrap") {
        session = await bootstrapPlatformAdmin(
          {
            bootstrapToken: bootstrapToken.trim(),
            email: email.trim(),
            displayName: displayName.trim(),
            password,
          },
          { baseUrl: apiBaseUrl },
        );
      } else {
        session = await loginPlatformAdmin(
          {
            email: email.trim(),
            password,
          },
          { baseUrl: apiBaseUrl },
        );
      }
      savePlatformAdminSession(session);
      setStatusMessage(
        t(
          "Autenticação administrativa confirmada. Redirecionando para o painel global...",
          "Platform administrator authenticated. Redirecting to the global control plane...",
        ),
      );
      onAuthenticated?.(session);
      onNavigate("/admin");
    } catch (error) {
      if (error instanceof KovianApiError) {
        setErrorMessage(error.message);
      } else if (error instanceof Error) {
        setErrorMessage(error.message);
      } else {
        setErrorMessage(
          t(
            "Não foi possível concluir a autenticação administrativa.",
            "Could not complete platform administrator authentication.",
          ),
        );
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="auth-split-wrapper">
      <div className="auth-split-container">
        {/* Left Column: Access & Form */}
        <section
          className="auth-split-form-col"
          aria-label={t("Autenticação do Administrador da Plataforma", "Platform Administrator Sign-In")}
        >
          <div className="auth-split-form-inner">
            {/* Mobile Brand Banner */}
            <div className="auth-split-mobile-banner">
              <div style={{ display: "flex", alignItems: "center", gap: "10px" }}>
                <KovianLogo size={28} />
                <strong>KOVIAN</strong>
              </div>
              <span>Console Global</span>
            </div>

            {/* Top Navigation Bar */}
            <div className="auth-split-topbar">
              <button
                type="button"
                className="auth-split-back-btn"
                onClick={() => onNavigate("/login")}
                title={t("Portal de Empresas", "Company Portal")}
              >
                <ArrowLeft size={14} />
                <span>{t("Portal de Empresas", "Company Portal")}</span>
              </button>

              <div className="auth-split-brand-header">
                <KovianLogo size={32} />
                <strong>KOVIAN</strong>
              </div>
            </div>

            {/* Eyebrow badge */}
            <div>
              <span className="auth-split-eyebrow">
                <ShieldCheck size={13} />
                {t("ACESSO EXCLUSIVO · PLATFORM_ADMIN", "RESTRICTED ACCESS · PLATFORM_ADMIN")}
              </span>
            </div>

            {/* Title & Subtitle */}
            <h1 className="auth-split-title">
              {mode === "bootstrap"
                ? t("Provisionamento do Primeiro Administrador", "Initial Platform Administrator Setup")
                : t("Console Administrativo da Plataforma", "Platform Administration Console")}
            </h1>
            <p className="auth-split-subtitle">
              {t(
                "Ambiente isolado para operação e governança global da plataforma KOVIAN. Contas de empresas e clientes não possuem permissão neste console.",
                "Isolated control plane for global KOVIAN platform operations. Tenant workspace accounts and customer accounts are not permitted here.",
              )}
            </p>

            {/* Mode Selector Tabs (when bootstrap is available) */}
            {bootstrapAvailable && (
              <div
                className="auth-split-tabs"
                style={{ gridTemplateColumns: "1fr 1fr" }}
                role="tablist"
                aria-label={t("Modo de autenticação administrativa", "Administrative authentication mode")}
              >
                <button
                  type="button"
                  role="tab"
                  aria-selected={mode === "login"}
                  className={`auth-split-tab-btn ${mode === "login" ? "active" : ""}`}
                  onClick={() => {
                    setMode("login");
                    setErrorMessage("");
                  }}
                >
                  <Lock size={14} />
                  <span>{t("Login Administrativo", "Admin Sign-In")}</span>
                </button>
                <button
                  type="button"
                  role="tab"
                  aria-selected={mode === "bootstrap"}
                  className={`auth-split-tab-btn ${mode === "bootstrap" ? "active" : ""}`}
                  onClick={() => {
                    setMode("bootstrap");
                    setErrorMessage("");
                  }}
                >
                  <KeyRound size={14} />
                  <span>{t("Provisionamento Inicial", "Initial Bootstrap")}</span>
                </button>
              </div>
            )}

            {/* Alerts & Notices */}
            {backendUnavailableMessage && (
              <div className="auth-split-alert auth-split-alert-warning" role="status">
                <ShieldAlert size={16} style={{ flexShrink: 0, marginTop: "1px" }} />
                <span>{backendUnavailableMessage}</span>
              </div>
            )}

            {platformInitialized === false && !bootstrapAvailable && (
              <div className="auth-split-alert auth-split-alert-warning" role="status">
                <ShieldAlert size={16} style={{ flexShrink: 0, marginTop: "1px" }} />
                <span>
                  {t(
                    "Nenhum administrador global foi provisionado ainda. Defina KOVIAN_PLATFORM_ADMIN_BOOTSTRAP_TOKEN no servidor e execute scripts/provision-platform-admin.ps1.",
                    "No global administrator has been provisioned yet. Set KOVIAN_PLATFORM_ADMIN_BOOTSTRAP_TOKEN on the server and run scripts/provision-platform-admin.ps1.",
                  )}
                </span>
              </div>
            )}

            {errorMessage && (
              <div className="auth-split-alert auth-split-alert-error" role="alert">
                <AlertCircle size={16} style={{ flexShrink: 0, marginTop: "1px" }} />
                <span>{errorMessage}</span>
              </div>
            )}

            {statusMessage && (
              <div className="auth-split-alert auth-split-alert-success" role="status">
                <CheckCircle2 size={16} style={{ flexShrink: 0, marginTop: "1px" }} />
                <span>{statusMessage}</span>
              </div>
            )}

            {/* Administrator Form */}
            <form onSubmit={handleSubmit} style={{ display: "grid", gap: "16px" }}>
              {mode === "bootstrap" && (
                <>
                  {bootstrapTokenRequired && (
                    <div className="auth-split-field" style={{ margin: 0 }}>
                      <label htmlFor="platform-admin-bootstrap-token" className="auth-split-label">
                        {t("Token de Provisionamento do Servidor", "Server Bootstrap Token")}
                      </label>
                      <input
                        id="platform-admin-bootstrap-token"
                        type="password"
                        required
                        autoComplete="off"
                        value={bootstrapToken}
                        onChange={(e) => setBootstrapToken(e.target.value)}
                        placeholder="KOVIAN_PLATFORM_ADMIN_BOOTSTRAP_TOKEN"
                        className="auth-split-input"
                      />
                    </div>
                  )}

                  <div className="auth-split-field" style={{ margin: 0 }}>
                    <label htmlFor="platform-admin-display-name" className="auth-split-label">
                      {t("Nome do Administrador", "Administrator Name")}
                    </label>
                    <input
                      id="platform-admin-display-name"
                      type="text"
                      required
                      minLength={2}
                      maxLength={180}
                      value={displayName}
                      onChange={(e) => setDisplayName(e.target.value)}
                      placeholder={t("Ex.: Ruan Kovacs", "e.g., Ruan Kovacs")}
                      className="auth-split-input"
                    />
                  </div>
                </>
              )}

              <div className="auth-split-field" style={{ margin: 0 }}>
                <label htmlFor="platform-admin-email" className="auth-split-label">
                  {t("E-mail Administrativo", "Administrator Email")}
                </label>
                <input
                  id="platform-admin-email"
                  type="email"
                  required
                  autoComplete="username"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="admin@kovian.app"
                  className="auth-split-input"
                />
              </div>

              <div className="auth-split-field" style={{ margin: 0 }}>
                <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", marginBottom: "6px" }}>
                  <label htmlFor="platform-admin-password" className="auth-split-label">
                    {t("Senha", "Password")}
                  </label>
                </div>
                <div className="auth-split-password-container">
                  <input
                    id="platform-admin-password"
                    type={showPassword ? "text" : "password"}
                    required
                    minLength={mode === "bootstrap" ? 12 : 1}
                    autoComplete={mode === "bootstrap" ? "new-password" : "current-password"}
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    placeholder={
                      mode === "bootstrap"
                        ? t(
                            "Mínimo 12 caracteres (maiúscula, minúscula, número e símbolo)",
                            "Min. 12 chars (upper, lower, digit, symbol)",
                          )
                        : t("Sua senha administrativa", "Your administrator password")
                    }
                    className="auth-split-input"
                  />
                  <button
                    type="button"
                    className="auth-split-password-toggle"
                    aria-label={
                      showPassword
                        ? t("Ocultar senha", "Hide password")
                        : t("Mostrar senha", "Show password")
                    }
                    onClick={() => setShowPassword((prev) => !prev)}
                  >
                    {showPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                  </button>
                </div>
              </div>

              <button
                type="submit"
                disabled={submitting}
                className="auth-split-teal-btn"
                style={{ marginTop: "4px" }}
              >
                {submitting ? (
                  <>
                    <Loader2 size={16} className="spin" />
                    <span>{t("Validando credenciais...", "Verifying credentials...")}</span>
                  </>
                ) : mode === "bootstrap" ? (
                  <>
                    <KeyRound size={16} />
                    <span>{t("Provisionar Primeiro Administrador", "Provision Initial Administrator")}</span>
                  </>
                ) : (
                  <>
                    <Lock size={16} />
                    <span>{t("Acessar Painel Administrativo", "Sign In to Admin Console")}</span>
                  </>
                )}
              </button>
            </form>

            {/* Access Recovery & Security Accordion */}
            <div style={{ marginTop: "20px", paddingTop: "14px", borderTop: "1px solid #f1f5f9" }}>
              <button
                type="button"
                onClick={() => setShowRecoveryInfo((prev) => !prev)}
                aria-expanded={showRecoveryInfo}
                className="auth-split-link"
                style={{ background: "transparent", border: 0, cursor: "pointer", padding: 0 }}
              >
                <HelpCircle size={14} />
                <span>{t("Recuperação de acesso e provisionamento seguro", "Access recovery and secure provisioning")}</span>
              </button>

              {showRecoveryInfo && (
                <div className="auth-split-alert auth-split-alert-info" style={{ marginTop: "10px", fontSize: "11.5px", lineHeight: "1.55" }}>
                  <div>
                    <strong style={{ display: "block", color: "#0f172a", marginBottom: "4px" }}>
                      {t("Política de Segurança para Recuperação de Senha", "Password Recovery Security Policy")}
                    </strong>
                    {t(
                      "Por segurança, o console global PLATFORM_ADMIN não expõe redefinição pública sem verificação. Caso perca sua senha, solicite a rotação a outro administrador ativo em /admin (aba Usuários Administrativos) ou utilize o procedimento operacional autenticado no servidor.",
                      "For security, the global PLATFORM_ADMIN console does not expose unverified public password resets. If you lose your password, request rotation from another active administrator in /admin (Admin Users tab) or use the authenticated server operational procedure.",
                    )}
                  </div>
                </div>
              )}
            </div>

            {/* Secondary Navigation Links */}
            <div className="auth-split-secondary-links">
              <a
                href="/login"
                onClick={(e) => {
                  e.preventDefault();
                  onNavigate("/login");
                }}
                className="auth-split-link"
              >
                <ArrowLeft size={13} />
                <span>{t("Acesso das Empresas e Estabelecimentos (/login)", "Company and Workspace Sign-In (/login)")}</span>
              </a>

              <a
                href="/"
                onClick={(e) => {
                  e.preventDefault();
                  onNavigate("/");
                }}
                className="auth-split-link"
              >
                <Globe2 size={13} />
                <span>{t("Voltar ao site público do KOVIAN", "Return to KOVIAN public site")}</span>
              </a>
            </div>
          </div>
        </section>

        {/* Right Column: Premium Petrol Green Brand Panel */}
        <aside className="auth-brand-col" aria-label={t("Painel de Governança KOVIAN", "KOVIAN Governance Panel")}>
          {/* Subtle Geometric Watermark */}
          <svg className="auth-brand-watermark" viewBox="0 0 512 512" fill="none" aria-hidden="true">
            <circle cx="256" cy="256" r="230" stroke="#ffffff" strokeWidth="2" strokeDasharray="12 12" />
            <circle cx="256" cy="256" r="170" stroke="#ffffff" strokeWidth="1.5" />
            <circle cx="256" cy="256" r="110" stroke="#ffffff" strokeWidth="1" strokeDasharray="6 6" />
            <rect x="180" y="140" width="45" height="232" rx="12" fill="#ffffff" />
            <path d="M 220 280 L 320 160 C 326 153 336 153 346 153 L 350 153 C 356 153 358 160 354 166 L 254 286 Z" fill="#ffffff" />
            <path d="M 245 260 L 328 358 C 333 364 341 366 350 366 L 360 366 C 366 366 368 360 364 354 L 285 250 Z" fill="#ffffff" />
          </svg>

          {/* Top Brand Header */}
          <div className="auth-brand-header">
            <KovianLogo size={42} />
            <div>
              <strong style={{ display: "block", fontSize: "18px", letterSpacing: "0.12em", color: "#ffffff" }}>
                KOVIAN
              </strong>
              <span style={{ fontSize: "10.5px", color: "#5eead4", fontWeight: 700, letterSpacing: "0.1em" }}>
                GLOBAL PLATFORM CONTROL
              </span>
            </div>
          </div>

          {/* Center Brand Message */}
          <div className="auth-brand-content">
            <div className="auth-brand-tagline-kicker">
              <span>KOVIAN · GOVERNANÇA E CONTROLE GLOBAL</span>
            </div>

            <h2 className="auth-brand-headline">
              Supervisão integral.
              <br />
              Controle absoluto.
              <br />
              Operação em escala.
            </h2>

            <p className="auth-brand-description">
              Console exclusivo para gestão centralizada de estabelecimentos (tenants), catálogo de planos comerciais,
              auditoria imutável de eventos e métricas de infraestrutura em tempo real.
            </p>

            <div className="auth-brand-tags">
              <span className="auth-brand-tag">Controle Multi-Tenant</span>
              <span className="auth-brand-tag">Planos &amp; Faturamento</span>
              <span className="auth-brand-tag">Trilha de Auditoria</span>
              <span className="auth-brand-tag">Alta Disponibilidade</span>
            </div>
          </div>

          {/* Bottom Brand Footer */}
          <div className="auth-brand-footer">
            <span>© 2026 KOVIAN · Plataforma de Gestão</span>
            <span>Console Administrativo Restrito</span>
          </div>
        </aside>
      </div>
    </div>
  );
}
