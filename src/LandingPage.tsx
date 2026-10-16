import { useState } from "react";
import { ArrowRight, CalendarDays, Check, ChevronRight, CirclePlay, ShieldCheck, Sparkles, Users, Wallet, Zap } from "lucide-react";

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
  const [language, setLanguage] = useState<"pt" | "en">(() => localStorage.getItem("kovian-language") === "en" ? "en" : "pt");
  const t = (pt: string, en: string) => language === "en" ? en : pt;
  const changeLanguage = (next: "pt" | "en") => { setLanguage(next); localStorage.setItem("kovian-language", next); };

  const navigateTo = (path: string) => {
    if (path === "/demo") {
      window.location.assign("/demo");
      return;
    }
    window.history.pushState({}, "", path);
    window.dispatchEvent(new Event("popstate"));
  };

  const choosePlan = (code: string) => {
    if (canSubscribe && onSignIn) onSignIn(code);
    else window.location.assign("/demo");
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
          onClick={() => window.location.assign("/demo")}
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
      <a className="marketing-logo" href="/" aria-label="Kovian início" onClick={(e) => { e.preventDefault(); navigateTo("/"); }}><span><ShieldCheck size={22}/></span><strong>KOVIAN</strong></a>
      <nav aria-label="Navegação da página"><a href="#recursos">{t("Recursos", "Features")}</a><a href="#como-funciona">{t("Como funciona", "How it works")}</a><a href="#planos">{t("Planos", "Plans")}</a></nav>
      <div className="marketing-nav-actions"><label className="kovian-language-switch" style={{ display: "inline-flex", alignItems: "center", gap: 6, fontSize: 12 }}><span aria-hidden="true">🌐</span><select aria-label={t("Idioma", "Language")} value={language} onChange={event => changeLanguage(event.target.value as "pt" | "en")} style={{ minHeight: 34, borderRadius: 8, border: "1px solid #d8dce5", padding: "0 8px", background: "white", color: "#222" }}><option value="pt">Português</option><option value="en">English</option></select></label>
        <button type="button" className="marketing-login" style={{ background: "transparent", border: "0", cursor: "pointer" }} onClick={() => window.location.assign("/demo")}>{t("Ver demonstração", "View demo")}</button>
        {canSubscribe && onSignIn ? (
          <button className="marketing-button marketing-button-light" onClick={() => onSignIn()}>{t("Entrar", "Sign in")}</button>
        ) : onSignIn ? (
          <button type="button" className="marketing-button marketing-button-light" style={{ minHeight: "36px", padding: "0 12px", fontSize: "11px" }} onClick={() => onSignIn()}>{t("Verificar configuração", "Check configuration")}</button>
        ) : (
          <button type="button" className="marketing-button marketing-button-light" style={{ minHeight: "36px", padding: "0 12px", fontSize: "11px" }} onClick={() => navigateTo("/book/minha-empresa")}>{t("Agendamento público", "Public booking")}</button>
        )}
      </div>
    </header>

    <section className="marketing-hero">
      <div className="marketing-hero-copy">
        <p className="marketing-kicker"><Sparkles size={15}/> GESTÃO SIMPLES, OPERAÇÃO ORGANIZADA</p>
        <h1 style={{ textWrap: "balance" }}>{t("{t("Seu negócio em ordem.", "Your business, organized.")} <em>{t("Seu tempo de volta.", "Your time, back.")}</em>", "Your business, organized. <em>Your time, back.</em>")}</h1>
        <p className="marketing-lead">{t("{t("Organize clientes, serviços, agenda e gestão em um só lugar. Configure a identidade do seu negócio e compartilhe uma página de agendamento com seus clientes.", "Manage customers, services, scheduling, and operations in one place. Customize your business identity and share a booking page with customers.")}", "Manage customers, services, scheduling, and operations in one place. Customize your business identity and share a booking page with customers.")}</p>
        <div className="marketing-hero-actions">
          <a className="marketing-button" href="#planos">Conhecer os planos <ArrowRight size={17}/></a>
          <button type="button" className="marketing-button marketing-button-light" onClick={() => navigateTo("/demo")}><CirclePlay size={17}/> Experimentar demonstração</button>
        </div>
        <div className="marketing-trust"><span><Check size={15}/> Comece pelo essencial</span><span><Check size={15}/> Acompanhe seu progresso</span><span><Check size={15}/> Dados por workspace</span></div>
      </div>
      <div className="marketing-product" aria-label="Prévia ilustrativa do painel Kovian">
        <div className="marketing-product-top"><div><span className="marketing-dot"/><span className="marketing-dot"/><span className="marketing-dot"/></div><small>{t("PAINEL DO NEGÓCIO", "BUSINESS DASHBOARD")}</small><span className="marketing-product-avatar">K</span></div>
        <div className="marketing-product-body">
          <aside className="marketing-product-rail"><span className="selected"><Wallet size={16}/></span><span><Users size={16}/></span><span><CalendarDays size={16}/></span><span><ActivityIcon/></span></aside>
          <div className="marketing-product-main"><div className="marketing-product-title"><div><small>{t("VISÃO GERAL", "OVERVIEW")}</small><h3>{t("Bom dia! 👋", "Good morning! 👋")}</h3></div><span>Workspace</span></div>
            <div className="marketing-stat-grid"><div><small>{t("Clientes", "Customers")}</small><strong>{t("Organizados", "Organized")}</strong><span>{t("Relacionamento", "Relationships")}</span></div><div><small>{t("Agenda", "Schedule")}</small><strong>{t("Em um só lugar", "All in one place")}</strong><span>{t("Compromissos", "Appointments")}</span></div></div>
            <div className="marketing-agenda"><div className="marketing-agenda-heading"><strong>{t("Próximos passos", "Next steps")}</strong><span>{t("Configuração", "Setup")}</span></div><div><i/><span>{t("Cadastre seu primeiro serviço", "Add your first service")}</span><Check size={15}/></div><div><i/><span>{t("Defina seus horários", "Set your availability")}</span><ChevronRight size={15}/></div><div><i/><span>{t("Compartilhe sua página", "Share your page")}</span><ChevronRight size={15}/></div></div>
          </div>
        </div>
        <div className="marketing-float"><span><Zap size={17}/></span><div><strong>{t("Feito para começar fácil", "Easy to get started")}</strong><small>{t("Configure no seu ritmo", "Set it up at your pace")}</small></div></div>
      </div>
    </section>

    <section className="marketing-benefits" id="recursos">
      <div className="marketing-section-heading"><p className="marketing-kicker">{t("MENOS COMPLEXIDADE", "LESS COMPLEXITY")}</p><h2>{t("O básico bem conectado. O crescimento com estrutura.", "The essentials connected. Growth with structure.")}</h2><p>{t("Comece pelas tarefas que trazem resultado e conheça os outros recursos conforme precisar.", "Start with the tasks that deliver results and explore other features as you need them.")}</p></div>
      <div className="marketing-benefit-grid">
        <article><span><Users size={21}/></span><h3>{t("Clientes organizados", "Organized customers")}</h3><p>{t("Cadastre contatos, acompanhe informações e preserve o histórico do relacionamento.", "Save contacts, track information, and keep relationship history.")}</p></article>
        <article><span><CalendarDays size={21}/></span><h3>{t("Agenda e disponibilidade", "Scheduling and availability")}</h3><p>{t("Configure serviços e horários e reduza conflitos na organização dos atendimentos.", "Set up services and availability to reduce scheduling conflicts.")}</p></article>
        <article><span><Wallet size={21}/></span><h3>{t("Visão de gestão", "Management overview")}</h3><p>{t("Acompanhe informações operacionais e use os recursos disponíveis no seu plano.", "Track operational information and use the features included in your plan.")}</p></article>
      </div>
    </section>

    <section className="marketing-steps" id="como-funciona">
      <div className="marketing-section-heading"><p className="marketing-kicker">{t("COMECE EM ETAPAS", "GET STARTED STEP BY STEP")}</p><h2>{t("Da primeira configuração ao primeiro agendamento.", "From initial setup to your first booking.")}</h2></div>
      <div className="marketing-step-grid"><article><b>01</b><h3>{t("Escolha seu plano", "Choose your plan")}</h3><p>{t("Compare os limites e recursos de cada pacote antes de continuar.", "Compare each plan’s limits and features before continuing.")}</p></article><article><b>02</b><h3>{t("Entre e configure", "Sign in and configure")}</h3><p>{t("Depois que seu workspace estiver disponível, personalize nome e cor, cadastre serviços e horários.", "Once your workspace is available, customize its name and color, and add services and availability.")}</p></article><article><b>03</b><h3>{t("Publique e use", "Publish and use")}</h3><p>{t("Ative a página de agendamento, cadastre o primeiro cliente e acompanhe o tutorial interativo.", "Activate your booking page, add your first customer, and follow the interactive tutorial.")}</p></article></div>
    </section>

    <section className="marketing-pricing" id="planos">
      <div className="marketing-section-heading"><p className="marketing-kicker">{t("PLANOS KOVIAN", "KOVIAN PLANS")}</p><h2>{t("Um plano para cada fase do negócio.", "A plan for every stage of your business.")}</h2><p>{t("Valores mensais propostos. A contratação só é concluída após o checkout e a confirmação do pagamento.", "Proposed monthly prices. Subscription is completed only after checkout and payment confirmation.")}</p></div>
      <div className="marketing-plan-grid">{plans.map(plan => <article className={plan.featured ? "marketing-plan marketing-plan-featured" : "marketing-plan"} key={plan.code}>
        {plan.featured && <span className="marketing-plan-badge">{t("Bom equilíbrio", "Great balance")}</span>}
        <h3>{plan.name}</h3><p>{plan.note}</p><div className="marketing-price"><small>R$</small><strong>{plan.price.split(",")[0]}</strong><span>,{plan.price.split(",")[1]}<small>{t("/mês", "/month")}</small></span></div>
        <ul>{plan.features.map(feature => <li key={feature}><Check size={15}/>{feature}</li>)}</ul>
        <button className={plan.featured ? "marketing-button" : "marketing-button marketing-button-light"} onClick={() => choosePlan(plan.code)}>{canSubscribe ? "Escolher " + plan.name : "Experimentar antes"} <ArrowRight size={16}/></button>
      </article>)}</div>
      {!canSubscribe && <p className="marketing-plan-note">{t("A seleção de plano nesta versão abre a demonstração. Para contratar, é necessário configurar autenticação, provisionamento do workspace e checkout no ambiente de produção.", "Selecting a plan in this version opens the demo. Subscriptions require production authentication, workspace provisioning, and checkout configuration.")}</p>}
      {canSubscribe && <p className="marketing-plan-note">{t("O botão encaminha para autenticação OIDC. A criação de usuário depende do cadastro habilitado no provedor, e o checkout só pode começar depois que existir um workspace autorizado.", "This button redirects to OIDC sign-in. User creation depends on provider registration settings, and checkout can begin only after an authorized workspace exists.")}</p>}
    </section>

    <section className="marketing-final-cta"><div><p className="marketing-kicker">{t("PRÓXIMO PASSO", "NEXT STEP")}</p><h2>{t("Veja como o Kovian funciona no dia a dia.", "See how Kovian works day to day.")}</h2><p>{t("Explore os módulos de demonstração antes de decidir qual pacote faz sentido.", "Explore the demo modules before deciding which plan fits your needs.")}</p></div><button type="button" className="marketing-button" onClick={() => navigateTo("/demo")}>Abrir demonstração <ArrowRight size={17}/></button></section>
    <footer className="marketing-footer"><a className="marketing-logo" href="/"><span><ShieldCheck size={19}/></span><strong>KOVIAN</strong></a><span>{t("Gestão integrada para negócios de serviços.", "Integrated management for service businesses.")}</span><a href="#planos">{t("Ver planos", "View plans")}</a></footer>
    {notice && <p className="marketing-notice" role="status">{notice}</p>}
  </main>;
}

function ActivityIcon() {
  return <CalendarDays size={16}/>;
}
