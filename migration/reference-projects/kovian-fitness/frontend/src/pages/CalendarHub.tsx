import { CalendarDays, Cloud } from 'lucide-react'
import { useSearchParams } from 'react-router-dom'
import InternalCalendar from './InternalCalendar'
import CalendarIntegrations from './CalendarIntegrations'

type CalendarSection = 'agenda' | 'integracoes'

export default function CalendarHub() {
  const [searchParams, setSearchParams] = useSearchParams()
  const section: CalendarSection = searchParams.get('tab') === 'integracoes' ? 'integracoes' : 'agenda'

  const selectSection = (next: CalendarSection) => {
    if (next === 'agenda') {
      searchParams.delete('tab')
      setSearchParams(searchParams)
      return
    }
    setSearchParams({ tab: next })
  }

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-border bg-card p-2 shadow-soft">
        <div className="flex items-center gap-2 px-2 text-sm font-semibold text-foreground">
          <CalendarDays className="h-4 w-4 text-emerald-600" />
          Calendário
        </div>
        <div className="flex rounded-xl bg-muted p-1" role="tablist" aria-label="Seções do calendário">
          <button
            type="button"
            role="tab"
            aria-selected={section === 'agenda'}
            onClick={() => selectSection('agenda')}
            className={`inline-flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-semibold transition ${section === 'agenda' ? 'bg-white text-emerald-700 shadow-sm' : 'text-muted-foreground hover:text-foreground'}`}
          >
            <CalendarDays className="h-4 w-4" />
            Agenda interna
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={section === 'integracoes'}
            onClick={() => selectSection('integracoes')}
            className={`inline-flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-semibold transition ${section === 'integracoes' ? 'bg-white text-emerald-700 shadow-sm' : 'text-muted-foreground hover:text-foreground'}`}
          >
            <Cloud className="h-4 w-4" />
            Integrações
          </button>
        </div>
      </div>

      {section === 'agenda' ? <InternalCalendar /> : <CalendarIntegrations />}
    </div>
  )
}
