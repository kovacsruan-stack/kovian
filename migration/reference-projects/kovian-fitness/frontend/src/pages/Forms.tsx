import { useEffect, useMemo, useState } from 'react'
import { ClipboardList, Plus, Save, Send, Trash2, ChevronDown } from 'lucide-react'
import { useAuthStore } from '../store/useAuthStore'
import { assignForm, createForm, listAssignedForms, listForms, publishForm, submitForm, updateForm, type FormQuestion, type FormQuestionType, type FormSchema, type FormSection, type FormAssignmentSummary } from '../services/forms.service'
import toast from '../utils/toast'

const TYPES: Array<{value:FormQuestionType;label:string}> = [
  {value:'TEXT',label:'Texto'},
  {value:'NUMBER',label:'Número'},
  {value:'SCALE',label:'Escala 1–5'},
  {value:'SINGLE',label:'Uma opção'},
  {value:'MULTI',label:'Múltiplas opções'},
  {value:'BOOLEAN',label:'Sim / Não'},
  {value:'DATE',label:'Data'},
]

const newQuestion=():FormQuestion=>({id:crypto.randomUUID(),label:'',type:'TEXT',required:false})
const newSection=():FormSection=>({id:crypto.randomUUID(),title:'Nova seção',questions:[newQuestion()]})
const emptySchema:FormSchema={sections:[{id:crypto.randomUUID(),title:'Seção principal',questions:[newQuestion()]}]}

type FormListItem={id:string;title:string;description?:string|null;status:string;version:number;schema_json:string}

