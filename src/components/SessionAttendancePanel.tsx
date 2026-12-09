import React, { useMemo, useState } from "react";
import { Check, CheckCheck, ClipboardCheck, Clock3, Users, XCircle } from "lucide-react";
import type {
  Customer,
  EnrollmentRosterEntry,
  ScheduledSession,
  SessionAttendanceStatus,
} from "../lib/api";

type Props = {
  session: ScheduledSession;
  timeZone: string;
  customers: Customer[];
  roster?: EnrollmentRosterEntry[];
  busy: boolean;
  onLoadRoster: () => Promise<void>;
  onEnroll: (customerId: string) => Promise<void>;
  onCancel: (enrollment: EnrollmentRosterEntry) => Promise<void>;
  onAttendance: (enrollment: EnrollmentRosterEntry, status: SessionAttendanceStatus) => Promise<void>;
  onBulkAttendance: (status: SessionAttendanceStatus) => Promise<void>;
  onCloseAttendance: () => Promise<void>;
};

const STATUS_LABELS: Record<EnrollmentRosterEntry["status"], string> = {
  BOOKED: "Pendente",
  WAITLISTED: "Lista de espera",
  CANCELLED: "Cancelada",
  ATTENDED: "Presente",
  NO_SHOW: "Falta",
};

export function SessionAttendancePanel({
  session,
  timeZone,
  customers,
  roster,
  busy,
  onLoadRoster,
  onEnroll,
  onCancel,
  onAttendance,
  onBulkAttendance,
  onCloseAttendance,
}: Props) {
  const [expanded, setExpanded] = useState(false);
  const [loadingRoster, setLoadingRoster] = useState(false);
  const [loadError, setLoadError] = useState("");
  const [selectedCustomerId, setSelectedCustomerId] = useState("");

  const counts = useMemo(() => {
    const entries = roster ?? [];
    return {
      booked: entries.filter(item => item.status === "BOOKED").length,
      attended: entries.filter(item => item.status === "ATTENDED").length,
      noShow: entries.filter(item => item.status === "NO_SHOW").length,
      total: entries.filter(item => ["BOOKED", "ATTENDED", "NO_SHOW"].includes(item.status)).length,
    };
  }, [roster]);

  const openRoster = async () => {
    if (expanded) {
      setExpanded(false);
      return;
    }
    setLoadingRoster(true);
    setLoadError("");
    try {
      await onLoadRoster();
      setExpanded(true);
    } catch (cause) {
      setLoadError(cause instanceof Error ? cause.message : "Não foi possível carregar a chamada.");
    } finally {
      setLoadingRoster(false);
    }
  };

  const handleBulkAttendance = async (status: SessionAttendanceStatus) => {
    if (status === "NO_SHOW" && !window.confirm(
      "Registrar falta para todos os " + pendingCount + " alunos ainda pendentes?"
    )) return;
    await onBulkAttendance(status);
  };

  const handleEnroll = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!selectedCustomerId || busy || session.status !== "SCHEDULED") return;
    await onEnroll(selectedCustomerId);
    setSelectedCustomerId("");
  };

  const isOpen = session.status === "SCHEDULED";
  const pendingCount = counts.booked;

  return (
    <article className="live-record session-attendance-card" data-session-id={session.id}>
      <div className="session-attendance-heading">
        <div>
          <strong>{session.title}</strong>
          <small>{new Date(session.startsAt).toLocaleString("pt-BR", { timeZone, dateStyle: "short", timeStyle: "short" })} · {session.enrolledCount}/{session.capacity} vagas · {session.waitlistCount} em espera</small>
        </div>
        <span className={"session-attendance-session-status is-" + session.status.toLowerCase()}>
          {session.status === "SCHEDULED" ? "Agendada" : session.status === "COMPLETED" ? "Concluída" : "Cancelada"}
        </span>
      </div>

      {roster && (
        <div className="session-attendance-summary" aria-label="Resumo da chamada">
          <span><Users size={14} /> {counts.total} inscritos</span>
          <span className="is-present"><Check size={14} /> {counts.attended} presentes</span>
          <span className="is-absent"><XCircle size={14} /> {counts.noShow} faltas</span>
          <span className="is-pending"><Clock3 size={14} /> {pendingCount} pendentes</span>
        </div>
      )}

      <div className="session-attendance-actions">
        <button type="button" className="secondary-button" onClick={() => void openRoster()} disabled={busy || loadingRoster}>
          <ClipboardCheck size={15} /> {loadingRoster ? "Carregando..." : expanded ? "Ocultar chamada" : "Abrir chamada"}
        </button>
        {expanded && roster && isOpen && pendingCount > 0 && (
          <>
            <button type="button" className="attendance-bulk-present" onClick={() => void handleBulkAttendance("ATTENDED")} disabled={busy}>
              <CheckCheck size={15} /> Todos presentes
            </button>
            <button type="button" className="attendance-bulk-absent" onClick={() => void handleBulkAttendance("NO_SHOW")} disabled={busy}>
              <XCircle size={15} /> Pendentes como falta
            </button>
          </>
        )}
        {expanded && roster && isOpen && (
          <button type="button" className="attendance-close-button" onClick={() => void onCloseAttendance()} disabled={busy}>
            Encerrar chamada
          </button>
        )}
        {session.status === "COMPLETED" && <span className="attendance-closed-note">Chamada encerrada</span>}
      </div>

      {loadError && <p className="auth-error" role="alert">{loadError}</p>}

      {expanded && (
        <div className="session-attendance-roster">
          <form className="session-attendance-enroll" onSubmit={handleEnroll}>
            <label htmlFor={"enroll-" + session.id}>Adicionar aluno à turma</label>
            <select
              id={"enroll-" + session.id}
              value={selectedCustomerId}
              onChange={event => setSelectedCustomerId(event.target.value)}
              disabled={busy || !isOpen}
            >
              <option value="">Selecione um aluno ativo</option>
              {customers.filter(customer => customer.status === "ACTIVE").map(customer => (
                <option key={customer.id} value={customer.id}>{customer.fullName}</option>
              ))}
            </select>
            <button type="submit" className="secondary-button" disabled={busy || !isOpen || !selectedCustomerId}>Adicionar</button>
          </form>

          {!roster ? (
            <p className="live-help-note">Carregando chamada…</p>
          ) : roster.length === 0 ? (
            <p className="live-help-note">Nenhum aluno inscrito nesta turma.</p>
          ) : (
            <ul className="session-attendance-list">
              {roster.map(enrollment => {
                const attendanceEligible = ["BOOKED", "ATTENDED", "NO_SHOW"].includes(enrollment.status);
                return (
                  <li key={enrollment.id} className="session-attendance-student">
                    <div className="session-attendance-student-info">
                      <strong>{enrollment.customerName}</strong>
                      <span className={"session-attendance-status is-" + enrollment.status.toLowerCase()}>
                        {STATUS_LABELS[enrollment.status]}
                      </span>
                    </div>
                    {isOpen && attendanceEligible && (
                      <div className="session-attendance-student-actions">
                        <button
                          type="button"
                          className={enrollment.status === "ATTENDED" ? "is-selected" : ""}
                          onClick={() => void onAttendance(enrollment, "ATTENDED")}
                          disabled={busy || enrollment.status === "ATTENDED"}
                          aria-label={"Marcar " + enrollment.customerName + " como presente"}
                        >
                          <Check size={14} /> Presente
                        </button>
                        <button
                          type="button"
                          className={enrollment.status === "NO_SHOW" ? "is-selected" : ""}
                          onClick={() => void onAttendance(enrollment, "NO_SHOW")}
                          disabled={busy || enrollment.status === "NO_SHOW"}
                          aria-label={"Marcar " + enrollment.customerName + " como falta"}
                        >
                          <XCircle size={14} /> Falta
                        </button>
                      </div>
                    )}
                    {isOpen && ["BOOKED", "WAITLISTED"].includes(enrollment.status) && (
                      <button type="button" className="session-attendance-cancel" onClick={() => void onCancel(enrollment)} disabled={busy}>
                        Cancelar inscrição
                      </button>
                    )}
                  </li>
                );
              })}
            </ul>
          )}
          {isOpen && <p className="live-help-note">Ao encerrar a chamada, todos os alunos ainda pendentes serão registrados como falta. Alunos na lista de espera não serão alterados.</p>}
        </div>
      )}
    </article>
  );
}
