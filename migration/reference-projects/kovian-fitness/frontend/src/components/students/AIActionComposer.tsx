import { useEffect, useMemo, useState } from 'react'
import { ArrowRight, CheckCircle2, Loader2, ShieldCheck, Sparkles } from 'lucide-react'
import {
  createStudentAIActionPreview,
  getStudentAIActionsRegistry,
  getStudentAIActionCatalog,
  getStudentAIRecommendationReviews,
  type AIActionCatalog,
  type AIActionRegistryItem,
  type AIRecommendationReview,
} from '../../services/ai.service'
import { getApiErrorMessage } from '../../utils/errorHandler'
import toast from '../../utils/toast'

const actionLabels: Record<string,string> = {
  APPLY_WORKOUT_EXERCISE_SUBSTITUTION: 'Substituir exercício',
  APPLY_NUTRITION_FOOD_SUBSTITUTION: 'Substituir alimento',
  MARK_RECOMMENDATION_APPLIED: 'Marcar recomendação como aplicada',
  OPEN_FOR_MANUAL_APPLICATION: 'Abrir para aplicação manual',
}

export function AIActionComposer({ clientId }: { clientId: string }) {
  const [catalog,setCatalog]=useState<AIActionCatalog|null>(null)
  const [reviews,setReviews]=useState<AIRecommendationReview[]>([])
  const [existing,setExisting]=useState<AIActionRegistryItem[]>([])
  const [reviewId,setReviewId]=useState('')
  const [actionType,setActionType]=useState('APPLY_WORKOUT_EXERCISE_SUBSTITUTION')
  const [sourceId,setSourceId]=useState('')
  const [targetId,setTargetId]=useState('')
  const [preview,setPreview]=useState<AIActionRegistryItem|null>(null)
  const [loading,setLoading]=useState(true)
  const [busy,setBusy]=useState(false)

  useEffect(()=>{let active=true;setLoading(true);Promise.all([
    getStudentAIActionCatalog(clientId),
    getStudentAIRecommendationReviews(clientId,'APPROVED'),
    getStudentAIActionsRegistry(clientId),
  ]).then(([c,r,a])=>{if(!active)return;setCatalog(c);setReviews(r);setExisting(a)}).catch(e=>{if(active)toast.error(getApiErrorMessage(e,'Não foi possível carregar o compositor de ações.'))}).finally(()=>{if(active)setLoading(false)});return()=>{active=false}},[clientId])

  const approvedReviews=useMemo(()=>reviews.filter(r=>r.status==='APPROVED'),[reviews])
  const workoutItems=catalog?.workoutItems??[]
  const mealItems=catalog?.mealItems??[]
  const targets=actionType==='APPLY_WORKOUT_EXERCISE_SUBSTITUTION'
    ? (catalog?.exercises??[]).filter(x=>x.id!==sourceId)
    : (catalog?.foods??[]).filter(x=>x.id!==sourceId)

  const changeAction=(value:string)=>{setActionType(value);setSourceId('');setTargetId('');setPreview(null)}

  const buildPayload=()=>{
    if(actionType==='APPLY_WORKOUT_EXERCISE_SUBSTITUTION'){
      const source=workoutItems.find(x=>x.id===sourceId)
      if(!source||!targetId)throw new Error('Selecione o exercício atual e o novo exercício.')
      return {workoutPlanExerciseId:source.id,sourceExerciseId:source.source_exercise_id,targetExerciseId:targetId}
    }
    if(actionType==='APPLY_NUTRITION_FOOD_SUBSTITUTION'){
      const source=mealItems.find(x=>x.id===sourceId)
      if(!source||!targetId)throw new Error('Selecione o alimento atual e o novo alimento.')
      return {mealFoodId:source.id,sourceFoodId:source.source_food_id,targetFoodId:targetId}
    }
    return {}
  }

  const createPreview=async()=>{
    if(!reviewId){toast.error('Selecione uma recomendação aprovada antes de criar a ação.');return}
    setBusy(true)
    try{
      const payload=buildPayload()
      const humanPreview=actionType==='MARK_RECOMMENDATION_APPLIED'
        ? 'A recomendação aprovada será marcada como aplicada.'
        : actionType==='OPEN_FOR_MANUAL_APPLICATION'
          ? 'A recomendação aprovada ficará disponível para aplicação manual.'
          : 'A alteração será validada pelo domínio e ficará pronta para confirmação.'
      const item=await createStudentAIActionPreview(clientId,{reviewId,actionType,payload:JSON.stringify(payload),preview:humanPreview})
      setPreview(item)
      setExisting(prev=>[item,...prev.filter(x=>x.id!==item.id)])
      toast.success('Preview criado. Revise antes de executar.')
    }catch(e){toast.error(getApiErrorMessage(e,e instanceof Error?e.message:'Não foi possível criar o preview.'))}
    finally{setBusy(false)}
  }

  if(loading)return <section className="rounded-2xl border border-border bg-card p-5"><div className="flex items-center gap-2 text-sm text-muted-foreground"><Loader2 className="h-4 w-4 animate-spin"/>Carregando compositor seguro...</div></section>

  return <section className="rounded-2xl border border-border bg-card p-5 shadow-soft">
    <div className="flex items-start gap-3">
      <div className="rounded-xl bg-primary/10 p-2"><Sparkles className="h-5 w-5 text-primary"/></div>
      <div><h2 className="font-semibold text-foreground">Aplicação assistida</h2><p className="text-sm text-muted-foreground">Monte a ação por campos guiados. O sistema gera o payload internamente e envia tudo pelo Action Registry.</p></div>
    </div>

    {approvedReviews.length===0
      ? <div className="mt-4 rounded-xl border border-dashed border-border p-4 text-sm text-muted-foreground">Aprove uma recomendação primeiro para liberar a aplicação assistida.</div>
      : <div className="mt-4 grid gap-4 lg:grid-cols-2">
        <div className="space-y-4">
          <label className="block"><span className="mb-1.5 block text-xs font-semibold text-muted-foreground">Recomendação aprovada</span><select value={reviewId} onChange={e=>{setReviewId(e.target.value);setPreview(null)}} className="w-full rounded-xl border border-border bg-background px-3 py-2.5 text-sm"><option value="">Selecione...</option>{approvedReviews.map(r=><option key={r.id} value={r.id}>{r.title}</option>)}</select></label>
          <label className="block"><span className="mb-1.5 block text-xs font-semibold text-muted-foreground">Tipo de ação</span><select value={actionType} onChange={e=>changeAction(e.target.value)} className="w-full rounded-xl border border-border bg-background px-3 py-2.5 text-sm">{catalog?.actionTypes.map(a=><option key={a.type} value={a.type}>{a.label}</option>)}</select></label>

          {actionType==='APPLY_WORKOUT_EXERCISE_SUBSTITUTION' && <label className="block"><span className="mb-1.5 block text-xs font-semibold text-muted-foreground">Exercício atual</span><select value={sourceId} onChange={e=>{setSourceId(e.target.value);setTargetId('');setPreview(null)}} className="w-full rounded-xl border border-border bg-background px-3 py-2.5 text-sm"><option value="">Selecione...</option>{workoutItems.map(x=><option key={x.id} value={x.id}>{x.workout_plan_name} · {x.source_exercise_name}</option>)}</select></label>}

          {actionType==='APPLY_NUTRITION_FOOD_SUBSTITUTION' && <label className="block"><span className="mb-1.5 block text-xs font-semibold text-muted-foreground">Alimento atual</span><select value={sourceId} onChange={e=>{setSourceId(e.target.value);setTargetId('');setPreview(null)}} className="w-full rounded-xl border border-border bg-background px-3 py-2.5 text-sm"><option value="">Selecione...</option>{mealItems.map(x=><option key={x.id} value={x.id}>{new Date(x.plan_date).toLocaleDateString('pt-BR')} · {x.source_food_name}</option>)}</select></label>}

          {(actionType==='APPLY_WORKOUT_EXERCISE_SUBSTITUTION'||actionType==='APPLY_NUTRITION_FOOD_SUBSTITUTION') && <label className="block"><span className="mb-1.5 block text-xs font-semibold text-muted-foreground">Novo item</span><select value={targetId} onChange={e=>{setTargetId(e.target.value);setPreview(null)}} className="w-full rounded-xl border border-border bg-background px-3 py-2.5 text-sm"><option value="">Selecione...</option>{targets.map(x=><option key={x.id} value={x.id}>{x.name}</option>)}</select></label>}

          <button type="button" disabled={busy||!reviewId} onClick={()=>void createPreview()} className="inline-flex items-center gap-2 rounded-xl bg-primary px-4 py-2.5 text-sm font-semibold text-primary-foreground disabled:cursor-not-allowed disabled:opacity-50"><ShieldCheck className="h-4 w-4"/>{busy?'Validando...':'Gerar preview seguro'}</button>
        </div>

        <div className="rounded-xl border border-border bg-muted/20 p-4">
          <p className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">Pré-visualização</p>
          {!preview ? <div className="flex min-h-40 items-center justify-center text-center text-sm text-muted-foreground">A seleção aparecerá aqui antes de qualquer alteração no aluno.</div> : <div className="mt-3 space-y-3">
            <div className="rounded-lg bg-background p-3"><p className="text-sm font-semibold">{actionLabels[actionType]??actionType}</p><p className="mt-1 text-xs text-muted-foreground">Status: {preview.status}</p></div>
            <PreviewBlock value={preview.preview}/>
            <div className="flex items-center gap-2 text-xs font-medium text-emerald-700"><CheckCircle2 className="h-4 w-4"/>Nenhuma alteração foi executada nesta etapa.</div>
          </div>}
        </div>
      </div>}

    {existing.length>0 && <p className="mt-4 text-xs text-muted-foreground">O Action Registry possui {existing.length} ação(ões) registrada(s) para este aluno. A execução continua disponível no painel de auditoria.</p>}
  </section>
}

