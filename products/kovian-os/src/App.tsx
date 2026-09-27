import { useEffect, useMemo, useState, type FormEvent } from 'react';
import './styles.css';

type AppLink = { id: string; name: string; category: string; description: string; status: 'Disponível' | 'MVP local' | 'Em desenvolvimento'; href: string };
type Task = { id: string; title: string; done: boolean };

const normalizeSearch = (value: string) => value.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLocaleLowerCase('pt-BR').trim();
const isTask = (value: unknown): value is Task => {
  if (!value || typeof value !== 'object') return false;
  const task = value as Partial<Task>;
  return typeof task.id === 'string' && task.id.length > 0 && typeof task.title === 'string' && task.title.trim().length > 0 && task.title.length <= 120 && typeof task.done === 'boolean';
};

const apps: AppLink[] = [
  { id: 'gestao', name: 'KOVIAN Gestão', category: 'Operação', description: 'Gestão de clientes, processos e rotina empresarial.', status: 'Disponível', href: 'https://github.com/kovacsruan-stack/kovian/tree/codex/kovian-gestao-dashboard-finance-2026-09-27/products/kovian-gestao' },
  { id: 'fitness', name: 'KOVIAN Fitness', category: 'Saúde', description: 'Treinos, acompanhamento e experiência fitness.', status: 'Em desenvolvimento', href: 'https://github.com/kovacsruan-stack/kovian-fitness' },
  { id: 'finance', name: 'KOVIAN Finance', category: 'Finanças', description: 'Organização financeira e visão de indicadores.', status: 'Em desenvolvimento', href: 'https://github.com/kovacsruan-stack/kovian-finance' },
  { id: 'ai', name: 'KOVI AI', category: 'Inteligência', description: 'Assistente inteligente do ecossistema.', status: 'Em desenvolvimento', href: 'https://github.com/kovacsruan-stack/kovi-ai' },
  { id: 'crm', name: 'KOVIAN CRM', category: 'Relacionamento', description: 'Leads, etapas comerciais e relacionamento.', status: 'Em desenvolvimento', href: 'https://github.com/kovacsruan-stack/kovian/tree/codex/kovian-gestao-dashboard-finance-2026-09-27/products/kovian-crm' },
  { id: 'agenda', name: 'KOVIAN Agenda', category: 'Produtividade', description: 'Compromissos, atendimentos e tarefas.', status: 'Em desenvolvimento', href: 'https://github.com/kovacsruan-stack/kovian/tree/codex/kovian-gestao-dashboard-finance-2026-09-27/products/kovian-agenda' },
  { id: 'marketing', name: 'KOVIAN Marketing', category: 'Crescimento', description: 'Campanhas, conteúdo e planejamento.', status: 'Em desenvolvimento', href: 'https://github.com/kovacsruan-stack/kovian/tree/codex/kovian-gestao-dashboard-finance-2026-09-27/products/kovian-marketing' },
  { id: 'academy', name: 'KOVIAN Academy', category: 'Aprendizado', description: 'Trilhas, cursos e evolução de conhecimento.', status: 'Em desenvolvimento', href: 'https://github.com/kovacsruan-stack/kovian/tree/codex/kovian-gestao-dashboard-finance-2026-09-27/products/kovian-academy' },
  { id: 'store', name: 'KOVIAN Store', category: 'Comércio', description: 'Catálogo e operações de loja.', status: 'Em desenvolvimento', href: 'https://github.com/kovacsruan-stack/kovian/tree/codex/kovian-gestao-dashboard-finance-2026-09-27/products/kovian-store' },
  { id: 'people', name: 'KOVIAN People', category: 'Pessoas', description: 'Rotinas de equipe e gestão de pessoas.', status: 'Em desenvolvimento', href: 'https://github.com/kovacsruan-stack/kovian/tree/codex/kovian-gestao-dashboard-finance-2026-09-27/products/kovian-people' },
  { id: 'business', name: 'KOVIAN Business', category: 'Estratégia', description: 'Visão operacional e planejamento de negócios.', status: 'Em desenvolvimento', href: 'https://github.com/kovacsruan-stack/kovian/tree/codex/kovian-gestao-dashboard-finance-2026-09-27/products/kovian-business' },
  { id: 'analytics', name: 'KOVIAN Analytics', category: 'Dados', description: 'Indicadores e leitura de desempenho.', status: 'Em desenvolvimento', href: 'https://github.com/kovacsruan-stack/kovian/tree/codex/kovian-gestao-dashboard-finance-2026-09-27/products/kovian-analytics' },
  { id: 'marketplace', name: 'KOVIAN Marketplace', category: 'Ecossistema', description: 'Descoberta de serviços e soluções.', status: 'Em desenvolvimento', href: 'https://github.com/kovacsruan-stack/kovian/tree/codex/kovian-gestao-dashboard-finance-2026-09-27/products/kovian-marketplace' },
  { id: 'codex', name: 'KOVI Codex', category: 'Desenvolvimento', description: 'Espaço de trabalho para conhecimento técnico.', status: 'Em desenvolvimento', href: 'https://github.com/kovacsruan-stack/kovian/tree/codex/kovian-gestao-dashboard-finance-2026-09-27/products/kovi-codex' },
  { id: 'social', name: 'KOVIAN Social Media', category: 'Comunicação', description: 'Organização de conteúdo para redes sociais.', status: 'Em desenvolvimento', href: 'https://github.com/kovacsruan-stack/kovian/tree/codex/kovian-gestao-dashboard-finance-2026-09-27/products/kovian-social-media' },
  { id: 'os', name: 'KOVIAN OS', category: 'Sistema', description: 'A camada de entrada e organização do ecossistema.', status: 'MVP local', href: './' },
];

