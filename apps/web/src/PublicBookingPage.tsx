import { useEffect, useState, type FormEvent, type CSSProperties } from "react";
import { CalendarDays, CheckCircle2, Clock3, LoaderCircle, ShieldCheck } from "lucide-react";
import "./public-booking.css";

type PublicService = { id: string; name: string; description: string | null; durationMinutes: number; price: number; currency: string };
type PublicSlot = { startsAt: string; endsAt: string; resourceId: string | null };
type Hold = { holdId: string; confirmationToken: string; expiresAt: string; status: string };
type PublicBranding = { businessName: string; shortName: string; accentColor: string; logoAvailable: boolean };
type ApiError = { message?: string; error?: string; detail?: string };
const apiBase = (import.meta.env.VITE_KOVIAN_API_BASE_URL ?? "").trim().replace(/\/+$/, "");
const localDateOffset = (days: number) => {
  const date = new Date(); date.setDate(date.getDate() + days);
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;
};
const formatMoney = (amount: number, currency: string) => new Intl.NumberFormat("pt-BR", { style: "currency", currency }).format(amount);
const formatDateTime = (value: string) => new Intl.DateTimeFormat("pt-BR", { dateStyle: "full", timeStyle: "short" }).format(new Date(value));

async function responseError(response: Response): Promise<Error> {
  try {
    const body = await response.json() as ApiError;
    return new Error(body.message ?? body.detail ?? body.error ?? `Não foi possível concluir a solicitação (${response.status}).`);
  } catch { return new Error(`Não foi possível concluir a solicitação (${response.status}).`); }
}

