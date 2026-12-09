import api from './api'
export type BusinessUnit={id:string;name:string;timezone:string;active:boolean}
export const getBusinessUnits=()=>api.get<BusinessUnit[]>('/business-units').then(r=>r.data)
export const getCurrentBusinessUnit=(id?:string)=>api.get<BusinessUnit>('/business-units/current',{headers:id?{'X-Business-Unit-Id':id}:undefined}).then(r=>r.data)
export const createBusinessUnit=(name:string,timezone='America/Sao_Paulo')=>api.post<BusinessUnit>('/business-units',{name,timezone}).then(r=>r.data)
export const setBusinessUnitActive=(id:string,active:boolean)=>api.patch<BusinessUnit>('/business-units/'+id+'/active',{active}).then(r=>r.data)
