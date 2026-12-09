import { useCallback, useEffect, useMemo, useRef, useState, type FormEvent } from "react";
import { useKovianLanguage } from "./lib/i18n";
import {
  grantMakeupCredits,
  listKovianBookings,
  listMakeupCredits,
  redeemMakeupCredit,
  restoreMakeupCredit,
  type ApiClientOptions,
  type Customer,
  type MakeupCreditLedger,
  type KovianBooking,
} from "./lib/api";

type Props = {
  tenantSlug: string;
  role: "OWNER" | "ADMIN" | "MANAGER" | "STAFF" | "VIEWER";
  customers: Customer[];
  apiOptions: ApiClientOptions;
};

function idempotencyKey(): string {
  if (!globalThis.crypto?.randomUUID) throw new Error("Este navegador não oferece geração segura de chave.");
  return globalThis.crypto.randomUUID();
}

export function MakeupCreditsPanel({ tenantSlug, role, customers, apiOptions }: Props) {
  const { t, formatDateTime, formatNumber } = useKovianLanguage();
  const [customerId, setCustomerId] = useState("");
  const [ledger, setLedger] = useState<MakeupCreditLedger | null>(null);
  const [confirmedBookings, setConfirmedBookings] = useState<KovianBooking[]>([]);
  const [cancelledBookings, setCancelledBookings] = useState<KovianBooking[]>([]);
  const [bookingId, setBookingId] = useState("");
  const [restoreBookingId, setRestoreBookingId] = useState("");
  const [restoreReason, setRestoreReason] = useState("");
  const [quantity, setQuantity] = useState(1);
  const [reason, setReason] = useState("");
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState("");
  const [entryFilter, setEntryFilter] = useState<"ALL" | "GRANT" | "REDEMPTION" | "RESTORE" | "ADJUSTMENT" | "EXPIRY">("ALL");
  const loadVersion = useRef(0);
  const pendingKeys = useRef<Record<string, { signature: string; key: string }>>({});
  const keyFor = (operation: string, signature: string) => {
    const current = pendingKeys.current[operation];
    if (current?.signature === signature) return current.key;
    const key = idempotencyKey();
    pendingKeys.current[operation] = { signature, key };
    return key;
  };

  const selectedCustomer = customers.find((customer) => customer.id === customerId);
  const canMutate = role !== "VIEWER";
  const availableBookings = useMemo(
    () => confirmedBookings.filter((booking) => booking.customerId === customerId && booking.status === "CONFIRMED" && Date.parse(booking.startsAt) > Date.now()),
    [confirmedBookings, customerId],
  );
  const restorableBookings = useMemo(
    () => cancelledBookings.filter((booking) => booking.customerId === customerId
      && ledger?.entries.some((entry) => entry.bookingId === booking.id && entry.entryType === "REDEMPTION")
      && !ledger.entries.some((entry) => entry.bookingId === booking.id && entry.entryType === "RESTORE")),
    [cancelledBookings, customerId, ledger],
  );
  const ledgerMetrics = useMemo(() => {
    const entries = ledger?.entries ?? [];
    return {
      granted: entries.filter((entry) => entry.entryType === "GRANT").reduce((total, entry) => total + entry.quantity, 0),
      redeemed: entries.filter((entry) => entry.entryType === "REDEMPTION").reduce((total, entry) => total + entry.quantity, 0),
      restored: entries.filter((entry) => entry.entryType === "RESTORE").reduce((total, entry) => total + entry.quantity, 0),
      expired: entries.filter((entry) => entry.entryType === "EXPIRY").reduce((total, entry) => total + entry.quantity, 0),
    };
  }, [ledger]);
  const visibleEntries = useMemo(
    () => (ledger?.entries ?? []).filter((entry) => entryFilter === "ALL" || entry.entryType === entryFilter),
    [ledger, entryFilter],
  );

  const refresh = useCallback(async (id: string) => {
    const version = ++loadVersion.current;
    setLoading(true);
    setMessage("");
    try {
      const [nextLedger, upcoming, cancelled] = await Promise.all([
        listMakeupCredits(tenantSlug, id, apiOptions, 200),
        listKovianBookings(tenantSlug, apiOptions, { customerId: id, status: "CONFIRMED", limit: 100 }),
        listKovianBookings(tenantSlug, apiOptions, { customerId: id, status: "CANCELLED", limit: 100 }),
      ]);
      if (version !== loadVersion.current) return;
      setLedger(nextLedger);
      setConfirmedBookings(upcoming);
      setCancelledBookings(cancelled);
      setBookingId((current) => upcoming.some((booking) => booking.id === current) ? current : "");
      setRestoreBookingId((current) => cancelled.some((booking) => booking.id === current) ? current : "");
    } catch (error) {
      if (version !== loadVersion.current) return;
      setLedger(null);
      setEntryFilter("ALL");
      setConfirmedBookings([]);
      setCancelledBookings([]);
      setMessage(error instanceof Error ? error.message : "Não foi possível carregar os créditos.");
    } finally {
      if (version === loadVersion.current) setLoading(false);
    }
  }, [tenantSlug, apiOptions]);

  useEffect(() => {
    setLedger(null);
    setEntryFilter("ALL");
    setConfirmedBookings([]);
    setCancelledBookings([]);
    setBookingId("");
    if (customerId) void refresh(customerId);
  }, [customerId, refresh]);

  async function submitGrant(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!selectedCustomer) return;
    setSaving(true);
    setMessage("");
    try {
      const signature = JSON.stringify({ customerId, quantity, reason: reason.trim() });
      await grantMakeupCredits(tenantSlug, customerId, { quantity, reason, idempotencyKey: keyFor("grant", signature) }, apiOptions);
      delete pendingKeys.current.grant;
      setReason("");
      await refresh(customerId);
      setMessage("Créditos registrados no histórico.");
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Não foi possível registrar os créditos.");
    } finally {
      setSaving(false);
    }
  }

  async function redeem() {
    if (!selectedCustomer || !bookingId) return;
    setSaving(true);
    setMessage("");
    try {
      const signature = JSON.stringify({ customerId, bookingId });
      await redeemMakeupCredit(tenantSlug, customerId, { bookingId, idempotencyKey: keyFor("redeem", signature) }, apiOptions);
      delete pendingKeys.current.redeem;
      setBookingId("");
      await refresh(customerId);
      setMessage("Crédito aplicado à aula confirmada.");
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Não foi possível aplicar o crédito.");
    } finally {
      setSaving(false);
    }
  }

  async function restore() {
    if (!selectedCustomer || !restoreBookingId || restoreReason.trim().length < 2) return;
    setSaving(true);
    setMessage("");
    try {
      await restoreMakeupCredit(tenantSlug, customerId, {
        bookingId: restoreBookingId,
        reason: restoreReason,
        idempotencyKey: keyFor("restore", JSON.stringify({ customerId, bookingId: restoreBookingId, reason: restoreReason.trim() })),
      }, apiOptions);
      delete pendingKeys.current.restore;
      setRestoreBookingId("");
      setRestoreReason("");
      await refresh(customerId);
      setMessage("Crédito restaurado com motivo e responsável no histórico.");
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Não foi possível restaurar o crédito.");
    } finally {
      setSaving(false);
    }
  }

  return (
    <section className="live-panel" data-module="customers" aria-labelledby="makeup-credits-title">
      <div className="live-panel-title"><h2 id="makeup-credits-title">{t("Créditos de reposição", "Make-up credits")}</h2><span>{ledger ? t(`${formatNumber(ledger.balance)} disponível(is)`, `${formatNumber(ledger.balance)} available`) : t("Saldo do cliente", "Customer balance")}</span></div>
      <p className="live-help-note">{t("Concessões, usos e devoluções ficam no histórico. O uso reserva o crédito em uma aula confirmada; cancelamentos exigem decisão manual conforme a política do negócio.", "Grants, uses, and restorations are recorded in the ledger. A credit is reserved for a confirmed appointment; cancellations require a manual decision under the business policy.")}</p>
      <label>{t("Cliente", "Customer")}
        <select value={customerId} onChange={(event) => setCustomerId(event.target.value)}>
          <option value="">{t("Selecione um cliente", "Select a customer")}</option>
          {customers.filter((customer) => customer.status !== "ARCHIVED").map((customer) =>
            <option key={customer.id} value={customer.id}>{customer.fullName}</option>,
          )}
        </select>
      </label>
      {loading && <p role="status">{t("Carregando saldo e aulas elegíveis…", "Loading balance and eligible appointments…")}</p>}
      {message && <p role="alert" aria-live="assertive" className="makeup-credit-feedback">{message}</p>}
      {selectedCustomer && (
        <>
          {ledger && <div className="makeup-credit-metrics" aria-label={t("Resumo dos créditos", "Credit summary")}>
            <article><small>{t("Saldo disponível", "Available balance")}</small><strong>{formatNumber(ledger.balance)}</strong></article>
            <article><small>{t("Concedidos", "Granted")}</small><strong>{formatNumber(ledgerMetrics.granted)}</strong></article>
            <article><small>{t("Utilizados", "Redeemed")}</small><strong>{formatNumber(ledgerMetrics.redeemed)}</strong></article>
            <article><small>{t("Restaurados", "Restored")}</small><strong>{formatNumber(ledgerMetrics.restored)}</strong></article>
            <article><small>{t("Expirados", "Expired")}</small><strong>{formatNumber(ledgerMetrics.expired)}</strong></article>
            <article><small>{t("Aulas elegíveis", "Eligible appointments")}</small><strong>{formatNumber(availableBookings.length)}</strong></article>
          </div>}
          {canMutate && <form className="live-inline-form" onSubmit={(event) => void submitGrant(event)}>
            <label>{t("Quantidade", "Quantity")}<input type="number" min={1} max={1000} step={1} required value={quantity} onChange={(event) => setQuantity(Number(event.target.value))}/></label>
            <label>{t("Motivo da concessão", "Reason for grant")}<input required minLength={2} maxLength={240} value={reason} onChange={(event) => setReason(event.target.value)} placeholder={t("Ex.: reposição autorizada", "E.g. approved make-up session")}/></label>
            <button type="submit" disabled={saving || loading || reason.trim().length < 2}>{t("Conceder créditos", "Grant credits")}</button>
          </form>}
          {canMutate && <div className="live-inline-form">
            <label>{t("Aula confirmada para usar um crédito", "Confirmed appointment to redeem one credit")}
              <select value={bookingId} onChange={(event) => setBookingId(event.target.value)}>
                <option value="">{t("Selecione uma aula confirmada", "Select a confirmed appointment")}</option>
                {availableBookings.map((booking) => <option key={booking.id} value={booking.id}>{booking.serviceName} · {formatDateTime(booking.startsAt)}</option>)}
              </select>
            </label>
            <button type="button" disabled={saving || loading || !bookingId || !ledger || ledger.balance < 1} onClick={() => void redeem()}>{t("Aplicar 1 crédito", "Redeem 1 credit")}</button>
          </div>}
          {canMutate && restorableBookings.length > 0 && <div className="live-inline-form">
            <label>{t("Aula cancelada com crédito usado", "Cancelled appointment with a redeemed credit")}
              <select value={restoreBookingId} onChange={(event) => setRestoreBookingId(event.target.value)}>
                <option value="">{t("Selecione uma aula cancelada", "Select a cancelled appointment")}</option>
                {restorableBookings.map((booking) => <option key={booking.id} value={booking.id}>{booking.serviceName} · {formatDateTime(booking.startsAt)}</option>)}
              </select>
            </label>
            <label>{t("Motivo da devolução", "Reason for restoration")}<input required minLength={2} maxLength={240} value={restoreReason} onChange={(event) => setRestoreReason(event.target.value)} placeholder={t("Ex.: cancelamento dentro do prazo", "E.g. cancellation within policy")}/></label>
            <button type="button" disabled={saving || loading || !restoreBookingId || restoreReason.trim().length < 2} onClick={() => void restore()}>{t("Restaurar crédito", "Restore credit")}</button>
          </div>}
          {ledger && <>
            <div className="makeup-credit-history-toolbar">
              <strong>{t("Histórico de movimentações", "Credit history")}</strong>
              <label>{t("Filtrar", "Filter")}
                <select value={entryFilter} onChange={(event) => setEntryFilter(event.target.value as typeof entryFilter)}>
                  <option value="ALL">{t("Todas", "All")}</option>
                  <option value="GRANT">{t("Concessões", "Grants")}</option>
                  <option value="REDEMPTION">{t("Utilizações", "Redemptions")}</option>
                  <option value="RESTORE">{t("Devoluções", "Restorations")}</option>
                  <option value="ADJUSTMENT">{t("Ajustes", "Adjustments")}</option>
                  <option value="EXPIRY">{t("Expirações", "Expirations")}</option>
                </select>
              </label>
            </div>
            <ul className="live-list">
            {visibleEntries.map((entry) => <li key={entry.id}>
              <div><strong>{entry.entryType === "REDEMPTION" ? t("Reservado", "Redeemed") : entry.entryType === "RESTORE" ? t("Restaurado", "Restored") : entry.direction > 0 ? t("Concedido", "Granted") : t("Ajuste", "Adjustment")}</strong><small>{entry.reason} · {formatDateTime(entry.createdAt)}</small></div>
              <span>{entry.direction > 0 ? "+" : "−"}{formatNumber(entry.quantity)}</span>
            </li>)}
            {visibleEntries.length === 0 && <li><span>{ledger.entries.length === 0 ? t("Nenhum movimento registrado.", "No ledger entries yet.") : t("Nenhum movimento corresponde ao filtro.", "No entries match this filter.")}</span></li>}
          </ul>
          {ledger.entries.length >= ledger.limit && <p className="live-help-note">{t("Exibindo os movimentos mais recentes desta página. O histórico completo pode ter mais registros.", "Showing the most recent entries on this page. The complete ledger may contain more records.")}</p>}
          </>}
        </>
      )}
    </section>
  );
}
