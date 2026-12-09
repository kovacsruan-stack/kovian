import api from './api'
import type {
  CreateWorkoutPlanNodeRequest,
  ReorderWorkoutPlanNodeRequest,
  WorkoutPlanNodeResponse,
} from '../types/workout.types'

export const getPlanStructure = async (planId: string): Promise<WorkoutPlanNodeResponse[]> =>
  (await api.get<WorkoutPlanNodeResponse[]>(`/workout-plans/${planId}/structure`)).data

export const createPlanStructureNode = async (
  planId: string,
  payload: CreateWorkoutPlanNodeRequest,
): Promise<WorkoutPlanNodeResponse> =>
  (await api.post<WorkoutPlanNodeResponse>(`/workout-plans/${planId}/structure`, payload)).data

export const updatePlanStructureNode = async (
  planId: string,
  nodeId: string,
  payload: CreateWorkoutPlanNodeRequest,
): Promise<WorkoutPlanNodeResponse> =>
  (await api.put<WorkoutPlanNodeResponse>(`/workout-plans/${planId}/structure/${nodeId}`, payload)).data

export const duplicatePlanStructureNode = async (
  planId: string,
  nodeId: string,
  name?: string,
): Promise<WorkoutPlanNodeResponse> =>
  (await api.post<WorkoutPlanNodeResponse>(
    `/workout-plans/${planId}/structure/${nodeId}/duplicate`,
    undefined,
    { params: name?.trim() ? { name: name.trim() } : undefined },
  )).data

export const reorderPlanStructureNodes = async (
  planId: string,
  _parentId: string | null,
  payload: ReorderWorkoutPlanNodeRequest,
): Promise<void> => {
  await api.patch(`/workout-plans/${planId}/structure/reorder`, payload, {
    params: _parentId ? { parentId: _parentId } : undefined,
  })
}

export const deletePlanStructureNode = async (planId: string, nodeId: string): Promise<void> => {
  await api.delete(`/workout-plans/${planId}/structure/${nodeId}`)
}
