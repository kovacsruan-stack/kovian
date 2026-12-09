import api from './api'

export interface KnowledgeSearchResult {
  chunkId: string
  title: string
  content: string
  evidenceLevel?: string
  population?: string
  context?: string
  limitations?: string
  citation?: string
  sourceName?: string
  sourceType?: string
  authors?: string
  publicationYear?: number
  url?: string
  concepts?: string
  relevance?: number
}

export const searchKnowledge = async (params?: {q?:string;population?:string;goal?:string;sport?:string;condition?:string;limit?:number}) =>
  (await api.get<KnowledgeSearchResult[]>('/ai/knowledge/search',{params})).data
