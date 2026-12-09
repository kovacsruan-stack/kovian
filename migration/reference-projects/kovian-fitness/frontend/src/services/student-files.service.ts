import api from './api'
import { type StorageObjectType } from './storage.service'
export type StudentFileCategory='PROFILE'|'ASSESSMENT'|'DOCUMENT'|'MEDICAL'|'CONTRACT'|'OTHER'
export interface StudentFile { id:string; clientId:string; storageObjectId:string; category:StudentFileCategory; title?:string; description?:string; createdDate:string }
export async function getMyStudentFiles(){return (await api.get<StudentFile[]>('/student-files/me')).data}
export async function getStudentFiles(clientId:string){return (await api.get<StudentFile[]>(`/student-files/client/${clientId}`)).data}
export async function uploadStudentFile(clientId:string,file:File,category:StudentFileCategory,title?:string,description?:string){
 const type:StorageObjectType=category==='ASSESSMENT'?'STUDENT_ASSESSMENT':category==='PROFILE'?'STUDENT_PROFILE':'STUDENT_DOCUMENT'
 const storage=await (async()=>{const {data}=await api.post('/student-files/client/'+clientId+'/presign',{objectType:type,filename:file.name,contentType:file.type,sizeBytes:file.size});const r=await fetch(data.uploadUrl,{method:'PUT',headers:{'Content-Type':file.type},body:file});if(!r.ok)throw new Error('Falha no upload.');await api.post('/storage/objects/'+data.objectId+'/complete');return data})()
 return (await api.post<StudentFile>('/student-files/client/'+clientId,{storageObjectId:storage.objectId,category,title,description})).data
}
export async function getStudentFileDownloadUrl(fileId:string){return (await api.get<{url:string}>(`/student-files/${fileId}/download`)).data.url}
export async function deleteStudentFile(fileId:string){await api.delete('/student-files/'+fileId)}
