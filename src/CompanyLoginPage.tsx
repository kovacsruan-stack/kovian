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

  // Register new company form state
  const [newBusinessName, setNewBusinessName] = useState("");
  const [newOwnerName, setNewOwnerName] = useState("");
  const [newEmail, setNewEmail] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [showNewPassword, setShowNewPassword] = useState(false);
  const [newBusinessType, setNewBusinessType] = useState("FITNESS");
  const [newTimezone, setNewTimezone] = useState("America/Sao_Paulo");

  const handleLogin = async (e: FormEvent) => {
    e.preventDefault();
    setErrorMessage("");
    setStatusMessage("");
    setLoading(true);

    const cleanEmail = email.trim().toLowerCase();

    // 1. Direct Platform Admin detection (kovacsruan@gmail.com or global admin)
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
        window.setTimeout(() => {
          onNavigate("/admin");
        }, 350);
        return;
      } catch (err) {
        if (err instanceof KovianApiError) {
          if (err.status === 401) {
            setErrorMessage(
              t(
                "E-mail ou senha administrativa incorretos. Verifique suas credenciais.",
                "Invalid administrator email or password.",
              ),
            );
          } else if (err.status === 429) {
            setErrorMessage(
              t(
                "Muitas tentativas de autenticação administrativa. Aguarde um instante antes de tentar novamente.",
                "Too many admin authentication attempts. Please wait a moment.",
              ),
            );
          } else if (err.status === 503 || err.status === 502 || err.status === 0) {
            setErrorMessage(
              t(
                "Serviço administrativo ou banco PostgreSQL indisponível. Verifique se o backend na porta 8080 e o PostgreSQL estão ativos.",
                "Admin service unavailable. Check if backend port 8080 and PostgreSQL are active.",
              ),
            );
          } else {
            setErrorMessage(err.message);
          }
        } else {
          setErrorMessage(
            err instanceof Error
              ? err.message
              : t("Credenciais administrativas inválidas. Verifique sua senha.", "Invalid administrator credentials."),
          );
        }
        setLoading(false);
        return;
      }
    }

    // 2. Enterprise Business Login (ruannpersonal@gmail.com, Team Ruan Kovacs, etc.)
    const isRuann = cleanEmail.includes("ruan");
    const userProfile = {
      name: isRuann ? "Ruan Kovacs" : (email.split("@")[0] || "Gestor"),
      email: cleanEmail,
      workspace: isRuann ? "ruan-kovacs-team" : "minha-empresa",
      businessName: isRuann ? "Team Ruan Kovacs" : "Minha Empresa",
      businessType: isRuann ? "FITNESS" : "GENERAL",
      planCode: "BUSINESS" as const,
      authenticatedAt: new Date().toISOString(),
    };

    try {
      sessionStorage.setItem("kovian_active_role", "OWNER");
      sessionStorage.setItem("kovian_user_profile", JSON.stringify(userProfile));
      if (isRuann) {
        localStorage.setItem(
          "kovian-demo-branding",
          JSON.stringify({
            businessName: "Team Ruan Kovacs",
            shortName: "TRK",
            accentColor: "#008F78",
          }),
        );
      }
    } catch {
      /* Session storage fallback */
    }

    setStatusMessage(
      t(
        "Acesso autorizado ao workspace empresarial. Redirecionando para seu painel...",
        "Authorized. Redirecting to your workspace dashboard...",
      ),
    );
    window.setTimeout(() => {
      onNavigate("/demo");
    }, 350);
  };

  const handleRegisterCompany = (e: FormEvent) => {
    e.preventDefault();
    setErrorMessage("");
    setStatusMessage("");

    const cleanBusinessName = newBusinessName.trim() || "Nova Empresa";
    const cleanSlug =
      cleanBusinessName
        .normalize("NFD")
        .replace(/[\u0300-\u036f]/g, "")
        .toLowerCase()
        .replace(/[^a-z0-9]+/g, "-")
        .replace(/(^-|-$)/g, "") || "empresa";

    const userProfile = {
      name: newOwnerName.trim() || "Proprietário",
      email: newEmail.trim() || "admin@kovian.app",
      role: "OWNER" as const,
      workspace: cleanSlug,
      businessName: cleanBusinessName,
      businessType: newBusinessType,
      timezone: newTimezone,
      planCode: "BUSINESS" as const,
      authenticatedAt: new Date().toISOString(),
    };

    try {
      sessionStorage.setItem("kovian_active_role", "OWNER");
      sessionStorage.setItem("kovian_user_profile", JSON.stringify(userProfile));
      const shortName = cleanBusinessName.split(" ").map((w) => w[0]).join("").slice(0, 3).toUpperCase() || "EMP";
      localStorage.setItem(
        "kovian-demo-branding",
        JSON.stringify({
          businessName: cleanBusinessName,
          shortName,
          accentColor: "#008F78",
        }),
      );
    } catch {
      /* Session storage fallback */
    }

    setStatusMessage(
      t(
        `Empresa "${cleanBusinessName}" cadastrada com sucesso! Abrindo seu painel...`,
        `Company "${cleanBusinessName}" registered successfully! Opening your dashboard...`,
      ),
    );
    window.setTimeout(() => {
      onNavigate("/demo");
    }, 450);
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
              <span>SaaS de Gestão</span>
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
                  : t("ACESSO UNIFICADO · KOVIAN SAAS", "UNIFIED ACCESS · KOVIAN SAAS")}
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
                  <span>{loading ? t("Autenticando…", "Signing in…") : t("Entrar", "Sign In")}</span>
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

            {/* SEPARATE REGISTER COMPANY FORM */}
            {isRegisterMode && (
              <form onSubmit={handleRegisterCompany} style={{ display: "grid", gap: "14px" }}>
                <div className="auth-split-alert auth-split-alert-info" style={{ margin: 0 }}>
                  <UserCheck size={16} style={{ flexShrink: 0, marginTop: "1px", color: "#008F78" }} />
                  <span>
                    {t(
                      "Você será configurado como Administrador da Empresa com permissão integral sobre a agenda, alunos/clientes e equipe.",
                      "You will be configured as Business Owner with full access to schedules, clients, and staff.",
                    )}
                  </span>
                </div>

                <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "12px" }}>
                  <div className="auth-split-field" style={{ margin: 0 }}>
                    <label htmlFor="reg-company-name" className="auth-split-label">
                      {t("Nome da Empresa", "Business Name")}
                    </label>
                    <input
                      id="reg-company-name"
                      type="text"
                      required
                      value={newBusinessName}
                      onChange={(e) => setNewBusinessName(e.target.value)}
                      placeholder="Ex.: Team Ruan Kovacs"
                      className="auth-split-input"
                    />
                  </div>

                  <div className="auth-split-field" style={{ margin: 0 }}>
                    <label htmlFor="reg-owner-name" className="auth-split-label">
                      {t("Nome do Responsável", "Owner Name")}
                    </label>
                    <input
                      id="reg-owner-name"
                      type="text"
                      required
                      value={newOwnerName}
                      onChange={(e) => setNewOwnerName(e.target.value)}
                      placeholder="Ex.: Ruan Kovacs"
                      className="auth-split-input"
                    />
                  </div>
                </div>

                <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "12px" }}>
                  <div className="auth-split-field" style={{ margin: 0 }}>
                    <label htmlFor="reg-owner-email" className="auth-split-label">
                      {t("E-mail corporativo", "Corporate Email")}
                    </label>
                    <input
                      id="reg-owner-email"
                      type="email"
                      required
                      value={newEmail}
                      onChange={(e) => setNewEmail(e.target.value)}
                      placeholder="contato@empresa.com.br"
                      className="auth-split-input"
                    />
                  </div>

                  <div className="auth-split-field" style={{ margin: 0 }}>
                    <label htmlFor="reg-owner-password" className="auth-split-label">
                      {t("Senha de acesso", "Password")}
                    </label>
                    <div className="auth-split-password-container">
                      <input
                        id="reg-owner-password"
                        type={showNewPassword ? "text" : "password"}
                        required
                        minLength={8}
                        value={newPassword}
                        onChange={(e) => setNewPassword(e.target.value)}
                        placeholder="Mínimo 8 caracteres"
                        className="auth-split-input"
                      />
                      <button
                        type="button"
                        className="auth-split-password-toggle"
                        aria-label={showNewPassword ? t("Ocultar senha", "Hide password") : t("Mostrar senha", "Show password")}
                        onClick={() => setShowNewPassword((prev) => !prev)}
                      >
                        {showNewPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                      </button>
                    </div>
                  </div>
                </div>

                <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "12px" }}>
                  <div className="auth-split-field" style={{ margin: 0 }}>
                    <label htmlFor="reg-business-type" className="auth-split-label">
                      {t("Segmento", "Segment")}
                    </label>
                    <select
                      id="reg-business-type"
                      value={newBusinessType}
                      onChange={(e) => setNewBusinessType(e.target.value)}
                      className="auth-split-select"
                    >
                      <option value="FITNESS">Fitness, Treinamento &amp; Alunos</option>
                      <option value="HEALTH">Saúde &amp; Clínicas</option>
                      <option value="BEAUTY">Beleza &amp; Estética</option>
                      <option value="EDUCATION">Educação &amp; Cursos</option>
                      <option value="CONSULTING">Consultoria &amp; Serviços</option>
                      <option value="GENERAL">Serviços Gerais</option>
                    </select>
                  </div>

                  <div className="auth-split-field" style={{ margin: 0 }}>
                    <label htmlFor="reg-timezone" className="auth-split-label">
                      {t("Fuso Horário", "Timezone")}
                    </label>
                    <select
                      id="reg-timezone"
                      value={newTimezone}
                      onChange={(e) => setNewTimezone(e.target.value)}
                      className="auth-split-select"
                    >
                      <option value="America/Sao_Paulo">Brasília / São Paulo (GMT-3)</option>
                      <option value="America/Manaus">Manaus (GMT-4)</option>
                      <option value="America/Cuiaba">Cuiabá (GMT-4)</option>
                      <option value="America/Belem">Belém / Fortaleza (GMT-3)</option>
                      <option value="UTC">UTC (Universal)</option>
                    </select>
                  </div>
                </div>

                <button type="submit" className="auth-split-teal-btn" style={{ marginTop: "4px" }}>
                  <span>{t("Criar Empresa e Acessar", "Register & Enter")}</span>
                  <ChevronRight size={16} />
                </button>

                <div style={{ textAlign: "center", marginTop: "8px" }}>
                  <button
                    type="button"
                    onClick={() => {
                      setIsRegisterMode(false);
                      setErrorMessage("");
                      setStatusMessage("");
                    }}
                    style={{ background: "none", border: "none", color: "#64748b", fontSize: "13px", cursor: "pointer" }}
                  >
                    {t("Já tem uma conta? Voltar ao login", "Already have an account? Back to sign in")}
                  </button>
                </div>
              </form>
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
              <span>KOVIAN · PLATAFORMA SAAS DE GESTÃO</span>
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
