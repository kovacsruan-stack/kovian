import { useEffect, useState, type FormEvent } from 'react'
import { Activity, BarChart3, ClipboardCheck, MessageSquare, Plus, RefreshCw, X } from 'lucide-react'
import { Button } from '../ui/button'
import { Input } from '../ui/input'
import {
  compareAssessments,
  createAssessment,
  createExtraWorkout,
  listAssessments,
  listExtraWorkouts,
  listWorkoutFeedback,
  type FitnessAssessment,
  type ExtraWorkout,
  type WorkoutFeedback,
} from '../../services/mfit-features.service'
import { getApiErrorMessage } from '../../utils/errorHandler'
import toast from '../../utils/toast'

export default function Student360ProfessionalPanels({ clientId }: { clientId: string }) {
  const [assessments, setAssessments] = useState<FitnessAssessment[]>([])
  const [feedback, setFeedback] = useState<WorkoutFeedback[]>([])
  const [extras, setExtras] = useState<ExtraWorkout[]>([])
  const [comparison, setComparison] = useState<Awaited<ReturnType<typeof compareAssessments>> | null>(null)
  const [loading, setLoading] = useState(true)
  const [assessmentOpen, setAssessmentOpen] = useState(false)
  const [extraOpen, setExtraOpen] = useState(false)

  const load = async () => {
    setLoading(true)
    try {
      const [a, f, e, comparisonResult] = await Promise.all([
        listAssessments(clientId, 0, 8),
        listWorkoutFeedback(clientId, 0, 8),
        listExtraWorkouts(clientId, 0, 8),
        compareAssessments(clientId).catch(() => null),
      ])
      setAssessments(a.content)
      setFeedback(f.content)
      setExtras(e.content)
      setComparison(comparisonResult)
    } catch (error) {
      toast.error(getApiErrorMessage(error, 'Não foi possível carregar os dados profissionais.'))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { void load() }, [clientId])

  return <div className="grid gap-6 lg:grid-cols-2">
    <Panel title="Avaliações físicas" icon={ClipboardCheck} action={<Button size="sm" onClick={() => setAssessmentOpen(true)}><Plus className="mr-1.5 h-4 w-4"/>Nova avaliação</Button>}>
      {loading ? <Skeleton/> : assessments.length ? assessments.map(item => <AssessmentRow key={item.id} item={item}/>) : <Empty text="Nenhuma avaliação registrada ainda."/>}
    </Panel>
    <Panel title="Comparativo da avaliação" icon={BarChart3} action={<Button size="sm" variant="outline" onClick={() => void load()}><RefreshCw className="mr-1.5 h-4 w-4"/>Atualizar</Button>}>
      {loading ? <Skeleton/> : comparison ? <AssessmentComparison comparison={comparison}/> : <Empty text="É necessário ter pelo menos uma avaliação para gerar o comparativo."/>}
    </Panel>
    <Panel title="Feedback dos treinos" icon={MessageSquare} action={<Button size="sm" variant="outline" onClick={() => void load()}><RefreshCw className="mr-1.5 h-4 w-4"/>Atualizar</Button>}>
      {loading ? <Skeleton/> : feedback.length ? feedback.map(item => <FeedbackRow key={item.id} item={item}/>) : <Empty text="O aluno ainda não enviou feedback."/>}
    </Panel>
    <Panel title="Treinos extras" icon={Activity} action={<Button size="sm" onClick={() => setExtraOpen(true)}><Plus className="mr-1.5 h-4 w-4"/>Novo treino extra</Button>}>
      {loading ? <Skeleton/> : extras.length ? extras.map(item => <ExtraRow key={item.id} item={item}/>) : <Empty text="Nenhum treino extra disponível."/>}
    </Panel>
    {assessmentOpen && <AssessmentModal clientId={clientId} onClose={() => setAssessmentOpen(false)} onSaved={load}/>}
    {extraOpen && <ExtraWorkoutModal clientId={clientId} onClose={() => setExtraOpen(false)} onSaved={load}/>}
  </div>
}

function Panel({ title, icon: Icon, action, children }: { title: string; icon: typeof Activity; action?: React.ReactNode; children: React.ReactNode }) {
  return <section className="rounded-2xl border border-border bg-card p-5 shadow-soft"><div className="mb-4 flex items-center justify-between gap-3"><div className="flex items-center gap-2"><Icon className="h-5 w-5 text-primary"/><h2 className="font-semibold">{title}</h2></div>{action}</div><div className="divide-y divide-border">{children}</div></section>
}
function AssessmentRow({ item }: { item: FitnessAssessment }) {
  return <div className="py-3"><div className="flex items-center justify-between gap-3"><span className="font-medium">{new Date(item.assessmentDate).toLocaleDateString('pt-BR')}</span><span className="rounded-full bg-emerald-500/10 px-2 py-1 text-xs font-medium text-emerald-700">{item.assessmentType}</span></div><div className="mt-1 grid grid-cols-2 gap-2 text-xs text-muted-foreground md:grid-cols-4"><span>{item.weightKg != null ? item.weightKg + ' kg' : 'Peso —'}</span><span>{item.bodyFatPercentage != null ? item.bodyFatPercentage + '% GC' : 'GC —'}</span><span>{item.muscleMassKg != null ? item.muscleMassKg + ' kg MM' : 'MM —'}</span><span>{item.protocolName || 'Sem protocolo'}</span></div>{item.notes && <p className="mt-2 text-xs text-muted-foreground">{item.notes}</p>}</div>
}
function AssessmentComparison({ comparison }: { comparison: Awaited<ReturnType<typeof compareAssessments>> }) {
  const metrics = [
    ['Peso', comparison.weightKg, 'kg'],
    ['Gordura', comparison.bodyFatPercentage, '%'],
    ['Massa muscular', comparison.muscleMassKg, 'kg'],
    ['Flexibilidade', comparison.flexibilityScore, ''],
    ['Resistência', comparison.resistanceScore, ''],
    ['Força', comparison.strengthScore, ''],
  ] as const
  return <div className="py-2">
    <p className="text-xs text-muted-foreground">{comparison.previousDate ? `Anterior: ${new Date(comparison.previousDate).toLocaleDateString('pt-BR')} · Atual: ${new Date(comparison.currentDate).toLocaleDateString('pt-BR')}` : `Avaliação atual: ${new Date(comparison.currentDate).toLocaleDateString('pt-BR')}`}</p>
    <div className="mt-3 grid grid-cols-2 gap-2 md:grid-cols-3">
      {metrics.map(([label, metric, unit]) => <div key={label} className="rounded-xl bg-muted/50 p-3">
        <p className="text-[11px] text-muted-foreground">{label}</p>
        <p className="mt-1 text-sm font-bold">{metric.current != null ? `${metric.current}${unit ? ` ${unit}` : ''}` : '—'}</p>
        <p className={`mt-1 text-[11px] ${metric.delta == null ? 'text-muted-foreground' : metric.delta > 0 ? 'text-emerald-600' : metric.delta < 0 ? 'text-amber-600' : 'text-muted-foreground'}`}>
          {metric.delta == null ? 'Sem histórico anterior' : `${metric.delta > 0 ? '+' : ''}${metric.delta.toFixed(2)}${unit}`}
        </p>
      </div>)}
    </div>
    {comparison.currentBmi != null && <p className="mt-3 text-xs text-muted-foreground">IMC atual: <strong>{comparison.currentBmi}</strong>{comparison.previousBmi != null ? ` · anterior: ${comparison.previousBmi}` : ''}</p>}
  </div>
}

function FeedbackRow({ item }: { item: WorkoutFeedback }) {
  return <div className="py-3"><div className="flex items-center justify-between gap-3"><span className="font-medium">Nota {item.rating}/5</span><span className="text-xs text-muted-foreground">{item.createdDate ? new Date(item.createdDate).toLocaleDateString('pt-BR') : '—'}</span></div><div className="mt-1 text-xs text-muted-foreground">Dificuldade: {item.difficulty ?? '—'}/5 · Energia: {item.energy ?? '—'}/5{item.executionSessionId ? ' · Vinculado à execução' : ''}</div>{item.comment && <p className="mt-2 text-sm text-muted-foreground">{item.comment}</p>}</div>
}
function ExtraRow({ item }: { item: ExtraWorkout }) {
  return <div className="py-3"><div className="flex items-center justify-between gap-3"><span className="font-medium">{item.title}</span><span className="rounded-full bg-primary/10 px-2 py-1 text-xs font-medium text-primary">{item.status}</span></div>{item.description && <p className="mt-1 text-xs text-muted-foreground">{item.description}</p>}<p className="mt-1 text-xs text-muted-foreground">{item.availableFrom ? new Date(item.availableFrom).toLocaleDateString('pt-BR') : 'Disponibilidade não definida'}{item.availableUntil ? ' → ' + new Date(item.availableUntil).toLocaleDateString('pt-BR') : ''}</p></div>
}
function ModalShell({ title, onClose, children }: { title: string; onClose: () => void; children: React.ReactNode }) {
  return <div className="fixed inset-0 z-50 flex items-center justify-center bg-background/70 px-4 py-6 backdrop-blur-sm"><div className="max-h-[calc(100vh-3rem)] w-full max-w-3xl overflow-y-auto rounded-2xl border border-border bg-card p-6 shadow-soft-lg"><div className="mb-5 flex items-center justify-between"><h2 className="text-xl font-bold">{title}</h2><button type="button" onClick={onClose} className="rounded-xl p-2 text-muted-foreground hover:bg-muted"><X className="h-4 w-4"/></button></div>{children}</div></div>
}
function AssessmentModal({ clientId, onClose, onSaved }: { clientId: string; onClose: () => void; onSaved: () => Promise<void> }) {
  const [saving,setSaving]=useState(false)
  const [form,setForm]=useState({assessmentDate:new Date().toISOString().slice(0,16),assessmentType:'PERIODIC',protocolName:'',heightCm:'',weightKg:'',bodyFatPercentage:'',muscleMassKg:'',flexibilityScore:'',resistanceScore:'',strengthScore:'',postureNotes:'',postureFrontNotes:'',postureSideNotes:'',postureBackNotes:'',neuromotorTestName:'',neuromotorResult:'',neuromotorNotes:'',anamnesisNotes:'',parqCleared:false,notes:''})
  const set=(key:keyof typeof form,value:string|boolean)=>setForm(current=>({...current,[key]:value}))
  const submit=async(e:FormEvent)=>{e.preventDefault();setSaving(true);try{await createAssessment({clientId,assessmentDate:form.assessmentDate,assessmentType:form.assessmentType,protocolName:form.protocolName||undefined,heightCm:num(form.heightCm),weightKg:num(form.weightKg),bodyFatPercentage:num(form.bodyFatPercentage),muscleMassKg:num(form.muscleMassKg),flexibilityScore:num(form.flexibilityScore),resistanceScore:num(form.resistanceScore),strengthScore:num(form.strengthScore),postureNotes:form.postureNotes||undefined,postureFrontNotes:form.postureFrontNotes||undefined,postureSideNotes:form.postureSideNotes||undefined,postureBackNotes:form.postureBackNotes||undefined,neuromotorTestName:form.neuromotorTestName||undefined,neuromotorResult:num(form.neuromotorResult),neuromotorNotes:form.neuromotorNotes||undefined,anamnesisNotes:form.anamnesisNotes||undefined,parqCleared:form.parqCleared,notes:form.notes||undefined} as Omit<FitnessAssessment,'id'>);toast.success('Avaliação registrada.');await onSaved();onClose()}catch(error){toast.error(getApiErrorMessage(error,'Não foi possível salvar a avaliação.'))}finally{setSaving(false)}}
  return <ModalShell title="Nova avaliação física" onClose={onClose}><form onSubmit={submit} className="space-y-4"><div className="grid gap-3 md:grid-cols-3"><Field label="Data" type="datetime-local" value={form.assessmentDate} onChange={v=>set('assessmentDate',v)}/><Field label="Tipo" value={form.assessmentType} onChange={v=>set('assessmentType',v)}/><Field label="Protocolo" value={form.protocolName} onChange={v=>set('protocolName',v)}/></div><div className="grid gap-3 md:grid-cols-4"><Field label="Altura (cm)" type="number" value={form.heightCm} onChange={v=>set('heightCm',v)}/><Field label="Peso (kg)" type="number" value={form.weightKg} onChange={v=>set('weightKg',v)}/><Field label="% gordura" type="number" value={form.bodyFatPercentage} onChange={v=>set('bodyFatPercentage',v)}/><Field label="Massa muscular (kg)" type="number" value={form.muscleMassKg} onChange={v=>set('muscleMassKg',v)}/></div><div className="grid gap-3 md:grid-cols-3"><Field label="Flexibilidade" type="number" value={form.flexibilityScore} onChange={v=>set('flexibilityScore',v)}/><Field label="Resistência" type="number" value={form.resistanceScore} onChange={v=>set('resistanceScore',v)}/><Field label="Força" type="number" value={form.strengthScore} onChange={v=>set('strengthScore',v)}/></div><div className="grid gap-3 md:grid-cols-2"><TextArea label="Anamnese" value={form.anamnesisNotes} onChange={v=>set('anamnesisNotes',v)}/><TextArea label="Observações" value={form.notes} onChange={v=>set('notes',v)}/><TextArea label="Postura frontal" value={form.postureFrontNotes} onChange={v=>set('postureFrontNotes',v)}/><TextArea label="Postura lateral" value={form.postureSideNotes} onChange={v=>set('postureSideNotes',v)}/><TextArea label="Postura posterior" value={form.postureBackNotes} onChange={v=>set('postureBackNotes',v)}/><TextArea label="Neuromotor" value={form.neuromotorNotes} onChange={v=>set('neuromotorNotes',v)}/></div><label className="flex items-center gap-2 text-sm"><input type="checkbox" checked={form.parqCleared} onChange={e=>set('parqCleared',e.target.checked)}/> PAR-Q liberado</label><div className="flex justify-end gap-2"><Button type="button" variant="ghost" onClick={onClose}>Cancelar</Button><Button type="submit" disabled={saving}>{saving?'Salvando...':'Salvar avaliação'}</Button></div></form></ModalShell>
}
function ExtraWorkoutModal({ clientId, onClose, onSaved }: { clientId: string; onClose: () => void; onSaved: () => Promise<void> }) {
  const [saving,setSaving]=useState(false); const [title,setTitle]=useState(''); const [description,setDescription]=useState(''); const [availableFrom,setAvailableFrom]=useState(''); const [availableUntil,setAvailableUntil]=useState('')
  const submit=async(e:FormEvent)=>{e.preventDefault();if(!title.trim())return;setSaving(true);try{await createExtraWorkout({clientId,title:title.trim(),description:description.trim()||undefined,availableFrom:availableFrom||undefined,availableUntil:availableUntil||undefined});toast.success('Treino extra criado.');await onSaved();onClose()}catch(error){toast.error(getApiErrorMessage(error,'Não foi possível criar o treino extra.'))}finally{setSaving(false)}}
  return <ModalShell title="Novo treino extra" onClose={onClose}><form onSubmit={submit} className="space-y-4"><Field label="Título" value={title} onChange={setTitle} required/><TextArea label="Descrição" value={description} onChange={setDescription}/><div className="grid gap-3 md:grid-cols-2"><Field label="Disponível a partir de" type="datetime-local" value={availableFrom} onChange={setAvailableFrom}/><Field label="Disponível até" type="datetime-local" value={availableUntil} onChange={setAvailableUntil}/></div><div className="flex justify-end gap-2"><Button type="button" variant="ghost" onClick={onClose}>Cancelar</Button><Button type="submit" disabled={saving}>{saving?'Salvando...':'Criar treino extra'}</Button></div></form></ModalShell>
}
function Field({label,value,onChange,type='text',required=false}:{label:string;value:string;onChange:(value:string)=>void;type?:string;required?:boolean}){return <label className="space-y-1.5 text-sm"><span className="text-xs font-medium">{label}</span><Input type={type} required={required} value={value} onChange={e=>onChange(e.target.value)}/></label>}
function TextArea({label,value,onChange}:{label:string;value:string;onChange:(value:string)=>void}){return <label className="space-y-1.5 text-sm"><span className="text-xs font-medium">{label}</span><textarea value={value} onChange={e=>onChange(e.target.value)} className="min-h-20 w-full rounded-xl border border-border bg-background px-3 py-2 text-sm"/></label>}
function Skeleton(){return <div className="space-y-2">{[1,2,3].map(i=><div key={i} className="h-14 animate-pulse rounded-xl bg-muted"/>)}</div>}
function Empty({text}:{text:string}){return <div className="py-6 text-center text-sm text-muted-foreground">{text}</div>}
function num(value:string){return value.trim()===''?undefined:Number(value)}
