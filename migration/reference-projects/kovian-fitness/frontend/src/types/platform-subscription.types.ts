import type { ISODateTimeString } from './common.types'
import type { PaymentCurrency, PaymentMethod } from './membership.types'

export type PlatformSubscriptionStatus = 'PENDING' | 'ACTIVE' | 'EXPIRED' | 'CANCELLED'
export type PlatformPaymentStatus = 'PENDING' | 'PAID' | 'FAILED' | 'REFUNDED' | 'CANCELLED'

export interface CreatePlatformSubscriptionRequest {
  userId: string
  monthlyPrice: number
  currency: PaymentCurrency
}

export interface PlatformSubscriptionResponse {
  id: string
  userId: string
  userEmail: string
  role: 'CLIENT' | 'TRAINER' | 'ADMIN' | null
  status: PlatformSubscriptionStatus
  monthlyPrice: number
  currency: PaymentCurrency
  currentPeriodStart: ISODateTimeString | null
  currentPeriodEnd: ISODateTimeString | null
  cancelledAt: ISODateTimeString | null
}

export interface CreatePlatformPaymentRequest {
  subscriptionId: string
}

export interface MarkPlatformPaymentPaidRequest {
  method: PaymentMethod
  transactionReference?: string
}

export interface PlatformPaymentResponse {
  id: string
  userId: string
  userEmail: string
  subscriptionId: string
  amount: number
  currency: PaymentCurrency
  status: PlatformPaymentStatus
  method: PaymentMethod
  dueDate: ISODateTimeString
  paidAt: ISODateTimeString | null
  billingPeriodStart: ISODateTimeString | null
  billingPeriodEnd: ISODateTimeString | null
  description: string | null
  transactionReference: string | null
}
