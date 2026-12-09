import api from './api'
import type { BrandIdentity, BrandSuggestion } from '../types/branding.types'
export const getMyBrand=()=>api.get<BrandIdentity>('/branding/me').then(r=>r.data)
export const saveMyBrand=(payload:Partial<BrandIdentity>)=>api.put<BrandIdentity>('/branding/me',payload).then(r=>r.data)
export const suggestBrand=(primaryColor:string)=>api.post<BrandSuggestion>('/branding/me/ai-suggest',{primaryColor}).then(r=>r.data)
export const getPublicPlatformBrand=()=>api.get<BrandIdentity>('/branding/public/platform').then(r=>r.data)
export const getPlatformBrand=()=>api.get<BrandIdentity>('/branding/platform').then(r=>r.data)
export const savePlatformBrand=(payload:Partial<BrandIdentity>)=>api.put<BrandIdentity>('/branding/platform',payload).then(r=>r.data)
export const uploadBrandImage=async(file:File,purpose:'BRAND_LOGO'|'BRAND_ICON'|'BRAND_COVER')=>{const form=new FormData();form.append('file',file);const {data}=await api.post<{id:string;url:string}>('/storage/images',form,{params:{purpose}});return data.url}