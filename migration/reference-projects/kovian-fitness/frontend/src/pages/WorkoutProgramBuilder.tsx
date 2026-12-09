import { useEffect, useMemo, useState } from 'react'
import { ArrowDown, ArrowUp, BarChart3, ChevronDown, ChevronRight, Copy, Dumbbell, Layers3, Pencil, Plus, RefreshCw, Save, Trash2 } from 'lucide-react'
import { activatePlan, deactivatePlan, getMyPlans, getWorkoutPlanById, deletePlanExercise, duplicateWorkoutPlan, reorderPlanExercises, validateWorkoutPlanForPublication, type WorkoutPlanResponse } from '../services/workout.service'
import { createPlanStructureNode, deletePlanStructureNode, duplicatePlanStructureNode, getPlanStructure, reorderPlanStructureNodes, updatePlanStructureNode } from '../services/workout-plan-structure.service'
import type { CreateWorkoutPlanNodeRequest, ReorderWorkoutPlanExerciseRequest, WorkoutPlanNodeResponse } from '../types/workout.types'
import { AddExerciseModal } from '../components/workouts/AddExerciseModal'
import { EditPlanExerciseModal } from '../components/workouts/EditPlanExerciseModal'
import toast from '../utils/toast'
import { getApiErrorMessage } from '../utils/errorHandler'
import { deleteWorkoutProgressionRule, getWorkoutProgressionRules, upsertWorkoutProgressionRule, type WorkoutProgressionRule } from '../services/workout-progression.service'
import type { ProgressionStrategy } from '../types/workout.types'

const labels = { MESOCYCLE: 'Mesociclo', WEEK: 'Semana', SESSION: 'Sessão' } as const
const flatten = (nodes: WorkoutPlanNodeResponse[]): WorkoutPlanNodeResponse[] => nodes.flatMap(node => [node, ...flatten(node.children)])