function PreviewBlock({value}:{value?:string|null}){
  if(!value)return null
  let parsed:Record<string,unknown>
  try{parsed=JSON.parse(value) as Record<string,unknown>}catch{return <p className="text-sm">{value}</p>}
  const before=parsed.before as Record<string,unknown>|undefined
  const after=parsed.after as Record<string,unknown>|undefined
  return <div className="space-y-3">
    <p className="text-sm text-foreground">{String(parsed.message??'Preview validado pelo domínio.')}</p>
    {Boolean(parsed.from||parsed.to)&&<div className="flex items-center gap-2 rounded-lg border border-border bg-background p-3 text-sm"><span>{String(parsed.from??'Atual')}</span><ArrowRight className="h-4 w-4 text-muted-foreground"/><span className="font-semibold">{String(parsed.to??'Novo')}</span></div>}
    {before&&after&&<div className="grid gap-2 md:grid-cols-2"><pre className="overflow-auto rounded-lg bg-background p-3 text-[10px]">ANTES{String.fromCharCode(10)}{JSON.stringify(before,null,2)}</pre><pre className="overflow-auto rounded-lg bg-background p-3 text-[10px]">DEPOIS{String.fromCharCode(10)}{JSON.stringify(after,null,2)}</pre></div>}
  </div>
}
