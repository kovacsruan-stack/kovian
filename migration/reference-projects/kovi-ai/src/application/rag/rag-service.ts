import type {SupabaseClient} from "@supabase/supabase-js";import type {KoviContext} from "../../core/types.js";
export interface EmbeddingProvider{embed(input:string):Promise<number[]>}
export class RagService{
 constructor(private readonly db:SupabaseClient,private readonly embeddings:EmbeddingProvider,private readonly embeddingModel?:string){}
 async embed(query:string){return this.embeddings.embed(query)}
 async search(context:KoviContext,query:string,threshold=0.72,limit=8){return this.searchWithEmbedding(context,await this.embed(query),threshold,limit)}
 async searchWithEmbedding(context:KoviContext,embedding:number[],threshold=0.72,limit=8){const{data,error}=await this.db.schema("kovi").rpc("match_knowledge_chunks",{p_workspace_id:context.workspaceId,p_query_embedding:embedding,p_match_threshold:Math.min(Math.max(threshold,0),1),p_match_count:Math.min(Math.max(limit,1),20),p_embedding_model:this.embeddingModel??null});if(error)throw new Error("Knowledge search failed: "+error.message);return data??[]}
}
