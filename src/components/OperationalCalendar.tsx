import React, { useMemo, useState } from "react";
import {
  CalendarDays,
  CheckCircle2,
  Clock3,
  AlertTriangle,
  ChevronLeft,
  ChevronRight,
  Plus,
  Users,
  Dumbbell,
  UserCheck,
} from "lucide-react";
import type { Booking, ScheduledSession } from "../lib/api";

import { getCalendarDateInTimeZone, getOperationalTimelineHours, shiftOperationalCalendarDate, type OperationalCalendarView } from "../lib/operational-calendar";
export type { OperationalCalendarView } from "../lib/operational-calendar";
type BookingStatusFilter = "ALL" | Booking["status"];

export interface OperationalCalendarProps {
  bookings: Booking[];
  sessions?: ScheduledSession[];
  selectedDate: string;
  view: OperationalCalendarView;
  timeZone: string;
  loading?: boolean;
  hasMore?: boolean;
  loadingMore?: boolean;
  onLoadMore?: () => void;
  onSelectedDateChange: (date: string) => void;
  onViewChange: (view: OperationalCalendarView) => void;
  onSelectBooking: (booking: Booking) => void;
  onCreateBooking: (date?: string, time?: string) => void;
}

function parseDateKey(value: string): Date {
  const [year, month, day] = value.split("-").map(Number);
  return new Date(Date.UTC(year, month - 1, day));
}

function toDateKey(value: Date): string {
  return [
    value.getUTCFullYear(),
    String(value.getUTCMonth() + 1).padStart(2, "0"),
    String(value.getUTCDate()).padStart(2, "0"),
  ].join("-");
}

function addDays(value: string, days: number): string {
  const date = parseDateKey(value);
  date.setUTCDate(date.getUTCDate() + days);
  return toDateKey(date);
}

function startOfWeek(value: string): string {
  const date = parseDateKey(value);
  const mondayOffset = (date.getUTCDay() + 6) % 7;
  date.setUTCDate(date.getUTCDate() - mondayOffset);
  return toDateKey(date);
}

function datePartsInZone(value: string, timeZone: string): string {
  try {
    const parts = new Intl.DateTimeFormat("en-CA", {
      timeZone,
      year: "numeric",
      month: "2-digit",
      day: "2-digit",
    }).formatToParts(new Date(value));
    const part = (type: string) => parts.find((item) => item.type === type)?.value ?? "";
    return `${part("year")}-${part("month")}-${part("day")}`;
  } catch {
    return value.slice(0, 10);
  }
}

function timeInZone(value: string, timeZone: string): string {
  try {
    return new Intl.DateTimeFormat("pt-BR", {
      timeZone,
      hour: "2-digit",
      minute: "2-digit",
      hourCycle: "h23",
    }).format(new Date(value));
  } catch {
    const date = new Date(value);
    if (!Number.isFinite(date.getTime())) return "—";
    return new Intl.DateTimeFormat("pt-BR", {
      timeZone: "UTC",
      hour: "2-digit",
      minute: "2-digit",
      hourCycle: "h23",
    }).format(date);
  }
}

function bookingStatusLabel(status: Booking["status"]): string {
  const labels: Record<Booking["status"], string> = {
    PENDING: "Pendente",
    CONFIRMED: "Confirmado",
    COMPLETED: "Concluído",
    CANCELLED: "Cancelado",
    NO_SHOW: "Falta",
  };
  return labels[status];
}

function formatRangeLabel(date: string, view: OperationalCalendarView): string {
  const selected = parseDateKey(date);
  if (view === "day") {
    return new Intl.DateTimeFormat("pt-BR", {
      weekday: "long",
      day: "2-digit",
      month: "long",
      year: "numeric",
      timeZone: "UTC",
    }).format(selected);
  }
  if (view === "week") {
    const first = startOfWeek(date);
    const last = addDays(first, 6);
    const startLabel = parseDateKey(first);
    const endLabel = parseDateKey(last);
    const start = new Intl.DateTimeFormat("pt-BR", { day: "2-digit", month: "short", timeZone: "UTC" }).format(startLabel);
    const end = new Intl.DateTimeFormat("pt-BR", { day: "2-digit", month: "short", year: "numeric", timeZone: "UTC" }).format(endLabel);
    return `${start} — ${end}`;
  }
  return new Intl.DateTimeFormat("pt-BR", { month: "long", year: "numeric", timeZone: "UTC" }).format(selected);
}

