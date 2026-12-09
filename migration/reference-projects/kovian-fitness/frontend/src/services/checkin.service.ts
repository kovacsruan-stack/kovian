import api from './api'

export type CheckinPayload = {
  energy: number
  sleep: number
  stress: number
  soreness: number
  notes?: string
}

export type CheckinDashboard = {
  days: number
  checkins: Array<Record<string, unknown>>
  alerts: Array<Record<string, unknown>>
  riskCount?: number
  averageEnergy?: number
  averageSleep?: number
  averageStress?: number
  averageSoreness?: number
}

export const createCheckin = (payload: CheckinPayload) =>
  api.post<Record<string, unknown>>('/checkins', payload).then(r => r.data)

export const getCheckinDashboard = (days = 30) =>
  api.get<CheckinDashboard>('/checkins/dashboard', { params: { days } }).then(r => r.data)

export const resolveCheckinAlert = (alertId: string) =>
  api.patch<Record<string, unknown>>('/checkins/alerts/' + alertId + '/resolve').then(r => r.data)
