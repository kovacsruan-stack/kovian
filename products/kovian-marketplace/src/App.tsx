import WorkspaceRecords from "./WorkspaceRecords"

const modules = [
  { title: "Parceiros", description: "Registre parceiros e seus canais de contato." },
  { title: "Ofertas", description: "Organize propostas e benefícios disponíveis." },
  { title: "Integrações", description: "Documente conexões previstas com produtos KOVIAN." },
  { title: "Comercial", description: "Acompanhe próximos passos e condições negociadas." },
]

export default function App() {
  return <main className="shell">
    <aside>
      <b>KOVIAN <small>ECOSYSTEM</small></b>
      <p>WORKSPACE</p>
      <label>● Protótipo local</label>
      <nav><a href="#home">Visão geral</a>{modules.map((module, index) => <a href={`#m${index}`} key={module.title}>{module.title}</a>)}</nav>
      <footer>Fundação MVP · v0.1.0</footer>
    </aside>
    <section id="home">
      <header>KOVIAN / KOVIAN Marketplace<span>LOCAL MVP</span></header>
      <div className="content">
        <small>KOVIAN ECOSYSTEM · MARKETPLACE</small>
        <h1>KOVIAN Marketplace</h1>
        <p>Uma base para conectar produtos, parceiros e ofertas do ecossistema.</p>
        <article><small>ESCOPO ATUAL</small><h2>Operação de parceiros</h2><p>Este protótipo permite registrar informações localmente neste navegador. Não processa pagamentos, não publica ofertas e não sincroniza dados com outros usuários.</p></article>
        <h2>Áreas do produto</h2>
        <div className="grid">{modules.map((module, index) => <article id={`m${index}`} key={module.title}><small>0{index + 1}</small><h3>{module.title}</h3><p>{module.description}</p><label>Fundação MVP</label></article>)}</div>
        <WorkspaceRecords productId="kovian-marketplace" title="Parceiros e oportunidades locais" />
        <footer>© KOVIAN · Protótipo local, sem transações reais</footer>
      </div>
    </section>
  </main>
}
