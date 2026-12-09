import api from './api'

export type PaymentStatus = 'PAID' | 'PENDING' | 'FAILED' | 'REFUNDED'
export type PaymentMethod = 'PIX' | 'BANK_TRANSFER' | 'CASH' | 'CARD' | 'CRYPTO' | 'OTHER'
export type FinancialPayment = {
  id: string
  clientId: string
  clientName: string
  membershipId?: string | null
  amount: number
  currency: 'BRL' | 'USD' | 'EUR' | 'UAH' | 'TRX' | 'BTC' | 'ETH' | 'USDT'
  method: PaymentMethod
  status: PaymentStatus
  dueDate?: string | null
  paymentDate?: string | null
  paidAt?: string | null
  description?: string | null
}

export type FinancialSettings = {
  pixKey?: string | null
  pixHolderName?: string | null
  bankName?: string | null
  bankHolderName?: string | null
  iban?: string | null
  bicSwift?: string | null
  bankInstructions?: string | null
  defaultCurrency?: string | null
}

export async function getFinancialPayments(params: { status?: PaymentStatus; clientId?: string; page?: number; size?: number } = {}) {
  const { data } = await api.get('/finance/payments', { params })
  return data as { content: FinancialPayment[]; totalElements: number; totalPages: number; number: number; size: number }
}

export async function createFinancialPayment(input: {
  clientId: string
  membershipId?: string | null
  amount: number
  currency: FinancialPayment['currency']
  method: PaymentMethod
  dueDate?: string | null
  paid: boolean
  description?: string | null
  transactionHash?: string | null
}) {
  const { data } = await api.post('/finance/payments', input)
  return data as FinancialPayment
}

export async function settleFinancialPayment(id: string) {
  const { data } = await api.patch('/finance/payments/' + id + '/settle')
  return data as FinancialPayment
}

export async function getFinancialSettings() {
  const { data } = await api.get('/finance/settings')
  return data as FinancialSettings
}

export async function saveFinancialSettings(input: FinancialSettings) {
  const { data } = await api.put('/finance/settings', input)
  return data as FinancialSettings
}

export async function getBusinessFinanceSummary(from: string, to: string) {
  const { data } = await api.get('/finance/summary', { params: { from, to } })
  return data as { receivables: number; platformCosts: number; expenses: number; pendingExpenses: number; netCash: number; dre: Array<{ category: string; value: number }> }
}

export async function getBusinessCashFlow(from: string, to: string) {
  const { data } = await api.get('/finance/cash-flow', { params: { from, to } })
  return data as Array<{ day: string; inflow: number; outflow: number; net: number }>
}

export async function getAccountsPayable(page = 0, size = 50) {
  const { data } = await api.get('/finance/accounts-payable', { params: { page, size } })
  return data as Array<Record<string, unknown>>
}

export async function payBusinessExpense(id: string) {
  const { data } = await api.patch('/finance/expenses/' + id + '/pay')
  return data as Record<string, unknown>
}

export async function createBusinessExpense(input: { description: string; category: string; amount: number; dueDate?: string | null }) {
  const { data } = await api.post('/finance/expenses', input)
  return data as Record<string, unknown>
}
