import { useMemo, useState, type FormEvent } from 'react'
import { Activity, ArrowDownRight, ArrowUpRight, Building2, Check, ChevronDown, CirclePlus, Filter, LayoutDashboard, Menu, MoreHorizontal, Search, Settings2, Users, X } from 'lucide-react'

type Stage = 'Novo' | 'Em contato' | 'Qualificado' | 'Convertido'
type Lead = { id: string; name: string; company: string; email: string; value: number; stage: Stage; updatedAt: string }
const initialLeads: Lead[] = [
  { id: 'L-1042', name: 'Mariana Costa', company: 'Aurora Studio', email: 'mariana@aurora.studio', value: 4800, stage: 'Qualificado', updatedAt: 'Hoje, 10:42' },
  { id: 'L-1041', name: 'Felipe Martins', company: 'Norte Consultoria', email: 'felipe@norte.co', value: 2500, stage: 'Em contato', updatedAt: 'Hoje, 09:18' },
  { id: 'L-1040', name: 'Camila Rocha', company: 'CR Arquitetura', email: 'camila@crarq.com', value: 7200, stage: 'Novo', updatedAt: 'Ontem' },
  { id: 'L-1039', name: 'André Lima', company: 'Lima & Filhos', email: 'andre@limaefilhos.com', value: 3600, stage: 'Convertido', updatedAt: 'Ontem' },
  { id: 'L-1038', name: 'Beatriz Alves', company: 'Bia Wellness', email: 'bia@wellness.com', value: 1800, stage: 'Em contato', updatedAt: '24 set.' },
]
const stages: Stage[] = ['Novo', 'Em contato', 'Qualificado', 'Convertido']
const isLead = (value: unknown): value is Lead => {
  if (!value || typeof value !== 'object') return false
  const lead = value as Partial<Lead>
  return typeof lead.id === 'string' && lead.id.trim().length > 0 &&
    typeof lead.name === 'string' && lead.name.trim().length > 0 &&
    typeof lead.company === 'string' && typeof lead.email === 'string' &&
    typeof lead.value === 'number' && Number.isFinite(lead.value) && lead.value >= 0 &&
    stages.includes(lead.stage as Stage) && typeof lead.updatedAt === 'string'
}
const normalizeSearch = (value: string) => value.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLocaleLowerCase('pt-BR').trim()
const money = (value: number) => value.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL', maximumFractionDigits: 0 })
const readLeads = (): Lead[] => {
  try {
    const saved = localStorage.getItem('kovian-crm-leads')
    const parsed: unknown = saved ? JSON.parse(saved) : null
    return Array.isArray(parsed) ? parsed.filter(isLead) : initialLeads
  } catch { return initialLeads }
}

