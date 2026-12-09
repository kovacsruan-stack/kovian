import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { CheckCircle2, Landmark, Plus, WalletCards, BarChart3, ArrowDownToLine, ArrowUpFromLine, FileBarChart2 } from 'lucide-react'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '../components/ui/card'
import { Input } from '../components/ui/input'
import { Modal } from '../components/ui/modal'
import { searchClients, type ClientProfileResponse } from '../services/user.service'
import { createFinancialPayment, getFinancialPayments, getFinancialSettings, saveFinancialSettings, settleFinancialPayment, getBusinessFinanceSummary, getBusinessCashFlow, getAccountsPayable, payBusinessExpense, createBusinessExpense, type FinancialPayment, type PaymentMethod, type PaymentStatus } from '../services/finance.service'
import { getApiErrorMessage } from '../utils/errorHandler'
import toast from '../utils/toast'

const Finance = () => {
  const { t } = useTranslation(['admin', 'common'])
  const [payments, setPayments] = useState<FinancialPayment[]>([])
  const [tab, setTab] = useState<'recebimentos'|'visao'|'caixa'|'pagar'>('recebimentos')
  const [business, setBusiness] = useState<{ receivables: number; platformCosts: number; expenses: number; pendingExpenses: number; netCash: number; dre: Array<{ category: string; value: number }> } | null>(null)
  const [cashFlow, setCashFlow] = useState<Array<{day:string;inflow:number;outflow:number;net:number}>>([])
  const [payables, setPayables] = useState<Array<Record<string,unknown>>>([])
  const [status, setStatus] = useState<PaymentStatus | ''>('')
  const [loading, setLoading] = useState(true)
  const [paymentOpen, setPaymentOpen] = useState(false)
  const [expenseOpen, setExpenseOpen] = useState(false)
  const [settingsOpen, setSettingsOpen] = useState(false)
  const [saving, setSaving] = useState(false)
  const [settings, setSettings] = useState({ pixKey: '', pixHolderName: '', bankName: '', bankHolderName: '', iban: '', bicSwift: '', bankInstructions: '', defaultCurrency: 'BRL' })

  const load = async () => {
    setLoading(true)
    try {
      const result = await getFinancialPayments({ status: status || undefined, page: 0, size: 100 })
      setPayments(result.content)
    } catch (error) { toast.error(getApiErrorMessage(error, t('common:errors.serverError'))) }
    finally { setLoading(false) }
  }

  useEffect(() => { void load() }, [status])
  const loadBusiness = async () => { const now=new Date(); const from=new Date(now); from.setDate(now.getDate()-30); const iso=(d:Date)=>d.toISOString().slice(0,10); try { const [summary,flow,pending]=await Promise.all([getBusinessFinanceSummary(iso(from),iso(now)),getBusinessCashFlow(iso(from),iso(now)),getAccountsPayable()]); setBusiness(summary); setCashFlow(flow); setPayables(pending) } catch { setBusiness(null) } }
  useEffect(() => { if (tab !== 'recebimentos') void loadBusiness() }, [tab])

  useEffect(() => { void getFinancialSettings().then((value) => setSettings({ pixKey: value.pixKey ?? '', pixHolderName: value.pixHolderName ?? '', bankName: value.bankName ?? '', bankHolderName: value.bankHolderName ?? '', iban: value.iban ?? '', bicSwift: value.bicSwift ?? '', bankInstructions: value.bankInstructions ?? '', defaultCurrency: value.defaultCurrency ?? 'BRL' })).catch(() => undefined) }, [])

  const settle = async (id: string) => {
    try {
      const updated = await settleFinancialPayment(id)
      setPayments((current) => current.map((item) => item.id === id ? updated : item))
      toast.success(t('finance.settled'))
    } catch (error) { toast.error(getApiErrorMessage(error, t('common:errors.serverError'))) }
  }

  const saveSettingsForm = async (e: React.FormEvent) => {
    e.preventDefault(); setSaving(true)
    try { await saveFinancialSettings(settings); setSettingsOpen(false); toast.success(t('finance.settingsSaved')) }
    catch (error) { toast.error(getApiErrorMessage(error, t('common:errors.serverError'))) }
    finally { setSaving(false) }
  }

  return <div className="space-y-6">
    <div className="rounded-2xl bg-gradient-to-r from-emerald-500 to-emerald-600 p-5 text-white md:p-8">
      <p className="text-xs font-semibold uppercase tracking-wider text-emerald-100">{t('finance.badge')}</p>
      <div className="mt-1 flex flex-col gap-3 md:flex-row md:items-center md:justify-between">
        <div><h1 className="text-2xl font-bold md:text-3xl">{t('finance.title')}</h1><p className="mt-1 text-emerald-100">{t('finance.subtitle')}</p></div>
        <div className="grid grid-cols-1 gap-2 sm:flex"><button type="button" onClick={() => setSettingsOpen(true)} className="inline-flex items-center gap-2 rounded-xl bg-white/15 px-4 py-2 text-sm font-semibold"><Landmark className="h-4 w-4" />{t('finance.settings')}</button><button type="button" onClick={() => setExpenseOpen(true)} className="inline-flex items-center gap-2 rounded-xl bg-white/15 px-4 py-2 text-sm font-semibold"><Plus className="h-4 w-4" />Nova despesa</button><button type="button" onClick={() => setPaymentOpen(true)} className="inline-flex items-center gap-2 rounded-xl bg-white px-4 py-2 text-sm font-semibold text-emerald-700"><Plus className="h-4 w-4" / >Nova cobrança</button></div>
      </div>
    </div>
    <div className="mobile-scroll-x flex gap-2 rounded-2xl border border-border bg-card p-2 shadow-soft"><button type="button" onClick={()=>setTab('recebimentos')} className={`rounded-xl px-3 py-2 text-sm font-semibold ${tab==='recebimentos'?'bg-muted':''}`}>Recebimentos</button><button type="button" onClick={()=>setTab('visao')} className={`rounded-xl px-3 py-2 text-sm font-semibold ${tab==='visao'?'bg-muted':''}`}><BarChart3 className="mr-1 inline h-4 w-4"/>Visão geral</button><button type="button" onClick={()=>setTab('caixa')} className={`rounded-xl px-3 py-2 text-sm font-semibold ${tab==='caixa'?'bg-muted':''}`}><ArrowDownToLine className="mr-1 inline h-4 w-4"/>Fluxo de caixa</button><button type="button" onClick={()=>setTab('pagar')} className={`rounded-xl px-3 py-2 text-sm font-semibold ${tab==='pagar'?'bg-muted':''}`}><ArrowUpFromLine className="mr-1 inline h-4 w-4"/>Contas a pagar</button></div>
    {tab==='visao' && <section className="space-y-4"><div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">{[['Recebido',business?.receivables],['Despesas',business?.expenses],['Custo plataforma',business?.platformCosts],['A pagar',business?.pendingExpenses],['Caixa líquido',business?.netCash]].map(([label,value])=><Card key={String(label)}><CardContent className="p-4"><p className="text-xs text-muted-foreground">{label}</p><p className="mt-1 text-xl font-bold">{Number(value??0).toLocaleString('pt-BR',{style:'currency',currency:'BRL'})}</p></CardContent></Card>)}</div><Card><CardHeader><CardTitle className="flex items-center gap-2"><FileBarChart2 className="h-5 w-5"/>DRE resumida</CardTitle></CardHeader><CardContent className="space-y-2">{business?.dre.map(item=><div key={item.category} className="flex justify-between border-b py-2 text-sm"><span>{item.category.replaceAll('_',' ')}</span><strong>{Number(item.value).toLocaleString('pt-BR',{style:'currency',currency:'BRL'})}</strong></div>)}</CardContent></Card></section>}
    {tab==='caixa' && <Card><CardHeader><CardTitle>Fluxo de caixa • últimos 30 dias</CardTitle></CardHeader><CardContent className="overflow-x-auto"><table className="w-full min-w-[620px] text-sm"><thead><tr className="border-b"><th className="p-2 text-left">Data</th><th className="p-2 text-right">Entradas</th><th className="p-2 text-right">Saídas</th><th className="p-2 text-right">Líquido</th></tr></thead><tbody>{cashFlow.map(row=><tr key={row.day} className="border-b"><td className="p-2">{new Date(row.day).toLocaleDateString()}</td><td className="p-2 text-right">{row.inflow.toLocaleString('pt-BR',{style:'currency',currency:'BRL'})}</td><td className="p-2 text-right">{row.outflow.toLocaleString('pt-BR',{style:'currency',currency:'BRL'})}</td><td className="p-2 text-right font-semibold">{row.net.toLocaleString('pt-BR',{style:'currency',currency:'BRL'})}</td></tr>)}</tbody></table></CardContent></Card>}
    {tab==='pagar' && <Card><CardHeader><CardTitle>Contas a pagar</CardTitle><CardDescription>Despesas pendentes organizadas por vencimento.</CardDescription></CardHeader><CardContent className="space-y-2">{payables.length===0?<p className="text-sm text-muted-foreground">Nenhuma conta pendente.</p>:payables.map(item=><div key={String(item.id)} className="flex flex-col gap-3 rounded-xl border p-3 sm:flex-row sm:items-center sm:justify-between"><div><p className="text-sm font-semibold">{String(item.description??'Despesa')}</p><p className="text-xs text-muted-foreground">{String(item.category??'')}</p></div><div className="flex items-center gap-3"><strong>{Number(item.amount??0).toLocaleString('pt-BR',{style:'currency',currency:'BRL'})}</strong><button onClick={()=>void payBusinessExpense(String(item.id)).then(()=>loadBusiness())} className="rounded-lg bg-emerald-600 px-3 py-2 text-xs font-semibold text-white">Marcar pago</button></div></div>)}</CardContent></Card>}
    {tab==='recebimentos' && <div className="mb-2 flex flex-wrap gap-2"><button type="button" onClick={() => setStatus('')} className={`rounded-xl border px-3 py-2 text-sm ${!status ? 'bg-muted font-semibold' : ''}`}>{t('finance.filters.all')}</button>{(['PENDING','PAID'] as PaymentStatus[]).map((item) => <button key={item} type="button" onClick={() => setStatus(item)} className={`rounded-xl border px-3 py-2 text-sm ${status === item ? 'bg-muted font-semibold' : ''}`}>{t(`finance.status.${item}`)}</button>)}</div>}
    {tab==='recebimentos' && (loading ? <div className="grid gap-4 md:grid-cols-2">{Array.from({ length: 4 }).map((_, i) => <div key={i} className="h-36 animate-pulse rounded-2xl bg-muted" />)}</div> : <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">{payments.map((payment) => <Card key={payment.id}><CardHeader><CardTitle className="flex justify-between"><span>{payment.clientName}</span>{payment.status === 'PAID' ? <CheckCircle2 className="h-5 w-5 text-emerald-600" /> : <WalletCards className="h-5 w-5 text-amber-600" />}</CardTitle><CardDescription>{payment.description || t('finance.noDescription')}</CardDescription></CardHeader><CardContent className="space-y-3"><div className="flex items-center justify-between"><span className="text-2xl font-bold">{payment.amount.toLocaleString('pt-BR', { style: 'currency', currency: payment.currency === 'EUR' ? 'EUR' : payment.currency === 'USD' ? 'USD' : 'BRL' })}</span><span className="rounded-full bg-muted px-2.5 py-1 text-xs font-semibold">{t(`finance.status.${payment.status}`)}</span></div><div className="text-xs text-muted-foreground">{t(`finance.methods.${payment.method}`)} · {payment.dueDate ? new Date(payment.dueDate).toLocaleDateString() : t('finance.noDueDate')}</div>{payment.status === 'PENDING' && <button type="button" onClick={() => void settle(payment.id)} className="w-full rounded-xl bg-emerald-600 px-3 py-2 text-sm font-semibold text-white">{t('finance.markPaid')}</button>}</CardContent></Card>)}</div>)}
    {expenseOpen && <ExpenseModal open={true} onClose={() => setExpenseOpen(false)} onSaved={async () => { setExpenseOpen(false); await loadBusiness() }} />}
    {paymentOpen && <PaymentModal open={true} onClose={() => setPaymentOpen(false)} onSaved={async () => { setPaymentOpen(false); await load() }} t={t} />}
    {settingsOpen && <Modal isOpen={true} onClose={() => setSettingsOpen(false)} title={t('finance.settings')}><form onSubmit={saveSettingsForm} className="space-y-4"><Input placeholder={t('finance.pixKey')} value={settings.pixKey} onChange={(e) => setSettings({ ...settings, pixKey: e.target.value })} /><Input placeholder={t('finance.pixHolder')} value={settings.pixHolderName} onChange={(e) => setSettings({ ...settings, pixHolderName: e.target.value })} /><Input placeholder={t('finance.bankName')} value={settings.bankName} onChange={(e) => setSettings({ ...settings, bankName: e.target.value })} /><Input placeholder={t('finance.bankHolder')} value={settings.bankHolderName} onChange={(e) => setSettings({ ...settings, bankHolderName: e.target.value })} /><Input placeholder="IBAN" value={settings.iban} onChange={(e) => setSettings({ ...settings, iban: e.target.value })} /><Input placeholder="BIC / SWIFT" value={settings.bicSwift} onChange={(e) => setSettings({ ...settings, bicSwift: e.target.value })} /><Input placeholder={t('finance.bankInstructions')} value={settings.bankInstructions} onChange={(e) => setSettings({ ...settings, bankInstructions: e.target.value })} /><select value={settings.defaultCurrency} onChange={(e) => setSettings({ ...settings, defaultCurrency: e.target.value })} className="h-10 w-full rounded-md border border-input bg-background px-3 text-sm"><option value="BRL">BRL</option><option value="EUR">EUR</option><option value="USD">USD</option></select><button disabled={saving} className="w-full rounded-xl bg-emerald-600 px-4 py-2.5 text-sm font-semibold text-white">{saving ? t('management.saving') : t('management.save')}</button></form></Modal>}
  </div>
}

const PaymentModal = ({ open, onClose, onSaved, t }: { open: boolean; onClose: () => void; onSaved: () => Promise<void>; t: (key: string) => string }) => {
  const [clients, setClients] = useState<ClientProfileResponse[]>([]); const [search, setSearch] = useState(''); const [selected, setSelected] = useState<ClientProfileResponse | null>(null); const [saving, setSaving] = useState(false); const [method, setMethod] = useState<PaymentMethod>('PIX'); const [paid, setPaid] = useState(false)
  useEffect(() => { if (search.trim().length < 2) { setClients([]); return }; const id = window.setTimeout(() => void searchClients(search.trim(), 0, 8).then((page) => setClients(page.content)).catch(() => setClients([])), 250); return () => window.clearTimeout(id) }, [search])
  const submit = async (e: React.FormEvent<HTMLFormElement>) => { e.preventDefault(); if (!selected) return; const form = new FormData(e.currentTarget); setSaving(true); try { await createFinancialPayment({ clientId: selected.id, amount: Number(form.get('amount')), currency: ((form.get('currency') as string) || 'BRL') as FinancialPayment['currency'], method, dueDate: form.get('dueDate') ? `${form.get('dueDate')}T12:00:00` : null, paid, description: String(form.get('description') || '') || null }); await onSaved() } catch (error) { toast.error(getApiErrorMessage(error, t('common:errors.serverError'))) } finally { setSaving(false) } }
  return <Modal isOpen={open} onClose={onClose} title={t('finance.newDebt')}><form onSubmit={submit} className="space-y-4"><Input value={selected ? `${selected.firstname} ${selected.lastname}` : search} onChange={(e) => { setSearch(e.target.value); setSelected(null) }} placeholder={t('finance.searchStudent')} required />{clients.length > 0 && !selected && <div className="space-y-1 rounded-xl border p-2">{clients.map((client) => <button type="button" key={client.id} onClick={() => { setSelected(client); setSearch('') }} className="w-full rounded-lg px-3 py-2 text-left text-sm hover:bg-muted">{client.firstname} {client.lastname}</button>)}</div>}<Input name="amount" type="number" min="0.01" step="0.01" placeholder={t('finance.amount')} required /><select name="currency" defaultValue="BRL" className="h-10 w-full rounded-md border border-input bg-background px-3 text-sm"><option value="BRL">BRL</option><option value="USD">USD</option><option value="EUR">EUR</option></select><select value={method} onChange={(e) => setMethod(e.target.value as PaymentMethod)} className="h-10 w-full rounded-md border border-input bg-background px-3 text-sm">{(['PIX','BANK_TRANSFER','CASH','CARD','OTHER'] as PaymentMethod[]).map((item) => <option key={item} value={item}>{t(`finance.methods.${item}`)}</option>)}</select><Input name="dueDate" type="date" /><Input name="description" placeholder={t('finance.description')} /><label className="flex items-center gap-2 text-sm"><input type="checkbox" checked={paid} onChange={(e) => setPaid(e.target.checked)} />{t('finance.alreadyPaid')}</label><button disabled={saving || !selected} className="w-full rounded-xl bg-emerald-600 px-4 py-2.5 text-sm font-semibold text-white">{saving ? t('management.saving') : t('management.save')}</button></form></Modal>
}

export default Finance


const ExpenseModal = ({ open, onClose, onSaved }: { open: boolean; onClose: () => void; onSaved: () => Promise<void> }) => {
  const [saving, setSaving] = useState(false)
  const submit = async (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault()
    const form = new FormData(e.currentTarget)
    setSaving(true)
    try {
      await createBusinessExpense({
        description: String(form.get('description') || '').trim(),
        category: String(form.get('category') || '').trim(),
        amount: Number(form.get('amount')),
        dueDate: form.get('dueDate') ? String(form.get('dueDate')) : null,
      })
      toast.success('Despesa criada')
      await onSaved()
    } catch (error) {
      toast.error(getApiErrorMessage(error, 'Não foi possível criar a despesa'))
    } finally { setSaving(false) }
  }
  return <Modal isOpen={open} onClose={onClose} title="Nova despesa">
    <form onSubmit={submit} className="space-y-4">
      <Input name="description" placeholder="Descrição" maxLength={255} required />
      <Input name="category" placeholder="Categoria" maxLength={100} required />
      <Input name="amount" type="number" min="0.01" step="0.01" placeholder="Valor" required />
      <Input name="dueDate" type="date" />
      <div className="flex gap-2">
        <button type="button" onClick={onClose} className="flex-1 rounded-xl border px-4 py-2.5 text-sm font-semibold">Cancelar</button>
        <button disabled={saving} className="flex-1 rounded-xl bg-emerald-600 px-4 py-2.5 text-sm font-semibold text-white">{saving ? 'Salvando...' : 'Criar despesa'}</button>
      </div>
    </form>
  </Modal>
}
