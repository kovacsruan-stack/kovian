import {useEffect,useState} from 'react'
import {AlertTriangle,CalendarDays,CreditCard,RefreshCw,Users2} from 'lucide-react'
import {Card,CardContent} from '../components/ui/card'
import {getOperationsHome,type OperationsHome} from '../services/operations.service'
import {Link} from 'react-router-dom'
export default function Operations(){
 const [data,setData]=useState<OperationsHome|null>(null);const [loading,setLoading]=useState(true)
 const load=async()=>{setLoading(true);try{setData(await getOperationsHome())}finally{setLoading(false)}}
 useEffect(()=>{void load()},[])
 if(loading&&!data)return <div className="p-6">Carregando central operacional...</div>
 if(!data)return <div className="p-6">Não foi possível carregar a central operacional.</div>
 const cards: Array<[string, number, string, typeof AlertTriangle]> = [['Ações pendentes',data.actions.total,'/relacionamento',AlertTriangle],['Alunos ativos',data.students.active,'/alunos',Users2],['Sessões hoje',data.today.scheduled,'/calendario',CalendarDays],['Pagamentos vencidos',data.actions.overduePayments,'/financeiro',CreditCard]]
 return <div className="mx-auto max-w-7xl space-y-6"><header className="flex items-center justify-between"><div><p className="text-xs font-bold uppercase tracking-widest text-emerald-600">Operação</p><h1 className="text-3xl font-bold">Central operacional</h1><p className="mt-1 text-sm text-muted-foreground">O que precisa da sua atenção hoje.</p></div><button onClick={()=>void load()} className="inline-flex items-center gap-2 rounded-xl border px-4 py-2 text-sm"><RefreshCw className="h-4 w-4"/>Atualizar</button></header>
 <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">{cards.map(([title,value,to,Icon])=>{const I=Icon as typeof AlertTriangle;return <Link key={String(title)} to={String(to)}><Card className="h-full transition hover:-translate-y-0.5"><CardContent className="p-5"><I className="h-5 w-5 text-emerald-600"/><p className="mt-4 text-sm text-muted-foreground">{String(title)}</p><p className="text-3xl font-bold">{String(value)}</p></CardContent></Card></Link>})}</div>
 <div className="grid gap-6 lg:grid-cols-2"><Card><CardContent className="p-6"><h2 className="font-bold">Precisa de atenção</h2><div className="mt-4 space-y-2">{data.attention.length?data.attention.slice(0,8).map(a=><Link key={String(a.id)} to={`/alunos/${String(a.client_id)}/360`} className="block rounded-xl border p-3 hover:bg-muted"><div className="flex justify-between text-sm"><strong>{String(a.severity)}</strong><span>{String(a.alert_type)}</span></div><p className="mt-1 text-xs text-muted-foreground">{String(a.reason??'Revisar aluno')}</p></Link>):<p className="text-sm text-muted-foreground">Nenhum alerta prioritário.</p>}</div></CardContent></Card>
 <Card><CardContent className="p-6"><h2 className="font-bold">Próximas renovações</h2><div className="mt-4 space-y-2">{data.expiringMemberships.length?data.expiringMemberships.slice(0,8).map(m=><Link key={String(m.id)} to={`/alunos/${String(m.client_id)}/360`} className="flex items-center justify-between rounded-xl border p-3 text-sm hover:bg-muted"><span>{String(m.first_name)} {String(m.last_name)}</span><span className="text-muted-foreground">{String(m.end_date)}</span></Link>):<p className="text-sm text-muted-foreground">Nenhuma renovação nos próximos 14 dias.</p>}</div></CardContent></Card></div>
 <div className="grid gap-4 md:grid-cols-3"><Metric title="Receita hoje" value={data.finance.revenue_today}/><Metric title="Despesas hoje" value={data.finance.expenses_today}/><Metric title="Despesas pendentes" value={data.finance.pending_expenses}/></div>
 </div>
}
function Metric({title,value}:{title:string,value:number}){return <Card><CardContent className="p-5"><p className="text-sm text-muted-foreground">{String(title)}</p><p className="mt-1 text-2xl font-bold">R$ {Number(value??0).toLocaleString('pt-BR',{minimumFractionDigits:2})}</p></CardContent></Card>}
