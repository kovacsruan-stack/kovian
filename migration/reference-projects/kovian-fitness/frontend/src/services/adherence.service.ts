import api from './api'
export type AdherenceResponse={clientId:string;windowDays:number;completedSessions:number;expectedSessions:number;adherencePercent:number;currentStreakDays:number;bestStreakDays:number;activeDates:string[]}
export const getClientAdherence=(clientId:string,days=28)=>api.get<AdherenceResponse>(`/trainer/adherence/${clientId}`,{params:{days}}).then(r=>r.data)