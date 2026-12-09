import type { SupabaseClient } from "@supabase/supabase-js";
import { AuthorizationError, ValidationError } from "../../core/errors.js";
import type { KoviContext } from "../../core/types.js";
import type { GitHubClient } from "../../infrastructure/github/github-client.js";

export type WorktreeState="REQUESTED"|"PROVISIONING"|"READY"|"DIRTY"|"FAILED"|"DESTROYED";

export class ProjectWorktreeService{
  constructor(private readonly db:SupabaseClient,private readonly github?:GitHubClient){}
  private async member(c:KoviContext,write=false){
    const{data,error}=await this.db.schema("kovi").from("workspace_members").select("role").eq("workspace_id",c.workspaceId).eq("user_id",c.userId);
    if(error)throw new Error("Unable to load worktree permissions: "+error.message);
    const roles=(data??[]).map(x=>String(x.role));
    if(!roles.length)throw new AuthorizationError("Workspace membership required.");
    if(write&&!roles.some(r=>["owner","admin","manager"].includes(r)))throw new AuthorizationError("Worktree management requires owner, admin or manager access.");
  }
  async provision(c:KoviContext,input:{projectId:string;repositoryId?:string;branchName:string;baseCommitSha:string;path:string;environment:"DEVELOPMENT"|"PREVIEW"|"STAGING"}){
    await this.member(c,true);
    if(!input.branchName.trim()||!input.baseCommitSha.trim()||!input.path.trim())throw new ValidationError("Branch, base commit and worktree path are required.");
    const{data:project,error}=await this.db.schema("kovi").from("projects").select("id").eq("id",input.projectId).eq("workspace_id",c.workspaceId).maybeSingle();
    if(error)throw new Error("Unable to validate project: "+error.message);
    if(!project)throw new ValidationError("Project not found.");
    const{data,error:writeError}=await this.db.schema("kovi").from("project_workspaces").upsert({
      project_id:input.projectId,workspace_id:c.workspaceId,repository_id:input.repositoryId??null,repository:input.repositoryId??null,environment_name:input.environment,
      branch:input.branchName,branch_name:input.branchName,base_commit_sha:input.baseCommitSha,path:input.path,worktree_path:input.path,state:"READY",metadata:{provisionedBy:c.userId},updated_at:new Date().toISOString()
    },{onConflict:"project_id,environment_name"}).select("*").single();
    if(writeError)throw new Error("Unable to persist project worktree: "+writeError.message);
    return data;
  }
  async provisionGitHub(c:KoviContext,input:{projectId:string;repository:string;branchName:string;baseRef:string;path:string;environment:"DEVELOPMENT"|"PREVIEW"|"STAGING"}){
    await this.member(c,true);
    if(!this.github)throw new ValidationError("GitHub integration is not configured.");
    if(!/^([A-Za-z0-9._-]+)(\/[A-Za-z0-9._-]+)$/.test(input.repository))throw new ValidationError("Repository must use owner/name.");
    if(!/^([A-Za-z0-9._\/-]){1,200}$/.test(input.branchName)||input.branchName.includes(".."))throw new ValidationError("Invalid branch name.");
    if(!input.path.startsWith("/workspace/")||input.path.includes(".."))throw new ValidationError("Worktree path must remain inside /workspace.");
    const project=await this.db.schema("kovi").from("projects").select("id").eq("id",input.projectId).eq("workspace_id",c.workspaceId).maybeSingle();
    if(project.error)throw new Error("Unable to validate project: "+project.error.message);
    if(!project.data)throw new ValidationError("Project not found.");
    const repo=await this.github.getRepository(input.repository);
    const baseRef=input.baseRef||repo.defaultBranch;
    const branch=await this.github.createBranch(input.repository,input.branchName,baseRef);
    const {data,error}=await this.db.schema("kovi").from("project_workspaces").upsert({project_id:input.projectId,workspace_id:c.workspaceId,repository_id:input.repository,repository:input.repository,environment_name:input.environment,branch:input.branchName,branch_name:input.branchName,base_commit_sha:branch.sha,path:input.path,worktree_path:input.path,state:"READY",metadata:{provisionedBy:c.userId,provider:"github",baseRef},updated_at:new Date().toISOString()},{onConflict:"project_id,environment_name"}).select("*").single();
    if(error)throw new Error("Unable to persist GitHub worktree: "+error.message);
    return data;
  }

  async list(c:KoviContext,projectId:string){
    await this.member(c);
    const{data,error}=await this.db.schema("kovi").from("project_workspaces").select("*").eq("project_id",projectId).eq("workspace_id",c.workspaceId).order("created_at",{ascending:false});
    if(error)throw new Error("Unable to list project worktrees: "+error.message);
    return data??[];
  }
}
