import { useMemo, useState } from "react";
import { CheckCircle2, Search, UserCheck } from "lucide-react";
import type { Customer, ScheduledSession } from "../lib/api";

type Props = {
  sessions: ScheduledSession[];
  customers: Customer[];
  timeZone: string;
  busy: boolean;
  onCheckIn: (session: ScheduledSession, customerId: string) => Promise<void>;
};

export function QuickCheckIn({ sessions, customers, timeZone, busy, onCheckIn }: Props) {
  const [query, setQuery] = useState("");
  const [sessionId, setSessionId] = useState("");
  const [customerId, setCustomerId] = useState("");
  const [feedback, setFeedback] = useState("");
  const [error, setError] = useState("");
  const availableSessions = useMemo(
    () => sessions.filter(session => session.status === "SCHEDULED").sort((a, b) => a.startsAt.localeCompare(b.startsAt)),
    [sessions],
  );
  const selectedSession = availableSessions.find(session => session.id === sessionId) ?? null;
  const matchingCustomers = useMemo(() => {
    const normalized = query.trim().toLocaleLowerCase("pt-BR");
    return customers
      .filter(customer => customer.status === "ACTIVE")
      .filter(customer => !normalized || customer.fullName.toLocaleLowerCase("pt-BR").includes(normalized))
      .slice(0, 8);
  }, [customers, query]);

  const submit = async () => {
    if (!selectedSession || !customerId || busy) return;
    setError("");
    setFeedback("");
    try {
      await onCheckIn(selectedSession, customerId);
      const customer = customers.find(item => item.id === customerId);
      setFeedback(`Check-in registrado para ${customer?.fullName ?? "o aluno"}.`);
      setQuery("");
      setCustomerId("");
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Não foi possível registrar o check-in.");
    }
  };

  return (
    <section className="agenda-quick-checkin" aria-labelledby="agenda-quick-checkin-title">
      <header><span className="agenda-quick-checkin-icon"><UserCheck size={19} /></span><div><h3 id="agenda-quick-checkin-title">Check-in rápido</h3><p>Registre a chegada de um aluno em uma turma</p></div></header>
      <label className="agenda-quick-checkin-field"><span>Buscar aluno</span><span className="agenda-quick-checkin-input"><Search size={16} /><input value={query} onChange={event => { setQuery(event.target.value); setCustomerId(""); }} placeholder="Digite o nome do aluno" autoComplete="off" /></span></label>
      {query.trim() && <div className="agenda-quick-checkin-results" role="listbox" aria-label="Alunos encontrados">
        {matchingCustomers.length ? matchingCustomers.map(customer => <button type="button" key={customer.id} role="option" aria-selected={customerId === customer.id} className={customerId === customer.id ? "is-selected" : ""} onClick={() => { setCustomerId(customer.id); setQuery(customer.fullName); }}>{customer.fullName}</button>) : <span>Nenhum aluno ativo encontrado.</span>}
      </div>}
      <label className="agenda-quick-checkin-field"><span>Turma</span><select value={sessionId} onChange={event => setSessionId(event.target.value)}><option value="">Selecione a turma</option>{availableSessions.map(session => <option key={session.id} value={session.id}>{new Date(session.startsAt).toLocaleString("pt-BR", { timeZone, dateStyle: "short", timeStyle: "short" })} · {session.title} ({session.enrolledCount}/{session.capacity})</option>)}</select></label>
      <button type="button" className="primary-button" onClick={() => void submit()} disabled={busy || !customerId || !selectedSession}><CheckCircle2 size={16} /> {busy ? "Registrando..." : "Registrar presença"}</button>
      {feedback && <p className="agenda-quick-checkin-feedback" role="status">{feedback}</p>}
      {error && <p className="auth-error" role="alert">{error}</p>}
      {!availableSessions.length && <p className="live-help-note">Não há turmas agendadas disponíveis para check-in.</p>}
    </section>
  );
}
