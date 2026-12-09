import { useEffect, useState } from 'react'
import { AlertTriangle, Brain, Loader2, ShieldCheck, Target } from 'lucide-react'
import { Card, CardContent, CardHeader, CardTitle } from '../ui/card'
import { getStudentAIContext, type StudentAIContextResponse } from '../../services/student-context.service'

export const StudentAIContextPanel = ({ clientId }: { clientId: string }) => {
  const [data,setData]=useState<StudentAIContextResponse|null>(null)
  const [loading,setLoading]=useState(true)
  const [error,setError]=useState(false)
  useEffect(()=>{let active=true;setLoading(true);setError(false);void getStudentAIContext(clientId).then(v=>{if(active)setData(v)}).catch(()=>{if(active)setError(true)}).finally(()=>{if(active)setLoading(false)});return()=>{active=false}},[clientId])
  if(loading)return <Card><CardContent className="flex items-center gap-2 p-5 text-sm text-muted-foreground"><Loader2 className="h-4 w-4 animate-spin"/>Carregando contexto da IA...</CardContent></Card>
  if(error)return <Card><CardContent className="p-5 text-sm text-muted-foreground">Não foi possível carregar o contexto estruturado da IA.</CardContent></Card>
  if(!data)return null
  const c=data.context
  const student=c.student||{}
  const activeGoals=(c.goals||[]).filter(g=>String(g.status||'')==='ACTIVE').length
  const safety=(c.safetyRules||[]).length+(c.safetySignals||[]).length
  const assessment=c.latestAssessment
  return <Card>
    <CardHeader><div className="flex items-start justify-between gap-3"><div><CardTitle className="flex items-center gap-2"><Brain className="h-5 w-5 text-primary"/>Contexto estruturado da IA</CardTitle><p className="mt-1 text-sm text-muted-foreground">A IA cruza perfil, objetivos, avaliações, evolução, treino, nutrição, feedback e sinais operacionais antes de gerar recomendações.</p></div>{data.humanReviewRequired&&<span className="rounded-full bg-amber-500/10 px-2.5 py-1 text-xs font-semibold text-amber-700">Revisão humana</span>}</div></CardHeader>
    <CardContent className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
      <div className="rounded-xl border p-3"><p className="text-xs text-muted-foreground">Perfil</p><p className="mt-1 font-semibold">{String(student.age??'—')} anos · {String(student.gender??'—')}</p></div>
      <div className="rounded-xl border p-3"><p className="flex items-center gap-1 text-xs text-muted-foreground"><Target className="h-3.5 w-3.5"/>Objetivos ativos</p><p className="mt-1 font-semibold">{activeGoals}</p></div>
      <div className="rounded-xl border p-3"><p className="text-xs text-muted-foreground">Última avaliação</p><p className="mt-1 font-semibold">{assessment?String(assessment.assessment_type||'Registrada'):'Não registrada'}</p></div>
      <div className={safety?'rounded-xl border border-amber-500/40 bg-amber-500/5 p-3':'rounded-xl border p-3'}><p className="flex items-center gap-1 text-xs text-muted-foreground">{safety?<AlertTriangle className="h-3.5 w-3.5"/>:<ShieldCheck className="h-3.5 w-3.5"/>}Sinais de segurança</p><p className="mt-1 font-semibold">{safety||'Nenhum'}</p></div>
    </CardContent>
  </Card>
}
