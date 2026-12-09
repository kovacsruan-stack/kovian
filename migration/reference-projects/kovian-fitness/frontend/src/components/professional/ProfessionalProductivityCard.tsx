import { useEffect,useState } from 'react'
import { BarChart3, CheckCircle2, Clock3 } from 'lucide-react'
import { getProfessionalProductivity,type ProfessionalProductivitySummary } from '../../services/management.service'

export default function ProfessionalProductivityCard(){
 const [data,setData]=useState<ProfessionalProductivitySummary|null>(null)
 useEffect(()=>{void getProfessionalProductivity().then(setData).catch(()=>{})},[])
 if(!data)return null
 return <section className="rounded-2xl border border-border bg-card p-5 shadow-soft"><div className="flex items-center gap-3"><div className="rounded-xl bg-primary/10 p-2"><BarChart3 className="h-5 w-5 text-primary"/></div><div><h2 className="font-bold">Produtividade</h2><p className="text-xs text-muted-foreground">Acompanhamento operacional dos últimos 7 dias</p></div></div><div className="mt-4 grid gap-3 sm:grid-cols-3"><Metric icon={CheckCircle2} label="Concluídos hoje" value={data.completedToday}/><Metric icon={Clock3} label="Pendências hoje" value={data.dueToday}/><Metric icon={BarChart3} label="Conclusão 7 dias" value={`${data.completionRate}%`}/></div></section>
}
function Metric({icon:Icon,label,value}:{icon:typeof CheckCircle2;label:string;value:number|string}){return <div className="rounded-xl bg-muted/40 p-3"><Icon className="h-4 w-4 text-primary"/><p className="mt-2 text-xl font-bold">{value}</p><p className="text-xs text-muted-foreground">{label}</p></div>}
