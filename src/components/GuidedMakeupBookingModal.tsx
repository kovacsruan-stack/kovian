import { useState, useEffect, useRef } from "react";
import {
  Calendar,
  Check,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  Clock,
  Download,
  Info,
  Sparkles,
  Wallet,
  X,
  AlertCircle,
} from "lucide-react";
import {
  listCustomerPortalServices,
  requestCustomerPortalBooking,
  type CustomerPortalBooking,
  type CustomerPortalServiceItem,
} from "../lib/api";

type GuidedMakeupBookingModalProps = {
  isOpen: boolean;
  onClose: () => void;
  tenantSlug: string;
  tenantName: string;
  customerToken: string;
  currentCreditBalance: number;
  locale: string;
  t: (pt: string, en: string) => string;
  onSuccess: (booking: CustomerPortalBooking, newBalance: number) => void;
};

type WizardStep = "service" | "slot" | "confirm" | "success";

export function GuidedMakeupBookingModal({
  isOpen,
  onClose,
  tenantSlug,
  tenantName,
  customerToken,
  currentCreditBalance,
  locale,
  t,
  onSuccess,
}: GuidedMakeupBookingModalProps) {
  const [step, setStep] = useState<WizardStep>("service");
  const bookingIdempotency = useRef<{ signature: string; key: string } | null>(null);
  const [loadingServices, setLoadingServices] = useState(false);
  const [services, setServices] = useState<CustomerPortalServiceItem[]>([]);
  const [selectedService, setSelectedService] = useState<CustomerPortalServiceItem | null>(null);

  // Date and slot selection
  const [selectedDateStr, setSelectedDateStr] = useState<string>(() => {
    const tomorrow = new Date();
    tomorrow.setDate(tomorrow.getDate() + 1);
    return tomorrow.toISOString().slice(0, 10);
  });
  const [selectedTimeSlot, setSelectedTimeSlot] = useState<string>("09:00");
  const [bookingNotes, setBookingNotes] = useState<string>("");

  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string>("");
  const [confirmedBooking, setConfirmedBooking] = useState<CustomerPortalBooking | null>(null);

  // Preset time slots for services
  const defaultSlots = [
    "08:00",
    "09:00",
    "10:00",
    "11:00",
    "14:00",
    "15:00",
    "16:00",
    "17:00",
    "18:00",
    "19:00",
  ];

  // Quick day options
  const quickDays = [
    {
      label: t("Amanhã", "Tomorrow"),
      getDateStr: () => {
        const d = new Date();
        d.setDate(d.getDate() + 1);
        return d.toISOString().slice(0, 10);
      },
    },
    {
      label: t("Em 2 dias", "In 2 days"),
      getDateStr: () => {
        const d = new Date();
        d.setDate(d.getDate() + 2);
        return d.toISOString().slice(0, 10);
      },
    },
    {
      label: t("Em 3 dias", "In 3 days"),
      getDateStr: () => {
        const d = new Date();
        d.setDate(d.getDate() + 3);
        return d.toISOString().slice(0, 10);
      },
    },
  ];

  useEffect(() => {
    if (!isOpen) {
      setStep("service");
      setError("");
      setConfirmedBooking(null);
      return;
    }

    if (!customerToken || !tenantSlug) return;

    setLoadingServices(true);
    setError("");
    listCustomerPortalServices(tenantSlug, { customerToken })
      .then((svcs) => {
        setServices(svcs);
        if (svcs.length > 0 && !selectedService) {
          setSelectedService(svcs[0]);
        }
      })
      .catch((err) => {
        setError(
          err instanceof Error
            ? err.message
            : t("Não foi possível carregar os serviços para reposição.", "Could not load services for makeup booking."),
        );
      })
      .finally(() => setLoadingServices(false));
  }, [isOpen, customerToken, tenantSlug, t]);

  if (!isOpen) return null;

  const handleNextToSlots = () => {
    if (!selectedService) {
      setError(t("Selecione um serviço para continuar.", "Select a service to proceed."));
      return;
    }
    setError("");
    setStep("slot");
  };

  const handleNextToConfirm = () => {
    if (!selectedDateStr || !selectedTimeSlot) {
      setError(t("Selecione data e horário.", "Select date and time."));
      return;
    }
    const combined = new Date(`${selectedDateStr}T${selectedTimeSlot}:00`);
    if (isNaN(combined.getTime()) || combined.getTime() <= Date.now()) {
      setError(t("Selecione um horário no futuro.", "Select a time in the future."));
      return;
    }
    setError("");
    setStep("confirm");
  };

  const handleConfirmBooking = async () => {
    if (!selectedService || !selectedDateStr || !selectedTimeSlot) return;
    const combined = new Date(`${selectedDateStr}T${selectedTimeSlot}:00`);

    const fullNotes = `[CRÉDITO DE REPOSIÇÃO] ${bookingNotes}`.trim();
    const requestSignature = JSON.stringify({ serviceId: selectedService.id, startsAt: combined.toISOString(), notes: fullNotes });
    if (!bookingIdempotency.current || bookingIdempotency.current.signature !== requestSignature) {
      const bytes = new Uint8Array(16);
      crypto.getRandomValues(bytes);
      bookingIdempotency.current = {
        signature: requestSignature,
        key: Array.from(bytes, (byte) => byte.toString(16).padStart(2, "0")).join(""),
      };
    }

    setSubmitting(true);
    setError("");
    try {
      const booking = await requestCustomerPortalBooking(
        tenantSlug,
        {
          serviceId: selectedService.id,
          startsAt: combined.toISOString(),
          notes: fullNotes,
          idempotencyKey: bookingIdempotency.current.key,
        },
        { customerToken },
      );

      // Customer portal requests are created as PENDING. Do not debit credits
      // or present the appointment as confirmed until the server atomically
      // reserves the credit and confirms the booking.
      setConfirmedBooking(booking);
      bookingIdempotency.current = null;
      setStep("success");
      onSuccess(booking, currentCreditBalance);
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : t("Erro ao confirmar agendamento com reposição.", "Error confirming make-up booking."),
      );
    } finally {
      setSubmitting(false);
    }
  };

  const handleDownloadIcs = () => {
    if (!confirmedBooking || !selectedService) return;
    const start = new Date(confirmedBooking.startsAt);
    const end = new Date(confirmedBooking.endsAt);

    const pad = (n: number) => String(n).padStart(2, "0");
    const formatIcsDate = (d: Date) =>
      `${d.getUTCFullYear()}${pad(d.getUTCMonth() + 1)}${pad(d.getUTCDate())}T${pad(d.getUTCHours())}${pad(d.getUTCMinutes())}${pad(d.getUTCSeconds())}Z`;

    const icsContent = [
      "BEGIN:VCALENDAR",
      "VERSION:2.0",
      "PRODID:-//KOVIAN//Customer Portal//PT-BR",
      "BEGIN:VEVENT",
      `UID:kovian-makeup-${confirmedBooking.id}@kovian.com`,
      `DTSTAMP:${formatIcsDate(new Date())}`,
      `DTSTART:${formatIcsDate(start)}`,
      `DTEND:${formatIcsDate(end)}`,
      `SUMMARY:${selectedService.name} - ${tenantName}`,
      `DESCRIPTION:Atendimento agendado via Crédito de Reposição KOVIAN. Estabelecimento: ${tenantName}`,
      `STATUS:${confirmedBooking.status === "CONFIRMED" ? "CONFIRMED" : "TENTATIVE"}`,
      "END:VEVENT",
      "END:VCALENDAR",
    ].join("\r\n");

    const blob = new Blob([icsContent], { type: "text/calendar;charset=utf-8" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `kovian-atendimento-${selectedDateStr}.ics`;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
  };

  const formatDateDisplay = (dateStr: string) => {
    try {
      const parts = dateStr.split("-");
      if (parts.length === 3) {
        const d = new Date(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2]));
        return d.toLocaleDateString(locale, { weekday: "short", day: "numeric", month: "short", year: "numeric" });
      }
      return dateStr;
    } catch {
      return dateStr;
    }
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="guided-makeup-title"
      style={{
        position: "fixed",
        inset: 0,
        zIndex: 110,
        background: "rgba(15, 23, 42, 0.65)",
        backdropFilter: "blur(5px)",
        display: "grid",
        placeItems: "center",
        padding: "16px",
        overflowY: "auto",
      }}
    >
      <div
        style={{
          width: "min(100%, 540px)",
          background: "#ffffff",
          borderRadius: "18px",
          padding: "24px",
          boxShadow: "0 25px 60px rgba(0,0,0,0.22)",
          border: "1px solid #e2e8f0",
          margin: "auto",
          position: "relative",
        }}
      >
        {/* Header with Title and Close Button */}
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start", marginBottom: "16px" }}>
          <div>
            <div style={{ display: "inline-flex", alignItems: "center", gap: "6px", color: "#008F78", fontSize: "11px", fontWeight: 800, textTransform: "uppercase", letterSpacing: "0.06em", marginBottom: "4px" }}>
              <Sparkles size={13} />
              <span>{t("FLUXO GUIADO DE REPOSIÇÃO", "GUIDED MAKE-UP FLOW")}</span>
            </div>
            <h2 id="guided-makeup-title" style={{ fontSize: "20px", fontWeight: 850, margin: 0, color: "#0f172a", letterSpacing: "-0.02em" }}>
              {step === "success"
                ? t("Solicitação Enviada", "Request Submitted")
                : t("Agendar com Crédito de Reposição", "Book with Make-up Credit")}
            </h2>
          </div>
          <button
            type="button"
            onClick={onClose}
            style={{
              border: "none",
              background: "#f1f5f9",
              borderRadius: "8px",
              color: "#64748b",
              cursor: "pointer",
              padding: "6px",
              display: "grid",
              placeItems: "center",
            }}
            aria-label={t("Fechar modal", "Close modal")}
          >
            <X size={18} />
          </button>
        </div>

        {/* Wizard Step Progress (Hidden on Success) */}
        {step !== "success" && (
          <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr 1fr", gap: "8px", marginBottom: "20px" }}>
            <div
              style={{
                height: "5px",
                borderRadius: "3px",
                background: step === "service" || step === "slot" || step === "confirm" ? "#008F78" : "#e2e8f0",
                transition: "background 0.2s ease",
              }}
            />
            <div
              style={{
                height: "5px",
                borderRadius: "3px",
                background: step === "slot" || step === "confirm" ? "#008F78" : "#e2e8f0",
                transition: "background 0.2s ease",
              }}
            />
            <div
              style={{
                height: "5px",
                borderRadius: "3px",
                background: step === "confirm" ? "#008F78" : "#e2e8f0",
                transition: "background 0.2s ease",
              }}
            />
          </div>
        )}

        {/* Error notification */}
        {error && (
          <div
            style={{
              padding: "10px 14px",
              borderRadius: "8px",
              background: "#fef2f2",
              border: "1px solid #fecaca",
              color: "#991b1b",
              fontSize: "12.5px",
              marginBottom: "16px",
              display: "flex",
              alignItems: "center",
              gap: "8px",
            }}
          >
            <AlertCircle size={15} style={{ flexShrink: 0 }} />
            <span>{error}</span>
          </div>
        )}

        {/* ============================================================== */}
        {/* STEP 1: SERVICE & BALANCE SELECTION */}
        {/* ============================================================== */}
        {step === "service" && (
          <div style={{ display: "grid", gap: "16px" }}>
            {/* Credit Balance Card */}
            <div
              style={{
                display: "flex",
                alignItems: "center",
                justifyContent: "space-between",
                padding: "12px 16px",
                borderRadius: "12px",
                background: "#E6FBF4",
                border: "1px solid #a7f3d0",
                color: "#006B5B",
              }}
            >
              <div style={{ display: "flex", alignItems: "center", gap: "10px" }}>
                <Wallet size={20} />
                <div>
                  <strong style={{ fontSize: "13px", display: "block" }}>
                    {t("Saldo disponível para esta sessão:", "Balance for this session:")}
                  </strong>
                  <span style={{ fontSize: "11px", opacity: 0.9 }}>
                    {t("O crédito só será debitado após confirmação do estabelecimento.", "The credit is deducted only after the business confirms.")}
                  </span>
                </div>
              </div>
              <div style={{ textAlign: "right" }}>
                <span style={{ fontSize: "22px", fontWeight: 900, letterSpacing: "-0.03em" }}>
                  {currentCreditBalance}
                </span>
                <span style={{ fontSize: "11px", display: "block", fontWeight: 600 }}>
                  {t("crédito(s)", "credit(s)")}
                </span>
              </div>
            </div>

            <div>
              <label style={{ display: "block", fontSize: "12px", fontWeight: 700, color: "#334155", marginBottom: "8px" }}>
                {t("Selecione o serviço para a reposição:", "Select the service for make-up:")}
              </label>

              {loadingServices ? (
                <p style={{ textAlign: "center", color: "#64748b", fontSize: "13px", padding: "20px 0" }}>
                  {t("Carregando opções de atendimento…", "Loading service options…")}
                </p>
              ) : services.length === 0 ? (
                <div style={{ padding: "16px", textAlign: "center", color: "#64748b", background: "#f8fafc", borderRadius: "10px", fontSize: "13px" }}>
                  {t("Nenhum serviço disponível no momento.", "No service available at this time.")}
                </div>
              ) : (
                <div style={{ display: "grid", gap: "8px", maxHeight: "240px", overflowY: "auto" }}>
                  {services.map((svc) => {
                    const isSelected = selectedService?.id === svc.id;
                    return (
                      <button
                        key={svc.id}
                        type="button"
                        onClick={() => setSelectedService(svc)}
                        style={{
                          display: "flex",
                          alignItems: "center",
                          justifyContent: "space-between",
                          padding: "12px 14px",
                          borderRadius: "10px",
                          border: isSelected ? "2px solid #008F78" : "1px solid #e2e8f0",
                          background: isSelected ? "#f0fdf9" : "#ffffff",
                          cursor: "pointer",
                          textAlign: "left",
                          transition: "all 0.15s ease",
                        }}
                      >
                        <div>
                          <strong style={{ fontSize: "13.5px", color: isSelected ? "#006B5B" : "#1e293b", display: "block" }}>
                            {svc.name}
                          </strong>
                          <span style={{ fontSize: "11.5px", color: "#64748b" }}>
                            {svc.durationMinutes} min · {t("Coberto por crédito", "Covered by credit")}
                          </span>
                        </div>
                        <div style={{ display: "flex", alignItems: "center", gap: "8px" }}>
                          <span
                            style={{
                              fontSize: "11px",
                              fontWeight: 700,
                              color: "#008F78",
                              background: "#E6FBF4",
                              padding: "3px 8px",
                              borderRadius: "6px",
                            }}
                          >
                            -1 CRÉDITO
                          </span>
                          {isSelected && <Check size={16} style={{ color: "#008F78" }} />}
                        </div>
                      </button>
                    );
                  })}
                </div>
              )}
            </div>

            {/* Projection indicator */}
            {selectedService && (
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", padding: "10px 14px", background: "#f8fafc", borderRadius: "10px", fontSize: "12px", color: "#475569" }}>
                <span>{t("Saldo atual (não debitado):", "Current balance (not deducted):")}</span>
                <strong style={{ color: "#004C4A", fontSize: "13px" }}>
                  {currentCreditBalance} {t("crédito(s)", "credit(s)")}
                </strong>
              </div>
            )}

            {/* Actions */}
            <div style={{ display: "flex", justifyContent: "flex-end", gap: "10px", marginTop: "8px" }}>
              <button
                type="button"
                onClick={onClose}
                style={{
                  padding: "10px 16px",
                  borderRadius: "8px",
                  border: "1px solid #cbd5e1",
                  background: "#fff",
                  color: "#475569",
                  fontSize: "13px",
                  fontWeight: 600,
                  cursor: "pointer",
                }}
              >
                {t("Cancelar", "Cancel")}
              </button>
              <button
                type="button"
                disabled={!selectedService || currentCreditBalance <= 0}
                onClick={handleNextToSlots}
                style={{
                  padding: "10px 20px",
                  borderRadius: "8px",
                  border: "none",
                  background: "#008F78",
                  color: "#fff",
                  fontSize: "13px",
                  fontWeight: 750,
                  cursor: currentCreditBalance > 0 && selectedService ? "pointer" : "not-allowed",
                  opacity: currentCreditBalance > 0 && selectedService ? 1 : 0.6,
                  display: "inline-flex",
                  alignItems: "center",
                  gap: "6px",
                }}
              >
                <span>{t("Avançar para Horário", "Next: Choose Time")}</span>
                <ChevronRight size={15} />
              </button>
            </div>
          </div>
        )}

        {/* ============================================================== */}
        {/* STEP 2: DATE & TIME SELECTION */}
        {/* ============================================================== */}
        {step === "slot" && (
          <div style={{ display: "grid", gap: "16px" }}>
            <div>
              <label style={{ display: "block", fontSize: "12px", fontWeight: 700, color: "#334155", marginBottom: "8px" }}>
                {t("Escolha a data da reposição:", "Choose make-up date:")}
              </label>

              {/* Quick day presets */}
              <div style={{ display: "flex", gap: "8px", marginBottom: "10px", flexWrap: "wrap" }}>
                {quickDays.map((qd) => {
                  const targetDate = qd.getDateStr();
                  const isSelected = selectedDateStr === targetDate;
                  return (
                    <button
                      key={qd.label}
                      type="button"
                      onClick={() => setSelectedDateStr(targetDate)}
                      style={{
                        padding: "6px 12px",
                        borderRadius: "8px",
                        border: isSelected ? "1px solid #008F78" : "1px solid #e2e8f0",
                        background: isSelected ? "#E6FBF4" : "#ffffff",
                        color: isSelected ? "#006B5B" : "#475569",
                        fontSize: "12px",
                        fontWeight: 600,
                        cursor: "pointer",
                      }}
                    >
                      {qd.label}
                    </button>
                  );
                })}
              </div>

              <input
                type="date"
                value={selectedDateStr}
                min={new Date().toISOString().slice(0, 10)}
                onChange={(e) => setSelectedDateStr(e.target.value)}
                style={{
                  width: "100%",
                  padding: "9px 12px",
                  borderRadius: "8px",
                  border: "1px solid #cbd5e1",
                  fontSize: "13px",
                  background: "#fff",
                }}
              />
              <small style={{ color: "#64748b", fontSize: "11px", display: "block", marginTop: "4px" }}>
                {formatDateDisplay(selectedDateStr)}
              </small>
            </div>

            <div>
              <label style={{ display: "block", fontSize: "12px", fontWeight: 700, color: "#334155", marginBottom: "8px" }}>
                {t("Escolha o horário desejado:", "Choose appointment slot:")}
              </label>
              <div style={{ display: "grid", gridTemplateColumns: "repeat(5, 1fr)", gap: "6px" }}>
                {defaultSlots.map((slot) => {
                  const isSelected = selectedTimeSlot === slot;
                  return (
                    <button
                      key={slot}
                      type="button"
                      onClick={() => setSelectedTimeSlot(slot)}
                      style={{
                        padding: "9px 0",
                        borderRadius: "8px",
                        border: isSelected ? "2px solid #008F78" : "1px solid #e2e8f0",
                        background: isSelected ? "#008F78" : "#ffffff",
                        color: isSelected ? "#ffffff" : "#334155",
                        fontSize: "12px",
                        fontWeight: isSelected ? 800 : 600,
                        cursor: "pointer",
                        textAlign: "center",
                      }}
                    >
                      {slot}
                    </button>
                  );
                })}
              </div>
            </div>

            <div>
              <label style={{ display: "block", fontSize: "12px", fontWeight: 700, color: "#334155", marginBottom: "4px" }}>
                {t("Observação para a equipe (opcional):", "Notes for the team (optional):")}
              </label>
              <textarea
                rows={2}
                maxLength={300}
                value={bookingNotes}
                onChange={(e) => setBookingNotes(e.target.value)}
                placeholder={t("Ex.: Preferência de instrutor ou observação de treino/atendimento", "E.g. Trainer preference or workout focus")}
                style={{
                  width: "100%",
                  padding: "8px 12px",
                  borderRadius: "8px",
                  border: "1px solid #cbd5e1",
                  fontSize: "12.5px",
                  resize: "none",
                }}
              />
            </div>

            {/* Actions */}
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginTop: "8px" }}>
              <button
                type="button"
                onClick={() => setStep("service")}
                style={{
                  padding: "10px 14px",
                  borderRadius: "8px",
                  border: "1px solid #cbd5e1",
                  background: "#fff",
                  color: "#475569",
                  fontSize: "13px",
                  fontWeight: 600,
                  cursor: "pointer",
                  display: "inline-flex",
                  alignItems: "center",
                  gap: "4px",
                }}
              >
                <ChevronLeft size={15} />
                <span>{t("Voltar", "Back")}</span>
              </button>
              <button
                type="button"
                onClick={handleNextToConfirm}
                style={{
                  padding: "10px 20px",
                  borderRadius: "8px",
                  border: "none",
                  background: "#008F78",
                  color: "#fff",
                  fontSize: "13px",
                  fontWeight: 750,
                  cursor: "pointer",
                  display: "inline-flex",
                  alignItems: "center",
                  gap: "6px",
                }}
              >
                <span>{t("Revisar Agendamento", "Review Appointment")}</span>
                <ChevronRight size={15} />
              </button>
            </div>
          </div>
        )}

        {/* ============================================================== */}
        {/* STEP 3: ATOMIC CONFIRMATION */}
        {/* ============================================================== */}
        {step === "confirm" && selectedService && (
          <div style={{ display: "grid", gap: "16px" }}>
            {/* Voucher-style Summary Card */}
            <div
              style={{
                border: "1px dashed #008F78",
                borderRadius: "14px",
                padding: "18px",
                background: "#fbfdfc",
                display: "grid",
                gap: "12px",
              }}
            >
              <div style={{ display: "flex", justifyContent: "space-between", borderBottom: "1px solid #eef2f6", paddingBottom: "10px" }}>
                <span style={{ fontSize: "12px", color: "#64748b" }}>{t("Estabelecimento", "Business")}</span>
                <strong style={{ fontSize: "13px", color: "#0f172a" }}>{tenantName}</strong>
              </div>

              <div style={{ display: "flex", justifyContent: "space-between", borderBottom: "1px solid #eef2f6", paddingBottom: "10px" }}>
                <span style={{ fontSize: "12px", color: "#64748b" }}>{t("Serviço Selecionado", "Service")}</span>
                <strong style={{ fontSize: "13px", color: "#006B5B" }}>
                  {selectedService.name} ({selectedService.durationMinutes} min)
                </strong>
              </div>

              <div style={{ display: "flex", justifyContent: "space-between", borderBottom: "1px solid #eef2f6", paddingBottom: "10px" }}>
                <span style={{ fontSize: "12px", color: "#64748b" }}>{t("Data e Horário", "Date & Time")}</span>
                <strong style={{ fontSize: "13px", color: "#0f172a" }}>
                  {formatDateDisplay(selectedDateStr)} às {selectedTimeSlot}
                </strong>
              </div>

              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                <span style={{ fontSize: "12px", color: "#64748b" }}>{t("Forma de Quitação", "Payment Method")}</span>
                <span
                  style={{
                    background: "#E6FBF4",
                    color: "#008F78",
                    padding: "3px 8px",
                    borderRadius: "6px",
                    fontSize: "11.5px",
                    fontWeight: 750,
                  }}
                >
                  1x Crédito de Reposição (R$ 0,00)
                </span>
              </div>
            </div>

            {/* Policy Clarification */}
            <div
              style={{
                display: "flex",
                gap: "10px",
                padding: "12px 14px",
                background: "#f8fafc",
                borderRadius: "10px",
                border: "1px solid #e2e8f0",
                fontSize: "11.5px",
                color: "#475569",
                lineHeight: 1.5,
              }}
            >
              <Info size={16} style={{ color: "#008F78", flexShrink: 0, marginTop: "2px" }} />
              <div>
                <strong>{t("Política de Reposição:", "Make-up Policy:")}</strong>{" "}
                {t(
                  "O crédito só será debitado após a confirmação do estabelecimento. A política de cancelamento e reposição será aplicada pelo servidor.",
                  "The credit will only be deducted after the business confirms. Cancellation and make-up rules are enforced by the server.",
                )}
              </div>
            </div>

            {/* Actions */}
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginTop: "8px" }}>
              <button
                type="button"
                onClick={() => setStep("slot")}
                disabled={submitting}
                style={{
                  padding: "10px 14px",
                  borderRadius: "8px",
                  border: "1px solid #cbd5e1",
                  background: "#fff",
                  color: "#475569",
                  fontSize: "13px",
                  fontWeight: 600,
                  cursor: "pointer",
                  display: "inline-flex",
                  alignItems: "center",
                  gap: "4px",
                }}
              >
                <ChevronLeft size={15} />
                <span>{t("Voltar", "Back")}</span>
              </button>
              <button
                type="button"
                disabled={submitting}
                onClick={() => void handleConfirmBooking()}
                style={{
                  padding: "11px 22px",
                  borderRadius: "8px",
                  border: "none",
                  background: "#008F78",
                  color: "#fff",
                  fontSize: "13px",
                  fontWeight: 800,
                  cursor: submitting ? "not-allowed" : "pointer",
                  display: "inline-flex",
                  alignItems: "center",
                  gap: "6px",
                  boxShadow: "0 4px 14px rgba(0, 143, 120, 0.25)",
                }}
              >
                {submitting ? (
                  <span>{t("Confirmando...", "Confirming...")}</span>
                ) : (
                  <>
                    <CheckCircle2 size={16} />
                    <span>{t("Confirmar Agendamento", "Confirm Appointment")}</span>
                  </>
                )}
              </button>
            </div>
          </div>
        )}

        {/* ============================================================== */}
        {/* STEP 4: SUCCESS CONFIRMATION VOUCHER */}
        {/* ============================================================== */}
        {step === "success" && (
          <div style={{ textAlign: "center", padding: "12px 0 6px", display: "grid", gap: "16px" }}>
            <div
              style={{
                width: "56px",
                height: "56px",
                borderRadius: "50%",
                background: "#E6FBF4",
                color: "#008F78",
                display: "grid",
                placeItems: "center",
                margin: "0 auto",
              }}
            >
              <CheckCircle2 size={32} />
            </div>

            <div>
              <h3 style={{ fontSize: "18px", fontWeight: 800, color: "#004C4A", margin: "0 0 6px" }}>
                {confirmedBooking?.status === "CONFIRMED"
                  ? t("Reposição Confirmada!", "Make-up Booking Confirmed!")
                  : t("Solicitação de reposição enviada", "Make-up request submitted")}
              </h3>
              <p style={{ fontSize: "13px", color: "#64748b", margin: 0, lineHeight: 1.5 }}>
                {t(
                  "Sua solicitação foi recebida e aguarda confirmação do estabelecimento. Seu crédito ainda não foi debitado.",
                  "Your request was received and is awaiting business confirmation. Your credit has not been deducted.",
                )}
              </p>
            </div>

            <div
              style={{
                background: "#f8fafc",
                border: "1px solid #e2e8f0",
                borderRadius: "12px",
                padding: "14px",
                textAlign: "left",
                fontSize: "12px",
                display: "grid",
                gap: "6px",
              }}
            >
              <div>
                <span style={{ color: "#64748b" }}>{t("Serviço:", "Service:")}</span>{" "}
                <strong>{selectedService?.name}</strong>
              </div>
              <div>
                <span style={{ color: "#64748b" }}>{t("Horário:", "Time:")}</span>{" "}
                <strong>
                  {formatDateDisplay(selectedDateStr)} às {selectedTimeSlot}
                </strong>
              </div>
              <div>
                <span style={{ color: "#64748b" }}>{t("Saldo atual:", "Current balance:")}</span>{" "}
                <strong style={{ color: "#008F78" }}>
                  {currentCreditBalance} {t("crédito(s)", "credit(s)")}
                </strong>
              </div>
            </div>

            <div style={{ display: "grid", gap: "10px", marginTop: "6px" }}>
              {confirmedBooking?.status === "CONFIRMED" && <button
                type="button"
                onClick={handleDownloadIcs}
                style={{
                  display: "inline-flex",
                  alignItems: "center",
                  justifyContent: "center",
                  gap: "6px",
                  padding: "10px 16px",
                  borderRadius: "8px",
                  border: "1px solid #cbd5e1",
                  background: "#ffffff",
                  color: "#1e293b",
                  fontSize: "12.5px",
                  fontWeight: 600,
                  cursor: "pointer",
                }}
              >
                <Download size={14} />
                <span>{t("Adicionar à minha Agenda (.ics)", "Add to Calendar (.ics)")}</span>
              </button>}

              <button
                type="button"
                onClick={onClose}
                style={{
                  padding: "10px 20px",
                  borderRadius: "8px",
                  border: "none",
                  background: "#008F78",
                  color: "#ffffff",
                  fontSize: "13px",
                  fontWeight: 750,
                  cursor: "pointer",
                }}
              >
                {t("Concluir e Voltar ao Início", "Done & Back to Home")}
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
