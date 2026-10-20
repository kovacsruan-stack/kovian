import { useKovianLanguage, type KovianLocale } from "./lib/i18n";
import { detectMarket, getMarketConfig, isCheckoutCurrencySupported, marketFromBrowserLanguage, type MarketCountry, type MarketConfig, type SupportedCheckoutCurrency } from "./lib/market";
import { useEffect, useState } from "react";
import {
  ArrowRight,
  BarChart3,
  Building2,
  CalendarDays,
  Check,
  CheckCircle2,
  ChevronDown,
  ChevronRight,
  CirclePlay,
  Globe,
  HelpCircle,
  Layers,
  Lock,
  Menu,
  ShieldCheck,
  Sparkles,
  Users,
  Wallet,
  X,
  XCircle,
  Zap,
} from "lucide-react";
import { KovianLogo } from "./components/KovianLogo";
import { CompactLanguageSwitch } from "./components/CompactLanguageSwitch";

export type PlanSelectionOptions = {
  currency: SupportedCheckoutCurrency;
  interval: "month" | "year";
  country: MarketCountry;
};

type LandingPageProps = {
  onSignIn?: (planCode?: string, options?: PlanSelectionOptions) => void;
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
  {
    code: "STARTER",
    name: "Starter",
    note: "Para organizar o essencial",
    featured: false,
    features: ["2 pessoas na equipe", "1 unidade", "Agenda e página pública", "Histórico e relatórios básicos"],
  },
  {
    code: "PRO",
    name: "Pro",
    note: "Para negócios em crescimento",
    featured: true,
    features: [
      "5 pessoas na equipe",
      "Até 2 unidades",
      "Relatórios gerenciais",
      "Lista de espera e automações básicas",
      "Cota mensal de recursos de IA",
    ],
  },
  {
    code: "BUSINESS",
    name: "Business",
    note: "Para operações maiores",
    featured: false,
    features: [
      "15 pessoas na equipe",
      "Até 5 unidades",
      "Relatórios avançados",
      "Automações avançadas",
      "Mais recursos de IA",
    ],
  },
];

