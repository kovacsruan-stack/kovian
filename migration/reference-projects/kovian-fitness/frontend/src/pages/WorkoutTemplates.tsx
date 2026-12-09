import { useEffect, useState } from 'react'
import { Archive, Copy, Layers3, Plus, RefreshCw, Save } from 'lucide-react'
import toast from '../utils/toast'
import { getApiErrorMessage } from '../utils/errorHandler'
import { getMyPlans, type WorkoutPlanResponse } from '../services/workout.service'
import {
  archiveWorkoutTemplate,
  getWorkoutTemplates,
  instantiateWorkoutTemplate,
  saveWorkoutAsTemplate,
  type WorkoutTemplatePlan,
} from '../services/workout-template.service'

export default function WorkoutTemplates() {
  const [templates, setTemplates] = useState<WorkoutTemplatePlan[]>([])
  const [plans, setPlans] = useState<WorkoutPlanResponse[]>([])
  const [selectedPlanId, setSelectedPlanId] = useState('')
  const [templateName, setTemplateName] = useState('')
  const [loading, setLoading] = useState(true)
  const [loadingPlans, setLoadingPlans] = useState(true)
  const [savingTemplate, setSavingTemplate] = useState(false)
  const [busyId, setBusyId] = useState<string | null>(null)

  const load = async () => {
    setLoading(true)
    try {
      const response = await getWorkoutTemplates(0, 50)
      setTemplates(response.content)
    } catch (error) {
      toast.error(getApiErrorMessage(error, 'Não foi possível carregar os modelos.'))
    } finally {
      setLoading(false)
    }
  }

  const loadPlans = async () => {
    setLoadingPlans(true)
    try {
      const response = await getMyPlans(0, 100)
      setPlans(response.content)
      setSelectedPlanId(current => current || response.content[0]?.id || '')
    } catch (error) {
      toast.error(getApiErrorMessage(error, 'Não foi possível carregar os programas.'))
    } finally {
      setLoadingPlans(false)
    }
  }

  useEffect(() => {
    void Promise.all([load(), loadPlans()])
  }, [])

  const selectedPlan = plans.find(plan => plan.id === selectedPlanId)

  const saveTemplate = async () => {
    const name = templateName.trim()
    if (!selectedPlanId) return toast.error('Selecione um programa.')
    if (!name) return toast.error('Informe o nome do modelo.')
    setSavingTemplate(true)
    try {
      await saveWorkoutAsTemplate(selectedPlanId, name)
      setTemplateName('')
      await load()
      toast.success('Programa salvo como modelo reutilizável.')
    } catch (error) {
      toast.error(getApiErrorMessage(error, 'Não foi possível salvar o modelo.'))
    } finally {
      setSavingTemplate(false)
    }
  }

  const instantiate = async (template: WorkoutTemplatePlan) => {
    const name = window.prompt('Nome do novo programa:', `${template.name} (novo)`)?.trim()
    if (!name) return
    setBusyId(template.id)
    try {
      await instantiateWorkoutTemplate(template.id, name)
      toast.success('Programa criado a partir do modelo.')
    } catch (error) {
      toast.error(getApiErrorMessage(error, 'Não foi possível criar o programa.'))
    } finally {
      setBusyId(null)
    }
  }

  const archive = async (template: WorkoutTemplatePlan) => {
    if (!window.confirm(`Arquivar o modelo "${template.name}"?`)) return
    setBusyId(template.id)
    try {
      await archiveWorkoutTemplate(template.id)
      setTemplates(current => current.filter(item => item.id !== template.id))
      toast.success('Modelo arquivado.')
    } catch (error) {
      toast.error(getApiErrorMessage(error, 'Não foi possível arquivar o modelo.'))
    } finally {
      setBusyId(null)
    }
  }

  return <div className="space-y-6">
    <header className="rounded-3xl bg-gradient-to-br from-emerald-600 to-emerald-700 p-6 text-white shadow-lg md:p-8">
      <p className="text-xs font-bold uppercase tracking-[0.18em] text-emerald-100">KOVIAN Fitness • Prescrição</p>
      <h1 className="mt-2 text-2xl font-bold md:text-3xl">Modelos de programas</h1>
      <p className="mt-2 max-w-3xl text-sm text-emerald-50">Guarde programas completos como modelos reutilizáveis e crie novas prescrições sem reconstruir a estrutura.</p>
    </header>

    <section className="rounded-2xl border border-border bg-card p-5 shadow-soft">
      <div className="flex items-center gap-3">
        <div className="rounded-xl bg-emerald-50 p-2 text-emerald-600"><Save className="h-5 w-5" /></div>
        <div><h2 className="font-bold">Salvar programa como modelo</h2><p className="text-xs text-muted-foreground">Transforme uma prescrição existente em uma base reutilizável.</p></div>
      </div>
      <div className="mt-4 grid gap-3 md:grid-cols-[1fr_1fr_auto] md:items-end">
        <label className="text-sm font-medium">Programa
          <select value={selectedPlanId} onChange={event => setSelectedPlanId(event.target.value)} disabled={loadingPlans || savingTemplate} className="mt-1 h-10 w-full rounded-xl border border-border bg-background px-3 text-sm">
            <option value="">Selecione um programa</option>
            {plans.map(plan => <option key={plan.id} value={plan.id}>{plan.name}</option>)}
          </select>
        </label>
        <label className="text-sm font-medium">Nome do modelo
          <input value={templateName} onChange={event => setTemplateName(event.target.value)} onKeyDown={event => event.key === 'Enter' && void saveTemplate()} placeholder={selectedPlan ? `${selectedPlan.name} • Modelo` : 'Ex.: Hipertrofia 12 semanas'} maxLength={180} className="mt-1 h-10 w-full rounded-xl border border-border bg-background px-3 text-sm" />
        </label>
        <button type="button" onClick={() => void saveTemplate()} disabled={loadingPlans || savingTemplate || !selectedPlanId || !templateName.trim()} className="inline-flex h-10 items-center justify-center gap-2 rounded-xl bg-emerald-600 px-4 text-sm font-semibold text-white disabled:opacity-50">
          <Save className="h-4 w-4" />{savingTemplate ? 'Salvando...' : 'Salvar modelo'}
        </button>
      </div>
    </section>

    <section className="rounded-2xl border border-border bg-card p-5 shadow-soft">
      <div className="flex items-center justify-between gap-3">
        <div className="flex items-center gap-3"><div className="rounded-xl bg-emerald-50 p-2 text-emerald-600"><Layers3 className="h-5 w-5" /></div><div><h2 className="font-bold">Meus modelos</h2><p className="text-xs text-muted-foreground">{templates.length} modelos disponíveis</p></div></div>
        <button type="button" onClick={() => void Promise.all([load(), loadPlans()])} disabled={loading || loadingPlans} className="inline-flex h-10 items-center gap-2 rounded-xl border border-border px-3 text-sm font-semibold hover:bg-muted disabled:opacity-50"><RefreshCw className="h-4 w-4" />Atualizar</button>
      </div>

      {loading ? <div className="py-12 text-center text-sm text-muted-foreground">Carregando modelos...</div> : templates.length === 0 ? <div className="mt-5 rounded-xl border border-dashed border-border p-10 text-center text-sm text-muted-foreground"><Plus className="mx-auto mb-2 h-5 w-5" />Nenhum modelo criado. Selecione um programa acima para criar o primeiro.</div> : <div className="mt-5 grid gap-4 md:grid-cols-2 xl:grid-cols-3">
        {templates.map(template => <article key={template.id} className="rounded-2xl border border-border bg-background p-4">
          <div className="flex items-start justify-between gap-3"><div className="min-w-0"><h3 className="font-bold truncate">{template.name}</h3><p className="mt-1 text-xs text-muted-foreground">{template.durationWeeks ?? '—'} semanas • {template.sessionsPerWeek ?? '—'} sessões • {template.exercises.length} exercícios</p></div><span className="rounded-full bg-emerald-50 px-2 py-1 text-[10px] font-bold uppercase text-emerald-700">Modelo</span></div>
          <div className="mt-4 flex gap-2"><button type="button" onClick={() => void instantiate(template)} disabled={busyId === template.id} className="inline-flex h-9 flex-1 items-center justify-center gap-2 rounded-xl bg-emerald-600 px-3 text-xs font-semibold text-white disabled:opacity-50"><Copy className="h-4 w-4" />Usar modelo</button><button type="button" onClick={() => void archive(template)} disabled={busyId === template.id} className="inline-flex h-9 items-center justify-center gap-2 rounded-xl border border-border px-3 text-xs font-semibold hover:bg-muted disabled:opacity-50" title="Arquivar"><Archive className="h-4 w-4" /></button></div>
        </article>)}
      </div>}
    </section>
  </div>
}
