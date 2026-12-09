import api from './api'
import type { BrandEntitlement } from '../types/branding.types'
export const getMyBrandEntitlement=()=>api.get<BrandEntitlement>('/branding/entitlements/me').then(r=>r.data)
export const assignBrandEntitlement=(businessUnitId:string,planCode:string,status:string)=>api.put<BrandEntitlement>('/branding/entitlements/admin',{businessUnitId,planCode,status}).then(r=>r.data)
