import { BarChart3, Sparkles } from 'lucide-react'
import { useSearchParams } from 'react-router-dom'
import Analytics from './Analytics'
import InternalAI from './InternalAI'

type AnalyticsSection = 'overview' | 'ia'

export default function AnalyticsHub() {
  const [searchParams, setSearchParams] = useSearchParams()
  const section: AnalyticsSection = searchParams.get('tab') === 'ia' ? 'ia' : 'overview'

  const selectSection = (next: AnalyticsSection) => {
    if (next === 'overview') {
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
          <BarChart3 className="h-4 w-4 text-emerald-600" />
          Análises
        </div>
        <div className="flex rounded-xl bg-muted p-1" role="tablist" aria-label="Seções de análises">
          <button
            type="button"
            role="tab"
            aria-selected={section === 'overview'}
            onClick={() => selectSection('overview')}
            className={`inline-flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-semibold transition ${section === 'overview' ? 'bg-white text-emerald-700 shadow-sm' : 'text-muted-foreground hover:text-foreground'}`}
          >
            <BarChart3 className="h-4 w-4" />
            Indicadores
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={section === 'ia'}
            onClick={() => selectSection('ia')}
            className={`inline-flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-semibold transition ${section === 'ia' ? 'bg-white text-violet-700 shadow-sm' : 'text-muted-foreground hover:text-foreground'}`}
          >
            <Sparkles className="h-4 w-4" />
            IA interna
          </button>
        </div>
      </div>

      {section === 'overview' ? <Analytics /> : <InternalAI />}
    </div>
  )
}
