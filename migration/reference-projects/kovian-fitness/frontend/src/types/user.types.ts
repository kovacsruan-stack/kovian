import type { ISODateString, ISODateTimeString } from './common.types'

export type ClientGender = 'MALE' | 'FEMALE' | 'OTHER'
export type RoleName = 'CLIENT' | 'TRAINER' | 'ADMIN'

export interface CreateClientProfileRequest {
  firstname: string
  lastname: string
  phone: string
  birthdate: ISODateString | null
  height: number
  weight: number
  dailyWaterTarget: number
  gender: ClientGender
}

export interface CreateStudentAdminRequest {
  firstname: string
  lastname: string
  email: string
  phone: string
  birthdate: ISODateString
  gender: ClientGender
  minor: boolean
  countryCode: string
  studentGroupId?: string | null
  guardianName?: string | null
  guardianPhone?: string | null
  guardianBirthdate?: ISODateString | null
}

export interface CreateStudentAdminResponse {
  student: ClientProfileResponse
  email: string
  temporaryPassword: string
  accessSent: boolean
}

export interface UpdateClientProfileRequest {
  firstname?: string
  lastname?: string
  phone?: string
  birthdate?: ISODateString | null
  height?: number
  weight?: number
  dailyWaterTarget?: number
  gender: ClientGender
}

export interface CreateSpecializationRequest { name: string; description: string }
export interface UpdateSpecializationRequest { name?: string; description?: string }
export interface CreateTrainerProfileRequest { firstname: string; lastname: string; specializationIds: string[]; experienceYears: number; description: string }
export interface UpdateTrainerProfileRequest { firstname?: string; lastname?: string; specializationIds?: string[]; experienceYears?: number; description?: string; cref?: string; crefState?: string; professionalBio?: string; professionalCity?: string; profilePhotoUrl?: string; coverPhotoUrl?: string; publicHeadline?: string; publicCtaLabel?: string; publicCtaUrl?: string }

export interface ClientProfileResponse {
  id: string
  firstname: string
  lastname: string
  phone: string
  birthdate: ISODateString | null
  height: number | null
  weight: number | null
  dailyWaterTarget: number | null
  gender: ClientGender | null
  minor?: boolean
  countryCode?: string | null
  studentGroupId?: string | null
  guardianName?: string | null
  guardianPhone?: string | null
  guardianBirthdate?: ISODateString | null
  active: boolean
  createdAt: ISODateTimeString
}

export interface ClientShortResponse { clientId: string; clientFirstname: string; clientLastname: string }
export interface ClientAnalyticsResponse { clientId: string; fullName: string; totalVisits: number; missedSessions: number; lastVisit: ISODateTimeString | null }
export interface TrainerAnalyticsResponse { trainerId: string; trainerName: string; totalSessions: number; totalClients: number; attendanceRate: number }
export interface SpecializationResponse { id: string; name: string; description: string }
export interface TrainerProfileResponse { id: string; firstname: string; lastname: string; specializations: string[]; experienceYears: number; description: string; cref?: string | null; crefState?: string | null; professionalBio?: string | null; professionalCity?: string | null; profilePhotoUrl?: string | null; coverPhotoUrl?: string | null; publicHeadline?: string | null; publicCtaLabel?: string | null; publicCtaUrl?: string | null; createdAt: ISODateTimeString }
export interface TrainerShortResponse { trainerId: string; firstname: string; lastname: string }
export interface UserResponse { id: string; email: string; enabled: boolean; roles: RoleName[]; trainerProfile: TrainerProfileResponse | null; clientProfile: ClientProfileResponse | null }