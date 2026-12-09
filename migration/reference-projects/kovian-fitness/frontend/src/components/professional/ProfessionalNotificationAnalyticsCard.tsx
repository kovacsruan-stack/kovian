import { useEffect,useState } from 'react'
import { BarChart3 } from 'lucide-react'
import { getProfessionalNotificationAnalytics,type ProfessionalNotificationAnalytics } from '../../services/management.service'

export default function ProfessionalNotificationAnalyticsCard(){
 const [data,setData]=useState<ProfessionalNotificationAnalytics|null>(null)
 useEffect(()=>{void getProfessionalNotificationAnalytics(30).then(setData).catch(()=>{})},[])
 if(!data)return null
 const entries=Object.entries(data.byType)
 return <section className="rounded-2xl border border-border bg-card p-5 shadow-soft"><div className="flex items-center gap-2"><BarChart3 className="h-5 w-5 text-primary"/><div><h2 className="font-bold">Comunicação operacional</h2><p className="text-xs text-muted-foreground">Notificações geradas nos últimos {data.days} dias</p></div></div><div className="mt-4 grid gap-3 sm:grid-cols-2"><Metric label="Total" value={data.total}/><Metric label="Não lidas" value={data.unread}/></div>{entries.length>0&&<div className="mt-4 space-y-2">{entries.slice(0,6).map(([type,count])=><div key={type} className="flex items-center justify-between rounded-xl bg-muted/30 px-3 py-2 text-xs"><span className="font-medium">{type}</span><span className="font-bold">{count}</span></div>)}</div>}</section>
}
function Metric({label,value}:{label:string;value:number}){return <div className="rounded-xl bg-muted/40 p-3"><p className="text-xl font-bold">{value}</p><p className="text-xs text-muted-foreground">{label}</p></div>}
