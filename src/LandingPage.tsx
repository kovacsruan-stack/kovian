import { ArrowRight, CalendarDays, Check, ChevronRight, CirclePlay, ShieldCheck, Sparkles, Users, Wallet, Zap } from "lucide-react";
import { KovianLogo } from "./components/KovianLogo";

type LandingPageProps = {
  onSignIn?: (planCode?: string) => void;
  canSubscribe?: boolean;
  notice?: string;
};

const plans = [
  { code: "STARTER", name: "Starter", price: "49,90", note: "Para organizar o essencial", featured: false, features: ["2 pessoas na equipe", "1 unidade", "Agenda e página pública", "Histórico e relatórios básicos"] },
  { code: "PRO", name: "Pro", price: "99,90", note: "Para negócios em crescimento", featured: true, features: ["5 pessoas na equipe", "Até 2 unidades", "Relatórios gerenciais", "Lista de espera e automações básicas", "Cota mensal de recursos de IA"] },
  { code: "BUSINESS", name: "Business", price: "199,90", note: "Para operações maiores", featured: false, features: ["15 pessoas na equipe", "Até 5 unidades", "Relatórios avançados", "Automações avançadas", "Mais recursos de IA"] },
];

export function LandingPage({ onSignIn, canSubscribe = false, notice = "" }: LandingPageProps) {
  const navigateTo = (path: string) => {
    try {
      window.history.pushState({}, "", path);
      window.dispatchEvent(new Event("popstate"));
    } catch {
      window.location.assign("/demo");
    }
  };

  const choosePlan = (code: string) => {
    if (canSubscribe && onSignIn) onSignIn(code);
    else navigateTo("/demo");
  };

  return <main className="marketing-shell">
    {notice && (
      <div style={{
        background: "#eff6ff",
        borderBottom: "1px solid #bfdbfe",
        color: "#1e40af",
        padding: "10px 16px",
        fontSize: "13px",
        display: "flex",
        alignItems: "center",
        justifyContent: "space-between",
        gap: "12px",
      }}>
        <span>{notice}</span>
        <button
          type="button"
          onClick={() => navigateTo("/demo")}
          style={{
            background: "#2563eb",
            color: "#ffffff",
            border: "0",
            padding: "5px 12px",
            borderRadius: "6px",
            fontSize: "12px",
            fontWeight: "600",
            cursor: "pointer",
            whiteSpace: "nowrap",
          }}
        >
          Abrir demonstração
        </button>
      </div>
    )}
    <header className="marketing-nav">
      <a className="marketing-logo" href="/" aria-label="Kovian início" onClick={(e) => { e.preventDefault(); navigateTo("/"); }} style={{ display: "inline-flex", alignItems: "center", gap: "10px" }}>
        <KovianLogo size={36} />
        <strong>KOVIAN</strong>
      </a>
      <nav aria-label="Navegação da página">
        <a href="#recursos">Recursos</a>
        <a href="#como-funciona">Como funciona</a>
        <a href="#planos">Planos</a>
        <button
          type="button"
          onClick={() => navigateTo("/cliente")}
          style={{ background: "transparent", border: 0, padding: 0, color: "#62697b", fontSize: "12px", fontWeight: 650, cursor: "pointer", display: "inline-flex", alignItems: "center", gap: "4px" }}
        >
          <Users size={14} /> Área do Cliente
        </button>
      </nav>
      <div className="marketing-nav-actions">
        <button
          type="button"
          className="marketing-login"
          style={{ background: "transparent", border: "0", cursor: "pointer", display: "inline-flex", alignItems: "center", gap: "5px" }}
          onClick={() => navigateTo("/cliente")}
        >
          <Users size={14} /> Sou Cliente
        </button>
        <button
          type="button"
          className="marketing-button marketing-button-light"
          style={{ minHeight: "36px", padding: "0 14px", fontSize: "12px", display: "inline-flex", alignItems: "center", gap: "6px" }}
          onClick={() => navigateTo("/login")}
        >
          Acesso da Empresa
        </button>
      </div>
    </header>

    <section className="marketing-hero">
      <div className="marketing-hero-copy">
        <p className="marketing-kicker"><Sparkles size={15}/> GESTÃO SIMPLES, OPERAÇÃO ORGANIZADA</p>
        <h1>Seu negócio em ordem. <em>Seu tempo de volta.</em></h1>
        <p className="marketing-lead">Organize clientes, serviços, agenda e gestão em um só lugar. Configure a identidade do seu negócio e compartilhe uma página de agendamento com seus clientes.</p>
        <div className="marketing-hero-actions">
          <button type="button" className="marketing-button" onClick={() => navigateTo("/login")}>
            Entrar como Empresa <ArrowRight size={17}/>
          </button>
          <button type="button" className="marketing-button marketing-button-light" onClick={() => navigateTo("/cliente")}>
            <Users size={17}/> Área do Cliente
          </button>
          <button type="button" className="marketing-button marketing-button-light" style={{ background: "#f8f9ff" }} onClick={() => navigateTo("/demo")}>
            <CirclePlay size={17}/> Demonstração Completa
          </button>
        </div>
        <div className="marketing-trust"><span><Check size={15}/> Portal exclusivo para empresas</span><span><Check size={15}/> Área de consulta para clientes</span><span><Check size={15}/> Isolamento por workspace</span></div>
      </div>
      <div className="marketing-product" aria-label="Prévia ilustrativa do painel Kovian">
        <div className="marketing-product-top"><div><span className="marketing-dot"/><span className="marketing-dot"/><span className="marketing-dot"/></div><small>PAINEL DO NEGÓCIO</small><span className="marketing-product-avatar" style={{ padding: 0, background: "transparent", width: "32px", height: "32px" }}><KovianLogo size={32} /></span></div>
        <div className="marketing-product-body">
          <aside className="marketing-product-rail"><span className="selected"><Wallet size={16}/></span><span><Users size={16}/></span><span><CalendarDays size={16}/></span><span><ActivityIcon/></span></aside>
          <div className="marketing-product-main"><div className="marketing-product-title"><div><small>VISÃO GERAL</small><h3>Bom dia! 👋</h3></div><span>Workspace</span></div>
            <div className="marketing-stat-grid"><div><small>Clientes</small><strong>Organizados</strong><span>Relacionamento</span></div><div><small>Agenda</small><strong>Em um só lugar</strong><span>Compromissos</span></div></div>
            <div className="marketing-agenda"><div className="marketing-agenda-heading"><strong>Próximos passos</strong><span>Configuração</span></div><div><i/><span>Cadastre seu primeiro serviço</span><Check size={15}/></div><div><i/><span>Defina seus horários</span><ChevronRight size={15}/></div><div><i/><span>Compartilhe sua página</span><ChevronRight size={15}/></div></div>
          </div>
        </div>
        <div className="marketing-float"><span><Zap size={17}/></span><div><strong>Feito para começar fácil</strong><small>Configure no seu ritmo</small></div></div>
      </div>
    </section>

    <section className="marketing-benefits" id="recursos">
      <div className="marketing-section-heading"><p className="marketing-kicker">MENOS COMPLEXIDADE</p><h2>O básico bem conectado. O crescimento com estrutura.</h2><p>Comece pelas tarefas que trazem resultado e conheça os outros recursos conforme precisar.</p></div>
      <div className="marketing-benefit-grid">
        <article><span><Users size={21}/></span><h3>Clientes organizados</h3><p>Cadastre contatos, acompanhe informações e preserve o histórico do relacionamento.</p></article>
        <article><span><CalendarDays size={21}/></span><h3>Agenda e disponibilidade</h3><p>Configure serviços e horários e reduza conflitos na organização dos atendimentos.</p></article>
        <article><span><Wallet size={21}/></span><h3>Visão de gestão</h3><p>Acompanhe informações operacionais e use os recursos disponíveis no seu plano.</p></article>
      </div>
    </section>

    <section className="marketing-steps" id="como-funciona">
      <div className="marketing-section-heading"><p className="marketing-kicker">COMECE EM ETAPAS</p><h2>Da primeira configuração ao primeiro agendamento.</h2></div>
      <div className="marketing-step-grid"><article><b>01</b><h3>Escolha seu plano</h3><p>Compare os limites e recursos de cada pacote antes de continuar.</p></article><article><b>02</b><h3>Entre e configure</h3><p>Depois que seu workspace estiver disponível, personalize nome e cor, cadastre serviços e horários.</p></article><article><b>03</b><h3>Publique e use</h3><p>Ative a página de agendamento, cadastre o primeiro cliente e acompanhe o tutorial interativo.</p></article></div>
    </section>

    <section className="marketing-pricing" id="planos">
      <div className="marketing-section-heading"><p className="marketing-kicker">PLANOS KOVIAN</p><h2>Um plano para cada fase do negócio.</h2><p>Valores mensais propostos. A contratação só é concluída após o checkout e a confirmação do pagamento.</p></div>
      <div className="marketing-plan-grid">{plans.map(plan => <article className={plan.featured ? "marketing-plan marketing-plan-featured" : "marketing-plan"} key={plan.code}>
        {plan.featured && <span className="marketing-plan-badge">Bom equilíbrio</span>}
        <h3>{plan.name}</h3><p>{plan.note}</p><div className="marketing-price"><small>R$</small><strong>{plan.price.split(",")[0]}</strong><span>,{plan.price.split(",")[1]}<small>/mês</small></span></div>
        <ul>{plan.features.map(feature => <li key={feature}><Check size={15}/>{feature}</li>)}</ul>
        <button className={plan.featured ? "marketing-button" : "marketing-button marketing-button-light"} onClick={() => choosePlan(plan.code)}>{canSubscribe ? "Escolher " + plan.name : "Experimentar antes"} <ArrowRight size={16}/></button>
      </article>)}</div>
      {!canSubscribe && <p className="marketing-plan-note">A seleção de plano nesta versão abre a demonstração. Para contratar, é necessário configurar autenticação, provisionamento do workspace e checkout no ambiente de produção.</p>}
      {canSubscribe && <p className="marketing-plan-note">O botão encaminha para autenticação OIDC. A criação de usuário depende do cadastro habilitado no provedor, e o checkout só pode começar depois que existir um workspace autorizado.</p>}
    </section>

    <section className="marketing-final-cta">
      <div>
        <p className="marketing-kicker">PRÓXIMO PASSO</p>
        <h2>Veja como o Kovian funciona no dia a dia.</h2>
        <p>Acesse o painel da sua empresa ou consulte seus agendamentos como cliente.</p>
      </div>
      <div style={{ display: "flex", gap: "10px", flexWrap: "wrap" }}>
        <button type="button" className="marketing-button" onClick={() => navigateTo("/login")}>Acesso da Empresa <ArrowRight size={17}/></button>
        <button type="button" className="marketing-button marketing-button-light" onClick={() => navigateTo("/cliente")}>Área do Cliente <Users size={17}/></button>
      </div>
    </section>
    <footer className="marketing-footer">
      <a className="marketing-logo" href="/" onClick={(e) => { e.preventDefault(); navigateTo("/"); }} style={{ display: "inline-flex", alignItems: "center", gap: "8px" }}>
        <KovianLogo size={28} />
        <strong>KOVIAN</strong>
      </a>
      <div style={{ display: "flex", gap: "18px", flexWrap: "wrap", fontSize: "11px" }}>
        <button type="button" onClick={() => navigateTo("/login")} style={{ background: "transparent", border: 0, color: "#62697b", cursor: "pointer", fontSize: "11px" }}>Acesso da Empresa</button>
        <button type="button" onClick={() => navigateTo("/cliente")} style={{ background: "transparent", border: 0, color: "#62697b", cursor: "pointer", fontSize: "11px" }}>Área do Cliente</button>
        <button type="button" onClick={() => navigateTo("/book/minha-empresa")} style={{ background: "transparent", border: 0, color: "#62697b", cursor: "pointer", fontSize: "11px" }}>Agendamento Público</button>
      </div>
      <a href="#planos">Ver planos</a>
    </footer>
    {notice && <p className="marketing-notice" role="status">{notice}</p>}
  </main>;
}

function ActivityIcon() {
  return <CalendarDays size={16}/>;
}