export default function Forms(){
  const roles=useAuthStore(s=>s.roles)
  const isTrainer=roles.includes('TRAINER')||roles.includes('ADMIN')
  const [forms,setForms]=useState<FormListItem[]>([])
  const [assigned,setAssigned]=useState<FormAssignmentSummary[]>([])
  const [selected,setSelected]=useState<FormListItem|null>(null)
  const [title,setTitle]=useState('')
  const [description,setDescription]=useState('')
  const [schema,setSchema]=useState<FormSchema>(emptySchema)
  const [loading,setLoading]=useState(true)
  const [clientId,setClientId]=useState('')
  const [dueDate,setDueDate]=useState('')
  const [answers,setAnswers]=useState<Record<string,unknown>>({})

  const load=async()=>{
    setLoading(true)
    try{
      if(isTrainer)setForms(await listForms())
      else setAssigned(await listAssignedForms())
    }catch{toast.error('Não foi possível carregar os formulários.')}
    finally{setLoading(false)}
  }
  useEffect(()=>{void load()},[isTrainer])

  const resetEditor=()=>{setSelected(null);setTitle('');setDescription('');setSchema(emptySchema)}
  const edit=(form:FormListItem)=>{setSelected(form);setTitle(form.title);setDescription(form.description??'');try{setSchema(JSON.parse(form.schema_json))}catch{setSchema(emptySchema)}}
  const save=async()=>{
    if(!title.trim()||!schema.sections.some(s=>s.questions.some(q=>q.label.trim()))){toast.error('Informe o título e pelo menos uma pergunta.');return}
    const schemaJson=JSON.stringify(schema)
    try{
      if(selected) await updateForm(selected.id,{title,description,schemaJson})
      else await createForm({title,description,schemaJson})
      toast.success(selected?'Formulário atualizado':'Formulário criado')
      resetEditor();await load()
    }catch{toast.error('Não foi possível salvar o formulário.')}
  }
  const publish=async(id:string)=>{try{await publishForm(id);toast.success('Formulário publicado');await load()}catch{toast.error('Não foi possível publicar.')}}

  const updateSection=(sectionId:string,patch:Partial<FormSection>)=>setSchema(s=>({...s,sections:s.sections.map(x=>x.id===sectionId?{...x,...patch}:x)}))
  const updateQuestion=(sectionId:string,qid:string,patch:Partial<FormQuestion>)=>setSchema(s=>({...s,sections:s.sections.map(sec=>sec.id===sectionId?{...sec,questions:sec.questions.map(q=>q.id===qid?{...q,...patch}:q)}:sec)}))
  const removeQuestion=(sectionId:string,qid:string)=>setSchema(s=>({...s,sections:s.sections.map(sec=>sec.id===sectionId?{...sec,questions:sec.questions.filter(q=>q.id!==qid)}:sec).filter(sec=>sec.questions.length)}))
  const addQuestion=(sectionId:string)=>setSchema(s=>({...s,sections:s.sections.map(sec=>sec.id===sectionId?{...sec,questions:[...sec.questions,newQuestion()]}:sec)}))
  const addSection=()=>setSchema(s=>({...s,sections:[...s.sections,newSection()]}))

  if(!isTrainer)return <StudentForms assigned={assigned} answers={answers} setAnswers={setAnswers} onSubmit={async(form:FormAssignmentSummary)=>{try{await submitForm(form.form_id,{assignmentId:form.assignment_id,answersJson:JSON.stringify(answers)});toast.success('Formulário enviado');setAnswers({});await load()}catch{toast.error('Não foi possível enviar o formulário.')}}} loading={loading}/>

  return <div className="mx-auto max-w-7xl space-y-6">
    <header className="rounded-3xl bg-gradient-to-br from-emerald-600 to-teal-700 p-6 text-white shadow-soft-lg md:p-8">
      <div className="flex items-center gap-3"><div className="rounded-2xl bg-white/15 p-3"><ClipboardList className="h-7 w-7"/></div><div><p className="text-xs font-bold uppercase tracking-[0.16em] text-emerald-100">Avaliações e formulários</p><h1 className="mt-1 text-3xl font-bold">Form Builder</h1><p className="mt-2 max-w-2xl text-sm text-emerald-50">Crie anamneses, PAR-Q, check-ins, reavaliações e pesquisas usando o mesmo motor de formulários.</p></div></div>
    </header>
    <div className="grid gap-6 xl:grid-cols-[360px_1fr]">
      <section className="rounded-2xl border bg-card p-5 shadow-soft">
        <div className="flex items-center justify-between"><div><h2 className="font-bold">Meus formulários</h2><p className="text-xs text-muted-foreground">{forms.length} formulário(s)</p></div><button type="button" onClick={resetEditor} className="inline-flex items-center gap-2 rounded-xl bg-emerald-600 px-3 py-2 text-xs font-semibold text-white"><Plus className="h-4 w-4"/>Novo</button></div>
        <div className="mt-4 space-y-2">{loading?<p className="text-sm text-muted-foreground">Carregando...</p>:forms.length?forms.map(f=><button type="button" key={f.id} onClick={()=>edit(f)} className="w-full rounded-xl border p-3 text-left hover:border-emerald-300"><div className="flex items-center justify-between gap-2"><span className="font-semibold">{f.title}</span><span className="rounded-full bg-muted px-2 py-1 text-[10px] font-bold">{f.status}</span></div><p className="mt-1 text-xs text-muted-foreground">v{f.version}</p></button>):<p className="rounded-xl bg-muted/40 p-4 text-center text-sm text-muted-foreground">Nenhum formulário criado.</p>}</div>
      </section>
      <section className="rounded-2xl border bg-card p-5 shadow-soft">
        <div className="grid gap-3 md:grid-cols-2"><label className="text-xs font-semibold">Título<input className="mt-1 w-full rounded-xl border bg-background p-3 text-sm" value={title} onChange={e=>setTitle(e.target.value)} placeholder="Ex.: Anamnese inicial"/></label><label className="text-xs font-semibold">Descrição<input className="mt-1 w-full rounded-xl border bg-background p-3 text-sm" value={description} onChange={e=>setDescription(e.target.value)} placeholder="Objetivo do formulário"/></label></div>
        <div className="mt-6 space-y-4">
          {schema.sections.map((section)=><div key={section.id} className="rounded-2xl border border-emerald-100 bg-emerald-50/30 p-4">
            <div className="flex items-center gap-2"><input className="flex-1 rounded-xl border bg-background p-3 text-sm font-semibold" value={section.title} onChange={e=>updateSection(section.id,{title:e.target.value})}/>{schema.sections.length>1&&<button type="button" onClick={()=>setSchema(s=>({...s,sections:s.sections.filter(x=>x.id!==section.id)}))} className="rounded-xl border p-2 text-muted-foreground hover:text-red-600"><Trash2 className="h-4 w-4"/></button>}</div>
            <div className="mt-3 space-y-3">{section.questions.map((q,qi)=><div key={q.id} className="rounded-xl border bg-background p-4">
              <div className="grid gap-3 md:grid-cols-[1fr_180px_auto]"><input className="rounded-xl border p-3 text-sm" value={q.label} onChange={e=>updateQuestion(section.id,q.id,{label:e.target.value})} placeholder="Pergunta"/><select className="rounded-xl border p-3 text-sm" value={q.type} onChange={e=>updateQuestion(section.id,q.id,{type:e.target.value as FormQuestionType})}>{TYPES.map(t=><option key={t.value} value={t.value}>{t.label}</option>)}</select><label className="flex items-center gap-2 rounded-xl border px-3 text-xs"><input type="checkbox" checked={q.required} onChange={e=>updateQuestion(section.id,q.id,{required:e.target.checked})}/>Obrigatória</label></div>
              {(['SINGLE','MULTI'].includes(q.type))&&<OptionsEditor value={q.options??[]} onChange={options=>updateQuestion(section.id,q.id,{options})}/>}
              <div className="mt-3 flex justify-between"><span className="text-[11px] text-muted-foreground">Pergunta {qi+1}</span><button type="button" onClick={()=>removeQuestion(section.id,q.id)} className="text-xs font-semibold text-red-600">Excluir</button></div>
            </div>)}</div>
            <button type="button" onClick={()=>addQuestion(section.id)} className="mt-3 inline-flex items-center gap-2 rounded-xl border px-3 py-2 text-xs font-semibold"><Plus className="h-4 w-4"/>Pergunta</button>
          </div>)}
        </div>
        <div className="mt-4 flex flex-wrap gap-2"><button type="button" onClick={addSection} className="inline-flex items-center gap-2 rounded-xl border px-4 py-2.5 text-sm font-semibold"><Plus className="h-4 w-4"/>Seção</button><button type="button" onClick={()=>void save()} className="inline-flex items-center gap-2 rounded-xl bg-emerald-600 px-4 py-2.5 text-sm font-semibold text-white"><Save className="h-4 w-4"/>Salvar</button>{selected&&selected.status==='DRAFT'&&<button type="button" onClick={()=>void publish(selected.id)} className="inline-flex items-center gap-2 rounded-xl bg-slate-900 px-4 py-2.5 text-sm font-semibold text-white"><Send className="h-4 w-4"/>Publicar</button>}</div>
        {selected&&<div className="mt-6 rounded-2xl border bg-muted/30 p-4"><h3 className="font-semibold">Atribuir ao aluno</h3><p className="mt-1 text-xs text-muted-foreground">Use o ID interno do aluno e, opcionalmente, uma data limite.</p><div className="mt-3 grid gap-2 md:grid-cols-[1fr_180px_auto]"><input className="rounded-xl border bg-background p-3 text-sm" value={clientId} onChange={e=>setClientId(e.target.value)} placeholder="ID do aluno"/><input className="rounded-xl border bg-background p-3 text-sm" type="date" value={dueDate} onChange={e=>setDueDate(e.target.value)}/><button type="button" onClick={async()=>{if(!clientId.trim()){toast.error('Informe o ID do aluno');return}try{await assignForm(selected.id,{clientId:clientId.trim(),dueDate:dueDate||undefined});setClientId('');setDueDate('');toast.success('Formulário atribuído')}catch{toast.error('Não foi possível atribuir o formulário.')}}} className="rounded-xl bg-emerald-600 px-4 py-2 text-sm font-semibold text-white">Atribuir</button></div></div>}
      </section>
    </div>
  </div>
}

