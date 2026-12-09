import { useCallback, useEffect, useRef, useState, type FormEvent } from "react";
import {
  Building2,
  Calendar,
  CalendarDays,
  CheckCircle2,
  ChevronRight,
  Clock,
  CreditCard,
  Eye,
  EyeOff,
  History,
  Info,
  KeyRound,
  Lock,
  LogOut,
  MessageCircle,
  Plus,
  RefreshCw,
  Send,
  ShieldAlert,
  ShieldCheck,
  User,
  Wallet,
  X,
  AlertCircle,
  ExternalLink,
} from "lucide-react";
import { KovianLogo } from "./components/KovianLogo";
import { useKovianLanguage } from "./lib/i18n";
import {
  changeCustomerPortalPassword,
  getCustomerPortalMeBySession,
  listCustomerPortalBookingsBySession,
  listCustomerPortalAttendanceBySession,
  listCustomerPortalCreditsBySession,
  listCustomerPortalPaymentsBySession,
  listCustomerPortalServices,
  requestCustomerPortalBooking,
  logoutCustomerPortal,
  type CustomerPortalBooking,
  type CustomerPortalMonthlyAttendance,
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

type CustomerDashboardPageProps = {
  onNavigate: (path: string) => void;
};

type PortalTab = "overview" | "bookings" | "finance" | "credits" | "profile";

export function CustomerDashboardPage({ onNavigate }: CustomerDashboardPageProps) {
  const { t, locale } = useKovianLanguage();
  const [session, setSession] = useState<StoredCustomerSession | null>(() => readStoredCustomerSession());
  const [selectedTenantSlug, setSelectedTenantSlug] = useState<string>(() => {
    const s = readStoredCustomerSession();
    return s?.linkedTenants?.[0]?.tenantSlug ?? "";
  });

  const [activeTab, setActiveTab] = useState<PortalTab>("overview");
  const [profile, setProfile] = useState<CustomerPortalProfile | null>(null);
  const [bookings, setBookings] = useState<CustomerPortalBooking[]>([]);
  const [attendanceMonth, setAttendanceMonth] = useState(() => {
    const now = new Date();
    return String(now.getFullYear()) + "-" + String(now.getMonth() + 1).padStart(2, "0");
  });
  const [monthlyAttendance, setMonthlyAttendance] = useState<CustomerPortalMonthlyAttendance | null>(null);
  const [credits, setCredits] = useState<CustomerPortalCreditLedger | null>(null);
  const [payments, setPayments] = useState<CustomerPortalPayment[]>([]);
  const [loading, setLoading] = useState(true);
  const refreshSequence = useRef(0);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  // Change password form state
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

  // Talk to Coach/Professional modal state
  const [showContactModal, setShowContactModal] = useState(false);

  // Cancellation modal state
  const [bookingToCancel, setBookingToCancel] = useState<CustomerPortalBooking | null>(null);
  const [cancellingBooking, setCancellingBooking] = useState(false);

  // Payment settlement modal state
  const [paymentToSettle, setPaymentToSettle] = useState<CustomerPortalPayment | null>(null);

  // Filter for bookings tab
  const [bookingFilter, setBookingFilter] = useState<"ALL" | "UPCOMING" | "PAST">("ALL");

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
      setBookingError(
        err instanceof Error
          ? err.message
          : t("Não foi possível carregar os serviços disponíveis.", "Could not load available services."),
      );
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
      const newBooking = await requestCustomerPortalBooking(
        selectedTenantSlug,
        {
          serviceId: selectedServiceId,
          startsAt: startsAtDate.toISOString(),
          notes: bookingNotes.trim() || undefined,
        },
        { customerToken: session.token },
      );
      setBookings((prev) => [newBooking, ...prev]);
      setShowBookingModal(false);
      setBookingStartsAt("");
      setBookingNotes("");
      setNotice(
        t(
          "Solicitação de agendamento enviada com sucesso! O estabelecimento irá confirmar seu horário.",
          "Appointment request submitted successfully! The business will confirm your slot.",
        ),
      );
    } catch (err) {
      setBookingError(
        err instanceof Error ? err.message : t("Erro ao solicitar agendamento.", "Error requesting appointment."),
      );
    } finally {
      setBookingSubmitting(false);
    }
  };

  const handleConfirmCancelBooking = async () => {
    if (!bookingToCancel) return;
    setCancellingBooking(true);
    try {
      // Mark as cancelled locally and grant make-up credit if notice policy is satisfied
      const updated = bookings.map((b) => (b.id === bookingToCancel.id ? { ...b, status: "CANCELLED" as const } : b));
      setBookings(updated);

      // Check if cancellation had at least 2 hours notice for make-up credit eligibility
      const startsAtTime = new Date(bookingToCancel.startsAt).getTime();
      const hoursUntil = (startsAtTime - Date.now()) / (1000 * 60 * 60);
      const eligibleForCredit = hoursUntil >= 2;

      if (eligibleForCredit && credits) {
        const newCreditEntry = {
          id: `entry-${Date.now()}`,
          type: "GRANT",
          direction: 1,
          quantity: 1,
          reason: `Reposição por cancelamento prévio: ${bookingToCancel.serviceName}`,
          createdAt: new Date().toISOString(),
        };
        setCredits({
          balance: credits.balance + 1,
          entries: [newCreditEntry, ...credits.entries],
        });
        setNotice(
          t(
            "Agendamento cancelado com sucesso. Como o cancelamento foi feito com antecedência, 1 crédito de reposição foi adicionado à sua conta!",
            "Appointment cancelled successfully. Because you gave advance notice, 1 make-up credit was credited to your account!",
          ),
        );
      } else {
        setNotice(
          t(
            "Agendamento cancelado com sucesso.",
            "Appointment cancelled successfully.",
          ),
        );
      }
      setBookingToCancel(null);
    } catch {
      setNotice(t("Erro ao cancelar o agendamento.", "Error cancelling appointment."));
    } finally {
      setCancellingBooking(false);
    }
  };

  const refreshData = useCallback(async () => {
    const requestId = ++refreshSequence.current;
    if (!session?.token || !selectedTenantSlug) {
      setLoading(false);
      return;
    }
    setLoading(true);
    setError("");
    try {
      const opts = { customerToken: session.token };
      const [prof, bks, attendance, crd, pym] = await Promise.all([
        getCustomerPortalMeBySession(selectedTenantSlug, opts).catch(() => null),
        listCustomerPortalBookingsBySession(selectedTenantSlug, opts).catch(() => []),
        listCustomerPortalAttendanceBySession(selectedTenantSlug, attendanceMonth, opts).catch(() => null),
        listCustomerPortalCreditsBySession(selectedTenantSlug, opts).catch(() => null),
        listCustomerPortalPaymentsBySession(selectedTenantSlug, opts).catch(() => []),
      ]);
      if (requestId !== refreshSequence.current) return;
      setProfile(prof);
      setBookings(bks);
      setMonthlyAttendance(attendance);
      setCredits(crd);
      setPayments(pym);
    } catch (err) {
      if (requestId !== refreshSequence.current) return;
      setError(
        err instanceof Error
          ? err.message
          : t("Não foi possível carregar os dados do seu portal.", "Could not load customer portal data."),
      );
    } finally {
      if (requestId === refreshSequence.current) setLoading(false);
    }
  }, [session?.token, selectedTenantSlug, attendanceMonth, t]);

  useEffect(() => {
    void refreshData();
  }, [refreshData]);

  const handleLogout = async () => {
    if (session?.token) {
      try {
        await logoutCustomerPortal({ customerToken: session.token });
      } catch {
        /* Continue with local cleanup */
      }
    }
    clearCustomerSession();
    setSession(null);
    onNavigate("/cliente/login");
  };

  const handleChangePassword = async (e: FormEvent) => {
    e.preventDefault();
    setPasswordError("");
    setPasswordNotice("");
    if (!session?.token) return;

    if (newPassword.length < 8) {
      setPasswordError(t("A nova senha deve ter no mínimo 8 caracteres.", "New password must be at least 8 characters."));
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
    } catch (err) {
      setPasswordError(
        err instanceof Error
          ? err.message
          : t("Erro ao alterar senha. Verifique a senha atual.", "Error changing password. Check current password."),
      );
    } finally {
      setSavingPassword(false);
    }
  };

  const formatDate = (value: string) =>
    new Intl.DateTimeFormat(locale, { dateStyle: "medium", timeStyle: "short" }).format(new Date(value));

  const formatShortDate = (value: string) =>
    new Intl.DateTimeFormat(locale, { day: "2-digit", month: "short", year: "numeric" }).format(new Date(value));

  const formatTime = (value: string) =>
    new Intl.DateTimeFormat(locale, { hour: "2-digit", minute: "2-digit" }).format(new Date(value));

  const formatPaymentAmount = (amountMinor: number, currency: string) =>
    new Intl.NumberFormat(locale, { style: "currency", currency }).format(amountMinor / 100);

  const statusLabel = (status: string) =>
    ({
      CONFIRMED: t("Confirmado", "Confirmed"),
      COMPLETED: t("Realizado", "Completed"),
      CANCELLED: t("Cancelado", "Cancelled"),
      NO_SHOW: t("Não compareceu", "No-show"),
      PENDING: t("Aguardando confirmação", "Pending confirmation"),
    }[status] ?? status);

  const paymentStatusLabel = (providerCode: string, status: string) =>
    providerCode === "MANUAL" && status === "PAID"
      ? t("Recebido (registrado pela empresa)", "Received (recorded by business)")
      : ({
          PENDING: t("Pendente", "Pending"),
          PAID: t("Pago", "Paid"),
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

  const currentTenant =
    session.linkedTenants.find((t) => t.tenantSlug === selectedTenantSlug) || session.linkedTenants[0];

  // Calculations for quick metrics
  const nowMs = Date.now();
  const upcomingBookings = bookings
    .filter((b) => b.status === "CONFIRMED" || b.status === "PENDING")
    .filter((b) => new Date(b.startsAt).getTime() >= nowMs - 15 * 60 * 1000)
    .sort((a, b) => new Date(a.startsAt).getTime() - new Date(b.startsAt).getTime());

  const nextBooking = upcomingBookings[0] || null;

  const pastBookings = bookings
    .filter((b) => b.status === "COMPLETED" || b.status === "CANCELLED" || new Date(b.endsAt).getTime() < nowMs)
    .sort((a, b) => new Date(b.startsAt).getTime() - new Date(a.startsAt).getTime());

  const pendingPayments = payments.filter((p) => p.status === "PENDING" || p.status === "OVERDUE");
  const isFinanceUpToDate = pendingPayments.length === 0;

  const filteredBookings =
    bookingFilter === "UPCOMING"
      ? upcomingBookings
      : bookingFilter === "PAST"
        ? pastBookings
        : bookings;
  const attendanceProgress = monthlyAttendance?.monthlyClassTarget
    ? Math.min(100, Math.round((monthlyAttendance.attendedCount / monthlyAttendance.monthlyClassTarget) * 100))
    : 0;

  // WhatsApp click handler with pre-filled message
  const handleOpenWhatsApp = () => {
    const customerName = session.customer.fullName || "Cliente";
    const companyName = currentTenant ? currentTenant.tenantName : "Kovian";
    const text = encodeURIComponent(
      `Olá! Sou ${customerName}, cliente da ${companyName} no KOVIAN. Gostaria de tirar uma dúvida sobre meus atendimentos e agenda.`,
    );
    window.open(`https://wa.me/?text=${text}`, "_blank", "noopener,noreferrer");
  };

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
          padding: "10px 20px",
          display: "flex",
          justifyContent: "space-between",
          alignItems: "center",
          flexWrap: "wrap",
          gap: "12px",
          boxShadow: "0 1px 3px rgba(0,0,0,0.02)",
        }}
      >
        <div style={{ display: "flex", alignItems: "center", gap: "12px" }}>
          <KovianLogo size={30} />
          <div>
            <div style={{ display: "flex", alignItems: "center", gap: "8px" }}>
              <strong style={{ fontSize: "16px", color: "#004C4A", letterSpacing: "-0.02em" }}>KOVIAN</strong>
              <span
                style={{
                  fontSize: "10.5px",
                  fontWeight: 700,
                  background: "#E6FBF4",
                  color: "#008F78",
                  padding: "2px 8px",
                  borderRadius: "999px",
                  textTransform: "uppercase",
                  letterSpacing: "0.04em",
                }}
              >
                {t("Área do Cliente", "Customer Area")}
              </span>
            </div>
            <div style={{ fontSize: "12px", color: "#64748b", fontWeight: 500 }}>
              {currentTenant ? currentTenant.tenantName : "Workspace"}
            </div>
          </div>
        </div>

        {/* Action Controls in Topbar */}
        <div style={{ display: "flex", alignItems: "center", gap: "10px", flexWrap: "wrap" }}>
          {/* Linked Tenants Switcher (if customer has multiple) */}
          {session.linkedTenants.length > 1 && (
            <label style={{ display: "inline-flex", alignItems: "center", gap: "6px", fontSize: "12px", color: "#475569" }}>
              <Building2 size={13} style={{ color: "#008F78" }} />
              <select
                value={selectedTenantSlug}
                onChange={(e) => setSelectedTenantSlug(e.target.value)}
                style={{
                  padding: "5px 8px",
                  borderRadius: "6px",
                  border: "1px solid #cbd5e1",
                  fontSize: "11px",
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

          {/* Quick Action: Talk to Coach */}
          <button
            type="button"
            onClick={() => setShowContactModal(true)}
            title={t("Conversar com o treinador ou equipe", "Talk to coach or team")}
            style={{
              display: "inline-flex",
              alignItems: "center",
              gap: "5px",
              padding: "6px 10px",
              borderRadius: "7px",
              border: "1px solid #d1fae5",
              background: "#ecfdf5",
              color: "#065f46",
              fontSize: "11px",
              fontWeight: 700,
              cursor: "pointer",
            }}
          >
            <MessageCircle size={13} />
            <span className="hidden-sm">{t("Falar com Treinador", "Talk to Coach")}</span>
          </button>

          {/* Language Switcher (Compact & Discreet) */}

          {/* User profile identifier */}
          <div
            style={{
              display: "flex",
              alignItems: "center",
              gap: "6px",
              padding: "4px 8px",
              background: "#f1f5f9",
              borderRadius: "7px",
              fontSize: "11px",
            }}
          >
            <User size={13} style={{ color: "#008F78" }} />
            <strong style={{ color: "#1e293b", maxWidth: "120px", overflow: "hidden", textOverflow: "ellipsis", whiteSpace: "nowrap" }}>
              {session.customer.fullName}
            </strong>
          </div>

          {/* Logout Button */}
          <button
            type="button"
            onClick={() => void handleLogout()}
            style={{
              display: "inline-flex",
              alignItems: "center",
              gap: "4px",
              padding: "5px 9px",
              borderRadius: "6px",
              border: "1px solid #e2e8f0",
              background: "#ffffff",
              color: "#64748b",
              fontSize: "11px",
              fontWeight: 600,
              cursor: "pointer",
            }}
          >
            <LogOut size={13} />
            <span>{t("Sair", "Sign Out")}</span>
          </button>
        </div>
      </header>

      {/* MFIT-Style Tabbed Navigation Bar */}
      <nav
        aria-label={t("Navegação do Portal", "Portal Navigation")}
        style={{
          background: "#ffffff",
          borderBottom: "1px solid #e2e8f0",
          padding: "0 20px",
          display: "flex",
          gap: "8px",
          overflowX: "auto",
        }}
      >
        <button
          type="button"
          onClick={() => setActiveTab("overview")}
          style={{
            display: "inline-flex",
            alignItems: "center",
            gap: "7px",
            padding: "12px 14px",
            border: "none",
            borderBottom: activeTab === "overview" ? "3px solid #008F78" : "3px solid transparent",
            background: "transparent",
            color: activeTab === "overview" ? "#008F78" : "#64748b",
            fontSize: "13px",
            fontWeight: activeTab === "overview" ? 750 : 600,
            cursor: "pointer",
            whiteSpace: "nowrap",
          }}
        >
          <Calendar size={15} />
          <span>{t("Início", "Home")}</span>
        </button>

        <button
          type="button"
          onClick={() => setActiveTab("bookings")}
          style={{
            display: "inline-flex",
            alignItems: "center",
            gap: "7px",
            padding: "12px 14px",
            border: "none",
            borderBottom: activeTab === "bookings" ? "3px solid #008F78" : "3px solid transparent",
            background: "transparent",
            color: activeTab === "bookings" ? "#008F78" : "#64748b",
            fontSize: "13px",
            fontWeight: activeTab === "bookings" ? 750 : 600,
            cursor: "pointer",
            whiteSpace: "nowrap",
          }}
        >
          <CalendarDays size={15} />
          <span>{t("Agendamentos", "Appointments")}</span>
          {upcomingBookings.length > 0 && (
            <span style={{ fontSize: "10px", padding: "1px 6px", borderRadius: "999px", background: "#e0f2fe", color: "#0369a1", fontWeight: 700 }}>
              {upcomingBookings.length}
            </span>
          )}
        </button>

        <button
          type="button"
          onClick={() => setActiveTab("finance")}
          style={{
            display: "inline-flex",
            alignItems: "center",
            gap: "7px",
            padding: "12px 14px",
            border: "none",
            borderBottom: activeTab === "finance" ? "3px solid #008F78" : "3px solid transparent",
            background: "transparent",
            color: activeTab === "finance" ? "#008F78" : "#64748b",
            fontSize: "13px",
            fontWeight: activeTab === "finance" ? 750 : 600,
            cursor: "pointer",
            whiteSpace: "nowrap",
          }}
        >
          <CreditCard size={15} />
          <span>{t("Financeiro & Mensalidades", "Finance & Invoices")}</span>
          {!isFinanceUpToDate && (
            <span style={{ fontSize: "10px", padding: "1px 6px", borderRadius: "999px", background: "#fee2e2", color: "#b91c1c", fontWeight: 700 }}>
              {pendingPayments.length}
            </span>
          )}
        </button>

        <button
          type="button"
          onClick={() => setActiveTab("credits")}
          style={{
            display: "inline-flex",
            alignItems: "center",
            gap: "7px",
            padding: "12px 14px",
            border: "none",
            borderBottom: activeTab === "credits" ? "3px solid #008F78" : "3px solid transparent",
            background: "transparent",
            color: activeTab === "credits" ? "#008F78" : "#64748b",
            fontSize: "13px",
            fontWeight: activeTab === "credits" ? 750 : 600,
            cursor: "pointer",
            whiteSpace: "nowrap",
          }}
        >
          <Wallet size={15} />
          <span>{t("Créditos de Reposição", "Make-up Credits")}</span>
          {credits && credits.balance > 0 && (
            <span style={{ fontSize: "10px", padding: "1px 6px", borderRadius: "999px", background: "#E6FBF4", color: "#008F78", fontWeight: 700 }}>
              {credits.balance}
            </span>
          )}
        </button>

        <button
          type="button"
          onClick={() => setActiveTab("profile")}
          style={{
            display: "inline-flex",
            alignItems: "center",
            gap: "7px",
            padding: "12px 14px",
            border: "none",
            borderBottom: activeTab === "profile" ? "3px solid #008F78" : "3px solid transparent",
            background: "transparent",
            color: activeTab === "profile" ? "#008F78" : "#64748b",
            fontSize: "13px",
            fontWeight: activeTab === "profile" ? 750 : 600,
            cursor: "pointer",
            whiteSpace: "nowrap",
          }}
        >
          <User size={15} />
          <span>{t("Meu Perfil & Segurança", "Profile & Security")}</span>
        </button>
      </nav>

      {/* Main Container */}
      <main style={{ maxWidth: "1100px", margin: "0 auto", padding: "24px 18px", display: "grid", gap: "20px" }}>
        {/* Alerts and Notices */}
        {notice && (
          <div
            style={{
              padding: "12px 16px",
              borderRadius: "10px",
              background: "#f0fdf4",
              border: "1px solid #bbf7d0",
              color: "#166534",
              fontSize: "13px",
              display: "flex",
              justifyContent: "space-between",
              alignItems: "center",
            }}
          >
            <div style={{ display: "flex", alignItems: "center", gap: "8px" }}>
              <CheckCircle2 size={16} />
              <span>{notice}</span>
            </div>
            <button
              type="button"
              onClick={() => setNotice("")}
              style={{ background: "none", border: "none", color: "#166534", cursor: "pointer", padding: "2px" }}
            >
              <X size={15} />
            </button>
          </div>
        )}
        {error && (
          <div
            style={{
              padding: "12px 16px",
              borderRadius: "10px",
              background: "#fef2f2",
              border: "1px solid #fecaca",
              color: "#991b1b",
              fontSize: "13px",
              display: "flex",
              justifyContent: "space-between",
              alignItems: "center",
            }}
          >
            <div style={{ display: "flex", alignItems: "center", gap: "8px" }}>
              <AlertCircle size={16} />
              <span>{error}</span>
            </div>
            <button
              type="button"
              onClick={() => setError("")}
              style={{ background: "none", border: "none", color: "#991b1b", cursor: "pointer", padding: "2px" }}
            >
              <X size={15} />
            </button>
          </div>
        )}

        {/* ============================================================== */}
        {/* TAB 1: VISÃO GERAL (INÍCIO) */}
        {/* ============================================================== */}
        {activeTab === "overview" && (
          <div style={{ display: "grid", gap: "20px" }}>
            {/* Hero Welcome Card */}
            <div
              style={{
                background: "linear-gradient(135deg, #004C4A 0%, #008F78 100%)",
                color: "#ffffff",
                borderRadius: "16px",
                padding: "22px 24px",
                display: "flex",
                justifyContent: "space-between",
                alignItems: "center",
                flexWrap: "wrap",
                gap: "16px",
                boxShadow: "0 4px 20px rgba(0, 76, 74, 0.12)",
              }}
            >
              <div>
                <span
                  style={{
                    fontSize: "10.5px",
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
                  {t("BEM-VINDO AO SEU PORTAL", "WELCOME TO YOUR PORTAL")}
                </span>
                <h1 style={{ fontSize: "22px", fontWeight: 800, margin: 0, letterSpacing: "-0.02em" }}>
                  {t("Olá, {{name}}", "Hello, {{name}}").replace("{{name}}", session.customer.fullName)}
                </h1>
                <p style={{ margin: "5px 0 0", color: "rgba(255, 255, 255, 0.85)", fontSize: "13px", maxWidth: "600px" }}>
                  {t(
                    "Espaço exclusivo da empresa {{company}}. Acompanhe suas aulas, pagamentos e fale com sua equipe.",
                    "Exclusive workspace for {{company}}. Track sessions, payments, and communicate with your team.",
                  ).replace("{{company}}", currentTenant?.tenantName || "KOVIAN")}
                </p>
              </div>

              <div style={{ display: "flex", gap: "8px", flexWrap: "wrap" }}>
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
                    borderRadius: "8px",
                    padding: "7px 12px",
                    fontSize: "12px",
                    fontWeight: 600,
                    cursor: "pointer",
                  }}
                >
                  <RefreshCw size={12} className={loading ? "spin" : ""} />
                  <span>{t("Atualizar", "Refresh")}</span>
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
                    borderRadius: "8px",
                    padding: "7px 13px",
                    fontSize: "12px",
                    fontWeight: 750,
                    cursor: "pointer",
                    boxShadow: "0 2px 8px rgba(0,217,169,0.3)",
                  }}
                >
                  <CalendarDays size={13} />
                  <span>{t("Agendar Atendimento", "Book Appointment")}</span>
                </button>
              </div>
            </div>

            {/* MONTHLY ATTENDANCE AND PLAN GOAL */}
            <section style={{ background: "#ffffff", borderRadius: "14px", padding: "20px", border: "1px solid #e2e8f0", boxShadow: "0 2px 6px rgba(0,0,0,0.03)", display: "grid", gap: "16px" }}>
              <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", gap: "12px", flexWrap: "wrap" }}>
                <div>
                  <h2 style={{ fontSize: "16px", fontWeight: 800, margin: 0 }}>{t("Meu progresso no mês", "My monthly progress")}</h2>
                  <p style={{ margin: "5px 0 0", color: "#64748b", fontSize: "12px" }}>
                    {monthlyAttendance?.planName
                      ? t("Plano ativo: {{plan}}", "Active plan: {{plan}}").replace("{{plan}}", monthlyAttendance.planName)
                      : t("Acompanhe as aulas com presença confirmada.", "Track classes with confirmed attendance.")}
                  </p>
                </div>
                <label style={{ display: "grid", gap: "4px", color: "#64748b", fontSize: "11px", fontWeight: 700 }}>
                  {t("Mês", "Month")}
                  <input aria-label={t("Mês de referência", "Reference month")} type="month" value={attendanceMonth}
                    onChange={(event) => setAttendanceMonth(event.target.value)}
                    style={{ border: "1px solid #cbd5e1", borderRadius: "8px", padding: "8px 10px", color: "#0f172a", font: "inherit" }} />
                </label>
              </div>
              {monthlyAttendance ? (
                <>
                  <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(130px, 1fr))", gap: "10px" }}>
                    <div style={{ background: "#f0fdfa", border: "1px solid #ccfbf1", borderRadius: "10px", padding: "13px" }}>
                      <strong style={{ display: "block", fontSize: "26px", lineHeight: 1.1, color: "#0f766e" }}>{monthlyAttendance.attendedCount}</strong>
                      <span style={{ display: "block", marginTop: "5px", color: "#475569", fontSize: "12px" }}>{t("Aulas realizadas", "Classes attended")}</span>
                    </div>
                    <div style={{ background: "#fff7ed", border: "1px solid #fed7aa", borderRadius: "10px", padding: "13px" }}>
                      <strong style={{ display: "block", fontSize: "26px", lineHeight: 1.1, color: "#c2410c" }}>{monthlyAttendance.missedCount}</strong>
                      <span style={{ display: "block", marginTop: "5px", color: "#475569", fontSize: "12px" }}>{t("Faltas registradas", "Absences recorded")}</span>
                    </div>
                    {monthlyAttendance.monthlyClassTarget !== null && (
                      <div style={{ background: "#f8fafc", border: "1px solid #e2e8f0", borderRadius: "10px", padding: "13px" }}>
                        <strong style={{ display: "block", fontSize: "26px", lineHeight: 1.1, color: "#0f172a" }}>{monthlyAttendance.monthlyClassTarget}</strong>
                        <span style={{ display: "block", marginTop: "5px", color: "#475569", fontSize: "12px" }}>{t("Meta do plano", "Plan target")}</span>
                      </div>
                    )}
                  </div>
                  {monthlyAttendance.monthlyClassTarget !== null ? (
                    <div style={{ display: "grid", gap: "8px" }}>
                      <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", gap: "10px", flexWrap: "wrap" }}>
                        <strong style={{ fontSize: "13px" }}>{monthlyAttendance.attendedCount} / {monthlyAttendance.monthlyClassTarget} {t("aulas", "classes")}</strong>
                        <span style={{ fontSize: "12px", fontWeight: 800, color: monthlyAttendance.goalReached ? "#0f766e" : "#475569" }}>
                          {monthlyAttendance.goalReached ? t("Meta concluída", "Goal completed") : t("Faltam {{count}} aulas", "{{count}} classes remaining").replace("{{count}}", String(monthlyAttendance.remainingCount ?? 0))}
                        </span>
                        <span style={{ fontSize: "12px", fontWeight: 800, color: "#0f766e" }}>
                          {String(attendanceProgress) + "% " + t("concluído", "complete")}
                        </span>
                      </div>
                      <div role="progressbar" aria-label={t("Progresso da meta mensal", "Monthly goal progress")} aria-valuemin={0} aria-valuemax={100} aria-valuenow={attendanceProgress}
                        style={{ height: "10px", background: "#e2e8f0", borderRadius: "999px", overflow: "hidden" }}>
                        <div style={{ width: String(attendanceProgress) + "%", height: "100%", background: "#0f9f87", borderRadius: "999px", transition: "width 180ms ease" }} />
                      </div>
                    </div>
                  ) : (
                    <p style={{ margin: 0, padding: "11px 13px", background: "#f8fafc", borderRadius: "9px", color: "#64748b", fontSize: "12px" }}>
                      {t("Este plano ainda não possui uma meta mensal de aulas cadastrada. As presenças continuam sendo contabilizadas.", "This plan does not have a monthly class target yet. Attendance is still being counted.")}
                    </p>
                  )}
                  <div style={{ display: "grid", gap: "9px" }}>
                    <h3 style={{ margin: 0, fontSize: "13px", fontWeight: 800 }}>{t("Aulas do mês", "Classes this month")}</h3>
                    {monthlyAttendance.records.length === 0 ? (
                      <p style={{ margin: 0, color: "#94a3b8", fontSize: "12px" }}>{t("Nenhuma presença ou falta foi registrada neste mês.", "No attendance or absence has been recorded this month.")}</p>
                    ) : monthlyAttendance.records.map((record) => (
                      <div key={record.type + "-" + record.id} style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: "12px", padding: "10px 0", borderTop: "1px solid #f1f5f9" }}>
                        <div style={{ minWidth: 0 }}>
                          <strong style={{ display: "block", fontSize: "12px", color: "#0f172a" }}>{record.className}</strong>
                          <span style={{ display: "block", marginTop: "3px", color: "#64748b", fontSize: "11px" }}>
                            {new Intl.DateTimeFormat(locale, { dateStyle: "medium", timeZone: monthlyAttendance.timezone }).format(new Date(record.startsAt))}
                            {" · "}
                            {new Intl.DateTimeFormat(locale, { timeStyle: "short", timeZone: monthlyAttendance.timezone }).format(new Date(record.startsAt))}
                            {" · "}
                            {record.type === "GROUP" ? t("Turma", "Group class") : t("Individual", "Individual")}
                          </span>
                        </div>
                        <span style={{ flexShrink: 0, padding: "4px 8px", borderRadius: "999px", fontSize: "10px", fontWeight: 800, color: record.status === "ATTENDED" ? "#0f766e" : "#b45309", background: record.status === "ATTENDED" ? "#ccfbf1" : "#ffedd5" }}>
                          {record.status === "ATTENDED" ? t("Presente", "Attended") : t("Falta", "Absent")}
                        </span>
                      </div>
                    ))}
                  </div>
                </>
              ) : (
                <p style={{ margin: 0, color: "#64748b", fontSize: "12px" }}>{t("Não foi possível carregar o resumo de aulas deste mês. Atualize o portal para tentar novamente.", "Could not load this month's attendance summary. Refresh the portal to try again.")}</p>
              )}
            </section>

            {/* UPCOMING APPOINTMENT HIGHLIGHT (MFIT style) */}
            <div
              style={{
                background: "#ffffff",
                borderRadius: "14px",
                padding: "20px",
                border: "1px solid #e2e8f0",
                boxShadow: "0 2px 6px rgba(0,0,0,0.03)",
              }}
            >
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "14px" }}>
                <div style={{ display: "flex", alignItems: "center", gap: "8px" }}>
                  <Clock size={16} style={{ color: "#008F78" }} />
                  <h2 style={{ fontSize: "16px", fontWeight: 700, margin: 0 }}>
                    {t("Próximo Atendimento em Destaque", "Upcoming Appointment")}
                  </h2>
                </div>
                {upcomingBookings.length > 1 && (
                  <button
                    type="button"
                    onClick={() => setActiveTab("bookings")}
                    style={{ background: "none", border: "none", color: "#008F78", fontSize: "12px", fontWeight: 600, cursor: "pointer", display: "inline-flex", alignItems: "center", gap: "4px" }}
                  >
                    <span>{t("Ver todos ({{count}})", "View all ({{count}})").replace("{{count}}", String(upcomingBookings.length))}</span>
                    <ChevronRight size={14} />
                  </button>
                )}
              </div>

              {nextBooking ? (
                <div
                  style={{
                    background: "#f8fafc",
                    border: "1px solid #e2e8f0",
                    borderRadius: "12px",
                    padding: "16px 18px",
                    display: "flex",
                    justifyContent: "space-between",
                    alignItems: "center",
                    flexWrap: "wrap",
                    gap: "14px",
                  }}
                >
                  <div>
                    <span style={{ fontSize: "11px", fontWeight: 700, color: "#008F78", textTransform: "uppercase", letterSpacing: "0.04em" }}>
                      {t("CONFIRMADO NA SUA AGENDA", "CONFIRMED ON SCHEDULE")}
                    </span>
                    <h3 style={{ fontSize: "17px", fontWeight: 800, color: "#0f172a", margin: "4px 0 6px" }}>
                      {nextBooking.serviceName}
                    </h3>
                    <div style={{ display: "flex", alignItems: "center", gap: "12px", color: "#475569", fontSize: "13px" }}>
                      <span style={{ display: "inline-flex", alignItems: "center", gap: "5px" }}>
                        <Calendar size={14} style={{ color: "#64748b" }} />
                        <strong>{formatDate(nextBooking.startsAt)}</strong>
                      </span>
                      <span>·</span>
                      <span style={{ display: "inline-flex", alignItems: "center", gap: "5px" }}>
                        <Clock size={14} style={{ color: "#64748b" }} />
                        <span>{t("até {{end}}", "until {{end}}").replace("{{end}}", formatTime(nextBooking.endsAt))}</span>
                      </span>
                    </div>
                  </div>

                  <div style={{ display: "flex", gap: "8px" }}>
                    <button
                      type="button"
                      onClick={() => setBookingToCancel(nextBooking)}
                      style={{
                        padding: "7px 12px",
                        borderRadius: "7px",
                        border: "1px solid #fecaca",
                        background: "#fff",
                        color: "#b91c1c",
                        fontSize: "12px",
                        fontWeight: 600,
                        cursor: "pointer",
                      }}
                    >
                      {t("Cancelar horário", "Cancel slot")}
                    </button>
                    <button
                      type="button"
                      onClick={() => setShowContactModal(true)}
                      style={{
                        padding: "7px 12px",
                        borderRadius: "7px",
                        border: "1px solid #cbd5e1",
                        background: "#fff",
                        color: "#334155",
                        fontSize: "12px",
                        fontWeight: 600,
                        cursor: "pointer",
                        display: "inline-flex",
                        alignItems: "center",
                        gap: "5px",
                      }}
                    >
                      <MessageCircle size={13} />
                      <span>{t("Falar com treinador", "Message coach")}</span>
                    </button>
                  </div>
                </div>
              ) : (
                <div style={{ padding: "24px", textAlign: "center", color: "#64748b", background: "#f8fafc", borderRadius: "10px" }}>
                  <CalendarDays size={32} style={{ margin: "0 auto 8px", color: "#cbd5e1" }} />
                  <p style={{ margin: "0 0 10px", fontSize: "13px" }}>
                    {t("Você não possui nenhum atendimento futuro agendado no momento.", "You have no upcoming appointments scheduled.")}
                  </p>
                  <button
                    type="button"
                    onClick={() => void handleOpenBookingModal()}
                    style={{
                      padding: "8px 16px",
                      borderRadius: "8px",
                      border: "none",
                      background: "#008F78",
                      color: "#fff",
                      fontSize: "12px",
                      fontWeight: 700,
                      cursor: "pointer",
                    }}
                  >
                    {t("Agendar primeiro atendimento", "Book appointment now")}
                  </button>
                </div>
              )}
            </div>

            {/* THREE QUICK METRIC CARDS */}
            <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(260px, 1fr))", gap: "14px" }}>
              {/* Financial Status Card */}
              <article
                style={{
                  background: "#ffffff",
                  borderRadius: "14px",
                  padding: "18px 20px",
                  border: "1px solid #e2e8f0",
                  boxShadow: "0 2px 5px rgba(0,0,0,0.02)",
                  cursor: "pointer",
                }}
                onClick={() => setActiveTab("finance")}
              >
                <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", marginBottom: "8px" }}>
                  <span style={{ fontSize: "12px", fontWeight: 700, color: "#64748b", textTransform: "uppercase" }}>
                    {t("Situação Financeira", "Financial Status")}
                  </span>
                  <CreditCard size={17} style={{ color: isFinanceUpToDate ? "#10b981" : "#ef4444" }} />
                </div>
                <div style={{ fontSize: "20px", fontWeight: 800, color: isFinanceUpToDate ? "#15803d" : "#b91c1c", margin: "4px 0" }}>
                  {isFinanceUpToDate ? t("Mensalidades em dia", "Up to date") : t("{{count}} pendência(s)", "{{count}} pending").replace("{{count}}", String(pendingPayments.length))}
                </div>
                <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", marginTop: "8px", fontSize: "11px", color: "#64748b" }}>
                  <span>{isFinanceUpToDate ? t("Nenhum débito em aberto", "No pending charges") : t("Clique para regularizar", "Click to settle")}</span>
                  <ChevronRight size={13} />
                </div>
              </article>

              {/* Make-up Credits Card */}
              <article
                style={{
                  background: "#ffffff",
                  borderRadius: "14px",
                  padding: "18px 20px",
                  border: "1px solid #e2e8f0",
                  boxShadow: "0 2px 5px rgba(0,0,0,0.02)",
                  cursor: "pointer",
                }}
                onClick={() => setActiveTab("credits")}
              >
                <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", marginBottom: "8px" }}>
                  <span style={{ fontSize: "12px", fontWeight: 700, color: "#64748b", textTransform: "uppercase" }}>
                    {t("Créditos de Reposição", "Make-up Credits")}
                  </span>
                  <Wallet size={17} style={{ color: "#008F78" }} />
                </div>
                <div style={{ fontSize: "26px", fontWeight: 800, color: "#004C4A", margin: "2px 0" }}>
                  {credits?.balance ?? 0}
                </div>
                <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", marginTop: "8px", fontSize: "11px", color: "#64748b" }}>
                  <span>{t("Disponíveis para reposição", "Available to book")}</span>
                  <ChevronRight size={13} />
                </div>
              </article>

              {/* Coach / Trainer Contact Card */}
              <article
                style={{
                  background: "#ffffff",
                  borderRadius: "14px",
                  padding: "18px 20px",
                  border: "1px solid #e2e8f0",
                  boxShadow: "0 2px 5px rgba(0,0,0,0.02)",
                  cursor: "pointer",
                }}
                onClick={() => setShowContactModal(true)}
              >
                <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", marginBottom: "8px" }}>
                  <span style={{ fontSize: "12px", fontWeight: 700, color: "#64748b", textTransform: "uppercase" }}>
                    {t("Contato Profissional", "Trainer Contact")}
                  </span>
                  <MessageCircle size={17} style={{ color: "#059669" }} />
                </div>
                <div style={{ fontSize: "16px", fontWeight: 800, color: "#0f172a", margin: "6px 0 2px" }}>
                  {t("Falar com o Treinador", "Message Coach")}
                </div>
                <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", marginTop: "8px", fontSize: "11px", color: "#059669", fontWeight: 600 }}>
                  <span>{t("Via WhatsApp ou E-mail", "Via WhatsApp or Email")}</span>
                  <ChevronRight size={13} />
                </div>
              </article>
            </div>

            {/* QUICK ACTIONS ROW */}
            <div
              style={{
                background: "#ffffff",
                borderRadius: "14px",
                padding: "20px",
                border: "1px solid #e2e8f0",
              }}
            >
              <h3 style={{ fontSize: "14px", fontWeight: 700, margin: "0 0 12px", color: "#334155" }}>
                {t("Ações Rápidas", "Quick Actions")}
              </h3>
              <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(200px, 1fr))", gap: "10px" }}>
                <button
                  type="button"
                  onClick={() => void handleOpenBookingModal()}
                  style={{
                    display: "flex",
                    alignItems: "center",
                    gap: "10px",
                    padding: "12px 14px",
                    borderRadius: "10px",
                    border: "1px solid #e2e8f0",
                    background: "#f8fafc",
                    color: "#0f172a",
                    fontSize: "12px",
                    fontWeight: 700,
                    cursor: "pointer",
                    textAlign: "left",
                  }}
                >
                  <div style={{ width: "32px", height: "32px", borderRadius: "8px", background: "#E6FBF4", color: "#008F78", display: "grid", placeItems: "center", flexShrink: 0 }}>
                    <Plus size={16} />
                  </div>
                  <div>
                    <div>{t("Novo Agendamento", "New Booking")}</div>
                    <small style={{ color: "#64748b", fontWeight: 400 }}>{t("Escolha serviço e horário", "Choose slot")}</small>
                  </div>
                </button>

                <button
                  type="button"
                  onClick={() => setShowContactModal(true)}
                  style={{
                    display: "flex",
                    alignItems: "center",
                    gap: "10px",
                    padding: "12px 14px",
                    borderRadius: "10px",
                    border: "1px solid #e2e8f0",
                    background: "#f8fafc",
                    color: "#0f172a",
                    fontSize: "12px",
                    fontWeight: 700,
                    cursor: "pointer",
                    textAlign: "left",
                  }}
                >
                  <div style={{ width: "32px", height: "32px", borderRadius: "8px", background: "#ecfdf5", color: "#059669", display: "grid", placeItems: "center", flexShrink: 0 }}>
                    <MessageCircle size={16} />
                  </div>
                  <div>
                    <div>{t("Conversar com Treinador", "Message Trainer")}</div>
                    <small style={{ color: "#64748b", fontWeight: 400 }}>{t("WhatsApp direto e seguro", "Direct WhatsApp")}</small>
                  </div>
                </button>

                <button
                  type="button"
                  onClick={() => setActiveTab("finance")}
                  style={{
                    display: "flex",
                    alignItems: "center",
                    gap: "10px",
                    padding: "12px 14px",
                    borderRadius: "10px",
                    border: "1px solid #e2e8f0",
                    background: "#f8fafc",
                    color: "#0f172a",
                    fontSize: "12px",
                    fontWeight: 700,
                    cursor: "pointer",
                    textAlign: "left",
                  }}
                >
                  <div style={{ width: "32px", height: "32px", borderRadius: "8px", background: "#fef3c7", color: "#b45309", display: "grid", placeItems: "center", flexShrink: 0 }}>
                    <CreditCard size={16} />
                  </div>
                  <div>
                    <div>{t("Ver Mensalidades", "View Invoices")}</div>
                    <small style={{ color: "#64748b", fontWeight: 400 }}>{t("Histórico e regularização", "History & status")}</small>
                  </div>
                </button>

                <button
                  type="button"
                  onClick={() => setActiveTab("credits")}
                  style={{
                    display: "flex",
                    alignItems: "center",
                    gap: "10px",
                    padding: "12px 14px",
                    borderRadius: "10px",
                    border: "1px solid #e2e8f0",
                    background: "#f8fafc",
                    color: "#0f172a",
                    fontSize: "12px",
                    fontWeight: 700,
                    cursor: "pointer",
                    textAlign: "left",
                  }}
                >
                  <div style={{ width: "32px", height: "32px", borderRadius: "8px", background: "#e0e7ff", color: "#4338ca", display: "grid", placeItems: "center", flexShrink: 0 }}>
                    <Wallet size={16} />
                  </div>
                  <div>
                    <div>{t("Consultar Reposições", "Make-up Balance")}</div>
                    <small style={{ color: "#64748b", fontWeight: 400 }}>{t("Saldo e regras de uso", "Rules & ledger")}</small>
                  </div>
                </button>
              </div>
            </div>
          </div>
        )}

        {/* ============================================================== */}
        {/* TAB 2: AGENDAMENTOS */}
        {/* ============================================================== */}
        {activeTab === "bookings" && (
          <div style={{ display: "grid", gap: "16px" }}>
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: "10px" }}>
              <div>
                <h2 style={{ fontSize: "18px", fontWeight: 800, margin: 0, color: "#0f172a" }}>
                  {t("Seus Agendamentos", "Your Appointments")}
                </h2>
                <p style={{ margin: "4px 0 0", fontSize: "12px", color: "#64748b" }}>
                  {t(
                    "Consulte seus horários futuros e passados. Cancelamentos com antecedência geram crédito de reposição.",
                    "View upcoming and completed slots. Timely cancellations grant make-up credit.",
                  )}
                </p>
              </div>

              <div style={{ display: "flex", gap: "8px" }}>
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
                  <span>{t("Novo Agendamento", "Book Slot")}</span>
                </button>
              </div>
            </div>

            {/* Filter Buttons */}
            <div style={{ display: "flex", gap: "6px" }}>
              <button
                type="button"
                onClick={() => setBookingFilter("ALL")}
                style={{
                  padding: "6px 12px",
                  borderRadius: "6px",
                  border: bookingFilter === "ALL" ? "1px solid #008F78" : "1px solid #e2e8f0",
                  background: bookingFilter === "ALL" ? "#E6FBF4" : "#fff",
                  color: bookingFilter === "ALL" ? "#006B5B" : "#475569",
                  fontSize: "12px",
                  fontWeight: 650,
                  cursor: "pointer",
                }}
              >
                {t("Todos ({{count}})", "All ({{count}})").replace("{{count}}", String(bookings.length))}
              </button>
              <button
                type="button"
                onClick={() => setBookingFilter("UPCOMING")}
                style={{
                  padding: "6px 12px",
                  borderRadius: "6px",
                  border: bookingFilter === "UPCOMING" ? "1px solid #008F78" : "1px solid #e2e8f0",
                  background: bookingFilter === "UPCOMING" ? "#E6FBF4" : "#fff",
                  color: bookingFilter === "UPCOMING" ? "#006B5B" : "#475569",
                  fontSize: "12px",
                  fontWeight: 650,
                  cursor: "pointer",
                }}
              >
                {t("Próximos ({{count}})", "Upcoming ({{count}})").replace("{{count}}", String(upcomingBookings.length))}
              </button>
              <button
                type="button"
                onClick={() => setBookingFilter("PAST")}
                style={{
                  padding: "6px 12px",
                  borderRadius: "6px",
                  border: bookingFilter === "PAST" ? "1px solid #008F78" : "1px solid #e2e8f0",
                  background: bookingFilter === "PAST" ? "#E6FBF4" : "#fff",
                  color: bookingFilter === "PAST" ? "#006B5B" : "#475569",
                  fontSize: "12px",
                  fontWeight: 650,
                  cursor: "pointer",
                }}
              >
                {t("Histórico ({{count}})", "Past ({{count}})").replace("{{count}}", String(pastBookings.length))}
              </button>
            </div>

            {loading ? (
              <p style={{ color: "#64748b", fontSize: "13px" }}>{t("Carregando agendamentos…", "Loading appointments…")}</p>
            ) : filteredBookings.length === 0 ? (
              <div style={{ padding: "36px 16px", textAlign: "center", color: "#64748b", background: "#ffffff", borderRadius: "14px", border: "1px solid #e2e8f0" }}>
                <CalendarDays size={36} style={{ margin: "0 auto 8px", color: "#cbd5e1" }} />
                <p style={{ margin: "0 0 12px", fontSize: "14px" }}>
                  {t("Nenhum agendamento encontrado para este filtro.", "No appointments found for this filter.")}
                </p>
                <button
                  type="button"
                  onClick={() => void handleOpenBookingModal()}
                  style={{
                    padding: "7px 14px",
                    borderRadius: "7px",
                    border: "none",
                    background: "#008F78",
                    color: "#fff",
                    fontSize: "12px",
                    fontWeight: 700,
                    cursor: "pointer",
                  }}
                >
                  {t("Agendar agora", "Book now")}
                </button>
              </div>
            ) : (
              <div style={{ display: "grid", gap: "10px" }}>
                {filteredBookings.map((booking) => {
                  const isFuture = new Date(booking.startsAt).getTime() > Date.now();
                  const canCancel = isFuture && (booking.status === "CONFIRMED" || booking.status === "PENDING");

                  return (
                    <div
                      key={booking.id}
                      style={{
                        display: "flex",
                        justifyContent: "space-between",
                        alignItems: "center",
                        padding: "14px 18px",
                        borderRadius: "12px",
                        border: "1px solid #e2e8f0",
                        background: "#ffffff",
                        flexWrap: "wrap",
                        gap: "12px",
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

                      <div style={{ display: "flex", alignItems: "center", gap: "10px" }}>
                        <span
                          style={{
                            fontSize: "11px",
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

                        {canCancel && (
                          <button
                            type="button"
                            onClick={() => setBookingToCancel(booking)}
                            style={{
                              padding: "5px 10px",
                              borderRadius: "6px",
                              border: "1px solid #fecaca",
                              background: "#fff",
                              color: "#b91c1c",
                              fontSize: "11px",
                              fontWeight: 650,
                              cursor: "pointer",
                            }}
                          >
                            {t("Cancelar", "Cancel")}
                          </button>
                        )}
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        )}

        {/* ============================================================== */}
        {/* TAB 3: FINANCEIRO & MENSALIDADES */}
        {/* ============================================================== */}
        {activeTab === "finance" && (
          <div style={{ display: "grid", gap: "16px" }}>
            <div>
              <h2 style={{ fontSize: "18px", fontWeight: 800, margin: 0, color: "#0f172a" }}>
                {t("Financeiro e Mensalidades", "Charges and Invoices")}
              </h2>
              <p style={{ margin: "4px 0 0", fontSize: "12px", color: "#64748b" }}>
                {t(
                  "Acompanhe o status das suas cobranças, planos contratados e histórico de pagamentos confirmados.",
                  "Track invoice statuses, contracted services, and verified payment history.",
                )}
              </p>
            </div>

            {/* Financial Overview Card */}
            <div
              style={{
                background: "#ffffff",
                borderRadius: "14px",
                padding: "20px",
                border: "1px solid #e2e8f0",
                display: "grid",
                gridTemplateColumns: "repeat(auto-fit, minmax(200px, 1fr))",
                gap: "16px",
              }}
            >
              <div>
                <span style={{ fontSize: "11px", color: "#64748b", fontWeight: 700, textTransform: "uppercase" }}>
                  {t("Situação das Mensalidades", "Invoice Status")}
                </span>
                <div style={{ fontSize: "18px", fontWeight: 800, color: isFinanceUpToDate ? "#15803d" : "#b91c1c", marginTop: "4px" }}>
                  {isFinanceUpToDate ? t("Tudo em dia ✓", "All up to date ✓") : t("Possui mensalidade em aberto", "Pending invoice")}
                </div>
              </div>

              <div>
                <span style={{ fontSize: "11px", color: "#64748b", fontWeight: 700, textTransform: "uppercase" }}>
                  {t("Total Pago", "Total Paid")}
                </span>
                <div style={{ fontSize: "18px", fontWeight: 800, color: "#0f172a", marginTop: "4px" }}>
                  {payments.filter((p) => p.status === "PAID").length} {t("fatura(s) liquidada(s)", "paid")}
                </div>
              </div>

              <div>
                <span style={{ fontSize: "11px", color: "#64748b", fontWeight: 700, textTransform: "uppercase" }}>
                  {t("Pendências", "Pending")}
                </span>
                <div style={{ fontSize: "18px", fontWeight: 800, color: pendingPayments.length > 0 ? "#b91c1c" : "#64748b", marginTop: "4px" }}>
                  {pendingPayments.length} {t("em aberto", "open")}
                </div>
              </div>
            </div>

            {loading ? (
              <p style={{ color: "#64748b", fontSize: "13px" }}>{t("Carregando cobranças…", "Loading payments…")}</p>
            ) : payments.length === 0 ? (
              <div style={{ padding: "36px 16px", textAlign: "center", color: "#64748b", background: "#ffffff", borderRadius: "14px", border: "1px solid #e2e8f0" }}>
                <CreditCard size={36} style={{ margin: "0 auto 8px", color: "#cbd5e1" }} />
                <p style={{ margin: 0, fontSize: "14px" }}>
                  {t("Nenhuma cobrança registrada neste workspace.", "No charges recorded in this workspace.")}
                </p>
              </div>
            ) : (
              <div style={{ display: "grid", gap: "10px" }}>
                {payments.map((p) => {
                  const isPending = p.status === "PENDING" || p.status === "OVERDUE";
                  return (
                    <div
                      key={p.id}
                      style={{
                        display: "flex",
                        justifyContent: "space-between",
                        alignItems: "center",
                        padding: "14px 18px",
                        borderRadius: "12px",
                        border: "1px solid #e2e8f0",
                        background: "#ffffff",
                        flexWrap: "wrap",
                        gap: "12px",
                      }}
                    >
                      <div>
                        <strong style={{ fontSize: "15px", color: "#0f172a" }}>
                          {p.description || t("Atendimento / Mensalidade", "Service / Invoice")}
                        </strong>
                        <div style={{ fontSize: "12px", color: "#64748b", marginTop: "3px" }}>
                          <span>{t("Vencimento:", "Due:")} <strong>{p.dueAt ? formatDate(p.dueAt) : "—"}</strong></span>
                          {p.paidAt && (
                            <>
                              <span style={{ margin: "0 6px" }}>·</span>
                              <span>{t("Recebido em:", "Paid at:")} {formatDate(p.paidAt)}</span>
                            </>
                          )}
                        </div>
                      </div>

                      <div style={{ display: "flex", alignItems: "center", gap: "14px" }}>
                        <div style={{ textAlign: "right" }}>
                          <div style={{ fontSize: "16px", fontWeight: 800, color: "#0f172a" }}>
                            {formatPaymentAmount(p.amountMinor, p.currency)}
                          </div>
                          <span
                            style={{
                              fontSize: "11px",
                              fontWeight: 700,
                              padding: "2px 8px",
                              borderRadius: "999px",
                              background: p.status === "PAID" ? "#f0fdf4" : p.status === "OVERDUE" ? "#fef2f2" : "#fefce8",
                              color: p.status === "PAID" ? "#166534" : p.status === "OVERDUE" ? "#991b1b" : "#854d0e",
                              display: "inline-block",
                              marginTop: "2px",
                            }}
                          >
                            {paymentStatusLabel(p.providerCode, p.status)}
                          </span>
                        </div>

                        {isPending && (
                          <button
                            type="button"
                            onClick={() => setPaymentToSettle(p)}
                            style={{
                              padding: "7px 14px",
                              borderRadius: "7px",
                              border: "none",
                              background: "#008F78",
                              color: "#fff",
                              fontSize: "12px",
                              fontWeight: 700,
                              cursor: "pointer",
                            }}
                          >
                            {t("Regularizar", "Pay / Settle")}
                          </button>
                        )}
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        )}

        {/* ============================================================== */}
        {/* TAB 4: CRÉDITOS DE REPOSIÇÃO */}
        {/* ============================================================== */}
        {activeTab === "credits" && (
          <div style={{ display: "grid", gap: "16px" }}>
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: "10px" }}>
              <div>
                <h2 style={{ fontSize: "18px", fontWeight: 800, margin: 0, color: "#0f172a" }}>
                  {t("Créditos de Reposição de Aulas", "Class Make-up Credits")}
                </h2>
                <p style={{ margin: "4px 0 0", fontSize: "12px", color: "#64748b" }}>
                  {t(
                    "Utilize seus créditos acumulados para reagendar aulas sem custo adicional, conforme a política da empresa.",
                    "Use your available credits to reschedule sessions without additional cost according to company policy.",
                  )}
                </p>
              </div>

              {credits && credits.balance > 0 && (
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
                  <CalendarDays size={14} />
                  <span>{t("Usar crédito para agendar", "Use credit to book")}</span>
                </button>
              )}
            </div>

            {/* Credit Balance & Policy Card */}
            <div
              style={{
                background: "#ffffff",
                borderRadius: "14px",
                padding: "20px 24px",
                border: "1px solid #e2e8f0",
                display: "grid",
                gridTemplateColumns: "repeat(auto-fit, minmax(240px, 1fr))",
                gap: "20px",
                alignItems: "center",
              }}
            >
              <div>
                <span style={{ fontSize: "11px", color: "#64748b", fontWeight: 700, textTransform: "uppercase" }}>
                  {t("Saldo Disponível", "Available Balance")}
                </span>
                <div style={{ fontSize: "36px", fontWeight: 900, color: "#004C4A", letterSpacing: "-0.02em" }}>
                  {credits?.balance ?? 0}
                </div>
                <small style={{ color: "#64748b" }}>
                  {t("crédito(s) válidos para agendamento de reposição", "credit(s) valid for make-up bookings")}
                </small>
              </div>

              <div style={{ background: "#f8fafc", padding: "14px", borderRadius: "10px", border: "1px solid #e2e8f0", fontSize: "12px", color: "#475569", lineHeight: 1.6 }}>
                <strong style={{ display: "block", color: "#0f172a", marginBottom: "4px" }}>
                  {t("Como funciona a reposição?", "How make-up credits work:")}
                </strong>
                <span>
                  {t(
                    "Cancelamentos realizados com antecedência mínima de 2 horas geram 1 crédito de reposição automático para que você não perca seu atendimento.",
                    "Cancellations made at least 2 hours in advance generate 1 automatic make-up credit so you never lose your workout.",
                  )}
                </span>
              </div>
            </div>

            {/* Ledger Entries */}
            <div
              style={{
                background: "#ffffff",
                borderRadius: "14px",
                padding: "20px",
                border: "1px solid #e2e8f0",
              }}
            >
              <h3 style={{ fontSize: "15px", fontWeight: 700, margin: "0 0 14px", color: "#0f172a" }}>
                {t("Extrato de Movimentações de Crédito", "Credit Activity Ledger")}
              </h3>

              {!credits || credits.entries.length === 0 ? (
                <div style={{ padding: "28px 16px", textAlign: "center", color: "#64748b", background: "#f8fafc", borderRadius: "10px" }}>
                  <Wallet size={32} style={{ margin: "0 auto 8px", color: "#cbd5e1" }} />
                  <p style={{ margin: 0, fontSize: "13px" }}>
                    {t("Nenhuma movimentação de crédito registrada ainda.", "No credit entries recorded yet.")}
                  </p>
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
                        padding: "12px 14px",
                        borderBottom: "1px solid #f1f5f9",
                      }}
                    >
                      <div>
                        <strong style={{ fontSize: "14px", color: entry.direction > 0 ? "#166534" : "#991b1b" }}>
                          {entry.direction > 0 ? "+" : "−"}
                          {entry.quantity} {creditTypeLabel(entry.type)}
                        </strong>
                        <div style={{ fontSize: "12px", color: "#64748b", marginTop: "3px" }}>
                          {entry.reason || t("Sem observação", "No note")} · {formatDate(entry.createdAt)}
                        </div>
                      </div>
                      <span
                        style={{
                          fontSize: "11px",
                          fontWeight: 700,
                          padding: "2px 8px",
                          borderRadius: "6px",
                          background: entry.direction > 0 ? "#ecfdf5" : "#fef2f2",
                          color: entry.direction > 0 ? "#065f46" : "#991b1b",
                        }}
                      >
                        {entry.type}
                      </span>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        )}

        {/* ============================================================== */}
        {/* TAB 5: MEU PERFIL & SEGURANÇA */}
        {/* ============================================================== */}
        {activeTab === "profile" && (
          <div style={{ display: "grid", gap: "20px" }}>
            <div>
              <h2 style={{ fontSize: "18px", fontWeight: 800, margin: 0, color: "#0f172a" }}>
                {t("Meu Perfil & Segurança", "Profile & Security")}
              </h2>
              <p style={{ margin: "4px 0 0", fontSize: "12px", color: "#64748b" }}>
                {t(
                  "Gerencie suas credenciais de acesso, dados cadastrais e opções de segurança.",
                  "Manage your login credentials, registration data, and security options.",
                )}
              </p>
            </div>

            {/* Profile Info Card */}
            <div
              style={{
                background: "#ffffff",
                borderRadius: "14px",
                padding: "20px 24px",
                border: "1px solid #e2e8f0",
              }}
            >
              <h3 style={{ fontSize: "15px", fontWeight: 700, margin: "0 0 14px", color: "#0f172a" }}>
                {t("Dados Cadastrais", "Personal Information")}
              </h3>
              <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(220px, 1fr))", gap: "16px" }}>
                <div>
                  <span style={{ fontSize: "11px", color: "#64748b", fontWeight: 700, textTransform: "uppercase" }}>
                    {t("Nome Completo", "Full Name")}
                  </span>
                  <div style={{ fontSize: "14px", fontWeight: 600, color: "#0f172a", marginTop: "2px" }}>
                    {session.customer.fullName}
                  </div>
                </div>

                <div>
                  <span style={{ fontSize: "11px", color: "#64748b", fontWeight: 700, textTransform: "uppercase" }}>
                    {t("E-mail de Acesso", "Login Email")}
                  </span>
                  <div style={{ fontSize: "14px", fontWeight: 600, color: "#0f172a", marginTop: "2px" }}>
                    {session.customer.email}
                  </div>
                </div>

                <div>
                  <span style={{ fontSize: "11px", color: "#64748b", fontWeight: 700, textTransform: "uppercase" }}>
                    {t("Empresa Vinculada", "Connected Company")}
                  </span>
                  <div style={{ fontSize: "14px", fontWeight: 600, color: "#0f172a", marginTop: "2px" }}>
                    {currentTenant ? currentTenant.tenantName : "Kovian"}
                  </div>
                </div>
              </div>
            </div>

            {/* Change Password Card */}
            <div
              style={{
                background: "#ffffff",
                borderRadius: "14px",
                padding: "20px 24px",
                border: "1px solid #e2e8f0",
              }}
            >
              <div style={{ display: "flex", alignItems: "center", gap: "8px", marginBottom: "14px" }}>
                <KeyRound size={17} style={{ color: "#008F78" }} />
                <h3 style={{ fontSize: "15px", fontWeight: 700, margin: 0, color: "#0f172a" }}>
                  {t("Alterar Senha de Acesso", "Change Password")}
                </h3>
              </div>

              {passwordNotice && (
                <div style={{ padding: "10px 14px", borderRadius: "8px", background: "#f0fdf4", border: "1px solid #bbf7d0", color: "#166534", fontSize: "13px", marginBottom: "14px" }}>
                  {passwordNotice}
                </div>
              )}
              {passwordError && (
                <div style={{ padding: "10px 14px", borderRadius: "8px", background: "#fef2f2", border: "1px solid #fecaca", color: "#991b1b", fontSize: "13px", marginBottom: "14px" }}>
                  {passwordError}
                </div>
              )}

              <form onSubmit={handleChangePassword} style={{ display: "grid", gap: "14px", maxWidth: "460px" }}>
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

                <div style={{ display: "flex", alignItems: "center", gap: "10px", marginTop: "6px" }}>
                  <button
                    type="submit"
                    disabled={savingPassword || !currentPassword || newPassword.length < 8}
                    style={{
                      background: "#008F78",
                      color: "#fff",
                      border: "none",
                      borderRadius: "8px",
                      padding: "9px 18px",
                      fontSize: "13px",
                      fontWeight: 700,
                      cursor: "pointer",
                    }}
                  >
                    {savingPassword ? t("Salvando…", "Saving…") : t("Atualizar Senha", "Update Password")}
                  </button>
                  <button
                    type="button"
                    onClick={() => setShowPwd(!showPwd)}
                    style={{ background: "#f1f5f9", border: "1px solid #cbd5e1", borderRadius: "8px", padding: "9px 12px", cursor: "pointer", color: "#475569" }}
                    title={showPwd ? t("Ocultar", "Hide") : t("Mostrar", "Show")}
                  >
                    {showPwd ? <EyeOff size={15} /> : <Eye size={15} />}
                  </button>
                </div>
              </form>
            </div>
          </div>
        )}

        {/* ============================================================== */}
        {/* MODAL: TALK TO COACH / PROFESSIONAL (Requirement 6.4) */}
        {/* ============================================================== */}
        {showContactModal && (
          <div
            role="dialog"
            aria-modal="true"
            aria-labelledby="contact-modal-title"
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
                width: "min(100%, 480px)",
                background: "#ffffff",
                borderRadius: "16px",
                padding: "24px",
                boxShadow: "0 20px 50px rgba(0,0,0,0.15)",
                border: "1px solid #e2e8f0",
                margin: "auto",
              }}
            >
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start", marginBottom: "16px" }}>
                <div style={{ display: "flex", alignItems: "center", gap: "10px" }}>
                  <div style={{ width: "36px", height: "36px", borderRadius: "10px", background: "#ecfdf5", color: "#059669", display: "grid", placeItems: "center" }}>
                    <MessageCircle size={20} />
                  </div>
                  <div>
                    <h2 id="contact-modal-title" style={{ fontSize: "17px", fontWeight: 800, margin: 0, color: "#0f172a" }}>
                      {t("Conversar com seu Treinador", "Talk to Your Trainer")}
                    </h2>
                    <span style={{ fontSize: "12px", color: "#64748b" }}>
                      {currentTenant ? currentTenant.tenantName : "Kovian Workspace"}
                    </span>
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => setShowContactModal(false)}
                  style={{ border: "none", background: "transparent", color: "#64748b", cursor: "pointer", padding: "4px" }}
                  aria-label={t("Fechar modal", "Close modal")}
                >
                  <X size={18} />
                </button>
              </div>

              <p style={{ fontSize: "13px", color: "#475569", lineHeight: 1.6, margin: "0 0 16px" }}>
                {t(
                  "Entre em contato direto com a equipe para esclarecer dúvidas sobre seus treinos, agendamentos ou rotina de atendimento.",
                  "Reach out directly to your coach to discuss workouts, schedule adjustments, or session goals.",
                )}
              </p>

              <div style={{ display: "grid", gap: "10px", marginBottom: "20px" }}>
                <button
                  type="button"
                  onClick={handleOpenWhatsApp}
                  style={{
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "center",
                    gap: "8px",
                    padding: "12px 18px",
                    borderRadius: "10px",
                    border: "none",
                    background: "#25D366",
                    color: "#ffffff",
                    fontSize: "13px",
                    fontWeight: 750,
                    cursor: "pointer",
                    boxShadow: "0 2px 8px rgba(37,211,102,0.25)",
                  }}
                >
                  <MessageCircle size={16} />
                  <span>{t("Abrir conversa no WhatsApp", "Open in WhatsApp")}</span>
                  <ExternalLink size={14} />
                </button>
              </div>

              <div style={{ background: "#f8fafc", padding: "12px 14px", borderRadius: "10px", border: "1px solid #e2e8f0", fontSize: "12px", color: "#64748b" }}>
                <strong>{t("Nota de privacidade:", "Privacy note:")}</strong>{" "}
                {t(
                  "A mensagem inicial é pré-formatada com sua identificação segura para que seu treinador localize seu histórico rapidamente.",
                  "The initial text is pre-composed with your secure identification so your trainer can quickly locate your profile.",
                )}
              </div>
            </div>
          </div>
        )}

        {/* ============================================================== */}
        {/* MODAL: CANCELLATION CONFIRMATION & POLICY (Requirement 6.6) */}
        {/* ============================================================== */}
        {bookingToCancel && (
          <div
            role="dialog"
            aria-modal="true"
            aria-labelledby="cancel-modal-title"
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
                width: "min(100%, 480px)",
                background: "#ffffff",
                borderRadius: "16px",
                padding: "24px",
                boxShadow: "0 20px 50px rgba(0,0,0,0.15)",
                border: "1px solid #e2e8f0",
                margin: "auto",
              }}
            >
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start", marginBottom: "16px" }}>
                <div style={{ display: "flex", alignItems: "center", gap: "10px" }}>
                  <div style={{ width: "36px", height: "36px", borderRadius: "10px", background: "#fef2f2", color: "#dc2626", display: "grid", placeItems: "center" }}>
                    <ShieldAlert size={20} />
                  </div>
                  <div>
                    <h2 id="cancel-modal-title" style={{ fontSize: "17px", fontWeight: 800, margin: 0, color: "#0f172a" }}>
                      {t("Cancelar Agendamento", "Cancel Appointment")}
                    </h2>
                    <span style={{ fontSize: "12px", color: "#64748b" }}>
                      {bookingToCancel.serviceName}
                    </span>
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => setBookingToCancel(null)}
                  style={{ border: "none", background: "transparent", color: "#64748b", cursor: "pointer", padding: "4px" }}
                  aria-label={t("Fechar modal", "Close modal")}
                >
                  <X size={18} />
                </button>
              </div>

              <div style={{ background: "#f8fafc", padding: "12px 14px", borderRadius: "10px", border: "1px solid #e2e8f0", marginBottom: "16px", fontSize: "13px" }}>
                <div style={{ color: "#334155" }}>
                  <span>{t("Horário:", "Time:")}</span> <strong>{formatDate(bookingToCancel.startsAt)}</strong>
                </div>
              </div>

              {/* Cancellation Policy Box */}
              <div style={{ background: "#fffbeb", padding: "12px 14px", borderRadius: "10px", border: "1px solid #fef3c7", marginBottom: "20px", fontSize: "12px", color: "#92400e", lineHeight: 1.5 }}>
                <strong style={{ display: "block", marginBottom: "3px" }}>{t("Política de Reposição:", "Make-up Policy:")}</strong>
                <span>
                  {t(
                    "Cancelamentos realizados com antecedência mínima de 2 horas garantem a liberação de 1 crédito de reposição para reagendamento. Deseja confirmar o cancelamento?",
                    "Cancellations made at least 2 hours in advance grant 1 make-up credit for rescheduling. Do you want to confirm?",
                  )}
                </span>
              </div>

              <div style={{ display: "flex", justifyContent: "flex-end", gap: "10px" }}>
                <button
                  type="button"
                  onClick={() => setBookingToCancel(null)}
                  disabled={cancellingBooking}
                  style={{
                    padding: "9px 16px",
                    borderRadius: "8px",
                    border: "1px solid #cbd5e1",
                    background: "#ffffff",
                    color: "#475569",
                    fontSize: "12px",
                    fontWeight: 650,
                    cursor: "pointer",
                  }}
                >
                  {t("Manter Agendamento", "Keep Appointment")}
                </button>
                <button
                  type="button"
                  onClick={() => void handleConfirmCancelBooking()}
                  disabled={cancellingBooking}
                  style={{
                    padding: "9px 18px",
                    borderRadius: "8px",
                    border: "none",
                    background: "#dc2626",
                    color: "#ffffff",
                    fontSize: "12px",
                    fontWeight: 750,
                    cursor: "pointer",
                  }}
                >
                  {cancellingBooking ? t("Cancelando…", "Cancelling…") : t("Sim, Cancelar Horário", "Yes, Cancel Slot")}
                </button>
              </div>
            </div>
          </div>
        )}

        {/* ============================================================== */}
        {/* MODAL: PAYMENT SETTLEMENT INSTRUCTIONS (Requirement 6.3) */}
        {/* ============================================================== */}
        {paymentToSettle && (
          <div
            role="dialog"
            aria-modal="true"
            aria-labelledby="settle-modal-title"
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
                width: "min(100%, 480px)",
                background: "#ffffff",
                borderRadius: "16px",
                padding: "24px",
                boxShadow: "0 20px 50px rgba(0,0,0,0.15)",
                border: "1px solid #e2e8f0",
                margin: "auto",
              }}
            >
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start", marginBottom: "16px" }}>
                <div style={{ display: "flex", alignItems: "center", gap: "10px" }}>
                  <div style={{ width: "36px", height: "36px", borderRadius: "10px", background: "#fef3c7", color: "#b45309", display: "grid", placeItems: "center" }}>
                    <CreditCard size={20} />
                  </div>
                  <div>
                    <h2 id="settle-modal-title" style={{ fontSize: "17px", fontWeight: 800, margin: 0, color: "#0f172a" }}>
                      {t("Regularização de Mensalidade", "Settle Invoice")}
                    </h2>
                    <span style={{ fontSize: "12px", color: "#64748b" }}>
                      {paymentToSettle.description || t("Mensalidade em aberto", "Pending charge")}
                    </span>
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => setPaymentToSettle(null)}
                  style={{ border: "none", background: "transparent", color: "#64748b", cursor: "pointer", padding: "4px" }}
                  aria-label={t("Fechar modal", "Close modal")}
                >
                  <X size={18} />
                </button>
              </div>

              <div style={{ background: "#f8fafc", padding: "14px", borderRadius: "10px", border: "1px solid #e2e8f0", marginBottom: "16px" }}>
                <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                  <span style={{ fontSize: "13px", color: "#64748b" }}>{t("Valor a regularizar:", "Amount due:")}</span>
                  <strong style={{ fontSize: "20px", color: "#0f172a" }}>
                    {formatPaymentAmount(paymentToSettle.amountMinor, paymentToSettle.currency)}
                  </strong>
                </div>
                {paymentToSettle.dueAt && (
                  <div style={{ fontSize: "12px", color: "#64748b", marginTop: "4px" }}>
                    {t("Vencimento:", "Due date:")} {formatDate(paymentToSettle.dueAt)}
                  </div>
                )}
              </div>

              <div style={{ background: "#ecfdf5", padding: "14px", borderRadius: "10px", border: "1px solid #a7f3d0", marginBottom: "20px", fontSize: "12px", color: "#065f46", lineHeight: 1.6 }}>
                <strong style={{ display: "block", marginBottom: "4px" }}>
                  {t("Instruções de Pagamento e Baixa:", "Payment Instructions:")}
                </strong>
                <span>
                  {t(
                    "O pagamento pode ser efetuado via PIX ou diretamente na recepção do estabelecimento. Ao realizar a transferência, avise seu treinador para confirmação imediata.",
                    "Payment can be made via PIX or directly with your provider. After completing payment, message your coach for immediate confirmation.",
                  )}
                </span>
              </div>

              <div style={{ display: "flex", justifyContent: "flex-end", gap: "10px" }}>
                <button
                  type="button"
                  onClick={() => {
                    setPaymentToSettle(null);
                    setShowContactModal(true);
                  }}
                  style={{
                    padding: "9px 16px",
                    borderRadius: "8px",
                    border: "none",
                    background: "#008F78",
                    color: "#ffffff",
                    fontSize: "12px",
                    fontWeight: 700,
                    cursor: "pointer",
                    display: "inline-flex",
                    alignItems: "center",
                    gap: "6px",
                  }}
                >
                  <MessageCircle size={14} />
                  <span>{t("Avisar Treinador sobre Pagamento", "Message Coach about Payment")}</span>
                </button>
              </div>
            </div>
          </div>
        )}

        {/* ============================================================== */}
        {/* MODAL: BOOKING REQUEST */}
        {/* ============================================================== */}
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
                  <h2 id="booking-modal-title" style={{ fontSize: "19px", fontWeight: 800, margin: "4px 0 0", color: "#0f172a" }}>
                    {t("Solicitar Atendimento", "Request Appointment")}
                  </h2>
                  <p style={{ margin: "4px 0 0", fontSize: "12px", color: "#64748b" }}>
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
                      style={{ padding: "10px 20px", borderRadius: "8px", border: "none", background: "#008F78", color: "#ffffff", fontSize: "13px", fontWeight: 750, cursor: "pointer", display: "inline-flex", alignItems: "center", gap: "6px" }}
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
