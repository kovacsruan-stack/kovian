import { useEffect,useState } from 'react'
import { AlertTriangle, CheckCircle2, Clock3, RefreshCw, ServerCog } from 'lucide-react'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '../ui/card'
import { getProfessionalOutbox, getProfessionalOutboxSummary, reprocessProfessionalOutbox, type ProfessionalOutboxItem, type ProfessionalOutboxSummary } from '../../services/management.service'
import toast from '../../utils/toast'

export default function ProfessionalOutboxReliabilityCard(){
 const [summary,setSummary]=useState<ProfessionalOutboxSummary|null>(null);const [items,setItems]=useState<ProfessionalOutboxItem[]>([]);const [loading,setLoading]=useState(true);const [status,setStatus]=useState('FAILED')
 const load=async()=>{setLoading(true);try{const [s,p]=await Promise.all([getProfessionalOutboxSummary(),getProfessionalOutbox(status,0,20)]);setSummary(s);setItems(p.content)}catch{toast.error('Não foi possível carregar a confiabilidade operacional.')}finally{setLoading(false)}}
 useEffect(()=>{void load()},[status])
 const reprocess=async(id:string)=>{try{await reprocessProfessionalOutbox(id);toast.success('Evento enviado novamente para processamento.');await load()}catch{toast.error('Não foi possível reprocessar o evento.')}}
 return <Card>
  <CardHeader><div className="flex items-start justify-between gap-3"><div><CardTitle className="flex items-center gap-2"><ServerCog className="h-5 w-5"/>Confiabilidade operacional</CardTitle><CardDescription>Backlog, falhas e eventos que exigem intervenção administrativa.</CardDescription></div><button type="button" onClick={()=>void load()} className="rounded-xl border p-2" aria-label="Atualizar"><RefreshCw className="h-4 w-4"/></button></div></CardHeader>
  <CardContent className="space-y-5">
   {loading&&!summary?<div className="h-24 animate-pulse rounded-xl bg-muted"/>:<>
    <div className="grid gap-3 sm:grid-cols-3 lg:grid-cols-6">{[['Pendentes',summary?.pending],['Processando',summary?.processing],['Falhas',summary?.failed],['Dead letter',summary?.deadLetter],['Processados',summary?.processed],['Prontos',summary?.ready]].map(([label,value])=><div key={String(label)} className="rounded-xl border p-3"><p className="text-xs text-muted-foreground">{label}</p><p className="mt-1 text-xl font-bold">{value??0}</p></div>)}</div>
    <div className="flex flex-wrap gap-2">{['FAILED','DEAD_LETTER','PENDING','PROCESSING'].map(x=><button key={x} type="button" onClick={()=>setStatus(x)} className={`rounded-full border px-3 py-1.5 text-xs font-semibold ${status===x?'border-primary bg-primary/10 text-primary':'border-border text-muted-foreground'}`}>{x}</button>)}</div>
    {items.length===0?<p className="py-5 text-sm text-muted-foreground">Nenhum evento nesta fila.</p>:<div className="space-y-2">{items.map(item=><div key={item.id} className="rounded-xl border p-4"><div className="flex flex-col gap-3 md:flex-row md:items-start md:justify-between"><div><p className="font-semibold">{item.eventType}</p><p className="text-xs text-muted-foreground">Referência: {item.referenceId} · tentativas: {item.attempts}</p>{item.correlationId&&<p className="mt-1 text-[11px] text-muted-foreground">Correlação: {item.correlationId}</p>}{item.lastError&&<p className="mt-2 flex items-start gap-2 text-xs text-destructive"><AlertTriangle className="mt-0.5 h-4 w-4 shrink-0"/>{item.lastError}</p>}</div>{(item.status==='FAILED'||item.status==='DEAD_LETTER')&&<button type="button" onClick={()=>void reprocess(item.id)} className="inline-flex items-center gap-2 rounded-xl bg-primary px-3 py-2 text-xs font-semibold text-primary-foreground"><RefreshCw className="h-4 w-4"/>Reprocessar</button>}</div><div className="mt-3 flex gap-3 text-xs text-muted-foreground">{item.status==='PROCESSED'?<CheckCircle2 className="h-4 w-4"/>:<Clock3 className="h-4 w-4"/>}{item.status}</div></div>)}</div>}
   </>}
  </CardContent>
 </Card>
}