import type{SupabaseClient}from"@supabase/supabase-js";import type{KoviContext}from"../../core/types.js";
import{AuthorizationError}from"../../core/errors.js";import type{EmbeddingProvider}from"./rag-service.js";
export interface KnowledgeDocumentInput{name:string;content:string;mimeType?:string;metadata?:Record<string,unknown>}
const MAX_CHUNKS = 600;

const WRITE_ROLES=new Set(["owner","admin","manager","trainer"]);

export class KnowledgeIngestionService{
 constructor(private readonly db:SupabaseClient,private readonly embeddings:EmbeddingProvider,private readonly embeddingModel:string,private readonly embeddingDimensions:number){}
 chunk(content:string,size=1800,overlap=250){const normalized=content.replace(/\r\n/g,"\n").replace(/[ \t]+/g," ").trim();if(!normalized)return[];const out:string[]=[];let start=0;while(start<normalized.length){const end=Math.min(start+size,normalized.length);const chunk=normalized.slice(start,end).trim();if(chunk)out.push(chunk);if(end>=normalized.length)break;start=Math.max(start+1,end-overlap)}return out}
 async ingest(context:KoviContext,input:KnowledgeDocumentInput){if(input.content.length>1000000)throw new Error("Document exceeds 1 MB.");const chunks=this.chunk(input.content);if(!chunks.length)throw new Error("Document is empty.");
  const{data:doc,error:de}=await this.db.schema("kovi").from("knowledge_documents").insert({workspace_id:context.workspaceId,owner_user_id:context.userId,name:input.name.slice(0,255),mime_type:(input.mimeType??"text/plain").slice(0,120),storage_path:null,status:"processing",embedding_model:this.embeddingModel,embedding_dimensions:this.embeddingDimensions,metadata:input.metadata??{}}).select("id").single();if(de)throw new Error("Unable to create knowledge document: "+de.message);
  const rows=[];for(let i=0;i<chunks.length;i++){const embedding=await this.embeddings.embed(chunks[i]!);rows.push({document_id:doc.id,chunk_index:i,content:chunks[i],embedding,metadata:{source:"ingestion",document_name:input.name.slice(0,255),chunk_index:i,embedding_model:this.embeddingModel,embedding_dimensions:this.embeddingDimensions}})}
  const{error:ce}=await this.db.schema("kovi").from("knowledge_chunks").insert(rows);if(ce){await this.db.schema("kovi").from("knowledge_documents").update({status:"failed"}).eq("id",doc.id);throw new Error("Unable to create knowledge chunks: "+ce.message)}
  await this.db.schema("kovi").from("knowledge_documents").update({status:"ready"}).eq("id",doc.id);return{id:doc.id,chunks:chunks.length};
 }
}
