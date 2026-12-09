export interface RepairPolicy{maxCycles:number;rerunAffectedFirst:boolean;requireApprovalAfterExhaustion:boolean}
export interface RepairCycle{cycle:number;failedCheckIds:string[];taskIds:string[];status:"PLANNED"|"RUNNING"|"RESOLVED"|"EXHAUSTED";createdAt:string}
export class RepairLoopService{
 plan(failedCheckIds:string[],cycle:number,policy:RepairPolicy):RepairCycle{if(cycle>=policy.maxCycles)return{cycle,failedCheckIds,taskIds:[],status:"EXHAUSTED",createdAt:new Date().toISOString()};return{cycle,failedCheckIds,taskIds:failedCheckIds.map(id=>"repair-"+id+"-"+cycle),status:"PLANNED",createdAt:new Date().toISOString()}}
}
