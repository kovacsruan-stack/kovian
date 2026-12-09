import { useMemo, useState } from "react";
import { Activity, CalendarDays, CheckCircle2, ChevronLeft, ChevronRight, Eye, Grid2X2, List, Plus, Search, UserRound, Users, Wallet, Pencil, MoreVertical, TrendingUp } from "lucide-react";
import type { Booking, Customer, MembershipContract, RetentionOverview } from "../lib/api";

type Props = {
  customers: Customer[];
  bookings: Booking[];
  contracts: MembershipContract[];
  retentionInsights: RetentionOverview | null;
  retentionUnavailable: boolean;
  loading: boolean;
  saving: boolean;
  onCreate: () => void;
  onEdit: (customer: Customer) => void;
  onToggleStatus: (customer: Customer) => void;
  onArchive: (customer: Customer) => void;
  onOpenStudent: (customerId: string) => void;
  onOpenAgenda: () => void;
};

type StatusFilter = "ALL" | Customer["status"];
type SortMode = "NAME" | "RECENT" | "STATUS";
const PAGE_SIZE = 8;
const normalize = (value: string) => value.normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLocaleLowerCase("pt-BR");
const initials = (name: string) => name.trim().split(/\s+/).slice(0, 2).map((part) => part[0]?.toUpperCase() ?? "").join("");