const WEEKDAYS = ["Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom"];

export const OperationalCalendar: React.FC<OperationalCalendarProps> = ({
  bookings,
  sessions = [],
  selectedDate,
  view,
  timeZone,
  loading = false,
  hasMore = false,
  loadingMore = false,
  onLoadMore,
  onSelectedDateChange,
  onViewChange,
  onSelectBooking,
  onCreateBooking,
}) => {
  const [statusFilter, setStatusFilter] = useState<BookingStatusFilter>("ALL");

  const visibleBookings = useMemo(
    () => bookings.filter((booking) => statusFilter === "ALL" || booking.status === statusFilter),
    [bookings, statusFilter],
  );

  const dayKeys = useMemo(() => {
    if (view === "day") return [selectedDate];
    if (view === "week") return Array.from({ length: 7 }, (_, index) => addDays(startOfWeek(selectedDate), index));
    const firstOfMonth = selectedDate.slice(0, 7) + "-01";
    const firstWeekDay = (parseDateKey(firstOfMonth).getUTCDay() + 6) % 7;
    const gridStart = addDays(firstOfMonth, -firstWeekDay);
    return Array.from({ length: 42 }, (_, index) => addDays(gridStart, index));
  }, [selectedDate, view]);

  const timelineHours = useMemo(
    () => getOperationalTimelineHours([...visibleBookings, ...sessions], dayKeys, timeZone),
    [visibleBookings, sessions, dayKeys, timeZone],
  );

  const bookingsByDay = useMemo(() => {
    const grouped = new Map<string, Booking[]>();
    for (const booking of visibleBookings) {
      const key = datePartsInZone(booking.startsAt, timeZone);
      const current = grouped.get(key) ?? [];
      current.push(booking);
      grouped.set(key, current);
    }
    for (const items of grouped.values()) {
      items.sort((a, b) => a.startsAt.localeCompare(b.startsAt));
    }
    return grouped;
  }, [visibleBookings, timeZone]);

  const selectedDayBookings = bookingsByDay.get(selectedDate) ?? [];
  const selectedDaySessions = useMemo(
    () => sessions.filter((session) => datePartsInZone(session.startsAt, timeZone) === selectedDate && session.status !== "CANCELLED"),
    [sessions, selectedDate, timeZone],
  );
  const selectedDayCapacity = selectedDaySessions.reduce((total, session) => total + session.capacity, 0);
  const selectedDayEnrolled = selectedDaySessions.reduce((total, session) => total + session.enrolledCount, 0);

  const shiftDate = (direction: -1 | 1) => {
    onSelectedDateChange(shiftOperationalCalendarDate(selectedDate, view, direction));
  };

  const selectToday = () => {
    onSelectedDateChange(getCalendarDateInTimeZone(new Date(), timeZone));
  };

  const renderEvent = (booking: Booking, compact = false) => (
    <button
      type="button"
      key={booking.id}
      className={`operational-calendar-event status-${booking.status.toLowerCase()}${compact ? " is-compact" : ""}`}
      onClick={() => onSelectBooking(booking)}
      title={`${timeInZone(booking.startsAt, timeZone)} · ${booking.customerName} · ${booking.serviceName} · ${bookingStatusLabel(booking.status)}`}
    >
      <span className="operational-calendar-event-time">{timeInZone(booking.startsAt, timeZone)}</span>
      <strong>{booking.customerName}</strong>
      {!compact && <small>{booking.serviceName}</small>}
    </button>
  );

  const totalConfirmed = visibleBookings.filter((booking) => booking.status === "CONFIRMED").length;
  const totalPending = visibleBookings.filter((booking) => booking.status === "PENDING").length;
  const totalNoShows = visibleBookings.filter((booking) => booking.status === "NO_SHOW").length;
  const totalCompleted = visibleBookings.filter((booking) => booking.status === "COMPLETED").length;
  const selectedDayConfirmed = selectedDayBookings.filter((booking) => booking.status === "CONFIRMED").length;
  const selectedDayNoShows = selectedDayBookings.filter((booking) => booking.status === "NO_SHOW").length;

  return (
    <section className="operational-calendar" aria-label="Agenda de atendimentos">
      <div className="operational-calendar-header">
        <div>
          <p className="operational-calendar-eyebrow">STUDIO RK <span aria-hidden="true">/</span> GESTÃO DE HORÁRIOS</p>
          <h2>Agenda &amp; Presença</h2>
          <p className="operational-calendar-subtitle">
            {loading ? "Atualizando os atendimentos…" : `${visibleBookings.length} atendimento(s) no período`}
            {hasMore ? " · Exibindo os primeiros 200 registros" : ""}
          </p>
        </div>
        <button type="button" className="primary-button operational-calendar-create" onClick={() => onCreateBooking(selectedDate)}>
          <Plus size={16} /> Novo agendamento
        </button>
      </div>

      <div className="agenda-overview-cards" aria-label="Indicadores operacionais do dia selecionado">
        <article className="agenda-overview-card is-purple"><span className="agenda-overview-icon"><Dumbbell size={22} /></span><div><small>Turmas no dia</small><strong>{selectedDaySessions.length}</strong><span>{selectedDayEnrolled} inscritos nas turmas</span></div></article>
        <article className="agenda-overview-card is-green"><span className="agenda-overview-icon"><UserCheck size={22} /></span><div><small>Vagas ocupadas</small><strong>{selectedDayEnrolled}</strong><span>Capacidade: {selectedDayCapacity}</span></div></article>
        <article className="agenda-overview-card is-blue"><span className="agenda-overview-icon"><CalendarDays size={21} /></span><div><small>Atendimentos</small><strong>{selectedDayBookings.length}</strong><span>{selectedDayConfirmed} confirmados no dia selecionado</span></div></article>
        <article className="agenda-overview-card is-orange"><span className="agenda-overview-icon"><AlertTriangle size={21} /></span><div><small>Faltas registradas</small><strong>{selectedDayNoShows}</strong><span>Faltas no dia selecionado</span></div></article>
      </div>
      <div className="operational-calendar-toolbar">
        <div className="operational-calendar-date-actions">
          <button type="button" className="secondary-button" onClick={selectToday}>Hoje</button>
          <button type="button" className="calendar-icon-button" onClick={() => shiftDate(-1)} aria-label="Período anterior"><ChevronLeft size={18} /></button>
          <button type="button" className="calendar-icon-button" onClick={() => shiftDate(1)} aria-label="Próximo período"><ChevronRight size={18} /></button>
        </div>
        <div className="operational-calendar-view-switch" role="group" aria-label="Visualização da agenda">
          {(["day", "week", "month"] as const).map((mode) => (
            <button
              type="button"
              key={mode}
              className={view === mode ? "is-active" : ""}
              aria-pressed={view === mode}
              onClick={() => onViewChange(mode)}
            >
              {mode === "day" ? "Dia" : mode === "week" ? "Semana" : "Mês"}
            </button>
          ))}
        </div>
        <label className="operational-calendar-filter">
          <span>Status</span>
          <select value={statusFilter} onChange={(event) => setStatusFilter(event.target.value as BookingStatusFilter)}>
            <option value="ALL">Todos</option>
            <option value="PENDING">Pendentes</option>
            <option value="CONFIRMED">Confirmados</option>
            <option value="COMPLETED">Concluídos</option>
            <option value="CANCELLED">Cancelados</option>
            <option value="NO_SHOW">Faltas</option>
          </select>
        </label>
      </div>

      <div className="operational-calendar-summary">
        <div><CalendarDays size={16} /><strong>{visibleBookings.length}</strong><span>Agendados</span></div>
        <div><span className="calendar-status-dot is-confirmed" /><strong>{totalConfirmed}</strong><span>Confirmados</span></div>
        <div><span className="calendar-status-dot is-pending" /><strong>{totalPending}</strong><span>Pendentes</span></div>
        <div><Users size={16} /><span>{new Set(visibleBookings.map((booking) => booking.customerId)).size} alunos</span></div>
      </div>

      {loading ? (
        <div className="operational-calendar-loading" role="status">Carregando agenda do período…</div>
      ) : view === "month" ? (
        <div className="operational-month-layout">
        <div className="operational-month-grid">
          {WEEKDAYS.map((weekday) => <div key={weekday} className="operational-month-weekday">{weekday}</div>)}
          {dayKeys.map((day) => {
            const isCurrentMonth = day.slice(0, 7) === selectedDate.slice(0, 7);
            const dayBookings = bookingsByDay.get(day) ?? [];
            const daySessions = sessions.filter((session) => datePartsInZone(session.startsAt, timeZone) === day && session.status !== "CANCELLED");
            return (
              <div
                key={day}
                className={`operational-month-day${isCurrentMonth ? "" : " is-outside"}${day === selectedDate ? " is-selected" : ""}`}
                role="gridcell"
                aria-label={`${day}, ${dayBookings.length} atendimento(s), ${daySessions.length} turma(s)`}
              >
                <button type="button" className="operational-month-day-number-button" aria-label={"Selecionar dia " + day} aria-pressed={day === selectedDate} onClick={() => onSelectedDateChange(day)}>
                  {Number(day.slice(-2))}
                </button>
                <span className="operational-month-events">
                  {daySessions.slice(0, 2).map((session) => (
                    <span key={session.id} className="operational-month-session" title={`${timeInZone(session.startsAt, timeZone)} · ${session.title} · ${session.enrolledCount}/${session.capacity}`}>
                      <Dumbbell size={10} aria-hidden="true" /> {timeInZone(session.startsAt, timeZone)} {session.title}
                    </span>
                  ))}
                  {dayBookings.slice(0, Math.max(0, 3 - Math.min(daySessions.length, 2))).map((booking) => (
                    <button
                      type="button"
                      key={booking.id}
                      className={`operational-month-event status-${booking.status.toLowerCase()}`}
                      onClick={() => onSelectBooking(booking)}
                      title={`${timeInZone(booking.startsAt, timeZone)} · ${booking.customerName}`}
                    >
                      {timeInZone(booking.startsAt, timeZone)} {booking.customerName}
                    </button>
                  ))}
                  {dayBookings.length > 3 && <span className="operational-month-more">+{dayBookings.length - 3} mais</span>}
                </span>
              </div>
            );
          })}

          </div>
          <aside className="operational-selected-day-panel" aria-label="Atendimentos do dia selecionado">
            <header className="operational-selected-day-header">
              <div>
                <span className="operational-selected-day-eyebrow">PROGRAMA\u00c7\u00c3O DO DIA</span>
                <h3>{new Intl.DateTimeFormat("pt-BR", { weekday: "long", day: "2-digit", month: "long", timeZone: "UTC" }).format(parseDateKey(selectedDate))}</h3>
              </div>
              <strong>{selectedDayBookings.length}</strong>
            </header>
            <div className="operational-selected-day-metrics" aria-label="Resumo do dia selecionado">
              <span><i className="is-confirmed" />{selectedDayBookings.filter((booking) => booking.status === "CONFIRMED").length} confirmados</span>
              <span><i className="is-pending" />{selectedDayBookings.filter((booking) => booking.status === "PENDING").length} pendentes</span>
              <span><i className="is-no-show" />{selectedDayBookings.filter((booking) => booking.status === "NO_SHOW").length} faltas</span>
            </div>
            {selectedDaySessions.length > 0 && (
              <div className="operational-selected-day-sessions" aria-label="Turmas do dia">
                {selectedDaySessions.map((session) => (
                  <article className="operational-selected-day-session" key={session.id}>
                    <span className="operational-selected-day-session-time">{timeInZone(session.startsAt, timeZone)}–{timeInZone(session.endsAt, timeZone)}</span>
                    <span className="operational-selected-day-session-main"><strong>{session.title}</strong><small>{session.enrolledCount}/{session.capacity} inscritos · {session.waitlistCount} na espera</small></span>
                    <span className={"operational-selected-day-session-status status-" + session.status.toLowerCase()}>{session.status === "COMPLETED" ? "Concluída" : "Agendada"}</span>
                  </article>
                ))}
              </div>
            )}
            {selectedDayBookings.length > 0 ? (
              <div className="operational-selected-day-list">
                {selectedDayBookings.map((booking) => (
                  <button type="button" key={booking.id} className={"operational-selected-day-item status-" + booking.status.toLowerCase()} onClick={() => onSelectBooking(booking)}>
                    <span className="operational-selected-day-time">{timeInZone(booking.startsAt, timeZone)}</span>
                    <span className="operational-selected-day-main"><strong>{booking.customerName}</strong><small>{booking.serviceName}</small></span>
                    <span className="operational-selected-day-status">{bookingStatusLabel(booking.status)}</span>
                  </button>
                ))}
              </div>
            ) : selectedDaySessions.length === 0 ? (
              <div className="operational-selected-day-empty"><CalendarDays size={22} /><strong>Dia livre por enquanto</strong><span>N\u00e3o h\u00e1 atendimentos ou turmas cadastrados nesta data.</span></div>
            ) : null}
            <button type="button" className="secondary-button operational-selected-day-create" onClick={() => onCreateBooking(selectedDate)}><Plus size={15} /> Agendar neste dia</button>
          </aside>
        </div>
      ) : (
        <div className={`operational-timeline-grid ${view === "day" ? "is-day" : "is-week"}`}>
          <div className="operational-timeline-corner">Horário</div>
          {dayKeys.map((day) => (
            <button type="button" key={day} className={`operational-timeline-day-heading${day === selectedDate ? " is-selected" : ""}`} onClick={() => { onSelectedDateChange(day); onViewChange("day"); }}>
              <strong>{WEEKDAYS[(parseDateKey(day).getUTCDay() + 6) % 7]}</strong>
              <span>{day.slice(-2)}</span>
            </button>
          ))}
          {timelineHours.map((hour) => (
            <React.Fragment key={hour}>
              <div className="operational-timeline-hour">{String(hour).padStart(2, "0")}:00</div>
              {dayKeys.map((day) => {
                const dayBookings = bookingsByDay.get(day) ?? [];
                const hourBookings = dayBookings.filter((booking) => Number(timeInZone(booking.startsAt, timeZone).slice(0, 2)) === hour);
                const hourSessions = sessions.filter((session) => session.status !== "CANCELLED" && datePartsInZone(session.startsAt, timeZone) === day && Number(timeInZone(session.startsAt, timeZone).slice(0, 2)) === hour);
                return (
                  <div key={`${day}-${hour}`} className="operational-timeline-cell">
                    {hourSessions.map((session) => (
                      <article key={session.id} className="operational-timeline-session" title={`${session.title} · ${session.enrolledCount}/${session.capacity} inscritos`}>
                        <span><Dumbbell size={12} aria-hidden="true" /> {timeInZone(session.startsAt, timeZone)}</span>
                        <strong>{session.title}</strong>
                        <small>{session.enrolledCount}/{session.capacity} vagas</small>
                      </article>
                    ))}
                    {hourBookings.map((booking) => renderEvent(booking))}
                    <button type="button" className="operational-timeline-create-slot" aria-label={"Agendar em " + day + " às " + String(hour).padStart(2, "0") + ":00"} onClick={() => onCreateBooking(day, String(hour).padStart(2, "0") + ":00")}><Plus size={13} /><span>Adicionar</span></button>

                  </div>
                );
              })}
            </React.Fragment>
          ))}
        </div>
      )}

      {!loading && hasMore && onLoadMore && (
        <div className="operational-calendar-load-more">
          <p>Há mais atendimentos neste período além dos registros já carregados.</p>
          <button
            type="button"
            className="secondary-button"
            onClick={onLoadMore}
            disabled={loadingMore}
          >
            {loadingMore ? "Carregando mais atendimentos…" : "Carregar mais atendimentos"}
          </button>
        </div>
      )}

      {!loading && visibleBookings.length === 0 && (
        <div className="operational-calendar-empty">
          <CalendarDays size={22} />
          <strong>Nenhum atendimento neste período</strong>
          <span>Escolha outra data ou crie um novo agendamento.</span>
          <button type="button" className="secondary-button" onClick={() => onCreateBooking(selectedDate)}>Criar primeiro agendamento</button>
        </div>
      )}
    </section>
  );
};
