import { useEffect, useRef, useState } from 'react'
import { FileText, Upload, Download, Trash2 } from 'lucide-react'
import { Button } from '../ui/button'
import { uploadStudentFile, getStudentFiles, getStudentFileDownloadUrl, deleteStudentFile, type StudentFile, type StudentFileCategory } from '../../services/student-files.service'
import toast from '../../utils/toast'

const categories:StudentFileCategory[]=['DOCUMENT','ASSESSMENT','MEDICAL','CONTRACT','OTHER']
export default function StudentFilesPanel({clientId,initialFiles=[]}:{clientId:string;initialFiles?:StudentFile[]}) {
 const [files,setFiles]=useState<StudentFile[]>(initialFiles)
 const [loading,setLoading]=useState(false)
 const [initialLoading,setInitialLoading]=useState(initialFiles.length===0)
 const input=useRef<HTMLInputElement>(null)
 const [category,setCategory]=useState<StudentFileCategory>('DOCUMENT')
 const refresh=async()=>{try{setFiles(await getStudentFiles(clientId))}catch(e){toast.error(e instanceof Error?e.message:'Não foi possível carregar os arquivos.')}finally{setInitialLoading(false)}}
 useEffect(()=>{void refresh()},[clientId])
 const upload=async(file?:File)=>{
  if(!file)return
  setLoading(true)
  try{await uploadStudentFile(clientId,file,category,file.name);toast.success('Arquivo enviado com sucesso.');await refresh()}
  catch(e){toast.error(e instanceof Error?e.message:'Não foi possível enviar o arquivo.')}
  finally{setLoading(false)}
 }
 return <div className="rounded-2xl border border-border bg-card p-5">
  <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
   <div><h2 className="text-lg font-semibold">Documentos e arquivos</h2><p className="text-sm text-muted-foreground">Arquivos privados do aluno armazenados no storage.</p></div>
   <div className="flex gap-2"><select value={category} onChange={e=>setCategory(e.target.value as StudentFileCategory)} className="h-10 rounded-xl border border-border bg-background px-3 text-sm">{categories.map(c=><option key={c} value={c}>{c}</option>)}</select><Button disabled={loading} onClick={()=>input.current?.click()}><Upload className="mr-2 h-4 w-4"/>{loading?'Enviando…':'Enviar arquivo'}</Button><input ref={input} type="file" className="hidden" onChange={e=>void upload(e.target.files?.[0])}/></div>
  </div>
  <div className="mt-4 space-y-2">{initialLoading?<div className="h-20 animate-pulse rounded-xl bg-muted"/>:files.length===0?<p className="rounded-xl bg-muted/40 p-4 text-sm text-muted-foreground">Nenhum arquivo cadastrado.</p>:files.map(file=><div key={file.id} className="flex items-center justify-between gap-3 rounded-xl border border-border p-3"><div className="flex min-w-0 items-center gap-3"><FileText className="h-5 w-5 shrink-0 text-emerald-600"/><div className="min-w-0"><p className="truncate text-sm font-medium">{file.title||file.id}</p><p className="text-xs text-muted-foreground">{file.category} · {new Date(file.createdDate).toLocaleDateString('pt-BR')}</p></div></div><div className="flex shrink-0 gap-1"><Button variant="ghost" size="sm" onClick={async()=>{try{window.open(await getStudentFileDownloadUrl(file.id),'_blank','noopener,noreferrer')}catch{toast.error('Não foi possível abrir o arquivo.')}}}><Download className="h-4 w-4"/></Button><Button variant="ghost" size="sm" onClick={async()=>{try{await deleteStudentFile(file.id);setFiles(v=>v.filter(x=>x.id!==file.id));toast.success('Arquivo removido.')}catch{toast.error('Não foi possível remover o arquivo.')}}}><Trash2 className="h-4 w-4"/></Button></div></div>)}</div>
 </div>
}
