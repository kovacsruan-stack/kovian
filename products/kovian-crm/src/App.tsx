import WorkspaceRecords from "./WorkspaceRecords"
const modules = [
  { title: "Leads e contatos", description: "Organize empresas, pessoas, origem e responsável." },
  { title: "Pipeline comercial", description: "Acompanhe oportunidades por etapa e valor." },
  { title: "Follow-ups", description: "Priorize retornos e atividades por vencimento." },
  { title: "Conversão", description: "Visualize evolução do funil e resultados." },
]

export default function App() {
  return (
    <main className="app-shell">
      <aside className="sidebar">
        <a className="brand" href="#" aria-label="KOVIAN CRM início"><span className="brand-mark">K</span><span>KOVIAN<span className="brand-sub">ECOSYSTEM</span></span></a>
        <div className="workspace-label">WORKSPACE</div>
        <div className="workspace"><span className="workspace-dot" /> Ambiente de demonstração</div>
        <nav aria-label="Navegação principal">
          <a className="nav-item active" href="#overview"><span>◫</span> Visão geral</a>
          {modules.map((module, index) => <a className="nav-item" href={`#module-${index}`} key={module.title}><span>{['◇','▦','↗','◷'][index % 4]}</span>{module.title}</a>)}
        </nav>
        <div className="sidebar-bottom"><span className="status-dot" /> Fundação MVP <small>v0.1.0</small></div>
      </aside>
      <section className="main-area" id="overview">
        <header className="topbar"><div className="breadcrumb">KOVIAN <span>/</span> {"KOVIAN CRM"}</div><div className="profile"><span className="profile-avatar">R</span><span>Workspace local</span></div></header>
        <div className="content">
          <div className="eyebrow">KOVIAN ECOSYSTEM <span>•</span> MVP FOUNDATION</div>
          <div className="heading-row"><div><h1>KOVIAN CRM</h1><p className="lead">Centralize leads, contatos, oportunidades e próximos passos comerciais.</p></div><span className="environment-badge"><i /> DEMO</span></div>
          <section className="welcome-panel"><div><span className="panel-kicker">VISÃO GERAL</span><h2>Relacionamento e vendas</h2><p>Uma base inicial para organizar os fluxos principais. Os dados desta tela são demonstrativos e ainda não vêm de um serviço conectado.</p></div><div className="panel-orbit" aria-hidden="true"><span>K</span></div></section>
          <div className="section-heading"><div><h2>Áreas do produto</h2><p>Estrutura inicial dos módulos previstos para o MVP.</p></div><span className="count-pill">{modules.length} módulos</span></div>
          <div className="module-grid">
      <article className="module-card" key="Leads e contatos"><span className="module-index">01</span><h2>Leads e contatos</h2><p>Organize empresas, pessoas, origem e responsável.</p><span className="module-status">Fundação MVP</span></article>
      <article className="module-card" key="Pipeline comercial"><span className="module-index">02</span><h2>Pipeline comercial</h2><p>Acompanhe oportunidades por etapa e valor.</p><span className="module-status">Fundação MVP</span></article>
      <article className="module-card" key="Follow-ups"><span className="module-index">03</span><h2>Follow-ups</h2><p>Priorize retornos e atividades por vencimento.</p><span className="module-status">Fundação MVP</span></article>
      <article className="module-card" key="Conversão"><span className="module-index">04</span><h2>Conversão</h2><p>Visualize evolução do funil e resultados.</p><span className="module-status">Fundação MVP</span></article>
          </div>
          <WorkspaceRecords productId="kovian-crm" title="Workspace" /><footer><span>© KOVIAN</span><span>Fundação de interface · Não usar com dados reais</span></footer>
        </div>
      </section>
    </main>
  )
}
