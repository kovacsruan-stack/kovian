import { useEffect, useState, type FormEvent } from "react";
import {
  ArrowLeft,
  CheckCircle2,
  Eye,
  EyeOff,
  KeyRound,
  Lock,
  Mail,
  ShieldCheck,
  Ticket,
  UserCheck,
} from "lucide-react";
import { KovianLogo } from "./components/KovianLogo";
import { CompactLanguageSwitch } from "./components/CompactLanguageSwitch";
import { useKovianLanguage } from "./lib/i18n";
import {
  activateCustomerPortalInvitation,
  forgotCustomerPortalPassword,
  loginCustomerPortal,
  resetCustomerPortalPassword,
  validateCustomerPortalInvitation,
  type ValidatedCustomerInvitation,
} from "./lib/api";
import { saveCustomerSession, type StoredCustomerSession } from "./lib/customerPortalSession";

type CustomerLoginPageProps = {
  onNavigate: (path: string) => void;
  initialToken?: string;
};

function resolveInitialMode(initialToken?: string): "login" | "activate" | "forgot" | "reset" {
  if (initialToken) return "activate";
  if (typeof window === "undefined") return "login";

  try {
    const pathname = window.location.pathname.toLowerCase();
    const search = new URLSearchParams(window.location.search);
    const action = search.get("action")?.toLowerCase();

    if (pathname.includes("/ativar") || action === "activate") {
      return "activate";
    }
    if (action === "forgot") return "forgot";
    if (action === "reset") return "reset";

    const queryToken = search.get("token") || search.get("invite");
    if (queryToken?.trim()) return "activate";
    if (window.location.hash.startsWith("#invite=")) return "activate";
    if (window.sessionStorage.getItem("kovian:portal-invitation-token")) return "activate";
  } catch {
    /* fallback to login */
  }

  return "login";
}

function readTokenFromUrl(): string {
  if (typeof window === "undefined") return "";
  try {
    const params = new URLSearchParams(window.location.search);
    const queryToken = params.get("token") || params.get("invite");
    if (queryToken?.trim()) return queryToken.trim();
    if (window.location.hash.startsWith("#invite=")) {
      return decodeURIComponent(window.location.hash.slice("#invite=".length)).trim();
    }
    return window.sessionStorage.getItem("kovian:portal-invitation-token") ?? "";
  } catch {
    return "";
  }
}

