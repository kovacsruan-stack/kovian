import api from './api'
export type AutomationRule={id:string;triggerType:string;name:string;messageTemplate:string;thresholdDays?:number|null;enabled:boolean}
export type AutomationRuleRequest={triggerType:string;name:string;messageTemplate:string;thresholdDays?:number;enabled:boolean}
export const getAutomations=()=>api.get<AutomationRule[]>('/automations').then(r=>r.data)
export const createAutomation=(payload:AutomationRuleRequest)=>api.post<AutomationRule>('/automations',payload).then(r=>r.data)
export const updateAutomation=(id:string,payload:AutomationRuleRequest)=>api.put<AutomationRule>(`/automations/${id}`,payload).then(r=>r.data)
