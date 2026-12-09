import { useEffect, useState } from 'react'
import { Bell, CheckSquare, Clock3, ArrowRight } from 'lucide-react'
import { Link } from 'react-router-dom'
import { getProfessionalCommandCenter, type ProfessionalCommandCenterSummary } from '../../services/management.service'

export function ProfessionalCommandCenterCard() {
 const [data,setData]=useState<ProfessionalCommandCenterSummary|null>(null)
 useEffect(()=>{void getProfessionalCommandCenter().then(setData).catch(()=>{})},[])
 if(!data) return null
 return <section className="rounded-2xl border border-border bg-card p-5 shadow-sm">
  <div className="flex items-center justify-between"><div><h2 className="font-semibold">Central profissional</h2><p className="text-xs text-muted-foreground">Pendências que precisam da sua atenção</p></div><Link to="/tarefas" className="inline-flex items-center gap-1 text-xs font-medium text-primary">Abrir <ArrowRight className="h-3 w-3"/></Link></div>
  <div className="mt-4 grid gap-3 sm:grid-cols-3">
   <Metric icon={CheckSquare} label="Follow-ups" value={data.openFollowUps} />
   <Metric icon={Clock3} label="Vencidos" value={data.dueFollowUps} />
   <Metric icon={Bell} label="Notificações" value={data.unreadNotifications} />
  </div>
 </section>
}
function Metric({icon:Icon,label,value}:{icon:typeof CheckSquare;label:string;value:number}) {
 return <div className="rounded-xl bg-muted/40 p-3"><Icon className="h-4 w-4 text-primary"/><p className="mt-2 text-2xl font-bold">{value}</p><p className="text-xs text-muted-foreground">{label}</p></div>
}
