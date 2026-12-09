import { useEffect, useState, type ReactNode } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { ArrowDownToLine, ArrowLeft, CalendarDays, CheckCircle2, CreditCard, Dumbbell, FileText, Ruler, Sparkles, Target, Utensils, User2, WalletCards } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { exportStudent360Csv, getStudent360, type Student360Response } from '../services/management.service'
import { getStudentAIInsight, type AIInsightResponse } from '../services/ai.service'
import { getApiErrorMessage } from '../utils/errorHandler'
import { StudentAIContextPanel } from '../components/students/StudentAIContextPanel'
import { Student360IntelligencePanel } from '../components/students/Student360IntelligencePanel'
import { AIRecommendationReviewPanel } from '../components/students/AIRecommendationReviewPanel'
import { AIActionAuditPanel } from '../components/students/AIActionAuditPanel'
import { AIActionComposer } from '../components/students/AIActionComposer'
import { Student360Timeline } from '../components/students/Student360Timeline'
import { Student360PerformancePanel } from '../components/students/Student360PerformancePanel'
import { Student360AdherencePanel } from '../components/students/Student360AdherencePanel'
import { Student360EvolutionPanel } from '../components/students/Student360EvolutionPanel'
import { Student360AttentionPanel } from '../components/students/Student360AttentionPanel'
import { Student360FollowUpsPanel } from '../components/students/Student360FollowUpsPanel'
import { Student360CopilotPanel } from '../components/students/Student360CopilotPanel'
import { StudentNutritionJourneyPanel } from '../components/students/StudentNutritionJourneyPanel'
import Student360ProgramQueue from '../components/students/Student360ProgramQueue'
import Student360ProfessionalPanels from '../components/students/Student360ProfessionalPanels'
import StudentFilesPanel from '../components/students/StudentFilesPanel'
import WearablesPanel from '../components/WearablesPanel'
import toast from '../utils/toast'