const initialTasks: Task[] = [
  { id: 'task-1', title: 'Explorar o ecossistema KOVIAN', done: false },
  { id: 'task-2', title: 'Definir o próximo produto para evoluir', done: false },
];

export default function App() {
  const [query, setQuery] = useState('');
  const [category, setCategory] = useState('Todos');
  const [tasks, setTasks] = useState<Task[]>(() => {
    try { const raw = localStorage.getItem('kovian-os-tasks'); const parsed: unknown = raw ? JSON.parse(raw) : null; return Array.isArray(parsed) ? parsed.filter(isTask) : initialTasks; }
    catch { return initialTasks; }
  });
  const [taskTitle, setTaskTitle] = useState('');
  useEffect(() => { try { localStorage.setItem('kovian-os-tasks', JSON.stringify(tasks)); } catch { /* Storage may be disabled. */ } }, [tasks]);
  const categories = useMemo(() => ['Todos', ...Array.from(new Set(apps.map(app => app.category)))], []);
  const filtered = apps.filter(app => (category === 'Todos' || app.category === category) && normalizeSearch(app.name + ' ' + app.description + ' ' + app.category).includes(normalizeSearch(query)));
  const completed = tasks.filter(task => task.done).length;
  function exportTasks() {
    if (!tasks.length) return;
    const csv = ['Título,Concluída', ...tasks.map(task => `\"${task.title.replace(/\"/g, '\"\"')}\",${task.done ? 'Sim' : 'Não'}`)].join('\\r\\n');
    const url = URL.createObjectURL(new Blob(['\\uFEFF', csv], { type: 'text/csv;charset=utf-8;' }));
    const link = document.createElement('a'); link.href = url; link.download = 'kovian-os-tarefas.csv'; document.body.appendChild(link); link.click(); link.remove();
    window.setTimeout(() => URL.revokeObjectURL(url), 1000);
  }
  function addTask(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const title = taskTitle.trim().slice(0, 120);
    if (!title) return;
    setTasks(current => [{ id: crypto.randomUUID?.() ?? String(Date.now()), title, done: false }, ...current]);
    setTaskTitle('');
  }
  return <main className="os-shell">
    <aside className="sidebar">
      <a className="brand" href="./" aria-label="KOVIAN OS início"><span className="brand-mark">K</span><span><strong>KOVIAN</strong><small>OPERATING SPACE</small></span></a>
      <p className="side-label">ESPAÇO DE TRABALHO</p>
      <a className="nav active" href="#home">◈ <span>Visão geral</span></a>
      <a className="nav" href="#apps">▦ <span>Aplicativos</span><b>{apps.length}</b></a>
      <a className="nav" href="#tasks">✓ <span>Minhas tarefas</span></a>
      <div className="sidebar-bottom"><span className="status-dot" /> Ambiente local <small>Seus dados ficam neste navegador</small></div>
    </aside>
    <section className="main-area" id="home">
      <header className="topbar"><div><span className="crumb">KOVIAN ECOSYSTEM</span><h1>Seu espaço. Tudo conectado.</h1></div><div className="avatar" aria-label="Perfil local">RK</div></header>
      <section className="welcome"><div><span className="eyebrow">KOVIAN OS · VISÃO GERAL</span><h2>Bom trabalho, Ruan.</h2><p>Acesse seus produtos e mantenha o foco no que precisa avançar.</p></div><div className="welcome-symbol">K<span>OS</span></div></section>
      <section className="metrics" aria-label="Resumo do ecossistema"><article><span>Produtos no ecossistema</span><strong>{apps.length}</strong><small>Visão consolidada do portfólio</small></article><article><span>Marcados como disponíveis</span><strong>{apps.filter(a => a.status === 'Disponível').length}</strong><small>Disponibilidade não significa integração</small></article><article><span>Tarefas concluídas</span><strong>{completed}<em> / {tasks.length}</em></strong><small>Checklist pessoal neste navegador</small></article></section>
      <section className="apps-section" id="apps"><div className="section-heading"><div><span className="eyebrow">SEU ECOSSISTEMA</span><h2>Aplicativos</h2><p>Encontre o produto que você quer acessar.</p></div><label className="search"><span>⌕</span><input value={query} onChange={e => setQuery(e.target.value)} placeholder="Buscar aplicativo..." aria-label="Buscar aplicativo" /></label></div>
        <div className="filters" aria-label="Filtrar por categoria">{categories.map(item => <button key={item} className={category === item ? 'filter selected' : 'filter'} onClick={() => setCategory(item)}>{item}</button>)}</div>
        <div className="app-grid">{filtered.map(app => <article className="app-card" key={app.id}><div className="app-card-top"><span className={'app-icon icon-' + app.id}>{app.name.replace('KOVIAN ', '').replace('KOVI ', '').slice(0, 2).toUpperCase()}</span><span className={app.status === 'Disponível' ? 'tag ready' : 'tag building'}>{app.status}</span></div><p className="app-category">{app.category}</p><h3>{app.name}</h3><p className="app-description">{app.description}</p><a className="open-app" href={app.href} target={app.href.startsWith('http') ? '_blank' : undefined} rel={app.href.startsWith('http') ? 'noreferrer' : undefined}>{app.id === 'os' ? 'Você está aqui' : 'Ver código'} <span>↗</span></a></article>)}</div>
        {filtered.length === 0 && <p className="empty">Nenhum aplicativo corresponde à sua busca.</p>}
      </section>
      <section className="tasks-panel" id="tasks"><div className="section-heading"><div><span className="eyebrow">FOCO DO DIA</span><h2>Minhas tarefas</h2><p>Checklist pessoal salvo localmente.</p></div><div><span className="task-count">{completed}/{tasks.length} concluídas</span> <button type="button" className="filter" onClick={exportTasks}>Exportar CSV</button></div></div><form className="task-form" onSubmit={addTask}><input value={taskTitle} onChange={e => setTaskTitle(e.target.value)} placeholder="Adicionar uma tarefa..." aria-label="Nova tarefa" maxLength={120}/><button type="submit">Adicionar</button></form><ul className="task-list">{tasks.map(task => <li key={task.id}><label><input type="checkbox" checked={task.done} onChange={e => setTasks(current => current.map(item => item.id === task.id ? {...item, done: e.target.checked} : item))}/><span className={task.done ? 'done' : ''}>{task.title}</span></label><button className="delete-task" type="button" aria-label={'Excluir tarefa ' + task.title} onClick={() => setTasks(current => current.filter(item => item.id !== task.id))}>×</button></li>)}</ul></section>
      <footer className="footer">KOVIAN OS <span>•</span> MVP local · Não há autenticação, sincronização ou integração entre produtos nesta versão.</footer>
    </section>
  </main>;
}
