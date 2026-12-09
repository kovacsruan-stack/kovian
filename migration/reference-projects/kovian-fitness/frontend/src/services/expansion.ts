import api from './api'

export type ExpansionRecord = Record<string, unknown>

export async function listExpansion(resource: string, page = 0, size = 25) {
  const { data } = await api.get<ExpansionRecord[]>(`/platform/${resource}`, { params: { page, size } })
  return data
}

export async function createExpansion(resource: string, payload: ExpansionRecord) {
  const { data } = await api.post<ExpansionRecord>(`/platform/${resource}`, payload)
  return data
}

export async function updateExpansion(resource: string, id: string, payload: ExpansionRecord) {
  const { data } = await api.patch<ExpansionRecord>(`/platform/${resource}/${id}`, payload)
  return data
}

export async function deleteExpansion(resource: string, id: string) {
  await api.delete(`/platform/${resource}/${id}`)
}
