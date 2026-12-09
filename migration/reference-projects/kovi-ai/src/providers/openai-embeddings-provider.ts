import type { EmbeddingProvider } from "../application/rag/rag-service.js";

type EmbeddingResponse={data:Array<{embedding:number[]}>};

export class OpenAIEmbeddingsProvider implements EmbeddingProvider {
  constructor(private readonly apiKey:string, private readonly model="text-embedding-3-small", private readonly baseUrl="https://api.openai.com/v1/embeddings") {}
  async embed(input:string):Promise<number[]> {
    const response=await fetch(this.baseUrl,{method:"POST",headers:{"content-type":"application/json",authorization:`Bearer ${this.apiKey}`},body:JSON.stringify({model:this.model,input})});
    if(!response.ok){const text=await response.text();throw new Error(`OpenAI embedding request failed (${response.status}): ${text.slice(0,500)}`);}
    const payload=await response.json() as EmbeddingResponse;
    const embedding=payload.data[0]?.embedding;
    if(!embedding)throw new Error("OpenAI returned no embedding.");
    return embedding;
  }
}
