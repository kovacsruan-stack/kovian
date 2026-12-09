import api from './api'
export type DigitalProduct={id:string;name:string;description?:string|null;productType:string;price:number;active:boolean}
export type Course={id:string;title:string;description?:string|null;published:boolean;product_id?:string|null;product_name?:string|null;lesson_count?:number}
export async function getContentDashboard(){const {data}=await api.get('/content-management/dashboard');return data as {products:DigitalProduct[];courses:Course[]}}
export async function createDigitalProduct(payload:Record<string,unknown>){const {data}=await api.post('/content-management/products',payload);return data as DigitalProduct}
export async function createCourse(payload:Record<string,unknown>){const {data}=await api.post('/content-management/courses',payload);return data as Course}
export async function createLesson(courseId:string,payload:Record<string,unknown>){const {data}=await api.post('/content-management/courses/'+courseId+'/lessons',payload);return data}
export async function publishCourse(id:string,published:boolean){const {data}=await api.patch('/content-management/courses/'+id+'/publish',null,{params:{published}});return data as Course}
export async function publishLesson(id:string,published:boolean){const {data}=await api.patch('/content-management/lessons/'+id+'/publish',null,{params:{published}});return data}
export async function getLearningCatalog(){const {data}=await api.get('/learning/catalog');return data as Array<Record<string,unknown>>}
export async function getMyLearning(){const {data}=await api.get('/learning/me');return data as Array<Record<string,unknown>>}
export async function getLearningCourse(id:string){const {data}=await api.get('/learning/courses/'+id);return data as Record<string,unknown>}
export async function completeLesson(id:string){const {data}=await api.post('/learning/lessons/'+id+'/complete');return data}
