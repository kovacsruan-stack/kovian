import type {ValidationCheckKind,ValidationProject} from "./validation-engine-service.js";
export interface ValidationPlan{schemaVersion:1;required:ValidationCheckKind[];optional:ValidationCheckKind[];projects:ValidationProject[]}
const defaultRequired:ValidationCheckKind[]=["install","typecheck","lint","unit","build"];
const defaultOptional:ValidationCheckKind[]=["integration","security","smoke","contract","health"];
export class ValidationPlanService{
 create(projects:ValidationProject[],required=defaultRequired):ValidationPlan{return{schemaVersion:1,required,optional:defaultOptional,projects}}
 validate(plan:ValidationPlan):void{if(!plan.projects.length)throw new Error("Validation plan requires at least one project.");for(const p of plan.projects)if(!p.id||!p.name||!p.root)throw new Error("Every validation project requires id, name and root.")}
}
