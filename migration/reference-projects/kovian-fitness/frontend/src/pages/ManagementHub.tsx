import { ArrowRight, BarChart3, CalendarDays, DollarSign, HeartPulse, ListTodo, Megaphone, ShieldCheck, ShoppingBag, Users2, Dumbbell, Building2 } from 'lucide-react'
import { Link } from 'react-router-dom'

const groups: Array<{title:string;description:string;items:Array<[string,string,string,typeof BarChart3]>}> = [
  { title:'Operação', description:'O que precisa acontecer hoje para os alunos e atendimentos avançarem.', items:[
    ['Central operacional','Pendências, prioridades e ações do dia.','/operacao',ListTodo],
    ['Alunos','Cadastro, histórico e visão 360 de cada aluno.','/alunos',Users2],
    ['Agenda e sessões','Organize horários, sessões e atendimento.','/calendario',CalendarDays],
    ['Treinamento','Prescrição, programas, exercícios e progressão.','/trainer-workouts',Dumbbell],
  ]},
  { title:'Crescimento', description:'Aquisição, relacionamento e produtos em um fluxo único.', items:[
    ['Comercial','Página pública, leads e funil de aquisição.','/comercial',Megaphone],
    ['Relacionamento','Check-ins, retenção, mensagens e automações.','/relacionamento',HeartPulse],
    ['Produtos e conteúdo','Cursos, produtos digitais e materiais.','/conteudo',ShoppingBag],
  ]},
  { title:'Gestão', description:'Controle financeiro, estoque, indicadores e equipe.', items:[
    ['Financeiro','Recebimentos, despesas, caixa e contas a pagar.','/financeiro',DollarSign],
    ['Estoque','Produtos, saldo, alertas e movimentações.','/estoque',ShoppingBag],
    ['Unidades','Filiais, espaços e separação operacional.','/unidades',Building2],
    ['Análises','Indicadores operacionais e visão de desempenho.','/analytics',BarChart3],
    ['Equipe e permissões','Funções, membros e comissões.','/equipe',ShieldCheck],
  ]},
]

export default function ManagementHub(){
 return <div className="mx-auto max-w-7xl space-y-8">
  <header className="relative overflow-hidden rounded-3xl bg-gradient-to-br from-emerald-600 via-emerald-600 to-teal-700 p-6 text-white shadow-soft-lg md:p-8">
   <div className="relative z-10 max-w-3xl">
    <p className="text-xs font-bold uppercase tracking-[0.18em] text-emerald-100">KOVIAN Fitness</p>
    <h1 className="mt-2 text-3xl font-bold tracking-tight md:text-4xl">Central de gestão</h1>
    <p className="mt-3 text-sm leading-6 text-emerald-50 md:text-base">Uma entrada única para operar alunos, crescimento e gestão do negócio sem espalhar a rotina por dezenas de telas.</p>
   </div>
   <div className="absolute -right-16 -top-20 h-56 w-56 rounded-full bg-white/10 blur-2xl"/>
  </header>
  {groups.map(group=><section key={group.title} className="space-y-4">
   <div><h2 className="text-lg font-bold tracking-tight">{group.title}</h2><p className="mt-1 text-sm text-muted-foreground">{group.description}</p></div>
   <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
    {group.items.map(([title,description,to,Icon])=>{const I=Icon as typeof BarChart3;return <Link key={String(title)} to={to as string} className="group flex min-h-36 flex-col rounded-2xl border border-border bg-card p-5 shadow-soft transition hover:-translate-y-0.5 hover:border-emerald-300 hover:shadow-md focus:outline-none focus:ring-2 focus:ring-emerald-500 focus:ring-offset-2">
      <div className="flex items-start justify-between gap-3"><div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-emerald-50 text-emerald-600"><I className="h-5 w-5"/></div><ArrowRight className="mt-1 h-4 w-4 text-muted-foreground transition group-hover:translate-x-1 group-hover:text-emerald-600"/></div>
      <h3 className="mt-4 text-sm font-bold group-hover:text-emerald-700">{title as string}</h3>
      <p className="mt-1 text-xs leading-5 text-muted-foreground">{description as string}</p>
      <span className="mt-auto pt-4 text-xs font-semibold text-emerald-600">Abrir {title as string}</span>
    </Link>})}
   </div>
  </section>)}
 </div>
}
