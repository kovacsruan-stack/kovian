import { useEffect, useState, type FormEvent, type CSSProperties } from "react";
import { CalendarDays, CheckCircle2, Clock3, LoaderCircle, ShieldCheck, ArrowLeft } from "lucide-react";
import "./public-booking.css";
import { useKovianLanguage } from "./lib/i18n";

type PublicService = { id: string; name: string; description: string | null; durationMinutes: number; price: number; currency: string };
type PublicSlot = { startsAt: string; endsAt: string; resourceId: string | null };
type Hold = { holdId: string; confirmationToken: string; expiresAt: string; status: string };
type PublicBranding = { businessName: string; shortName: string; accentColor: string; logoAvailable: boolean };
type ApiError = { message?: string; error?: string; detail?: string };
const apiBase = (import.meta.env.VITE_KOVIAN_API_BASE_URL ?? "").trim().replace(/\/+$/, "");

function createPublicBookingIdempotencyKey(): string {
  if (typeof crypto.randomUUID === "function") return crypto.randomUUID();
  if (typeof crypto.getRandomValues !== "function") {
    throw new Error("Este navegador não oferece geração segura de chaves. Abra o Kovian em uma conexão segura.");
  }
  const bytes = crypto.getRandomValues(new Uint8Array(16));
  bytes[6] = (bytes[6] & 0x0f) | 0x40;
  bytes[8] = (bytes[8] & 0x3f) | 0x80;
  const hex = Array.from(bytes, value => value.toString(16).padStart(2, "0")).join("");
  return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`;
}

const demoServiceTranslations: Record<string, string> = {
  "Consultoria inicial": "Initial consultation",
  "Avaliação completa e alinhamento dos objetivos": "Comprehensive assessment and goal alignment",
  "Sessão individual": "Individual session",
  "Atendimento personalizado presencial ou online": "Personalized in-person or online session",
  "Consulta inicial": "Initial appointment",
  "Diagnóstico inicial rápido e encaminhamento": "Brief initial assessment and next steps",
};
const publicMessageTranslations: Record<string, string> = {
  "O endereço da API ainda não foi configurado para o agendamento público.": "The API address has not been configured for public booking.",
  "Este estabelecimento ainda não publicou serviços para agendamento online.": "This business has not published any services for online booking yet.",
  "Não foi possível carregar os serviços.": "Unable to load services.",
  "Não há horários disponíveis nessa data. Experimente outro dia.": "No time slots are available on this date. Try another day.",
  "Não foi possível consultar os horários.": "Unable to retrieve available time slots.",
  "O prazo da reserva temporária terminou. Escolha novamente um horário disponível.": "The temporary hold expired. Please choose an available time again.",
  "MODO DEMONSTRAÇÃO: este horário é fictício e não bloqueia a agenda real.": "DEMO MODE: this time slot is fictional and does not block the real schedule.",
  "Horário reservado temporariamente no sistema. Confirme antes do vencimento para concluir o agendamento.": "Your time slot is temporarily held. Confirm before it expires to complete the booking.",
  "Não foi possível reservar esse horário.": "Unable to hold this time slot.",
  "DEMONSTRAÇÃO: confirmação fictícia salva apenas neste navegador. Nenhum agendamento real foi criado.": "DEMO: fictional confirmation saved only in this browser. No real booking was created.",
  "Agendamento confirmado com sucesso.": "Booking confirmed successfully.",
  "Não foi possível confirmar o agendamento.": "Unable to confirm the booking.",
  "Reserva fictícia da demonstração cancelada. Nenhum horário real foi liberado.": "Demo reservation cancelled. No real time slot was released.",
  "Reserva temporária cancelada. O horário foi liberado para outras pessoas.": "Temporary hold cancelled. The time slot is now available to others.",
  "Não foi possível cancelar a reserva.": "Unable to cancel the reservation.",
};

function createPublicBookingIdempotencyKey(): string {
  if (typeof crypto.getRandomValues !== "function") {
    throw new Error("Este navegador não oferece geração criptograficamente segura de chaves.");
  }
  const bytes = crypto.getRandomValues(new Uint8Array(16));
  bytes[6] = (bytes[6] & 0x0f) | 0x40;
  bytes[8] = (bytes[8] & 0x3f) | 0x80;
  const hex = Array.from(bytes, value => value.toString(16).padStart(2, "0")).join("");
  return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`;
}

const localDateOffset = (days: number) => {
  const date = new Date(); date.setDate(date.getDate() + days);
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;
};