export function StudentDirectoryPanel({ customers, bookings, contracts, retentionInsights, retentionUnavailable, loading, saving, onCreate, onEdit, onToggleStatus, onArchive, onOpenStudent, onOpenAgenda }: Props) {
  const [query, setQuery] = useState("");
  const [status, setStatus] = useState<StatusFilter>("ALL");
  const [plan, setPlan] = useState("ALL");
  const [sort, setSort] = useState<SortMode>("NAME");
  const [view, setView] = useState<"TABLE" | "GRID">("TABLE");
  const [page, setPage] = useState(0);
  const [menuId, setMenuId] = useState<string | null>(null);

  const activeContracts = useMemo(() => contracts.filter((item) => item.status === "ACTIVE"), [contracts]);
  const contractsByCustomer = useMemo(() => {
    const map = new Map<string, MembershipContract>();
    for (const contract of activeContracts) if (!map.has(contract.customerId)) map.set(contract.customerId, contract);
    return map;
  }, [activeContracts]);
  const filtered = useMemo(() => {
    const term = normalize(query.trim());
    const result = customers.filter((customer) => {
      const matchesQuery = !term || normalize(`${customer.fullName} ${customer.email ?? ""} ${customer.phone ?? ""} ${customer.id}`).includes(term);
      const matchesStatus = status === "ALL" || customer.status === status;
      const contract = contractsByCustomer.get(customer.id);
      const matchesPlan = plan === "ALL" || (plan === "WITH_PLAN" ? Boolean(contract) : !contract);
      return matchesQuery && matchesStatus && matchesPlan;
    });
    return result.sort((a, b) => {
      if (sort === "NAME") return a.fullName.localeCompare(b.fullName, "pt-BR");
      if (sort === "STATUS") return a.status.localeCompare(b.status) || a.fullName.localeCompare(b.fullName, "pt-BR");
      const latestActivity = (customerId: string) => bookings
        .filter((booking) => booking.customerId === customerId)
        .reduce((latest, booking) => Math.max(latest, Date.parse(booking.createdAt) || 0), 0);
      return latestActivity(b.id) - latestActivity(a.id);
    });
  }, [customers, bookings, query, status, plan, sort, contractsByCustomer]);
  const pageCount = Math.max(1, Math.ceil(filtered.length / PAGE_SIZE));
  const currentPage = Math.min(page, pageCount - 1);
  const visible = filtered.slice(currentPage * PAGE_SIZE, (currentPage + 1) * PAGE_SIZE);
  const active = customers.filter((item) => item.status === "ACTIVE").length;
  const inactive = customers.filter((item) => item.status === "INACTIVE").length;
  const leads = customers.filter((item) => item.status === "LEAD").length;
  const withPlan = customers.filter((item) => item.status !== "ARCHIVED" && contractsByCustomer.has(item.id)).length;
  const attendance = useMemo(() => {
    const now = Date.now();
    const start = now - 30 * 24 * 60 * 60 * 1000;
    const recent = bookings.filter((item) => {
      const time = Date.parse(item.startsAt);
      return Number.isFinite(time) && time >= start && time <= now && (item.status === "COMPLETED" || item.status === "NO_SHOW");
    });
    const completed = recent.filter((item) => item.status === "COMPLETED").length;
    return recent.length ? Math.round((completed / recent.length) * 100) : null;
  }, [bookings]);
  const statusLabel = (value: Customer["status"]) => ({ ACTIVE: "Ativo", INACTIVE: "Inativo", LEAD: "Interessado", ARCHIVED: "Arquivado" })[value];
  const planLabel = (customer: Customer) => contractsByCustomer.get(customer.id)?.planName ?? "Sem plano ativo";

  return <section className="student-directory" data-module="customers">
    <header className="student-directory-heading">
      <div className="student-directory-title"><span className="student-directory-icon"><Users size={34}/></span><div><h1>Alunos</h1><p>Gerencie seus alunos de forma simples e eficiente</p></div></div>
      <button type="button" className="student-primary-action" onClick={onCreate}><Plus size={18}/> Novo Aluno</button>
    </header>

    <div className="student-kpis" aria-label="Resumo de alunos">
      <article className="student-kpi student-kpi-purple"><Users/><div><span>Total de Alunos</span><strong>{customers.length}</strong><small>{leads} interessados</small></div><TrendingUp className="student-kpi-decoration"/></article>
      <article className="student-kpi student-kpi-green"><CheckCircle2/><div><span>Ativos</span><strong>{active}</strong><small>{customers.length ? Math.round(active / customers.length * 100) : 0}% do total</small></div></article>
      <article className="student-kpi student-kpi-orange"><UserRound/><div><span>Inativos</span><strong>{inactive}</strong><small>{customers.length ? Math.round(inactive / customers.length * 100) : 0}% do total</small></div></article>
      <article className="student-kpi student-kpi-blue"><Wallet/><div><span>Com plano ativo</span><strong>{withPlan}</strong><small>Contratos vigentes</small></div></article>
    </div>

    <div className="student-directory-layout">
      <section className="student-list-panel">
        <div className="student-toolbar">
          <label className="student-search"><Search size={17}/><input value={query} onChange={(event) => { setQuery(event.target.value); setPage(0); }} placeholder="Buscar por nome, telefone ou matrícula..." aria-label="Buscar alunos"/></label>
          <select aria-label="Filtrar por status" value={status} onChange={(event) => { setStatus(event.target.value as StatusFilter); setPage(0); }}><option value="ALL">Todos os status</option><option value="ACTIVE">Ativos</option><option value="INACTIVE">Inativos</option><option value="LEAD">Interessados</option><option value="ARCHIVED">Arquivados</option></select>
          <select aria-label="Filtrar por plano" value={plan} onChange={(event) => { setPlan(event.target.value); setPage(0); }}><option value="ALL">Todos os planos</option><option value="WITH_PLAN">Com plano ativo</option><option value="WITHOUT_PLAN">Sem plano ativo</option></select>
          <select aria-label="Ordenar alunos" value={sort} onChange={(event) => setSort(event.target.value as SortMode)}><option value="NAME">Nome</option><option value="RECENT">Mais recentes</option><option value="STATUS">Status</option></select>
          <div className="student-view-toggle" aria-label="Modo de visualização"><button type="button" aria-label="Visualização em cartões" aria-pressed={view === "GRID"} className={view === "GRID" ? "active" : ""} onClick={() => setView("GRID")}><Grid2X2 size={17}/></button><button type="button" aria-label="Visualização em tabela" aria-pressed={view === "TABLE"} className={view === "TABLE" ? "active" : ""} onClick={() => setView("TABLE")}><List size={18}/></button></div>
        </div>
        {loading ? <p className="student-empty" role="status">Carregando alunos...</p> : visible.length === 0 && view === "TABLE" ? <div className="student-table-wrap"><table className="student-table"><thead><tr><th>Aluno</th><th>Plano</th><th>Status</th><th>Frequência</th><th>Próxima aula</th><th>Ações</th></tr></thead><tbody><tr><td colSpan={6}><div className="student-empty"><Users size={30}/><strong>Nenhum aluno encontrado</strong><span>Altere os filtros ou cadastre um novo aluno.</span></div></td></tr></tbody></table></div> : visible.length === 0 ? <div className="student-empty"><Users size={30}/><strong>Nenhum aluno encontrado</strong><span>Altere os filtros ou cadastre um novo aluno.</span></div> : view === "TABLE" ? <div className="student-table-wrap"><table className="student-table"><thead><tr><th>Aluno</th><th>Plano</th><th>Status</th><th>Frequência</th><th>Próxima aula</th><th>Ações</th></tr></thead><tbody>{visible.map((customer) => {
          const next = bookings.filter((item) => item.customerId === customer.id && ["PENDING", "CONFIRMED"].includes(item.status) && Date.parse(item.startsAt) >= Date.now()).sort((a, b) => Date.parse(a.startsAt) - Date.parse(b.startsAt))[0];
          const history = bookings.filter((item) => item.customerId === customer.id && ["COMPLETED", "NO_SHOW"].includes(item.status));
          const attendanceRate = history.length ? Math.round(history.filter((item) => item.status === "COMPLETED").length / history.length * 100) : null;
          return <tr key={customer.id}><td><div className="student-person"><span className="student-avatar">{initials(customer.fullName)}</span><span><strong>{customer.fullName}</strong><small>{customer.phone || customer.email || "Sem contato informado"}</small></span></div></td><td><span className={contractsByCustomer.has(customer.id) ? "student-plan-badge" : "student-plan-muted"}>{planLabel(customer)}</span></td><td><span className={`student-status student-status-${customer.status.toLowerCase()}`}><i/>{statusLabel(customer.status)}</span></td><td>{attendanceRate === null ? <span className="student-frequency-note">Sem registros</span> : <span className="student-frequency-value">{attendanceRate}%</span>}</td><td>{next ? <span className="student-next-class">{new Date(next.startsAt).toLocaleString("pt-BR", { dateStyle: "short", timeStyle: "short" })}</span> : <span className="student-frequency-note">Não agendada</span>}</td><td><div className="student-row-actions"><button type="button" aria-label={`Abrir ficha de ${customer.fullName}`} title="Aluno 360°" onClick={() => onOpenStudent(customer.id)}><Eye size={17}/></button><button type="button" aria-label={`Editar ${customer.fullName}`} title="Editar" disabled={saving} onClick={() => onEdit(customer)}><Pencil size={16}/></button><div className="student-more-wrap"><button type="button" aria-label={`Mais ações para ${customer.fullName}`} aria-expanded={menuId === customer.id} onClick={() => setMenuId(menuId === customer.id ? null : customer.id)}><MoreVertical size={17}/></button>{menuId === customer.id && <div className="student-more-menu"><button type="button" disabled={saving || customer.status === "ARCHIVED"} onClick={() => { onToggleStatus(customer); setMenuId(null); }}>{customer.status === "INACTIVE" ? "Ativar aluno" : "Inativar aluno"}</button><button type="button" disabled={saving || customer.status === "ARCHIVED"} onClick={() => { onArchive(customer); setMenuId(null); }}>Arquivar aluno</button></div>}</div></div></td></tr>;
        })}</tbody></table></div> : <div className="student-card-grid">{visible.map((customer) => <article className="student-card" key={customer.id}><div className="student-person"><span className="student-avatar">{initials(customer.fullName)}</span><span><strong>{customer.fullName}</strong><small>{customer.phone || customer.email || "Sem contato informado"}</small></span></div><span className={`student-status student-status-${customer.status.toLowerCase()}`}><i/>{statusLabel(customer.status)}</span><p>{planLabel(customer)}</p><div className="student-card-actions"><button type="button" onClick={() => onOpenStudent(customer.id)}><Eye size={15}/> Ver ficha</button><button type="button" disabled={saving} onClick={() => onEdit(customer)}><Pencil size={15}/> Editar</button></div></article>)}</div>}
        <footer className="student-pagination"><span>Mostrando {filtered.length ? currentPage * PAGE_SIZE + 1 : 0} a {Math.min((currentPage + 1) * PAGE_SIZE, filtered.length)} de {filtered.length} alunos carregados</span><div><button type="button" aria-label="Página anterior" disabled={currentPage === 0} onClick={() => setPage((value) => Math.max(0, value - 1))}><ChevronLeft size={17}/></button><span>Página {currentPage + 1} de {pageCount}</span><button type="button" aria-label="Próxima página" disabled={currentPage >= pageCount - 1} onClick={() => setPage((value) => Math.min(pageCount - 1, value + 1))}><ChevronRight size={17}/></button></div></footer>
      </section>

      <aside className="student-side-column"><section className="student-highlight-panel"><div className="student-side-title"><TrendingUp size={19}/><strong>Destaques do mês</strong></div><div className="student-highlight-number"><strong>{attendance === null ? "—" : `${attendance}%`}</strong><span>Comparecimento nos últimos 30 dias</span></div><div className="student-highlight-stats"><div><strong>{retentionInsights?.activeCustomers ?? active}</strong><span>Ativos</span></div><div><strong>{retentionInsights?.atRisk ?? "—"}</strong><span>Em atenção</span></div></div><small className="student-data-note">{retentionUnavailable ? "Insights de retenção indisponíveis no momento. Nenhuma campanha foi enviada." : retentionInsights ? `${retentionInsights.methodology} Janela de análise: ${retentionInsights.lookbackDays} dias.` : "Carregando indicadores reais de retenção do workspace."}</small>{retentionInsights?.candidates?.length ? <div className="student-retention-list">{retentionInsights.candidates.slice(0, 4).map((candidate) => <button type="button" key={candidate.customerId} onClick={() => onOpenStudent(candidate.customerId)}><strong>{candidate.customerName}</strong><span>{candidate.inactiveDays} dias sem retorno</span></button>)}</div> : null}</section>
        <section className="student-quick-panel"><div className="student-side-title"><Activity size={19}/><strong>Ações Rápidas</strong></div><button type="button" onClick={onOpenAgenda}><CalendarDays size={17}/> Agendar aula</button><button type="button" onClick={onOpenAgenda}><Users size={17}/> Ver agenda e turmas</button><button type="button" onClick={onOpenAgenda}><CheckCircle2 size={17}/> Registrar presença</button><button type="button" onClick={() => { setStatus("INACTIVE"); setPage(0); }}><TrendingUp size={17}/> Ver alunos inativos</button></section>
      </aside>
    </div>
    <footer className="student-directory-tip"><span>✦</span><div><strong>Dica do Dia</strong><small>Acompanhe a frequência dos alunos e faça contato antes que a rotina seja interrompida.</small></div><button type="button" onClick={onOpenAgenda}>Abrir agenda <ChevronRight size={16}/></button></footer>
  </section>;
}
