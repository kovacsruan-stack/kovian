import { useCallback, useEffect, useState, type FormEvent } from "react";
import {
  Building2,
  CalendarDays,
  CheckCircle2,
  ChevronRight,
  CreditCard,
  Eye,
  EyeOff,
  Globe2,
  History,
  KeyRound,
  Lock,
  LogOut,
  RefreshCw,
  ShieldCheck,
  User,
  Wallet,
} from "lucide-react";
import { KovianLogo } from "./components/KovianLogo";
import { useKovianLanguage } from "./lib/i18n";
import {
  changeCustomerPortalPassword,
  getCustomerPortalMeBySession,
  listCustomerPortalBookingsBySession,
  listCustomerPortalCreditsBySession,
  listCustomerPortalPaymentsBySession,
  listCustomerPortalServices,
  requestCustomerPortalBooking,
  logoutCustomerPortal,
  type CustomerPortalBooking,
  type CustomerPortalCreditLedger,
  type CustomerPortalPayment,
  type CustomerPortalProfile,
  type CustomerPortalServiceItem,
} from "./lib/api";
import {
  clearCustomerSession,
  readStoredCustomerSession,
  type StoredCustomerSession,
} from "./lib/customerPortalSession";
import { Plus, X } from "lucide-react";

type CustomerDashboardPageProps = {
  onNavigate: (path: string) => void;
};

