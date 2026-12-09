import api from './api'
export type AttentionPriority='Alta'|'Média'|'Baixa'
export type AttentionItem={id:string;clientId:string;clientName:string;type:string;priority:AttentionPriority;detail:string;action:string}
export type AttentionResponse={items:AttentionItem[];counts:Record<string,number>;activeStudents:number}
export const getTrainerAttention=()=>api.get<AttentionResponse>('/trainer/attention').then(r=>r.data)