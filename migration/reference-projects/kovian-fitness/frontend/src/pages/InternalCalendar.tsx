import { useCallback, useEffect, useMemo, useRef, useState, type FormEvent } from 'react'
import { CalendarDays, ChevronLeft, ChevronRight, Download, Plus, RefreshCw, Users2, X, Clock3 } from 'lucide-react'
import { exportTrainingCalendar } from '../services/workout.service'
import { createTrainingClass, generateClassSessions, getClassSessions, getTrainingClasses, type ClassResponse, type ClassSessionResponse, type CreateClassPayload, type DayOfWeek, type TrainingType } from '../services/management.service'
import { getTrainerShortList } from '../services/trainer.service'
import { mergeCalendarEvents } from '../lib/calendar-events'
import { parseIcs } from '../lib/ics-calendar'
import type { TrainerProfileResponse } from '../types/user.types'
import { getApiErrorMessage } from '../utils/errorHandler'
import toast from '../utils/toast'

const WEEK_LABELS = ['SEG', 'TER', 'QUA', 'QUI', 'SEX', 'SÁB', 'DOM']
const DAYS: Array<{ value: DayOfWeek; label: string }> = [
  { value: 'MONDAY', label: 'Segunda' }, { value: 'TUESDAY', label: 'Terça' }, { value: 'WEDNESDAY', label: 'Quarta' }, { value: 'THURSDAY', label: 'Quinta' },
  { value: 'FRIDAY', label: 'Sexta' }, { value: 'SATURDAY', label: 'Sábado' }, { value: 'SUNDAY', label: 'Domingo' },
]
function startOfMonth(value: Date) { return new Date(value.getFullYear(), value.getMonth(), 1) }
function endOfMonth(value: Date) { return new Date(value.getFullYear(), value.getMonth() + 1, 0, 23, 59, 59) }
function startOfGrid(value: Date) { const first = startOfMonth(value); const offset = (first.getDay() + 6) % 7; const result = new Date(first); result.setDate(first.getDate() - offset); result.setHours(0, 0, 0, 0); return result }
function endOfGrid(value: Date) { const last = endOfMonth(value); const offset = 6 - ((last.getDay() + 6) % 7); const result = new Date(last); result.setDate(last.getDate() + offset); result.setHours(23, 59, 59, 999); return result }
function sameDay(a: Date, b: Date) { return a.getFullYear() === b.getFullYear() && a.getMonth() === b.getMonth() && a.getDate() === b.getDate() }
function pad(value: number) { return String(value).padStart(2, '0') }
function apiDateTime(value: Date) { return `${value.getFullYear()}-${pad(value.getMonth() + 1)}-${pad(value.getDate())}T${pad(value.getHours())}:${pad(value.getMinutes())}:00` }
function formatTime(value: Date) { return new Intl.DateTimeFormat('pt-BR', { hour: '2-digit', minute: '2-digit' }).format(value) }
export default function InternalCalendar() {
  const [month, setMonth] = useState(() => startOfMonth(new Date()))
  const [selectedDay, setSelectedDay] = useState(() => new Date())
  const [events, setEvents] = useState<ReturnType<typeof parseIcs>>([])
  const [classes, setClasses] = useState<ClassResponse[]>([])
  const [loading, setLoading] = useState(true)
  const loadRequest = useRef(0)
  const [exporting, setExporting] = useState(false)
  const [createOpen, setCreateOpen] = useState(false)
  const [classFilter, setClassFilter] = useState('ALL')
  const [eventSearch, setEventSearch] = useState('')
  const [showCancelled, setShowCancelled] = useState(true)
  const gridStart = useMemo(() => startOfGrid(month), [month]); const gridEnd = useMemo(() => endOfGrid(month), [month])
  const gridDays = useMemo(() => { const days: Date[] = []; const cursor = new Date(gridStart); while (cursor <= gridEnd) { days.push(new Date(cursor)); cursor.setDate(cursor.getDate() + 1) } return days }, [gridStart, gridEnd])
  const load = useCallback(async () => {
    const requestId = ++loadRequest.current
    const isCurrentRequest = () => requestId === loadRequest.current
    setLoading(true)
    try {
      const [calendarResult, classesResult] = await Promise.allSettled([
        exportTrainingCalendar(apiDateTime(gridStart), apiDateTime(gridEnd)),
        getTrainingClasses(),
      ])
      if (!isCurrentRequest()) return
      const calendarText = calendarResult.status === 'fulfilled' ? await calendarResult.value.text() : ''
      if (!isCurrentRequest()) return
      const calendarEvents = calendarText ? parseIcs(calendarText) : []
      const classData = classesResult.status === 'fulfilled' ? classesResult.value : []
      setClasses(classData)

      const dateOnly = (value: Date) => `${value.getFullYear()}-${pad(value.getMonth() + 1)}-${pad(value.getDate())}`
      const sessionsByClass = await Promise.allSettled(
        classData.filter((item) => item.active).map(async (item) => ({
          item,
          sessions: await getClassSessions(item.id, dateOnly(gridStart), dateOnly(gridEnd)),
        })),
      )
      if (!isCurrentRequest()) return
      const classEvents = sessionsByClass.flatMap((result) => {
        if (result.status !== 'fulfilled') return []
        return result.value.sessions.map((session: ClassSessionResponse) => ({
          uid: `class:${result.value.item.id}:${session.id}`,
          start: new Date(session.startTime),
          end: new Date(session.endTime),
          summary: result.value.item.name,
          status: session.status,
        }))
      })
      setEvents(mergeCalendarEvents(calendarEvents, classEvents))

      if (calendarResult.status === 'rejected' && classesResult.status === 'rejected') {
        toast.error(getApiErrorMessage(calendarResult.reason, 'Não foi possível carregar o calendário.'))
      } else if (
        calendarResult.status === 'rejected' ||
        classesResult.status === 'rejected' ||
        sessionsByClass.some((result) => result.status === 'rejected')
      ) {
        toast.error('Calendário parcialmente carregado. Algumas fontes não responderam; atualize para tentar novamente.')
      }
    } catch (error) {
      if (isCurrentRequest()) toast.error(getApiErrorMessage(error, 'Não foi possível carregar o calendário.'))
    } finally {
      if (isCurrentRequest()) setLoading(false)
    }
  }, [gridStart, gridEnd])
  useEffect(() => { void load() }, [load])
  const filteredEvents = useMemo(() => events.filter((event) => {
    const matchesClass = classFilter === 'ALL' || event.uid.startsWith(`class:${classFilter}:`)
    const matchesSearch = !eventSearch.trim() || event.summary.toLocaleLowerCase('pt-BR').includes(eventSearch.trim().toLocaleLowerCase('pt-BR'))
    const matchesStatus = showCancelled || event.status !== 'CANCELLED'
    return matchesClass && matchesSearch && matchesStatus
  }), [events, classFilter, eventSearch, showCancelled])
  const eventsByDay = useMemo(() => { const map = new Map<string, typeof filteredEvents>(); for (const event of filteredEvents) { const key = `${event.start.getFullYear()}-${event.start.getMonth()}-${event.start.getDate()}`; map.set(key, [...(map.get(key) ?? []), event]) } return map }, [filteredEvents])
  const selectedEvents = useMemo(() => filteredEvents.filter((event) => sameDay(event.start, selectedDay)), [filteredEvents, selectedDay])
  const moveMonth = (delta: number) => { const next = new Date(month.getFullYear(), month.getMonth() + delta, 1); setMonth(next); setSelectedDay(next) }
  const today = new Date()
  const exportCalendar = async () => { setExporting(true); try { const blob = await exportTrainingCalendar(apiDateTime(gridStart), apiDateTime(gridEnd)); const url = URL.createObjectURL(blob); const link = document.createElement('a'); link.href = url; link.download = 'team-rk-calendario.ics'; document.body.appendChild(link); link.click(); link.remove(); URL.revokeObjectURL(url); toast.success('Calendário exportado.') } catch (error) { toast.error(getApiErrorMessage(error, 'Não foi possível exportar.')) } finally { setExporting(false) } }
  return <div className="space-y-6">
    <header className="rounded-3xl bg-gradient-to-br from-emerald-600 to-emerald-700 p-6 text-white shadow-lg md:p-8"><div className="flex flex-col gap-5 lg:flex-row lg:items-end lg:justify-between"><div><div className="inline-flex items-center gap-2 rounded-full bg-white/15 px-3 py-1 text-xs font-semibold"><CalendarDays className="h-3.5 w-3.5" />CALENDÁRIO</div><h1 className="mt-3 text-2xl font-bold capitalize md:text-3xl">{new Intl.DateTimeFormat('pt-BR', { month: 'long', year: 'numeric' }).format(month)}</h1><p className="mt-2 text-sm text-emerald-50">Turmas, aulas, horários, presenças e recorrências em um único lugar.</p></div><div className="flex flex-wrap gap-2"><button type="button" onClick={() => setCreateOpen(true)} className="inline-flex h-10 items-center gap-2 rounded-xl bg-white px-4 text-sm font-semibold text-emerald-700"><Plus className="h-4 w-4" />Nova turma</button><button type="button" onClick={() => void load()} disabled={loading} className="inline-flex h-10 items-center gap-2 rounded-xl border border-white/20 bg-white/10 px-4 text-sm font-semibold"><RefreshCw className={`h-4 w-4 ${loading ? 'animate-spin' : ''}`} />Atualizar</button><button type="button" onClick={() => void exportCalendar()} disabled={exporting} className="inline-flex h-10 items-center gap-2 rounded-xl border border-white/20 bg-white/10 px-4 text-sm font-semibold"><Download className="h-4 w-4" />Exportar</button></div></div></header>
    <section className="rounded-3xl border border-border bg-card p-4 shadow-soft md:p-5"><div className="flex items-center justify-between border-b border-border pb-4"><div className="flex items-center gap-2"><button type="button" onClick={() => moveMonth(-1)} className="flex h-9 w-9 items-center justify-center rounded-xl border border-border"><ChevronLeft className="h-4 w-4" /></button><button type="button" onClick={() => { const now = new Date(); setMonth(startOfMonth(now)); setSelectedDay(now) }} className="rounded-xl border border-border px-3 py-2 text-sm font-semibold">Hoje</button><button type="button" onClick={() => moveMonth(1)} className="flex h-9 w-9 items-center justify-center rounded-xl border border-border"><ChevronRight className="h-4 w-4" /></button></div><div className="flex flex-wrap items-center gap-2"><span className="text-xs text-muted-foreground">{classes.length} turma(s) · {filteredEvents.length} evento(s)</span><select aria-label="Filtrar por turma" value={classFilter} onChange={(event) => setClassFilter(event.target.value)} className="h-9 rounded-xl border border-border bg-background px-3 text-sm"><option value="ALL">Todas as turmas</option>{classes.filter((item) => item.active).map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select><input aria-label="Buscar evento" value={eventSearch} onChange={(event) => setEventSearch(event.target.value)} placeholder="Buscar evento..." className="h-9 w-40 rounded-xl border border-border bg-background px-3 text-sm" /><label className="flex items-center gap-2 text-xs text-muted-foreground"><input type="checkbox" checked={showCancelled} onChange={(event) => setShowCancelled(event.target.checked)} />Exibir canceladas</label></div></div><div className="mt-4 overflow-x-auto"><div className="min-w-[720px]"><div className="grid grid-cols-7">{WEEK_LABELS.map((label) => <div key={label} className="pb-2 text-center text-[11px] font-bold tracking-wider text-muted-foreground">{label}</div>)}</div><div className="grid grid-cols-7 overflow-hidden rounded-2xl border border-border">{gridDays.map((day) => { const key = `${day.getFullYear()}-${day.getMonth()}-${day.getDate()}`; const dayEvents = eventsByDay.get(key) ?? []; const current = day.getMonth() === month.getMonth(); const selected = sameDay(day, selectedDay); return <button key={key} type="button" onClick={() => setSelectedDay(day)} className={`min-h-32 border-b border-r border-border p-2 text-left ${current ? '' : 'bg-muted/30'} ${selected ? 'ring-2 ring-inset ring-emerald-500' : ''}`}><div className="flex items-center justify-between"><span className={`inline-flex h-7 w-7 items-center justify-center rounded-full text-xs font-semibold ${sameDay(day, today) ? 'bg-emerald-600 text-white' : ''}`}>{day.getDate()}</span>{dayEvents.length > 0 && <span className="text-[10px] font-semibold text-emerald-700">{dayEvents.length}</span>}</div><div className="mt-2 space-y-1">{dayEvents.slice(0, 3).map((event) => <div key={event.uid} className="rounded-lg bg-emerald-50 px-2 py-1 text-[10px] text-emerald-800"><div className="font-bold">{formatTime(event.start)}</div><div className="truncate">{event.summary}</div></div>)}</div></button> })}</div></div></div></section>
    <section className="grid gap-4 lg:grid-cols-[minmax(0,1fr),360px]"><div className="rounded-3xl border border-border bg-card p-5 shadow-soft"><div className="flex items-center justify-between gap-3"><p className="text-xs font-semibold uppercase tracking-wider text-emerald-600">Dia selecionado</p><span className="rounded-full bg-emerald-50 px-2.5 py-1 text-xs font-semibold text-emerald-700">{selectedEvents.length} evento(s)</span></div><h2 className="mt-1 text-lg font-bold capitalize">{new Intl.DateTimeFormat('pt-BR', { weekday: 'long', day: '2-digit', month: 'long' }).format(selectedDay)}</h2>{loading ? <div className="mt-5 h-20 animate-pulse rounded-2xl bg-muted" /> : selectedEvents.length ? <div className="mt-5 space-y-3">{selectedEvents.map((event) => <article key={event.uid} className="rounded-2xl border border-border bg-background p-4"><p className="font-bold">{event.summary}</p><p className="mt-1 flex items-center gap-2 text-xs text-muted-foreground"><Clock3 className="h-3.5 w-3.5" />{formatTime(event.start)} até {formatTime(event.end)}{event.status === 'CANCELLED' && <span className="font-semibold text-red-600">Cancelada</span>}</p></article>)}</div> : <div className="mt-5 rounded-2xl border border-dashed p-6 text-center text-sm text-muted-foreground">Nenhuma aula neste dia.</div>}</div><aside className="rounded-3xl border border-emerald-100 bg-emerald-50/60 p-5"><h2 className="font-bold">Turmas cadastradas</h2><div className="mt-4 space-y-2">{classes.slice(0, 8).map((item) => <div key={item.id} className="rounded-2xl border border-emerald-100 bg-white p-3"><div className="flex items-start justify-between gap-2"><div><p className="text-sm font-semibold">{item.name}</p><p className="mt-1 text-xs text-muted-foreground">{item.trainerName} · {item.maxParticipants} vagas</p></div><Users2 className="h-4 w-4 text-emerald-600" /></div><p className="mt-2 text-[11px] text-muted-foreground">{item.daysOfWeek.map((day) => DAYS.find((d) => d.value === day)?.label.slice(0, 3)).join(', ')} · {item.startTime}</p></div>)}</div></aside></section>
    {createOpen && <CreateClassModal onClose={() => setCreateOpen(false)} onCreated={() => { setCreateOpen(false); void load() }} />}
  </div>
}

function CreateClassModal({ onClose, onCreated }: { onClose: () => void; onCreated: () => void }) {
  const [trainers, setTrainers] = useState<TrainerProfileResponse[]>([]); const [name, setName] = useState(''); const [description, setDescription] = useState(''); const [trainingType, setTrainingType] = useState<TrainingType>('GROUP'); const [trainerId, setTrainerId] = useState(''); const [startDate, setStartDate] = useState(() => { const now = new Date(); return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}` }); const [startTime, setStartTime] = useState('08:00'); const [durationMinutes, setDurationMinutes] = useState(60); const [maxParticipants, setMaxParticipants] = useState(10); const [days, setDays] = useState<DayOfWeek[]>(['MONDAY']); const [interval, setInterval] = useState(1); const [repeatUntil, setRepeatUntil] = useState(''); const [saving, setSaving] = useState(false); const [error, setError] = useState<string | null>(null)
  useEffect(() => { void getTrainerShortList().then(setTrainers).catch(() => setTrainers([])) }, [])
  useEffect(() => { if (trainingType === 'PERSONAL') setMaxParticipants(1) }, [trainingType])
  const toggleDay = (day: DayOfWeek) => setDays((current) => current.includes(day) ? current.filter((item) => item !== day) : [...current, day])
  const submit = async (event: FormEvent) => { event.preventDefault(); setError(null); if (!name.trim()) { setError('Informe o nome da turma.'); return } if (!days.length) { setError('Selecione pelo menos um dia da semana.'); return } if (!trainerId) { setError('Selecione o treinador.'); return } if (repeatUntil && repeatUntil < startDate) { setError('A data final deve ser igual ou posterior à primeira aula.'); return } setSaving(true); try { const payload: CreateClassPayload = { name: name.trim(), description: description.trim() || null, trainingType, daysOfWeek: days, dayOfWeek: days[0], startTime, durationMinutes, maxParticipants: trainingType === 'PERSONAL' ? 1 : maxParticipants, trainerId, recurrenceIntervalWeeks: interval, repeatUntil: repeatUntil || null }; const created = await createTrainingClass(payload); const end = repeatUntil || (() => { const d = new Date(startDate + 'T12:00:00'); d.setDate(d.getDate() + 180); return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}` })(); onCreated(); try { await generateClassSessions(created.id, startDate, end, 180); toast.success('Turma criada e próximas aulas geradas.') } catch (generationError) { toast.error(`Turma criada, mas não foi possível gerar as aulas: ${getApiErrorMessage(generationError, 'tente gerar as sessões novamente.')}`) } } catch (err) { setError(getApiErrorMessage(err, 'Não foi possível criar a turma.')) } finally { setSaving(false) } }
  return <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/30 px-4 py-6 backdrop-blur-sm"><div className="max-h-[calc(100vh-3rem)] w-full max-w-2xl overflow-y-auto rounded-3xl border border-border bg-card p-6 shadow-2xl"><div className="flex items-start justify-between"><div><p className="text-xs font-semibold uppercase tracking-wider text-emerald-600">CALENDÁRIO</p><h2 className="mt-1 text-xl font-bold">Nova turma</h2><p className="mt-1 text-sm text-muted-foreground">Você configura uma vez e o sistema cria as próximas aulas.</p></div><button type="button" onClick={onClose} className="rounded-xl border p-2"><X className="h-4 w-4" /></button></div><form onSubmit={submit} className="mt-6 space-y-5"><div className="grid gap-4 md:grid-cols-2"><label className="space-y-1.5"><span className="text-sm font-semibold">Nome da turma</span><input required value={name} onChange={(e) => setName(e.target.value)} placeholder="Ex.: Funcional Adulto" className="h-10 w-full rounded-xl border border-input bg-background px-3 text-sm" /></label><label className="space-y-1.5"><span className="text-sm font-semibold">Tipo</span><select value={trainingType} onChange={(e) => setTrainingType(e.target.value as TrainingType)} className="h-10 w-full rounded-xl border border-input bg-background px-3 text-sm"><option value="GROUP">Grupo</option><option value="PERSONAL">Personal</option></select></label><label className="space-y-1.5 md:col-span-2"><span className="text-sm font-semibold">Treinador</span><select required value={trainerId} onChange={(e) => setTrainerId(e.target.value)} className="h-10 w-full rounded-xl border border-input bg-background px-3 text-sm"><option value="">Selecione pelo nome</option>{trainers.map((trainer) => <option key={trainer.id} value={trainer.id}>{trainer.firstname} {trainer.lastname}</option>)}</select></label><label className="space-y-1.5 md:col-span-2"><span className="text-sm font-semibold">Descrição <span className="font-normal text-muted-foreground">(opcional)</span></span><input value={description} onChange={(e) => setDescription(e.target.value)} placeholder="Observações da turma" className="h-10 w-full rounded-xl border border-input bg-background px-3 text-sm" /></label><label className="space-y-1.5"><span className="text-sm font-semibold">Primeira aula</span><input required type="date" value={startDate} onChange={(e) => setStartDate(e.target.value)} className="h-10 w-full rounded-xl border border-input bg-background px-3 text-sm" /></label><label className="space-y-1.5"><span className="text-sm font-semibold">Horário</span><input required type="time" value={startTime} onChange={(e) => setStartTime(e.target.value)} className="h-10 w-full rounded-xl border border-input bg-background px-3 text-sm" /></label><label className="space-y-1.5"><span className="text-sm font-semibold">Duração</span><select value={durationMinutes} onChange={(e) => setDurationMinutes(Number(e.target.value))} className="h-10 w-full rounded-xl border border-input bg-background px-3 text-sm"><option value="30">30 minutos</option><option value="45">45 minutos</option><option value="60">60 minutos</option><option value="75">75 minutos</option><option value="90">90 minutos</option><option value="120">120 minutos</option></select></label><label className="space-y-1.5"><span className="text-sm font-semibold">Capacidade</span><input type="number" min="1" max="200" disabled={trainingType === 'PERSONAL'} value={maxParticipants} onChange={(e) => setMaxParticipants(Number(e.target.value))} className="h-10 w-full rounded-xl border border-input bg-background px-3 text-sm disabled:opacity-60" /></label></div><section className="rounded-2xl border p-4"><h3 className="font-semibold">Dias da semana</h3><p className="mt-1 text-xs text-muted-foreground">Escolha um ou mais dias. Segunda + quarta, por exemplo, gera as duas aulas automaticamente.</p><div className="mt-3 grid grid-cols-2 gap-2 sm:grid-cols-4">{DAYS.map((day) => <label key={day.value} className={`flex cursor-pointer items-center gap-2 rounded-xl border px-3 py-2 text-sm ${days.includes(day.value) ? 'border-emerald-500 bg-emerald-50 text-emerald-800' : ''}`}><input type="checkbox" checked={days.includes(day.value)} onChange={() => toggleDay(day.value)} />{day.label}</label>)}</div></section><section className="rounded-2xl border p-4"><h3 className="font-semibold">Recorrência</h3><div className="mt-3 grid gap-4 md:grid-cols-2"><label className="space-y-1.5"><span className="text-sm font-medium">Repetir</span><select value={interval} onChange={(e) => setInterval(Number(e.target.value))} className="h-10 w-full rounded-xl border border-input bg-background px-3 text-sm"><option value="1">Toda semana</option><option value="2">A cada 2 semanas</option><option value="3">A cada 3 semanas</option><option value="4">A cada 4 semanas</option></select></label><label className="space-y-1.5"><span className="text-sm font-medium">Repetir até <span className="font-normal text-muted-foreground">(opcional)</span></span><input type="date" value={repeatUntil} onChange={(e) => setRepeatUntil(e.target.value)} className="h-10 w-full rounded-xl border border-input bg-background px-3 text-sm" /></label></div><p className="mt-2 text-xs text-muted-foreground">Sem data final, o sistema gera as próximas 180 dias. Depois você pode gerar novas sessões.</p></section>{error && <div className="rounded-xl bg-red-50 px-4 py-3 text-sm text-red-700">{error}</div>}<div className="flex justify-end gap-2 border-t pt-4"><button type="button" onClick={onClose} disabled={saving} className="rounded-xl px-4 py-2.5 text-sm font-semibold">Cancelar</button><button type="submit" disabled={saving} className="inline-flex items-center gap-2 rounded-xl bg-emerald-600 px-5 py-2.5 text-sm font-semibold text-white disabled:opacity-60">{saving && <RefreshCw className="h-4 w-4 animate-spin" />}Criar turma e gerar aulas</button></div></form></div></div>
}
