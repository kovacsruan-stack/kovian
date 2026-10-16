import { useCallback, useEffect, useMemo, useRef, useState, type FormEvent } from "react";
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
      <div className="live-panel-title"><h2 id="makeup-credits-title">Créditos de reposição</h2><span>{ledger ? `${ledger.balance} disponível(is)` : "Saldo do cliente"}</span></div>
      <p className="live-help-note">Concessões, usos e devoluções ficam no histórico. O uso reserva o crédito em uma aula confirmada; cancelamentos exigem decisão manual conforme a política do negócio.</p>
      <label>Cliente
        <select value={customerId} onChange={(event) => setCustomerId(event.target.value)}>
          <option value="">Selecione um cliente</option>
          {customers.filter((customer) => customer.status !== "ARCHIVED").map((customer) =>
            <option key={customer.id} value={customer.id}>{customer.fullName}</option>,
          )}
        </select>
      </label>
      {loading && <p role="status">Carregando saldo e aulas elegíveis…</p>}
      {message && <p role="status">{message}</p>}
      {selectedCustomer && (
        <>
          {canMutate && <form className="live-inline-form" onSubmit={(event) => void submitGrant(event)}>
            <label>Quantidade<input type="number" min={1} max={1000} step={1} required value={quantity} onChange={(event) => setQuantity(Number(event.target.value))}/></label>
            <label>Motivo da concessão<input required minLength={2} maxLength={240} value={reason} onChange={(event) => setReason(event.target.value)} placeholder="Ex.: reposição autorizada"/></label>
            <button type="submit" disabled={saving || loading || reason.trim().length < 2}>Conceder créditos</button>
          </form>}
          {canMutate && <div className="live-inline-form">
            <label>Aula confirmada para usar um crédito
              <select value={bookingId} onChange={(event) => setBookingId(event.target.value)}>
                <option value="">Selecione uma aula confirmada</option>
                {availableBookings.map((booking) => <option key={booking.id} value={booking.id}>{booking.serviceName} · {new Date(booking.startsAt).toLocaleString()}</option>)}
              </select>
            </label>
            <button type="button" disabled={saving || loading || !bookingId || !ledger || ledger.balance < 1} onClick={() => void redeem()}>Aplicar 1 crédito</button>
          </div>}
          {canMutate && restorableBookings.length > 0 && <div className="live-inline-form">
            <label>Aula cancelada com crédito usado
              <select value={restoreBookingId} onChange={(event) => setRestoreBookingId(event.target.value)}>
                <option value="">Selecione uma aula cancelada</option>
                {restorableBookings.map((booking) => <option key={booking.id} value={booking.id}>{booking.serviceName} · {new Date(booking.startsAt).toLocaleString()}</option>)}
              </select>
            </label>
            <label>Motivo da devolução<input required minLength={2} maxLength={240} value={restoreReason} onChange={(event) => setRestoreReason(event.target.value)} placeholder="Ex.: cancelamento dentro do prazo"/></label>
            <button type="button" disabled={saving || loading || !restoreBookingId || restoreReason.trim().length < 2} onClick={() => void restore()}>Restaurar crédito</button>
          </div>}
          {ledger && <ul className="live-list">
            {ledger.entries.map((entry) => <li key={entry.id}>
              <div><strong>{entry.entryType === "REDEMPTION" ? "Reservado" : entry.entryType === "RESTORE" ? "Restaurado" : entry.direction > 0 ? "Concedido" : "Ajuste"}</strong><small>{entry.reason} · {new Date(entry.createdAt).toLocaleString()}</small></div>
              <span>{entry.direction > 0 ? "+" : "−"}{entry.quantity}</span>
            </li>)}
            {ledger.entries.length === 0 && <li><span>Nenhum movimento registrado.</span></li>}
          </ul>}
        </>
      )}
    </section>
  );
}
