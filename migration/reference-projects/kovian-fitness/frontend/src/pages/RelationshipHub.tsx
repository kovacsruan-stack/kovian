import { Bell, HeartPulse, MessageSquare, Zap, ArrowRight, ShieldAlert } from 'lucide-react'
import { Link } from 'react-router-dom'

const items = [
  { title: 'Mensagens', description: 'Converse diretamente com seus alunos e acompanhe o histórico de comunicação.', to: '/comunicacoes', icon: MessageSquare },
  { title: 'Notificações', description: 'Acompanhe avisos, eventos, pagamentos, treinos e sinais importantes.', to: '/notifications', icon: Bell },
  { title: 'Automações', description: 'Crie regras para acompanhar inatividade, vencimentos e outros eventos.', to: '/automacoes', icon: Zap },
  { title: 'Retenção e check-ins', description: 'Monitore sinais de risco, check-ins e alertas de retenção dos alunos.', to: '/checkins', icon: ShieldAlert },
]

export default function RelationshipHub() {
  return (
    <div className="mx-auto max-w-7xl space-y-6">
      <header className="rounded-3xl border border-border bg-card p-6 shadow-soft md:p-8">
        <div className="flex items-start gap-4">
          <div className="rounded-2xl bg-emerald-50 p-3 text-emerald-600"><HeartPulse className="h-6 w-6" /></div>
          <div>
            <p className="text-xs font-bold uppercase tracking-[0.16em] text-emerald-600">Relacionamento</p>
            <h1 className="mt-2 text-2xl font-bold tracking-tight md:text-3xl">Alunos e relacionamento</h1>
            <p className="mt-2 max-w-2xl text-sm leading-6 text-muted-foreground">Centralize comunicação, notificações, automações e acompanhamento de retenção em um único ponto de entrada.</p>
          </div>
        </div>
      </header>
      <section className="grid gap-4 sm:grid-cols-2">
        {items.map(({ title, description, to, icon: Icon }) => (
          <Link key={title} to={to} className="group rounded-2xl border border-border bg-card p-5 shadow-soft transition hover:-translate-y-0.5 hover:border-emerald-200 hover:shadow-md">
            <div className="flex items-start gap-4">
              <div className="rounded-xl bg-emerald-50 p-3 text-emerald-600"><Icon className="h-5 w-5" /></div>
              <div className="min-w-0 flex-1">
                <h2 className="font-bold group-hover:text-emerald-700">{title}</h2>
                <p className="mt-1 text-sm leading-6 text-muted-foreground">{description}</p>
                <span className="mt-4 inline-flex items-center gap-2 text-sm font-semibold text-emerald-600">Abrir <ArrowRight className="h-4 w-4" /></span>
              </div>
            </div>
          </Link>
        ))}
      </section>
      <section className="rounded-2xl border border-emerald-100 bg-emerald-50/60 p-5">
        <p className="text-sm font-semibold text-emerald-900">Fluxo operacional</p>
        <p className="mt-1 text-sm leading-6 text-emerald-800">Check-in → sinal de risco → alerta de retenção → comunicação → automação → acompanhamento.</p>
      </section>
    </div>
  )
}
