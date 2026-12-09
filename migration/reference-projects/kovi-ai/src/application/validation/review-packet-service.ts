export interface ReviewPacket{packetId:string;projectId:string;runId?:string;title:string;status:"DRAFT"|"READY"|"APPROVED"|"REJECTED";acceptanceCriteria:string[];commitSha?:string;validationSummary?:Record<string,unknown>;evidenceIds:string[];ciStatus?:string;knownLimitations:string[];approvalIds:string[];costSummary?:Record<string,unknown>;releaseSummary?:Record<string,unknown>;createdAt:string}
export class ReviewPacketService{
 create(input:Omit<ReviewPacket,"packetId"|"status"|"createdAt">):ReviewPacket{return{...input,packetId:"packet-"+Date.now()+"-"+Math.random().toString(36).slice(2,8),status:"DRAFT",createdAt:new Date().toISOString()}}
 ready(packet:ReviewPacket):ReviewPacket{if(!packet.projectId||!packet.evidenceIds.length)throw new Error("Review packet requires project and evidence.");return{...packet,status:"READY"}}
}
