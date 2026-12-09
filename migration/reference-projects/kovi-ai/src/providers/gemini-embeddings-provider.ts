import type{EmbeddingProvider}from"../application/rag/rag-service.js";
type GeminiEmbeddingResponse={embeddings?:Array<{values?:number[]}>};
export class GeminiEmbeddingsProvider implements EmbeddingProvider{
 constructor(private readonly apiKey:string,private readonly model="gemini-embedding-2",private readonly dimensions=1536){}
 async embed(input:string){const r=await fetch(`https://generativelanguage.googleapis.com/v1beta/models/${this.model}:embedContent`,{method:"POST",headers:{"content-type":"application/json","x-goog-api-key":this.apiKey},body:JSON.stringify({model:`models/${this.model}`,content:{parts:[{text:input}]},output_dimensionality:this.dimensions})});if(!r.ok)throw new Error("Gemini embedding request failed ("+r.status+"): "+(await r.text()).slice(0,500));const d=await r.json() as GeminiEmbeddingResponse;const v=d.embeddings?.[0]?.values;if(!v||v.length!==this.dimensions)throw new Error("Gemini returned an invalid embedding.");return v}
}