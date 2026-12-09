import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { ArrowDown, ArrowUp, ChevronDown, ChevronRight, Copy, Pencil, Plus, Trash2 } from 'lucide-react'
import { Button } from '../components/ui/button'
import { Input } from '../components/ui/input'
import { createPlanStructureNode, deletePlanStructureNode, duplicatePlanStructureNode, getPlanStructure, reorderPlanStructureNodes, updatePlanStructureNode } from '../services/workout-plan-structure.service'
import type { CreateWorkoutPlanNodeRequest, WorkoutPlanNodeResponse, WorkoutPlanNodeType } from '../types/workout.types'
import { getApiErrorMessage } from '../utils/errorHandler'
import toast from '../utils/toast'

type NodeFormState = { nodeType: WorkoutPlanNodeType; parentId: string; name: string; description: string; orderIndex: string; weekNumber: string; sessionNumber: string }
const EMPTY_FORM: NodeFormState = { nodeType: 'MESOCYCLE', parentId: '', name: '', description: '', orderIndex: '0', weekNumber: '', sessionNumber: '' }

export default function WorkoutStructureEditor() {
  const { planId = '' } = useParams()
  const navigate = useNavigate()
  const [tree, setTree] = useState<WorkoutPlanNodeResponse[]>([])
  const [allNodes, setAllNodes] = useState<WorkoutPlanNodeResponse[]>([])
  const [expanded, setExpanded] = useState<Set<string>>(new Set())
  const [form, setForm] = useState<NodeFormState>(EMPTY_FORM)
  const [editingId, setEditingId] = useState<string | null>(null)
  const [saving, setSaving] = useState(false)

  const refresh = async () => {
    const roots = await getPlanStructure(planId)
    const flat: WorkoutPlanNodeResponse[] = []
    const visit = (nodes: WorkoutPlanNodeResponse[]) => nodes.forEach(node => { flat.push(node); visit(node.children ?? []) })
    visit(roots)
    setTree(roots)
    setAllNodes(flat)
  }

  useEffect(() => {
    if (planId) refresh().catch(error => toast.error(getApiErrorMessage(error, 'Não foi possível carregar a estrutura.')))
  }, [planId])

  const parentOptions = useMemo(() => allNodes.filter(node => node.nodeType !== 'SESSION'), [allNodes])
  const resetForm = () => { setForm(EMPTY_FORM); setEditingId(null) }

  const startEdit = (node: WorkoutPlanNodeResponse) => {
    setForm({ nodeType: node.nodeType, parentId: node.parentId ?? '', name: node.name, description: node.description ?? '', orderIndex: String(node.orderIndex), weekNumber: node.weekNumber == null ? '' : String(node.weekNumber), sessionNumber: node.sessionNumber == null ? '' : String(node.sessionNumber) })
    setEditingId(node.id)
  }

  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!form.name.trim()) return toast.error('Informe o nome da etapa.')
    if (!planId || saving) return
    const payload: CreateWorkoutPlanNodeRequest = {
      nodeType: form.nodeType,
      parentId: form.parentId || undefined,
      name: form.name.trim(),
      description: form.description.trim() || undefined,
      orderIndex: Number(form.orderIndex) || 0,
      weekNumber: form.weekNumber ? Number(form.weekNumber) : undefined,
      sessionNumber: form.sessionNumber ? Number(form.sessionNumber) : undefined,
    }
    setSaving(true)
    try {
      const wasEditing = Boolean(editingId)
      if (editingId) await updatePlanStructureNode(planId, editingId, payload)
      else await createPlanStructureNode(planId, payload)
      await refresh()
      resetForm()
      toast.success(wasEditing ? 'Etapa atualizada.' : 'Etapa criada.')
    } catch (error) {
      toast.error(getApiErrorMessage(error, 'Não foi possível salvar a etapa.'))
    } finally { setSaving(false) }
  }

  const duplicate = async (node: WorkoutPlanNodeResponse) => {
    if (saving) return
    setSaving(true)
    try { await duplicatePlanStructureNode(planId, node.id); await refresh(); toast.success('Etapa duplicada.') }
    catch (error) { toast.error(getApiErrorMessage(error, 'Não foi possível duplicar a etapa.')) }
    finally { setSaving(false) }
  }

  const remove = async (node: WorkoutPlanNodeResponse) => {
    if (saving || !window.confirm(`Remover "${node.name}" e sua estrutura vinculada?`)) return
    setSaving(true)
    try { await deletePlanStructureNode(planId, node.id); await refresh(); if (editingId === node.id) resetForm(); toast.success('Etapa removida.') }
    catch (error) { toast.error(getApiErrorMessage(error, 'Não foi possível remover a etapa.')) }
    finally { setSaving(false) }
  }

  const moveNode = async (node: WorkoutPlanNodeResponse, direction: -1 | 1) => {
    const siblings = node.parentId ? allNodes.find(item => item.id === node.parentId)?.children ?? [] : tree
    const index = siblings.findIndex(item => item.id === node.id)
    const target = index + direction
    if (index < 0 || target < 0 || target >= siblings.length || saving) return
    const next = [...siblings]
    const swapped = next[index]
    next[index] = next[target]
    next[target] = swapped
    setSaving(true)
    try {
      await reorderPlanStructureNodes(planId, node.parentId, { parentId: node.parentId, nodes: next.map((item, orderIndex) => ({ nodeId: item.id, orderIndex })) })
      await refresh()
    } catch (error) { toast.error(getApiErrorMessage(error, 'Não foi possível reordenar a estrutura.')) }
    finally { setSaving(false) }
  }

  const renderNode = (node: WorkoutPlanNodeResponse, depth = 0) => {
    const siblings = node.parentId ? allNodes.find(item => item.id === node.parentId)?.children ?? [] : tree
    const index = siblings.findIndex(item => item.id === node.id)
    const isOpen = expanded.has(node.id)
    return <div key={node.id} className="space-y-2">
      <div className="flex items-center gap-2 rounded-xl border border-border bg-card px-3 py-2.5" style={{ marginLeft: depth * 24 }}>
        <button type="button" onClick={() => setExpanded(current => { const next = new Set(current); if (next.has(node.id)) next.delete(node.id); else next.add(node.id); return next })} className="text-muted-foreground">{node.children?.length ? (isOpen ? <ChevronDown className="h-4 w-4" /> : <ChevronRight className="h-4 w-4" />) : <span className="block w-4" />}</button>
        <button type="button" onClick={() => startEdit(node)} className="min-w-0 flex-1 text-left"><p className="truncate text-sm font-semibold">{node.name}</p><p className="text-xs text-muted-foreground">{node.nodeType}{node.weekNumber != null ? ` • Semana ${node.weekNumber}` : ''}{node.sessionNumber != null ? ` • Sessão ${node.sessionNumber}` : ''}</p></button>
        <Button variant="ghost" size="icon" onClick={() => moveNode(node, -1)} disabled={index <= 0 || saving} title="Subir"><ArrowUp className="h-4 w-4" /></Button>
        <Button variant="ghost" size="icon" onClick={() => moveNode(node, 1)} disabled={index < 0 || index >= siblings.length - 1 || saving} title="Descer"><ArrowDown className="h-4 w-4" /></Button>
        <Button variant="ghost" size="icon" onClick={() => startEdit(node)} disabled={saving} title="Editar"><Pencil className="h-4 w-4" /></Button>
        <Button variant="ghost" size="icon" onClick={() => duplicate(node)} disabled={saving} title="Duplicar"><Copy className="h-4 w-4" /></Button>
        <Button variant="ghost" size="icon" onClick={() => remove(node)} disabled={saving} title="Excluir"><Trash2 className="h-4 w-4" /></Button>
      </div>
      {isOpen && node.children?.map(child => renderNode(child, depth + 1))}
    </div>
  }

  return <main className="space-y-6 p-4 md:p-6">
    <div className="flex flex-wrap items-center justify-between gap-3"><div><p className="text-xs font-semibold uppercase tracking-wider text-emerald-600">Prescrição 2.0</p><h1 className="text-2xl font-bold">Estrutura do programa</h1><p className="text-sm text-muted-foreground">Mesociclos, semanas e sessões em uma única hierarquia.</p></div><Button variant="ghost" onClick={() => navigate(-1)}>Voltar</Button></div>
    <div className="grid gap-6 lg:grid-cols-[1.3fr_.7fr]">
      <section className="space-y-3">{tree.length ? tree.map(node => renderNode(node)) : <div className="rounded-2xl border border-dashed border-border p-8 text-center text-sm text-muted-foreground">Nenhuma etapa criada.</div>}</section>
      <form onSubmit={submit} className="space-y-4 rounded-2xl border border-border bg-card p-5">
        <div className="flex items-center justify-between"><div><p className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">{editingId ? 'Editar' : 'Nova etapa'}</p><h2 className="text-lg font-semibold">Estrutura</h2></div>{editingId && <Button type="button" variant="ghost" size="sm" onClick={resetForm}>Cancelar edição</Button>}</div>
        <label className="space-y-1.5 block"><span className="text-xs">Tipo</span><select value={form.nodeType} onChange={event => setForm(current => ({ ...current, nodeType: event.target.value as WorkoutPlanNodeType }))} className="h-10 w-full rounded-xl border border-border bg-background px-3 text-sm"><option value="MESOCYCLE">Mesociclo</option><option value="WEEK">Semana</option><option value="SESSION">Sessão</option></select></label>
        <label className="space-y-1.5 block"><span className="text-xs">Pai</span><select value={form.parentId} onChange={event => setForm(current => ({ ...current, parentId: event.target.value }))} className="h-10 w-full rounded-xl border border-border bg-background px-3 text-sm"><option value="">Raiz</option>{parentOptions.filter(option => option.id !== editingId).map(option => <option key={option.id} value={option.id}>{option.name}</option>)}</select></label>
        <label className="space-y-1.5 block"><span className="text-xs">Nome *</span><Input value={form.name} onChange={event => setForm(current => ({ ...current, name: event.target.value }))} /></label>
        <label className="space-y-1.5 block"><span className="text-xs">Descrição</span><textarea value={form.description} onChange={event => setForm(current => ({ ...current, description: event.target.value }))} className="min-h-[80px] w-full rounded-xl border border-border bg-background px-3 py-2 text-sm" /></label>
        <div className="grid grid-cols-3 gap-3"><label className="space-y-1.5"><span className="text-xs">Ordem</span><Input type="number" min={0} value={form.orderIndex} onChange={event => setForm(current => ({ ...current, orderIndex: event.target.value }))} /></label><label className="space-y-1.5"><span className="text-xs">Semana</span><Input type="number" min={1} value={form.weekNumber} onChange={event => setForm(current => ({ ...current, weekNumber: event.target.value }))} /></label><label className="space-y-1.5"><span className="text-xs">Sessão</span><Input type="number" min={1} value={form.sessionNumber} onChange={event => setForm(current => ({ ...current, sessionNumber: event.target.value }))} /></label></div>
        <div className="flex justify-end gap-2"><Button type="button" variant="ghost" onClick={resetForm}>Limpar</Button><Button type="submit" disabled={saving}>{editingId ? 'Salvar alterações' : <><Plus className="mr-2 h-4 w-4" />Criar etapa</>}</Button></div>
      </form>
    </div>
  </main>
}
