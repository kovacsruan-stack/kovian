import { ArrowRight, BookOpen, ExternalLink, Funnel, Megaphone, ShoppingBag, UsersRound } from 'lucide-react'
import { Link } from 'react-router-dom'
import { useEffect, useState } from 'react'
import api from '../services/api'

type Lead=Record<string,unknown>

const cards=[
 {title:'Página pública',description:'Apresente seu trabalho, serviços e produtos e transforme visitas em contatos.',to:'/comercial/marketplace',icon:Megaphone},
 {title:'Leads e funil',description:'Acompanhe contatos comerciais e consulte a operação do funil de aquisição.',to:'/relacionamento',icon:Funnel},
 {title:'Produtos e cursos',description:'Crie produtos digitais, cursos e aulas para ampliar sua jornada comercial.',to:'/conteudo',icon:BookOpen},
 {title:'Compras e ofertas',description:'Consulte produtos e registros de compras na central avançada.',to:'/conteudo',icon:ShoppingBag},
]

export default function CommercialHub(){
 const [leads,setLeads]=useState<Lead[]>([])
 const [loading,setLoading]=useState(true)
 useEffect(()=>{api.get('/crm/pipeline').then(r=>setLeads((r.data?.leads??[]) as Lead[])).catch(()=>setLeads([])).finally(()=>setLoading(false))},[])
 const stages=leads.reduce<Record<string,number>>((acc,lead)=>{const key=String(lead.stageName??lead.stage_name??lead.stage??'Sem etapa');acc[key]=(acc[key]??0)+1;return acc},{})
 return <div className="mx-auto max-w-7xl space-y-6">
  <header className="rounded-3xl border border-border bg-card p-6 shadow-soft md:p-8">
   <p className="text-xs font-bold uppercase tracking-[0.16em] text-emerald-600">Crescimento</p>
   <h1 className="mt-2 text-2xl font-bold tracking-tight md:text-3xl">Central comercial</h1>
   <p className="mt-2 max-w-2xl text-sm leading-6 text-muted-foreground">Da primeira visita ao produto: página pública, leads, funil, ofertas e conteúdo comercial em um único fluxo.</p>
  </header>
  <section className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
   {cards.map(({title,description,to,icon:Icon})=><Link key={title} to={to} className="group rounded-2xl border border-border bg-card p-5 shadow-soft transition hover:-translate-y-0.5 hover:border-emerald-200 hover:shadow-md"><div className="rounded-xl bg-emerald-50 p-3 text-emerald-600 w-fit"><Icon className="h-5 w-5"/></div><h2 className="mt-4 font-bold group-hover:text-emerald-700">{title}</h2><p className="mt-1 text-sm leading-6 text-muted-foreground">{description}</p><span className="mt-4 inline-flex items-center gap-2 text-sm font-semibold text-emerald-600">Abrir <ArrowRight className="h-4 w-4"/></span></Link>)}
  </section>
  <section className="grid gap-4 lg:grid-cols-[1.5fr_1fr]">
   <div className="rounded-2xl border border-border bg-card p-5 shadow-soft"><div className="flex items-center justify-between gap-3"><div><h2 className="font-bold">Funil atual</h2><p className="text-xs text-muted-foreground">Leads captados pela plataforma.</p></div><Link to="/relacionamento" className="text-xs font-semibold text-emerald-600">Gerenciar</Link></div>{loading?<div className="mt-5 h-32 animate-pulse rounded-xl bg-muted"/>:Object.keys(stages).length?<div className="mt-5 grid gap-3 sm:grid-cols-2">{Object.entries(stages).map(([stage,count])=><div key={stage} className="rounded-xl border p-4"><p className="text-xs text-muted-foreground">{stage}</p><p className="mt-1 text-2xl font-bold">{count}</p></div>)}</div>:<div className="mt-5 rounded-xl bg-muted/40 p-5 text-sm text-muted-foreground">Nenhum lead captado ainda.</div>}</div>
   <div className="rounded-2xl border border-border bg-card p-5 shadow-soft"><div className="flex items-center gap-3"><UsersRound className="h-5 w-5 text-emerald-600"/><div><h2 className="font-bold">Próximo passo</h2><p className="text-xs text-muted-foreground">Converta aquisição em relacionamento.</p></div></div><div className="mt-5 space-y-3 text-sm"><p>1. Publique sua página.</p><p>2. Capte o lead.</p><p>3. Trabalhe o funil.</p><p>4. Direcione para produtos ou atendimento.</p></div><Link to="/relacionamento" className="mt-5 inline-flex items-center gap-2 rounded-xl bg-emerald-600 px-4 py-2.5 text-sm font-semibold text-white">Ir para relacionamento <ExternalLink className="h-4 w-4"/></Link></div>
  </section>
 </div>
}
