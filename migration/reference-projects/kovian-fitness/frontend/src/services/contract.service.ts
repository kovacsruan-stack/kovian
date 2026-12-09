import api from './api'

export interface ContractResponse {
  id: string
  title: string
  content: string
  version: string
  active: boolean
  membershipId?: string | null
  acceptedAt?: string | null
  acceptedByUserId?: string | null
  createdDate: string
}

export async function getMyContracts() {
  const { data } = await api.get<ContractResponse[]>('/contracts/me')
  return data
}

export async function getClientContracts(clientId: string) {
  const { data } = await api.get<ContractResponse[]>(`/contracts/client/${clientId}`)
  return data
}

export async function getContract(contractId: string) {
  const { data } = await api.get<ContractResponse>(`/contracts/${contractId}`)
  return data
}

export async function createClientContract(clientId: string, payload: { title: string; content: string; version: string; active: boolean }) {
  const { data } = await api.post<ContractResponse>(`/contracts/client/${clientId}`, payload)
  return data
}

export async function acceptContract(contractId: string) {
  const { data } = await api.patch<ContractResponse>(`/contracts/${contractId}/accept`)
  return data
}
