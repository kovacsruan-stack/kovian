import { useEffect, useMemo, useState, type FormEvent } from "react";
import {
  Activity, ArrowDownLeft, ArrowUpRight, Bell, CalendarDays, Check, CheckCircle2,
  ChevronDown, CircleHelp, Clock3, Command, CreditCard, LayoutDashboard, Menu,
  Plus, Search, Settings2, Sparkles, TrendingUp, Users, Wallet, X, Trash2,
} from "lucide-react";

type Customer = { id: number; name: string; email: string; phone: string; status: "Ativo" | "Lead" };
type Booking = { id: number; customer: string; service: string; date: string; time: string; status: "Confirmado" | "Aguardando" | "Concluído" };
type Entry = { id: number; description: string; type: "Receita" | "Despesa"; amount: number; date: string; status: "Recebido" | "Pendente" };
type Service = { id: number; name: string; duration: number; price: number; category: string };

const localDate = () => { const d = new Date(); return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`; };
const seedCustomers: Customer[] = [
  { id: 1, name: "Mariana Costa", email: "mariana@email.com", phone: "(31) 99912-3401", status: "Ativo" },
  { id: 2, name: "Rafael Alves", email: "rafael@email.com", phone: "(31) 99842-7110", status: "Ativo" },
  { id: 3, name: "Beatriz Ferreira", email: "beatriz@email.com", phone: "(31) 99123-8420", status: "Lead" },
  { id: 4, name: "Pedro Lima", email: "pedro@email.com", phone: "(31) 99765-1042", status: "Ativo" },
];
const seedBookings: Booking[] = [
  { id: 1, customer: "Mariana Costa", service: "Consultoria inicial", date: localDate(), time: "09:00", status: "Confirmado" },
  { id: 2, customer: "Rafael Alves", service: "Sessão individual", date: localDate(), time: "10:30", status: "Concluído" },
  { id: 3, customer: "Beatriz Ferreira", service: "Avaliação de serviço", date: localDate(), time: "13:00", status: "Confirmado" },
  { id: 4, customer: "Pedro Lima", service: "Retorno", date: localDate(), time: "14:30", status: "Aguardando" },
];
const seedEntries: Entry[] = [
  { id: 1, description: "Pacote de serviços", type: "Receita", amount: 1250, date: localDate(), status: "Recebido" },
  { id: 2, description: "Aluguel do espaço", type: "Despesa", amount: 950, date: localDate(), status: "Recebido" },
  { id: 3, description: "Mensalidade de cliente", type: "Receita", amount: 280, date: localDate(), status: "Pendente" },
];
const seedServices: Service[] = [
  { id: 1, name: "Consultoria inicial", duration: 60, price: 150, category: "Consultoria" },
  { id: 2, name: "Sessão individual", duration: 45, price: 90, category: "Atendimento" },
  { id: 3, name: "Avaliação de serviço", duration: 30, price: 60, category: "Avaliação" },
];
const money = (value: number) => value.toLocaleString("pt-BR", { style: "currency", currency: "BRL" });
const today = localDate;
const readDemo = <T,>(key: string, fallback: T): T => {
  try { const raw = localStorage.getItem(key); return raw ? JSON.parse(raw) as T : fallback; } catch { return fallback; }
};
const writeDemo = (key: string, value: unknown) => {
  try { localStorage.setItem(key, JSON.stringify(value)); } catch { /* Demo remains usable if storage is unavailable or full. */ }
};
const navigation = [
  { label: "Visão geral", icon: LayoutDashboard }, { label: "Clientes", icon: Users },
  { label: "Agenda", icon: CalendarDays }, { label: "Financeiro", icon: Wallet },
  { label: "Serviços", icon: Activity },
];

export default function App() {
  const [active, setActive] = useState("Visão geral");
  const [menuOpen, setMenuOpen] = useState(false);
  const [searchOpen, setSearchOpen] = useState(false);
  const [query, setQuery] = useState("");
  const [notice, setNotice] = useState("Ambiente de demonstração: os dados ficam somente neste navegador.");
  const [customers, setCustomers] = useState<Customer[]>(() => readDemo("kovian-demo-customers", seedCustomers));
  const [bookings, setBookings] = useState<Booking[]>(() => readDemo("kovian-demo-bookings", seedBookings));
  const [entries, setEntries] = useState<Entry[]>(() => readDemo("kovian-demo-entries", seedEntries));
  const [services] = useState<Service[]>(() => readDemo("kovian-demo-services", seedServices));
  const [modal, setModal] = useState<"customer" | "booking" | "entry" | null>(null);
  const [form, setForm] = useState({ name: "", email: "", phone: "", customer: "", service: "", date: today(), time: "15:00", description: "", type: "Receita", amount: "", status: "Recebido" });

  useEffect(() => { writeDemo("kovian-demo-customers", customers); }, [customers]);
  useEffect(() => { const onKeyDown = (event: KeyboardEvent) => { if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === "k") { event.preventDefault(); setSearchOpen((open) => !open); } if (event.key === "Escape") { setSearchOpen(false); setModal(null); } }; window.addEventListener("keydown", onKeyDown); return () => window.removeEventListener("keydown", onKeyDown); }, []);
  useEffect(() => { writeDemo("kovian-demo-bookings", bookings); }, [bookings]);
  useEffect(() => { writeDemo("kovian-demo-entries", entries); }, [entries]);
  useEffect(() => { writeDemo("kovian-demo-services", services); }, [services]);

  const filteredCustomers = useMemo(() => customers.filter((c) => `${c.name} ${c.email} ${c.phone}`.toLowerCase().includes(query.toLowerCase())), [customers, query]);
  const filteredBookings = useMemo(() => bookings.filter((b) => `${b.customer} ${b.service} ${b.date} ${b.status}`.toLowerCase().includes(query.toLowerCase())), [bookings, query]);
  const filteredEntries = useMemo(() => entries.filter((e) => `${e.description} ${e.type} ${e.status}`.toLowerCase().includes(query.toLowerCase())), [entries, query]);
  const revenue = entries.filter((e) => e.type === "Receita" && e.status === "Recebido").reduce((sum, e) => sum + e.amount, 0);
  const expenses = entries.filter((e) => e.type === "Despesa" && e.status === "Recebido").reduce((sum, e) => sum + e.amount, 0);
  const receivable = entries.filter((e) => e.type === "Receita" && e.status === "Pendente").reduce((sum, e) => sum + e.amount, 0);
  const todayBookings = bookings.filter((b) => b.date === today()).sort((a, b) => a.time.localeCompare(b.time));
  const openModal = (kind: "customer" | "booking" | "entry") => {
    setForm({ name: "", email: "", phone: "", customer: customers[0]?.name ?? "", service: services[0]?.name ?? "", date: today(), time: "15:00", description: "", type: "Receita", amount: "", status: "Recebido" });
    setModal(kind);
  };
  const saveForm = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (modal === "customer") {
      setCustomers((old) => [...old, { id: Date.now(), name: form.name.trim(), email: form.email.trim(), phone: form.phone.trim(), status: "Lead" }]);
      setActive("Clientes"); setNotice("Cliente adicionado aos dados demonstrativos.");
    } else if (modal === "booking") {
      if (customers.length === 0) { setNotice("Cadastre pelo menos um cliente antes de criar um agendamento."); return; }
      const startMinutes = (time: string) => { const [hours, minutes] = time.split(":").map(Number); return hours * 60 + minutes; };
      const durationFor = (serviceName: string) => services.find((service) => service.name === serviceName)?.duration ?? 30;
      const candidateStart = startMinutes(form.time);
      const candidateEnd = candidateStart + durationFor(form.service);
      const conflict = bookings.some((booking) => {
        if (booking.date !== form.date) return false;
        const existingStart = startMinutes(booking.time);
        const existingEnd = existingStart + durationFor(booking.service);
        return candidateStart < existingEnd && existingStart < candidateEnd;
      });
      if (conflict) { setNotice("Esse horário se sobrepõe a outro compromisso considerando a duração dos serviços. Escolha outro horário."); return; }
      setBookings((old) => [...old, { id: Date.now(), customer: form.customer, service: form.service, date: form.date, time: form.time, status: "Confirmado" as Booking["status"] }].sort((a, b) => a.date.localeCompare(b.date) || a.time.localeCompare(b.time)));
      setActive("Agenda"); setNotice("Agendamento demonstrativo criado sem sobreposição de horário.");
    } else if (modal === "entry") {
      const amount = Number(form.amount);
      if (!Number.isFinite(amount) || amount <= 0) { setNotice("Informe um valor maior que zero."); return; }
      setEntries((old) => [{ id: Date.now(), description: form.description.trim(), type: form.type as Entry["type"], amount, date: form.date, status: form.status as Entry["status"] }, ...old]);
      setActive("Financeiro"); setNotice("Lançamento salvo apenas na demonstração local; não houve movimentação bancária.");
    }
    setModal(null);
  };
  const removeCustomer = (id: number) => { const customer = customers.find((item) => item.id === id); if (!customer) return; const linkedBookings = bookings.filter((booking) => booking.customer === customer.name).length; setCustomers((old) => old.filter((item) => item.id !== id)); if (linkedBookings) setBookings((old) => old.filter((booking) => booking.customer !== customer.name)); setNotice(linkedBookings ? "Cliente removido e " + linkedBookings + " agendamento(s) local(is) associado(s) também removido(s)." : "Cliente removido dos dados demonstrativos."); };
  const updateBookingStatus = (id: number, status: Booking["status"]) => { setBookings((old) => old.map((b) => b.id === id ? { ...b, status } : b)); setNotice(`Agendamento atualizado para: ${status}.`); };
  const setActionNotice = (message: string) => setNotice(message);
  const pageTitle = active === "Visão geral" ? "Bom dia, vamos organizar?" : active;
  const subtitle = ({ "Visão geral": "Aqui está um resumo do que acontece na sua empresa.", Clientes: "Organize seus contatos e acompanhe o relacionamento.", Agenda: "Acompanhe compromissos e evite conflitos de horário.", Financeiro: "Registre movimentações e acompanhe os valores demonstrativos.", Serviços: "Configure o catálogo de serviços do seu negócio.", Relatórios: "Indicadores calculados a partir dos dados locais de demonstração.", Configurações: "Preferências visuais e recursos da demonstração." } as Record<string, string>)[active] ?? "Organize a rotina da sua empresa.";
  const newButton = active === "Clientes" ? "Novo cliente" : active === "Agenda" ? "Novo agendamento" : active === "Financeiro" ? "Novo lançamento" : "Nova atividade";

  return <div className="app-shell">
    <aside className={`sidebar ${menuOpen ? "sidebar-open" : ""}`}>
      <div className="brand"><div className="brand-mark"><Command size={21} strokeWidth={2.5} /></div><div><strong>kovian</strong><span>BUSINESS OS</span></div><button className="icon-button mobile-close" aria-label="Fechar menu" onClick={() => setMenuOpen(false)}><X size={18} /></button></div>
      <button className="workspace-switch" onClick={() => setActionNotice("A seleção de organizações reais depende da implementação de identidade e multi-tenancy no servidor.")}><div className="workspace-avatar">KD</div><div className="workspace-copy"><strong>Empresa demonstração</strong><span>Workspace local</span></div><ChevronDown size={16} /></button>
      <div className="nav-caption">ESPAÇO DE TRABALHO</div>
      <nav className="navigation">{navigation.map(({ label, icon: Icon }) => <button key={label} className={`nav-item ${active === label ? "active" : ""}`} onClick={() => { setActive(label); setMenuOpen(false); setQuery(""); }}><Icon size={18} /><span>{label}</span>{label === "Agenda" && <span className="nav-count">{todayBookings.length}</span>}</button>)}</nav>
      <div className="nav-caption tools-caption">FERRAMENTAS</div><nav className="navigation"><button className={`nav-item ${active === "Relatórios" ? "active" : ""}`} onClick={() => setActive("Relatórios")}><TrendingUp size={18} /><span>Relatórios</span></button><button className={`nav-item ${active === "Configurações" ? "active" : ""}`} onClick={() => setActive("Configurações")}><Settings2 size={18} /><span>Configurações</span></button></nav>
      <div className="sidebar-spacer" /><div className="ai-card"><div className="ai-card-icon"><Sparkles size={18} /></div><strong>Conheça o Kovi</strong><p>Assistente inteligente integrado à rotina do negócio.</p><button onClick={() => setActionNotice("Kovi AI ainda não está conectado. A integração exigirá contexto do tenant, permissões e trilha de auditoria.")}>Explorar Kovi <ArrowUpRight size={14} /></button></div>
      <div className="profile"><div className="profile-avatar">KD</div><div className="profile-copy"><strong>Administrador demo</strong><span>Sem autenticação</span></div><button className="icon-button" aria-label="Ajuda" onClick={() => setActionNotice("Esta versão é uma demonstração local, não uma aplicação pronta para produção.")}><CircleHelp size={18} /></button></div>
    </aside>
    {menuOpen && <button className="scrim" aria-label="Fechar menu" onClick={() => setMenuOpen(false)} />}
    <main className="main-area"><header className="topbar"><button className="icon-button mobile-menu" aria-label="Abrir menu" onClick={() => setMenuOpen(true)}><Menu size={20} /></button><div className="breadcrumbs"><span>Workspace</span><span className="crumb-separator">/</span><strong>{active}</strong></div><div className="top-actions"><button className="search-trigger" onClick={() => setSearchOpen(!searchOpen)}><Search size={16} /><span>Buscar</span><kbd>⌘ K</kbd></button><button className="icon-button notification-button" aria-label="Avisos" onClick={() => setActionNotice("Não há notificações de servidor nesta demonstração.")}><Bell size={18} /></button><div className="top-avatar">KD</div></div></header>
      {searchOpen && <div className="search-panel"><Search size={18} /><input autoFocus value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Buscar clientes, agenda ou lançamentos..." onKeyDown={(e) => { if (e.key === "Escape") setSearchOpen(false); }} /><button onClick={() => { setSearchOpen(false); setQuery(""); }} aria-label="Limpar busca"><X size={16} /></button><span>Busca local</span></div>}
      <div className="content"><div className="welcome-row"><div><div className="eyebrow"><span className="status-dot" /> AMBIENTE DE DEMONSTRAÇÃO</div><h1>{pageTitle}{active === "Visão geral" && <span> ✳</span>}</h1><p className="subtitle">{subtitle}</p></div><button className="primary-button" onClick={() => openModal(active === "Clientes" ? "customer" : active === "Agenda" ? "booking" : "entry")}><Plus size={17} /> {newButton}</button></div>
        {notice && <div className="notice"><CheckCircle2 size={17} /><span>{notice}</span><button aria-label="Dispensar aviso" onClick={() => setNotice("")}><X size={15} /></button></div>}
        {(active === "Visão geral" || active === "Relatórios") && <>
          <section className="stats-grid" aria-label="Indicadores da empresa">
            {[{ label: "Receita recebida", value: money(revenue), delta: "Dados locais", icon: Wallet, tone: "violet" }, { label: "Clientes cadastrados", value: String(customers.length), delta: `${customers.filter(c => c.status === "Ativo").length} ativos`, icon: Users, tone: "blue" }, { label: "Compromissos hoje", value: String(todayBookings.length), delta: `${todayBookings.filter(b => b.status === "Confirmado").length} confirmados`, icon: CalendarDays, tone: "amber" }, { label: "A receber", value: money(receivable), delta: "Valores pendentes", icon: CreditCard, tone: "green" }].map(({ label, value, delta, icon: Icon, tone }) => <article className="stat-card" key={label}><div className="stat-top"><span>{label}</span><span className={`stat-icon ${tone}`}><Icon size={18} /></span></div><div className="stat-value">{value}</div><div className="stat-delta neutral"><Clock3 size={14} /><span>{delta}</span></div></article>)}
          </section>
          <section className="main-grid"><article className="panel revenue-panel"><div className="panel-heading"><div><h2>Resumo financeiro</h2><p>Valores derivados dos lançamentos locais</p></div><span className="demo-tag">DEMO</span></div><div className="finance-summary"><div><span>Entradas recebidas</span><strong className="positive">{money(revenue)}</strong></div><div><span>Despesas pagas</span><strong className="negative">{money(expenses)}</strong></div><div><span>Saldo demonstrativo</span><strong>{money(revenue - expenses)}</strong></div></div><div className="chart-caption">Este saldo não representa saldo bancário ou contabilidade oficial.</div><div className="quick-actions"><button onClick={() => openModal("entry")}><ArrowDownLeft size={16} /> Registrar receita/despesa</button><button onClick={() => setActive("Financeiro")}>Ver lançamentos <ArrowUpRight size={15} /></button></div></article>
          <article className="panel agenda-panel"><div className="panel-heading"><div><h2>Agenda de hoje</h2><p>Próximos compromissos locais</p></div><button className="text-button" onClick={() => setActive("Agenda")}>Ver agenda <ArrowUpRight size={15} /></button></div><div className="agenda-date"><CalendarDays size={16} /><span>{new Date().toLocaleDateString("pt-BR", { weekday: "long", day: "2-digit", month: "long" })}</span><span className="agenda-total">{todayBookings.length} compromissos</span></div><div className="booking-list">{todayBookings.slice(0, 4).map((b) => <div className="booking" key={b.id}><span className="booking-avatar lilac">{b.customer.split(" ").map(n => n[0]).slice(0, 2).join("")}</span><div className="booking-details"><strong>{b.customer}</strong><span>{b.service}</span><small><Clock3 size={12} /> {b.time}</small></div><span className={`booking-status ${b.status === "Confirmado" ? "confirmed" : b.status === "Concluído" ? "in-progress" : "waiting"}`}>{b.status}</span></div>)}{todayBookings.length === 0 && <p className="empty-state">Nenhum compromisso para hoje. Crie um agendamento para começar.</p>}</div></article></section>
          <section className="bottom-grid"><article className="panel activity-panel"><div className="panel-heading"><div><h2>Atividade recente</h2><p>Resumo do ambiente local</p></div></div><div className="activity-row"><span className="activity-icon activity-green"><CheckCircle2 size={17} /></span><div><strong>{customers.length} clientes cadastrados</strong><p>Registros armazenados neste navegador</p></div></div><div className="activity-row"><span className="activity-icon activity-blue"><CalendarDays size={17} /></span><div><strong>{bookings.length} agendamentos</strong><p>Conflitos de horário verificados no formulário</p></div></div><div className="activity-row"><span className="activity-icon activity-violet"><Wallet size={17} /></span><div><strong>{entries.length} lançamentos financeiros</strong><p>Sem conexão bancária ou contábil</p></div></div></article><article className="panel getting-started"><div className="getting-icon"><Sparkles size={20} /></div><div className="getting-copy"><span className="eyebrow">PRÓXIMO PASSO</span><h2>Um só lugar para o seu negócio.</h2><p>Esta base interativa ajuda a validar fluxos. Multi-tenancy, autenticação, API, persistência no servidor e Kovi AI ainda precisam ser implementados.</p><button className="text-button" onClick={() => setActionNotice("A próxima etapa de engenharia é a fundação de identidade/tenant no servidor antes de conectar dados reais.")}>Ver próximos passos <ArrowUpRight size={15} /></button></div></article></section>
        </>}
        {active === "Clientes" && <section className="panel data-panel"><div className="panel-heading"><div><h2>Clientes e contatos</h2><p>{filteredCustomers.length} registros encontrados</p></div><button className="secondary-button" onClick={() => openModal("customer")}><Plus size={15} /> Novo cliente</button></div><div className="table-wrap"><table><thead><tr><th>Cliente</th><th>Contato</th><th>Status</th><th>Ações</th></tr></thead><tbody>{filteredCustomers.map(c => <tr key={c.id}><td><strong>{c.name}</strong><small>ID local #{c.id}</small></td><td>{c.email || "—"}<small>{c.phone || "Sem telefone"}</small></td><td><span className={`booking-status ${c.status === "Ativo" ? "confirmed" : "waiting"}`}>{c.status}</span></td><td><button className="row-action" onClick={() => removeCustomer(c.id)} aria-label={`Remover ${c.name}`}><Trash2 size={15} /></button></td></tr>)}</tbody></table>{filteredCustomers.length === 0 && <p className="empty-state">Nenhum cliente corresponde à busca.</p>}</div></section>}
        {active === "Agenda" && <section className="panel data-panel"><div className="panel-heading"><div><h2>Compromissos</h2><p>Ordenados por data e horário; dados locais de demonstração</p></div><button className="secondary-button" onClick={() => openModal("booking")}><Plus size={15} /> Novo agendamento</button></div><div className="table-wrap"><table><thead><tr><th>Data e hora</th><th>Cliente</th><th>Serviço</th><th>Status</th><th>Ação</th></tr></thead><tbody>{filteredBookings.slice().sort((a,b)=>a.date.localeCompare(b.date)||a.time.localeCompare(b.time)).map(b => <tr key={b.id}><td><strong>{new Date(`${b.date}T12:00:00`).toLocaleDateString("pt-BR")}</strong><small>{b.time}</small></td><td>{b.customer}</td><td>{b.service}</td><td><span className={`booking-status ${b.status === "Confirmado" ? "confirmed" : b.status === "Concluído" ? "in-progress" : "waiting"}`}>{b.status}</span></td><td><select className="status-select" aria-label={`Status de ${b.customer}`} value={b.status} onChange={e => updateBookingStatus(b.id, e.target.value as Booking["status"])}><option>Confirmado</option><option>Aguardando</option><option>Concluído</option></select></td></tr>)}</tbody></table>{filteredBookings.length === 0 && <p className="empty-state">Nenhum compromisso encontrado.</p>}</div></section>}
        {active === "Financeiro" && <section className="panel data-panel"><div className="panel-heading"><div><h2>Lançamentos financeiros</h2><p>Controle demonstrativo, sem integração bancária</p></div><button className="secondary-button" onClick={() => openModal("entry")}><Plus size={15} /> Novo lançamento</button></div><div className="finance-totals"><div><span>Receitas recebidas</span><strong className="positive">{money(revenue)}</strong></div><div><span>Despesas pagas</span><strong className="negative">{money(expenses)}</strong></div><div><span>Saldo local</span><strong>{money(revenue-expenses)}</strong></div><div><span>Receitas pendentes</span><strong>{money(receivable)}</strong></div></div><div className="table-wrap"><table><thead><tr><th>Descrição</th><th>Tipo</th><th>Data</th><th>Status</th><th>Valor</th></tr></thead><tbody>{filteredEntries.map(e => <tr key={e.id}><td><strong>{e.description}</strong></td><td><span className={e.type === "Receita" ? "positive" : "negative"}>{e.type}</span></td><td>{new Date(`${e.date}T12:00:00`).toLocaleDateString("pt-BR")}</td><td><span className={`booking-status ${e.status === "Recebido" ? "confirmed" : "waiting"}`}>{e.status}</span></td><td className={e.type === "Receita" ? "positive" : "negative"}>{e.type === "Despesa" ? "− " : "+ "}{money(e.amount)}</td></tr>)}</tbody></table>{filteredEntries.length === 0 && <p className="empty-state">Nenhum lançamento encontrado.</p>}</div></section>}
        {active === "Serviços" && <section className="panel data-panel"><div className="panel-heading"><div><h2>Catálogo de serviços</h2><p>Serviços de exemplo usados nos agendamentos</p></div><span className="demo-tag">SOMENTE LEITURA</span></div><div className="service-grid">{services.map(s => <article className="service-card" key={s.id}><span className="service-symbol"><Activity size={18} /></span><span className="service-category">{s.category}</span><h3>{s.name}</h3><p>{s.duration} minutos de duração</p><strong>{money(s.price)}</strong></article>)}</div><p className="muted-note">A edição do catálogo será conectada ao backend após a definição de tenant, permissões e API.</p></section>}
        {active === "Configurações" && <section className="panel data-panel"><div className="panel-heading"><div><h2>Configurações do workspace</h2><p>Prévia das opções de personalização</p></div></div><div className="settings-list"><div><div><strong>Identidade visual</strong><p>Marca, logotipo e cores por organização</p></div><span className="booking-status waiting">Planejado</span></div><div><div><strong>Módulos habilitados</strong><p>Ative apenas os recursos relevantes ao negócio</p></div><span className="booking-status waiting">Planejado</span></div><div><div><strong>Usuários e permissões</strong><p>Perfis e acesso por função, validados no servidor</p></div><span className="booking-status waiting">Necessário</span></div><div><div><strong>Domínio personalizado</strong><p>Resolução segura de domínio por tenant</p></div><span className="booking-status waiting">Planejado</span></div></div></section>}
        <footer className="footer"><span>© 2026 Kovian</span><span><span className="footer-dot" /> Demo local · dados fictícios</span><span>Feito para simplificar negócios <span className="footer-heart">♥</span></span></footer>
      </div>
    </main>
    {modal && <div className="modal-backdrop" role="presentation" onMouseDown={e => { if (e.target === e.currentTarget) setModal(null); }}><section className="modal-card" role="dialog" aria-modal="true" aria-labelledby="modal-title"><div className="modal-heading"><div><h2 id="modal-title">{modal === "customer" ? "Novo cliente" : modal === "booking" ? "Novo agendamento" : "Novo lançamento"}</h2><p>Salvo apenas no armazenamento local deste navegador.</p></div><button className="icon-button" aria-label="Fechar" onClick={() => setModal(null)}><X size={18} /></button></div><form onSubmit={saveForm}>
      {modal === "customer" && <><label>Nome completo<input required autoFocus maxLength={120} value={form.name} onChange={e => setForm({...form, name:e.target.value})} placeholder="Nome do cliente" /></label><label>E-mail<input type="email" maxLength={180} value={form.email} onChange={e => setForm({...form, email:e.target.value})} placeholder="cliente@email.com" /></label><label>Telefone<input maxLength={40} value={form.phone} onChange={e => setForm({...form, phone:e.target.value})} placeholder="(00) 00000-0000" /></label></>}
      {modal === "booking" && <>{customers.length === 0 ? <p className="empty-state">Cadastre um cliente antes de criar um agendamento.</p> : <label>Cliente<select required value={form.customer} onChange={e => setForm({...form, customer:e.target.value})}>{customers.map(c=><option key={c.id}>{c.name}</option>)}</select></label>}<label>Serviço<select required value={form.service} onChange={e => setForm({...form, service:e.target.value})}>{services.map(s=><option key={s.id}>{s.name}</option>)}</select></label><div className="form-row"><label>Data<input required type="date" min={today()} value={form.date} onChange={e=>setForm({...form,date:e.target.value})}/></label><label>Horário<input required type="time" value={form.time} onChange={e=>setForm({...form,time:e.target.value})}/></label></div></>}
      {modal === "entry" && <><label>Descrição<input required autoFocus maxLength={140} value={form.description} onChange={e=>setForm({...form,description:e.target.value})} placeholder="Ex.: pagamento de serviço" /></label><div className="form-row"><label>Tipo<select value={form.type} onChange={e=>setForm({...form,type:e.target.value})}><option>Receita</option><option>Despesa</option></select></label><label>Valor (R$)<input required type="number" min="0.01" step="0.01" value={form.amount} onChange={e=>setForm({...form,amount:e.target.value})} placeholder="0,00" /></label></div><div className="form-row"><label>Data<input required type="date" value={form.date} onChange={e=>setForm({...form,date:e.target.value})}/></label><label>Status<select value={form.status} onChange={e=>setForm({...form,status:e.target.value})}><option>Recebido</option><option>Pendente</option></select></label></div></>}
      <div className="modal-actions"><button type="button" className="secondary-button" onClick={()=>setModal(null)}>Cancelar</button><button type="submit" className="primary-button"><Check size={16}/> Salvar demonstração</button></div>
    </form></section></div>}
  </div>;
}
