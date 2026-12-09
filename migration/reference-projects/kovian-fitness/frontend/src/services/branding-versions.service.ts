import api from './api'
import type { BrandIdentity } from '../types/branding.types'
export type BrandVersion={id:string;versionNumber:number;createdDate:string;createdBy:string|null}
export const getBrandVersions=()=>api.get<BrandVersion[]>('/branding/versions').then(r=>r.data)
export const rollbackBrandVersion=(id:string)=>api.post<BrandIdentity>(`/branding/versions/${id}/rollback`).then(r=>r.data)