export function CustomerLoginPage({ onNavigate, initialToken }: CustomerLoginPageProps) {
  const { t } = useKovianLanguage();
  const [tokenFromUrl] = useState(() => initialToken || readTokenFromUrl());
  const [mode, setMode] = useState<"login" | "activate" | "forgot" | "reset">(() =>
    resolveInitialMode(tokenFromUrl)
  );

  // Sync mode if window location changes
  useEffect(() => {
    const handlePopState = () => {
      setMode(resolveInitialMode());
    };
    window.addEventListener("popstate", handlePopState);
    return () => window.removeEventListener("popstate", handlePopState);
  }, []);

  // Login form state
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);

  // Activation form state
  const [invitationToken, setInvitationToken] = useState(tokenFromUrl);
  const [validatedInvite, setValidatedInvite] = useState<ValidatedCustomerInvitation | null>(null);
  const [fullName, setFullName] = useState("");
  const [activationPassword, setActivationPassword] = useState("");
  const [confirmActivationPassword, setConfirmActivationPassword] = useState("");
  const [showActivationPassword, setShowActivationPassword] = useState(false);

  // Forgot password form state
  const [forgotEmail, setForgotEmail] = useState("");
  const [resetToken, setResetToken] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [confirmNewPassword, setConfirmNewPassword] = useState("");
  const [showResetPassword, setShowResetPassword] = useState(false);

  // General state
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [statusMessage, setStatusMessage] = useState("");

  // Auto-validate invitation token on mount or change
  useEffect(() => {
    const token = invitationToken.trim();
    if (!token || token.length < 32) {
      setValidatedInvite(null);
      return;
    }

    let active = true;
    void (async () => {
      try {
        const validated = await validateCustomerPortalInvitation(token);
        if (active) {
          setValidatedInvite(validated);
          if (validated.customerName) setFullName(validated.customerName);
          if (validated.email) setEmail(validated.email);
        }
      } catch {
        if (active) {
          setValidatedInvite(null);
        }
      }
    })();

    return () => {
      active = false;
    };
  }, [invitationToken]);

  const switchMode = (newMode: "login" | "activate" | "forgot" | "reset") => {
    setError("");
    setStatusMessage("");
    setMode(newMode);
    const targetUrl = newMode === "activate" ? "/cliente/ativar" : "/cliente/login";
    window.history.pushState({}, "", targetUrl);
  };

  const handleLogin = async (e: FormEvent) => {
    e.preventDefault();
    setError("");
    setStatusMessage("");
    setLoading(true);

    try {
      const resp = await loginCustomerPortal({ email, password });
      const storedSession: StoredCustomerSession = {
        token: resp.sessionToken,
        expiresAt: new Date(Date.now() + 7 * 24 * 60 * 60 * 1000).toISOString(),
        customer: {
          id: resp.account.id,
          email: resp.account.email,
          fullName: resp.account.fullName,
        },
        linkedTenants: resp.linkedTenants.map((t) => ({
          tenantId: t.tenantId,
          tenantSlug: t.tenantSlug,
          tenantName: t.businessName,
          customerId: t.customerId,
          fullName: resp.account.fullName,
        })),
      };

      saveCustomerSession(storedSession);
      setStatusMessage(t("Acesso autorizado. Redirecionando para seu painel...", "Authorized. Redirecting to your customer dashboard..."));
      window.setTimeout(() => {
        onNavigate("/cliente");
      }, 350);
    } catch (err) {
      setError(err instanceof Error ? err.message : t("Falha na autenticação.", "Authentication failed."));
    } finally {
      setLoading(false);
    }
  };

  const handleActivate = async (e: FormEvent) => {
    e.preventDefault();
    setError("");
    setStatusMessage("");

    if (!invitationToken.trim()) {
      setError(t("Informe o código de convite recebido.", "Enter the invitation code received."));
      return;
    }
    if (!fullName.trim()) {
      setError(t("Informe seu nome completo.", "Enter your full name."));
      return;
    }
    if (activationPassword.length < 8) {
      setError(t("A senha deve ter pelo menos 8 caracteres.", "Password must be at least 8 characters long."));
      return;
    }
    if (activationPassword !== confirmActivationPassword) {
      setError(t("A confirmação da senha não confere.", "Passwords do not match."));
      return;
    }

    setLoading(true);
    try {
      const resp = await activateCustomerPortalInvitation({
        token: invitationToken.trim(),
        fullName: fullName.trim(),
        password: activationPassword,
      });

      const storedSession: StoredCustomerSession = {
        token: resp.sessionToken,
        expiresAt: new Date(Date.now() + 7 * 24 * 60 * 60 * 1000).toISOString(),
        customer: {
          id: resp.account.id,
          email: resp.account.email,
          fullName: resp.account.fullName,
        },
        linkedTenants: resp.linkedTenants.map((t) => ({
          tenantId: t.tenantId,
          tenantSlug: t.tenantSlug,
          tenantName: t.businessName,
          customerId: t.customerId,
          fullName: resp.account.fullName,
        })),
      };

      saveCustomerSession(storedSession);
      try {
        window.sessionStorage.removeItem("kovian:portal-invitation-token");
      } catch {
        /* Ignore cleanup errors */
      }

      setStatusMessage(t("Conta ativada com sucesso! Entrando...", "Account successfully activated! Signing in..."));
      window.setTimeout(() => {
        onNavigate("/cliente");
      }, 400);
    } catch (err) {
      setError(err instanceof Error ? err.message : t("Convite inválido, expirado ou já utilizado.", "Invitation invalid, expired or already used."));
    } finally {
      setLoading(false);
    }
  };

  const handleForgotPassword = async (e: FormEvent) => {
    e.preventDefault();
    setError("");
    setStatusMessage("");
    setLoading(true);

    try {
      const res = await forgotCustomerPortalPassword({ email: forgotEmail.trim() });
      if (res.deliveryStatus === "PENDING" && res.deliveryError) {
        setStatusMessage(
          t(
            "Solicitação de redefinição registrada. Nota do servidor: " + res.deliveryError,
            "Password reset request recorded. Server note: " + res.deliveryError,
          ),
        );
      } else {
        setStatusMessage(
          t(
            "Se o e-mail estiver cadastrado, você receberá as instruções de recuperação.",
            "If this email is registered, you will receive recovery instructions.",
          ),
        );
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : t("Não foi possível solicitar a recuperação.", "Could not request password reset."));
    } finally {
      setLoading(false);
    }
  };

  const handleResetPassword = async (e: FormEvent) => {
    e.preventDefault();
    setError("");
    setStatusMessage("");

    if (!resetToken.trim()) {
      setError(t("Informe o código de recuperação.", "Enter the recovery token."));
      return;
    }
    if (newPassword.length < 8) {
      setError(t("A nova senha deve ter pelo menos 8 caracteres.", "New password must be at least 8 characters."));
      return;
    }
    if (newPassword !== confirmNewPassword) {
      setError(t("As senhas não coincidem.", "Passwords do not match."));
      return;
    }

    setLoading(true);
    try {
      await resetCustomerPortalPassword({
        token: resetToken.trim(),
        newPassword,
      });

      setStatusMessage(t("Senha redefinida com sucesso! Você já pode fazer login.", "Password reset successfully! You can now sign in."));
      setMode("login");
      setPassword("");
    } catch (err) {
      setError(err instanceof Error ? err.message : t("Código de recuperação inválido ou expirado.", "Invalid or expired recovery code."));
    } finally {
      setLoading(false);
    }
  };

  return (
    <main className="auth-shell customer-auth-shell" style={{ minHeight: "100vh", display: "flex", alignItems: "center", justifyContent: "center", padding: "20px 16px", background: "#f8fafc" }}>
      <section className="auth-card customer-auth-card" style={{ maxWidth: "480px", width: "100%", background: "#ffffff", borderRadius: "16px", border: "1px solid #e2e8f0", boxShadow: "0 10px 30px rgba(0, 76, 74, 0.08)", padding: "32px 28px", boxSizing: "border-box" }}>
        {/* Top bar with back button and unified language switch */}
        <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", marginBottom: "20px" }}>
          <button
            type="button"
            onClick={() => onNavigate("/cliente")}
            style={{ display: "inline-flex", alignItems: "center", gap: "6px", border: "1px solid #e2e8f0", background: "#f8fafc", padding: "6px 12px", borderRadius: "8px", fontSize: "12px", color: "#475569", cursor: "pointer", fontWeight: 600 }}
          >
            <ArrowLeft size={14} />
            <span>{t("Voltar", "Back")}</span>
          </button>
          <CompactLanguageSwitch />
        </div>

        {/* Brand Logo and Title */}
        <div style={{ textAlign: "center", marginBottom: "24px" }}>
          <div style={{ display: "inline-flex", alignItems: "center", gap: "10px", marginBottom: "12px" }}>
            <KovianLogo size={36} />
            <strong style={{ fontSize: "18px", fontWeight: "800", letterSpacing: "0.06em", color: "#0f172a" }}>KOVIAN</strong>
          </div>
          <span style={{ display: "inline-flex", alignItems: "center", gap: "6px", padding: "4px 12px", borderRadius: "999px", background: "#E6FBF4", border: "1px solid #00D9A9", color: "#006b68", fontSize: "11px", fontWeight: 700, textTransform: "uppercase", letterSpacing: "0.06em", margin: "0 auto 12px" }}>
            <ShieldCheck size={13} />
            {t("Área do Cliente · Acesso Individual", "Customer Area · Individual Access")}
          </span>
          <h1 style={{ fontSize: "22px", fontWeight: "800", color: "#0f172a", margin: "0 0 6px" }}>
            {mode === "activate"
              ? t("Ativar Acesso do Cliente", "Activate Customer Access")
              : mode === "forgot"
                ? t("Recuperar Senha", "Reset Password")
                : mode === "reset"
                  ? t("Definir Nova Senha", "Set New Password")
                  : t("Portal do Cliente", "Customer Portal")}
          </h1>
          <p style={{ fontSize: "13px", color: "#64748b", margin: 0, lineHeight: 1.5 }}>
            {mode === "activate"
              ? t("Informe o código recebido no seu convite e crie sua senha pessoal.", "Enter your invitation code and create your private password.")
              : mode === "forgot"
                ? t("Informe seu e-mail cadastrado para receber instruções de recuperação.", "Enter your registered email to receive recovery instructions.")
                : mode === "reset"
                  ? t("Informe o código de recuperação e escolha sua nova senha.", "Enter your recovery code and choose your new password.")
                  : t("Consulte seus agendamentos, créditos de reposição e solicitações.", "View your appointments, make-up credits, and service history.")}
          </p>
        </div>

        {/* Status and Error Alerts */}
        {statusMessage && (
          <div style={{ padding: "12px 14px", borderRadius: "10px", background: "#f0fdf4", border: "1px solid #bbf7d0", color: "#166534", fontSize: "13px", display: "flex", alignItems: "center", gap: "8px", marginBottom: "18px" }} role="status">
            <CheckCircle2 size={16} style={{ flexShrink: 0 }} />
            <span>{statusMessage}</span>
          </div>
        )}

        {error && (
          <div style={{ padding: "12px 14px", borderRadius: "10px", background: "#fef2f2", border: "1px solid #fecaca", color: "#991b1b", fontSize: "13px", display: "flex", alignItems: "center", gap: "8px", marginBottom: "18px" }} role="alert">
            <span>{error}</span>
          </div>
        )}

        {/* 1. LOGIN MODE */}
        {mode === "login" && (
          <form onSubmit={handleLogin} style={{ display: "grid", gap: "16px" }}>
            <div style={{ display: "grid", gap: "6px" }}>
              <label htmlFor="customer-email" style={{ fontSize: "12px", fontWeight: 700, color: "#334155" }}>
                {t("Seu e-mail", "Your email")}
              </label>
              <div style={{ position: "relative" }}>
                <input
                  id="customer-email"
                  type="email"
                  required
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="cliente@exemplo.com"
                  style={{ width: "100%", padding: "11px 40px 11px 14px", border: "1px solid #cbd5e1", borderRadius: "10px", fontSize: "13px", boxSizing: "border-box", outline: "none" }}
                />
                <Mail size={16} style={{ position: "absolute", right: 14, top: "50%", transform: "translateY(-50%)", color: "#94a3b8", pointerEvents: "none" }} />
              </div>
            </div>

            <div style={{ display: "grid", gap: "6px" }}>
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                <label htmlFor="customer-password" style={{ fontSize: "12px", fontWeight: 700, color: "#334155", margin: 0 }}>
                  {t("Sua senha", "Your password")}
                </label>
                <button
                  type="button"
                  onClick={() => switchMode("forgot")}
                  style={{ background: "none", border: "none", color: "#008F78", fontSize: "12px", fontWeight: 600, cursor: "pointer", padding: 0 }}
                >
                  {t("Esqueceu a senha?", "Forgot password?")}
                </button>
              </div>
              <div style={{ position: "relative" }}>
                <input
                  id="customer-password"
                  type={showPassword ? "text" : "password"}
                  required
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="••••••••"
                  style={{ width: "100%", padding: "11px 44px 11px 14px", border: "1px solid #cbd5e1", borderRadius: "10px", fontSize: "13px", boxSizing: "border-box", outline: "none" }}
                />
                <button
                  type="button"
                  onClick={() => setShowPassword(!showPassword)}
                  aria-label={showPassword ? t("Ocultar senha", "Hide password") : t("Mostrar senha", "Show password")}
                  style={{ position: "absolute", right: 8, top: "50%", transform: "translateY(-50%)", background: "none", border: "none", padding: "6px", color: "#64748b", cursor: "pointer", display: "inline-flex", alignItems: "center", justifyContent: "center" }}
                >
                  {showPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                </button>
              </div>
            </div>

            <button
              type="submit"
              disabled={loading || !email.trim() || !password}
              className="primary-button"
              style={{ width: "100%", minHeight: "44px", marginTop: "6px", fontSize: "14px", fontWeight: 700, justifyContent: "center" }}
            >
              <UserCheck size={16} />
              <span>{loading ? t("Entrando…", "Signing in…") : t("Entrar no Portal", "Sign In to Portal")}</span>
            </button>

            <div style={{ textAlign: "center", marginTop: "8px", fontSize: "13px", color: "#64748b" }}>
              <span>{t("Recebeu um convite?", "Received an invitation?")} </span>
              <button
                type="button"
                onClick={() => switchMode("activate")}
                style={{ background: "none", border: "none", color: "#008F78", fontWeight: 700, cursor: "pointer" }}
              >
                {t("Ativar meu convite com código", "Activate invite with code")}
              </button>
            </div>
          </form>
        )}

        {/* 2. ACTIVATE INVITATION MODE */}
        {mode === "activate" && (
          <form onSubmit={handleActivate} style={{ display: "grid", gap: "16px" }}>
            {validatedInvite && (
              <div style={{ padding: "12px 14px", borderRadius: "10px", background: "#f0fdf4", border: "1px solid #bbf7d0", fontSize: "13px", color: "#166534" }}>
                <strong style={{ display: "block", marginBottom: "4px" }}>{t("Convite verificado!", "Invitation verified!")}</strong>
                <div>{t("Empresa:", "Workspace:")} <strong>{validatedInvite.tenantName}</strong></div>
                <div>{t("E-mail associado:", "Linked email:")} <strong>{validatedInvite.email}</strong></div>
              </div>
            )}

            <div style={{ display: "grid", gap: "6px" }}>
              <label htmlFor="customer-token" style={{ fontSize: "12px", fontWeight: 700, color: "#334155" }}>
                {t("Código do convite (token)", "Invitation code (token)")}
              </label>
              <div style={{ position: "relative" }}>
                <input
                  id="customer-token"
                  type="text"
                  required
                  value={invitationToken}
                  onChange={(e) => setInvitationToken(e.target.value)}
                  placeholder="Cole aqui o código do convite"
                  style={{ width: "100%", padding: "11px 40px 11px 14px", border: "1px solid #cbd5e1", borderRadius: "10px", fontSize: "13px", boxSizing: "border-box", outline: "none" }}
                  maxLength={128}
                />
                <Ticket size={16} style={{ position: "absolute", right: 14, top: "50%", transform: "translateY(-50%)", color: "#94a3b8", pointerEvents: "none" }} />
              </div>
            </div>

            <div style={{ display: "grid", gap: "6px" }}>
              <label htmlFor="customer-fullname" style={{ fontSize: "12px", fontWeight: 700, color: "#334155" }}>
                {t("Seu nome completo", "Your full name")}
              </label>
              <input
                id="customer-fullname"
                type="text"
                required
                maxLength={180}
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                placeholder="Nome e sobrenome"
                style={{ width: "100%", padding: "11px 14px", border: "1px solid #cbd5e1", borderRadius: "10px", fontSize: "13px", boxSizing: "border-box", outline: "none" }}
              />
            </div>

            <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "10px" }}>
              <div style={{ display: "grid", gap: "6px" }}>
                <label htmlFor="customer-create-pwd" style={{ fontSize: "12px", fontWeight: 700, color: "#334155" }}>
                  {t("Criar senha", "Create password")}
                </label>
                <div style={{ position: "relative" }}>
                  <input
                    id="customer-create-pwd"
                    type={showActivationPassword ? "text" : "password"}
                    required
                    minLength={8}
                    value={activationPassword}
                    onChange={(e) => setActivationPassword(e.target.value)}
                    placeholder="Mínimo 8 dígitos"
                    style={{ width: "100%", padding: "11px 40px 11px 12px", border: "1px solid #cbd5e1", borderRadius: "10px", fontSize: "13px", boxSizing: "border-box", outline: "none" }}
                  />
                  <button
                    type="button"
                    onClick={() => setShowActivationPassword(!showActivationPassword)}
                    aria-label={showActivationPassword ? t("Ocultar senha", "Hide password") : t("Mostrar senha", "Show password")}
                    style={{ position: "absolute", right: 6, top: "50%", transform: "translateY(-50%)", background: "none", border: "none", padding: "6px", color: "#64748b", cursor: "pointer", display: "inline-flex", alignItems: "center" }}
                  >
                    {showActivationPassword ? <EyeOff size={15} /> : <Eye size={15} />}
                  </button>
                </div>
              </div>

              <div style={{ display: "grid", gap: "6px" }}>
                <label htmlFor="customer-confirm-pwd" style={{ fontSize: "12px", fontWeight: 700, color: "#334155" }}>
                  {t("Confirmar senha", "Confirm password")}
                </label>
                <input
                  id="customer-confirm-pwd"
                  type={showActivationPassword ? "text" : "password"}
                  required
                  minLength={8}
                  value={confirmActivationPassword}
                  onChange={(e) => setConfirmActivationPassword(e.target.value)}
                  placeholder="Repita a senha"
                  style={{ width: "100%", padding: "11px 12px", border: "1px solid #cbd5e1", borderRadius: "10px", fontSize: "13px", boxSizing: "border-box", outline: "none" }}
                />
              </div>
            </div>

            <button
              type="submit"
              disabled={loading || !invitationToken.trim() || !fullName.trim() || activationPassword.length < 8}
              className="primary-button"
              style={{ width: "100%", minHeight: "44px", marginTop: "6px", fontSize: "14px", fontWeight: 700, justifyContent: "center" }}
            >
              <Lock size={16} />
              <span>{loading ? t("Ativando conta…", "Activating…") : t("Ativar Minha Conta", "Activate My Account")}</span>
            </button>

            <div style={{ textAlign: "center", marginTop: "8px", fontSize: "13px", color: "#64748b" }}>
              <span>{t("Já possui uma conta ativada?", "Already have an account?")} </span>
              <button
                type="button"
                onClick={() => switchMode("login")}
                style={{ background: "none", border: "none", color: "#008F78", fontWeight: 700, cursor: "pointer" }}
              >
                {t("Entrar no portal", "Sign in to portal")}
              </button>
            </div>
          </form>
        )}

        {/* 3. FORGOT PASSWORD MODE */}
        {mode === "forgot" && (
          <form onSubmit={handleForgotPassword} style={{ display: "grid", gap: "16px" }}>
            <div style={{ display: "grid", gap: "6px" }}>
              <label htmlFor="customer-forgot-email" style={{ fontSize: "12px", fontWeight: 700, color: "#334155" }}>
                {t("Seu e-mail cadastrado", "Your registered email")}
              </label>
              <div style={{ position: "relative" }}>
                <input
                  id="customer-forgot-email"
                  type="email"
                  required
                  value={forgotEmail}
                  onChange={(e) => setForgotEmail(e.target.value)}
                  placeholder="seuemail@exemplo.com"
                  style={{ width: "100%", padding: "11px 40px 11px 14px", border: "1px solid #cbd5e1", borderRadius: "10px", fontSize: "13px", boxSizing: "border-box", outline: "none" }}
                />
                <Mail size={16} style={{ position: "absolute", right: 14, top: "50%", transform: "translateY(-50%)", color: "#94a3b8", pointerEvents: "none" }} />
              </div>
            </div>

            <button
              type="submit"
              disabled={loading || !forgotEmail.trim()}
              className="primary-button"
              style={{ width: "100%", minHeight: "44px", fontSize: "14px", fontWeight: 700, justifyContent: "center" }}
            >
              <KeyRound size={16} />
              <span>{loading ? t("Enviando…", "Sending…") : t("Enviar Instruções de Recuperação", "Send Recovery Instructions")}</span>
            </button>

            <div style={{ display: "flex", justifyContent: "space-between", fontSize: "13px", marginTop: "8px" }}>
              <button
                type="button"
                onClick={() => switchMode("login")}
                style={{ background: "none", border: "none", color: "#64748b", cursor: "pointer" }}
              >
                {t("Voltar ao login", "Back to sign in")}
              </button>
              <button
                type="button"
                onClick={() => switchMode("reset")}
                style={{ background: "none", border: "none", color: "#008F78", fontWeight: 600, cursor: "pointer" }}
              >
                {t("Já tenho um código", "I already have a code")}
              </button>
            </div>
          </form>
        )}

        {/* 4. RESET PASSWORD MODE */}
        {mode === "reset" && (
          <form onSubmit={handleResetPassword} style={{ display: "grid", gap: "16px" }}>
            <div style={{ display: "grid", gap: "6px" }}>
              <label htmlFor="customer-reset-token" style={{ fontSize: "12px", fontWeight: 700, color: "#334155" }}>
                {t("Código de recuperação recebido", "Recovery code received")}
              </label>
              <input
                id="customer-reset-token"
                type="text"
                required
                value={resetToken}
                onChange={(e) => setResetToken(e.target.value)}
                placeholder="Cole o código recebido"
                style={{ width: "100%", padding: "11px 14px", border: "1px solid #cbd5e1", borderRadius: "10px", fontSize: "13px", boxSizing: "border-box", outline: "none" }}
                maxLength={128}
              />
            </div>

            <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "10px" }}>
              <div style={{ display: "grid", gap: "6px" }}>
                <label htmlFor="customer-new-pwd" style={{ fontSize: "12px", fontWeight: 700, color: "#334155" }}>
                  {t("Nova senha", "New password")}
                </label>
                <div style={{ position: "relative" }}>
                  <input
                    id="customer-new-pwd"
                    type={showResetPassword ? "text" : "password"}
                    required
                    minLength={8}
                    value={newPassword}
                    onChange={(e) => setNewPassword(e.target.value)}
                    placeholder="Mínimo 8 dígitos"
                    style={{ width: "100%", padding: "11px 40px 11px 12px", border: "1px solid #cbd5e1", borderRadius: "10px", fontSize: "13px", boxSizing: "border-box", outline: "none" }}
                  />
                  <button
                    type="button"
                    onClick={() => setShowResetPassword(!showResetPassword)}
                    aria-label={showResetPassword ? t("Ocultar senha", "Hide password") : t("Mostrar senha", "Show password")}
                    style={{ position: "absolute", right: 6, top: "50%", transform: "translateY(-50%)", background: "none", border: "none", padding: "6px", color: "#64748b", cursor: "pointer", display: "inline-flex", alignItems: "center" }}
                  >
                    {showResetPassword ? <EyeOff size={15} /> : <Eye size={15} />}
                  </button>
                </div>
              </div>

              <div style={{ display: "grid", gap: "6px" }}>
                <label htmlFor="customer-confirm-new-pwd" style={{ fontSize: "12px", fontWeight: 700, color: "#334155" }}>
                  {t("Confirmar senha", "Confirm password")}
                </label>
                <input
                  id="customer-confirm-new-pwd"
                  type={showResetPassword ? "text" : "password"}
                  required
                  minLength={8}
                  value={confirmNewPassword}
                  onChange={(e) => setConfirmNewPassword(e.target.value)}
                  placeholder="Repita a senha"
                  style={{ width: "100%", padding: "11px 12px", border: "1px solid #cbd5e1", borderRadius: "10px", fontSize: "13px", boxSizing: "border-box", outline: "none" }}
                />
              </div>
            </div>

            <button
              type="submit"
              disabled={loading || !resetToken.trim() || newPassword.length < 8}
              className="primary-button"
              style={{ width: "100%", minHeight: "44px", fontSize: "14px", fontWeight: 700, justifyContent: "center" }}
            >
              <Lock size={16} />
              <span>{loading ? t("Alterando…", "Changing…") : t("Salvar Nova Senha", "Save New Password")}</span>
            </button>

            <div style={{ textAlign: "center", marginTop: "8px" }}>
              <button
                type="button"
                onClick={() => switchMode("login")}
                style={{ background: "none", border: "none", color: "#64748b", fontSize: "13px", cursor: "pointer" }}
              >
                {t("Voltar ao login", "Back to sign in")}
              </button>
            </div>
          </form>
        )}
      </section>
    </main>
  );
}
