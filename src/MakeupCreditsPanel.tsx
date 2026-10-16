import { useCallback, useEffect, useMemo, useRef, useState, type FormEvent } from "react";
import {
  grantMakeupCredits,
  listKovianBookings,
  listMakeupCredits,
  redeemMakeupCredit,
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
  const [completedBookings, setCompletedBookings] = useState<KovianBooking[]>([]);
  const [bookingId, setBookingId] = useState("");
  const [quantity, setQuantity] = useState(1);
  const [reason, setReason] = useState("");
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState("");
  const loadVersion = useRef(0);

  const selectedCustomer = customers.find((customer) => customer.id === customerId);
  const canMutate = role !== "VIEWER";
  const availableBookings = useMemo(
    () => completedBookings.filter((booking) => booking.customerId === customerId && booking.status === "COMPLETED"),
    [completedBookings, customerId],
  );

  const refresh = useCallback(async (id: string) => {
    const version = ++loadVersion.current;
    setLoading(true);
    setMessage("");
    try {
      const [nextLedger, bookings] = await Promise.all([
        listMakeupCredits(tenantSlug, id, apiOptions),
        listKovianBookings(tenantSlug, apiOptions, { customerId: id, status: "COMPLETED", limit: 100 }),
      ]);
      if (version !== loadVersion.current) return;
      setLedger(nextLedger);
      setCompletedBookings(bookings);
      setBookingId((current) => bookings.some((booking) => booking.id === current) ? current : "");
    } catch (error) {
      if (version !== loadVersion.current) return;
      setLedger(null);
      setCompletedBookings([]);
      setMessage(error instanceof Error ? error.message : "Não foi possível carregar os créditos.");
    } finally {
      if (version === loadVersion.current) setLoading(false);
    }
  }, [tenantSlug, apiOptions]);

  useEffect(() => {
    setLedger(null);
    setCompletedBookings([]);
    setBookingId("");
    if (customerId) void refresh(customerId);
  }, [customerId, refresh]);

  async function submitGrant(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!selectedCustomer) return;
    setSaving(true);
    setMessage("");
    try {
      await grantMakeupCredits(tenantSlug, customerId, { quantity, reason, idempotencyKey: idempotencyKey() }, apiOptions);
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
      await redeemMakeupCredit(tenantSlug, customerId, { bookingId, idempotencyKey: idempotencyKey() }, apiOptions);
      setBookingId("");
      await refresh(customerId);
      setMessage("Crédito aplicado à aula concluída.");
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Não foi possível aplicar o crédito.");
    } finally {
      setSaving(false);
    }
  }

  return (
    <section className="live-panel" data-module="customers" aria-labelledby="makeup-credits-title">
      <div className="live-panel-title"><h2 id="makeup-credits-title">Créditos de reposição</h2><span>{ledger ? `${ledger.balance} disponível(is)` : "Saldo do cliente"}</span></div>
      <p className="live-help-note">Concessões e usos ficam registrados com motivo, responsável e histórico. Cancelamentos não geram créditos automaticamente.</p>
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
            <label>Aula concluída para usar um crédito
              <select value={bookingId} onChange={(event) => setBookingId(event.target.value)}>
                <option value="">Selecione uma aula concluída</option>
                {availableBookings.map((booking) => <option key={booking.id} value={booking.id}>{booking.serviceName} · {new Date(booking.startsAt).toLocaleString()}</option>)}
              </select>
            </label>
            <button type="button" disabled={saving || loading || !bookingId || !ledger || ledger.balance < 1} onClick={() => void redeem()}>Aplicar 1 crédito</button>
          </div>}
          {ledger && <ul className="live-list">
            {ledger.entries.map((entry) => <li key={entry.id}>
              <div><strong>{entry.entryType === "REDEMPTION" ? "Usado" : entry.direction > 0 ? "Concedido" : "Ajuste"}</strong><small>{entry.reason} · {new Date(entry.createdAt).toLocaleString()}</small></div>
              <span>{entry.direction > 0 ? "+" : "−"}{entry.quantity}</span>
            </li>)}
            {ledger.entries.length === 0 && <li><span>Nenhum movimento registrado.</span></li>}
          </ul>}
        </>
      )}
    </section>
  );
}
