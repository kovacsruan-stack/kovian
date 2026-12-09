import api from './api'

export type CalendarProvider = 'GOOGLE' | 'OUTLOOK'

export interface CalendarIntegrationResponse {
  id: string
  provider: CalendarProvider
  enabled: boolean
  accountEmail?: string | null
  lastSyncedAt?: string | null
}

export const getCalendarIntegrations = async (): Promise<CalendarIntegrationResponse[]> =>
  (await api.get<CalendarIntegrationResponse[]>('/calendar-integrations')).data

export const connectCalendar = (provider: CalendarProvider) => {
  window.location.assign(`${import.meta.env.VITE_API_BASE_URL}/calendar-integrations/${provider}/authorize`)
}

export const syncCalendar = async (provider: CalendarProvider): Promise<{ provider: CalendarProvider; changed: number }> =>
  (await api.post<{ provider: CalendarProvider; changed: number }>(`/calendar-integrations/${provider}/sync`)).data

export const disconnectCalendar = async (provider: CalendarProvider): Promise<void> => {
  await api.post(`/calendar-integrations/${provider}/disconnect`)
}

export const getTrainerAvailability = async (start?: string, end?: string) =>
  (await api.get('/sessions/availability', { params: { start, end } })).data


export interface TrainerAvailabilitySlot {
  startTime: string
  endTime: string
  available: boolean
  reason: 'AVAILABLE' | 'TRAINER_BUSY' | 'PAST' | 'OUTSIDE_RANGE' | string
}

export const getTrainerAvailabilitySlots = async (params?: {
  start?: string
  end?: string
  slotMinutes?: number
  dayStartHour?: number
  dayEndHour?: number
}): Promise<TrainerAvailabilitySlot[]> =>
  (await api.get<TrainerAvailabilitySlot[]>('/sessions/availability/slots', { params })).data
