import { useCallback, useEffect, useState, type FormEvent } from "react";
import {
  createManualCustomerCharge,
  getTenantPaymentSettings,
  listCustomerPaymentCharges,
  recordManualCustomerPayment,
  updateTenantPaymentSettings,
  type ApiClientOptions,
  type Customer,
  type CustomerPaymentCharge,
  type TenantPaymentSettings,
} from "./lib/api";

type Props = {
  tenantSlug: string;
  role: "OWNER" | "ADMIN" | "MANAGER" | "STAFF" | "VIEWER";
  customers: Customer[];
  apiOptions: ApiClientOptions;
};

function newIdempotencyKey(): string {
  if (typeof crypto.randomUUID === "function") return crypto.randomUUID();
  if (typeof crypto.getRandomValues !== "function") throw new Error("Este navegador não oferece geração segura de chaves.");
  const bytes = crypto.getRandomValues(new Uint8Array(16));
  bytes[6] = (bytes[6] & 0x0f) | 0x40;
  bytes[8] = (bytes[8] & 0x3f) | 0x80;
  const hex = Array.from(bytes, value => value.toString(16).padStart(2, "0")).join("");
  return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`;
}

function parseMinorUnits(input: string): number | null {
  const value = input.trim().replace(",", ".");
  if (!/^(?:0|[1-9]\d{0,7})(?:\.\d{1,2})?$/.test(value)) return null;
  const [whole, fraction = ""] = value.split(".");
  const minor = Number(whole) * 100 + Number(fraction.padEnd(2, "0"));
  return Number.isSafeInteger(minor) && minor > 0 && minor <= 1_000_000_000 ? minor : null;
}

function formatAmount(amountMinor: number, currency: string): string {
  return new Intl.NumberFormat("pt-BR", { style: "currency", currency }).format(amountMinor / 100);
}

function formatDate(value: string | null): string {
  if (!value) return "—";
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? "—" : new Intl.DateTimeFormat("pt-BR", { dateStyle: "short", timeStyle: "short" }).format(date);
}

export function CustomerPaymentsPanel({ tenantSlug, role, customers, apiOptions }: Props) {
  const canManage = ["OWNER", "ADMIN", "MANAGER", "STAFF"].includes(role);
  const canConfigure = role === "OWNER" || role === "ADMIN";
  const [settings, setSettings] = useState<TenantPaymentSettings | null>(null);
  const [charges, setCharges] = useState<CustomerPaymentCharge[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [customerId, setCustomerId] = useState("");
  const [amount, setAmount] = useState("");
  const [description, setDescription] = useState("");
  const [dueAt, setDueAt] = useState("");
  const [settling, setSettling] = useState<CustomerPaymentCharge | null>(null);
  const [reference, setReference] = useState("");
  const [confirmedReceived, setConfirmedReceived] = useState(false);

  const reload = useCallback(async () => {
    setError("");
    const [nextSettings, nextCharges] = await Promise.all([
      getTenantPaymentSettings(tenantSlug, apiOptions),
      listCustomerPaymentCharges(tenantSlug, apiOptions, { limit: 100 }),
    ]);
    setSettings(nextSettings);
    setCharges(nextCharges);
  }, [tenantSlug, apiOptions]);

  useEffect(() => {
    let active = true;
    setLoading(true);
    void reload().catch(cause => {
      if (active) setError(cause instanceof Error ? cause.message : "Não foi possível carregar cobranças.");
    }).finally(() => {
      if (active) setLoading(false);
    });
    return () => { active = false; };
  }, [reload]);

  const configureManual = async () => {
    if (!settings || !canConfigure || saving) return;
    setSaving(true);
    setError("");
    setNotice("");
    try {
      const next = await updateTenantPaymentSettings(tenantSlug, apiOptions, {
        provider: "MANUAL",
        countryCode: settings.countryCode,
        currency: settings.currency,
      });
      setSettings(next);
      setNotice("Registro manual habilitado. Isso não conecta checkout ou cobrança automática.");
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível habilitar o registro manual.");
    } finally {
      setSaving(false);
    }
  };

  const submitCharge = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!canManage || saving) return;
    const amountMinor = parseMinorUnits(amount);
    if (!customerId || amountMinor === null || !description.trim()) {
      setError("Selecione um cliente ativo e informe valor e descrição válidos.");
      return;
    }
    setSaving(true);
    setError("");
    setNotice("");
    try {
      await createManualCustomerCharge(tenantSlug, {
        customerId,
        amountMinor,
        description,
        dueAt: dueAt ? new Date(dueAt).toISOString() : null,
        idempotencyKey: newIdempotencyKey(),
      }, apiOptions);
      setAmount("");
      setDescription("");
      setDueAt("");
      await reload();
      setNotice("Cobrança registrada como pendente. Nenhum pagamento foi processado.");
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível registrar a cobrança.");
    } finally {
      setSaving(false);
    }
  };

  const submitReceipt = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!settling || !confirmedReceived || saving) return;
    setSaving(true);
    setError("");
    setNotice("");
    try {
      await recordManualCustomerPayment(tenantSlug, settling.id, {
        idempotencyKey: newIdempotencyKey(),
        reference: reference.trim() || null,
      }, apiOptions);
      setSettling(null);
      setReference("");
      setConfirmedReceived(false);
      await reload();
      setNotice("Recebimento manual registrado com usuário e horário no histórico de auditoria.");
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível registrar o recebimento.");
    } finally {
      setSaving(false);
    }
  };

  const customerName = (id: string) => customers.find(customer => customer.id === id)?.fullName ?? "Cliente";
  const manualEnabled = settings?.provider === "MANUAL" && settings.chargesEnabled;

  return <section className="live-panel" aria-labelledby="customer-payment-ledger-title">
    <div className="live-panel-title">
      <h3 id="customer-payment-ledger-title">Cobranças de clientes</h3>
      <span>{loading ? "Carregando…" : settings ? settings.provider + " · " + settings.currency : "API indisponível"}</span>
    </div>
    <p className="live-help-note">Modo manual para o piloto: registre valores a receber e confirme o recebimento só depois de conferir o dinheiro fora do KOVIAN. Não processa cartão, Pix, boleto ou recorrência.</p>
    <p className="live-help-note">Este registro ainda não gera documento contábil nem lançamento no livro-razão. Evite duplicar a mesma cobrança no módulo contábil.</p>
    {error && <p className="live-error" role="alert">{error}</p>}
    {notice && <p className="live-success" role="status">{notice}</p>}
    {loading ? <p role="status">Carregando cobranças…</p> : !settings ? <p>Configuração de pagamento indisponível. Verifique a API e a migração V12.</p> : <>
      {!manualEnabled && (settings.provider === "NONE" || settings.provider === "MANUAL") && canConfigure && <button type="button" className="primary-button" disabled={saving} onClick={()=>void configureManual()}>{saving ? "Salvando…" : "Habilitar registro manual"}</button>}
      {!manualEnabled && settings.provider !== "NONE" && settings.provider !== "MANUAL" && <p>O provedor selecionado ainda não concluiu onboarding. Cobranças online estão bloqueadas.</p>}
      {manualEnabled && canManage && <form className="live-inline-form" onSubmit={submitCharge}>
        <div className="live-panel-title"><h4>Nova cobrança manual</h4></div>
        <label>Cliente<select required value={customerId} onChange={event=>setCustomerId(event.target.value)}><option value="">Selecione um cliente</option>{customers.filter(customer=>customer.status==="ACTIVE").map(customer=><option key={customer.id} value={customer.id}>{customer.fullName}</option>)}</select></label>
        <div className="live-form-pair">
          <label>Valor ({settings.currency})<input required inputMode="decimal" maxLength={12} value={amount} onChange={event=>setAmount(event.target.value)} placeholder="0,00"/></label>
          <label>Vencimento (opcional)<input type="datetime-local" value={dueAt} onChange={event=>setDueAt(event.target.value)}/></label>
        </div>
        <label>Descrição<input required maxLength={500} value={description} onChange={event=>setDescription(event.target.value)} placeholder="Ex.: 4 aulas de personal"/></label>
        <button className="primary-button" disabled={saving}>{saving ? "Salvando…" : "Registrar valor a receber"}</button>
      </form>}
      {settling && <form className="live-inline-form" onSubmit={submitReceipt}>
        <div className="live-panel-title"><h4>Confirmar recebimento offline</h4></div>
        <p>Confirme que recebeu {formatAmount(settling.amountMinor, settling.currency)} de {customerName(settling.customerId)} fora do KOVIAN. Essa ação não verifica banco ou provedor.</p>
        <label>Referência do comprovante (opcional)<input maxLength={500} value={reference} onChange={event=>setReference(event.target.value)} placeholder="Não informe dados de cartão ou credenciais"/></label>
        <label><input type="checkbox" checked={confirmedReceived} onChange={event=>setConfirmedReceived(event.target.checked)}/> Confirmo que o valor foi recebido e conferido.</label>
        <div className="live-row-actions"><button className="primary-button" disabled={saving||!confirmedReceived}>{saving ? "Salvando…" : "Registrar recebimento"}</button><button type="button" className="secondary-button" disabled={saving} onClick={()=>setSettling(null)}>Voltar</button></div>
      </form>}
      {charges.length ? <ul className="live-list">{charges.map(charge=><li key={charge.id}><div>
        <strong>{customerName(charge.customerId)} · {formatAmount(charge.amountMinor, charge.currency)}</strong>
        <small>{charge.description} · {charge.status} · vence {formatDate(charge.dueAt)}</small>
        {charge.paidAt && <small>Recebido em {formatDate(charge.paidAt)}</small>}
      </div>{manualEnabled && canManage && ["PENDING","OVERDUE"].includes(charge.status) && charge.providerCode==="MANUAL" && <button type="button" className="secondary-button" disabled={saving} onClick={()=>{setSettling(charge);setReference("");setConfirmedReceived(false);}}>Registrar recebimento</button>}</li>)}</ul> : <p>Nenhuma cobrança de cliente registrada neste workspace.</p>}
    </>}
  </section>;
}
