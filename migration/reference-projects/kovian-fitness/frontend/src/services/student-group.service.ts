import api from './api'

export interface StudentGroupResponse {
  id: string
  name: string
  description?: string | null
  active: boolean
}

export interface CreateStudentGroupPayload {
  name: string
  description?: string | null
}

export const getStudentGroups = async (): Promise<StudentGroupResponse[]> => {
  const { data } = await api.get<StudentGroupResponse[]>('/student-groups')
  return data
}

export const createStudentGroup = async (payload: CreateStudentGroupPayload): Promise<StudentGroupResponse> => {
  const { data } = await api.post<StudentGroupResponse>('/student-groups', payload)
  return data
}

export const setStudentGroupActive = async (id: string, active: boolean): Promise<StudentGroupResponse> => {
  const { data } = await api.patch<StudentGroupResponse>(`/student-groups/${id}/active`, { active })
  return data
}