export function CustomerDashboardPage({ onNavigate }: CustomerDashboardPageProps) {
  const { t, language, changeLanguage, locale } = useKovianLanguage();
  const [session, setSession] = useState<StoredCustomerSession | null>(() => readStoredCustomerSession());
  const [selectedTenantSlug, setSelectedTenantSlug] = useState<string>(() => {
    const s = readStoredCustomerSession();
    return s?.linkedTenants?.[0]?.tenantSlug ?? "";
  });

  const [profile, setProfile] = useState<CustomerPortalProfile | null>(null);
  const [bookings, setBookings] = useState<CustomerPortalBooking[]>([]);
  const [credits, setCredits] = useState<CustomerPortalCreditLedger | null>(null);
  const [payments, setPayments] = useState<CustomerPortalPayment[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  // Change password form state
  const [showPasswordSection, setShowPasswordSection] = useState(false);
  const [currentPassword, setCurrentPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [confirmNewPassword, setConfirmNewPassword] = useState("");
  const [showPwd, setShowPwd] = useState(false);
  const [savingPassword, setSavingPassword] = useState(false);
  const [passwordNotice, setPasswordNotice] = useState("");
  const [passwordError, setPasswordError] = useState("");

  // Booking request state
  const [showBookingModal, setShowBookingModal] = useState(false);
  const [availableServices, setAvailableServices] = useState<CustomerPortalServiceItem[]>([]);
  const [selectedServiceId, setSelectedServiceId] = useState("");
  const [bookingStartsAt, setBookingStartsAt] = useState("");
  const [bookingNotes, setBookingNotes] = useState("");
  const [bookingSubmitting, setBookingSubmitting] = useState(false);
  const [bookingLoadingServices, setBookingLoadingServices] = useState(false);
  const [bookingError, setBookingError] = useState("");

  const handleOpenBookingModal = async () => {
    setShowBookingModal(true);
    setBookingError("");
    if (!session?.token || !selectedTenantSlug) return;
    setBookingLoadingServices(true);
    try {
      const svcs = await listCustomerPortalServices(selectedTenantSlug, { customerToken: session.token });
      setAvailableServices(svcs);
      if (svcs.length > 0 && !selectedServiceId) {
        setSelectedServiceId(svcs[0].id);
      }
    } catch (err) {
      setBookingError(err instanceof Error ? err.message : t("Não foi possível carregar os serviços disponíveis.", "Could not load available services."));
    } finally {
      setBookingLoadingServices(false);
    }
  };

  const handleSubmitBooking = async (e: FormEvent) => {
    e.preventDefault();
    setBookingError("");
    if (!session?.token || !selectedTenantSlug) return;
    if (!selectedServiceId) {
      setBookingError(t("Selecione um serviço para agendar.", "Select a service to book."));
      return;
    }
    if (!bookingStartsAt) {
      setBookingError(t("Informe a data e o horário desejados.", "Enter the desired date and time."));
      return;
    }
    const startsAtDate = new Date(bookingStartsAt);
    if (isNaN(startsAtDate.getTime()) || startsAtDate.getTime() <= Date.now()) {
      setBookingError(t("O horário do agendamento deve ser no futuro.", "Appointment time must be in the future."));
      return;
    }

    setBookingSubmitting(true);
    try {
      await requestCustomerPortalBooking(
        selectedTenantSlug,
        {
          serviceId: selectedServiceId,
          startsAt: startsAtDate.toISOString(),
          notes: bookingNotes.trim() || undefined,
        },
        { customerToken: session.token },
      );
      setShowBookingModal(false);
      setBookingStartsAt("");
      setBookingNotes("");
      setNotice(t("Agendamento solicitado com sucesso! Ele foi registrado com status Pendente.", "Appointment requested successfully! It is now recorded as Pending."));
      await refreshData();
    } catch (err) {
      setBookingError(err instanceof Error ? err.message : t("Não foi possível solicitar o agendamento.", "Could not request appointment."));
    } finally {
      setBookingSubmitting(false);
    }
  };

  const refreshData = useCallback(async () => {
    if (!session?.token || !selectedTenantSlug) {
      setLoading(false);
      return;
    }

    setLoading(true);
    setError("");
    const options = { customerToken: session.token };

    try {
      const [currentProfile, currentBookings, currentCredits, currentPayments] = await Promise.all([
        getCustomerPortalMeBySession(selectedTenantSlug, options).catch(() => null),
        listCustomerPortalBookingsBySession(selectedTenantSlug, options).catch(() => []),
        listCustomerPortalCreditsBySession(selectedTenantSlug, options).catch(() => null),
        listCustomerPortalPaymentsBySession(selectedTenantSlug, options).catch(() => []),
      ]);

      setProfile(currentProfile);
      setBookings(currentBookings);
      setCredits(currentCredits);
      setPayments(currentPayments);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : t("Não foi possível carregar os dados.", "Could not load data."));
    } finally {
      setLoading(false);
    }
  }, [session?.token, selectedTenantSlug, t]);

  useEffect(() => {
    void refreshData();
  }, [refreshData]);

  const handleLogout = async () => {
    if (session?.token) {
      try {
        await logoutCustomerPortal({ customerToken: session.token });
      } catch {
        /* Ignore network logout errors */
      }
    }
    clearCustomerSession();
    setSession(null);
    onNavigate("/cliente/login");
  };

  const handleChangePassword = async (e: FormEvent) => {
    e.preventDefault();
    setPasswordNotice("");
    setPasswordError("");

    if (!session?.token) return;
    if (newPassword.length < 8) {
      setPasswordError(t("A nova senha deve ter no mínimo 8 caracteres.", "New password must have at least 8 characters."));
      return;
    }
    if (newPassword !== confirmNewPassword) {
      setPasswordError(t("A confirmação da nova senha não confere.", "Passwords do not match."));
      return;
    }

    setSavingPassword(true);
    try {
      await changeCustomerPortalPassword(
        { currentPassword, newPassword },
        { customerToken: session.token },
      );
      setPasswordNotice(t("Senha atualizada com sucesso!", "Password updated successfully!"));
      setCurrentPassword("");
      setNewPassword("");
      setConfirmNewPassword("");
      setShowPasswordSection(false);
    } catch (err) {
      setPasswordError(err instanceof Error ? err.message : t("Erro ao alterar senha. Verifique a senha atual.", "Error changing password. Check current password."));
    } finally {
      setSavingPassword(false);
    }
  };

  const formatDate = (value: string) =>
    new Intl.DateTimeFormat(locale, { dateStyle: "medium", timeStyle: "short" }).format(new Date(value));

  const formatPaymentAmount = (amountMinor: number, currency: string) =>
    new Intl.NumberFormat(locale, { style: "currency", currency }).format(amountMinor / 100);

  const statusLabel = (status: string) =>
    ({
      CONFIRMED: t("Confirmado", "Confirmed"),
      COMPLETED: t("Realizado", "Completed"),
      CANCELLED: t("Cancelado", "Cancelled"),
      NO_SHOW: t("Não compareceu", "No-show"),
      PENDING: t("Pendente", "Pending"),
    }[status] ?? status);

  const paymentStatusLabel = (providerCode: string, status: string) =>
    providerCode === "MANUAL" && status === "PAID"
      ? t("Recebido (registrado manualmente)", "Received (recorded manually)")
      : ({
          PENDING: t("Pendente", "Pending"),
          PAID: t("Recebido", "Paid"),
          OVERDUE: t("Vencido", "Overdue"),
          CANCELLED: t("Cancelado", "Cancelled"),
          FAILED: t("Falhou", "Failed"),
        }[status] ?? status);

  const creditTypeLabel = (type: string) =>
    ({
      GRANT: t("Crédito concedido", "Credit granted"),
      REDEEM: t("Crédito utilizado", "Credit used"),
      RESTORE: t("Crédito restaurado", "Credit restored"),
      ADJUSTMENT: t("Ajuste de crédito", "Credit adjustment"),
    }[type] ?? type);

  // If not logged in, prompt to log in
  if (!session) {
    return (
      <main className="auth-shell">
        <section className="auth-card" style={{ maxWidth: "520px", textAlign: "center" }}>
          <div style={{ display: "flex", justifyContent: "center", marginBottom: "16px" }}>
            <KovianLogo size={48} />
          </div>
          <p className="auth-eyebrow">KOVIAN · {t("PORTAL DO CLIENTE", "CUSTOMER PORTAL")}</p>
          <h1>{t("Identificação necessária", "Sign-in required")}</h1>
          <p>
            {t(
              "Você precisa entrar com sua conta de cliente para visualizar seus agendamentos, reposições e histórico.",
              "Please sign in with your customer account to view appointments, make-up credits, and records.",
            )}
          </p>
          <div style={{ display: "grid", gap: "10px", marginTop: "24px" }}>
            <button
              type="button"
              className="primary-button auth-primary"
              onClick={() => onNavigate("/cliente/login")}
            >
              {t("Fazer login ou ativar convite", "Sign in or activate invite")}
            </button>
            <button
              type="button"
              className="secondary-button"
              style={{ justifyContent: "center" }}
              onClick={() => onNavigate("/")}
            >
              {t("Voltar ao início", "Back to home")}
            </button>
          </div>
        </section>
      </main>
    );
  }

  const currentTenant = session.linkedTenants.find((t) => t.tenantSlug === selectedTenantSlug) || session.linkedTenants[0];

  return (
    <div style={{ minHeight: "100vh", background: "#f8fafc", color: "#0f172a", fontFamily: "inherit" }}>
      {/* Top Navigation Bar */}
      <header
        style={{
          background: "#ffffff",
          borderBottom: "1px solid #e2e8f0",
          position: "sticky",
          top: 0,
          zIndex: 40,
          padding: "12px 24px",
          display: "flex",
          justifyContent: "space-between",
          alignItems: "center",
          flexWrap: "wrap",
          gap: "12px",
        }}
      >
        <div style={{ display: "flex", alignItems: "center", gap: "12px" }}>
          <KovianLogo size={32} />
          <div>
            <div style={{ display: "flex", alignItems: "center", gap: "8px" }}>
              <strong style={{ fontSize: "16px", color: "#004C4A", letterSpacing: "-0.02em" }}>KOVIAN</strong>
              <span
                style={{
                  fontSize: "11px",
                  fontWeight: 700,
                  background: "rgba(0, 107, 104, 0.1)",
                  color: "#008F78",
                  padding: "2px 8px",
                  borderRadius: "999px",
                  textTransform: "uppercase",
                }}
              >
                {t("Área do Cliente", "Customer Area")}
              </span>
            </div>
            <div style={{ fontSize: "12px", color: "#64748b" }}>
              {currentTenant ? currentTenant.tenantName : "Workspace"}
            </div>
          </div>
        </div>

        <div style={{ display: "flex", alignItems: "center", gap: "16px" }}>
          {/* Linked Tenants Switcher (if customer is linked to multiple companies) */}
          {session.linkedTenants.length > 1 && (
            <label style={{ display: "inline-flex", alignItems: "center", gap: "6px", fontSize: "12px", color: "#475569" }}>
              <Building2 size={14} style={{ color: "#008F78" }} />
              <span>{t("Empresa:", "Company:")}</span>
              <select
                value={selectedTenantSlug}
                onChange={(e) => setSelectedTenantSlug(e.target.value)}
                style={{
                  padding: "6px 10px",
                  borderRadius: "8px",
                  border: "1px solid #cbd5e1",
                  fontSize: "12px",
                  fontWeight: 600,
                  background: "#fff",
                }}
              >
                {session.linkedTenants.map((lt) => (
                  <option key={lt.tenantSlug} value={lt.tenantSlug}>
                    {lt.tenantName}
                  </option>
                ))}
              </select>
            </label>
          )}

          {/* User profile identifier */}
          <div style={{ display: "flex", alignItems: "center", gap: "8px", padding: "6px 12px", background: "#f1f5f9", borderRadius: "8px", fontSize: "12px" }}>
            <User size={14} style={{ color: "#008F78" }} />
            <strong style={{ color: "#1e293b" }}>{session.customer.fullName}</strong>
            <span style={{ color: "#64748b" }}>({session.customer.email})</span>
          </div>

          {/* Language Switcher */}
          <label style={{ display: "inline-flex", alignItems: "center", gap: "4px", fontSize: "12px", color: "#64748b" }}>
            <Globe2 size={14} />
            <select
              value={language}
              onChange={(e) => changeLanguage(e.target.value as "pt" | "en")}
              style={{ border: "none", background: "transparent", fontSize: "12px", cursor: "pointer", color: "#475569" }}
            >
              <option value="pt">PT</option>
              <option value="en">EN</option>
            </select>
          </label>

          {/* Logout Button */}
          <button
            type="button"
            onClick={() => void handleLogout()}
            style={{
              display: "inline-flex",
              alignItems: "center",
              gap: "6px",
              padding: "7px 12px",
              borderRadius: "8px",
              border: "1px solid #cbd5e1",
              background: "#ffffff",
              color: "#64748b",
              fontSize: "12px",
              fontWeight: 600,
              cursor: "pointer",
            }}
          >
            <LogOut size={14} />
            <span>{t("Sair", "Sign Out")}</span>
          </button>
        </div>
      </header>

      {/* Main Container */}
      <main style={{ maxWidth: "1120px", margin: "0 auto", padding: "28px 20px", display: "grid", gap: "24px" }}>
        {/* Alerts and Notices */}
        {notice && (
          <div style={{ padding: "12px 16px", borderRadius: "10px", background: "#f0fdf4", border: "1px solid #bbf7d0", color: "#166534", fontSize: "13px" }}>
            {notice}
          </div>
        )}
        {error && (
          <div style={{ padding: "12px 16px", borderRadius: "10px", background: "#fef2f2", border: "1px solid #fecaca", color: "#991b1b", fontSize: "13px" }}>
            {error}
          </div>
        )}

        {/* Hero Welcome Card */}
        <div
          style={{
            background: "linear-gradient(135deg, #004C4A 0%, #008F78 100%)",
            color: "#ffffff",
            borderRadius: "16px",
            padding: "24px 28px",
            display: "flex",
            justifyContent: "space-between",
            alignItems: "center",
            flexWrap: "wrap",
            gap: "16px",
            boxShadow: "0 4px 20px rgba(0, 76, 74, 0.15)",
          }}
        >
          <div>
            <span
              style={{
                fontSize: "11px",
                fontWeight: 700,
                letterSpacing: "0.08em",
                textTransform: "uppercase",
                background: "rgba(255, 255, 255, 0.15)",
                padding: "3px 10px",
                borderRadius: "999px",
                display: "inline-block",
                marginBottom: "8px",
              }}
            >
              {t("PORTAL INDIVIDUAL DO CLIENTE", "CUSTOMER INDIVIDUAL PORTAL")}
            </span>
            <h1 style={{ fontSize: "24px", fontWeight: 800, margin: 0, letterSpacing: "-0.02em" }}>
              {t("Olá, {{name}}", "Hello, {{name}}").replace("{{name}}", session.customer.fullName)}
            </h1>
            <p style={{ margin: "6px 0 0", color: "rgba(255, 255, 255, 0.85)", fontSize: "14px", maxWidth: "600px" }}>
              {t(
                "Consulte seus agendamentos, créditos de reposição e dados cadastrais vinculados à empresa {{company}}.",
                "View appointments, make-up credits, and records linked to {{company}}.",
              ).replace("{{company}}", currentTenant?.tenantName || "KOVIAN")}
            </p>
          </div>

          <div style={{ display: "flex", gap: "10px" }}>
            <button
              type="button"
              onClick={() => void refreshData()}
              disabled={loading}
              style={{
                display: "inline-flex",
                alignItems: "center",
                gap: "6px",
                background: "rgba(255, 255, 255, 0.15)",
                color: "#ffffff",
                border: "1px solid rgba(255, 255, 255, 0.25)",
                borderRadius: "10px",
                padding: "8px 14px",
                fontSize: "12px",
                fontWeight: 600,
                cursor: "pointer",
              }}
            >
              <RefreshCw size={13} className={loading ? "spin" : ""} />
              <span>{t("Atualizar dados", "Refresh")}</span>
            </button>

            <button
              type="button"
              onClick={() => void handleOpenBookingModal()}
              style={{
                display: "inline-flex",
                alignItems: "center",
                gap: "6px",
                background: "#00D9A9",
                color: "#004C4A",
                border: "none",
                borderRadius: "10px",
                padding: "8px 14px",
                fontSize: "12px",
                fontWeight: 700,
                cursor: "pointer",
                boxShadow: "0 2px 8px rgba(0,217,169,0.3)",
              }}
            >
              <CalendarDays size={13} />
              <span>{t("Agendar atendimento", "Book appointment")}</span>
            </button>

            <button
              type="button"
              onClick={() => setShowPasswordSection(!showPasswordSection)}
              style={{
                display: "inline-flex",
                alignItems: "center",
                gap: "6px",
                background: "#ffffff",
                color: "#004C4A",
                border: "none",
                borderRadius: "10px",
                padding: "8px 14px",
                fontSize: "12px",
                fontWeight: 700,
                cursor: "pointer",
              }}
            >
              <Lock size={13} />
              <span>{t("Alterar senha", "Change password")}</span>
            </button>
          </div>
        </div>

        {/* Change Password Collapsible Section */}
        {showPasswordSection && (
          <section
            style={{
              background: "#ffffff",
              borderRadius: "14px",
              padding: "20px 24px",
              border: "1px solid #e2e8f0",
              boxShadow: "0 2px 8px rgba(0,0,0,0.04)",
            }}
          >
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "16px" }}>
              <div style={{ display: "flex", alignItems: "center", gap: "8px" }}>
                <KeyRound size={18} style={{ color: "#008F78" }} />
                <h3 style={{ margin: 0, fontSize: "16px", fontWeight: 700 }}>{t("Alterar Senha Pessoal", "Change Password")}</h3>
              </div>
              <button
                type="button"
                onClick={() => setShowPasswordSection(false)}
                style={{ background: "none", border: "none", color: "#64748b", fontSize: "12px", cursor: "pointer" }}
              >
                {t("Fechar", "Close")}
              </button>
            </div>

            {passwordNotice && (
              <div style={{ padding: "10px 14px", borderRadius: "8px", background: "#f0fdf4", border: "1px solid #bbf7d0", color: "#166534", fontSize: "13px", marginBottom: "12px" }}>
                {passwordNotice}
              </div>
            )}
            {passwordError && (
              <div style={{ padding: "10px 14px", borderRadius: "8px", background: "#fef2f2", border: "1px solid #fecaca", color: "#991b1b", fontSize: "13px", marginBottom: "12px" }}>
                {passwordError}
              </div>
            )}

            <form onSubmit={handleChangePassword} style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(220px, 1fr))", gap: "16px", alignItems: "end" }}>
              <div>
                <label style={{ display: "block", fontSize: "12px", fontWeight: 600, color: "#475569", marginBottom: "4px" }}>
                  {t("Senha atual", "Current password")}
                </label>
                <input
                  type={showPwd ? "text" : "password"}
                  required
                  value={currentPassword}
                  onChange={(e) => setCurrentPassword(e.target.value)}
                  style={{ width: "100%", padding: "9px 12px", borderRadius: "8px", border: "1px solid #cbd5e1", fontSize: "13px" }}
                />
              </div>

              <div>
                <label style={{ display: "block", fontSize: "12px", fontWeight: 600, color: "#475569", marginBottom: "4px" }}>
                  {t("Nova senha (mínimo 8 dígitos)", "New password (min 8 digits)")}
                </label>
                <input
                  type={showPwd ? "text" : "password"}
                  required
                  minLength={8}
                  value={newPassword}
                  onChange={(e) => setNewPassword(e.target.value)}
                  style={{ width: "100%", padding: "9px 12px", borderRadius: "8px", border: "1px solid #cbd5e1", fontSize: "13px" }}
                />
              </div>

              <div>
                <label style={{ display: "block", fontSize: "12px", fontWeight: 600, color: "#475569", marginBottom: "4px" }}>
                  {t("Confirmar nova senha", "Confirm new password")}
                </label>
                <input
                  type={showPwd ? "text" : "password"}
                  required
                  minLength={8}
                  value={confirmNewPassword}
                  onChange={(e) => setConfirmNewPassword(e.target.value)}
                  style={{ width: "100%", padding: "9px 12px", borderRadius: "8px", border: "1px solid #cbd5e1", fontSize: "13px" }}
                />
              </div>

              <div style={{ display: "flex", gap: "10px" }}>
                <button
                  type="submit"
                  disabled={savingPassword || !currentPassword || newPassword.length < 8}
                  className="primary-button"
                  style={{ background: "#008F78", color: "#fff", border: "none", borderRadius: "8px", padding: "10px 16px", fontSize: "13px", fontWeight: 700, cursor: "pointer" }}
                >
                  {savingPassword ? t("Salvando…", "Saving…") : t("Atualizar Senha", "Update Password")}
                </button>
                <button
                  type="button"
                  onClick={() => setShowPwd(!showPwd)}
                  style={{ background: "#f1f5f9", border: "1px solid #cbd5e1", borderRadius: "8px", padding: "10px 12px", cursor: "pointer", color: "#475569" }}
                  title={showPwd ? "Ocultar" : "Mostrar"}
                >
                  {showPwd ? <EyeOff size={15} /> : <Eye size={15} />}
                </button>
              </div>
            </form>
          </section>
        )}

        {/* Metric Cards Row */}
        <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(260px, 1fr))", gap: "16px" }}>
          <article
            style={{
              background: "#ffffff",
              borderRadius: "14px",
              padding: "20px",
              border: "1px solid #e2e8f0",
              boxShadow: "0 2px 6px rgba(0,0,0,0.03)",
            }}
          >
            <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", marginBottom: "8px" }}>
              <span style={{ fontSize: "13px", fontWeight: 600, color: "#64748b" }}>{t("Créditos de Reposição", "Make-up Credits")}</span>
              <Wallet size={18} style={{ color: "#008F78" }} />
            </div>
            <div style={{ fontSize: "32px", fontWeight: 800, color: "#004C4A", letterSpacing: "-0.02em" }}>
              {credits?.balance ?? 0}
            </div>
            <span style={{ fontSize: "12px", color: "#64748b" }}>
              {t("créditos disponíveis para uso", "available credits")}
            </span>
          </article>

          <article
            style={{
              background: "#ffffff",
              borderRadius: "14px",
              padding: "20px",
              border: "1px solid #e2e8f0",
              boxShadow: "0 2px 6px rgba(0,0,0,0.03)",
            }}
          >
            <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", marginBottom: "8px" }}>
              <span style={{ fontSize: "13px", fontWeight: 600, color: "#64748b" }}>{t("Agendamentos Registrados", "Scheduled Bookings")}</span>
              <CalendarDays size={18} style={{ color: "#008F78" }} />
            </div>
            <div style={{ fontSize: "32px", fontWeight: 800, color: "#0f172a", letterSpacing: "-0.02em" }}>
              {bookings.length}
            </div>
            <span style={{ fontSize: "12px", color: "#64748b" }}>
              {bookings.filter((b) => b.status === "CONFIRMED").length} {t("confirmados", "confirmed")}
            </span>
          </article>

          <article
            style={{
              background: "#ffffff",
              borderRadius: "14px",
              padding: "20px",
              border: "1px solid #e2e8f0",
              boxShadow: "0 2px 6px rgba(0,0,0,0.03)",
            }}
          >
            <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", marginBottom: "8px" }}>
              <span style={{ fontSize: "13px", fontWeight: 600, color: "#64748b" }}>{t("Cobranças Registradas", "Recorded Charges")}</span>
              <CreditCard size={18} style={{ color: "#008F78" }} />
            </div>
            <div style={{ fontSize: "32px", fontWeight: 800, color: "#0f172a", letterSpacing: "-0.02em" }}>
              {payments.length}
            </div>
            <span style={{ fontSize: "12px", color: "#64748b" }}>
              {payments.filter((p) => p.status === "PAID").length} {t("pagos / recebidos", "paid / received")}
            </span>
          </article>
        </div>

        {/* Section 1: Bookings */}
        <section
          style={{
            background: "#ffffff",
            borderRadius: "14px",
            padding: "24px",
            border: "1px solid #e2e8f0",
            boxShadow: "0 2px 6px rgba(0,0,0,0.03)",
          }}
        >
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "16px", flexWrap: "wrap", gap: "10px" }}>
            <div style={{ display: "flex", alignItems: "center", gap: "8px" }}>
              <CalendarDays size={18} style={{ color: "#008F78" }} />
              <h2 style={{ fontSize: "18px", fontWeight: 700, margin: 0 }}>{t("Seus Agendamentos", "Your Appointments")}</h2>
            </div>
            <div style={{ display: "flex", alignItems: "center", gap: "10px" }}>
              <span style={{ fontSize: "12px", color: "#64748b" }}>
                {t("Para alterar ou cancelar horários, entre em contato com seu estabelecimento.", "Contact your provider to reschedule or cancel.")}
              </span>
              <button
                type="button"
                onClick={() => void handleOpenBookingModal()}
                style={{
                  display: "inline-flex",
                  alignItems: "center",
                  gap: "6px",
                  background: "#008F78",
                  color: "#ffffff",
                  border: "none",
                  borderRadius: "8px",
                  padding: "8px 14px",
                  fontSize: "12px",
                  fontWeight: 700,
                  cursor: "pointer",
                }}
              >
                <Plus size={14} />
                <span>{t("Agendar atendimento", "Book appointment")}</span>
              </button>
            </div>
          </div>

          {loading ? (
            <p style={{ color: "#64748b", fontSize: "13px" }}>{t("Carregando agendamentos…", "Loading appointments…")}</p>
          ) : bookings.length === 0 ? (
            <div style={{ padding: "32px 16px", textAlign: "center", color: "#64748b", background: "#f8fafc", borderRadius: "10px" }}>
              <CalendarDays size={32} style={{ margin: "0 auto 8px", color: "#cbd5e1" }} />
              <p style={{ margin: 0, fontSize: "14px" }}>{t("Nenhum agendamento encontrado neste workspace.", "No appointments found in this workspace.")}</p>
            </div>
          ) : (
            <div style={{ display: "grid", gap: "12px" }}>
              {bookings.map((booking) => (
                <div
                  key={booking.id}
                  style={{
                    display: "flex",
                    justifyContent: "space-between",
                    alignItems: "center",
                    padding: "14px 16px",
                    borderRadius: "10px",
                    border: "1px solid #e2e8f0",
                    background: "#ffffff",
                  }}
                >
                  <div>
                    <strong style={{ fontSize: "15px", color: "#0f172a" }}>{booking.serviceName}</strong>
                    <div style={{ fontSize: "13px", color: "#64748b", marginTop: "4px" }}>
                      <span>{t("Início:", "Start:")} <strong>{formatDate(booking.startsAt)}</strong></span>
                      <span style={{ margin: "0 8px" }}>·</span>
                      <span>{t("Término:", "End:")} {formatDate(booking.endsAt)}</span>
                    </div>
                  </div>
                  <span
                    style={{
                      fontSize: "12px",
                      fontWeight: 700,
                      padding: "4px 10px",
                      borderRadius: "999px",
                      background:
                        booking.status === "CONFIRMED"
                          ? "#ecfdf5"
                          : booking.status === "COMPLETED"
                            ? "#f0fdf4"
                            : booking.status === "CANCELLED"
                              ? "#fef2f2"
                              : "#f8fafc",
                      color:
                        booking.status === "CONFIRMED"
                          ? "#065f46"
                          : booking.status === "COMPLETED"
                            ? "#166534"
                            : booking.status === "CANCELLED"
                              ? "#991b1b"
                              : "#475569",
                    }}
                  >
                    {statusLabel(booking.status)}
                  </span>
                </div>
              ))}
            </div>
          )}
        </section>

        {/* Section 2: Payments & Charges */}
        <section
          style={{
            background: "#ffffff",
            borderRadius: "14px",
            padding: "24px",
            border: "1px solid #e2e8f0",
            boxShadow: "0 2px 6px rgba(0,0,0,0.03)",
          }}
        >
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "16px" }}>
            <div style={{ display: "flex", alignItems: "center", gap: "8px" }}>
              <CreditCard size={18} style={{ color: "#008F78" }} />
              <h2 style={{ fontSize: "18px", fontWeight: 700, margin: 0 }}>{t("Cobranças e Pagamentos", "Charges and Payments")}</h2>
            </div>
          </div>
          <p style={{ fontSize: "13px", color: "#64748b", margin: "0 0 16px" }}>
            {t(
              "Histórico de cobranças e baixas registradas pela empresa. Pagamentos online ainda não estão disponíveis diretamente neste portal.",
              "History of charges and payments recorded by the business. Online checkout is not available in this portal yet.",
            )}
          </p>

          {loading ? (
            <p style={{ color: "#64748b", fontSize: "13px" }}>{t("Carregando cobranças…", "Loading payments…")}</p>
          ) : payments.length === 0 ? (
            <div style={{ padding: "32px 16px", textAlign: "center", color: "#64748b", background: "#f8fafc", borderRadius: "10px" }}>
              <CreditCard size={32} style={{ margin: "0 auto 8px", color: "#cbd5e1" }} />
              <p style={{ margin: 0, fontSize: "14px" }}>{t("Nenhuma cobrança registrada neste workspace.", "No charges recorded in this workspace.")}</p>
            </div>
          ) : (
            <div style={{ display: "grid", gap: "10px" }}>
              {payments.map((p) => (
                <div
                  key={p.id}
                  style={{
                    display: "flex",
                    justifyContent: "space-between",
                    alignItems: "center",
                    padding: "12px 16px",
                    borderRadius: "10px",
                    border: "1px solid #e2e8f0",
                  }}
                >
                  <div>
                    <strong style={{ fontSize: "14px", color: "#0f172a" }}>{p.description || t("Atendimento", "Service")}</strong>
                    <div style={{ fontSize: "12px", color: "#64748b", marginTop: "3px" }}>
                      <span>{t("Vencimento:", "Due:")} {p.dueAt ? formatDate(p.dueAt) : "—"}</span>
                      {p.paidAt && (
                        <>
                          <span style={{ margin: "0 6px" }}>·</span>
                          <span>{t("Recebido em:", "Paid at:")} {formatDate(p.paidAt)}</span>
                        </>
                      )}
                    </div>
                  </div>
                  <div style={{ textAlign: "right" }}>
                    <div style={{ fontSize: "15px", fontWeight: 700, color: "#0f172a" }}>
                      {formatPaymentAmount(p.amountMinor, p.currency)}
                    </div>
                    <span
                      style={{
                        fontSize: "11px",
                        fontWeight: 700,
                        padding: "2px 8px",
                        borderRadius: "999px",
                        background: p.status === "PAID" ? "#f0fdf4" : p.status === "OVERDUE" ? "#fef2f2" : "#f8fafc",
                        color: p.status === "PAID" ? "#166534" : p.status === "OVERDUE" ? "#991b1b" : "#475569",
                        display: "inline-block",
                        marginTop: "2px",
                      }}
                    >
                      {paymentStatusLabel(p.providerCode, p.status)}
                    </span>
                  </div>
                </div>
              ))}
            </div>
          )}
        </section>

        {/* Section 3: Make-up Credits History */}
        <section
          style={{
            background: "#ffffff",
            borderRadius: "14px",
            padding: "24px",
            border: "1px solid #e2e8f0",
            boxShadow: "0 2px 6px rgba(0,0,0,0.03)",
          }}
        >
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "16px" }}>
            <div style={{ display: "flex", alignItems: "center", gap: "8px" }}>
              <History size={18} style={{ color: "#008F78" }} />
              <h2 style={{ fontSize: "18px", fontWeight: 700, margin: 0 }}>{t("Histórico de Créditos de Reposição", "Make-up Credit History")}</h2>
            </div>
            <span style={{ fontSize: "13px", fontWeight: 700, color: "#008F78" }}>
              {t("Saldo:", "Balance:")} {credits?.balance ?? 0}
            </span>
          </div>

          {!credits || credits.entries.length === 0 ? (
            <div style={{ padding: "32px 16px", textAlign: "center", color: "#64748b", background: "#f8fafc", borderRadius: "10px" }}>
              <Wallet size={32} style={{ margin: "0 auto 8px", color: "#cbd5e1" }} />
              <p style={{ margin: 0, fontSize: "14px" }}>{t("Nenhum histórico de crédito registrado.", "No credit entries recorded.")}</p>
            </div>
          ) : (
            <div style={{ display: "grid", gap: "8px" }}>
              {credits.entries.map((entry) => (
                <div
                  key={entry.id}
                  style={{
                    display: "flex",
                    justifyContent: "space-between",
                    alignItems: "center",
                    padding: "10px 14px",
                    borderBottom: "1px solid #f1f5f9",
                  }}
                >
                  <div>
                    <strong style={{ fontSize: "13px", color: entry.direction > 0 ? "#166534" : "#991b1b" }}>
                      {entry.direction > 0 ? "+" : "−"}
                      {entry.quantity} {creditTypeLabel(entry.type)}
                    </strong>
                    <div style={{ fontSize: "12px", color: "#64748b", marginTop: "2px" }}>
                      {entry.reason || t("Sem observação", "No note")} · {formatDate(entry.createdAt)}
                    </div>
                  </div>
                  <span style={{ fontSize: "12px", color: "#94a3b8" }}>{entry.type}</span>
                </div>
              ))}
            </div>
          )}
        </section>

        {/* Booking Request Modal */}
        {showBookingModal && (
          <div
            role="dialog"
            aria-modal="true"
            aria-labelledby="booking-modal-title"
            style={{
              position: "fixed",
              inset: 0,
              zIndex: 100,
              background: "rgba(15, 23, 42, 0.6)",
              backdropFilter: "blur(4px)",
              display: "grid",
              placeItems: "center",
              padding: "20px",
              overflowY: "auto",
            }}
          >
            <div
              style={{
                width: "min(100%, 500px)",
                background: "#ffffff",
                borderRadius: "16px",
                padding: "26px",
                boxShadow: "0 20px 50px rgba(0,0,0,0.15)",
                border: "1px solid #e2e8f0",
                margin: "auto",
              }}
            >
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start", marginBottom: "20px" }}>
                <div>
                  <span style={{ fontSize: "11px", fontWeight: 700, letterSpacing: "0.08em", textTransform: "uppercase", color: "#008F78" }}>
                    {t("NOVO AGENDAMENTO", "NEW APPOINTMENT")}
                  </span>
                  <h2 id="booking-modal-title" style={{ fontSize: "20px", fontWeight: 800, margin: "4px 0 0", color: "#0f172a" }}>
                    {t("Solicitar Atendimento", "Request Appointment")}
                  </h2>
                  <p style={{ margin: "4px 0 0", fontSize: "13px", color: "#64748b" }}>
                    {t("Selecione o serviço e o horário desejados para seu atendimento.", "Select the desired service and time for your appointment.")}
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => setShowBookingModal(false)}
                  style={{ border: "none", background: "transparent", color: "#64748b", cursor: "pointer", padding: "4px" }}
                  aria-label={t("Fechar modal", "Close modal")}
                >
                  <X size={20} />
                </button>
              </div>

              {bookingError && (
                <div style={{ padding: "10px 14px", borderRadius: "8px", background: "#fef2f2", border: "1px solid #fecaca", color: "#991b1b", fontSize: "13px", marginBottom: "16px" }}>
                  {bookingError}
                </div>
              )}

              {bookingLoadingServices ? (
                <p style={{ fontSize: "13px", color: "#64748b", textAlign: "center", padding: "20px" }}>
                  {t("Carregando serviços disponíveis…", "Loading available services…")}
                </p>
              ) : availableServices.length === 0 ? (
                <div style={{ textAlign: "center", padding: "20px", color: "#64748b", fontSize: "13px" }}>
                  {t("Nenhum serviço disponível para agendamento online neste momento. Entre em contato diretamente com o estabelecimento.", "No services currently available for online booking. Please contact the business directly.")}
                </div>
              ) : (
                <form onSubmit={handleSubmitBooking} style={{ display: "grid", gap: "16px" }}>
                  <div>
                    <label style={{ display: "block", fontSize: "12px", fontWeight: 700, color: "#334155", marginBottom: "6px" }}>
                      {t("Serviço desejado", "Desired service")}
                    </label>
                    <select
                      value={selectedServiceId}
                      onChange={(e) => setSelectedServiceId(e.target.value)}
                      required
                      style={{ width: "100%", padding: "10px 12px", borderRadius: "8px", border: "1px solid #cbd5e1", fontSize: "13px", background: "#fff" }}
                    >
                      {availableServices.map((svc) => (
                        <option key={svc.id} value={svc.id}>
                          {svc.name} ({svc.durationMinutes} min · {new Intl.NumberFormat(locale, { style: "currency", currency: svc.currency || "BRL" }).format(svc.price)})
                        </option>
                      ))}
                    </select>
                  </div>

                  <div>
                    <label style={{ display: "block", fontSize: "12px", fontWeight: 700, color: "#334155", marginBottom: "6px" }}>
                      {t("Data e horário", "Date and time")}
                    </label>
                    <input
                      type="datetime-local"
                      value={bookingStartsAt}
                      onChange={(e) => setBookingStartsAt(e.target.value)}
                      required
                      min={new Date(Date.now() + 60000).toISOString().slice(0, 16)}
                      style={{ width: "100%", padding: "10px 12px", borderRadius: "8px", border: "1px solid #cbd5e1", fontSize: "13px" }}
                    />
                    <small style={{ color: "#64748b", fontSize: "11px", marginTop: "4px", display: "block" }}>
                      {t("Selecione um horário futuro para confirmação do profissional.", "Select a future time for confirmation by the professional.")}
                    </small>
                  </div>

                  <div>
                    <label style={{ display: "block", fontSize: "12px", fontWeight: 700, color: "#334155", marginBottom: "6px" }}>
                      {t("Observações (opcional)", "Notes (optional)")}
                    </label>
                    <textarea
                      rows={2}
                      maxLength={500}
                      value={bookingNotes}
                      onChange={(e) => setBookingNotes(e.target.value)}
                      placeholder={t("Ex.: Primeira consulta ou preferência de atendimento", "E.g. First consultation or session notes")}
                      style={{ width: "100%", padding: "10px 12px", borderRadius: "8px", border: "1px solid #cbd5e1", fontSize: "13px", resize: "vertical" }}
                    />
                  </div>

                  <div style={{ display: "flex", justifyContent: "flex-end", gap: "10px", marginTop: "8px", paddingTop: "14px", borderTop: "1px solid #f1f5f9" }}>
                    <button
                      type="button"
                      onClick={() => setShowBookingModal(false)}
                      disabled={bookingSubmitting}
                      style={{ padding: "10px 16px", borderRadius: "8px", border: "1px solid #cbd5e1", background: "#ffffff", color: "#475569", fontSize: "13px", fontWeight: 600, cursor: "pointer" }}
                    >
                      {t("Cancelar", "Cancel")}
                    </button>
                    <button
                      type="submit"
                      disabled={bookingSubmitting || !selectedServiceId || !bookingStartsAt}
                      style={{ padding: "10px 20px", borderRadius: "8px", border: "none", background: "#008F78", color: "#ffffff", fontSize: "13px", fontWeight: 700, cursor: "pointer", display: "inline-flex", alignItems: "center", gap: "6px" }}
                    >
                      {bookingSubmitting ? t("Solicitando…", "Requesting…") : t("Confirmar Solicitação", "Confirm Request")}
                    </button>
                  </div>
                </form>
              )}
            </div>
          </div>
        )}
      </main>
    </div>
  );
}
