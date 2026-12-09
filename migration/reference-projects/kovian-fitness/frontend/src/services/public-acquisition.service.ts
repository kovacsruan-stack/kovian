import api from './api'
export type PublicService={id:string;name:string;slug:string;description?:string|null;modality:string;location?:string|null;price?:number;currency?:string;billingPeriod?:string;capacity?:number|null}
export type PublicTrainerProfile={profile:{id:string;trainerId:string;slug:string;headline?:string|null;bio?:string|null;specialties?:string|null;professionalCity?:string|null;profilePhotoUrl?:string|null;coverPhotoUrl?:string|null;logoUrl?:string|null;primaryColor?:string|null;secondaryColor?:string|null;published:boolean};services:PublicService[]}
export type PublicLeadPayload={name:string;email:string;phone?:string;message?:string}
export const getPublicTrainerProfile=(slug:string)=>api.get<PublicTrainerProfile>('/commercial/public/trainers/'+encodeURIComponent(slug)).then(r=>r.data)
export const capturePublicLead=(slug:string,payload:PublicLeadPayload)=>api.post('/commercial/public/trainers/'+encodeURIComponent(slug)+'/leads',payload).then(r=>r.data)
export const getPublicQuote=(serviceId:string,coupon?:string,referral?:string)=>api.get('/commercial/public/services/'+serviceId+'/quote',{params:{coupon,referral}}).then(r=>r.data)
export const createPublicCheckoutIntent=(serviceId:string,payload:Record<string,unknown>)=>api.post('/commercial/public/services/'+serviceId+'/checkout-intents',payload).then(r=>r.data)
