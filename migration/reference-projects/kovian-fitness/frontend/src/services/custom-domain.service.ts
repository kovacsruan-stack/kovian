import api from './api'
import type { CustomDomain } from '../types/branding.types'
export const getCustomDomain=()=>api.get<CustomDomain>('/branding/domain').then(r=>r.data)
export const saveCustomDomain=(hostname:string)=>api.put<CustomDomain>('/branding/domain',{hostname}).then(r=>r.data)
