import { randomBytes } from "node:crypto";
import type { FitnessPort } from "../../domain/tools/tool-factory.js";
import type { KoviContext } from "../../core/types.js";
import { HmacDomainServiceSigner } from "../../core/security/domain-service-signature.js";

export class KoviFitnessAdapter implements FitnessPort {
  private readonly signer: HmacDomainServiceSigner;
  constructor(private readonly delegate: FitnessPort, private readonly baseUrl:string, secret:string, ttlSeconds=60) {
    this.baseUrl=baseUrl.replace(/\/+$/,"");
    this.signer=new HmacDomainServiceSigner(secret,ttlSeconds);
  }
  async getStudent(input:{studentId:string},ctx:KoviContext){return this.delegate.getStudent(input,ctx);}
  async listStudents(input:{search?:string;limit:number},ctx:KoviContext){return this.delegate.listStudents(input,ctx);}
  async getProgress(input:{studentId:string;from?:string;to?:string},ctx:KoviContext){return this.delegate.getProgress(input,ctx);}
  async getStudentContext(input:{studentId:string;days:number},ctx:KoviContext){
    const identity=this.signer.sign({
      service:"kovian-fitness",domain:"fitness",workspaceId:ctx.workspaceId,userId:ctx.userId,
      permissions:["fitness.read"],allowedTools:["fitness.get_student_context"],
      issuedAt:"",expiresAt:"",nonce:randomBytes(18).toString("hex")
    });
    const response=await fetch(this.baseUrl+"/api/v1/internal/kovi/students/"+encodeURIComponent(input.studentId)+"/context",{
      method:"POST",headers:{"content-type":"application/json","x-request-id":ctx.requestId},signal:AbortSignal.timeout(10000),
      body:JSON.stringify({userId:ctx.userId,studentId:input.studentId,days:input.days,identity})
    });
    if(!response.ok) throw new Error("Fitness federation request failed: "+response.status);
    return response.json();
  }
  async getActionCatalog(input:{studentId:string},ctx:KoviContext){
    const identity=this.signer.sign({
      service:"kovian-fitness",domain:"fitness",workspaceId:ctx.workspaceId,userId:ctx.userId,
      permissions:["fitness.read"],allowedTools:["fitness.action_catalog"],
      issuedAt:"",expiresAt:"",nonce:randomBytes(18).toString("hex")
    });
    const response=await fetch(this.baseUrl+"/api/v1/internal/kovi/students/"+encodeURIComponent(input.studentId)+"/actions/catalog",{
      method:"POST",headers:{"content-type":"application/json","x-request-id":ctx.requestId},
      body:JSON.stringify({userId:ctx.userId,workspaceId:ctx.workspaceId,studentId:input.studentId,identity})
    });
    if(!response.ok) throw new Error("Fitness action catalog federation request failed: "+response.status);
    return response.json();
  }
}
