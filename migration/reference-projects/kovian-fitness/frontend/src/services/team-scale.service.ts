import api from './api'
export type TeamScaleWorkload={member_id:string;contact_email:string;role_name?:string;sessions_next_7d:number;active_clients:number;max_active_clients:number;max_sessions_week:number;max_queue_items:number}
export type TeamScaleQueueItem={id:string;contact_email:string;reason:string;priority:number}
export type TeamScaleGoal={id:string;contact_email:string;metric_key:string;current_value:number;target_value:number;period_start:string;period_end:string}
export type TeamScaleDelegation={id:string;permission_key:string;delegator_user_id:string;delegate_user_id:string}
export type TeamScaleOverview={workload:TeamScaleWorkload[];queue:TeamScaleQueueItem[];goals:TeamScaleGoal[];delegations:TeamScaleDelegation[]}
export const getTeamScaleOverview=()=>api.get('/team/scale/overview').then(r=>r.data as TeamScaleOverview)
export const setTeamMemberCapacity=(id:string,payload:Record<string,unknown>)=>api.put('/team/scale/members/'+id+'/capacity',payload).then(r=>r.data)
export const enqueueTeamService=(payload:Record<string,unknown>)=>api.post('/team/scale/queue',payload).then(r=>r.data)
export const assignTeamQueue=(id:string,memberId:string)=>api.patch('/team/scale/queue/'+id+'/assign',{memberId}).then(r=>r.data)
export const resolveTeamQueue=(id:string)=>api.patch('/team/scale/queue/'+id+'/resolve').then(r=>r.data)
export const createTeamDelegation=(payload:Record<string,unknown>)=>api.post('/team/scale/delegations',payload).then(r=>r.data)
export const revokeTeamDelegation=(id:string)=>api.patch('/team/scale/delegations/'+id+'/revoke')
export const createTeamGoal=(payload:Record<string,unknown>)=>api.post('/team/scale/goals',payload).then(r=>r.data)
