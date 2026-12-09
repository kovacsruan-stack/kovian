import api from './api'
import type { PageResponse } from '../types/common.types'
import type {
  CreatePlatformPaymentRequest,
  CreatePlatformSubscriptionRequest,
  MarkPlatformPaymentPaidRequest,
  PlatformPaymentResponse,
  PlatformSubscriptionResponse,
} from '../types/platform-subscription.types'

export const getMyPlatformSubscription = async (): Promise<PlatformSubscriptionResponse> =>
  (await api.get<PlatformSubscriptionResponse>('/platform-subscriptions/me')).data

export const getPlatformSubscriptions = async (
  page = 0,
  size = 20,
): Promise<PageResponse<PlatformSubscriptionResponse>> =>
  (await api.get<PageResponse<PlatformSubscriptionResponse>>('/platform-subscriptions', { params: { page, size } })).data

export const createPlatformSubscription = async (
  payload: CreatePlatformSubscriptionRequest,
): Promise<PlatformSubscriptionResponse> =>
  (await api.post<PlatformSubscriptionResponse>('/platform-subscriptions', payload)).data

export const activatePlatformSubscription = async (id: string): Promise<PlatformSubscriptionResponse> =>
  (await api.patch<PlatformSubscriptionResponse>(`/platform-subscriptions/${id}/activate`)).data

export const renewPlatformSubscription = async (id: string): Promise<PlatformSubscriptionResponse> =>
  (await api.patch<PlatformSubscriptionResponse>(`/platform-subscriptions/${id}/renew`)).data

export const cancelPlatformSubscription = async (id: string): Promise<PlatformSubscriptionResponse> =>
  (await api.patch<PlatformSubscriptionResponse>(`/platform-subscriptions/${id}/cancel`)).data

export const createPlatformPayment = async (
  payload: CreatePlatformPaymentRequest,
): Promise<PlatformPaymentResponse> =>
  (await api.post<PlatformPaymentResponse>('/platform-payments', payload)).data

export const getMyPlatformPayments = async (
  page = 0,
  size = 20,
): Promise<PageResponse<PlatformPaymentResponse>> =>
  (await api.get<PageResponse<PlatformPaymentResponse>>('/platform-payments/me', { params: { page, size } })).data

export const getPlatformPayments = async (
  page = 0,
  size = 20,
): Promise<PageResponse<PlatformPaymentResponse>> =>
  (await api.get<PageResponse<PlatformPaymentResponse>>('/platform-payments', { params: { page, size } })).data

export const markPlatformPaymentPaid = async (
  id: string,
  payload: MarkPlatformPaymentPaidRequest,
): Promise<PlatformPaymentResponse> =>
  (await api.patch<PlatformPaymentResponse>(`/platform-payments/${id}/paid`, payload)).data
