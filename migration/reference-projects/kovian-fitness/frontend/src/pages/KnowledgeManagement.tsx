import { useState } from 'react'
import { Search, BookOpen, Loader2 } from 'lucide-react'
import { Card, CardContent, CardHeader, CardTitle } from '../components/ui/card'
import api from '../services/api'

type KnowledgeItem={chunkId:string;title:string;content:string;evidenceLevel?:string;sourceName?:string;sourceType?:string;authors?:string;publicationYear?:number;citation?:string;concepts?:string;limitations?:string;relevance?:number}

const KnowledgeManagement=()=>{
 const [q,setQ]=useState('')
 const [population,setPopulation]=useState('')
 const [goal,setGoal]=useState('')
 const [condition,setCondition]=useState('')
 const [results,setResults]=useState<KnowledgeItem[]>([])
 const [loading,setLoading]=useState(false)
 const search=async()=>{setLoading(true);try{const r=await api.get<KnowledgeItem[]>('/ai/knowledge/search',{params:{q:q||undefined,population:population||undefined,goal:goal||undefined,condition:condition||undefined,limit:12}});setResults(r.data)}finally{setLoading(false)}}
 return <div className="space-y-6">
  <div className="flex items-start gap-3"><div className="rounded-2xl bg-primary/10 p-3"><BookOpen className="h-6 w-6 text-primary"/></div><div><h1 className="text-2xl font-bold">Base de conhecimento</h1><p className="text-sm text-muted-foreground">Pesquise evidências e referências cadastradas para orientar a IA.</p></div></div>
  <Card><CardHeader><CardTitle>Pesquisa contextual</CardTitle></CardHeader><CardContent className="grid gap-3 md:grid-cols-2 lg:grid-cols-4">
   <input value={q} onChange={e=>setQ(e.target.value)} onKeyDown={e=>{if(e.key==='Enter')void search()}} placeholder="Tema, conceito ou palavra-chave" className="rounded-xl border bg-background px-3 py-2 text-sm lg:col-span-2"/>
   <input value={population} onChange={e=>setPopulation(e.target.value)} placeholder="População" className="rounded-xl border bg-background px-3 py-2 text-sm"/>
   <input value={goal} onChange={e=>setGoal(e.target.value)} placeholder="Objetivo" className="rounded-xl border bg-background px-3 py-2 text-sm"/>
   <input value={condition} onChange={e=>setCondition(e.target.value)} placeholder="Condição/contexto" className="rounded-xl border bg-background px-3 py-2 text-sm"/>
   <button type="button" onClick={()=>void search()} disabled={loading} className="inline-flex items-center justify-center gap-2 rounded-xl bg-primary px-4 py-2 text-sm font-semibold text-primary-foreground disabled:opacity-60">{loading?<Loader2 className="h-4 w-4 animate-spin"/>:<Search className="h-4 w-4"/>}Pesquisar</button>
  </CardContent></Card>
  <div className="space-y-3">{results.map(r=><Card key={r.chunkId}><CardContent className="p-5"><div className="flex flex-wrap items-center justify-between gap-2"><h2 className="font-semibold">{r.title}</h2>{r.evidenceLevel&&<span className="rounded-full bg-muted px-2 py-1 text-[11px] font-semibold">{r.evidenceLevel}</span>}</div><p className="mt-2 text-sm text-muted-foreground">{r.sourceName}{r.publicationYear?' · '+r.publicationYear:''}{r.authors?' · '+r.authors:''}</p><p className="mt-3 text-sm leading-6">{r.content}</p>{r.concepts&&<p className="mt-3 text-xs text-muted-foreground">Conceitos: {r.concepts}</p>}{r.limitations&&<p className="mt-2 text-xs text-muted-foreground">Limitações: {r.limitations}</p>}{r.citation&&<p className="mt-3 border-t pt-3 text-xs">Fonte: {r.citation}</p>}</CardContent></Card>)}</div>
 </div>
}
export default KnowledgeManagement
