import axios from 'axios'
import api from './api'
import type { PageResponse } from '../types'
import type { TrainerReviewResponse, TrainerReviewSummaryResponse, CreateTrainerReviewRequest, UpdateTrainerReviewRequest } from '../types'
import type { TrainerProfileResponse } from '../types'

export type { TrainerReviewResponse, TrainerReviewSummaryResponse, CreateTrainerReviewRequest, UpdateTrainerReviewRequest } from '../types/review.types'
export type { TrainerProfileResponse } from '../types/user.types'

export const getTrainers = async (page = 0, size = 10, search?: string): Promise<PageResponse<TrainerProfileResponse>> => {
  const { data } = await api.get<PageResponse<TrainerProfileResponse>>('/profile/trainer', { params: { page, size, search } })
  return data
}

export const getTrainerShortList = async (): Promise<TrainerProfileResponse[]> => {
  const { data } = await api.get<PageResponse<TrainerProfileResponse>>('/profile/trainer', { params: { page: 0, size: 100 } })
  return data.content
}

export const getTrainerById = async (trainerId: string): Promise<TrainerProfileResponse> => (await api.get<TrainerProfileResponse>(`/profile/trainer/${trainerId}`)).data
export const getTrainerReviews = async (trainerId: string, page = 0, size = 10): Promise<PageResponse<TrainerReviewResponse>> => (await api.get<PageResponse<TrainerReviewResponse>>(`/reviews/trainers/${trainerId}`, { params: { page, size } })).data
export const getTrainerReviewSummary = async (): Promise<TrainerReviewSummaryResponse | null> => {
  try { return (await api.get<TrainerReviewSummaryResponse>('/reviews/me/summary')).data } catch (error) { if (axios.isAxiosError(error) && error.response?.status === 404) return null; throw error }
}
export const createTrainerReview = async (trainerId: string, payload: CreateTrainerReviewRequest): Promise<TrainerReviewResponse> => (await api.post<TrainerReviewResponse>(`/reviews/trainers/${trainerId}`, payload)).data
export const updateTrainerReview = async (reviewId: string, payload: UpdateTrainerReviewRequest): Promise<void> => { await api.put(`/reviews/${reviewId}`, payload) }
export const getMyReviews = async (page = 0, size = 10): Promise<PageResponse<TrainerReviewResponse>> => (await api.get<PageResponse<TrainerReviewResponse>>('/reviews/my-reviews', { params: { page, size } })).data
export const getMyTrainerReviews = async (page = 0, size = 10): Promise<PageResponse<TrainerReviewResponse>> => (await api.get<PageResponse<TrainerReviewResponse>>('/reviews/me', { params: { page, size } })).data


export const createTrainerByAdmin = async (payload: {
  email: string
  password: string
  profile: {
    firstname: string
    lastname: string
    specializationIds: string[]
    experienceYears: number
    description: string
  }
}): Promise<TrainerProfileResponse> =>
  (await api.post<TrainerProfileResponse>('/profile/trainer/admin', payload)).data
