import { useEffect, useMemo, useState, type ChangeEvent, type FormEvent } from "react"

function localDateKey(date = new Date()) {
  return [date.getFullYear(), String(date.getMonth() + 1).padStart(2, "0"), String(date.getDate()).padStart(2, "0")].join("-")
}

type WorkspaceRecord = { id: string; title: string; detail: string; createdAt: string }

/** Local-first utility: records stay in this browser and are not sent to a server. */
export default function WorkspaceRecords({ productId, title }: { productId: string; title: string }) {
  const storageKey = `kovian:${productId}:workspace-records:v1`
  const [records, setRecords] = useState<WorkspaceRecord[]>([])
  const [name, setName] = useState("")
  const [detail, setDetail] = useState("")
  const [editingId, setEditingId] = useState<string | null>(null)
  const [query, setQuery] = useState("")
  const [ready, setReady] = useState(false)
  const [storageWritable, setStorageWritable] = useState(false)
  const [recoveryText, setRecoveryText] = useState("")
  const [message, setMessage] = useState("")
  useEffect(() => {
    let savedRaw = ""
    try {
      const saved = window.localStorage.getItem(storageKey)
      if (saved) {
        savedRaw = saved
        const parsed: unknown = JSON.parse(saved)
        if (!Array.isArray(parsed)) throw new Error("Formato de armazenamento inválido.")
        const valid = parsed.filter((item): item is WorkspaceRecord =>
          Boolean(item && typeof item.id === "string" && item.id.length > 0 &&
            typeof item.title === "string" && item.title.trim().length > 0 && item.title.length <= 120 &&
            typeof item.detail === "string" && item.detail.length <= 500 &&
            typeof item.createdAt === "string" && Number.isFinite(Date.parse(item.createdAt))))
        if (valid.length !== parsed.length) throw new Error("Existem registros locais inválidos.")
        setRecords(valid)
      }
      setStorageWritable(true)
    } catch {
      if (savedRaw) setRecoveryText(savedRaw)
      setMessage("Não foi possível validar os dados locais. O armazenamento original foi preservado e não será sobrescrito. Importe um backup válido para recuperar a gravação.")
    } finally {
      setReady(true)
    }
  }, [storageKey])
  useEffect(() => {
    if (!ready || !storageWritable) return
    try {
      window.localStorage.setItem(storageKey, JSON.stringify(records))
    } catch {
      setMessage("Os dados estão na tela, mas o navegador não confirmou a gravação local. Exporte um backup e verifique o espaço disponível.")
    }
  }, [records, ready, storageKey, storageWritable])
  const filtered = useMemo(() => {
    const normalized = query.trim().toLocaleLowerCase()
    return records.filter(record => !normalized || `${record.title} ${record.detail}`.toLocaleLowerCase().includes(normalized))
  }, [records, query])
  function addRecord(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const recordTitle = name.trim()
    if (!storageWritable) {
      setMessage("O armazenamento não está disponível. Recupere os dados ou habilite o armazenamento antes de adicionar registros.")
      return
    }
    if (!editingId && records.length >= 10_000) {
      setMessage("Limite de 10.000 registros atingido. Exporte um backup antes de remover ou arquivar dados.")
      return
    }
    if (!recordTitle) return
    if (editingId) {
      setRecords(current => current.map(record => record.id === editingId ? { ...record, title: recordTitle, detail: detail.trim() } : record))
      setMessage("Registro atualizado.")
    } else {
      setRecords(current => [{ id: globalThis.crypto?.randomUUID?.() ?? `${Date.now()}-${Math.random().toString(36).slice(2)}`, title: recordTitle, detail: detail.trim(), createdAt: new Date().toISOString() }, ...current])
      setMessage("Registro adicionado.")
    }
    setName(""); setDetail(""); setEditingId(null)
  }
  function exportCsv() {
    if (!records.length) return
    const cell = (value: unknown) => {
      const raw = String(value ?? "")
      const trimmed = raw.trimStart()
      const numericNegative = /^-\d+(?:[.,]\d+)?\s*$/.test(trimmed)
      const formulaLike = /^[=+@\t\r]/.test(trimmed) || (trimmed.startsWith('-') && !numericNegative)
      const safe = formulaLike ? "'" + raw : raw
      return '"' + safe.replace(/"/g, '""') + '"'
    }
    const rows = [
      ["Nome", "Detalhes", "Criado em"].map(cell).join(";"),
      ...records.map(record => [record.title, record.detail, record.createdAt].map(cell).join(";")),
    ]
    const now = new Date()
    const date = localDateKey(now)
    const blob = new Blob(["\uFEFF" + rows.join("\r\n")], { type: "text/csv;charset=utf-8;" })
    const url = URL.createObjectURL(blob)
    const link = document.createElement("a")
    link.href = url
    link.download = productId + "-registros-" + date + ".csv"
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.setTimeout(() => URL.revokeObjectURL(url), 1_000)
  }

  async function importRecords(event: ChangeEvent<HTMLInputElement>) {
    const input = event.currentTarget
    const file = input.files?.[0]
    if (!file) return
    try {
      if (file.size > 1_000_000) throw new Error("O arquivo excede o limite de 1 MB.")
      const parsed: unknown = JSON.parse(await file.text())
      if (!parsed || typeof parsed !== "object" || !("schemaVersion" in parsed) || parsed.schemaVersion !== 1 || !("productId" in parsed) || parsed.productId !== productId || !("records" in parsed) || !Array.isArray(parsed.records)) {
        throw new Error("Arquivo inválido ou de outro produto KOVIAN.")
      }
      const isValidRecord = (item: unknown): item is WorkspaceRecord =>
        Boolean(item && typeof item === "object" &&
          "id" in item && typeof item.id === "string" && item.id.length > 0 &&
          "title" in item && typeof item.title === "string" && item.title.trim().length > 0 && item.title.length <= 120 &&
          "detail" in item && typeof item.detail === "string" && item.detail.length <= 500 &&
          "createdAt" in item && typeof item.createdAt === "string" && Number.isFinite(Date.parse(item.createdAt)))
      const incoming = parsed.records.filter(isValidRecord)
      if (incoming.length !== parsed.records.length) throw new Error("O arquivo contém registros inválidos. Nada foi importado.")
      if (!incoming.length) throw new Error("O arquivo não contém registros válidos.")
      if (incoming.length > 10_000) throw new Error("O arquivo excede o limite de 10.000 registros.")
      const incomingIds = incoming.map(record => record.id)
      if (new Set(incomingIds).size !== incomingIds.length) throw new Error("O backup contém IDs duplicados. Nada foi importado.")
      const mergedIds = new Set([...records.map(record => record.id), ...incomingIds])
      if (mergedIds.size > 10_000) throw new Error("A combinação excede 10.000 registros. Exporte os dados atuais e importe um conjunto menor.")
      setRecords(current => {
        const byId = new Map<string, WorkspaceRecord>(current.map(record => [record.id, record] as const))
        incoming.forEach(record => {
          if (!byId.has(record.id)) byId.set(record.id, record)
        })
        return Array.from(byId.values()).sort((a, b) => b.createdAt.localeCompare(a.createdAt))
      })
      setStorageWritable(true)
      setRecoveryText("")
      setMessage(`Backup validado: ${incoming.length} registro(s) analisado(s). IDs já existentes foram preservados, sem sobrescrita.`)
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Não foi possível importar o arquivo.")
    } finally {
      input.value = ""
    }
  }
  function exportRecoveryCopy() {
    if (!recoveryText) return
    const url = URL.createObjectURL(new Blob([recoveryText], { type: "text/plain;charset=utf-8" }))
    const anchor = document.createElement("a")
    anchor.href = url
    anchor.download = `kovian-${productId}-recovery-${localDateKey()}.txt`
    document.body.appendChild(anchor)
    anchor.click()
    anchor.remove()
    window.setTimeout(() => URL.revokeObjectURL(url), 1_000)
  }
  function exportRecords() {
    const payload = JSON.stringify({ schemaVersion: 1, productId, exportedAt: new Date().toISOString(), records }, null, 2)
    const url = URL.createObjectURL(new Blob([payload], { type: "application/json;charset=utf-8" }))
    const anchor = document.createElement("a")
    anchor.href = url
    anchor.download = `kovian-${productId}-records-${localDateKey()}.json`
    document.body.appendChild(anchor)
    anchor.click()
    anchor.remove()
    window.setTimeout(() => URL.revokeObjectURL(url), 1_000)
  }
  return <section aria-labelledby={`${productId}-records-title`} style={{ marginTop: 28, padding: 20, border: "1px solid var(--border, #dfe5e2)", borderRadius: 16, background: "var(--surface, #fff)" }}>
    <div style={{ display: "flex", justifyContent: "space-between", gap: 12, alignItems: "baseline", flexWrap: "wrap" }}><div><h2 id={`${productId}-records-title`} style={{ margin: 0 }}>{title}</h2><p style={{ margin: "6px 0 0", opacity: .72 }}>Registros locais deste navegador. Ainda não sincronizados entre dispositivos.</p></div><div style={{ display: "flex", gap: 10, alignItems: "center" }}><button type="button" onClick={exportCsv} disabled={!records.length}>Exportar CSV</button><div style={{ display: "flex", alignItems: "center", gap: 10, flexWrap: "wrap" }}><span aria-live="polite">{records.length} {records.length === 1 ? "registro" : "registros"}</span><button type="button" onClick={exportRecords} disabled={!records.length}>Exportar JSON</button>{recoveryText && <button type="button" onClick={exportRecoveryCopy}>Salvar cópia de recuperação</button>}<label>Importar JSON<input type="file" accept="application/json,.json" onChange={event => void importRecords(event)} /></label></div></div></div>
    <form onSubmit={addRecord} style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(180px, 1fr))", gap: 10, marginTop: 16 }}><label style={{ display: "grid", gap: 5 }}>Nome<input value={name} onChange={event => setName(event.target.value)} maxLength={120} required placeholder="Ex.: próximo acompanhamento" /></label><label style={{ display: "grid", gap: 5 }}>Detalhes<input value={detail} onChange={event => setDetail(event.target.value)} maxLength={500} placeholder="Informações opcionais" /></label><button type="submit" disabled={!name.trim() || !storageWritable || (!editingId && records.length >= 10_000)} style={{ alignSelf: "end", minHeight: 40 }}>{editingId ? "Salvar alterações" : "Adicionar registro"}</button>{editingId && <button type="button" onClick={() => { setEditingId(null); setName(""); setDetail(""); setMessage("Edição cancelada.") }}>Cancelar edição</button>}</form>
    {message && <p role="status" aria-live="polite" style={{ marginTop: 10 }}>{message}</p>}
    <label style={{ display: "block", marginTop: 12 }}>Buscar registros<input value={query} onChange={event => setQuery(event.target.value)} placeholder="Filtrar por nome ou detalhes" /></label>
    {filtered.length ? <ul style={{ display: "grid", gap: 8, padding: 0, listStyle: "none", marginTop: 14 }}>{filtered.map(record => <li key={record.id} style={{ display: "flex", justifyContent: "space-between", gap: 12, alignItems: "center", padding: 12, border: "1px solid var(--border, #e5e7eb)", borderRadius: 10 }}><div><strong>{record.title}</strong>{record.detail && <p style={{ margin: "4px 0 0", opacity: .75 }}>{record.detail}</p>}<small>{new Date(record.createdAt).toLocaleString()}</small></div><div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}><button type="button" disabled={!storageWritable} onClick={() => { setEditingId(record.id); setName(record.title); setDetail(record.detail); setMessage("Editando registro."); }}>Editar</button><button type="button" onClick={() => {
          if (!storageWritable) {
            setMessage("Exclusão bloqueada: o armazenamento não está disponível.")
            return
          }
          if (!window.confirm(`Excluir permanentemente “${record.title}” deste navegador? Esta ação não pode ser desfeita.`)) return
          setRecords(current => current.filter(item => item.id !== record.id))
        }} aria-label={`Excluir ${record.title}`}>Excluir</button></div></li>)}</ul> : <p style={{ marginTop: 14, opacity: .7 }}>{records.length ? "Nenhum registro corresponde à busca." : "Ainda não há registros. Adicione o primeiro acima."}</p>}
  </section>
}