export function PublicBookingPage({ tenantSlug }: { tenantSlug: string }) {
  const [services, setServices] = useState<PublicService[]>([]);
  const [serviceId, setServiceId] = useState("");
  const [date, setDate] = useState(localDateOffset(1));
  const [slots, setSlots] = useState<PublicSlot[]>([]);
  const [selectedSlot, setSelectedSlot] = useState<PublicSlot | null>(null);
  const [customer, setCustomer] = useState({ name: "", email: "", phone: "" });
  const [hold, setHold] = useState<Hold | null>(null);
  const [confirmedBookingId, setConfirmedBookingId] = useState("");
  const [loadingServices, setLoadingServices] = useState(true);
  const [loadingSlots, setLoadingSlots] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [publicBranding, setPublicBranding] = useState<PublicBranding | null>(null);
  const [holdSecondsRemaining, setHoldSecondsRemaining] = useState(0);

  useEffect(() => {
    if (!apiBase) { setLoadingServices(false); setError("O endereço da API ainda não foi configurado para o agendamento público."); return; }
    const abort = new AbortController();
    setLoadingServices(true); setError("");
    void fetch(`${apiBase}/api/public/booking/${encodeURIComponent(tenantSlug)}/services`, { signal: abort.signal, headers: { Accept: "application/json" } })
      .then(async response => { if (!response.ok) throw await responseError(response); return response.json() as Promise<PublicService[]>; })
      .then(result => { setServices(result); setServiceId(current => result.some(item => item.id === current) ? current : (result[0]?.id ?? "")); if (!result.length) setNotice("Este estabelecimento ainda não publicou serviços para agendamento online."); })
      .catch(cause => { if (!abort.signal.aborted) setError(cause instanceof Error ? cause.message : "Não foi possível carregar os serviços."); })
      .finally(() => { if (!abort.signal.aborted) setLoadingServices(false); });
    return () => abort.abort();
  }, [tenantSlug]);

  useEffect(() => {
    if (!apiBase) { setPublicBranding(null); return; }
    const abort = new AbortController();
    void fetch(`${apiBase}/api/public/booking/${encodeURIComponent(tenantSlug)}/branding`, {
      signal: abort.signal, headers: { Accept: "application/json" },
    })
      .then(response => response.ok ? response.json() as Promise<PublicBranding> : null)
      .then(result => { if (!abort.signal.aborted) setPublicBranding(result); })
      .catch(() => { if (!abort.signal.aborted) setPublicBranding(null); });
    return () => abort.abort();
  }, [tenantSlug]);

  useEffect(() => {
    if (!apiBase || !serviceId || !date || confirmedBookingId) { setSlots([]); return; }
    const abort = new AbortController();
    setLoadingSlots(true); setError(""); setSelectedSlot(null); setHold(null); setNotice("");
    const params = new URLSearchParams({ date, serviceId });
    void fetch(`${apiBase}/api/public/booking/${encodeURIComponent(tenantSlug)}/slots?${params}`, { signal: abort.signal, headers: { Accept: "application/json" } })
      .then(async response => { if (!response.ok) throw await responseError(response); return response.json() as Promise<PublicSlot[]>; })
      .then(result => { setSlots(result); if (!result.length) setNotice("Não há horários disponíveis nessa data. Experimente outro dia."); })
      .catch(cause => { if (!abort.signal.aborted) setError(cause instanceof Error ? cause.message : "Não foi possível consultar os horários."); })
      .finally(() => { if (!abort.signal.aborted) setLoadingSlots(false); });
    return () => abort.abort();
  }, [tenantSlug, serviceId, date, confirmedBookingId]);

  useEffect(() => {
    if (!hold) { setHoldSecondsRemaining(0); return; }
    const expiresAt = new Date(hold.expiresAt).getTime();
    const updateRemaining = () => {
      const seconds = Math.max(0, Math.ceil((expiresAt - Date.now()) / 1000));
      setHoldSecondsRemaining(seconds);
      if (seconds === 0) {
        setHold(null);
        setSelectedSlot(null);
        setNotice("O prazo da reserva temporária terminou. Escolha novamente um horário disponível.");
      }
    };
    updateRemaining();
    const timer = window.setInterval(updateRemaining, 1000);
    return () => window.clearInterval(timer);
  }, [hold]);

  const createHold = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!selectedSlot || !serviceId) return;
    setSubmitting(true); setError(""); setNotice("");
    try {
      const response = await fetch(`${apiBase}/api/public/booking/${encodeURIComponent(tenantSlug)}/holds`, {
        method: "POST", headers: { "Content-Type": "application/json", Accept: "application/json" },
        body: JSON.stringify({ serviceId, resourceId: selectedSlot.resourceId, startsAt: selectedSlot.startsAt,
          customerName: customer.name.trim(), customerEmail: customer.email.trim() || null, customerPhone: customer.phone.trim(),
          idempotencyKey: crypto.randomUUID() }),
      });
      if (!response.ok) throw await responseError(response);
      const result = await response.json() as Hold;
      setHold(result); setNotice("Horário reservado temporariamente. Confirme antes do vencimento para concluir o agendamento.");
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Não foi possível reservar esse horário."); }
    finally { setSubmitting(false); }
  };

  const confirmHold = async () => {
    if (!hold) return;
    setSubmitting(true); setError("");
    try {
      const response = await fetch(`${apiBase}/api/public/booking/${encodeURIComponent(tenantSlug)}/holds/${encodeURIComponent(hold.holdId)}/confirm`, {
        method: "POST", headers: { "Content-Type": "application/json", Accept: "application/json" },
        body: JSON.stringify({ confirmationToken: hold.confirmationToken }),
      });
      if (!response.ok) throw await responseError(response);
      const result = await response.json() as { bookingId: string; status: string };
      setConfirmedBookingId(result.bookingId); setHold(null); setNotice("Agendamento confirmado com sucesso.");
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Não foi possível confirmar o agendamento."); }
    finally { setSubmitting(false); }
  };

  const cancelHold = async () => {
    if (!hold) return;
    setSubmitting(true); setError("");
    try {
      const response = await fetch(`${apiBase}/api/public/booking/${encodeURIComponent(tenantSlug)}/holds/${encodeURIComponent(hold.holdId)}/cancel`, {
        method: "POST", headers: { "Content-Type": "application/json", Accept: "application/json" },
        body: JSON.stringify({ confirmationToken: hold.confirmationToken }),
      });
      if (!response.ok) throw await responseError(response);
      setHold(null); setSelectedSlot(null); setNotice("Reserva tempor\u00e1ria cancelada. O hor\u00e1rio foi liberado para outras pessoas.");
    } catch (cause) { setError(cause instanceof Error ? cause.message : "N\u00e3o foi poss\u00edvel cancelar a reserva."); }
    finally { setSubmitting(false); }
  };
  const selectedService = services.find(item => item.id === serviceId);
  return <main className="public-booking-shell">
    <section className="public-booking-card" style={{ "--public-brand-accent": publicBranding?.accentColor ?? "#6253d8" } as CSSProperties}>
      <header className="public-booking-brand"><span className="public-booking-mark">{publicBranding?.logoAvailable ? <img src={`${apiBase}/api/public/booking/${encodeURIComponent(tenantSlug)}/logo`} alt={publicBranding.businessName} /> : <CalendarDays size={24}/>}</span><span><strong>{publicBranding?.businessName ?? "KOVIAN"}</strong><small>Agendamento online</small></span><span className="public-booking-secure"><ShieldCheck size={15}/> Seguro</span></header>
      {confirmedBookingId ? <div className="public-booking-success"><CheckCircle2 size={48}/><p className="public-booking-eyebrow">AGENDAMENTO CONFIRMADO</p><h1>Está marcado!</h1><p>Seu horário foi confirmado. Guarde o código abaixo para consultar o atendimento.</p><code>{confirmedBookingId}</code><button type="button" className="public-booking-primary" onClick={() => window.location.reload()}>Fazer outro agendamento</button></div> : <>
        <div className="public-booking-heading"><p className="public-booking-eyebrow">SEU PRÓXIMO HORÁRIO</p><h1>{publicBranding?.businessName ? `Agende com ${publicBranding.businessName}` : "Agende seu atendimento"}</h1><p>Escolha o serviço, encontre um horário livre e confirme sua reserva.</p></div>
        {error && <div className="public-booking-alert" role="alert">{error}</div>}
        {notice && !error && <div className="public-booking-notice" role="status">{notice}</div>}
        {loadingServices ? <p className="public-booking-loading"><LoaderCircle className="public-booking-spin" size={18}/> Carregando serviços…</p> : services.length > 0 && <>
          <div className="public-booking-field"><label htmlFor="public-service">Serviço</label><select id="public-service" value={serviceId} disabled={Boolean(hold) || submitting} onChange={event => setServiceId(event.target.value)}>{services.map(service => <option key={service.id} value={service.id}>{service.name} · {service.durationMinutes} min · {formatMoney(service.price, service.currency)}</option>)}</select>{selectedService?.description && <small>{selectedService.description}</small>}</div>
          <div className="public-booking-field"><label htmlFor="public-date">Data</label><input id="public-date" type="date" min={localDateOffset(0)} value={date} disabled={Boolean(hold) || submitting} onChange={event => setDate(event.target.value)}/></div>
          <div className="public-booking-field"><label>Horários disponíveis</label>{loadingSlots ? <p className="public-booking-loading"><LoaderCircle className="public-booking-spin" size={18}/> Buscando horários…</p> : <div className="public-booking-slots">{slots.map(slot => <button key={slot.startsAt} type="button" className={selectedSlot?.startsAt === slot.startsAt ? "selected" : ""} disabled={Boolean(hold) || submitting} onClick={() => setSelectedSlot(slot)}><Clock3 size={15}/>{new Intl.DateTimeFormat("pt-BR", { hour: "2-digit", minute: "2-digit" }).format(new Date(slot.startsAt))}</button>)}</div>}</div>
          {!hold && <form className="public-booking-form" onSubmit={createHold}>
            <h2>Seus dados</h2><label>Nome completo<input required maxLength={180} autoComplete="name" value={customer.name} onChange={event => setCustomer(old => ({ ...old, name: event.target.value }))}/></label>
            <label>Celular<input required maxLength={40} autoComplete="tel" inputMode="tel" value={customer.phone} onChange={event => setCustomer(old => ({ ...old, phone: event.target.value }))}/></label>
            <label>E-mail (opcional)<input type="email" maxLength={320} autoComplete="email" value={customer.email} onChange={event => setCustomer(old => ({ ...old, email: event.target.value }))}/></label>
            <button type="submit" className="public-booking-primary" disabled={!selectedSlot || submitting}>{submitting ? "Reservando…" : "Reservar horário"}</button>
            <p className="public-booking-privacy">Seus dados serão usados para registrar e administrar este agendamento.</p>
          </form>}
          {hold && <div className="public-booking-confirm"><div><p className="public-booking-eyebrow">HORÁRIO RESERVADO</p><h2>{selectedService?.name}</h2><p role="timer" aria-label={`Tempo restante para confirmar: ${Math.floor(holdSecondsRemaining / 60)} minutos e ${holdSecondsRemaining % 60} segundos`} aria-live="off">Prazo para confirmar: {String(Math.floor(holdSecondsRemaining / 60)).padStart(2, "0")}:{String(holdSecondsRemaining % 60).padStart(2, "0")}</p><p>Expira em {formatDateTime(hold.expiresAt)}</p><p>Atendimento: {selectedSlot ? formatDateTime(selectedSlot.startsAt) : "Horário selecionado"}</p></div><button type="button" className="public-booking-primary" onClick={() => void confirmHold()} disabled={submitting || holdSecondsRemaining <= 0}>{submitting ? "Confirmando…" : holdSecondsRemaining <= 0 ? "Reserva expirada" : "Confirmar agendamento"}</button><button type="button" className="public-booking-secondary" disabled={submitting} onClick={() => void cancelHold()}>{submitting ? "Cancelando..." : "Cancelar reserva tempor\u00e1ria"}</button></div>}
        </>}
      </>}
      <footer className="public-booking-footer">Agendamento processado pelo KOVIAN. A disponibilidade é validada novamente no servidor antes da confirmação.</footer>
    </section>
  </main>;
}