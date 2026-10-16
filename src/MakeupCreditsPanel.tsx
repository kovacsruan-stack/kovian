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
      setConfirmedBookings([]);
      setCancelledBookings([]);
      setMessage(error instanceof Error ? error.message : "Não foi possível carregar os créditos.");
    } finally {
      if (version === loadVersion.current) setLoading(false);
    }
  }, [tenantSlug, apiOptions]);

  useEffect(() => {
    setLedger(null);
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
      {message && <p role="status">{message}</p>}
      {selectedCustomer && (
        <>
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
                {restorableBookings.map((booking) => <option key={booking.id} value={booking.id}>{booking.serviceName} · {new Date(booking.startsAt).toLocaleString()}</option>)}
              </select>
            </label>
            <label>{t("Motivo da devolução", "Reason for restoration")}<input required minLength={2} maxLength={240} value={restoreReason} onChange={(event) => setRestoreReason(event.target.value)} placeholder={t("Ex.: cancelamento dentro do prazo", "E.g. cancellation within policy")}/></label>
            <button type="button" disabled={saving || loading || !restoreBookingId || restoreReason.trim().length < 2} onClick={() => void restore()}>{t("Restaurar crédito", "Restore credit")}</button>
          </div>}
          {ledger && <ul className="live-list">
            {ledger.entries.map((entry) => <li key={entry.id}>
              <div><strong>{entry.entryType === "REDEMPTION" ? t("Reservado", "Redeemed") : entry.entryType === "RESTORE" ? t("Restaurado", "Restored") : entry.direction > 0 ? t("Concedido", "Granted") : t("Ajuste", "Adjustment")}</strong><small>{entry.reason} · {formatDateTime(entry.createdAt)}</small></div>
              <span>{entry.direction > 0 ? "+" : "−"}{formatNumber(entry.quantity)}</span>
            </li>)}
            {ledger.entries.length === 0 && <li><span>{t("Nenhum movimento registrado.", "No ledger entries yet.")}</span></li>}
          </ul>}
        </>
      )}
    </section>
  );
}