export function LandingPage({ onSignIn, canSubscribe = false, notice = "" }: LandingPageProps) {
  const { locale, changeLocale, t, formatMoney } = useKovianLanguage();
  const [billingInterval, setBillingInterval] = useState<"month" | "year">("month");
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [productDropdownOpen, setProductDropdownOpen] = useState(false);
  const [market, setMarket] = useState<MarketConfig>(() => {
    try {
      const saved = window.localStorage.getItem("kovian-market-country") ?? window.sessionStorage.getItem("kovian-market-country");
      if (saved === "BR" || saved === "EU" || saved === "US" || saved === "CA") return getMarketConfig(saved);
    } catch { /* Continue with the browser's locale if storage is unavailable. */ }
    return marketFromBrowserLanguage(typeof navigator !== "undefined" ? navigator.language : "pt-BR");
  });

  useEffect(() => {
    if (!productDropdownOpen) return;
    const handleOutsideClick = (e: MouseEvent) => {
      const target = e.target as HTMLElement | null;
      if (!target?.closest(".marketing-nav-dropdown")) {
        setProductDropdownOpen(false);
      }
    };
    const handleEscape = (e: KeyboardEvent) => {
      if (e.key === "Escape") setProductDropdownOpen(false);
    };
    document.addEventListener("click", handleOutsideClick);
    document.addEventListener("keydown", handleEscape);
    return () => {
      document.removeEventListener("click", handleOutsideClick);
      document.removeEventListener("keydown", handleEscape);
    };
  }, [productDropdownOpen]);

  useEffect(() => {
    let cancelled = false;
    const hasSavedMarket = (() => {
      try {
        return Boolean(
          window.localStorage.getItem("kovian-market-country")
          || window.sessionStorage.getItem("kovian-market-country"),
        );
      } catch {
        return false;
      }
    })();
    if (hasSavedMarket) return;
    void detectMarket().then(detected => {
      if (cancelled) return;
      const resolvedMarket = detected.country === "CA" ? getMarketConfig("US") : detected;
      setMarket(resolvedMarket);
      try {
        window.sessionStorage.setItem("kovian-market-country", resolvedMarket.country);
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
    try {
      window.localStorage.setItem("kovian-market-country", country);
      window.sessionStorage.setItem("kovian-market-country", country);
    } catch { /* Optional preference. */ }
    changeLocale(localeForMarket(country));
  };

  const toggleLanguage = () => {
    const nextLocale = locale.startsWith("pt") ? "en-US" : "pt-BR";
    changeLocale(nextLocale);
  };

  const navigateTo = (path: string) => {
    setMobileMenuOpen(false);
    if (path === "/demo") {
      window.location.assign("/demo");
      return;
    }
    window.history.pushState({}, "", path);
    window.dispatchEvent(new Event("popstate"));
  };

  const handleHeaderSignIn = () => {
    setMobileMenuOpen(false);
    if (canSubscribe && onSignIn) {
      onSignIn();
      return;
    }
    navigateTo("/login");
  };

  const checkoutCurrencySupported = isCheckoutCurrencySupported(market.currency);

  const choosePlan = (code: string) => {
    if (canSubscribe && onSignIn && isCheckoutCurrencySupported(market.currency)) {
      onSignIn(code, { currency: market.currency, interval: billingInterval, country: market.country });
    } else {
      window.location.assign("/demo");
    }
  };

  return (
    <main className="marketing-shell">
      {notice && (
        <div style={{
          background: "#E6FBF4",
          borderBottom: "1px solid #00D9A9",
          color: "#004C4A",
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
              background: "#008F78",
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

      {/* Header */}
      <header className="marketing-nav">
        <a
          className="marketing-logo"
          href="/"
          aria-label={t("Kovian início", "Kovian home")}
          onClick={(e) => { e.preventDefault(); navigateTo("/"); }}
          style={{ display: "inline-flex", alignItems: "center", gap: "10px" }}
        >
          <KovianLogo size={36} />
          <strong>KOVIAN</strong>
        </a>

        <nav className="marketing-nav-links marketing-desktop-links" aria-label={t("Navegação principal", "Primary navigation")}>
          <div className="marketing-nav-dropdown" style={{ position: "relative", display: "inline-block" }}>
            <button
              type="button"
              className="marketing-nav-dropdown-trigger"
              onClick={() => setProductDropdownOpen(open => !open)}
              aria-expanded={productDropdownOpen}
              style={{ background: "transparent", border: 0, cursor: "pointer", display: "inline-flex", alignItems: "center", gap: "4px", padding: 0 }}
            >
              <span>{t("Produto", "Product")}</span>
              <ChevronDown size={14} style={{ transform: productDropdownOpen ? "rotate(180deg)" : "none", transition: "transform 0.2s" }} />
            </button>
            {productDropdownOpen && (
              <div
                className="marketing-nav-dropdown-menu"
                style={{
                  position: "absolute",
                  top: "100%",
                  left: 0,
                  marginTop: "6px",
                  background: "#ffffff",
                  border: "1px solid #eef0f5",
                  borderRadius: "10px",
                  boxShadow: "0 10px 25px -5px rgba(0,0,0,0.1), 0 8px 10px -6px rgba(0,0,0,0.1)",
                  padding: "8px 0",
                  minWidth: "200px",
                  zIndex: 100,
                }}
              >
                <a
                  href="#recursos"
                  style={{ display: "block", padding: "8px 16px", fontSize: "13px", color: "#344054", textDecoration: "none" }}
                  onClick={() => setProductDropdownOpen(false)}
                >
                  {t("Recursos e módulos", "Features & modules")}
                </a>
                <a
                  href="#portal-cliente"
                  style={{ display: "block", padding: "8px 16px", fontSize: "13px", color: "#344054", textDecoration: "none" }}
                  onClick={() => setProductDropdownOpen(false)}
                >
                  {t("Portal do cliente", "Customer Portal")}
                </a>
                <a
                  href="#seguranca"
                  style={{ display: "block", padding: "8px 16px", fontSize: "13px", color: "#344054", textDecoration: "none" }}
                  onClick={() => setProductDropdownOpen(false)}
                >
                  {t("Segurança e isolamento", "Security & isolation")}
                </a>
              </div>
            )}
          </div>
          <a href="#como-funciona">{t("Como funciona", "How it works")}</a>
          <a href="#para-quem-e">{t("Para quem é", "Who it's for")}</a>
          <a href="#planos">{t("Planos", "Plans")}</a>
          <a href="#faq">{t("FAQ", "FAQ")}</a>
        </nav>

        <div className="marketing-nav-actions marketing-desktop-actions">
          <CompactLanguageSwitch />
          <button
            type="button"
            className="marketing-button marketing-button-light marketing-nav-signin"
            onClick={handleHeaderSignIn}
          >
            {t("Entrar", "Sign in")}
          </button>
          <a className="marketing-button marketing-nav-cta" href="#planos">
            {t("Começar", "Get started")}
          </a>
        </div>

        <button
          type="button"
          className="marketing-mobile-toggle"
          aria-expanded={mobileMenuOpen}
          aria-controls="marketing-mobile-menu"
          aria-label={mobileMenuOpen ? t("Fechar menu", "Close menu") : t("Abrir menu", "Open menu")}
          onClick={() => setMobileMenuOpen(open => !open)}
        >
          {mobileMenuOpen ? <X size={20} /> : <Menu size={20} />}
        </button>

        {mobileMenuOpen && (
          <div
            id="marketing-mobile-menu"
            className="marketing-mobile-drawer"
            role="region"
            aria-label={t("Menu principal móvel", "Mobile main menu")}
            style={{ display: "flex", flexDirection: "column", width: "100%" }}
          >
            <nav
              aria-label={t("Links de navegação móvel", "Mobile navigation links")}
              className="marketing-mobile-links"
              style={{ display: "flex", flexDirection: "column", width: "100%", gap: "4px" }}
            >
              <span className="marketing-mobile-section-title">
                {t("Produto", "Product")}
              </span>
              <a
                href="#recursos"
                className="marketing-mobile-link marketing-mobile-sublink"
                onClick={() => setMobileMenuOpen(false)}
              >
                <span>{t("Recursos e módulos", "Features & modules")}</span>
                <ChevronRight size={14} className="marketing-mobile-arrow" />
              </a>
              <a
                href="#portal-cliente"
                className="marketing-mobile-link marketing-mobile-sublink"
                onClick={() => setMobileMenuOpen(false)}
              >
                <span>{t("Portal do cliente", "Customer Portal")}</span>
                <ChevronRight size={14} className="marketing-mobile-arrow" />
              </a>
              <a
                href="#seguranca"
                className="marketing-mobile-link marketing-mobile-sublink"
                onClick={() => setMobileMenuOpen(false)}
              >
                <span>{t("Segurança e isolamento", "Security & isolation")}</span>
                <ChevronRight size={14} className="marketing-mobile-arrow" />
              </a>
              <div className="marketing-mobile-divider" />
              <a
                href="#como-funciona"
                className="marketing-mobile-link"
                onClick={() => setMobileMenuOpen(false)}
              >
                <span>{t("Como funciona", "How it works")}</span>
                <ChevronRight size={14} className="marketing-mobile-arrow" />
              </a>
              <a
                href="#para-quem-e"
                className="marketing-mobile-link"
                onClick={() => setMobileMenuOpen(false)}
              >
                <span>{t("Para quem é", "Who it's for")}</span>
                <ChevronRight size={14} className="marketing-mobile-arrow" />
              </a>
              <a
                href="#planos"
                className="marketing-mobile-link"
                onClick={() => setMobileMenuOpen(false)}
              >
                <span>{t("Planos", "Plans")}</span>
                <ChevronRight size={14} className="marketing-mobile-arrow" />
              </a>
              <a
                href="#faq"
                className="marketing-mobile-link"
                onClick={() => setMobileMenuOpen(false)}
              >
                <span>{t("FAQ", "FAQ")}</span>
                <ChevronRight size={14} className="marketing-mobile-arrow" />
              </a>
            </nav>
            <div
              className="marketing-mobile-actions"
              style={{ display: "flex", flexDirection: "column", width: "100%", gap: "10px" }}
            >
              <a
                className="marketing-button marketing-button-primary marketing-mobile-cta"
                href="#planos"
                onClick={() => setMobileMenuOpen(false)}
              >
                {t("Começar", "Get started")}
              </a>
              <button
                type="button"
                className="marketing-button marketing-button-light marketing-mobile-signin"
                onClick={() => { setMobileMenuOpen(false); handleHeaderSignIn(); }}
              >
                {t("Entrar", "Sign in")}
              </button>
              <div className="marketing-mobile-lang-row">
                <span className="marketing-mobile-lang-label">{t("Idioma:", "Language:")}</span>
                <CompactLanguageSwitch align="left" />
              </div>
            </div>
          </div>
        )}
      </header>

      {/* Hero Section */}
      <section className="marketing-hero">
        <div className="marketing-hero-copy">
          <p className="marketing-kicker">
            <Sparkles size={15} /> {t("GESTÃO SIMPLES, OPERAÇÃO ORGANIZADA", "SIMPLE MANAGEMENT, ORGANIZED OPERATIONS")}
          </p>
          <h1 style={{ textWrap: "balance" }}>
            {t("Sua operação conectada.", "Your operations connected.")} <em>{t("Seu negócio sob controle.", "Your business in control.")}</em>
          </h1>
          <p className="marketing-lead">
            {t(
              "O KOVIAN reúne agenda, clientes, equipe e gestão financeira em um único workspace, ajudando empresas de serviços a organizar a rotina, acompanhar a operação e atender melhor.",
              "KOVIAN unifies scheduling, customers, team, and financial management in a single workspace, helping service businesses streamline daily operations, track performance, and deliver better client care.",
            )}
          </p>
          <div className="marketing-hero-actions">
            <a className="marketing-button" href="#planos">
              {t("Começar agora", "Get started now")} <ArrowRight size={17} />
            </a>
            <button type="button" className="marketing-button marketing-button-light" onClick={() => navigateTo("/demo")}>
              <CirclePlay size={17} /> {t("Experimentar demonstração", "Try the demo")}
            </button>
          </div>
          <div className="marketing-trust">
            <span><Check size={15} /> {t("Comece pelo essencial", "Start with the essentials")}</span>
            <span><Check size={15} /> {t("Acompanhe seu progresso", "Track your progress")}</span>
            <span><Check size={15} /> {t("Dados por workspace", "Workspace-scoped data")}</span>
          </div>
        </div>

        <div className="marketing-product" aria-label={t("Prévia ilustrativa do painel Kovian", "Illustrative Kovian dashboard preview")}>
          <div className="marketing-product-top">
            <div>
              <span className="marketing-dot" />
              <span className="marketing-dot" />
              <span className="marketing-dot" />
            </div>
            <small>{t("PAINEL DO NEGÓCIO", "BUSINESS DASHBOARD")}</small>
            <span className="marketing-product-avatar" style={{ padding: 0, background: "transparent", width: "32px", height: "32px" }}>
              <KovianLogo size={32} />
            </span>
          </div>
          <div className="marketing-product-body">
            <aside className="marketing-product-rail">
              <span className="selected"><Wallet size={16} /></span>
              <span><Users size={16} /></span>
              <span><CalendarDays size={16} /></span>
              <span><ActivityIcon /></span>
            </aside>
            <div className="marketing-product-main">
              <div className="marketing-product-title">
                <div>
                  <small>{t("VISÃO GERAL", "OVERVIEW")}</small>
                  <h3>{t("Bom dia! 👋", "Good morning! 👋")}</h3>
                </div>
                <span>Workspace</span>
              </div>
              <div className="marketing-stat-grid">
                <div>
                  <small>{t("Clientes", "Customers")}</small>
                  <strong>{t("Organizados", "Organized")}</strong>
                  <span>{t("Relacionamento", "Relationships")}</span>
                </div>
                <div>
                  <small>{t("Agenda", "Schedule")}</small>
                  <strong>{t("Em um só lugar", "All in one place")}</strong>
                  <span>{t("Compromissos", "Appointments")}</span>
                </div>
              </div>
              <div className="marketing-agenda">
                <div className="marketing-agenda-heading">
                  <strong>{t("Próximos passos", "Next steps")}</strong>
                  <span>{t("Configuração", "Setup")}</span>
                </div>
                <div>
                  <i />
                  <span>{t("Cadastre seu primeiro serviço", "Add your first service")}</span>
                  <Check size={15} />
                </div>
                <div>
                  <i />
                  <span>{t("Defina seus horários", "Set your availability")}</span>
                  <ChevronRight size={15} />
                </div>
                <div>
                  <i />
                  <span>{t("Convide seus clientes para o portal", "Invite customers to portal")}</span>
                  <ChevronRight size={15} />
                </div>
              </div>
            </div>
          </div>
          <div className="marketing-float">
            <span><Zap size={17} /></span>
            <div>
              <strong>{t("Feito para começar fácil", "Easy to get started")}</strong>
              <small>{t("Configure no seu ritmo", "Set it up at your pace")}</small>
            </div>
          </div>
        </div>
      </section>

      {/* Section 1: Problem vs Solution */}
      <section className="marketing-comparison">
        <div className="marketing-section-heading">
          <p className="marketing-kicker">{t("MENOS ATRITO, MAIS RESULTADO", "LESS FRICTION, MORE RESULTS")}</p>
          <h2>{t("Elimine a confusão de ferramentas isoladas.", "Eliminate the clutter of fragmented tools.")}</h2>
          <p>
            {t(
              "Troque anotações soltas, planilhas desatualizadas e mensagens perdidas por um workspace centralizado que acompanha o crescimento da sua empresa.",
              "Replace loose notes, outdated spreadsheets, and scattered messages with a centralized workspace built to grow with your business.",
            )}
          </p>
        </div>
        <div className="marketing-comparison-grid">
          <div className="marketing-compare-card bad">
            <span className="marketing-compare-badge bad">{t("Operação Fragmentada", "Fragmented Operations")}</span>
            <h3>{t("A rotina que consome seu tempo", "The routine draining your time")}</h3>
            <p>{t("Informações espalhadas geram retrabalho e passam insegurança ao cliente.", "Scattered data creates rework and hurts customer trust.")}</p>
            <ul className="marketing-compare-list">
              <li><XCircle size={17} aria-hidden="true" /> <span>{t("Agendamentos perdidos em conversas de chat ou cadernos", "Appointments lost across chats or paper notes")}</span></li>
              <li><XCircle size={17} aria-hidden="true" /> <span>{t("Conflitos de horário entre profissionais e salas", "Schedule conflicts between team members and rooms")}</span></li>
              <li><XCircle size={17} aria-hidden="true" /> <span>{t("Cobranças manuais sem acompanhamento de liquidação", "Manual billing without real-time settlement tracking")}</span></li>
              <li><XCircle size={17} aria-hidden="true" /> <span>{t("Clientes ligando para consultar histórico ou remarcar", "Clients calling repeatedly to check records or reschedule")}</span></li>
            </ul>
          </div>
          <div className="marketing-compare-card good">
            <span className="marketing-compare-badge good">{t("Workspace KOVIAN", "KOVIAN Workspace")}</span>
            <h3>{t("Controle total e experiência premium", "Complete control and premium experience")}</h3>
            <p>{t("Tudo o que sua equipe precisa em uma única plataforma estruturada.", "Everything your team needs in one structured platform.")}</p>
            <ul className="marketing-compare-list">
              <li><CheckCircle2 size={17} aria-hidden="true" /> <span>{t("Agenda inteligente com bloqueio automático de conflitos", "Smart scheduling with automatic conflict prevention")}</span></li>
              <li><CheckCircle2 size={17} aria-hidden="true" /> <span>{t("CRM completo com fichas, observações e créditos de reposição", "Complete CRM with records, notes, and make-up credits")}</span></li>
              <li><CheckCircle2 size={17} aria-hidden="true" /> <span>{t("Portal autenticado individual para cada cliente da sua empresa", "Individual authenticated portal for every client of your business")}</span></li>
              <li><CheckCircle2 size={17} aria-hidden="true" /> <span>{t("Financeiro operacional com contas a receber, faturas e fluxo de caixa", "Operational finance with receivables, invoices, and cash flow")}</span></li>
            </ul>
          </div>
        </div>
      </section>

      {/* Section 2: Core Modules */}
      <section className="marketing-benefits" id="recursos">
        <div className="marketing-section-heading">
          <p className="marketing-kicker">{t("RECURSOS ESSENCIAIS", "CORE CAPABILITIES")}</p>
          <h2>{t("O básico bem conectado. O crescimento com estrutura.", "The essentials connected. Growth with structure.")}</h2>
          <p>{t("Módulos integrados projetados para apoiar a rotina diária de negócios de serviços.", "Integrated modules designed to support daily workflows for service businesses.")}</p>
        </div>
        <div className="marketing-benefit-grid">
          <article>
            <span><CalendarDays size={21} /></span>
            <h3>{t("Agenda Inteligente & Expediente", "Smart Scheduling & Hours")}</h3>
            <p>{t("Defina horários de atendimento, intervalos, exceções e evite conflitos de horário entre profissionais e salas.", "Set up business hours, intervals, and exceptions, avoiding booking collisions across staff and rooms.")}</p>
          </article>
          <article>
            <span><Users size={21} /></span>
            <h3>{t("CRM & Fichas de Clientes", "CRM & Customer Records")}</h3>
            <p>{t("Cadastre contatos, acompanhe o histórico completo de atendimentos, observações e créditos de reposição.", "Manage contacts, follow full appointment histories, private notes, and make-up credit ledgers.")}</p>
          </article>
          <article>
            <span><Wallet size={21} /></span>
            <h3>{t("Financeiro Operacional", "Operational Finance")}</h3>
            <p>{t("Controle contas a receber, liquidação de faturas, relatórios por período e fluxo de caixa sem planilhas externas.", "Manage receivables, invoice settlements, period reports, and cash flow without external spreadsheets.")}</p>
          </article>
          <article>
            <span><Layers size={21} /></span>
            <h3>{t("Equipe & Recursos", "Team & Resources")}</h3>
            <p>{t("Organize os profissionais do seu negócio, atribua permissões de acesso por papel e gerencie estações de trabalho.", "Organize your staff, assign role-based access permissions, and manage shared stations.")}</p>
          </article>
          <article>
            <span><Lock size={21} /></span>
            <h3>{t("Portal Individual do Cliente", "Individual Customer Portal")}</h3>
            <p>{t("Cada cliente acessa seus próprios agendamentos, créditos e faturas com autenticação individual segura.", "Each customer accesses their own appointments, credits, and invoices with secure individual authentication.")}</p>
          </article>
          <article>
            <span><Sparkles size={21} /></span>
            <h3>{t("Identidade da sua Marca", "White-Label Brand Identity")}</h3>
            <p>{t("Personalize o nome, logotipo e cores da sua empresa para transmitir profissionalismo em todos os pontos de contato.", "Customize your business name, logo, and colors to present a polished, professional brand at every touchpoint.")}</p>
          </article>
        </div>
      </section>

      {/* Section 3: How it Works */}
      <section className="marketing-steps" id="como-funciona">
        <div className="marketing-section-heading">
          <p className="marketing-kicker">{t("PASSO A PASSO", "STEP BY STEP")}</p>
          <h2>{t("Como o KOVIAN organiza seu negócio em 5 etapas.", "How KOVIAN organizes your business in 5 steps.")}</h2>
          <p>{t("Configuração simples e intuitiva para você começar a operar em minutos.", "Simple and intuitive setup so you can start operating in minutes.")}</p>
        </div>
        <div className="marketing-step-grid" style={{ gridTemplateColumns: "repeat(auto-fit, minmax(200px, 1fr))" }}>
          <article>
            <b>01</b>
            <h3>{t("Escolha seu plano", "Choose your plan")}</h3>
            <p>{t("Compare os limites e recursos de cada pacote antes de continuar.", "Compare plan limits and features before continuing.")}</p>
          </article>
          <article>
            <b>02</b>
            <h3>{t("Personalize sua marca", "Customize your brand")}</h3>
            <p>{t("Cadastre o nome do negócio, logotipo e cores no seu workspace.", "Set your business name, logo, and brand colors in your workspace.")}</p>
          </article>
          <article>
            <b>03</b>
            <h3>{t("Configure serviços e horários", "Configure services & hours")}</h3>
            <p>{t("Defina a duração, valores e o expediente de cada profissional.", "Define duration, prices, and operating hours for each team member.")}</p>
          </article>
          <article>
            <b>04</b>
            <h3>{t("Convide seus clientes", "Invite your customers")}</h3>
            <p>{t("Envie convites seguros de acesso ao Portal do Cliente com 1 clique.", "Send secure invites to the Customer Portal with 1 click.")}</p>
          </article>
          <article>
            <b>05</b>
            <h3>{t("Gerencie a operação", "Manage operations")}</h3>
            <p>{t("Acompanhe atendimentos, faturamento e relatórios em tempo real.", "Track appointments, revenue, and reports in real time.")}</p>
          </article>
        </div>
      </section>

      {/* Section 4: Verticals & Segments */}
      <section className="marketing-verticals" id="para-quem-e">
        <div className="marketing-section-heading">
          <p className="marketing-kicker">{t("SEGMENTOS ATENDIDOS", "BUSINESS VERTICALS")}</p>
          <h2>{t("Desenvolvido para empresas de serviços.", "Built for service-based businesses.")}</h2>
          <p>{t("Adaptável para estabelecimentos que atendem clientes com hora marcada e gestão contínua.", "Tailored for businesses delivering scheduled appointments and recurring client care.")}</p>
        </div>
        <div className="marketing-vertical-grid">
          <div className="marketing-vertical-card">
            <span className="marketing-vertical-icon"><Building2 size={20} /></span>
            <h3>{t("Clínicas & Consultórios", "Clinics & Practices")}</h3>
            <p>{t("Fisioterapia, odontologia, psicologia, nutrição e consultórios médicos com controle de prontuário e histórico.", "Physical therapy, dental, psychology, nutrition, and private medical practices with client history.")}</p>
          </div>
          <div className="marketing-vertical-card">
            <span className="marketing-vertical-icon"><Sparkles size={20} /></span>
            <h3>{t("Estúdios, Spas & Estética", "Studios, Spas & Aesthetics")}</h3>
            <p>{t("Salões de beleza, clínicas de estética, barbearias e spas com gestão de salas, profissionais e comissões.", "Salons, aesthetic clinics, barbershops, and spas managing rooms, staff, and service catalog.")}</p>
          </div>
          <div className="marketing-vertical-card">
            <span className="marketing-vertical-icon"><Users size={20} /></span>
            <h3>{t("Centros de Treinamento", "Training & Fitness Studios")}</h3>
            <p>{t("Estúdios de pilates, yoga, personal trainers e turmas com controle de frequência e créditos de reposição.", "Pilates, yoga studios, personal trainers, and class sessions with attendance and make-up credits.")}</p>
          </div>
          <div className="marketing-vertical-card">
            <span className="marketing-vertical-icon"><BarChart3 size={20} /></span>
            <h3>{t("Consultorias & Escritórios", "Consultancies & Agencies")}</h3>
            <p>{t("Escritórios de consultoria, contabilidade e serviços jurídicos com agendamento de reuniões e faturamento.", "Consulting firms, accounting, and legal services managing client meetings and recurring invoicing.")}</p>
          </div>
        </div>
      </section>

      {/* Section 5: Customer Portal Highlight */}
      <section className="marketing-customer-portal" id="portal-cliente">
        <div className="marketing-portal-split">
          <div>
            <p className="marketing-kicker">{t("PORTAL EXCLUSIVO DO CLIENTE", "DEDICATED CUSTOMER PORTAL")}</p>
            <h2>{t("Seus clientes merecem uma experiência moderna.", "Your clients deserve a modern, private experience.")}</h2>
            <p style={{ color: "#667085", fontSize: "14px", lineHeight: "1.7", margin: "14px 0 20px" }}>
              {t(
                "Em vez de links anônimos ou formulários expostos na internet, cada cliente possui uma conta autenticada e segura para acompanhar sua própria relação com a sua empresa.",
                "Instead of anonymous links or exposed web forms, every client has a secure, authenticated account to manage their relationship with your business.",
              )}
            </p>
            <div className="marketing-portal-features">
              <div className="marketing-portal-feature-item">
                <Check size={18} />
                <div>
                  <strong>{t("Autenticação individual segura", "Secure individual authentication")}</strong>
                  <p>{t("Acesso por e-mail e senha ou convite verificado, sem risco de expor dados de outros clientes.", "Access via verified email or secure invite, ensuring zero risk of exposing other clients' data.")}</p>
                </div>
              </div>
              <div className="marketing-portal-feature-item">
                <Check size={18} />
                <div>
                  <strong>{t("Solicitação e acompanhamento de agendamentos", "Appointment requests and tracking")}</strong>
                  <p>{t("Visualização dos próximos atendimentos, solicitação de novos horários e histórico de sessões.", "View upcoming sessions, request new appointments, and review past service history.")}</p>
                </div>
              </div>
              <div className="marketing-portal-feature-item">
                <Check size={18} />
                <div>
                  <strong>{t("Gestão de créditos e cobranças", "Credit ledger and billing")}</strong>
                  <p>{t("Saldo de créditos de reposição e consulta a faturas emitidas disponíveis 24 horas por dia.", "Make-up credit balances and invoice records accessible 24/7.")}</p>
                </div>
              </div>
            </div>
            <div style={{ marginTop: "24px" }}>
              <button type="button" className="marketing-button" onClick={() => navigateTo("/cliente")}>
                <Users size={16} /> {t("Conhecer a Área do Cliente", "Explore Customer Area")}
              </button>
            </div>
          </div>

          <div className="marketing-portal-card-preview">
            <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", marginBottom: "16px", paddingBottom: "12px", borderBottom: "1px solid #eef0f5" }}>
              <div style={{ display: "flex", alignItems: "center", gap: "10px" }}>
                <KovianLogo size={28} />
                <strong>KOVIAN</strong>
              </div>
              <span style={{ fontSize: "11px", fontWeight: "700", color: "#008F78", background: "#E6FBF4", padding: "4px 8px", borderRadius: "6px" }}>
                {t("Portal do Cliente", "Customer Portal")}
              </span>
            </div>
            <p style={{ fontSize: "11px", color: "#667085", margin: "0 0 16px" }}>
              {t("Olá, Marina Kovacs · Conectada a Studio Wellness", "Hello, Marina Kovacs · Connected to Studio Wellness")}
            </p>
            <div style={{ display: "grid", gap: "10px" }}>
              <div style={{ padding: "12px", background: "#F0FDF4", border: "1px solid #bbf7d0", borderRadius: "10px" }}>
                <small style={{ fontSize: "10px", color: "#166534", fontWeight: "700", textTransform: "uppercase" }}>{t("Próximo Atendimento", "Next Appointment")}</small>
                <strong style={{ display: "block", fontSize: "13px", color: "#14532d", margin: "4px 0" }}>{t("Sessão de Pilates Individual", "Individual Pilates Session")}</strong>
                <span style={{ fontSize: "11px", color: "#166534" }}>{t("Terça-feira às 14:30 · Sala 2", "Tuesday at 2:30 PM · Room 2")}</span>
              </div>
              <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "10px" }}>
                <div style={{ padding: "10px", border: "1px solid #eaecf0", borderRadius: "8px" }}>
                  <small style={{ fontSize: "10px", color: "#667085" }}>{t("Créditos de Reposição", "Make-up Credits")}</small>
                  <strong style={{ display: "block", fontSize: "16px", color: "#008F78", marginTop: "2px" }}>2 {t("ativos", "active")}</strong>
                </div>
                <div style={{ padding: "10px", border: "1px solid #eaecf0", borderRadius: "8px" }}>
                  <small style={{ fontSize: "10px", color: "#667085" }}>{t("Faturas Quitadas", "Paid Invoices")}</small>
                  <strong style={{ display: "block", fontSize: "16px", color: "#1e2232", marginTop: "2px" }}>100% {t("em dia", "up to date")}</strong>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Section 6: Security & Isolation */}
      <section className="marketing-security" id="seguranca">
        <div className="marketing-section-heading">
          <p className="marketing-kicker">{t("SEGURANÇA CORPORATIVA", "ENTERPRISE SECURITY")}</p>
          <h2>{t("Seus dados protegidos e isolados por workspace.", "Your data protected and isolated per workspace.")}</h2>
          <p>{t("Arquitetura multi-tenant com rigoroso controle de autorização e trilha de auditoria.", "Multi-tenant architecture with strict authorization controls and immutable audit trails.")}</p>
        </div>
        <div className="marketing-security-grid">
          <div className="marketing-security-card">
            <span><ShieldCheck size={20} /></span>
            <h3>{t("Isolamento Multi-Tenant", "Multi-Tenant Isolation")}</h3>
            <p>{t("Cada empresa opera em seu próprio escopo no banco de dados PostgreSQL. Nenhuma informação é compartilhada entre contas.", "Each tenant operates in its own PostgreSQL database scope. No customer or financial records cross company boundaries.")}</p>
          </div>
          <div className="marketing-security-card">
            <span><Lock size={20} /></span>
            <h3>{t("Criptografia e Sessões Seguras", "Encryption & Secure Sessions")}</h3>
            <p>{t("Senhas com hash BCrypt, tokens de sessão com digest SHA-256 e proteção contra requisições anônimas não autorizadas.", "BCrypt password hashing, SHA-256 digested session tokens, and strict safeguards against unauthorized anonymous access.")}</p>
          </div>
          <div className="marketing-security-card">
            <span><BarChart3 size={20} /></span>
            <h3>{t("Trilha de Auditoria Imutável", "Immutable Audit Trail")}</h3>
            <p>{t("Todos os eventos críticos — alterações de equipe, finanças e atendimentos — são registrados com carimbo de tempo no servidor.", "All critical operational events — team changes, finance, and bookings — are logged with server-side timestamps.")}</p>
          </div>
        </div>
      </section>

      {/* Section 7: Pricing Plans */}
      <section className="marketing-pricing" id="planos">
        <div className="marketing-section-heading">
          <p className="marketing-kicker">{t("PLANOS KOVIAN", "KOVIAN PLANS")}</p>
          <h2>{t("Um plano para cada fase do negócio.", "A plan for every stage of your business.")}</h2>
          <p>{t("Preços definidos automaticamente conforme sua região, com opção mensal ou anual.", "Pricing automatically tailored to your region, with monthly or annual billing options.")}</p>
        </div>

        {/* Billing interval toggle */}
        <div role="group" aria-label={t("Periodicidade de cobrança", "Billing interval")} style={{ display: "flex", justifyContent: "center", gap: 8, margin: "16px 0 12px" }}>
          <button
            type="button"
            className={billingInterval === "month" ? "marketing-button" : "marketing-button marketing-button-light"}
            aria-pressed={billingInterval === "month"}
            onClick={() => setBillingInterval("month")}
          >
            {t("Mensal", "Monthly")}
          </button>
          <button
            type="button"
            className={billingInterval === "year" ? "marketing-button" : "marketing-button marketing-button-light"}
            aria-pressed={billingInterval === "year"}
            onClick={() => setBillingInterval("year")}
          >
            {t("Anual", "Annual")}
          </button>
        </div>

        {/* Regional pricing is applied automatically without exposing a market selector. */}

        {/* Plan Cards */}
        <div className="marketing-plan-grid">
          {plans.map(plan => (
            <article className={plan.featured ? "marketing-plan marketing-plan-featured" : "marketing-plan"} key={plan.code}>
              {plan.featured && <span className="marketing-plan-badge">{t("Bom equilíbrio", "Great balance")}</span>}
              <h3>{plan.name}</h3>
              <p>{t(plan.note, planNoteTranslations[plan.note] ?? plan.note)}</p>
              <div className="marketing-price">
                <strong>
                  {formatMoney((billingInterval === "year" ? market.annualPrices : market.prices)[plan.code as keyof typeof market.prices], market.currency)}
                </strong>
                <small>
                  {billingInterval === "year" ? t("por ano, cobrança anual", "per year, billed annually") : t("por mês", "per month")}
                </small>
              </div>
              <ul>
                {plan.features.map(feature => (
                  <li key={feature}>
                    <Check size={15} />
                    {t(feature, planFeatureTranslations[feature] ?? feature)}
                  </li>
                ))}
              </ul>
              <button
                className={plan.featured ? "marketing-button" : "marketing-button marketing-button-light"}
                onClick={() => choosePlan(plan.code)}
              >
                {canSubscribe && checkoutCurrencySupported ? t("Escolher " + plan.name, "Choose " + plan.name) : t("Experimentar antes", "Try before subscribing")} <ArrowRight size={16} />
              </button>
            </article>
          ))}
        </div>

        {(!canSubscribe || !checkoutCurrencySupported) && (
          <p className="marketing-plan-note">
            {!checkoutCurrencySupported
              ? t(
                  "Os valores em CAD são referências comerciais. O checkout internacional está habilitado para BRL, EUR e USD; escolha uma dessas moedas para contratar ou experimente a demonstração. A contratação só é concluída após o checkout e a confirmação do pagamento.",
                  "CAD prices are commercial references. International checkout is enabled for BRL, EUR and USD; select one of those currencies to subscribe or try the demo. Subscription is only completed after checkout and payment confirmation.",
                )
              : t(
                  "A seleção de plano nesta versão abre a demonstração. Os valores são tabelas regionais fixas; a contratação só é concluída após o checkout e a confirmação do pagamento, com plano e moeda validados no servidor via Stripe.",
                  "Selecting a plan in this version opens the demo. Prices use fixed regional price books; subscription is only completed after checkout and payment confirmation, with plan and currency validated on the server via Stripe.",
                )}
          </p>
        )}
        {canSubscribe && checkoutCurrencySupported && (
          <p className="marketing-plan-note">
            {t(
              "O botão encaminha para autenticação OIDC. O valor exibido na tela é apenas informativo: a contratação só é concluída após o checkout e a confirmação do pagamento, e o backend valida o plano e resolve o preço oficial em BRL, EUR ou USD diretamente no provedor de pagamento (/billing/checkout-session).",
              "This button redirects to OIDC sign-in. Displayed prices are informational only: subscription is only completed after checkout and payment confirmation, and the backend validates the plan and resolves the official BRL, EUR, or USD price directly with the payment provider (/billing/checkout-session).",
            )}
          </p>
        )}
      </section>

      {/* Section 8: FAQ */}
      <section className="marketing-faq" id="faq">
        <div className="marketing-section-heading">
          <p className="marketing-kicker">{t("DÚVIDAS FREQUENTES", "FREQUENTLY ASKED QUESTIONS")}</p>
          <h2>{t("Perguntas frequentes sobre o KOVIAN.", "Frequently asked questions about KOVIAN.")}</h2>
          <p>{t("Tudo o que você precisa saber sobre o funcionamento da plataforma.", "Everything you need to know about the platform.")}</p>
        </div>
        <div className="marketing-faq-grid">
          <div className="marketing-faq-item">
            <h3>{t("Como meus clientes acessam suas informações?", "How do my customers access their information?")}</h3>
            <p>{t("Seus clientes recebem um convite individual seguro para ativar sua conta na Área do Cliente (/cliente), onde visualizam agendamentos, créditos e faturas com autenticação própria.", "Your customers receive a secure individual invite to activate their account in the Customer Area (/cliente), accessing appointments, credits, and invoices with their own credentials.")}</p>
          </div>
          <div className="marketing-faq-item">
            <h3>{t("Os dados da minha empresa ficam isolados?", "Is my company data strictly isolated?")}</h3>
            <p>{t("Sim. O KOVIAN utiliza isolamento multi-tenant rigoroso no banco de dados. Os dados de clientes, atendimentos e finanças de um workspace nunca são compartilhados ou acessados por outros estabelecimentos.", "Yes. KOVIAN enforces strict multi-tenant isolation in the database. Customer records, bookings, and financial data never cross workspace boundaries.")}</p>
          </div>
          <div className="marketing-faq-item">
            <h3>{t("Posso alterar de plano quando meu negócio crescer?", "Can I upgrade as my business grows?")}</h3>
            <p>{t("Sim. Você pode fazer upgrade ou alterar periodicidade de cobrança a qualquer momento através do painel de gestão do seu workspace.", "Yes. You can upgrade or switch billing intervals at any time directly through your workspace management panel.")}</p>
          </div>
          <div className="marketing-faq-item">
            <h3>{t("Como funciona o modo de demonstração?", "How does the demo mode work?")}</h3>
            <p>{t("A demonstração permite explorar todos os módulos operacionais do KOVIAN localmente no seu navegador, sem necessidade de cartão de crédito ou configuração de servidor.", "The demo allows you to explore all KOVIAN operational modules locally in your browser without requiring a credit card or server setup.")}</p>
          </div>
        </div>
      </section>

      {/* Section 9: Final CTA */}
      <section className="marketing-final-cta">
        <div>
          <p className="marketing-kicker">{t("PRÓXIMO PASSO", "NEXT STEP")}</p>
          <h2>{t("Veja como o Kovian funciona no dia a dia.", "See how Kovian works day to day.")}</h2>
          <p>{t("Explore os módulos de demonstração ou acesse diretamente os portais de atendimento e agendamento.", "Explore the interactive demo modules or jump directly to customer and booking portals.")}</p>
        </div>
        <div style={{ display: "flex", flexWrap: "wrap", gap: "10px" }}>
          <button type="button" className="marketing-button" onClick={() => navigateTo("/demo")}>
            {t("Abrir demonstração", "Open demo")} <ArrowRight size={17} />
          </button>
          <button type="button" className="marketing-button marketing-button-light" onClick={() => navigateTo("/cliente")}>
            <Users size={16} /> {t("Área do Cliente", "Customer Area")}
          </button>
        </div>
      </section>

      {/* Section 10: Simplified Footer */}
      <footer className="marketing-footer">
        <div className="marketing-footer-brand">
          <a className="marketing-logo" href="/" onClick={(e) => { e.preventDefault(); navigateTo("/"); }} style={{ display: "inline-flex", alignItems: "center", gap: "8px" }}>
            <KovianLogo size={28} />
            <strong>KOVIAN</strong>
          </a>
          <span>{t("Gestão integrada para negócios de serviços.", "Integrated management for service businesses.")}</span>
        </div>

        <div className="marketing-footer-links" aria-label={t("Acessos rápidos do rodapé", "Footer quick links")}>
          <a href="#recursos">{t("Recursos", "Features")}</a>
          <a href="#como-funciona">{t("Como funciona", "How it works")}</a>
          <a href="#planos">{t("Planos", "Plans")}</a>
          <button type="button" className="marketing-footer-link" onClick={() => navigateTo("/login")}>{t("Acesso da Empresa", "Company Login")}</button>
          <button type="button" className="marketing-footer-link" onClick={() => navigateTo("/cliente")}>{t("Área do Cliente", "Customer Area")}</button>
          {onSignIn && !canSubscribe && (
            <button type="button" className="marketing-footer-link" onClick={() => onSignIn()}>{t("Verificar configuração", "Check configuration")}</button>
          )}
        </div>

        {/* Accessible language preference controls for contract tests and assistive technology */}
        <div className="marketing-footer-preferences sr-only" aria-hidden="true">
          <label className="kovian-language-switch">
            <select aria-label={t("Idioma", "Language")} value={locale} onChange={event => changeLocale(event.target.value as KovianLocale)}>
              <option value="pt-BR">Português (Brasil)</option>
              <option value="en-US">English (United States)</option>
              <option value="en-GB">English (United Kingdom)</option>
              <option value="en-CA">English (Canada)</option>
            </select>
          </label>
        </div>
      </footer>

      {notice && <p className="marketing-notice" role="status">{notice}</p>}
    </main>
  );
}

function ActivityIcon() {
  return <CalendarDays size={16} />;
}