async function responseError(response: Response): Promise<Error> {
  try {
    const body = await response.json() as ApiError;
    return new Error(body.message ?? body.detail ?? body.error ?? `Não foi possível concluir a solicitação (${response.status}).`);
  } catch { return new Error(`Não foi possível concluir a solicitação (${response.status}).`); }
}

export function PublicBookingPage({ tenantSlug }: { tenantSlug: string }) {
  const { language, changeLanguage, t, locale, formatMoney, formatDateTime } = useKovianLanguage();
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

  const navigateTo = (path: string) => {
    window.history.pushState({}, "", path);
    window.dispatchEvent(new Event("popstate"));
  };

  useEffect(() => {
    if (!apiBase) {
      try {
        const localServices = localStorage.getItem("kovian-demo-services");
        if (localServices) {
          const parsed = JSON.parse(localServices);
          if (Array.isArray(parsed) && parsed.length > 0) {
            const mapped: PublicService[] = parsed
              .filter((s: { active?: boolean }) => s.active !== false)
              .map((s: { id: number | string; name: string; category?: string; duration?: number; price?: number }) => ({
                id: String(s.id),
                name: s.name,
                description: s.category ? `Categoria: ${s.category}` : null,
                durationMinutes: s.duration || 30,
                price: s.price || 0,
                currency: "BRL",
              }));
            if (mapped.length > 0) {
              setServices(mapped);
              setServiceId(mapped[0].id);
              setLoadingServices(false);
              return;
            }
          }
        }
      } catch { /* use standard default services */ }
      const fallback: PublicService[] = [
        { id: "1", name: "Consultoria inicial", description: "Avaliação completa e alinhamento dos objetivos", durationMinutes: 60, price: 150, currency: "BRL" },
        { id: "2", name: "Sessão individual", description: "Atendimento personalizado presencial ou online", durationMinutes: 45, price: 90, currency: "BRL" },
        { id: "3", name: "Consulta inicial", description: "Diagnóstico inicial rápido e encaminhamento", durationMinutes: 30, price: 60, currency: "BRL" },
      ];
      setServices(fallback);
      setServiceId(fallback[0].id);
      setNotice("O endereço da API ainda não foi configurado para o agendamento público.");
      setLoadingServices(false);
      return;
    }
    const abort = new AbortController();
    setLoadingServices(true); setError("");
    void fetch(`${apiBase}/api/public/booking/${encodeURIComponent(tenantSlug)}/services`, { signal: AbortSignal.any([abort.signal, AbortSignal.timeout(15_000)]), headers: { Accept: "application/json" } })
      .then(async response => { if (!response.ok) throw await responseError(response); return response.json() as Promise<PublicService[]>; })
      .then(result => { setServices(result); setServiceId(current => result.some(item => item.id === current) ? current : (result[0]?.id ?? "")); if (!result.length) setNotice("Este estabelecimento ainda não publicou serviços para agendamento online."); })
      .catch(cause => { if (!abort.signal.aborted) setError(cause instanceof Error ? cause.message : "Não foi possível carregar os serviços."); })
      .finally(() => { if (!abort.signal.aborted) setLoadingServices(false); });
    return () => abort.abort();
  }, [tenantSlug]);

  useEffect(() => {
    if (!apiBase) {
      try {
        const localBranding = localStorage.getItem("kovian-demo-branding");
        if (localBranding) {
          const parsed = JSON.parse(localBranding);
          setPublicBranding({
            businessName: parsed.businessName || "Minha empresa",
            shortName: parsed.shortName || "ME",
            accentColor: parsed.accentColor || "#6b5ce7",
            logoAvailable: false,
          });
          return;
        }
      } catch { /* use default branding */ }
      setPublicBranding({ businessName: "Kovian Demo", shortName: "KD", accentColor: "#6b5ce7", logoAvailable: false });
      return;
    }
    const abort = new AbortController();
    void fetch(`${apiBase}/api/public/booking/${encodeURIComponent(tenantSlug)}/branding`, {
      signal: AbortSignal.any([abort.signal, AbortSignal.timeout(15_000)]), headers: { Accept: "application/json" },
    })
      .then(response => response.ok ? response.json() as Promise<PublicBranding> : null)
      .then(result => { if (!abort.signal.aborted) setPublicBranding(result); })
      .catch(() => { if (!abort.signal.aborted) setPublicBranding(null); });
    return () => abort.abort();
  }, [tenantSlug]);

  useEffect(() => {
    if (!serviceId || !date || confirmedBookingId) { setSlots([]); return; }
    if (!apiBase) {
      setLoadingSlots(true); setError(""); setSelectedSlot(null); setHold(null); setNotice("");
      const times = ["09:00", "10:30", "14:00", "15:30", "17:00"];
      const generated: PublicSlot[] = times.map(t => ({
        startsAt: `${date}T${t}:00`,
        endsAt: `${date}T${t}:00`,
        resourceId: "demo-prof-1",
      }));
      setSlots(generated);
      setLoadingSlots(false);
      return;
    }
    const abort = new AbortController();
    setLoadingSlots(true); setError(""); setSelectedSlot(null); setHold(null); setNotice("");
    const params = new URLSearchParams({ date, serviceId });
    void fetch(`${apiBase}/api/public/booking/${encodeURIComponent(tenantSlug)}/slots?${params}`, { signal: AbortSignal.any([abort.signal, AbortSignal.timeout(15_000)]), headers: { Accept: "application/json" } })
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
    if (!apiBase) {
      const mockHold: Hold = {
        holdId: `hold-${Date.now()}`,
        confirmationToken: `token-${Date.now()}`,
        expiresAt: new Date(Date.now() + 5 * 60000).toISOString(),
        status: "HELD",
      };
      setHold(mockHold);
      setNotice("MODO DEMONSTRAÇÃO: este horário é fictício e não bloqueia a agenda real.");
      setSubmitting(false);
      return;
    }
    try {
      const response = await fetch(`${apiBase}/api/public/booking/${encodeURIComponent(tenantSlug)}/holds`, {
        method: "POST", signal: AbortSignal.timeout(15_000), headers: { "Content-Type": "application/json", Accept: "application/json" },
        body: JSON.stringify({ serviceId, resourceId: selectedSlot.resourceId, startsAt: selectedSlot.startsAt,
          customerName: customer.name.trim(), customerEmail: customer.email.trim() || null, customerPhone: customer.phone.trim(),
          idempotencyKey: createPublicBookingIdempotencyKey() }),
      });
      if (!response.ok) throw await responseError(response);
      const result = await response.json() as Hold;
      setHold(result); setNotice("Horário reservado temporariamente no sistema. Confirme antes do vencimento para concluir o agendamento.");
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Não foi possível reservar esse horário."); }
    finally { setSubmitting(false); }
  };

  const confirmHold = async () => {
    if (!hold) return;
    setSubmitting(true); setError("");
    if (!apiBase) {
      const code = `DEMO-${Math.floor(1000 + Math.random() * 9000)}`;
      setConfirmedBookingId(code);
      setHold(null);
      setNotice("DEMONSTRAÇÃO: confirmação fictícia salva apenas neste navegador. Nenhum agendamento real foi criado.");
      try {
        const raw = localStorage.getItem("kovian-demo-bookings");
        const existing = raw ? JSON.parse(raw) : [];
        const chosenService = services.find(s => s.id === serviceId);
        const [slotDate, slotTime] = selectedSlot?.startsAt.split("T") ?? [date, "10:00"];
        const newBooking = {
          id: Date.now(),
          customer: customer.name.trim() || "Cliente online",
          service: chosenService?.name ?? "Atendimento",
          date: slotDate,
          time: (slotTime || "10:00").slice(0, 5),
          status: "Confirmado",
        };
        localStorage.setItem("kovian-demo-bookings", JSON.stringify([...existing, newBooking]));
      } catch { /* storage fallback */ }
      setSubmitting(false);
      return;
    }
    try {
      const response = await fetch(`${apiBase}/api/public/booking/${encodeURIComponent(tenantSlug)}/holds/${encodeURIComponent(hold.holdId)}/confirm`, {
        method: "POST", signal: AbortSignal.timeout(15_000), headers: { "Content-Type": "application/json", Accept: "application/json" },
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
    if (!apiBase) {
      setHold(null);
      setSelectedSlot(null);
      setNotice("Reserva fictícia da demonstração cancelada. Nenhum horário real foi liberado.");
      setSubmitting(false);
      return;
    }
    try {
      const response = await fetch(`${apiBase}/api/public/booking/${encodeURIComponent(tenantSlug)}/holds/${encodeURIComponent(hold.holdId)}/cancel`, {
        method: "POST", signal: AbortSignal.timeout(15_000), headers: { "Content-Type": "application/json", Accept: "application/json" },
        body: JSON.stringify({ confirmationToken: hold.confirmationToken }),
      });
      if (!response.ok) throw await responseError(response);
      setHold(null); setSelectedSlot(null); setNotice("Reserva temporária cancelada. O horário foi liberado para outras pessoas.");
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Não foi possível cancelar a reserva."); }
    finally { setSubmitting(false); }
  };
  const selectedService = services.find(item => item.id === serviceId);
  return <main className="public-booking-shell">
    <section className="public-booking-card" style={{ "--public-brand-accent": publicBranding?.accentColor ?? "#6253d8" } as CSSProperties}>
      <header className="public-booking-brand">
        <span className="public-booking-mark">
          {publicBranding?.logoAvailable && apiBase ? (
            <img src={`${apiBase}/api/public/booking/${encodeURIComponent(tenantSlug)}/logo`} alt={publicBranding.businessName} />
          ) : (
            <CalendarDays size={24}/>
          )}
        </span>
        <span>
          <strong>{publicBranding?.businessName ?? "KOVIAN"}</strong>
          <small>{apiBase ? t("Agendamento online", "Online booking") : t("DEMONSTRAÇÃO · sem agenda real", "DEMO · no real schedule")}</small>
        </span>
        <label style={{ display: "inline-flex", alignItems: "center", gap: 4, fontSize: 11 }}><span aria-hidden="true">🌐</span><select aria-label={t("Idioma", "Language")} value={language} onChange={event => changeLanguage(event.target.value as "pt" | "en")}><option value="pt">Português</option><option value="en">English</option></select></label>
        <button
          type="button"
          className="public-booking-secondary"
          style={{ marginLeft: "auto", fontSize: "11px", minHeight: "32px", padding: "4px 10px", display: "inline-flex", alignItems: "center", gap: "5px" }}
          onClick={() => navigateTo("/demo")}
        >
          <ArrowLeft size={13}/> {t("Painel", "Dashboard")}
        </button>
      </header>
      {confirmedBookingId ? <div className="public-booking-success"><CheckCircle2 size={48}/><p className="public-booking-eyebrow">{apiBase ? t("AGENDAMENTO CONFIRMADO", "BOOKING CONFIRMED") : t("CONFIRMAÇÃO DE DEMONSTRAÇÃO", "DEMO CONFIRMATION")}</p><h1>{apiBase ? t("Está marcado!", "You are booked!") : t("Simulação concluída", "Demo completed")}</h1><p>{apiBase ? t("Seu horário foi confirmado. Guarde o código abaixo para consultar o atendimento.", "Your time is confirmed. Keep the code below to look up your appointment.") : t("Esta confirmação é fictícia e existe apenas neste navegador. Nenhum atendimento real foi marcado.", "This is a fictional confirmation stored only in this browser. No real appointment was created.")}</p><code>{confirmedBookingId}</code><button type="button" className="public-booking-primary" onClick={() => window.location.reload()}>{t("Fazer outro agendamento", "Book another appointment")}</button><button type="button" className="public-booking-secondary" style={{ marginTop: "8px" }} onClick={() => navigateTo("/demo")}>{t("Ir para o painel de demonstração", "Go to demo dashboard")}</button></div> : <>
        <div className="public-booking-heading"><p className="public-booking-eyebrow">{t("SEU PRÓXIMO HORÁRIO", "YOUR NEXT APPOINTMENT")}</p><h1>{publicBranding?.businessName ? t(`Agende com ${publicBranding.businessName}`, `Book with ${publicBranding.businessName}`) : t("Agende seu atendimento", "Book an appointment")}</h1><p>{t("Escolha o serviço, encontre um horário livre e confirme sua reserva.", "Choose a service, find an available time, and confirm your booking.")}</p></div>
        {error && <div className="public-booking-alert" role="alert">{t(error, publicMessageTranslations[error] ?? error)}</div>}
        {notice && !error && <div className="public-booking-notice" role="status">{t(notice, publicMessageTranslations[notice] ?? notice)}</div>}
        {loadingServices ? <p className="public-booking-loading"><LoaderCircle className="public-booking-spin" size={18}/> {t("Carregando serviços…", "Loading services…")}</p> : services.length > 0 && <>
          <div className="public-booking-field"><label htmlFor="public-service">{t("Serviço", "Service")}</label><select id="public-service" value={serviceId} disabled={Boolean(hold) || submitting} onChange={event => setServiceId(event.target.value)}>{services.map(service => <option key={service.id} value={service.id}>{t(service.name, demoServiceTranslations[service.name] ?? service.name)} · {service.durationMinutes} {t("min", "min")} · {formatMoney(service.price, service.currency)}</option>)}</select>{selectedService?.description && <small>{t(selectedService.description, demoServiceTranslations[selectedService.description] ?? selectedService.description)}</small>}</div>
          <div className="public-booking-field"><label htmlFor="public-date">{t("Data", "Date")}</label><input id="public-date" type="date" min={localDateOffset(0)} value={date} disabled={Boolean(hold) || submitting} onChange={event => setDate(event.target.value)}/></div>
          <div className="public-booking-field"><label>{t("Horários disponíveis","Available time slots")}</label>{loadingSlots ? <p className="public-booking-loading"><LoaderCircle className="public-booking-spin" size={18}/> {t("Buscando horários…", "Loading available times…")}</p> : <div className="public-booking-slots">{slots.map(slot => <button key={slot.startsAt} type="button" className={selectedSlot?.startsAt === slot.startsAt ? "selected" : ""} disabled={Boolean(hold) || submitting} onClick={() => setSelectedSlot(slot)}><Clock3 size={15}/>{new Intl.DateTimeFormat(locale, { hour: "2-digit", minute: "2-digit" }).format(new Date(slot.startsAt))}</button>)}</div>}</div>
          {!hold && <form className="public-booking-form" onSubmit={createHold}>
            <h2>{t("Seus dados", "Your details")}</h2><label>{t("Nome completo","Full name")}<input required maxLength={180} autoComplete="name" value={customer.name} onChange={event => setCustomer(old => ({ ...old, name: event.target.value }))}/></label>
            <label>{t("Celular", "Phone")}<input required maxLength={40} autoComplete="tel" inputMode="tel" value={customer.phone} onChange={event => setCustomer(old => ({ ...old, phone: event.target.value }))}/></label>
            <label>{t("E-mail (opcional)","Email (optional)")}<input type="email" maxLength={320} autoComplete="email" value={customer.email} onChange={event => setCustomer(old => ({ ...old, email: event.target.value }))}/></label>
            <button type="submit" className="public-booking-primary" disabled={!selectedSlot || submitting}>{submitting ? t("Reservando…", "Reserving…") : t("Reservar horário", "Reserve time slot")}</button>
            <p className="public-booking-privacy">{t("Seus dados serão usados para registrar e administrar este agendamento.","Your information will be used to record and manage this booking.")}</p>
          </form>}
          {hold && <div className="public-booking-confirm"><div><p className="public-booking-eyebrow">{t("HORÁRIO RESERVADO","TIME SLOT HELD")}</p><h2>{selectedService ? t(selectedService.name, demoServiceTranslations[selectedService.name] ?? selectedService.name) : ""}</h2><p role="timer" aria-label={t(`Tempo restante para confirmar: ${Math.floor(holdSecondsRemaining / 60)} minutos e ${holdSecondsRemaining % 60} segundos`, `Time left to confirm: ${Math.floor(holdSecondsRemaining / 60)} minutes and ${holdSecondsRemaining % 60} seconds`)} aria-live="off">{t("Prazo para confirmar", "Time left to confirm")}: {String(Math.floor(holdSecondsRemaining / 60)).padStart(2, "0")}:{String(holdSecondsRemaining % 60).padStart(2, "0")}</p><p>{t("Expira em", "Expires at")} {formatDateTime(hold.expiresAt)}</p><p>{t("Atendimento", "Appointment")}: {selectedSlot ? formatDateTime(selectedSlot.startsAt) : t("Horário selecionado", "Selected time")}</p></div><button type="button" className="public-booking-primary" onClick={() => void confirmHold()} disabled={submitting || holdSecondsRemaining <= 0}>{submitting ? t("Confirmando…", "Confirming…") : holdSecondsRemaining <= 0 ? t("Reserva expirada", "Reservation expired") : t("Confirmar agendamento", "Confirm booking")}</button><button type="button" className="public-booking-secondary" disabled={submitting} onClick={() => void cancelHold()}>{submitting ? t("Cancelando...", "Cancelling...") : t("Cancelar reserva temporária", "Cancel temporary reservation")}</button></div>}
        </>}
      </>}
      <footer className="public-booking-footer">{apiBase ? t("Agendamento processado pelo KOVIAN. A disponibilidade é validada novamente no servidor antes da confirmação.", "Booking processed by KOVIAN. Availability is revalidated by the server before confirmation.") : t("Demonstração local: horários e confirmações são fictícios, ficam apenas neste navegador e não bloqueiam a agenda de nenhum estabelecimento.", "Local demo: times and confirmations are fictional, stored only in this browser, and do not block any business calendar.")}</footer>
    </section>
  </main>;
}