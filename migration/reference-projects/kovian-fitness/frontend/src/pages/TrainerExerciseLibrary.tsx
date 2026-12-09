import { useCallback, useEffect, useState } from 'react'
import { Dumbbell, Pencil, Plus, Search, Power, PowerOff, GitBranch, X } from 'lucide-react'
import { Button } from '../components/ui/button'
import { Input } from '../components/ui/input'
import { getApiErrorMessage } from '../utils/errorHandler'
import toast from '../utils/toast'
import { createExercise, deactivateExercise, getMyExercises, activateExercise, updateExercise, getExerciseSubstitutions, createExerciseRelationship, type CreateExerciseRequest, type ExerciseCategory, type ExerciseResponse, type MuscleGroup, type ExerciseRelationshipResponse } from '../services/workout.service'

const categories: ExerciseCategory[] = ['STRENGTH','CARDIO','FLEXIBILITY','BALANCE','PLYOMETRIC','OLYMPIC_LIFTING','POWERLIFTING','CALISTHENICS','STRETCHING','YOGA','PILATES']
const muscles: MuscleGroup[] = ['CHEST','BACK','SHOULDERS','BICEPS','TRICEPS','FOREARMS','CORE','ABS','OBLIQUES','LOWER_BACK','QUADS','HAMSTRINGS','GLUTES','CALVES','FULL_BODY']
const initialForm: CreateExerciseRequest = { name:'', description:'', category:'STRENGTH', primaryMuscleGroup:'FULL_BODY', secondaryMuscleGroups:[], instructions:'' }

