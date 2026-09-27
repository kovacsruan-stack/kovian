import { useEffect, useMemo, useState } from 'react';
import './styles.css';
type Item = { id: number; name: string; detail: string; status: string };
const isStoredItem = (value: unknown): value is Item => {
  if (!value || typeof value !== 'object') return false;
  const row = value as Partial<Item>;
  return typeof row.id === 'number' && Number.isFinite(row.id) && typeof row.name === 'string' && typeof row.detail === 'string' && typeof row.status === 'string';
};
const normalizeSearch = (value: string) => value.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLocaleLowerCase('pt-BR').trim();

const initial: Item[] = [
  { id: 1, name: 'Exemplo de '+"compromissos", detail: 'Registro demonstrativo', status: 'Em andamento' },
  { id: 2, name: 'Planejamento inicial', detail: 'Organize sua operação', status: 'Planejado' },
];

const exportCsv = <T extends object,>(filename: string, rows: T[]) => {
  if (!rows.length) return;
  const columns = Object.keys(rows[0] as unknown as Record<string, unknown>);
  const quote = (value: unknown) => '"' + String(value ?? '').replace(/"/g, '""') + '"';
  const csv = [columns.map(quote).join(','), ...rows.map(row => columns.map(key => quote((row as unknown as Record<string, unknown>)[key])).join(','))].join('\r\n');
  const blob = new Blob(['\uFEFF', csv], { type: 'text/csv;charset=utf-8;' });
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url; anchor.download = filename; document.body.appendChild(anchor); anchor.click(); anchor.remove();
  window.setTimeout(() => URL.revokeObjectURL(url), 1000);
};

export default function App() {
 const [items,setItems] = useState<Item[]>(()=>{try{const saved=localStorage.getItem('kovian-agenda-items');const parsed: unknown = saved ? JSON.parse(saved) : null; return Array.isArray(parsed) ? parsed.filter(isStoredItem) : initial;}catch{return initial}}); useEffect(()=>{try{localStorage.setItem('kovian-agenda-items',JSON.stringify(items))}catch{}},[items]);
 const [query,setQuery] = useState('');
 const [name,setName] = useState('');
 const [detail,setDetail] = useState('');
 const filtered = useMemo(()=>items.filter(x=>normalizeSearch(x.name+' '+x.detail+' '+x.status).includes(normalizeSearch(query))),[items,query]);
 function add(){ if(!name.trim()) return; setItems(prev=>[{id:Date.now(),name:name.trim(),detail:detail.trim()||'Sem detalhes',status:'Planejado'},...prev]);setName('');setDetail(''); }
 return <main className="shell"><header><div className="brand"><span className="mark">K</span><div><strong>KOVIAN Agenda</strong><small>KOVIAN ECOSYSTEM</small></div></div><span className="pill">MVP local</span></header><section className="hero"><p className="eyebrow">WORKSPACE</p><h1>KOVIAN Agenda</h1><p>Agenda de compromissos, atendimentos e tarefas.</p></section><section className="stats"><article><small>Total de registros</small><strong>{items.length}</strong></article><article><small>Em andamento</small><strong>{items.filter(x=>x.status==='Em andamento').length}</strong></article><article><small>Planejados</small><strong>{items.filter(x=>x.status==='Planejado').length}</strong></article></section><section className="panel"><div className="panel-head"><div><h2>Compromissos</h2><p>Crie e acompanhe seus registros.</p></div><button type="button" onClick={()=>exportCsv('kovian-agenda.csv', items)}>Exportar CSV</button><input aria-label="Pesquisar" placeholder="Pesquisar..." value={query} onChange={e=>setQuery(e.target.value)}/></div><form onSubmit={e=>{e.preventDefault();add()}}><input aria-label="Nome" placeholder="Nome do registro" value={name} onChange={e=>setName(e.target.value)}/><input aria-label="Detalhes" placeholder="Detalhes (opcional)" value={detail} onChange={e=>setDetail(e.target.value)}/><button type="submit">+ Novo compromisso</button></form><div className="table-wrap"><table><thead><tr><th>Nome</th><th>Horário</th><th>Responsável</th><th>Ação</th></tr></thead><tbody>{filtered.map(item=><tr key={item.id}><td><strong>{item.name}</strong><small>{item.detail}</small></td><td>—</td><td><select value={item.status} onChange={e=>setItems(prev=>prev.map(x=>x.id===item.id?{...x,status:e.target.value}:x))}><option>Planejado</option><option>Em andamento</option><option>Concluído</option></select></td><td><button className="remove" onClick={()=>setItems(prev=>prev.filter(x=>x.id!==item.id))} type="button">Excluir</button></td></tr>)}</tbody></table>{filtered.length===0&&<p className="empty">Nenhum registro encontrado.</p>}</div><footer>Protótipo local • Os dados ficam salvos neste navegador; ainda não há sincronização com servidor.</footer></section></main>
}
