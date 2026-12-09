import { useEffect,useState } from 'react'
import { Flame, Target, TrendingUp } from 'lucide-react'
import { getClientAdherence,type AdherenceResponse } from '../../services/adherence.service'
import toast from '../../utils/toast'
import { getApiErrorMessage } from '../../utils/errorHandler'
export default function AdherencePanel({clientId}:{clientId:string}){
 const [data,setData]=useState<AdherenceResponse|null>(null)
 useEffect(()=>{getClientAdherence(clientId).then(setData).catch(e=>toast.error(getApiErrorMessage(e,'Não foi possível carregar a aderência.')))},[clientId])
 if(!data)return <section className="rounded-2xl border border-border bg-card p-5"><div className="h-24 animate-pulse rounded-xl bg-muted"/></section>
 return <section className="rounded-2xl border border-border bg-card p-5"><div className="flex items-center gap-2"><TrendingUp className="h-5 w-5 text-primary"/><div><h2 className="font-bold">Aderência ao treino</h2><p className="text-xs text-muted-foreground">Últimos {data.windowDays} dias</p></div></div><div className="mt-5 grid gap-3 sm:grid-cols-3"><div className="rounded-xl bg-muted p-4"><p className="text-xs text-muted-foreground">Aderência</p><p className="mt-1 text-2xl font-bold">{data.adherencePercent}%</p><p className="text-xs text-muted-foreground">{data.completedSessions}/{data.expectedSessions||0} sessões</p></div><div className="rounded-xl bg-muted p-4"><p className="flex items-center gap-1 text-xs text-muted-foreground"><Flame className="h-3.5 w-3.5"/>Streak atual</p><p className="mt-1 text-2xl font-bold">{data.currentStreakDays} dias</p></div><div className="rounded-xl bg-muted p-4"><p className="flex items-center gap-1 text-xs text-muted-foreground"><Target className="h-3.5 w-3.5"/>Melhor streak</p><p className="mt-1 text-2xl font-bold">{data.bestStreakDays} dias</p></div></div></section>
}