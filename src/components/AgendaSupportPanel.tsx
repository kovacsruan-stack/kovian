import { CalendarPlus, Clock3, Users, ClipboardCheck, AlertTriangle, ArrowRight } from "lucide-react";
import type { ScheduledSession } from "../lib/api";

type Props = {
  sessions: ScheduledSession[];
  timeZone: string;
  onOpenCalendar: () => void;
  onCreateClass: () => void;
  onOpenAttendance: () => void;
  onOpenMakeups: () => void;
};

export function AgendaSupportPanel({ sessions, timeZone, onOpenCalendar, onCreateClass, onOpenAttendance, onOpenMakeups }: Props) {
  const upcoming = sessions
    .filter(session => session.status === "SCHEDULED" && new Date(session.startsAt).getTime() >= Date.now())
    .sort((a, b) => a.startsAt.localeCompare(b.startsAt))
    .slice(0, 4);

  return (
    <section className="agenda-support-grid" aria-label="Próximas aulas e ações rápidas">
      <article className="agenda-support-card agenda-upcoming-card">
        <header><span className="agenda-support-icon is-clock"><Clock3 size={18} /></span><div><h3>Próximas aulas</h3><p>Turmas agendadas a seguir</p></div><button type="button" onClick={onOpenCalendar}>Ver agenda <ArrowRight size={13} /></button></header>
        {upcoming.length ? <ul>{upcoming.map(session => <li key={session.id}><span className="agenda-upcoming-dot" /><span className="agenda-upcoming-time">{new Date(session.startsAt).toLocaleString("pt-BR", { timeZone, weekday: "short", hour: "2-digit", minute: "2-digit" })}</span><strong>{session.title}</strong><small>{session.enrolledCount}/{session.capacity}</small></li>)}</ul> : <p className="agenda-support-empty">Nenhuma aula futura cadastrada.</p>}
      </article>
      <article className="agenda-support-card agenda-actions-card">
        <header><span className="agenda-support-icon is-actions"><CalendarPlus size={18} /></span><div><h3>Ações rápidas</h3><p>Atalhos da operação</p></div></header>
        <div className="agenda-support-actions">
          <button type="button" onClick={onOpenCalendar}><CalendarPlus size={16} /> Agendar aula</button>
          <button type="button" onClick={onCreateClass}><Users size={16} /> Criar turma</button>
          <button type="button" onClick={onOpenAttendance}><ClipboardCheck size={16} /> Ver presença</button>
          <button type="button" onClick={onOpenMakeups}><AlertTriangle size={16} /> Gerenciar faltas e reposições</button>
        </div>
      </article>
    </section>
  );
}
