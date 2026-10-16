import { useCallback, useEffect, useMemo, useState, type FormEvent } from "react";
import { LogOut, ShieldCheck } from "lucide-react";
import { useKovianLanguage } from "./lib/i18n";
import {
  getCustomerPortalMe,
  listCustomerPortalBookings,
  listCustomerPortalCredits,
  listCustomerPortalPayments,
  linkCustomerPortalIdentity,
  KovianApiError,
  type ApiClientOptions,
  type CustomerPortalBooking,
  type CustomerPortalCreditLedger,
  type CustomerPortalPayment,
  type CustomerPortalProfile,
} from "./lib/api";

type Props = {
  tenantSlug: string;
  accessToken?: string;
  onSignIn: (invitationToken: string) => void;
  onSignOut: () => void;
};

function invitationFromFragment(): string {
  if (typeof window === "undefined") return "";
  if (window.location.hash.startsWith("#invite=")) {
    try { return decodeURIComponent(window.location.hash.slice("#invite=".length)).trim(); }
    catch { return ""; }
  }
  try { return window.sessionStorage.getItem("kovian:portal-invitation-token") ?? ""; }
  catch { return ""; }
}

export function CustomerPortalPage({ tenantSlug, accessToken, onSignIn, onSignOut }: Props) {
  const { language, changeLanguage, t, locale } = useKovianLanguage();
  const [invitationToken, setInvitationToken] = useState(invitationFromFragment);
  const [profile, setProfile] = useState<CustomerPortalProfile | null>(null);
  const [bookings, setBookings] = useState<CustomerPortalBooking[]>([]);
  const [credits, setCredits] = useState<CustomerPortalCreditLedger | null>(null);
  const [payments, setPayments] = useState<CustomerPortalPayment[]>([]);
  const [linkRequired, setLinkRequired] = useState(false);
  const [loading, setLoading] = useState(Boolean(accessToken));
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const options = useMemo<ApiClientOptions | null>(() => accessToken ? { accessToken } : null, [accessToken]);

  const refresh = useCallback(async () => {
    if (!options) return;
    setLoading(true);
    setError("");
    try {
      const currentProfile = await getCustomerPortalMe(tenantSlug, options);
      const [currentBookings, currentCredits, currentPayments] = await Promise.all([
        listCustomerPortalBookings(tenantSlug, options),
        listCustomerPortalCredits(tenantSlug, options),
        listCustomerPortalPayments(tenantSlug, options),
      ]);
      setProfile(currentProfile);
      setBookings(currentBookings);
      setCredits(currentCredits);
      setPayments(currentPayments);
      setLinkRequired(false);
    } catch (cause) {
      setProfile(null);
      setBookings([]);
      setCredits(null);
      setPayments([]);
      if (cause instanceof KovianApiError && cause.status === 404) {
        setLinkRequired(true);
      } else {
        setLinkRequired(false);
        setError(cause instanceof Error ? cause.message : t("Não foi possível carregar o portal.", "Could not load the customer portal."));
      }
    } finally {
      setLoading(false);
    }
  }, [options, tenantSlug, t]);

  useEffect(() => { void refresh(); }, [refresh]);

  const submitLink = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const token = invitationToken.trim();
    if (!token || saving) return;
    if (!options) { onSignIn(token); return; }
    setSaving(true);
    setError("");
    try {
      await linkCustomerPortalIdentity(token, options);
      setInvitationToken("");
      try { window.sessionStorage.removeItem("kovian:portal-invitation-token"); } catch { /* Ignore optional token cleanup errors. */ }
      window.history.replaceState({}, document.title, window.location.pathname + window.location.search);
      await refresh();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : t("Convite inválido, expirado ou já utilizado.", "The invitation is invalid, expired, or already used."));
    } finally {
      setSaving(false);
    }
  };

  const formatDate = (value: string) => new Intl.DateTimeFormat(locale, { dateStyle: "medium", timeStyle: "short" }).format(new Date(value));
  const formatPaymentAmount = (amountMinor: number, currency: string) =>
    new Intl.NumberFormat(locale, { style: "currency", currency }).format(amountMinor / 100);
  const paymentStatusLabel = (providerCode: string, status: string) => providerCode === "MANUAL" && status === "PAID"
    ? t("Recebido (registrado manualmente)", "Received (recorded manually)")
    : ({ PENDING: t("Pendente", "Pending"), PAID: t("Recebido", "Paid"), OVERDUE: t("Vencido", "Overdue"), CANCELLED: t("Cancelado", "Cancelled"), FAILED: t("Falhou", "Failed") } as Record<string, string>)[status] ?? status;
  const statusLabel = (status: string) => ({
    CONFIRMED: t("Confirmado", "Confirmed"),
    COMPLETED: t("Realizado", "Completed"),
    CANCELLED: t("Cancelado", "Cancelled"),
    NO_SHOW: t("Não compareceu", "No-show"),
    PENDING: t("Pendente", "Pending"),
  } as Record<string, string>)[status] ?? status;

  const creditTypeLabel = (type: string) => ({
    GRANT: t("Crédito concedido", "Credit granted"),
    REDEEM: t("Crédito utilizado", "Credit used"),
    RESTORE: t("Crédito restaurado", "Credit restored"),
    ADJUSTMENT: t("Ajuste de crédito", "Credit adjustment"),
  } as Record<string, string>)[type] ?? type;

  return <main className="auth-shell">
    <section className="auth-card" style={{ width: "min(100%, 760px)", maxHeight: "calc(100vh - 32px)", overflowY: "auto" }}>
      <header style={{ display: "flex", alignItems: "center", justifyContent: "space-between", gap: 12 }}>
        <span className="auth-mark"><ShieldCheck size={22}/></span>
        <label style={{ display: "inline-flex", alignItems: "center", gap: 6 }}>
          <span aria-hidden="true">🌐</span>
          <select aria-label={t("Idioma", "Language")} value={language} onChange={event => changeLanguage(event.target.value as "pt" | "en")}>
            <option value="pt">Português</option><option value="en">English</option>
          </select>
        </label>
      </header>
      <p className="auth-eyebrow">KOVIAN · {t("PORTAL DO CLIENTE", "CUSTOMER PORTAL")}</p>
      <h1>{profile ? t("Olá, {{name}}", "Hello, {{name}}").replace("{{name}}", profile.fullName) : t("Acesse seus serviços", "Access your services")}</h1>
      <p>{t("Consulte seus agendamentos e créditos de reposição vinculados com segurança ao seu cadastro.", "View appointments and make-up credits securely linked to your customer profile.")}</p>

      {!accessToken && <form onSubmit={submitLink} style={{ display: "grid", gap: 12 }}>
        <label>{t("Código de convite", "Invitation code")}
          <input autoComplete="one-time-code" value={invitationToken} onChange={event => setInvitationToken(event.target.value)} maxLength={128} required />
        </label>
        <button className="primary-button auth-primary" disabled={saving || !invitationToken.trim()} type="submit">
          {t("Entrar com segurança e vincular", "Sign in securely and link account")}
        </button>
      </form>}

      {accessToken && linkRequired && <form onSubmit={submitLink} style={{ display: "grid", gap: 12 }}>
        <p>{t("Esta conta ainda não está vinculada a um cliente neste workspace. Use o código enviado pelo seu profissional.", "This account is not linked to a customer in this workspace yet. Enter the invitation code sent by your service provider.")}</p>
        <label>{t("Código de convite", "Invitation code")}
          <input autoComplete="one-time-code" value={invitationToken} onChange={event => setInvitationToken(event.target.value)} maxLength={128} required />
        </label>
        <button className="primary-button auth-primary" disabled={saving || !invitationToken.trim()} type="submit">
          {saving ? t("Vinculando…", "Linking…") : t("Vincular minha conta", "Link my account")}
        </button>
      </form>}

      {loading && <p role="status">{t("Carregando seus dados…", "Loading your data…")}</p>}
      {error && <p role="alert" className="auth-error">{error}</p>}

      {profile && !loading && <>
        <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(180px, 1fr))", gap: 12, margin: "20px 0" }}>
          <article className="auth-card" style={{ padding: 14, boxShadow: "none" }}>
            <strong>{t("Créditos disponíveis", "Available credits")}</strong>
            <p style={{ fontSize: 28, margin: "8px 0" }}>{credits?.balance ?? 0}</p>
            <span>{t("créditos de reposição", "make-up credits")}</span>
          </article>
          <article className="auth-card" style={{ padding: 14, boxShadow: "none" }}>
            <strong>{t("Próximos passos", "Next steps")}</strong>
            <p>{t("Para cancelar ou reagendar, entre em contato com seu profissional.", "Contact your service provider to cancel or reschedule.")}</p>
          </article>
        </div>

        <h2>{t("Agendamentos", "Appointments")}</h2>
        {bookings.length === 0
          ? <p>{t("Nenhum agendamento encontrado.", "No appointments found.")}</p>
          : <ul style={{ display: "grid", gap: 10, padding: 0, listStyle: "none" }}>
            {bookings.map((booking: CustomerPortalBooking) => <li key={booking.id} style={{ border: "1px solid #e2e5ec", borderRadius: 12, padding: 12 }}>
              <strong>{booking.serviceName}</strong>
              <div>{t("Início:", "Starts:")} {formatDate(booking.startsAt)}</div>
                <div>{t("Término:", "Ends:")} {formatDate(booking.endsAt)}</div>
                <div>{statusLabel(booking.status)}</div>
            </li>)}
          </ul>}

        <h2>{t("Cobranças e pagamentos", "Charges and payments")}</h2>
        <p>{t("Este histórico pode incluir recebimentos registrados manualmente pelo estabelecimento. Pagamentos online ainda não estão disponíveis neste portal; combine a forma de pagamento com o estabelecimento.", "This history may include payments recorded manually by the business. Online payments are not available in this portal yet; contact the business for payment instructions.")}</p>
        {payments.length === 0
          ? <p>{t("Nenhuma cobrança registrada.", "No charges recorded.")}</p>
          : <ul style={{ display: "grid", gap: 8, padding: 0, listStyle: "none" }}>
            {payments.map(payment => <li key={payment.id} style={{ border: "1px solid #e2e5ec", borderRadius: 12, padding: 12 }}>
              <strong>{payment.description}</strong>
              <div>{formatPaymentAmount(payment.amountMinor, payment.currency)} · {paymentStatusLabel(payment.providerCode, payment.status)}</div>
              <div>{t("Vencimento:", "Due:")} {payment.dueAt ? formatDate(payment.dueAt) : "—"}</div>
              {payment.paidAt && <div>{t("Recebido em:", "Received:")} {formatDate(payment.paidAt)}</div>}
            </li>)}
          </ul>}

        <h2>{t("Histórico de créditos", "Credit history")}</h2>
        {!credits || credits.entries.length === 0
          ? <p>{t("Nenhum crédito registrado.", "No credits recorded.")}</p>
          : <ul style={{ display: "grid", gap: 8, padding: 0, listStyle: "none" }}>
            {credits.entries.map(entry => <li key={entry.id} style={{ borderBottom: "1px solid #e2e5ec", padding: "8px 0" }}>
              <strong>{entry.direction > 0 ? "+" : "−"}{entry.quantity} · {creditTypeLabel(entry.type)}</strong>
              <div>{entry.reason || t("Sem observação", "No note")} · {formatDate(entry.createdAt)}</div>
            </li>)}
          </ul>}
      </>}

      {accessToken && <button type="button" className="secondary-button" onClick={onSignOut} style={{ marginTop: 16 }}>
        <LogOut size={15}/> {t("Sair", "Sign out")}
      </button>}
    </section>
  </main>;
}
