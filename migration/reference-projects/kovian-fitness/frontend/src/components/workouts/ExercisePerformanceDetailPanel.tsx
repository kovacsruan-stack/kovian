import { useEffect,useState } from 'react'
import { Activity, ArrowDownRight, ArrowUpRight, Minus } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Card,CardContent,CardHeader,CardTitle } from '../ui/card'
import { getExercisePerformanceDetail,type ExercisePerformanceDetail } from '../../services/workout.service'
import { formatDate } from '../../lib/utils'

export const ExercisePerformanceDetailPanel=({assignmentId,exerciseId}:{assignmentId:string;exerciseId:string})=>{
 const {t}=useTranslation(['workouts','common']);const [data,setData]=useState<ExercisePerformanceDetail|null>(null);const [loading,setLoading]=useState(true)
 useEffect(()=>{let cancelled=false;setLoading(true);getExercisePerformanceDetail(assignmentId,exerciseId,12).then(v=>{if(!cancelled)setData(v)}).catch(()=>{if(!cancelled)setData(null)}).finally(()=>{if(!cancelled)setLoading(false)});return()=>{cancelled=true}},[assignmentId,exerciseId])
 if(loading)return <Card className="mt-3"><CardContent className="p-4 text-xs text-muted-foreground">{t('performance.detailLoading', 'Carregando histórico detalhado...')}</CardContent></Card>
 if(!data)return null
 const TrendIcon=data.trend==='UP'?ArrowUpRight:data.trend==='DOWN'?ArrowDownRight:Minus
 const trendClass=data.trend==='UP'?'text-emerald-600':data.trend==='DOWN'?'text-amber-600':'text-muted-foreground'
 return <Card className="mt-3">
  <CardHeader className="pb-3"><div className="flex items-center justify-between gap-3"><div><CardTitle className="text-sm flex items-center gap-2"><Activity className="h-4 w-4"/>{t('performance.detailTitle','Histórico por série')}</CardTitle><p className="mt-1 text-xs text-muted-foreground">{data.exerciseName}</p></div><span className={'inline-flex items-center gap-1 text-xs font-semibold '+trendClass}><TrendIcon className="h-3.5 w-3.5"/>{trendLabel(data.trend, (key, fallback) => String(t(key, fallback ?? key)))}</span></div></CardHeader>
  <CardContent className="space-y-4">
   <div className="grid grid-cols-2 gap-2 md:grid-cols-4">
    <Metric label={t('performance.bestLoad','Melhor carga')} value={kg(data.bestLoadKg)}/><Metric label={t('performance.bestVolume','Maior volume')} value={kg(data.bestVolumeKg)}/><Metric label={t('performance.best1rm','1RM estimado')} value={kg(data.bestEstimatedOneRepMaxKg)}/><Metric label={t('performance.totalVolume','Volume total')} value={kg(data.totalVolumeKg)}/>
   </div>
   <div className="grid grid-cols-2 gap-2 md:grid-cols-4"><Metric label={t('performance.sessions','Sessões')} value={String(data.sessionsAnalyzed)}/><Metric label={t('performance.sets','Séries')} value={String(data.setsAnalyzed)}/><Metric label={t('performance.reps','Repetições')} value={String(data.repsAnalyzed)}/><Metric label={t('performance.volumeChange','Variação de volume')} value={pct(data.volumeChangePercent)}/></div>
   <div className="overflow-x-auto rounded-xl border"><table className="w-full min-w-[760px] text-xs"><thead><tr className="border-b bg-muted/40 text-left"><th className="p-2">{t('performance.date','Data')}</th><th className="p-2">Série</th><th className="p-2">Carga</th><th className="p-2">Reps</th><th className="p-2">Volume</th><th className="p-2">RPE</th><th className="p-2">RIR</th><th className="p-2">1RM est.</th></tr></thead><tbody>{data.sets.map(s=><tr key={s.logId+'-'+s.setNumber} className="border-b last:border-0"><td className="p-2 text-muted-foreground">{formatDate(s.workoutDate)}</td><td className="p-2 font-semibold">{s.setNumber}</td><td className="p-2">{kg(s.weightUsed)}</td><td className="p-2">{s.repsCompleted??'—'}</td><td className="p-2">{kg(s.volumeKg)}</td><td className="p-2">{s.rpe??'—'}</td><td className="p-2">{s.rir??'—'}</td><td className="p-2">{kg(s.estimatedOneRepMaxKg)}</td></tr>)}</tbody></table></div>
  </CardContent>
 </Card>
}
const Metric=({label,value}:{label:string;value:string})=><div className="rounded-lg bg-muted/40 p-2"><span className="text-[11px] text-muted-foreground">{label}</span><p className="mt-1 text-sm font-bold">{value}</p></div>
const kg=(v:number|null|undefined)=>v==null?'—':Number(v).toFixed(2)+' kg'
const pct=(v:number|null|undefined)=>v==null?'—':(v>=0?'+':'')+Number(v).toFixed(1)+'%'
const trendLabel=(v:string,t:(key:string,defaultValue?:string)=>unknown)=>v==='UP'?String(t('performance.trend.up','Em evolução')):v==='DOWN'?String(t('performance.trend.down','Em queda')):v==='STABLE'?String(t('performance.trend.stable','Estável')):String(t('performance.trend.insufficient','Dados insuficientes'))