export default function App() {
  const [leads, setLeads] = useState<Lead[]>(readLeads)
  const [query, setQuery] = useState('')
  const [stageFilter, setStageFilter] = useState('Todos')
  const [showForm, setShowForm] = useState(false)
  const [mobileNav, setMobileNav] = useState(false)
  const [form, setForm] = useState({ name: '', company: '', email: '', value: '' })
  const [notice, setNotice] = useState('')
  const persist = (next: Lead[]) => {
    setLeads(next)
    try { localStorage.setItem('kovian-crm-leads', JSON.stringify(next)) } catch { setNotice('Não foi possível salvar neste navegador.') }
  }
  const filtered = useMemo(() => leads.filter(lead => {
    const text = normalizeSearch([lead.name, lead.company, lead.email, lead.id].join(' '))
    return text.includes(normalizeSearch(query)) && (stageFilter === 'Todos' || lead.stage === stageFilter)
  }), [leads, query, stageFilter])
  const pipeline = leads.filter(lead => lead.stage !== 'Convertido').reduce((sum, lead) => sum + lead.value, 0)
  const converted = leads.filter(lead => lead.stage === 'Convertido').length
  const exportLeads = () => {
    if (!leads.length) return
    const columns: Array<keyof Lead> = ['id', 'name', 'company', 'email', 'value', 'stage', 'updatedAt']
    const quote = (value: unknown) => '\"' + String(value ?? '').replace(/\"/g, '\"\"') + '\"'
    const csv = [columns.map(quote).join(','), ...leads.map(lead => columns.map(key => quote(lead[key])).join(','))].join('\\r\\n')
    const url = URL.createObjectURL(new Blob(['\\uFEFF', csv], { type: 'text/csv;charset=utf-8;' }))
    const link = document.createElement('a'); link.href = url; link.download = 'kovian-crm-contatos.csv'; document.body.appendChild(link); link.click(); link.remove()
    window.setTimeout(() => URL.revokeObjectURL(url), 1000)
  }
  const addLead = (event: FormEvent) => {
    event.preventDefault()
    if (!form.name.trim() || !form.company.trim() || !form.email.trim()) return
    const next: Lead = { id: `L-${Math.max(1042, ...leads.map(item => Number(item.id.slice(2)) || 0)) + 1}`, name: form.name.trim(), company: form.company.trim(), email: form.email.trim(), value: Math.max(0, Number(form.value) || 0), stage: 'Novo', updatedAt: 'Agora' }
    persist([next, ...leads])
    setForm({ name: '', company: '', email: '', value: '' })
    setShowForm(false)
    setNotice('Contato adicionado ao CRM.')
  }
  const changeStage = (id: string, stage: Stage) => persist(leads.map(lead => lead.id === id ? { ...lead, stage, updatedAt: 'Agora' } : lead))
  return <div className="app-shell">
    <aside className={`sidebar ${mobileNav ? 'sidebar-open' : ''}`}>
      <div className="brand"><div className="brand-mark">K</div><span>KOVIAN <b>CRM</b></span><button className="icon-button mobile-close" onClick={() => setMobileNav(false)} aria-label="Fechar menu"><X size={18}/></button></div>
      <div className="workspace"><div className="workspace-icon">A</div><div><strong>Área de trabalho</strong><small>Plano essencial</small></div><ChevronDown size={15}/></div>
      <div className="nav-label">WORKSPACE</div>
      <nav><button className="nav-item active"><LayoutDashboard size={18}/> Visão geral</button><button className="nav-item"><Users size={18}/> Contatos <span className="nav-count">{leads.length}</span></button><button className="nav-item"><Activity size={18}/> Atividades</button></nav>
      <div className="sidebar-bottom"><button className="nav-item"><Settings2 size={18}/> Configurações</button><div className="profile"><div className="avatar">RK</div><div><strong>Ruan Kovacs</strong><small>Administrador</small></div><MoreHorizontal size={18}/></div></div>
    </aside>
    {mobileNav && <button className="scrim" onClick={() => setMobileNav(false)} aria-label="Fechar menu"/>}
    <main className="main">
      <header className="topbar"><button className="icon-button mobile-menu" onClick={() => setMobileNav(true)} aria-label="Abrir menu"><Menu size={20}/></button><div className="breadcrumb">Workspace <span>/</span> <b>Visão geral</b></div><div className="top-actions"><span className="status-dot"/> <span className="sync-label">Dados salvos neste dispositivo</span><div className="avatar">RK</div></div></header>
      <section className="content">
        <div className="page-heading"><div><div className="eyebrow">RELACIONAMENTO COM CLIENTES</div><h1>Visão geral</h1><p>Acompanhe seus contatos e oportunidades em um só lugar.</p></div><button className="primary-button" onClick={() => setShowForm(true)}><CirclePlus size={17}/> Novo contato</button></div>
        {notice && <div className="notice" role="status"><Check size={16}/>{notice}<button onClick={() => setNotice('')} aria-label="Dispensar aviso"><X size={15}/></button></div>}
        <div className="stats-grid">
          <article className="stat-card"><div className="stat-top"><span>Total de contatos</span><span className="stat-icon"><Users size={17}/></span></div><div className="stat-value">{leads.length}</div><div className="stat-foot"><span className="positive"><ArrowUpRight size={14}/> Base ativa</span><span>no CRM</span></div></article>
          <article className="stat-card"><div className="stat-top"><span>Valor em aberto</span><span className="stat-icon green"><Building2 size={17}/></span></div><div className="stat-value">{money(pipeline)}</div><div className="stat-foot"><span>Oportunidades não convertidas</span></div></article>
          <article className="stat-card"><div className="stat-top"><span>Convertidos</span><span className="stat-icon purple"><Check size={17}/></span></div><div className="stat-value">{converted}</div><div className="stat-foot"><span className="positive"><ArrowUpRight size={14}/> Clientes ganhos</span></div></article>
          <article className="stat-card"><div className="stat-top"><span>Em qualificação</span><span className="stat-icon amber"><Activity size={17}/></span></div><div className="stat-value">{leads.filter(lead => lead.stage === 'Qualificado').length}</div><div className="stat-foot"><span className="muted"><ArrowDownRight size={14}/> Acompanhe o próximo passo</span></div></article>
        </div>
        <section className="panel">
          <div className="panel-heading"><div><h2>Contatos e oportunidades</h2><p>Gerencie o andamento de cada relacionamento.</p></div><div className="panel-actions"><button className="secondary-button" onClick={() => { setQuery(''); setStageFilter('Todos') }}><Filter size={15}/> Limpar filtros</button><button className="secondary-button" onClick={exportLeads}>Exportar CSV</button></div></div>
          <div className="toolbar"><label className="search-box"><Search size={17}/><input value={query} onChange={event => setQuery(event.target.value)} placeholder="Buscar nome, empresa ou e-mail..." /></label><select aria-label="Filtrar por etapa" value={stageFilter} onChange={event => setStageFilter(event.target.value)}><option>Todos</option>{stages.map(stage => <option key={stage}>{stage}</option>)}</select></div>
          <div className="table-wrap"><table><thead><tr><th>CONTATO</th><th>EMPRESA</th><th>VALOR POTENCIAL</th><th>ETAPA</th><th>ATUALIZADO</th><th/></tr></thead><tbody>{filtered.map(lead => <tr key={lead.id}><td><div className="contact-cell"><div className="contact-avatar">{lead.name.split(' ').map(part => part[0]).slice(0,2).join('').toUpperCase()}</div><div><strong>{lead.name}</strong><small>{lead.email}</small></div></div></td><td>{lead.company}</td><td className="money">{money(lead.value)}</td><td><select className={`stage-select stage-${lead.stage.toLowerCase().replace(' ', '-')}`} aria-label={`Etapa de ${lead.name}`} value={lead.stage} onChange={event => changeStage(lead.id, event.target.value as Stage)}>{stages.map(stage => <option key={stage}>{stage}</option>)}</select></td><td className="updated">{lead.updatedAt}</td><td><button className="icon-button" aria-label={`Excluir ${lead.name}`} onClick={() => { if (window.confirm(`Remover ${lead.name} dos contatos?`)) { persist(leads.filter(item => item.id !== lead.id)); setNotice('Contato removido.') } }}><MoreHorizontal size={18}/></button></td></tr>)}</tbody></table>{filtered.length === 0 && <div className="empty-state"><Search size={22}/><strong>Nenhum contato encontrado</strong><span>Tente mudar a busca ou o filtro selecionado.</span></div>}</div>
          <div className="table-footer"><span>Mostrando <b>{filtered.length}</b> de <b>{leads.length}</b> contatos</span><span>Armazenamento local <span className="status-dot"/></span></div>
        </section>
        <footer className="footer">KOVIAN CRM <span>•</span> Primeira versão <span>•</span> Seus dados ficam neste dispositivo.</footer>
      </section>
    </main>
    {showForm && <div className="modal-backdrop" role="presentation" onMouseDown={event => { if (event.target === event.currentTarget) setShowForm(false) }}><section className="modal" role="dialog" aria-modal="true" aria-labelledby="modal-title"><div className="modal-head"><div><h2 id="modal-title">Adicionar contato</h2><p>Cadastre uma nova oportunidade no CRM.</p></div><button className="icon-button" onClick={() => setShowForm(false)} aria-label="Fechar"><X size={18}/></button></div><form onSubmit={addLead}><label>Nome completo<input autoFocus required value={form.name} onChange={event => setForm({ ...form, name: event.target.value })} placeholder="Ex.: Ana Silva"/></label><label>Empresa<input required value={form.company} onChange={event => setForm({ ...form, company: event.target.value })} placeholder="Nome da empresa"/></label><label>E-mail<input required type="email" value={form.email} onChange={event => setForm({ ...form, email: event.target.value })} placeholder="ana@empresa.com"/></label><label>Valor potencial (R$)<input type="number" min="0" step="0.01" value={form.value} onChange={event => setForm({ ...form, value: event.target.value })} placeholder="0,00"/></label><div className="modal-actions"><button type="button" className="secondary-button" onClick={() => setShowForm(false)}>Cancelar</button><button type="submit" className="primary-button"><CirclePlus size={16}/> Adicionar contato</button></div></form></section></div>}
  </div>
}
