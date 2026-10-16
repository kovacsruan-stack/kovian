import { useKovianLanguage, type KovianLocale } from "./lib/i18n";
import { detectMarket, getMarketConfig, marketFromBrowserLanguage, type MarketCountry, type MarketConfig } from "./lib/market";
import { useEffect, useState } from "react";
import { ArrowRight, CalendarDays, Check, ChevronRight, CirclePlay, ShieldCheck, Sparkles, Users, Wallet, Zap } from "lucide-react";

type LandingPageProps = {
  onSignIn?: (planCode?: string) => void;
  canSubscribe?: boolean;
  notice?: string;
};


const planNoteTranslations: Record<string, string> = {
  "Para organizar o essencial": "For organizing the essentials",
  "Para negócios em crescimento": "For growing businesses",
  "Para operações maiores": "For larger operations",
};
const planFeatureTranslations: Record<string, string> = {
  "2 pessoas na equipe": "2 team members",
  "1 unidade": "1 location",
  "Agenda e página pública": "Scheduling and public booking page",
  "Histórico e relatórios básicos": "History and basic reports",
  "5 pessoas na equipe": "5 team members",
  "Até 2 unidades": "Up to 2 locations",
  "Relatórios gerenciais": "Management reports",
  "Lista de espera e automações básicas": "Waitlist and basic automations",
  "Cota mensal de recursos de IA": "Monthly AI feature allowance",
  "15 pessoas na equipe": "15 team members",
  "Até 5 unidades": "Up to 5 locations",
  "Relatórios avançados": "Advanced reports",
  "Automações avançadas": "Advanced automations",
  "Mais recursos de IA": "More AI features",
};

function localeForMarket(country: MarketCountry): KovianLocale {
  if (country === "BR") return "pt-BR";
  if (country === "EU") return "en-GB";
  if (country === "CA") return "en-CA";
  return "en-US";
}

const plans = [
  { code: "STARTER", name: "Starter", price: "49,90", note: "Para organizar o essencial", featured: false, features: ["2 pessoas na equipe", "1 unidade", "Agenda e página pública", "Histórico e relatórios básicos"] },
  { code: "PRO", name: "Pro", price: "99,90", note: "Para negócios em crescimento", featured: true, features: ["5 pessoas na equipe", "Até 2 unidades", "Relatórios gerenciais", "Lista de espera e automações básicas", "Cota mensal de recursos de IA"] },
  { code: "BUSINESS", name: "Business", price: "199,90", note: "Para operações maiores", featured: false, features: ["15 pessoas na equipe", "Até 5 unidades", "Relatórios avançados", "Automações avançadas", "Mais recursos de IA"] },
];

