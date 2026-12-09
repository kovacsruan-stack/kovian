import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  createPlatformPayment,
  getMyPlatformPayments,
  getMyPlatformSubscription,
} from '../services/platform-subscription.service'
import type {
  PlatformPaymentResponse,
  PlatformSubscriptionResponse,
} from '../types/platform-subscription.types'

const statusLabel: Record<string, string> = {
  PENDING: 'Pagamento pendente',
  ACTIVE: 'Ativa',
  EXPIRED: 'Expirada',
  CANCELLED: 'Cancelada',
}

const paymentStatusLabel: Record<string, string> = {
  PENDING: 'Pendente',
  PAID: 'Pago',
  FAILED: 'Falhou',
  REFUNDED: 'Reembolsado',
  CANCELLED: 'Cancelado',
}

export default function PlatformSubscription() {
  const [subscription, setSubscription] = useState<PlatformSubscriptionResponse | null>(null)
  const [payments, setPayments] = useState<PlatformPaymentResponse[]>([])
  const [loading, setLoading] = useState(true)
  const [creatingPayment, setCreatingPayment] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [success, setSuccess] = useState<string | null>(null)

  const load = async () => {
    setLoading(true)
    setError(null)
    try {
      const [subscriptionResult, paymentsResult] = await Promise.all([
        getMyPlatformSubscription(),
        getMyPlatformPayments(0, 20),
      ])
      setSubscription(subscriptionResult)
      setPayments(paymentsResult.content)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Não foi possível consultar sua assinatura.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  const pendingPayment = useMemo(
    () => payments.find((payment) => payment.status === 'PENDING'),
    [payments],
  )

  const requestPayment = async () => {
    if (!subscription || pendingPayment) return
    setCreatingPayment(true)
    setError(null)
    setSuccess(null)
    try {
      await createPlatformPayment({ subscriptionId: subscription.id })
      setSuccess('Cobrança criada. Aguarde a confirmação do pagamento.')
      await load()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Não foi possível gerar a cobrança.')
    } finally {
      setCreatingPayment(false)
    }
  }

  return (
    <main className="flex min-h-screen items-center justify-center bg-background px-6 py-12">
      <section className="w-full max-w-2xl rounded-2xl border bg-card p-8 shadow-sm">
        <p className="mb-2 text-sm font-medium text-primary">KOVIAN Fitness</p>
        <h1 className="text-2xl font-semibold">Assinatura da plataforma</h1>
        <p className="mt-3 text-muted-foreground">
          A assinatura da plataforma é separada dos planos de serviço oferecidos pelos treinadores.
        </p>

        {loading && <p className="mt-6 text-sm">Consultando assinatura...</p>}

        {!loading && subscription && (
          <>
            <div className="mt-6 space-y-3 rounded-xl border p-4">
              <div className="flex justify-between gap-4">
                <span>Status</span>
                <strong>{statusLabel[subscription.status] ?? subscription.status}</strong>
              </div>
              <div className="flex justify-between gap-4">
                <span>Mensalidade</span>
                <strong>{subscription.currency} {Number(subscription.monthlyPrice).toFixed(2)}</strong>
              </div>
              {subscription.currentPeriodEnd && (
                <div className="flex justify-between gap-4">
                  <span>Período até</span>
                  <strong>{new Date(subscription.currentPeriodEnd).toLocaleDateString('pt-BR')}</strong>
                </div>
              )}
            </div>

            {subscription.status !== 'CANCELLED' && (
              <div className="mt-5 rounded-xl border border-primary/20 bg-primary/5 p-4">
                <p className="font-medium">Pagamento da plataforma</p>
                <p className="mt-1 text-sm text-muted-foreground">
                  Gere uma cobrança mensal. A assinatura só é ativada ou renovada após a confirmação do pagamento.
                </p>
                <button
                  type="button"
                  onClick={() => void requestPayment()}
                  disabled={creatingPayment || Boolean(pendingPayment)}
                  className="mt-4 rounded-lg bg-primary px-4 py-2 text-primary-foreground disabled:cursor-not-allowed disabled:opacity-50"
                >
                  {creatingPayment ? 'Gerando cobrança...' : pendingPayment ? 'Pagamento pendente' : 'Gerar cobrança'}
                </button>
              </div>
            )}

            {success && <p className="mt-4 rounded-lg bg-emerald-500/10 p-3 text-sm text-emerald-700">{success}</p>}
            {error && <p className="mt-4 rounded-lg bg-destructive/10 p-3 text-sm text-destructive">{error}</p>}

            <div className="mt-8">
              <h2 className="text-lg font-semibold">Histórico de pagamentos</h2>
              {payments.length === 0 ? (
                <p className="mt-3 text-sm text-muted-foreground">Nenhum pagamento registrado.</p>
              ) : (
                <div className="mt-3 divide-y overflow-hidden rounded-xl border">
                  {payments.map((payment) => (
                    <div key={payment.id} className="flex flex-col gap-2 p-4 sm:flex-row sm:items-center sm:justify-between">
                      <div>
                        <p className="font-medium">
                          {payment.currency} {Number(payment.amount).toFixed(2)}
                        </p>
                        <p className="text-xs text-muted-foreground">
                          {payment.billingPeriodStart
                            ? `${new Date(payment.billingPeriodStart).toLocaleDateString('pt-BR')} até ${new Date(payment.billingPeriodEnd ?? payment.billingPeriodStart).toLocaleDateString('pt-BR')}`
                            : 'Período não informado'}
                        </p>
                      </div>
                      <span className="text-sm font-medium">{paymentStatusLabel[payment.status] ?? payment.status}</span>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </>
        )}

        {!loading && !subscription && (
          <p className="mt-6 rounded-xl border p-4 text-sm">
            {error ?? 'Sua assinatura ainda não foi criada. Entre em contato com o administrador para iniciar a contratação.'}
          </p>
        )}

        <div className="mt-8 flex flex-wrap gap-3">
          <button
            type="button"
            onClick={() => void load()}
            className="rounded-lg bg-primary px-4 py-2 text-primary-foreground"
          >
            Verificar novamente
          </button>
          <Link to="/login" className="rounded-lg border px-4 py-2">
            Sair
          </Link>
        </div>
      </section>
    </main>
  )
}