export default function WorkoutProgramBuilder() {
  const [plans, setPlans] = useState<WorkoutPlanResponse[]>([])
  const [planId, setPlanId] = useState('')
  const [tree, setTree] = useState<WorkoutPlanNodeResponse[]>([])
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [expanded, setExpanded] = useState<Set<string>>(new Set())
  const [selectedSessionId, setSelectedSessionId] = useState<string | null>(null)
  const [isAddExerciseOpen, setIsAddExerciseOpen] = useState(false)
  const [editingExercise, setEditingExercise] = useState<WorkoutPlanResponse['exercises'][number] | null>(null)
  const [editingNode, setEditingNode] = useState<WorkoutPlanNodeResponse | null>(null)
  const [form, setForm] = useState<CreateWorkoutPlanNodeRequest>({ nodeType: 'MESOCYCLE', name: '', description: '', orderIndex: 0 })
  const [parentId, setParentId] = useState('')
  const [selectedExerciseId, setSelectedExerciseId] = useState<string | null>(null)
  const [progressionRules, setProgressionRules] = useState<WorkoutProgressionRule[]>([])
  const [progressionSaving, setProgressionSaving] = useState(false)
  const [previewMode, setPreviewMode] = useState(false)

  const selectedPlan = useMemo(() => plans.find(plan => plan.id === planId), [plans, planId])
  const allNodes = useMemo(() => flatten(tree), [tree])
  const selectedSession = useMemo(() => allNodes.find(node => node.id === selectedSessionId && node.nodeType === 'SESSION'), [allNodes, selectedSessionId])
  const availableParents = useMemo(() => {
    if (form.nodeType === 'MESOCYCLE') return []
    return allNodes.filter(node => node.nodeType === (form.nodeType === 'WEEK' ? 'MESOCYCLE' : 'WEEK'))
  }, [allNodes, form.nodeType])
  const sessionExercises = useMemo(() => selectedSession && selectedPlan
    ? [...selectedPlan.exercises].filter(exercise => exercise.structureNodeId === selectedSession.id).sort((a, b) => a.orderIndex - b.orderIndex)
    : [], [selectedPlan, selectedSession])
  const selectedExercise = useMemo(() => sessionExercises.find(exercise => exercise.id === selectedExerciseId) ?? null, [sessionExercises, selectedExerciseId])
  const durationWeeks = Math.max(1, selectedPlan?.durationWeeks ?? 1)
  const progressionByWeek = useMemo(() => new Map(progressionRules.map(rule => [rule.weekNumber, rule])), [progressionRules])

  const loadPlans = async () => {
    setLoading(true)
    try {
      const response = await getMyPlans(0, 100)
      setPlans(response.content)
      setPlanId(current => current || response.content[0]?.id || '')
    } catch (error) {
      toast.error(getApiErrorMessage(error, 'Não foi possível carregar os programas.'))
    } finally { setLoading(false) }
  }

  const refreshPlan = async (id = planId) => {
    if (!id) return
    const [plan, structure] = await Promise.all([getWorkoutPlanById(id), getPlanStructure(id)])
    setPlans(current => current.some(item => item.id === plan.id) ? current.map(item => item.id === plan.id ? plan : item) : [...current, plan])
    setTree(structure)
    setSelectedSessionId(current => current && flatten(structure).some(node => node.id === current && node.nodeType === 'SESSION') ? current : null)
  }

  useEffect(() => { void loadPlans() }, [])
  useEffect(() => { if (planId) void refreshPlan(planId).catch(error => toast.error(getApiErrorMessage(error, 'Não foi possível carregar a estrutura.'))) }, [planId])
  useEffect(() => {
    const parent = form.nodeType === 'MESOCYCLE' ? '' : availableParents[0]?.id || ''
    setParentId(parent)
  }, [form.nodeType, availableParents])

  useEffect(() => {
    setSelectedExerciseId(current => current && sessionExercises.some(exercise => exercise.id === current) ? current : sessionExercises[0]?.id ?? null)
  }, [selectedSessionId, sessionExercises])

  useEffect(() => {
    if (!selectedExerciseId) { setProgressionRules([]); return }
    void getWorkoutProgressionRules(selectedExerciseId)
      .then(setProgressionRules)
      .catch(error => toast.error(getApiErrorMessage(error, 'Não foi possível carregar a progressão.')))
  }, [selectedExerciseId])

  const nextOrder = (parent: WorkoutPlanNodeResponse | null) => {
    const siblings = parent ? parent.children : tree
    return siblings.length ? Math.max(...siblings.map(node => node.orderIndex)) + 1 : 0
  }

  const addNode = async () => {
    if (!planId || !form.name.trim()) return
    setSaving(true)
    try {
      const parent = parentId ? allNodes.find(node => node.id === parentId) ?? null : null
      const siblingOrder = nextOrder(parent)
      const weekNumber = form.nodeType === 'WEEK' ? siblingOrder + 1 : form.weekNumber
      const sessionNumber = form.nodeType === 'SESSION' ? siblingOrder + 1 : form.sessionNumber
      await createPlanStructureNode(planId, {
        ...form,
        name: form.name.trim(),
        parentId: parentId || undefined,
        orderIndex: siblingOrder,
        weekNumber,
        sessionNumber,
      })
      setForm(current => ({ ...current, name: '', description: '', orderIndex: siblingOrder + 1 }))
      await refreshPlan()
      toast.success(`${labels[form.nodeType]} criado.`)
    } catch (error) { toast.error(getApiErrorMessage(error, 'Não foi possível criar a estrutura.')) }
    finally { setSaving(false) }
  }

  const startEditNode = (node: WorkoutPlanNodeResponse) => {
    setEditingNode(node)
  }

  const saveNode = async () => {
    if (!editingNode || !editingNode.name.trim() || saving) return
    setSaving(true)
    try {
      await updatePlanStructureNode(planId, editingNode.id, {
        nodeType: editingNode.nodeType,
        parentId: editingNode.parentId ?? undefined,
        name: editingNode.name.trim(),
        description: editingNode.description ?? undefined,
        orderIndex: editingNode.orderIndex,
        weekNumber: editingNode.weekNumber ?? undefined,
        sessionNumber: editingNode.sessionNumber ?? undefined,
      })
      setEditingNode(null)
      await refreshPlan()
      toast.success(`${labels[editingNode.nodeType]} atualizado.`)
    } catch (error) { toast.error(getApiErrorMessage(error, 'Não foi possível atualizar a estrutura.')) }
    finally { setSaving(false) }
  }

  const duplicateNode = async (node: WorkoutPlanNodeResponse) => {
    if (saving) return
    const requestedName = window.prompt(`Nome da cópia do ${labels[node.nodeType].toLowerCase()}:`, `${node.name} (cópia)`)
    if (requestedName === null) return
    const name = requestedName.trim()
    if (!name) return toast.error('Informe um nome para a cópia.')
    setSaving(true)
    try {
      await duplicatePlanStructureNode(planId, node.id, name)
      await refreshPlan()
      toast.success(`${labels[node.nodeType]} duplicado com sucesso.`)
    } catch (error) { toast.error(getApiErrorMessage(error, 'Não foi possível duplicar a estrutura.')) }
    finally { setSaving(false) }
  }

  const removeNode = async (node: WorkoutPlanNodeResponse) => {
    if (node.children.length) return toast.error('Remova primeiro os itens internos desta estrutura.')
    if (!window.confirm(`Remover ${labels[node.nodeType].toLowerCase()} "${node.name}"?`)) return
    setSaving(true)
    try {
      await deletePlanStructureNode(planId, node.id)
      if (selectedSessionId === node.id) setSelectedSessionId(null)
      await refreshPlan()
      toast.success('Estrutura removida.')
    } catch (error) { toast.error(getApiErrorMessage(error, 'Não foi possível remover a estrutura.')) }
    finally { setSaving(false) }
  }

  const moveNode = async (node: WorkoutPlanNodeResponse, siblings: WorkoutPlanNodeResponse[], direction: -1 | 1) => {
    const index = siblings.findIndex(item => item.id === node.id)
    const targetIndex = index + direction
    if (index < 0 || targetIndex < 0 || targetIndex >= siblings.length || saving) return
    const next = [...siblings]
    const swapped = next[index]
    next[index] = next[targetIndex]
    next[targetIndex] = swapped
    setSaving(true)
    try {
      await reorderPlanStructureNodes(planId, node.parentId, {
        parentId: node.parentId,
        nodes: next.map((item, orderIndex) => ({ nodeId: item.id, orderIndex })),
      })
      await refreshPlan()
    } catch (error) { toast.error(getApiErrorMessage(error, 'Não foi possível reordenar a estrutura.')) }
    finally { setSaving(false) }
  }

  const removeExercise = async (exerciseId: string, structureNodeId: string) => {
    setSaving(true)
    try {
      await deletePlanExercise(planId, exerciseId, undefined, structureNodeId)
      await refreshPlan()
      toast.success('Exercício removido da sessão.')
    } catch (error) { toast.error(getApiErrorMessage(error, 'Não foi possível remover o exercício.')) }
    finally { setSaving(false) }
  }

  const moveExercise = async (index: number, direction: -1 | 1) => {
    if (!selectedSession || !sessionExercises[index] || saving) return
    const targetIndex = index + direction
    if (targetIndex < 0 || targetIndex >= sessionExercises.length) return
    const next = [...sessionExercises]
    const swapped = next[index]
    next[index] = next[targetIndex]
    next[targetIndex] = swapped
    const payload: ReorderWorkoutPlanExerciseRequest = {
      structureNodeId: selectedSession.id,
      exercises: next.map((exercise, orderIndex) => ({ planExerciseId: exercise.id, orderIndex })),
    }
    setSaving(true)
    try {
      await reorderPlanExercises(planId, payload)
      await refreshPlan()
    } catch (error) { toast.error(getApiErrorMessage(error, 'Não foi possível reordenar os exercícios.')) }
    finally { setSaving(false) }
  }

  const togglePlanStatus = async () => {
    if (!selectedPlan || saving) return
    setSaving(true)
    try {
      if (selectedPlan.active) {
        await deactivatePlan(selectedPlan.id)
        await refreshPlan()
        toast.success('Programa desativado.')
        return
      }
      const validation = await validateWorkoutPlanForPublication(selectedPlan.id)
      if (!validation.valid) {
        toast.error(`Programa incompleto: ${validation.errors.slice(0, 2).join(' ')}`)
        return
      }
      await activatePlan(selectedPlan.id)
      await refreshPlan()
      toast.success('Programa validado e publicado.')
    } catch (error) { toast.error(getApiErrorMessage(error, 'Não foi possível alterar o status do programa.')) }
    finally { setSaving(false) }
  }

  const updateProgression = (weekNumber: number, patch: Partial<WorkoutProgressionRule>) => {
    setProgressionRules(current => {
      const existing = current.find(rule => rule.weekNumber === weekNumber) ?? {
        id: '', workoutPlanExerciseId: selectedExerciseId ?? '', weekNumber, targetLoadKg: null, minReps: null, maxReps: null,
        targetRpe: null, targetRir: null, progressionValue: null, progressionStrategy: 'NONE' as ProgressionStrategy, notes: null,
      }
      return [...current.filter(rule => rule.weekNumber !== weekNumber), { ...existing, ...patch, weekNumber }].sort((a, b) => a.weekNumber - b.weekNumber)
    })
  }

  const saveProgression = async (weekNumber: number) => {
    if (!selectedExercise) return
    const rule = progressionByWeek.get(weekNumber)
    if (!rule) return
    if (rule.minReps != null && rule.maxReps != null && rule.minReps > rule.maxReps) {
      toast.error('A repetição mínima não pode ser maior que a máxima.')
      return
    }
    setProgressionSaving(true)
    try {
      const saved = await upsertWorkoutProgressionRule(selectedExercise.id, {
        weekNumber, targetLoadKg: rule.targetLoadKg ?? undefined, minReps: rule.minReps ?? undefined, maxReps: rule.maxReps ?? undefined,
        targetRpe: rule.targetRpe ?? undefined, targetRir: rule.targetRir ?? undefined, progressionValue: rule.progressionValue ?? undefined,
        progressionStrategy: rule.progressionStrategy, notes: rule.notes ?? undefined,
      })
      setProgressionRules(current => [...current.filter(item => item.weekNumber !== weekNumber), saved].sort((a, b) => a.weekNumber - b.weekNumber))
      toast.success('Progressão da semana salva.')
    } catch (error) { toast.error(getApiErrorMessage(error, 'Não foi possível salvar a progressão.')) }
    finally { setProgressionSaving(false) }
  }

  const removeProgression = async (weekNumber: number) => {
    if (!selectedExercise || !progressionByWeek.get(weekNumber)?.id) return
    setProgressionSaving(true)
    try {
      await deleteWorkoutProgressionRule(selectedExercise.id, weekNumber)
      setProgressionRules(current => current.filter(rule => rule.weekNumber !== weekNumber))
      toast.success('Progressão removida.')
    } catch (error) { toast.error(getApiErrorMessage(error, 'Não foi possível remover a progressão.')) }
    finally { setProgressionSaving(false) }
  }

  const duplicatePlan = async () => {
    if (!selectedPlan || saving) return
    const requestedName = window.prompt('Nome do novo programa:', `${selectedPlan.name} (cópia)`)
    if (requestedName === null) return
    const name = requestedName.trim()
    if (!name) return toast.error('Informe um nome para a cópia.')
    setSaving(true)
    try {
      const copy = await duplicateWorkoutPlan(selectedPlan.id, name)
      setPlans(current => [...current, copy])
      setPlanId(copy.id)
      toast.success('Programa duplicado com sucesso.')
    } catch (error) { toast.error(getApiErrorMessage(error, 'Não foi possível duplicar o programa.')) }
    finally { setSaving(false) }
  }

  const renderNode = (node: WorkoutPlanNodeResponse, siblings: WorkoutPlanNodeResponse[], depth = 0) => {
    const isOpen = expanded.has(node.id)
    const isSession = node.nodeType === 'SESSION'
    const siblingIndex = siblings.findIndex(item => item.id === node.id)
    return <div key={node.id} className="space-y-2">
      <div className={`flex items-center gap-2 rounded-xl border bg-card px-3 py-2.5 ${selectedSessionId === node.id ? 'border-emerald-500 ring-1 ring-emerald-500/20' : 'border-border'}`} style={{ marginLeft: depth * 24 }}>
        <button type="button" onClick={() => setExpanded(current => { const next = new Set(current); if (next.has(node.id)) next.delete(node.id); else next.add(node.id); return next })} className="rounded-lg p-1 text-muted-foreground hover:bg-muted" aria-label={isOpen ? 'Recolher' : 'Expandir'}>{node.children.length ? (isOpen ? <ChevronDown className="h-4 w-4" /> : <ChevronRight className="h-4 w-4" />) : <span className="block h-4 w-4" />}</button>
        <button type="button" onClick={() => isSession && setSelectedSessionId(node.id)} className="min-w-0 flex-1 text-left"><p className="text-xs font-semibold uppercase tracking-wide text-emerald-600">{labels[node.nodeType]}</p><p className="font-semibold text-foreground">{node.name}</p><p className="text-xs text-muted-foreground">Ordem {node.orderIndex}{node.weekNumber ? ` • Semana ${node.weekNumber}` : ''}{node.sessionNumber ? ` • Sessão ${node.sessionNumber}` : ''}</p></button>
        {!previewMode && <div className="flex shrink-0 items-center gap-1">
          <button type="button" onClick={() => void moveNode(node, siblings, -1)} disabled={siblingIndex <= 0 || saving} className="rounded-lg p-2 text-muted-foreground hover:bg-muted disabled:opacity-30" title="Mover para cima"><ArrowUp className="h-4 w-4" /></button>
          <button type="button" onClick={() => void moveNode(node, siblings, 1)} disabled={siblingIndex < 0 || siblingIndex >= siblings.length - 1 || saving} className="rounded-lg p-2 text-muted-foreground hover:bg-muted disabled:opacity-30" title="Mover para baixo"><ArrowDown className="h-4 w-4" /></button>
          <button type="button" onClick={() => startEditNode(node)} disabled={saving} className="rounded-lg p-2 text-muted-foreground hover:bg-emerald-50 hover:text-emerald-600" title="Editar"><Pencil className="h-4 w-4" /></button>
          <button type="button" onClick={() => void duplicateNode(node)} disabled={saving} className="rounded-lg p-2 text-muted-foreground hover:bg-muted" title="Duplicar"><Copy className="h-4 w-4" /></button>
          {isSession && <button type="button" onClick={() => setSelectedSessionId(node.id)} className="rounded-lg border border-border p-2 text-muted-foreground hover:bg-emerald-50 hover:text-emerald-600" title="Selecionar sessão"><Dumbbell className="h-4 w-4" /></button>}
          <button type="button" onClick={() => void removeNode(node)} disabled={saving} className="rounded-lg p-2 text-muted-foreground hover:bg-destructive/10 hover:text-destructive disabled:opacity-50" aria-label="Remover"><Trash2 className="h-4 w-4" /></button>
        </div>}
      </div>
      {isOpen && node.children.map(child => renderNode(child, node.children, depth + 1))}
    </div>
  }

  return <div className="space-y-6">
    <header className="rounded-3xl bg-gradient-to-br from-emerald-600 to-emerald-700 p-6 text-white shadow-lg md:p-8"><div className="flex flex-wrap items-start justify-between gap-4"><div><p className="text-xs font-bold uppercase tracking-[0.18em] text-emerald-100">Prescrição 2.0</p><h1 className="mt-2 text-2xl font-bold md:text-3xl">Builder profissional de programas</h1><p className="mt-2 max-w-3xl text-sm text-emerald-50">Mesociclo → semanas → sessões → exercícios → progressão. Uma única estrutura para prescrição, execução e análise.</p></div>{selectedPlan && <div className="flex flex-wrap gap-2"><button type="button" onClick={() => setPreviewMode(current => !current)} className="inline-flex h-10 items-center gap-2 rounded-xl border border-white/30 bg-white/10 px-3 text-sm font-semibold backdrop-blur">{previewMode ? 'Editar programa' : 'Prévia'}</button><button type="button" onClick={() => void togglePlanStatus()} disabled={saving} className="inline-flex h-10 items-center gap-2 rounded-xl bg-white px-3 text-sm font-semibold text-emerald-700 disabled:opacity-60">{selectedPlan.active ? 'Desativar' : 'Publicar programa'}</button></div>}</div></header>

    <section className="rounded-2xl border border-border bg-card p-5 shadow-soft"><div className="flex flex-col gap-3 md:flex-row md:items-end"><label className="flex-1 text-sm font-medium">Programa<select value={planId} onChange={event => setPlanId(event.target.value)} disabled={loading || saving} className="mt-1 h-11 w-full rounded-xl border border-border bg-background px-3 text-sm">{plans.length === 0 ? <option value="">Nenhum programa</option> : plans.map(plan => <option key={plan.id} value={plan.id}>{plan.name}</option>)}</select></label><button type="button" onClick={() => void refreshPlan()} disabled={saving} className="inline-flex h-11 items-center justify-center gap-2 rounded-xl border border-border px-4 text-sm font-semibold hover:bg-muted disabled:opacity-50"><RefreshCw className="h-4 w-4" />Atualizar</button><button type="button" onClick={() => void duplicatePlan()} disabled={!selectedPlan || saving} className="inline-flex h-11 items-center justify-center gap-2 rounded-xl border border-border px-4 text-sm font-semibold hover:bg-muted disabled:opacity-50"><Copy className="h-4 w-4" />Duplicar programa</button></div>{selectedPlan && <p className="mt-3 text-xs text-muted-foreground">{selectedPlan.durationWeeks} semanas • {selectedPlan.sessionsPerWeek} sessões/semana • {selectedPlan.exercises.length} exercícios prescritos</p>}</section>

    {!previewMode && editingNode && <section className="rounded-2xl border border-emerald-200 bg-card p-5 shadow-soft"><div className="flex items-center justify-between gap-3"><div><p className="text-xs font-bold uppercase tracking-wider text-emerald-600">Editar estrutura</p><h2 className="mt-1 font-bold">{labels[editingNode.nodeType]}</h2></div><button type="button" onClick={() => setEditingNode(null)} disabled={saving} className="text-sm text-muted-foreground hover:text-foreground">Cancelar</button></div><div className="mt-4 grid gap-3 md:grid-cols-2"><label className="text-sm font-medium">Nome<input value={editingNode.name} onChange={event => setEditingNode(current => current ? { ...current, name: event.target.value } : current)} className="mt-1 h-10 w-full rounded-xl border border-border bg-background px-3 text-sm" /></label><label className="text-sm font-medium">Ordem<input type="number" min={0} value={editingNode.orderIndex} onChange={event => setEditingNode(current => current ? { ...current, orderIndex: Number(event.target.value) } : current)} className="mt-1 h-10 w-full rounded-xl border border-border bg-background px-3 text-sm" /></label><label className="text-sm font-medium md:col-span-2">Descrição<textarea value={editingNode.description ?? ''} onChange={event => setEditingNode(current => current ? { ...current, description: event.target.value } : current)} className="mt-1 min-h-20 w-full rounded-xl border border-border bg-background px-3 py-2 text-sm" /></label></div><button type="button" onClick={() => void saveNode()} disabled={saving || !editingNode.name.trim()} className="mt-3 inline-flex h-10 items-center gap-2 rounded-xl bg-emerald-600 px-4 text-sm font-semibold text-white disabled:opacity-50"><Pencil className="h-4 w-4" />{saving ? 'Salvando...' : 'Salvar estrutura'}</button></section>}

    <div className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_380px]">
      <section className="rounded-2xl border border-border bg-card p-5 shadow-soft"><div className="mb-4 flex items-center gap-3"><div className="rounded-xl bg-emerald-50 p-2 text-emerald-600"><Layers3 className="h-5 w-5" /></div><div><h2 className="font-bold">Estrutura</h2><p className="text-xs text-muted-foreground">Programa → Mesociclo → Semana → Sessão</p></div></div>{tree.length ? <div className="space-y-2">{tree.map(node => renderNode(node, tree))}</div> : <div className="rounded-xl border border-dashed border-border p-8 text-center text-sm text-muted-foreground">Nenhuma estrutura criada neste programa.</div>}</section>

      <div className="space-y-4">
        {!previewMode && <section className="rounded-2xl border border-border bg-card p-5 shadow-soft"><h2 className="font-bold">Adicionar etapa</h2><div className="mt-4 space-y-3"><label className="block text-sm font-medium">Tipo<select value={form.nodeType} onChange={event => setForm(current => ({ ...current, nodeType: event.target.value as CreateWorkoutPlanNodeRequest['nodeType'] }))} className="mt-1 h-10 w-full rounded-xl border border-border bg-background px-3 text-sm"><option value="MESOCYCLE">Mesociclo</option><option value="WEEK">Semana</option><option value="SESSION">Sessão</option></select></label>{form.nodeType !== 'MESOCYCLE' && <label className="block text-sm font-medium">Pertence a<select value={parentId} onChange={event => setParentId(event.target.value)} className="mt-1 h-10 w-full rounded-xl border border-border bg-background px-3 text-sm">{availableParents.length ? availableParents.map(node => <option key={node.id} value={node.id}>{labels[node.nodeType]} • {node.name}</option>) : <option value="">Nenhum pai disponível</option>}</select></label>}<input value={form.name} onChange={event => setForm(current => ({ ...current, name: event.target.value }))} placeholder="Nome da etapa" className="h-10 w-full rounded-xl border border-border bg-background px-3 text-sm" /><textarea value={form.description} onChange={event => setForm(current => ({ ...current, description: event.target.value }))} placeholder="Descrição opcional" className="min-h-20 w-full rounded-xl border border-border bg-background px-3 py-2 text-sm" /><button type="button" onClick={() => void addNode()} disabled={saving || !planId || !form.name.trim() || (form.nodeType !== 'MESOCYCLE' && !parentId)} className="inline-flex h-10 w-full items-center justify-center gap-2 rounded-xl bg-emerald-600 px-4 text-sm font-semibold text-white disabled:opacity-50"><Plus className="h-4 w-4" />{saving ? 'Salvando...' : `Adicionar ${labels[form.nodeType]}`}</button></div></section>}

        {selectedSession && selectedPlan && <section className="rounded-2xl border border-emerald-200 bg-card p-5 shadow-soft"><div className="flex items-start justify-between gap-3"><div><p className="text-xs font-bold uppercase tracking-wider text-emerald-600">Sessão selecionada</p><h2 className="mt-1 font-bold">{selectedSession.name}</h2><p className="text-xs text-muted-foreground">{sessionExercises.length} exercícios nesta sessão</p></div>{!previewMode && <button type="button" onClick={() => setIsAddExerciseOpen(true)} disabled={saving} className="inline-flex h-9 items-center gap-2 rounded-xl bg-emerald-600 px-3 text-xs font-semibold text-white disabled:opacity-50"><Plus className="h-4 w-4" />Adicionar exercício</button>}</div>
          {sessionExercises.length ? <div className="mt-4 space-y-2">{sessionExercises.map((ex, index) => <div key={ex.id} className="rounded-xl border border-border bg-muted/30 p-3"><div className="flex items-start gap-2"><div className="min-w-0 flex-1"><p className="text-sm font-semibold">{index + 1}. {ex.exercise.name}</p><p className="mt-1 text-xs text-muted-foreground">{ex.sets ?? '—'} séries • {ex.minReps != null && ex.maxReps != null ? `${ex.minReps}–${ex.maxReps}` : ex.reps ?? '—'} reps{ex.targetLoadKg != null ? ` • ${ex.targetLoadKg} kg` : ''}{ex.targetRpe != null ? ` • RPE ${ex.targetRpe}` : ''}{ex.targetRir != null ? ` • RIR ${ex.targetRir}` : ''}</p></div>{!previewMode && <div className="flex shrink-0 items-center gap-1"><button type="button" onClick={() => void moveExercise(index, -1)} disabled={index === 0 || saving} className="rounded-lg p-1.5 text-muted-foreground hover:bg-muted disabled:opacity-30" title="Mover para cima"><ArrowUp className="h-4 w-4" /></button><button type="button" onClick={() => void moveExercise(index, 1)} disabled={index === sessionExercises.length - 1 || saving} className="rounded-lg p-1.5 text-muted-foreground hover:bg-muted disabled:opacity-30" title="Mover para baixo"><ArrowDown className="h-4 w-4" /></button><button type="button" onClick={() => setEditingExercise(ex)} disabled={saving} className="rounded-lg p-1.5 text-muted-foreground hover:bg-emerald-50 hover:text-emerald-600" title="Editar prescrição"><Pencil className="h-4 w-4" /></button><button type="button" onClick={() => void removeExercise(ex.id, selectedSession.id)} disabled={saving} className="rounded-lg p-1.5 text-muted-foreground hover:bg-destructive/10 hover:text-destructive" title="Remover"><Trash2 className="h-4 w-4" /></button></div>}</div></div>)} </div> : <div className="mt-4 rounded-xl border border-dashed border-border p-6 text-center text-xs text-muted-foreground">Nenhum exercício prescrito nesta sessão.</div>}
        </section>}
        {selectedSession && selectedPlan && <section className="rounded-2xl border border-border bg-card p-5 shadow-soft"><div className="flex items-start justify-between gap-3"><div><p className="text-xs font-bold uppercase tracking-wider text-emerald-600">Progressão semanal</p><h2 className="mt-1 font-bold">{selectedExercise ? selectedExercise.exercise.name : 'Selecione um exercício'}</h2><p className="text-xs text-muted-foreground">Ajustes por semana sobre a prescrição base, sem alterar o histórico de execução.</p></div><BarChart3 className="h-5 w-5 text-emerald-600" /></div>{sessionExercises.length ? <><select value={selectedExerciseId ?? ''} onChange={event => setSelectedExerciseId(event.target.value || null)} className="mt-4 h-10 w-full rounded-xl border border-border bg-background px-3 text-sm">{sessionExercises.map(exercise => <option key={exercise.id} value={exercise.id}>{exercise.exercise.name}</option>)}</select><div className="mt-4 space-y-3">{Array.from({ length: durationWeeks }, (_, index) => index + 1).map(week => { const rule = progressionByWeek.get(week) ?? { id: '', workoutPlanExerciseId: selectedExerciseId ?? '', weekNumber: week, targetLoadKg: null, minReps: null, maxReps: null, targetRpe: null, targetRir: null, progressionValue: null, progressionStrategy: 'NONE' as ProgressionStrategy, notes: null }; return <div key={week} className="rounded-xl border border-border p-3"><div className="mb-2 flex items-center justify-between gap-2"><div><p className="text-sm font-semibold">Semana {week}</p><p className="text-[11px] text-muted-foreground">{rule.id ? 'Override configurado' : 'Usa a prescrição base'}</p></div><div className="flex items-center gap-1">{rule.id && <button type="button" onClick={() => void removeProgression(week)} disabled={progressionSaving} title="Remover progressão" className="rounded-lg p-2 text-muted-foreground hover:bg-destructive/10 hover:text-destructive"><Trash2 className="h-4 w-4" /></button>}<button type="button" onClick={() => void saveProgression(week)} disabled={progressionSaving} title="Salvar progressão" className="rounded-lg bg-emerald-600 p-2 text-white disabled:opacity-50"><Save className="h-4 w-4" /></button></div></div><div className="grid grid-cols-2 gap-2"><input aria-label={`Carga da semana ${week}`} type="number" min="0" step="0.5" placeholder="Carga kg" value={rule.targetLoadKg ?? ''} onChange={event => updateProgression(week, { targetLoadKg: event.target.value === '' ? null : Number(event.target.value) })} className="h-9 rounded-lg border border-border bg-background px-2 text-xs" /><select aria-label={`Estratégia da semana ${week}`} value={rule.progressionStrategy} onChange={event => updateProgression(week, { progressionStrategy: event.target.value as ProgressionStrategy })} className="h-9 rounded-lg border border-border bg-background px-2 text-xs"><option value="NONE">Sem estratégia</option><option value="ADD_LOAD">Aumentar carga</option><option value="ADD_REPS">Aumentar repetições</option><option value="DOUBLE_PROGRESSION">Dupla progressão</option><option value="PERCENT_LOAD">Percentual de carga</option><option value="RPE_AUTOREGULATION">Autoregulação por RPE</option></select><input aria-label={`Repetições mínimas da semana ${week}`} type="number" min="1" placeholder="Reps mín." value={rule.minReps ?? ''} onChange={event => updateProgression(week, { minReps: event.target.value === '' ? null : Number(event.target.value) })} className="h-9 rounded-lg border border-border bg-background px-2 text-xs" /><input aria-label={`Repetições máximas da semana ${week}`} type="number" min="1" placeholder="Reps máx." value={rule.maxReps ?? ''} onChange={event => updateProgression(week, { maxReps: event.target.value === '' ? null : Number(event.target.value) })} className="h-9 rounded-lg border border-border bg-background px-2 text-xs" /><input aria-label={`RPE da semana ${week}`} type="number" min="0" max="10" step="0.5" placeholder="RPE" value={rule.targetRpe ?? ''} onChange={event => updateProgression(week, { targetRpe: event.target.value === '' ? null : Number(event.target.value) })} className="h-9 rounded-lg border border-border bg-background px-2 text-xs" /><input aria-label={`RIR da semana ${week}`} type="number" min="0" placeholder="RIR" value={rule.targetRir ?? ''} onChange={event => updateProgression(week, { targetRir: event.target.value === '' ? null : Number(event.target.value) })} className="h-9 rounded-lg border border-border bg-background px-2 text-xs" /></div></div>})}</div></> : <div className="mt-4 rounded-xl border border-dashed border-border p-6 text-center text-xs text-muted-foreground">Adicione exercícios à sessão para configurar a progressão.</div>}</section>}
      </div>
    </div>

    {selectedPlan && selectedSession && <AddExerciseModal isOpen={isAddExerciseOpen} onClose={() => setIsAddExerciseOpen(false)} plan={selectedPlan} structureNodeId={selectedSession.id} defaultDayNumber={selectedSession.sessionNumber ?? 1} defaultOrderIndex={sessionExercises.length} onAdded={async () => { setIsAddExerciseOpen(false); await refreshPlan() }} />}
    {selectedPlan && editingExercise && <EditPlanExerciseModal isOpen={true} onClose={() => setEditingExercise(null)} planId={selectedPlan.id} exercise={editingExercise} onSaved={() => refreshPlan()} />}
  </div>
}
