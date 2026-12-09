import api from './api'

export type TrainerTaskPriority='HIGH'|'MEDIUM'|'LOW'
export type TrainerTaskStatus='OPEN'|'IN_PROGRESS'|'SNOOZED'|'COMPLETED'|'CANCELLED'
export type TrainerTask={id:string;clientId?:string|null;clientName?:string|null;title:string;description?:string|null;priority:TrainerTaskPriority;status:TrainerTaskStatus;sourceType?:string|null;dueAt?:string|null;snoozedUntil?:string|null;completedAt?:string|null}
export const getTrainerTasks=(status?:TrainerTaskStatus)=>api.get<TrainerTask[]>('/trainer/tasks',status?{params:{status}}:undefined).then(r=>r.data)
export const createTrainerTask=(payload:{title:string;description?:string;clientId?:string;priority?:TrainerTaskPriority;dueAt?:string})=>api.post<TrainerTask>('/trainer/tasks',payload).then(r=>r.data)
export const updateTrainerTaskStatus=(id:string,status:TrainerTaskStatus)=>api.patch<TrainerTask>(`/trainer/tasks/${id}/status`,{status}).then(r=>r.data)
export const snoozeTrainerTask=(id:string,until:string)=>api.post<TrainerTask>(`/trainer/tasks/${id}/snooze`,{until}).then(r=>r.data)
export const syncAttentionTasks=()=>api.post<number>('/trainer/tasks/sync-attention').then(r=>r.data)