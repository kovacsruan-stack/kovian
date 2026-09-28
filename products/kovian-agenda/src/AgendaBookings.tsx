import { useEffect, useMemo, useState, type FormEvent, type CSSProperties } from "react"

type Appointment = { id: string; client: string; service: string; startsAt: string; status: "Agendado" | "Confirmado" | "Concluído" | "Cancelado"; notes: string }
const KEY = "kovian:kovian-agenda:appointments:v1"
const statuses: Appointment["status"][] = ["Agendado", "Confirmado", "Concluído", "Cancelado"]
const field: CSSProperties = { display: "grid", gap: 5 }
const input: CSSProperties = { width: "100%", minHeight: 40, padding: "8px 10px", border: "1px solid #cbd5d1", borderRadius: 8, font: "inherit", boxSizing: "border-box" }

export default function AgendaBookings() {
  const [items, setItems] = useState<Appointment[]>([])
  const [ready, setReady] = useState(false)
  const [client, setClient] = useState("")
  const [editingId, setEditingId] = useState<string | null>(null)
  const [service, setService] = useState("")
  const [startsAt, setStartsAt] = useState("")
  const [notes, setNotes] = useState("")
  const [statusFilter, setStatusFilter] = useState("Todos")
  const [search, setSearch] = useState("")
  const [notice, setNotice] = useState("")
  useEffect(() => {
    try {
      const raw = localStorage.getItem(KEY)
      if (raw) {
        const parsed: unknown = JSON.parse(raw)
        if (!Array.isArray(parsed) || parsed.some(x => !x || typeof x.id !== "string" || typeof x.client !== "string" || typeof x.service !== "string" || typeof x.startsAt !== "string" || !statuses.includes(x.status) || typeof x.notes !== "string")) throw new Error("Dados locais inválidos")
        setItems(parsed)
      }
    } catch { setNotice("Não foi possível ler os agendamentos salvos. Os dados locais foram preservados; exporte ou recupere o armazenamento antes de continuar.") }
    finally { setReady(true) }
  }, [])
  useEffect(() => { if (ready && !notice.startsWith("Não foi possível")) { try { localStorage.setItem(KEY, JSON.stringify(items)) } catch { setNotice("Falha ao salvar no navegador. Exporte os dados para evitar perda.") } } }, [items, ready, notice])
  const visible = useMemo(() => items.filter(x => (statusFilter === "Todos" || x.status === statusFilter) && (x.client + " " + x.service + " " + x.notes).toLocaleLowerCase().includes(search.toLocaleLowerCase().trim())).sort((a,b) => a.startsAt.localeCompare(b.startsAt)), [items,statusFilter,search])
  function add(e: FormEvent) { e.preventDefault(); if (!client.trim() || !service.trim() || !startsAt) return; if (!editingId && items.length >= 5000) { setNotice("Limite de 5.000 agendamentos atingido."); return } if (items.some(x => x.id !== editingId && x.startsAt === startsAt && x.status !== "Cancelado")) { setNotice("Já existe um agendamento ativo nesse horário. Confira a agenda antes de salvar."); return } if (editingId) { setItems(old => old.map(x => x.id === editingId ? { ...x, client: client.trim(), service: service.trim(), startsAt, notes: notes.trim() } : x)); setNotice("Agendamento atualizado.") } else { setItems(old => [...old, { id: crypto.randomUUID(), client: client.trim(), service: service.trim(), startsAt, status: "Agendado", notes: notes.trim() }]); setNotice("Agendamento criado.") } setEditingId(null); setClient(""); setService(""); setStartsAt(""); setNotes("") }
  function update(id: string, status: Appointment["status"]) { setItems(old => old.map(x => x.id === id ? {...x,status} : x)); setNotice("Status atualizado.") }
  function remove(id: string) { if (confirm("Excluir este agendamento permanentemente?")) setItems(old => old.filter(x => x.id !== id)) }
  function exportData() { const blob = new Blob([JSON.stringify({schemaVersion:1,productId:"kovian-agenda",exportedAt:new Date().toISOString(),appointments:items},null,2)],{type:"application/json"}); const url=URL.createObjectURL(blob); const a=document.createElement("a"); a.href=url; a.download="kovian-agenda-backup.json"; a.click(); setTimeout(() => URL.revokeObjectURL(url), 1000) }
  const active = items.filter(x => x.status !== "Cancelado")
  const today = new Date().toLocaleDateString()
  const todayCount = active.filter(x => new Date(x.startsAt).toLocaleDateString() === today).length
  return <section aria-label="Gestão de agendamentos" style={{marginTop:28,padding:20,border:"1px solid #dfe5e2",borderRadius:16,background:"#fff",color:"#17221e"}}>
    <div style={{display:"flex",justifyContent:"space-between",gap:12,flexWrap:"wrap",alignItems:"center"}}><div><h2 style={{margin:0}}>Agenda de atendimentos</h2><p style={{margin:"6px 0",color:"#64736c"}}>Cadastre horários, acompanhe confirmações e gerencie a agenda neste navegador.</p></div><button type="button" onClick={exportData} disabled={!items.length}>Exportar backup</button></div>
    <div style={{display:"grid",gridTemplateColumns:"repeat(auto-fit,minmax(130px,1fr))",gap:10,margin:"16px 0"}}>{[{label:"Agendamentos",value:items.length},{label:"Ativos",value:active.length},{label:"Hoje",value:todayCount},{label:"Concluídos",value:items.filter(x=>x.status==="Concluído").length}].map(x=><div key={x.label} style={{padding:14,border:"1px solid #e2e8e4",borderRadius:10}}><small style={{color:"#64736c"}}>{x.label}</small><div style={{fontSize:24,fontWeight:700}}>{x.value}</div></div>)}</div>
    <form onSubmit={add} style={{display:"grid",gridTemplateColumns:"repeat(auto-fit,minmax(170px,1fr))",gap:10}}><label style={field}>Cliente<input style={input} value={client} onChange={e=>setClient(e.target.value)} maxLength={120} required placeholder="Nome do cliente"/></label><label style={field}>Atendimento<input style={input} value={service} onChange={e=>setService(e.target.value)} maxLength={120} required placeholder="Ex.: avaliação"/></label><label style={field}>Data e hora<input style={input} type="datetime-local" value={startsAt} onChange={e=>setStartsAt(e.target.value)} required/></label><label style={field}>Observações<input style={input} value={notes} onChange={e=>setNotes(e.target.value)} maxLength={500} placeholder="Opcional"/></label><button type="submit" style={{alignSelf:"end",minHeight:40}}>{editingId ? "Salvar alterações" : "Adicionar horário"}</button>{editingId && <button type="button" onClick={() => { setEditingId(null); setClient(""); setService(""); setStartsAt(""); setNotes(""); setNotice("Edição cancelada.") }}>Cancelar edição</button>}</form>
    {notice && <p role="status" aria-live="polite">{notice}</p>}
    <div style={{display:"flex",gap:10,flexWrap:"wrap",marginTop:16}}><input aria-label="Buscar agendamentos" style={{...input,flex:"1 1 220px"}} value={search} onChange={e=>setSearch(e.target.value)} placeholder="Buscar cliente, atendimento..."/><select aria-label="Filtrar por status" style={{...input,width:"auto"}} value={statusFilter} onChange={e=>setStatusFilter(e.target.value)}><option>Todos</option>{statuses.map(x=><option key={x}>{x}</option>)}</select></div>
    {visible.length ? <div style={{display:"grid",gap:8,marginTop:12}}>{visible.map(x=><article key={x.id} style={{display:"grid",gridTemplateColumns:"minmax(160px,1fr) minmax(130px,auto) minmax(130px,auto)",gap:10,alignItems:"center",padding:12,border:"1px solid #e2e8e4",borderRadius:10}}><div><strong>{x.client}</strong><div>{x.service}</div>{x.notes && <small>{x.notes}</small>}<div><small>{new Date(x.startsAt).toLocaleString()}</small></div></div><select aria-label={"Status de "+x.client} style={input} value={x.status} onChange={e=>update(x.id,e.target.value as Appointment["status"])}>{statuses.map(s=><option key={s}>{s}</option>)}</select><div style={{display:"flex",gap:8,flexWrap:"wrap"}}><button type="button" onClick={()=>{setEditingId(x.id);setClient(x.client);setService(x.service);setStartsAt(x.startsAt);setNotes(x.notes);setNotice("Editando agendamento.")}}>Editar</button><button type="button" onClick={()=>remove(x.id)}>Excluir</button></div></article>)}</div> : <p style={{color:"#64736c"}}>Nenhum agendamento encontrado. Cadastre o primeiro acima.</p>}
    <small style={{display:"block",marginTop:14,color:"#64736c"}}>Armazenamento local. Ainda não sincroniza entre dispositivos nem impede conflitos com calendários externos.</small>
  </section>
}
