import api from './api'

export type StorageObjectType =
  | 'EXERCISE_VIDEO' | 'EXERCISE_IMAGE'
  | 'STUDENT_PROFILE' | 'STUDENT_ASSESSMENT' | 'STUDENT_DOCUMENT'
  | 'TRAINER_PROFILE' | 'TRAINER_DOCUMENT'
  | 'CONTENT_VIDEO' | 'CONTENT_IMAGE' | 'CONTENT_DOCUMENT'
  | 'MESSAGE_ATTACHMENT' | 'OTHER'

export interface StoragePresignRequest {
  objectType: StorageObjectType
  filename: string
  contentType: string
  sizeBytes: number
  entityType?: string
  entityId?: string
}
export interface StoragePresignResponse {
  objectId: string
  objectKey: string
  uploadUrl: string
  downloadUrl: string
  expiresAt: string
  maxUploadBytes: number
}
export async function presignStorageUpload(request: StoragePresignRequest) {
  const { data } = await api.post<StoragePresignResponse>('/storage/objects/presign', request)
  return data
}
export async function uploadToStorage(file: File, objectType: StorageObjectType, entityType?: string, entityId?: string) {
  const presigned = await presignStorageUpload({objectType,filename:file.name,contentType:file.type,sizeBytes:file.size,entityType,entityId})
  const response = await fetch(presigned.uploadUrl,{method:'PUT',headers:{'Content-Type':file.type},body:file})
  if(!response.ok) throw new Error('Falha no upload do arquivo.')
  await api.post('/storage/objects/'+presigned.objectId+'/complete')
  return presigned
}
export async function getStorageDownloadUrl(objectId: string) {
  const { data } = await api.get<{url:string}>('/storage/objects/'+objectId+'/download')
  return data.url
}
export async function deleteStorageObject(objectId: string) {
  await api.delete('/storage/objects/'+objectId)
}
export interface ExerciseMedia {
  id: string
  exerciseId: string
  storageObjectId: string
  mediaType: 'VIDEO' | 'IMAGE'
  title?: string
  sortOrder: number
  primary: boolean
}
export async function listExerciseMedia(exerciseId: string) {
  const { data } = await api.get<ExerciseMedia[]>(`/exercises/${exerciseId}/media`)
  return data
}
export async function attachExerciseMedia(exerciseId: string, request: Omit<ExerciseMedia,'id'|'exerciseId'>) {
  const { data } = await api.post<ExerciseMedia>(`/exercises/${exerciseId}/media`, request)
  return data
}
export async function deleteExerciseMedia(exerciseId: string, mediaId: string) {
  await api.delete(`/exercises/${exerciseId}/media/${mediaId}`)
}

export interface StorageObjectResponse { id:string; objectType:StorageObjectType; entityType?:string; entityId?:string; originalFilename:string; contentType:string; sizeBytes?:number; status:string; createdDate:string; completedDate?:string }
export async function listStudentFiles(clientId:string){return (await api.get<StorageObjectResponse[]>(`/students/${clientId}/files`)).data}
export async function getStudentFileDownloadUrl(clientId:string,objectId:string){return (await api.get<{url:string}>(`/students/${clientId}/files/${objectId}/download`)).data.url}
