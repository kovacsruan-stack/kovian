import api from './api'
export interface AccountProfileResponse { userId:string; email:string; enabled:boolean; roles:string[]; firstname:string|null; lastname:string|null; phone:string|null; whatsapp:string|null; contactEmail:string|null; instagram:string|null; preferredLanguage:string|null; promotionalCommunication:boolean; profilePhotoUrl:string|null; cref:string|null; crefState:string|null; professionalBio:string|null; professionalCity:string|null }
export interface UpdateAccountProfileRequest { firstname?:string; lastname?:string; phone?:string; whatsapp?:string; contactEmail?:string; instagram?:string; preferredLanguage?:string; promotionalCommunication:boolean; cref?:string; crefState?:string; professionalBio?:string; professionalCity?:string }
export interface ImageConsentResponse { authorized:boolean; scope:string; version:string; acceptedAt:string|null }
export const getAccountProfile=async()=> (await api.get<AccountProfileResponse>('/users/me/profile')).data
export const updateAccountProfile=async(payload:UpdateAccountProfileRequest)=> (await api.put<AccountProfileResponse>('/users/me/profile',payload)).data
export const uploadAccountPhoto=async(file:File)=>{const form=new FormData();form.append('file',file);await api.post('/users/me/profile-photo',form)}
export const deleteAccountPhoto=async()=>{await api.delete('/users/me/profile-photo')}
export const getAccountPhotoBlob=async()=> (await api.get<Blob>('/users/me/profile-photo',{responseType:'blob'})).data
export const changePassword=async(payload:{currentPassword:string;newPassword:string;confirmPassword:string})=>(await api.post('/account-action/change-password',payload)).data
export const getImageConsent=async()=> (await api.get<ImageConsentResponse>('/image-consent')).data
export const setImageConsent=async(authorized:boolean)=> (await api.put<ImageConsentResponse>(`/image-consent?authorized=${authorized}`)).data
