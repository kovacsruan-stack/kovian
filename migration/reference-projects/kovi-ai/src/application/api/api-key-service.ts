import{generateKoviApiKey,hashKoviApiKey,getKoviApiKeyPrefix}from"./api-key-crypto.js";
import type{SupabaseClient}from"@supabase/supabase-js";
import{AuthorizationError,ConflictError,ValidationError}from"../../core/errors.js";
export const KOVI_API_SCOPES=["chat:write","knowledge:read","knowledge:write","observability:read","actions:execute","tools:execute","dev:read","dev:write"] as const;
export type KoviApiScope=typeof KOVI_API_SCOPES[number];
export interface ApiKeyRecord{id:string;workspaceId:string;userId:string;name:string;prefix:string;scopes:KoviApiScope[];expiresAt:string|null;revokedAt:string|null;rotatedFromId:string|null;lastUsedAt:string|null;createdAt:string}
export interface CreatedApiKey{key:string;record:ApiKeyRecord}
export class ApiKeyService{
 constructor(private readonly db:SupabaseClient){}
 private hash(key:string){return hashKoviApiKey(key)}
 private serialize(row:any):ApiKeyRecord{return{id:row.id as string,workspaceId:row.workspace_id as string,userId:row.user_id as string,name:row.name as string,prefix:row.prefix as string,scopes:(row.scopes??[]) as KoviApiScope[],expiresAt:(row.expires_at as string|null)??null,revokedAt:(row.revoked_at as string|null)??null,rotatedFromId:(row.rotated_from_id as string|null)??null,lastUsedAt:(row.last_used_at as string|null)??null,createdAt:row.created_at as string}}
 private validateScopes(scopes:string[]){const invalid=scopes.filter(s=>!(KOVI_API_SCOPES as readonly string[]).includes(s));if(invalid.length)throw new ValidationError(`Unknown API scopes: ${invalid.join(", ")}`);return [...new Set(scopes)] as KoviApiScope[]}
 private async requireAdmin(workspaceId:string,userId:string){const{data,error}=await this.db.schema("kovi").from("workspace_members").select("role").eq("workspace_id",workspaceId).eq("user_id",userId);if(error)throw new Error("Unable to verify workspace membership: "+error.message);if(!(data??[]).some(r=>r.role==="owner"||r.role==="admin"))throw new AuthorizationError("API key management requires owner or admin access.")}
 async create(input:{workspaceId:string,userId:string;name:string;scopes:string[];expiresAt?:string|null}):Promise<CreatedApiKey>{await this.requireAdmin(input.workspaceId,input.userId);const name=input.name.trim();if(!name)throw new ValidationError("API key name is required.");const scopes=this.validateScopes(input.scopes);const expiresAt=input.expiresAt??null;if(expiresAt&&Number.isNaN(Date.parse(expiresAt)))throw new ValidationError("Invalid API key expiration.");if(expiresAt&&Date.parse(expiresAt)<=Date.now())throw new ValidationError("API key expiration must be in the future.");const key=generateKoviApiKey();const prefix=getKoviApiKeyPrefix(key);const{data,error}=await this.db.schema("kovi").from("api_keys").insert({workspace_id:input.workspaceId,user_id:input.userId,name,prefix,key_hash:this.hash(key),scopes,expires_at:expiresAt}).select("*").single();if(error){if(error.code==="23505")throw new ConflictError("Unable to create a unique API key.");throw new Error("Unable to create API key: "+error.message)}return{key,record:this.serialize(data)}}
 async list(workspaceId:string,userId:string){await this.requireAdmin(workspaceId,userId);const{data,error}=await this.db.schema("kovi").from("api_keys").select("*").eq("workspace_id",workspaceId).order("created_at",{ascending:false});if(error)throw new Error("Unable to list API keys: "+error.message);return(data??[]).map(r=>this.serialize(r))}
 async revoke(workspaceId:string,userId:string,id:string){await this.requireAdmin(workspaceId,userId);const{data,error}=await this.db.schema("kovi").from("api_keys").update({revoked_at:new Date().toISOString()}).eq("id",id).eq("workspace_id",workspaceId).is("revoked_at",null).select("*").maybeSingle();if(error)throw new Error("Unable to revoke API key: "+error.message);if(!data)throw new ValidationError("API key not found or already revoked.");return this.serialize(data)}
 async rotate(workspaceId:string,userId:string,id:string):Promise<CreatedApiKey>{await this.requireAdmin(workspaceId,userId);const{data:old,error:oe}=await this.db.schema("kovi").from("api_keys").select("*").eq("id",id).eq("workspace_id",workspaceId).is("revoked_at",null).maybeSingle();if(oe)throw new Error("Unable to load API key: "+oe.message);if(!old)throw new ValidationError("API key not found or already revoked.");const created=await this.create({workspaceId,userId,name:`${old.name} (rotated)`,scopes:old.scopes as string[],expiresAt:old.expires_at as string|null});const{data:revoked,error:revokeError}=await this.db.schema("kovi").from("api_keys").update({revoked_at:new Date().toISOString()}).eq("id",id).eq("workspace_id",workspaceId).is("revoked_at",null).select("id").maybeSingle();if(revokeError||!revoked){await this.db.schema("kovi").from("api_keys").update({revoked_at:new Date().toISOString()}).eq("id",created.record.id).eq("workspace_id",workspaceId).is("revoked_at",null);throw new Error(revokeError?"Unable to revoke the rotated API key: "+revokeError.message:"API key was already revoked or changed during rotation.")}const{error:linkError}=await this.db.schema("kovi").from("api_keys").update({rotated_from_id:id}).eq("id",created.record.id).eq("workspace_id",workspaceId);if(linkError)console.error(JSON.stringify({service:"kovi-ai",event:"api_key_rotation_link_error",apiKeyId:created.record.id,error:linkError.message}));return{...created,record:{...created.record,rotatedFromId:id}}}
 async authenticate(rawKey:string){
  if(!rawKey.startsWith("kovi_live_"))return null;
  const hash=this.hash(rawKey);
  const{data,error}=await this.db.schema("kovi").from("api_keys").select("*").eq("key_hash",hash).is("revoked_at",null).maybeSingle();
  if(error)throw new Error("Unable to authenticate API key: "+error.message);
  if(!data)return null;
  if(data.expires_at&&Date.parse(data.expires_at)<=Date.now())return null;

  // API keys must stop working when their owning user loses workspace membership.
  const{data:membership,error:membershipError}=await this.db.schema("kovi").from("workspace_members")
    .select("workspace_id").eq("workspace_id",data.workspace_id).eq("user_id",data.user_id).maybeSingle();
  if(membershipError)throw new Error("Unable to verify API key workspace membership: "+membershipError.message);
  if(!membership)return null;

  // Usage telemetry is best-effort and must never create an unhandled rejection
  // or turn a valid authentication into a failed request.
  void this.db.schema("kovi").from("api_keys").update({last_used_at:new Date().toISOString()})
    .eq("id",data.id).then(({error:usageError})=>{
      if(usageError)console.error(JSON.stringify({service:"kovi-ai",event:"api_key_last_used_update_failed",apiKeyId:data.id}));
    });
  return{record:this.serialize(data)}
 }
}