function OptionsEditor({value,onChange}:{value:string[];onChange:(v:string[])=>void}){
  return <div className="mt-3 rounded-xl bg-muted/40 p-3"><p className="text-xs font-semibold">Opções</p><div className="mt-2 space-y-2">{value.map((v,i)=><div key={i} className="flex gap-2"><input className="flex-1 rounded-lg border bg-background p-2 text-sm" value={v} onChange={e=>onChange(value.map((x,j)=>j===i?e.target.value:x))}/><button type="button" onClick={()=>onChange(value.filter((_,j)=>j!==i))} className="rounded-lg border px-3 text-xs">Remover</button></div>)}</div><button type="button" onClick={()=>onChange([...value,''])} className="mt-2 rounded-lg border px-3 py-2 text-xs font-semibold">Adicionar opção</button></div>
}

function StudentForms({assigned,answers,setAnswers,onSubmit,loading}:{assigned:FormAssignmentSummary[];answers:Record<string,unknown>;setAnswers:(v:Record<string,unknown>)=>void;onSubmit:(form:FormAssignmentSummary)=>Promise<void>;loading:boolean}){
  const [open,setOpen]=useState<string|null>(null)
  const current=useMemo(()=>assigned.find(f=>f.assignment_id===open),[assigned,open])
  if(loading)return <div className="p-8 text-sm text-muted-foreground">Carregando formulários...</div>
  return <div className="mx-auto max-w-4xl space-y-6"><header className="rounded-3xl bg-gradient-to-br from-emerald-600 to-teal-700 p-6 text-white"><p className="text-xs font-bold uppercase tracking-[0.16em] text-emerald-100">Minha rotina</p><h1 className="mt-1 text-3xl font-bold">Formulários</h1><p className="mt-2 text-sm text-emerald-50">Responda avaliações e check-ins enviados pelo seu treinador.</p></header>{!current&&assigned.map(f=><button key={f.assignment_id} type="button" onClick={()=>setOpen(f.assignment_id)} className="flex w-full items-center justify-between rounded-2xl border bg-card p-5 text-left shadow-soft"><div><p className="font-semibold">{f.title}</p><p className="mt-1 text-xs text-muted-foreground">{f.description||'Formulário pendente'}</p></div><ChevronDown className="h-5 w-5"/></button>)}{current&&<div className="rounded-2xl border bg-card p-5 shadow-soft"><div className="flex items-center justify-between"><div><h2 className="text-xl font-bold">{current.title}</h2><p className="text-sm text-muted-foreground">{current.description}</p></div><button type="button" onClick={()=>setOpen(null)} className="rounded-xl border px-3 py-2 text-xs">Voltar</button></div><div className="mt-6 space-y-5">{JSON.parse(current.schema_json).sections.map((section:FormSection)=><section key={section.id}><h3 className="mb-3 font-bold">{section.title}</h3><div className="space-y-4">{section.questions.map((q:FormQuestion)=><label key={q.id} className="block rounded-xl border p-4"><span className="text-sm font-semibold">{q.label}{q.required&&<span className="text-red-500"> *</span>}</span>{q.type==='TEXT'&&<input className="mt-2 w-full rounded-lg border p-2.5" value={String(answers[q.id]??'')} onChange={e=>setAnswers({...answers,[q.id]:e.target.value})}/>} {q.type==='NUMBER'&&<input type="number" className="mt-2 w-full rounded-lg border p-2.5" value={String(answers[q.id]??'')} onChange={e=>setAnswers({...answers,[q.id]:e.target.value})}/>} {q.type==='DATE'&&<input type="date" className="mt-2 w-full rounded-lg border p-2.5" value={String(answers[q.id]??'')} onChange={e=>setAnswers({...answers,[q.id]:e.target.value})}/>} {q.type==='BOOLEAN'&&<select className="mt-2 w-full rounded-lg border p-2.5" value={String(answers[q.id]??'')} onChange={e=>setAnswers({...answers,[q.id]:e.target.value})}><option value="">Selecione</option><option value="true">Sim</option><option value="false">Não</option></select>} {q.type==='SCALE'&&<input type="range" min="1" max="5" className="mt-3 w-full" value={Number(answers[q.id]??3)} onChange={e=>setAnswers({...answers,[q.id]:Number(e.target.value)})}/>} {['SINGLE','MULTI'].includes(q.type)&&<div className="mt-2 space-y-2">{(q.options??[]).map(o=><label key={o} className="flex items-center gap-2 text-sm"><input type={q.type==='MULTI'?'checkbox':'radio'} name={q.id} checked={q.type==='MULTI'?Array.isArray(answers[q.id])&&(answers[q.id] as string[]).includes(o):answers[q.id]===o} onChange={e=>setAnswers({...answers,[q.id]:q.type==='MULTI'?[...(Array.isArray(answers[q.id])?(answers[q.id] as string[]):[]).filter((x:string)=>x!==o),...(e.target.checked?[o]:[])]:o})}/>{o}</label>)}</div>}</label>)}</div></section>)}</div><button type="button" onClick={()=>void onSubmit(current)} className="mt-6 inline-flex items-center gap-2 rounded-xl bg-emerald-600 px-4 py-2.5 text-sm font-semibold text-white"><Send className="h-4 w-4"/>Enviar formulário</button></div>}</div>
}
