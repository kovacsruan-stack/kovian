import api from './api'

export type FormQuestionType='TEXT'|'NUMBER'|'SCALE'|'SINGLE'|'MULTI'|'BOOLEAN'|'DATE'
export type FormQuestion={id:string;label:string;type:FormQuestionType;required:boolean;options?:string[]}
export type FormSection={id:string;title:string;questions:FormQuestion[]}
export type FormSchema={sections:FormSection[]}
export type FormSummary={id:string;title:string;description?:string;status:string;version:number;schema_json:string}
export type FormAssignmentSummary=FormSummary & {assignment_id:string;form_id:string}

export const listForms=()=>api.get<FormSummary[]>('/forms').then(r=>r.data)
export const createForm=(payload:{title:string;description:string;schemaJson:string})=>api.post<FormSummary>('/forms',payload).then(r=>r.data)
export const updateForm=(id:string,payload:{title:string;description:string;schemaJson:string})=>api.put<FormSummary>('/forms/'+id,payload).then(r=>r.data)
export const publishForm=(id:string)=>api.post<FormSummary>('/forms/'+id+'/publish').then(r=>r.data)
export const assignForm=(id:string,payload:{clientId:string;dueDate?:string})=>api.post('/forms/'+id+'/assign',payload).then(r=>r.data)
export const listAssignedForms=()=>api.get<FormAssignmentSummary[]>('/forms/assigned').then(r=>r.data)
export const submitForm=(id:string,payload:{assignmentId:string;answersJson:string})=>api.post('/forms/'+id+'/submissions',payload).then(r=>r.data)
