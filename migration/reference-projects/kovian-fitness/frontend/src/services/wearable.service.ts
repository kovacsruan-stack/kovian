import api from "./api"

export type WearableProvider = "APPLE_HEALTH" | "HEALTH_CONNECT" | "GARMIN" | "FITBIT" | "POLAR" | "STRAVA"

export interface WearableConnection {
  id: string
  provider: WearableProvider
  status: string
  scopes?: string
  externalAccountId?: string | null
  consentVersion: string
  consentGrantedAt?: string | null
  revokedAt?: string | null
  lastSyncAt?: string | null
  nextSyncAt?: string | null
  failureCount: number
  lastError?: string | null
}

export interface WearableSummary {
  days: number
  metrics: Array<{ metricType: string; unit: string | null; samples: number; firstMeasuredAt: string; lastMeasuredAt: string; averageValue: number | null; totalValue: number | null }>
}

export const getWearableConnections = async (): Promise<WearableConnection[]> => (await api.get("/wearables/connections/me")).data
export const connectWearable = async (provider: WearableProvider, consentGranted = true) => (await api.post("/wearables/connections/me/" + provider + "/connect", null, { params: { consentGranted } })).data
export const disconnectWearable = async (provider: WearableProvider) => api.post("/wearables/connections/me/" + provider + "/disconnect")
export const syncWearable = async (provider: WearableProvider) => (await api.post("/wearables/sync/me/" + provider)).data
export const getWearableSummary = async (days = 30): Promise<WearableSummary> => (await api.get("/wearables/summary/me", { params: { days } })).data
export const ingestWearableSample = async (payload: { provider: WearableProvider; metricType: string; measuredAt: string; value?: number; unit?: string; externalRecordId?: string; metadata?: unknown }) => (await api.post("/wearables/samples/me", payload)).data


export const getClientWearableConnections = async (clientId: string): Promise<WearableConnection[]> => (await api.get("/wearables/connections/client/" + clientId)).data
export const getClientWearableSummary = async (clientId: string, days = 30): Promise<WearableSummary> => (await api.get("/wearables/summary/client/" + clientId, { params: { days } })).data
