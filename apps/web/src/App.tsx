import { useState } from "react";
import {
  Activity, ArrowDownRight, ArrowUpRight, Bell, CalendarDays, ChevronDown,
  CircleHelp, Command, CreditCard, LayoutDashboard, Menu, Plus, Search,
  Settings2, Sparkles, Users, Wallet, X, CheckCircle2, Clock3, TrendingUp,
} from "lucide-react";

type NavItem = { label: string; icon: typeof LayoutDashboard };
const navigation: NavItem[] = [
  { label: "Visão geral", icon: LayoutDashboard },
  { label: "Clientes", icon: Users },
  { label: "Agenda", icon: CalendarDays },
  { label: "Financeiro", icon: Wallet },
  { label: "Serviços", icon: Activity },
];
const money = (value: number) => value.toLocaleString("pt-BR", { style: "currency", currency: "BRL", maximumFractionDigits: 0 });

export default function App() {
  const [active, setActive] = useState("Visão geral");
  const [menuOpen, setMenuOpen] = useState(false);
  const [searchOpen, setSearchOpen] = useState(false);
  const [notice, setNotice] = useState("");
  const stats = [
    { label: "Receita do mês", value: money(24850), delta: "+12,8%", positive: true, icon: Wallet, tone: "violet" },
    { label: "Clientes ativos", value: "184", delta: "+8,2%", positive: true, icon: Users, tone: "blue" },
    { label: "Agendamentos", value: "326", delta: "+5,4%", positive: true, icon: CalendarDays, tone: "amber" },
    { label: "A receber", value: money(3280), delta: "12 pendentes", positive: false, icon: CreditCard, tone: "green" },
  ];
  const bookings = [
    { initials: "MC", name: "Mariana Costa", service: "Consultoria inicial", time: "09:00", status: "Confirmado", color: "lilac" },
    { initials: "RA", name: "Rafael Alves", service: "Sessão individual", time: "10:30", status: "Em andamento", color: "blue" },
    { initials: "BF", name: "Beatriz Ferreira", service: "Avaliação de serviço", time: "13:00", status: "Confirmado", color: "peach" },
    { initials: "PL", name: "Pedro Lima", service: "Retorno", time: "14:30", status: "Aguardando", color: "mint" },
  ];
  const setActionNotice = (message: string) => setNotice(message);

  return (
    <div className="app-shell">
      <aside className={`sidebar ${menuOpen ? "sidebar-open" : ""}`}>
        <div className="brand">
          <div className="brand-mark"><Command size={21} strokeWidth={2.5} /></div>
          <div><strong>kovian</strong><span>BUSINESS OS</span></div>
          <button className="icon-button mobile-close" aria-label="Fechar menu" onClick={() => setMenuOpen(false)}><X size={18} /></button>
        </div>
        <button className="workspace-switch" onClick={() => setActionNotice("Seletor de empresas será conectado ao módulo de organizações.")}>
          <div className="workspace-avatar">RK</div><div className="workspace-copy"><strong>Minha empresa</strong><span>Plano profissional</span></div><ChevronDown size={16} />
        </button>
        <div className="nav-caption">ESPAÇO DE TRABALHO</div>
        <nav className="navigation">
          {navigation.map(({ label, icon: Icon }) => <button key={label} className={`nav-item ${active === label ? "active" : ""}`} onClick={() => { setActive(label); setMenuOpen(false); if (label !== "Visão geral") setActionNotice(`${label}: módulo planejado para integração incremental.`); else setNotice(""); }}><Icon size={18} /><span>{label}</span>{label === "Agenda" && <span className="nav-count">4</span>}</button>)}
        </nav>
        <div className="nav-caption tools-caption">FERRAMENTAS</div>
        <nav className="navigation">
          <button className="nav-item" onClick={() => setActionNotice("Relatórios serão habilitados após a integração das fontes de dados.")}><TrendingUp size={18} /><span>Relatórios</span></button>
          <button className="nav-item" onClick={() => setActionNotice("Configurações da empresa serão conectadas à identidade multi-tenant.")}><Settings2 size={18} /><span>Configurações</span></button>
        </nav>
        <div className="sidebar-spacer" />
        <div className="ai-card"><div className="ai-card-icon"><Sparkles size={18} /></div><strong>Conheça o Kovi</strong><p>Seu assistente inteligente para organizar a rotina do negócio.</p><button onClick={() => setActionNotice("Kovi AI será conectado por ferramentas autorizadas e com registro de ações.")}>Explorar Kovi <ArrowUpRight size={14} /></button></div>
        <div className="profile"><div className="profile-avatar">RK</div><div className="profile-copy"><strong>Administrador</strong><span>Workspace principal</span></div><button className="icon-button" aria-label="Ajuda" onClick={() => setActionNotice("Central de ajuda em construção.")}><CircleHelp size={18} /></button></div>
      </aside>
      {menuOpen && <button className="scrim" aria-label="Fechar menu" onClick={() => setMenuOpen(false)} />}
      <main className="main-area">
        <header className="topbar">
          <button className="icon-button mobile-menu" aria-label="Abrir menu" onClick={() => setMenuOpen(true)}><Menu size={20} /></button>
          <div className="breadcrumbs"><span>Workspace</span><span className="crumb-separator">/</span><strong>{active}</strong></div>
          <div className="top-actions">
            <button className="search-trigger" onClick={() => setSearchOpen(!searchOpen)}><Search size={16} /><span>Buscar</span><kbd>⌘ K</kbd></button>
            <button className="icon-button notification-button" aria-label="Notificações" onClick={() => setActionNotice("Você está em dia. As notificações serão integradas aos eventos da plataforma.")}><Bell size={18} /><i /></button>
            <div className="top-avatar">RK</div>
          </div>
        </header>
        {searchOpen && <div className="search-panel"><Search size={18} /><input autoFocus placeholder="Buscar clientes, agenda e financeiro..." onKeyDown={(e) => { if (e.key === "Escape") setSearchOpen(false); }} /><button onClick={() => setSearchOpen(false)}><X size={16} /></button><span>Busca global em breve</span></div>}
        <div className="content">
          <div className="welcome-row"><div><div className="eyebrow"><span className="status-dot" /> TERÇA-FEIRA, 13 DE OUTUBRO</div><h1>Bom dia, vamos organizar? <span>✳</span></h1><p className="subtitle">Aqui está um resumo do que acontece na sua empresa hoje.</p></div><button className="primary-button" onClick={() => setActionNotice("O fluxo de criação será ligado ao módulo correspondente na próxima etapa.")}><Plus size={17} /> Nova atividade</button></div>
          {notice && <div className="notice"><CheckCircle2 size={17} /><span>{notice}</span><button aria-label="Dispensar aviso" onClick={() => setNotice("")}><X size={15} /></button></div>}
          <section className="stats-grid" aria-label="Indicadores da empresa">
            {stats.map(({ label, value, delta, positive, icon: Icon, tone }) => <article className="stat-card" key={label}><div className="stat-top"><span>{label}</span><span className={`stat-icon ${tone}`}><Icon size={18} /></span></div><div className="stat-value">{value}</div><div className={`stat-delta ${positive ? "positive" : "neutral"}`}>{positive ? <ArrowUpRight size={14} /> : <Clock3 size={14} />}<span>{delta}</span>{positive && <span className="delta-context">vs. mês anterior</span>}</div></article>)}
          </section>
          <section className="main-grid">
            <article className="panel revenue-panel"><div className="panel-heading"><div><h2>Visão financeira</h2><p>Acompanhe a movimentação do seu negócio</p></div><button className="select-button" onClick={() => setActionNotice("O filtro de período será conectado aos dados financeiros reais.")}>Últimos 7 dias <ChevronDown size={15} /></button></div><div className="revenue-summary"><strong>R$ 8.420,00</strong><span className="positive"><ArrowUpRight size={14} /> 9,6%</span></div><span className="chart-caption">Receita recebida · valores demonstrativos</span><div className="chart" role="img" aria-label="Gráfico demonstrativo de receita dos últimos sete dias"><div className="chart-guides"><span>R$ 3 mil</span><span>R$ 2 mil</span><span>R$ 1 mil</span><span>R$ 0</span></div><div className="bars">{[36,52,44,72,59,84,66].map((height, i) => <div className="bar-column" key={i}><div className={`bar ${i === 5 ? "bar-highlight" : ""}`} style={{height: `${height}%`}} /><span>{["Seg","Ter","Qua","Qui","Sex","Sáb","Dom"][i]}</span></div>)}</div></div></article>
            <article className="panel agenda-panel"><div className="panel-heading"><div><h2>Agenda de hoje</h2><p>Seus próximos atendimentos</p></div><button className="text-button" onClick={() => { setActive("Agenda"); setActionNotice("Agenda completa: módulo a ser integrado."); }}>Ver agenda <ArrowUpRight size={15} /></button></div><div className="agenda-date"><CalendarDays size={16} /><span>Hoje, 13 de outubro</span><span className="agenda-total">4 compromissos</span></div><div className="booking-list">{bookings.map((booking) => <div className="booking" key={booking.initials}><span className={`booking-avatar ${booking.color}`}>{booking.initials}</span><div className="booking-details"><strong>{booking.name}</strong><span>{booking.service}</span><small><Clock3 size={12} /> {booking.time}</small></div><span className={`booking-status ${booking.status === "Confirmado" ? "confirmed" : booking.status === "Em andamento" ? "in-progress" : "waiting"}`}>{booking.status}</span></div>)}</div></article>
          </section>
          <section className="bottom-grid"><article className="panel activity-panel"><div className="panel-heading"><div><h2>Atividade recente</h2><p>O que aconteceu no workspace</p></div><button className="icon-button" aria-label="Mais opções" onClick={() => setActionNotice("Filtros de atividade serão adicionados com a trilha de auditoria.")}>•••</button></div><div className="activity-row"><span className="activity-icon activity-green"><CheckCircle2 size={17} /></span><div><strong>Pagamento registrado</strong><p>Mensalidade · Cliente demonstrativo</p></div><time>há 12 min</time></div><div className="activity-row"><span className="activity-icon activity-blue"><Users size={17} /></span><div><strong>Novo cliente cadastrado</strong><p>Cadastro de exemplo para a interface</p></div><time>há 38 min</time></div><div className="activity-row"><span className="activity-icon activity-violet"><CalendarDays size={17} /></span><div><strong>Agendamento confirmado</strong><p>Atendimento · 14:30</p></div><time>há 1 h</time></div></article><article className="panel getting-started"><div className="getting-icon"><Sparkles size={20} /></div><div className="getting-copy"><span className="eyebrow">PRÓXIMO PASSO</span><h2>Seu negócio, em um só lugar.</h2><p>Estamos preparando uma base única para clientes, agenda, equipe e financeiro, com módulos ativados conforme o seu negócio.</p><button className="text-button" onClick={() => setActionNotice("O onboarding será construído junto com organizações, permissões e preferências de marca.")}>Conhecer a plataforma <ArrowUpRight size={15} /></button></div></article></section>
          <footer className="footer"><span>© 2026 Kovian</span><span><span className="footer-dot" /> Ambiente de demonstração · dados fictícios</span><span>Feito para simplificar negócios <span className="footer-heart">♥</span></span></footer>
        </div>
      </main>
    </div>
  );
}
