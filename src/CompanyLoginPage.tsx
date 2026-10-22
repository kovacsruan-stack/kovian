import { useState, type FormEvent } from "react";
import {
  ArrowLeft,
  CheckCircle2,
  ChevronRight,
  Eye,
  EyeOff,
  Globe2,
  Lock,
  Mail,
  ShieldCheck,
  Sparkles,
  UserCheck,
} from "lucide-react";
import { KovianLogo } from "./components/KovianLogo";
import { useKovianLanguage } from "./lib/i18n";
import { loginPlatformAdmin, KovianApiError } from "./lib/api";
import { savePlatformAdminSession } from "./lib/platformAdminSession";

type CompanyLoginPageProps = {
  onNavigate: (path: string) => void;
  oidcConfigured?: boolean;
  onOidcLogin?: () => void;
};

export function CompanyLoginPage({ onNavigate, oidcConfigured = false, onOidcLogin }: CompanyLoginPageProps) {
  const { t } = useKovianLanguage();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [isRegisterMode, setIsRegisterMode] = useState(false);
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState("");
  const [statusMessage, setStatusMessage] = useState("");


  const handleLogin = async (e: FormEvent) => {
    e.preventDefault();
    setErrorMessage("");
    setStatusMessage("");
    setLoading(true);

    const cleanEmail = email.trim().toLowerCase();

    // Platform administration has its own server-verified session flow.
    if (cleanEmail === "kovacsruan@gmail.com") {
      try {
        const resp = await loginPlatformAdmin({ email: cleanEmail, password });
        savePlatformAdminSession(resp);
        setStatusMessage(
          t(
            "Acesso de Administrador da Plataforma confirmado. Abrindo painel global...",
            "Platform Administrator authorized. Opening global admin dashboard...",
          ),
        );
        window.setTimeout(() => onNavigate("/admin"), 350);
      } catch (err) {
        if (err instanceof KovianApiError) {
          if (err.status === 401) {
            setErrorMessage(t("E-mail ou senha administrativa incorretos. Verifique suas credenciais.", "Invalid administrator email or password."));
          } else if (err.status === 429) {
            setErrorMessage(t("Muitas tentativas de autentica??o administrativa. Aguarde antes de tentar novamente.", "Too many admin authentication attempts. Please wait before trying again."));
          } else if (err.status === 503 || err.status === 502 || err.status === 0) {
            setErrorMessage(t("Servi?o administrativo indispon?vel. Verifique a API e o banco de dados.", "Admin service unavailable. Check the API and database."));
          } else {
            setErrorMessage(err.message);
          }
        } else {
          setErrorMessage(err instanceof Error ? err.message : t("N?o foi poss?vel autenticar o administrador.", "Administrator authentication failed."));
        }
      } finally {
        setLoading(false);
      }
      return;
    }

    // Until the server-backed account flow is fully deployed, preserve access to
    // the browser-local workspace that existing users were already using.
    // This does not claim server authentication and never sends the password anywhere.
    if (!oidcConfigured) {
      const isRuanWorkspace = cleanEmail === "ruannpersonal@gmail.com";
      if (isRuanWorkspace) {
        const userProfile = {
          name: "Ruan Kovacs",
          email: cleanEmail,
          workspace: "ruan-kovacs-team",
          businessName: "Team Ruan Kovacs",
          businessType: "FITNESS",
          planCode: "BUSINESS" as const,
          authenticatedAt: new Date().toISOString(),
          accessMode: "LOCAL_RECOVERY" as const,
        };
        try {
          sessionStorage.setItem("kovian_active_role", "OWNER");
          sessionStorage.setItem("kovian_user_profile", JSON.stringify(userProfile));
        } catch {
          // /demo can still load its localStorage data if sessionStorage is unavailable.
        }
        setStatusMessage(t(
          "Abrindo seus dados salvos neste navegador...",
          "Opening the data saved in this browser...",
        ));
        setLoading(false);
        window.setTimeout(() => onNavigate("/demo"), 250);
        return;
      }

      setLoading(false);
      setErrorMessage(t(
        "O login real ainda est? sendo configurado. Para proteger seus dados, o acesso tempor?rio est? limitado ? conta que j? usava este painel.",
        "Real sign-in is still being configured. To protect your data, temporary access is limited to the account that previously used this dashboard.",
      ));
      return;
    }

    setLoading(false);
    if (onOidcLogin) {
      onOidcLogin();
      return;
    }
    setErrorMessage(t(
      "N?o foi poss?vel iniciar o login seguro. Tente novamente em instantes.",
      "Secure sign-in could not be started. Please try again shortly.",
    ));
  };



  return (
    <div className="auth-split-wrapper">
      <div className="auth-split-container">
        {/* Left Column: Minimalist Access & Form */}
        <section className="auth-split-form-col" aria-label={t("Acesso ao KOVIAN", "KOVIAN Sign-In")}>
          <div className="auth-split-form-inner">
            {/* Mobile Brand Banner */}
            <div className="auth-split-mobile-banner">
              <div style={{ display: "flex", alignItems: "center", gap: "10px" }}>
                <KovianLogo size={28} />
                <strong>KOVIAN</strong>
              </div>
              <span>Plataforma de Gestão</span>
            </div>

            {/* Top Navigation Bar */}
            <div className="auth-split-topbar">
              <button
                type="button"
                className="auth-split-back-btn"
                onClick={() => onNavigate("/")}
                title={t("Voltar ao Início", "Back to Home")}
              >
                <ArrowLeft size={14} />
                <span>{t("Voltar ao Início", "Back to Home")}</span>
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
                {isRegisterMode
                  ? t("NOVA EMPRESA · CADASTRO SIMPLIFICADO", "NEW BUSINESS · QUICK SIGNUP")
                  : t("ACESSO UNIFICADO · KOVIAN", "UNIFIED ACCESS · KOVIAN")}
              </span>
            </div>

            {/* Title & Subtitle */}
            <h1 className="auth-split-title">
              {isRegisterMode
                ? t("Cadastrar Nova Empresa", "Register New Company")
                : t("Acesse sua Conta", "Sign In to Your Account")}
            </h1>
            <p className="auth-split-subtitle">
              {isRegisterMode
                ? t(
                    "Crie o workspace da sua empresa em segundos e acerte a gestão da sua equipe e atendimentos.",
                    "Create your company workspace in seconds and streamline team and service management.",
                  )
                : t(
                    "Entre com seu e-mail e senha. O sistema reconhece automaticamente seu nível de acesso.",
                    "Sign in with your email and password. Your role and workspace are resolved automatically.",
                  )}
            </p>

            {/* Success Notice */}
            {statusMessage && (
              <div className="auth-split-alert auth-split-alert-success" role="status">
                <CheckCircle2 size={16} style={{ flexShrink: 0, marginTop: "1px" }} />
                <span>{statusMessage}</span>
              </div>
            )}

            {/* Error Notice */}
            {errorMessage && (
              <div className="auth-split-alert" role="alert" style={{ background: "#fef2f2", color: "#991b1b", border: "1px solid #fecaca" }}>
                <span>{errorMessage}</span>
              </div>
            )}

            {/* DIRECT UNIFIED LOGIN FORM (Email + Password only) */}
            {!isRegisterMode && (
              <form onSubmit={handleLogin} style={{ display: "grid", gap: "16px" }}>
                <div className="auth-split-field">
                  <label htmlFor="login-email" className="auth-split-label">
                    {t("E-mail", "Email")}
                  </label>
                  <div style={{ position: "relative" }}>
                    <input
                      id="login-email"
                      type="email"
                      required
                      value={email}
                      onChange={(e) => setEmail(e.target.value)}
                      placeholder="seu@email.com"
                      className="auth-split-input"
                    />
                    <Mail size={16} style={{ position: "absolute", right: 12, top: "50%", transform: "translateY(-50%)", color: "#94a3b8" }} />
                  </div>
                </div>

                <div className="auth-split-field">
                  <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", marginBottom: "6px" }}>
                    <label htmlFor="login-password" className="auth-split-label" style={{ margin: 0 }}>
                      {t("Senha", "Password")}
                    </label>
                  </div>
                  <div className="auth-split-password-container">
                    <input
                      id="login-password"
                      type={showPassword ? "text" : "password"}
                      required
                      value={password}
                      onChange={(e) => setPassword(e.target.value)}
                      placeholder={t("Sua senha secreta", "Your password")}
                      className="auth-split-input"
                    />
                    <button
                      type="button"
                      className="auth-split-password-toggle"
                      aria-label={showPassword ? t("Ocultar senha", "Hide password") : t("Mostrar senha", "Show password")}
                      onClick={() => setShowPassword((prev) => !prev)}
                    >
                      {showPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                    </button>
                  </div>
                </div>

                <button
                  type="submit"
                  disabled={loading || !email.trim() || !password}
                  className="auth-split-teal-btn"
                  style={{ marginTop: "4px" }}
                >
                  <Lock size={15} />
                  <span>{loading ? t("Autenticando…", "Signing in…") : email.trim().toLowerCase() === "kovacsruan@gmail.com" ? t("Entrar como administrador", "Sign in as administrator") : t("Entrar com conta real", "Sign in to real account")}</span>
                  <ChevronRight size={16} />
                </button>

                {/* SSO if configured */}
                {oidcConfigured && onOidcLogin && (
                  <button
                    type="button"
                    onClick={onOidcLogin}
                    className="secondary-button"
                    style={{ width: "100%", justifyContent: "center", minHeight: "42px" }}
                  >
                    <span>{t("Conectar via SSO Corporativo", "Sign In via Corporate SSO")}</span>
                  </button>
                )}

                <div style={{ textAlign: "center", marginTop: "10px", fontSize: "13px", color: "#64748b" }}>
                  <span>{t("Não tem uma conta empresarial?", "Don't have a business account?")} </span>
                  <button
                    type="button"
                    onClick={() => {
                      setIsRegisterMode(true);
                      setErrorMessage("");
                      setStatusMessage("");
                    }}
                    style={{ background: "none", border: "none", color: "#008F78", fontWeight: 700, cursor: "pointer", padding: 0 }}
                  >
                    {t("Cadastrar empresa", "Register your company")}
                  </button>
                </div>
              </form>
            )}

            {/* Real company setup requires verified identity; never create a browser-only owner. */}
            {isRegisterMode && (
              <div style={{ display: "grid", gap: "14px" }}>
                <div className="auth-split-alert auth-split-alert-info" role="note" style={{ margin: 0 }}>
                  <UserCheck size={16} style={{ flexShrink: 0, marginTop: "1px", color: "#008F78" }} />
                  <span>
                    {t(
                      "Para criar a empresa principal, primeiro entre com sua identidade verificada. Depois do login, voc? poder? criar o workspace e configurar os dados da empresa. Nenhuma conta ser? criada apenas neste navegador.",
                      "To create your primary company, first sign in with your verified identity. After signing in, you can create a workspace and configure your business. No account will be created only in this browser.",
                    )}
                  </span>
                </div>
                {oidcConfigured && onOidcLogin ? (
                  <button type="button" className="auth-split-teal-btn" onClick={onOidcLogin}>
                    <ShieldCheck size={15} />
                    <span>{t("Entrar e configurar minha empresa", "Sign in and set up my company")}</span>
                    <ChevronRight size={16} />
                  </button>
                ) : (
                  <p className="auth-split-alert" role="alert" style={{ margin: 0 }}>
                    {t(
                      "O login real ainda n?o est? configurado neste ambiente. A autentica??o OIDC e a API precisam ser habilitadas antes de criar sua conta principal.",
                      "Real sign-in is not configured in this environment. OIDC authentication and the API must be enabled before creating your primary account.",
                    )}
                  </p>
                )}
                <button
                  type="button"
                  className="secondary-button"
                  style={{ width: "100%", justifyContent: "center", minHeight: "42px" }}
                  onClick={() => { setIsRegisterMode(false); setErrorMessage(""); setStatusMessage(""); }}
                >
                  {t("Voltar ao login", "Back to sign in")}
                </button>
              </div>
            )}

            {/* Client Portal Notice Card */}
            <div className="auth-split-footer-card">
              <div>
                <strong style={{ display: "block", fontSize: "12.5px", color: "#0f172a", marginBottom: "2px" }}>
                  {t("É cliente ou aluno de um profissional?", "Are you a client or student?")}
                </strong>
                <span style={{ fontSize: "11.5px", color: "#64748b" }}>
                  {t("Consulte seus horários agendados e créditos de reposição.", "Check your booked appointments and make-up credits.")}
                </span>
              </div>
              <button
                type="button"
                onClick={() => onNavigate("/cliente")}
                className="auth-split-back-btn"
                style={{ background: "#008F78", color: "#ffffff", borderColor: "#008F78", whiteSpace: "nowrap" }}
              >
                {t("Área do Cliente", "Client Portal")}
              </button>
            </div>

            {/* Secondary Navigation Links */}
            <div className="auth-split-secondary-links">
              <a
                href="/admin/login"
                onClick={(e) => {
                  e.preventDefault();
                  onNavigate("/admin/login");
                }}
                className="auth-split-link"
              >
                <ShieldCheck size={14} style={{ color: "#008F78" }} />
                <span>{t("Acesso Administrativo da Plataforma (KOVIAN Admin)", "Platform Administrator Access (KOVIAN Admin)")}</span>
              </a>

              <a
                href="/cliente"
                onClick={(e) => {
                  e.preventDefault();
                  onNavigate("/cliente");
                }}
                className="auth-split-link"
              >
                <UserCheck size={14} style={{ color: "#008F78" }} />
                <span>{t("Acesso do Cliente (Área do Cliente)", "Customer Portal Access")}</span>
              </a>
            </div>
          </div>
        </section>

        {/* Right Column: Premium Green Brand Panel */}
        <aside className="auth-brand-col" aria-label={t("Painel de Marca KOVIAN", "KOVIAN Brand Panel")}>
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
            <strong>KOVIAN</strong>
          </div>

          {/* Center Brand Message */}
          <div className="auth-brand-content">
            <div className="auth-brand-tagline-kicker">
              <span>KOVIAN · PLATAFORMA DE GESTÃO</span>
            </div>

            <h2 className="auth-brand-headline">
              Gestão inteligente.
              <br />
              Rotina organizada.
              <br />
              Negócios em evolução.
            </h2>

            <p className="auth-brand-description">
              Organize sua operação, acompanhe seus alunos e clientes e tenha mais clareza para crescer.
              Estrutura profissional para estabelecimentos e profissionais que valorizam eficiência e controle.
            </p>

            <div className="auth-brand-tags">
              <span className="auth-brand-tag">Gestão de alunos</span>
              <span className="auth-brand-tag">Agenda e turmas</span>
              <span className="auth-brand-tag">Controle financeiro</span>
              <span className="auth-brand-tag">Portal do cliente</span>
            </div>
          </div>

          {/* Bottom Brand Footer */}
          <div className="auth-brand-footer">
            <span>&copy; {new Date().getFullYear()} KOVIAN · Todos os direitos reservados</span>
            <span>Segurança e Isolamento por Workspace</span>
          </div>
        </aside>
      </div>
    </div>
  );
}