export default function TrainerExerciseLibrary() {
  const [items,setItems] = useState<ExerciseResponse[]>([])
  const [search,setSearch] = useState('')
  const [loading,setLoading] = useState(true)
  const [open,setOpen] = useState(false)
  const [editing,setEditing] = useState<ExerciseResponse | null>(null)
  const [form,setForm] = useState<CreateExerciseRequest>(initialForm)
  const [saving,setSaving] = useState(false)
  const [relationsFor,setRelationsFor] = useState<ExerciseResponse|null>(null)
  const [substitutions,setSubstitutions] = useState<ExerciseRelationshipResponse[]>([])
  const [relationTarget,setRelationTarget] = useState('')
  const [relationReason,setRelationReason] = useState('')
  const [relationSaving,setRelationSaving] = useState(false)

  const load = useCallback(async () => {
    setLoading(true)
    try { setItems((await getMyExercises(0,100,search.trim() || undefined)).content) }
    catch (error) { toast.error(getApiErrorMessage(error,'Não foi possível carregar sua biblioteca.')) }
    finally { setLoading(false) }
  },[search])
  useEffect(()=>{ void load() },[load])

  const startCreate = () => { setEditing(null); setForm(initialForm); setOpen(true) }
  const startEdit = (item: ExerciseResponse) => { setEditing(item); setForm({name:item.name,description:item.description,category:item.category,primaryMuscleGroup:item.primaryMuscleGroup,secondaryMuscleGroups:item.secondaryMuscleGroups,instructions:item.instructions ?? '',videoUrl:item.videoUrl ?? undefined,imageUrl:item.imageUrl ?? undefined}); setOpen(true) }
  const save = async (event: React.FormEvent) => {
    event.preventDefault(); setSaving(true)
    try { if(editing) await updateExercise(editing.id,form); else await createExercise(form); toast.success(editing?'Exercício atualizado.':'Exercício criado.'); setOpen(false); await load() }
    catch(error){ toast.error(getApiErrorMessage(error,'Não foi possível salvar o exercício.')) }
    finally { setSaving(false) }
  }
  const openRelations = async (item:ExerciseResponse) => { setRelationsFor(item); setRelationTarget(''); setRelationReason(''); try { setSubstitutions(await getExerciseSubstitutions(item.id)) } catch(error) { toast.error(getApiErrorMessage(error,'Não foi possível carregar as substituições.')) } }
  const addSubstitution = async () => { if(!relationsFor || !relationTarget) return; setRelationSaving(true); try { await createExerciseRelationship(relationsFor.id,{targetExerciseId:relationTarget,relationshipType:'SUBSTITUTE',reason:relationReason.trim()||undefined,compatibilityScore:90}); setSubstitutions(await getExerciseSubstitutions(relationsFor.id)); setRelationTarget(''); setRelationReason(''); toast.success('Substituição adicionada.') } catch(error) { toast.error(getApiErrorMessage(error,'Não foi possível adicionar a substituição.')) } finally { setRelationSaving(false) } }

  const toggle = async (item: ExerciseResponse) => {
    try { if(item.active) await deactivateExercise(item.id); else await activateExercise(item.id); await load(); toast.success(item.active?'Exercício desativado.':'Exercício ativado.') }
    catch(error){ toast.error(getApiErrorMessage(error,'Não foi possível alterar o exercício.')) }
  }

  return <div className="space-y-6">
    <header className="rounded-3xl bg-gradient-to-br from-emerald-600 to-emerald-700 p-6 text-white shadow-lg md:p-8"><div className="flex flex-col gap-4 md:flex-row md:items-center md:justify-between"><div><p className="text-xs font-bold uppercase tracking-[0.18em] text-emerald-100">KOVIAN Fitness • Prescrição</p><h1 className="mt-2 text-2xl font-bold md:text-3xl">Minha biblioteca de exercícios</h1><p className="mt-2 max-w-2xl text-sm text-emerald-50">Crie e mantenha exercícios próprios para reutilizar nos seus programas.</p></div><Button onClick={startCreate} className="bg-white text-emerald-700 hover:bg-emerald-50"><Plus className="mr-2 h-4 w-4"/>Novo exercício</Button></div></header>
    <div className="flex gap-2"><Input value={search} onChange={e=>setSearch(e.target.value)} onKeyDown={e=>e.key==='Enter'&&void load()} placeholder="Buscar meus exercícios..."/><Button variant="outline" onClick={()=>void load()}><Search className="h-4 w-4"/></Button></div>
    {loading ? <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">{Array.from({length:6}).map((_,i)=><div key={i} className="h-40 animate-pulse rounded-2xl bg-muted"/>)}</div> : items.length ? <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">{items.map(item=><article key={item.id} className="rounded-2xl border border-border bg-card p-4 shadow-soft"><div className="flex items-start justify-between gap-3"><div className="flex gap-3"><div className="flex h-10 w-10 items-center justify-center rounded-xl bg-primary/10"><Dumbbell className="h-5 w-5 text-primary"/></div><div><h2 className="font-semibold">{item.name}</h2><p className="text-xs text-muted-foreground">{item.category} • {item.primaryMuscleGroup}</p></div></div><span className={`rounded-full px-2 py-1 text-xs ${item.active?'bg-emerald-100 text-emerald-700':'bg-muted text-muted-foreground'}`}>{item.active?'Ativo':'Inativo'}</span></div><p className="mt-3 line-clamp-2 text-sm text-muted-foreground">{item.description}</p><div className="mt-4 flex gap-2"><Button size="sm" variant="outline" onClick={()=>startEdit(item)}><Pencil className="mr-1 h-3.5 w-3.5"/>Editar</Button><Button size="sm" variant="outline" onClick={()=>void openRelations(item)}><GitBranch className="mr-1 h-3.5 w-3.5"/>Substituições</Button><Button size="sm" variant="outline" onClick={()=>void toggle(item)}>{item.active?<><PowerOff className="mr-1 h-3.5 w-3.5"/>Desativar</>:<><Power className="mr-1 h-3.5 w-3.5"/>Ativar</>}</Button></div></article>)}</div> : <div className="rounded-2xl border border-dashed border-border p-10 text-center text-sm text-muted-foreground">Você ainda não criou exercícios próprios.</div>}
    {open && <div className="fixed inset-0 z-50 flex items-center justify-center bg-background/70 px-4 py-6 backdrop-blur-sm"><form onSubmit={save} className="max-h-[calc(100vh-3rem)] w-full max-w-xl space-y-4 overflow-y-auto rounded-2xl border border-border bg-card p-6 shadow-soft-lg"><div className="flex items-center justify-between"><h2 className="text-xl font-bold">{editing?'Editar exercício':'Novo exercício'}</h2><button type="button" onClick={()=>setOpen(false)} className="text-muted-foreground">Fechar</button></div><Input required placeholder="Nome" value={form.name} onChange={e=>setForm({...form,name:e.target.value})}/><textarea required rows={3} placeholder="Descrição" value={form.description} onChange={e=>setForm({...form,description:e.target.value})} className="w-full rounded-xl border border-border bg-background px-3 py-2 text-sm"/><div className="grid gap-3 md:grid-cols-2"><select value={form.category} onChange={e=>setForm({...form,category:e.target.value as ExerciseCategory})} className="h-10 rounded-xl border border-border bg-background px-3 text-sm">{categories.map(v=><option key={v}>{v}</option>)}</select><select value={form.primaryMuscleGroup} onChange={e=>setForm({...form,primaryMuscleGroup:e.target.value as MuscleGroup})} className="h-10 rounded-xl border border-border bg-background px-3 text-sm">{muscles.map(v=><option key={v}>{v}</option>)}</select></div><div className="grid gap-3 md:grid-cols-2"><Input placeholder="Padrão de movimento (ex.: agachar)" value={form.movementPattern ?? ''} onChange={e=>setForm({...form,movementPattern:e.target.value})}/><Input placeholder="Tipo (ex.: força, cardio)" value={form.exerciseType ?? ''} onChange={e=>setForm({...form,exerciseType:e.target.value})}/></div><label className="flex items-center gap-2 text-sm"><input type="checkbox" checked={form.unilateral ?? false} onChange={e=>setForm({...form,unilateral:e.target.checked})}/> Exercício unilateral</label><Input placeholder="URL da imagem" value={form.imageUrl ?? ''} onChange={e=>setForm({...form,imageUrl:e.target.value})}/><Input placeholder="URL do vídeo" value={form.videoUrl ?? ''} onChange={e=>setForm({...form,videoUrl:e.target.value})}/><textarea rows={4} placeholder="Instruções de execução" value={form.instructions ?? ''} onChange={e=>setForm({...form,instructions:e.target.value})} className="w-full rounded-xl border border-border bg-background px-3 py-2 text-sm"/><div className="flex justify-end gap-2"><Button type="button" variant="ghost" onClick={()=>setOpen(false)}>Cancelar</Button><Button type="submit" disabled={saving}>{saving?'Salvando...':'Salvar exercício'}</Button></div></form></div>}
    {relationsFor && <div className="fixed inset-0 z-50 flex items-center justify-center bg-background/70 px-4 py-6 backdrop-blur-sm"><div className="w-full max-w-xl space-y-4 rounded-2xl border border-border bg-card p-6 shadow-soft-lg"><div className="flex items-center justify-between"><div><h2 className="text-xl font-bold">Substituições</h2><p className="text-sm text-muted-foreground">{relationsFor.name}</p></div><button onClick={()=>setRelationsFor(null)}><X className="h-5 w-5"/></button></div><div className="space-y-2">{substitutions.length?substitutions.map(s=><div key={s.id} className="rounded-xl border border-border p-3"><p className="font-medium">{s.targetExerciseName}</p>{s.reason&&<p className="text-xs text-muted-foreground">{s.reason}</p>}</div>):<p className="rounded-xl bg-muted p-4 text-sm text-muted-foreground">Nenhuma substituição cadastrada.</p>}</div><select value={relationTarget} onChange={e=>setRelationTarget(e.target.value)} className="h-10 w-full rounded-xl border border-border bg-background px-3 text-sm"><option value="">Escolher exercício da biblioteca</option>{items.filter(i=>i.id!==relationsFor.id&&i.active).map(i=><option key={i.id} value={i.id}>{i.name}</option>)}</select><Input placeholder="Motivo da substituição (opcional)" value={relationReason} onChange={e=>setRelationReason(e.target.value)}/><Button className="w-full" onClick={()=>void addSubstitution()} disabled={!relationTarget||relationSaving}>{relationSaving?'Salvando...':'Adicionar substituição'}</Button></div></div>}
  </div>
}