const Student360 = () => {
  const { t } = useTranslation(['admin', 'common'])
  const navigate = useNavigate(); const { clientId } = useParams<{ clientId: string }>()
  const [data, setData] = useState<Student360Response | null>(null); const [loading, setLoading] = useState(true)
  const [aiInsight, setAiInsight] = useState<AIInsightResponse | null>(null); const [aiLoading, setAiLoading] = useState(false)


  useEffect(() => { if (!clientId) return; let mounted=true; setLoading(true); void getStudent360(clientId).then(student=>{if(mounted)setData(student)}).catch(e=>{if(mounted)toast.error(getApiErrorMessage(e,t('common:errors.serverError')))}).finally(()=>{if(mounted)setLoading(false)}); return()=>{mounted=false} },[clientId,t])

  const handleAIInsight = async () => {
    if (!clientId) return
    setAiLoading(true)
    try { setAiInsight(await getStudentAIInsight(clientId)) }
    catch (e) { toast.error(getApiErrorMessage(e, t('common:errors.serverError'))) }
    finally { setAiLoading(false) }
  }



  if (loading) return <div className="grid gap-3 md:grid-cols-2 xl:grid-cols-3">{Array.from({length:8}).map((_,i)=><div key={i} className="h-40 animate-pulse rounded-2xl bg-muted" />)}</div>
  if (!data) return <div className="rounded-2xl border border-border bg-card p-8 text-center text-muted-foreground">{t('students360.notFound')}</div>
  const { profile }=data; const initials=`${profile.firstname?.[0]??''}${profile.lastname?.[0]??''}`.toUpperCase()||'AL'; const date=(v?:string|null)=>v?new Date(v).toLocaleDateString('pt-BR'):t('students360.notAvailable'); const dateTime=(v?:string|null)=>v?new Date(v).toLocaleString('pt-BR'):t('students360.notAvailable'); const money=(v:number,c:string)=>new Intl.NumberFormat('pt-BR',{style:'currency',currency:c||'BRL'}).format(v)
  return <div className="space-y-4 md:space-y-6">
    <button type="button" onClick={()=>navigate('/alunos')} className="inline-flex items-center gap-2 text-sm font-medium text-muted-foreground hover:text-foreground"><ArrowLeft className="h-4 w-4" />{t('students360.back')}</button>
    <section className="rounded-2xl bg-gradient-to-r from-emerald-500 to-emerald-600 p-5 text-white md:p-8"><div className="flex flex-col gap-4 md:flex-row md:items-center"><div className="flex h-16 w-16 items-center justify-center rounded-2xl bg-white/15 text-xl font-bold">{initials}</div><div className="min-w-0 flex-1"><p className="text-xs font-semibold uppercase tracking-wider text-emerald-100">{t('students360.badge')}</p><h1 className="mt-1 text-2xl font-bold md:text-3xl">{profile.firstname} {profile.lastname}</h1><p className="mt-1 text-emerald-50">{profile.email}{profile.phone?` • ${profile.phone}`:''}</p></div><button type="button" onClick={async()=>{try{const blob=await exportStudent360Csv(clientId!);const url=URL.createObjectURL(blob);const a=document.createElement('a');a.href=url;a.download=`aluno-360-${clientId}.csv`;a.click();URL.revokeObjectURL(url)}catch(e){toast.error(getApiErrorMessage(e,t('common:errors.serverError')))}}} className="inline-flex items-center gap-2 rounded-xl bg-white/15 px-4 py-2 text-sm font-semibold hover:bg-white/25"><ArrowDownToLine className="h-4 w-4"/>Exportar CSV</button></div><div className="rounded-xl bg-white/10 px-4 py-3 text-sm"><div className="font-semibold">{data.totalVisits}</div><div className="text-emerald-100">{t('students360.totalVisits')}</div></div></section>

    {clientId&&<><Student360IntelligencePanel clientId={clientId}/><StudentAIContextPanel clientId={clientId}/><AIRecommendationReviewPanel clientId={clientId}/><AIActionComposer clientId={clientId}/><AIActionAuditPanel clientId={clientId}/></>}
    {clientId && <Student360Timeline clientId={clientId} />}
    {clientId && <Student360PerformancePanel clientId={clientId} />}
    {clientId && <Student360AdherencePanel clientId={clientId} />}
    {clientId && <Student360EvolutionPanel clientId={clientId} />}
    {clientId && <Student360AttentionPanel clientId={clientId} />}
    {clientId && <Student360FollowUpsPanel clientId={clientId} />}
    {clientId && <Student360CopilotPanel clientId={clientId} />}
    {clientId && <StudentNutritionJourneyPanel clientId={clientId} />}
    {clientId && <WearablesPanel clientId={clientId} />}
    {clientId && <Student360ProgramQueue clientId={clientId} />}
    {clientId && <Student360ProfessionalPanels clientId={clientId} />}
    {clientId && <StudentFilesPanel clientId={clientId} />}
    <section className="rounded-2xl border border-border bg-card p-5 shadow-soft"><div className="flex flex-col gap-4 md:flex-row md:items-center md:justify-between"><div><div className="flex items-center gap-2"><Sparkles className="h-5 w-5 text-primary"/><h2 className="font-semibold text-foreground">IA e análise assistida</h2></div><p className="mt-1 text-sm text-muted-foreground">Gere um insight para apoiar a revisão profissional. Recomendações com potencial de alteração operacional passam pelo fluxo de aprovação e Action Registry.</p></div><button type="button" onClick={handleAIInsight} disabled={aiLoading} className="inline-flex items-center justify-center gap-2 rounded-xl bg-primary px-4 py-2.5 text-sm font-semibold text-primary-foreground disabled:cursor-not-allowed disabled:opacity-60"><Sparkles className="h-4 w-4" />{aiLoading?t('students360.aiGenerating'):t('students360.aiGenerate')}</button></div>{aiInsight&&<div className="mt-4 rounded-xl bg-muted/50 p-4"><div className="flex items-center gap-2 text-xs font-semibold uppercase tracking-wide text-muted-foreground"><CheckCircle2 className="h-4 w-4" />{aiInsight.generatedByAI?t('students360.aiGenerated'):t('students360.aiNotGenerated')}</div>{aiInsight.reviewId&&<p className="mt-2 text-xs font-medium text-amber-700">Recomendação registrada para revisão profissional: {aiInsight.reviewStatus??'PENDING'}.</p>}<p className="mt-2 whitespace-pre-wrap text-sm leading-6 text-foreground">{aiInsight.content}</p></div>}</section>
    <div className="grid gap-3 md:grid-cols-2 xl:grid-cols-6"><Metric icon={CreditCard} title={t('students360.membership')} value={data.activeMembership?.status??t('students360.noActiveMembership')} /><Metric icon={CalendarDays} title={t('students360.lastVisit')} value={date(data.lastVisit)} /><Metric icon={Dumbbell} title={t('students360.activeWorkout')} value={data.workouts.find(x=>x.status==='ASSIGNED'||x.status==='IN_PROGRESS')?.planName??t('students360.notAvailable')} /><Metric icon={WalletCards} title={t('students360.openCharges')} value={String(data.pendingPaymentsCount)} /><Metric icon={FileText} title={t('students360.contractStatus')} value={data.contracts.some(c=>c.active&&!c.acceptedAt)?t('students360.contractPending'):t('students360.contractOk')} /><Metric icon={Target} title={t('students360.activeGoals')} value={String(data.goals.filter(g=>g.status==='ACTIVE').length)} /></div>
    <div className="grid gap-6 lg:grid-cols-2">
      <Section icon={User2} title={t('students360.personalData')}><Info label={t('students360.email')} value={profile.email}/><Info label={t('students360.phone')} value={profile.phone||t('students360.notAvailable')}/><Info label={t('students360.birthdate')} value={date(profile.birthdate)}/><Info label={t('students360.gender')} value={profile.gender||t('students360.notAvailable')}/><Info label={t('students360.height')} value={profile.height?`${profile.height} cm`:t('students360.notAvailable')}/><Info label={t('students360.weight')} value={profile.weight?`${profile.weight} kg`:t('students360.notAvailable')}/></Section>
      <Section icon={CreditCard} title={t('students360.paymentOverview')}>{Object.entries(data.pendingByCurrency).map(([c,v])=><Info key={`p-${c}`} label={`${t('students360.openCharges')} (${c})`} value={money(v,c)}/>) }{Object.entries(data.paidByCurrency).map(([c,v])=><Info key={`r-${c}`} label={`${t('students360.paidTotal')} (${c})`} value={money(v,c)}/>) }{!Object.keys(data.pendingByCurrency).length&&!Object.keys(data.paidByCurrency).length&&<Empty text={t('students360.noPayments')}/>}</Section>
      <Section icon={CreditCard} title={t('students360.paymentHistory')}>{data.payments.length?data.payments.slice(0,12).map(p=><div key={p.id} className="flex items-center justify-between gap-3 border-b border-border py-3 last:border-0"><div><div className="font-medium">{money(p.amount,p.currency)}</div><div className="text-xs text-muted-foreground">{p.description||t('students360.noDescription')} • {t(`common:enums.paymentStatus.${p.status}`, {defaultValue:p.status})}</div><div className="text-xs text-muted-foreground">{t('students360.dueDate')}: {date(p.dueDate)}{p.paidAt?` • ${t('students360.paidAt')}: ${dateTime(p.paidAt)}`:''}</div></div><span className="rounded-full bg-muted px-2.5 py-1 text-xs font-medium">{p.method||t('students360.notAvailable')}</span></div>):<Empty text={t('students360.noPayments')}/>}</Section>
      <Section icon={FileText} title={t('students360.contracts')}>{data.contracts.length?data.contracts.map(c=><div key={c.id} className="border-b border-border py-3 last:border-0"><div className="flex items-center justify-between gap-3"><div className="font-medium">{c.title}</div><span className={`rounded-full px-2.5 py-1 text-xs font-medium ${c.acceptedAt?'bg-emerald-500/10 text-emerald-700':'bg-amber-500/10 text-amber-700'}`}>{c.acceptedAt?t('students360.accepted'):t('students360.pendingAcceptance')}</span></div><div className="mt-1 text-xs text-muted-foreground">{t('students360.version')}: {c.version}{c.acceptedAt?` • ${t('students360.acceptedAt')}: ${dateTime(c.acceptedAt)}`:''}</div></div>):<Empty text={t('students360.noContracts')}/>}</Section>
      <Section icon={Ruler} title={t('students360.assessmentHistory')}>{data.measurementHistory.length?data.measurementHistory.slice(0,8).map((m,index)=><div key={`${m.measurementDate}-${index}`} className="border-b border-border py-3 last:border-0"><div className="flex items-center justify-between"><span className="font-medium">{date(m.measurementDate)}</span><span className="text-xs text-muted-foreground">{m.weight!=null?`${m.weight} kg`:t('students360.notAvailable')}</span></div><div className="mt-1 grid grid-cols-3 gap-2 text-xs text-muted-foreground"><span>{m.bodyFatPercentage!=null?`${m.bodyFatPercentage}% GC`:'—'}</span><span>{m.muscleMass!=null?`${m.muscleMass} kg MM`:'—'}</span><span>{m.bmi!=null?`IMC ${m.bmi}`:'—'}</span></div></div>):<Empty text={t('students360.noAssessment')}/>}</Section>
      <Section icon={Target} title={t('students360.goals')}>{data.goals.length?data.goals.map(g=><div key={g.id} className="border-b border-border py-3 last:border-0"><div className="flex items-center justify-between gap-3"><span className="font-medium">{g.title}</span><span className="text-xs text-muted-foreground">{g.status}</span></div><div className="mt-2 h-2 overflow-hidden rounded-full bg-muted"><div className="h-full rounded-full bg-emerald-500" style={{width:`${Math.max(0,Math.min(100,g.progressPercentage??0))}%`}} /></div><div className="mt-1 text-xs text-muted-foreground">{Math.round(g.progressPercentage??0)}%{g.currentValue!=null&&g.targetValue!=null?` • ${g.currentValue} / ${g.targetValue}${g.unit?` ${g.unit}`:''}`:''}</div></div>):<Empty text={t('students360.noGoals')}/>}</Section>
      <Section icon={Dumbbell} title={t('students360.workouts')}>{data.workouts.length?data.workouts.slice(0,6).map(w=><div key={w.id} className="border-b border-border py-3 last:border-0"><div className="flex items-center justify-between gap-3"><span className="font-medium">{w.planName}</span><span className="text-xs text-muted-foreground">{w.status}</span></div><div className="mt-1 text-xs text-muted-foreground">{w.completionPercentage??0}% • {date(w.assignedDate)}</div></div>):<Empty text={t('students360.noWorkouts')}/>}</Section>
      <Section icon={Utensils} title={t('students360.nutrition')}>{data.nutritionPlans.length?data.nutritionPlans.map(p=><div key={p.id} className="border-b border-border py-3 last:border-0"><div className="font-medium">{date(p.planDate)}</div><div className="text-xs text-muted-foreground">{p.totalCalories??p.targetCalories??t('students360.notAvailable')} {typeof(p.totalCalories??p.targetCalories)==='number'?'kcal':''}</div></div>):<Empty text={t('students360.noNutrition')}/>}</Section>
      <Section icon={CalendarDays} title={t('students360.classes')}>{data.classes.length?data.classes.map(c=><div key={c.id} className="border-b border-border py-3 last:border-0"><div className="font-medium">{c.name}</div><div className="text-xs text-muted-foreground">{c.dayOfWeek} • {c.startTime}</div></div>):<Empty text={t('students360.noClasses')}/>}</Section>
    </div>
  </div>
}
const Metric=({icon:Icon,title,value}:{icon:typeof User2;title:string;value:string})=><div className="rounded-2xl border border-border bg-card p-5 shadow-soft"><Icon className="h-5 w-5 text-primary"/><p className="mt-3 text-xs text-muted-foreground">{title}</p><p className="mt-1 truncate font-semibold text-foreground">{value}</p></div>
const Section=({icon:Icon,title,children}:{icon:typeof User2;title:string;children:ReactNode})=><section className="rounded-2xl border border-border bg-card p-5 shadow-soft"><div className="mb-4 flex items-center gap-2"><Icon className="h-5 w-5 text-primary"/><h2 className="font-semibold text-foreground">{title}</h2></div><div className="divide-y divide-border">{children}</div></section>
const Info=({label,value}:{label:string;value:string})=><div className="flex items-center justify-between gap-4 py-2.5 text-sm"><span className="text-muted-foreground">{label}</span><span className="text-right font-medium text-foreground">{value}</span></div>
const Empty=({text}:{text:string})=><div className="py-6 text-center text-sm text-muted-foreground">{text}</div>

export default Student360
