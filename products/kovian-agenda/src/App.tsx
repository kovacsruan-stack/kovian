import WorkspaceRecords from "./WorkspaceRecords"
const modules = [
  { title: "Agenda", description: "Visualize compromissos e disponibilidade." },
  { title: "Reservas", description: "Organize solicitações e confirmações." },
  { title: "Recorrências", description: "Planeje eventos repetidos." },
  { title: "Lista de espera", description: "Acompanhe pessoas aguardando um horário." },
]

export default function App() {
  return (
    <main className="app-shell">
      <aside className="sidebar">
        <a className="brand" href="#" aria-label="KOVIAN Agenda início"><span className="brand-mark">K</span><span>KOVIAN<span className="brand-sub">ECOSYSTEM</span></span></a>
        <div className="workspace-label">WORKSPACE</div>
        <div className="workspace"><span className="workspace-dot" /> Ambiente de demonstração</div>
        <nav aria-label="Navegação principal">
          <a className="nav-item active" href="#overview"><span>◫</span> Visão geral</a>
          {modules.map((module, index) => <a className="nav-item" href={`#module-${index}`} key={module.title}><span>{['◇','▦','↗','◷'][index % 4]}</span>{module.title}</a>)}
        </nav>
        <div className="sidebar-bottom"><span className="status-dot" /> Fundação MVP <small>v0.1.0</small></div>
      </aside>
      <section className="main-area" id="overview">
        <header className="topbar"><div className="breadcrumb">KOVIAN <span>/</span> {"KOVIAN Agenda"}</div><div className="profile"><span className="profile-avatar">R</span><span>Workspace local</span></div></header>
        <div className="content">
          <div className="eyebrow">KOVIAN ECOSYSTEM <span>•</span> MVP FOUNDATION</div>
          <div className="heading-row"><div><h1>KOVIAN Agenda</h1><p className="lead">Gerencie horários, compromissos, recorrências e lembretes.</p></div><span className="environment-badge"><i /> DEMO</span></div>
          <section className="welcome-panel"><div><span className="panel-kicker">VISÃO GERAL</span><h2>Agendamentos e disponibilidade</h2><p>Uma base inicial para organizar os fluxos principais. Os dados desta tela são demonstrativos e ainda não vêm de um serviço conectado.</p></div><div className="panel-orbit" aria-hidden="true"><span>K</span></div></section>
          <div className="section-heading"><div><h2>Áreas do produto</h2><p>Estrutura inicial dos módulos previstos para o MVP.</p></div><span className="count-pill">{modules.length} módulos</span></div>
          <div className="module-grid">
      <article className="module-card" key="Agenda"><span className="module-index">01</span><h2>Agenda</h2><p>Visualize compromissos e disponibilidade.</p><span className="module-status">Fundação MVP</span></article>
      <article className="module-card" key="Reservas"><span className="module-index">02</span><h2>Reservas</h2><p>Organize solicitações e confirmações.</p><span className="module-status">Fundação MVP</span></article>
      <article className="module-card" key="Recorrências"><span className="module-index">03</span><h2>Recorrências</h2><p>Planeje eventos repetidos.</p><span className="module-status">Fundação MVP</span></article>
      <article className="module-card" key="Lista de espera"><span className="module-index">04</span><h2>Lista de espera</h2><p>Acompanhe pessoas aguardando um horário.</p><span className="module-status">Fundação MVP</span></article>
          </div>
          <WorkspaceRecords productId="kovian-agenda" title="Workspace" /><footer><span>© KOVIAN</span><span>Fundação de interface · Não usar com dados reais</span></footer>
        </div>
      </section>
    </main>
  )
}
