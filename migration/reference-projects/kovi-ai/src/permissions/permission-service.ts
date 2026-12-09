import{AuthorizationError}from "../core/errors.js";import type{KoviContext}from "../core/types.js";
export interface PermissionRepository{hasPermission(workspaceId:string,userId:string,permission:string):Promise<boolean>}
export class PermissionService{constructor(private readonly repo:PermissionRepository){}async has(c:KoviContext,p:string){return this.repo.hasPermission(c.workspaceId,c.userId,p)}async assert(c:KoviContext,p:string){if(!(await this.has(c,p)))throw new AuthorizationError("Missing permission: "+p)}}
