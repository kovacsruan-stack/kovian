import { useEffect, useState } from 'react'
import { CheckCircle2, Clock3 } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '../components/ui/card'
import { Button } from '../components/ui/button'
import { getMyContracts, acceptContract, type ContractResponse } from '../services/contract.service'
import { getApiErrorMessage } from '../utils/errorHandler'
import toast from '../utils/toast'

const Contracts = () => {
  const { t } = useTranslation(['contracts', 'common'])
  const [contracts, setContracts] = useState<ContractResponse[]>([])
  const [loading, setLoading] = useState(true)
  const [accepting, setAccepting] = useState<string | null>(null)

  const load = async () => {
    setLoading(true)
    try { setContracts(await getMyContracts()) }
    catch (error) { toast.error(getApiErrorMessage(error, t('common:errors.serverError'))) }
    finally { setLoading(false) }
  }

  useEffect(() => { void load() }, [])

  const accept = async (id: string) => {
    setAccepting(id)
    try {
      const updated = await acceptContract(id)
      setContracts((current) => current.map((item) => item.id === id ? updated : item))
      toast.success(t('accepted'))
    } catch (error) { toast.error(getApiErrorMessage(error, t('common:errors.serverError'))) }
    finally { setAccepting(null) }
  }

  return <div className="space-y-6">
    <div className="rounded-2xl bg-gradient-to-r from-emerald-500 to-emerald-600 p-6 text-white md:p-8">
      <p className="text-xs font-semibold uppercase tracking-wider text-emerald-100">{t('badge')}</p>
      <h1 className="mt-1 text-2xl font-bold md:text-3xl">{t('title')}</h1>
      <p className="mt-1 text-emerald-100">{t('subtitle')}</p>
    </div>
    {loading ? <div className="grid gap-4">{Array.from({ length: 3 }).map((_, i) => <div key={i} className="h-40 animate-pulse rounded-2xl bg-muted" />)}</div> : contracts.length === 0 ? <Card><CardContent className="py-10 text-center text-sm text-muted-foreground">{t('empty')}</CardContent></Card> : <div className="grid gap-4">{contracts.map((contract) => <Card key={contract.id}><CardHeader><CardTitle className="flex items-center justify-between gap-3"><span>{contract.title}</span>{contract.acceptedAt ? <CheckCircle2 className="h-5 w-5 text-emerald-600" /> : <Clock3 className="h-5 w-5 text-amber-600" />}</CardTitle><CardDescription>{t('version', { version: contract.version })}</CardDescription></CardHeader><CardContent className="space-y-4"><div className="max-h-80 overflow-y-auto whitespace-pre-wrap rounded-xl bg-muted/50 p-4 text-sm leading-6">{contract.content}</div><div className="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between"><p className="text-xs text-muted-foreground">{contract.acceptedAt ? t('acceptedOn', { date: new Date(contract.acceptedAt).toLocaleString() }) : t('pendingAcceptance')}</p>{contract.active && !contract.acceptedAt && <Button disabled={accepting === contract.id} onClick={() => void accept(contract.id)}>{accepting === contract.id ? t('accepting') : t('accept')}</Button>}</div></CardContent></Card>)}</div>}
  </div>
}

export default Contracts