export function LandingPage({ onSignIn, canSubscribe = false, notice = "" }: LandingPageProps) {
  const { language, locale, changeLocale, t, formatMoney } = useKovianLanguage();
  const [billingInterval, setBillingInterval] = useState<"month" | "year">("month");
  const [market, setMarket] = useState<MarketConfig>(() => {
    try {
      const saved = window.localStorage.getItem("kovian-market-country");
      if (saved === "BR" || saved === "EU" || saved === "US" || saved === "CA") return getMarketConfig(saved);
    } catch { /* Continue with the browser's locale if storage is unavailable. */ }
    return marketFromBrowserLanguage(typeof navigator !== "undefined" ? navigator.language : "pt-BR");
  });

  useEffect(() => {
    let cancelled = false;
    const hasSavedMarket = (() => {
      try { return Boolean(window.localStorage.getItem("kovian-market-country")); }
      catch { return false; }
    })();
    if (hasSavedMarket) return;
    void detectMarket().then(detected => {
      if (cancelled) return;
      setMarket(detected);
      try {
        if (!window.localStorage.getItem("kovian-market-country") && !window.localStorage.getItem("kovian-language")) {
          changeLocale(detected.language === "pt" ? "pt-BR" : localeForMarket(detected.country));
        }
      } catch { /* Automatic locale remains session-only if storage is blocked. */ }
    });
    return () => { cancelled = true; };
  }, [changeLocale]);

  const selectMarket = (country: MarketCountry) => {
    const next = getMarketConfig(country);
    setMarket(next);
    try { window.localStorage.setItem("kovian-market-country", country); } catch { /* Optional preference. */ }
    changeLocale(localeForMarket(country));
  };

  const navigateTo = (path: string) => {
    if (path === "/demo") {
      window.location.assign("/demo");
      return;
    }
    window.history.pushState({}, "", path);
    window.dispatchEvent(new Event("popstate"));
  };

  const choosePlan = (code: string) => {
    // Only BRL plans have a configured subscription checkout. Never route an EUR/USD/CAD
    // display price into the BRL-only billing API, even when OIDC is available.
    if (canSubscribe && onSignIn && market.currency === "BRL") onSignIn(code);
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
          {t("Abrir demonstração", "Open demo")}
        </button>
      </div>
    )}
    <header className="marketing-nav">
      <a className="marketing-logo" href="/" aria-label={t("Kovian início", "Kovian home")} onClick={(e) => { e.preventDefault(); navigateTo("/"); }}><span><ShieldCheck size={22}/></span><strong>KOVIAN</strong></a>
      <nav aria-label={t("Navegação da página", "Page navigation")}><a href="#recursos">{t("Recursos", "Features")}</a><a href="#como-funciona">{t("Como funciona", "How it works")}</a><a href="#planos">{t("Planos", "Plans")}</a></nav>
      <div className="marketing-nav-actions"><label className="kovian-language-switch" style={{ display: "inline-flex", alignItems: "center", gap: 6, fontSize: 12 }}><span aria-hidden="true">📍</span><select aria-label={t("Região de preços", "Pricing region")} value={market.country} onChange={event => selectMarket(event.target.value as MarketCountry)} style={{ minHeight: 34, maxWidth: 145, borderRadius: 8, border: "1px solid #d8dce5", padding: "0 8px", background: "white", color: "#222" }}><option value="BR">{t("Brasil · BRL", "Brazil · BRL")}</option><option value="EU">{t("Europa · EUR", "Europe · EUR")}</option><option value="US">{t("Estados Unidos · USD", "United States · USD")}</option><option value="CA">{t("Canadá · CAD", "Canada · CAD")}</option></select></label><label className="kovian-language-switch" style={{ display: "inline-flex", alignItems: "center", gap: 6, fontSize: 12 }}><span aria-hidden="true">🌐</span><select aria-label={t("Idioma", "Language")} value={locale} onChange={event => changeLocale(event.target.value as KovianLocale)} style={{ minHeight: 34, borderRadius: 8, border: "1px solid #d8dce5", padding: "0 8px", background: "white", color: "#222" }}><option value="pt-BR">Português (Brasil)</option><option value="en-US">English (United States)</option><option value="en-GB">English (United Kingdom)</option><option value="en-CA">English (Canada)</option></select></label>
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
        <p className="marketing-kicker"><Sparkles size={15}/> {t("GESTÃO SIMPLES, OPERAÇÃO ORGANIZADA", "SIMPLE MANAGEMENT, ORGANIZED OPERATIONS")}</p>
        <h1 style={{ textWrap: "balance" }}>{t("Seu negócio em ordem.", "Your business, organized.")} <em>{t("Seu tempo de volta.", "Your time, back.")}</em></h1>
        <p className="marketing-lead">{t("Organize clientes, serviços, agenda e gestão em um só lugar. Configure a identidade do seu negócio e compartilhe uma página de agendamento com seus clientes.", "Manage customers, services, scheduling, and operations in one place. Customize your business identity and share a booking page with customers.")}</p>
        <div className="marketing-hero-actions">
          <a className="marketing-button" href="#planos">{t("Conhecer os planos", "Explore plans")} <ArrowRight size={17}/></a>
          <button type="button" className="marketing-button marketing-button-light" onClick={() => navigateTo("/demo")}><CirclePlay size={17}/> {t("Experimentar demonstração", "Try the demo")}</button>
        </div>
        <div className="marketing-trust"><span><Check size={15}/> {t("Comece pelo essencial", "Start with the essentials")}</span><span><Check size={15}/> {t("Acompanhe seu progresso", "Track your progress")}</span><span><Check size={15}/> {t("Dados por workspace", "Workspace-scoped data")}</span></div>
      </div>
      <div className="marketing-product" aria-label={t("Prévia ilustrativa do painel Kovian", "Illustrative Kovian dashboard preview")}>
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
      <div className="marketing-section-heading"><p className="marketing-kicker">{t("PLANOS KOVIAN", "KOVIAN PLANS")}</p><h2>{t("Um plano para cada fase do negócio.", "A plan for every stage of your business.")}</h2><p>{t("Preços por região, com opção mensal ou anual. A moeda exibida depende da localização estimada e pode ser ajustada manualmente.", "Regional monthly or annual pricing. Displayed currency follows estimated location and can be changed manually.")}</p></div>
      <div role="group" aria-label={t("Periodicidade de cobrança", "Billing interval")} style={{ display: "flex", justifyContent: "center", gap: 8, margin: "20px 0" }}><button type="button" className={billingInterval === "month" ? "marketing-button" : "marketing-button marketing-button-light"} aria-pressed={billingInterval === "month"} onClick={() => setBillingInterval("month")}>{t("Mensal", "Monthly")}</button><button type="button" className={billingInterval === "year" ? "marketing-button" : "marketing-button marketing-button-light"} aria-pressed={billingInterval === "year"} onClick={() => setBillingInterval("year")}>{t("Anual", "Annual")}</button></div>
      <div className="marketing-plan-grid">{plans.map(plan => <article className={plan.featured ? "marketing-plan marketing-plan-featured" : "marketing-plan"} key={plan.code}>
        {plan.featured && <span className="marketing-plan-badge">{t("Bom equilíbrio", "Great balance")}</span>}
        <h3>{plan.name}</h3><p>{t(plan.note, planNoteTranslations[plan.note] ?? plan.note)}</p><div className="marketing-price"><strong>{formatMoney((billingInterval === "year" ? market.annualPrices : market.prices)[plan.code as keyof typeof market.prices], market.currency)}</strong><small>{billingInterval === "year" ? t("por ano, cobrança anual", "per year, billed annually") : t("por mês", "per month")}</small></div>
        <ul>{plan.features.map(feature => <li key={feature}><Check size={15}/>{t(feature, planFeatureTranslations[feature] ?? feature)}</li>)}</ul>
        <button className={plan.featured ? "marketing-button" : "marketing-button marketing-button-light"} onClick={() => choosePlan(plan.code)}>{canSubscribe && market.currency === "BRL" ? t("Escolher " + plan.name, "Choose " + plan.name) : t("Experimentar antes", "Try before subscribing")} <ArrowRight size={16}/></button>
      </article>)}</div>
      {(!canSubscribe || market.currency !== "BRL") && <p className="marketing-plan-note">{market.currency !== "BRL" ? t("Os valores em EUR, USD e CAD são propostas comerciais. A contratação internacional ainda não está habilitada; escolha um plano em reais para contratar ou experimente a demonstração.", "EUR, USD and CAD prices are commercial proposals only. International checkout is not enabled yet; choose a BRL plan to subscribe or try the demo.") : t("A seleção de plano nesta versão abre a demonstração. Os valores são referências comerciais; o checkout e a assinatura ainda dependem da integração com o Stripe.", "Selecting a plan in this version opens the demo. These are proposed prices; checkout and subscriptions still depend on the Stripe integration.")}</p>}
      {canSubscribe && market.currency === "BRL" && <p className="marketing-plan-note">{t("O botão encaminha para autenticação OIDC. A criação de usuário depende do cadastro habilitado no provedor, e o checkout só pode começar depois que existir um workspace autorizado.", "This button redirects to OIDC sign-in. User creation depends on provider registration settings, and checkout can begin only after an authorized workspace exists.")}</p>}
    </section>

    <section className="marketing-final-cta"><div><p className="marketing-kicker">{t("PRÓXIMO PASSO", "NEXT STEP")}</p><h2>{t("Veja como o Kovian funciona no dia a dia.", "See how Kovian works day to day.")}</h2><p>{t("Explore os módulos de demonstração antes de decidir qual pacote faz sentido.", "Explore the demo modules before deciding which plan fits your needs.")}</p></div><button type="button" className="marketing-button" onClick={() => navigateTo("/demo")}>{t("Abrir demonstração", "Open demo")} <ArrowRight size={17}/></button></section>
    <footer className="marketing-footer"><a className="marketing-logo" href="/"><span><ShieldCheck size={19}/></span><strong>KOVIAN</strong></a><span>{t("Gestão integrada para negócios de serviços.", "Integrated management for service businesses.")}</span><a href="#planos">{t("Ver planos", "View plans")}</a></footer>
    {notice && <p className="marketing-notice" role="status">{notice}</p>}
  </main>;
}

function ActivityIcon() {
  return <CalendarDays size={16}/>;
}
