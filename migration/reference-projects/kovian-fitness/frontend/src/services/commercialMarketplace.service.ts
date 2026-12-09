import api from "./api"

export type CommercialService={id:string;name:string;slug:string;description?:string|null;modality:string;location?:string|null;price:number;currency:string;billingPeriod:string;capacity?:number|null;availability?:unknown;active?:boolean}
export type CommercialProfile={profile:Record<string,unknown>;services:CommercialService[]}
export type CommercialQuote={serviceId:string;originalAmount:number;discountAmount:number;finalAmount:number;currency:string;couponId:string;referralId:string}
export const getCommercialPublicProfile=(slug:string)=>api.get<CommercialProfile>("/commercial/public/trainers/"+encodeURIComponent(slug)).then(r=>r.data)
export const captureCommercialLead=(slug:string,payload:Record<string,unknown>)=>api.post("/commercial/public/trainers/"+encodeURIComponent(slug)+"/leads",payload).then(r=>r.data)
export const getCommercialQuote=(serviceId:string,coupon?:string,referral?:string)=>api.get<CommercialQuote>("/commercial/public/services/"+serviceId+"/quote",{params:{coupon,referral}}).then(r=>r.data)
export const createCheckoutIntent=(serviceId:string,payload:Record<string,unknown>)=>api.post("/commercial/public/services/"+serviceId+"/checkout-intents",payload).then(r=>r.data)
export const getCommercialServices=()=>api.get<{services:CommercialService[]}>("/commercial/services").then(r=>r.data)
export const createCommercialService=(payload:Record<string,unknown>)=>api.post("/commercial/services",payload).then(r=>r.data)
export const getCommercialLeads=()=>api.get<{leads:Record<string,unknown>[]}>("/commercial/leads").then(r=>r.data)
export const updateCommercialLeadStage=(leadId:string,value:string)=>api.patch("/commercial/leads/"+leadId+"/stage",undefined,{params:{value}}).then(r=>r.data)
export const createCommercialCoupon=(payload:Record<string,unknown>)=>api.post("/commercial/coupons",payload).then(r=>r.data)
export const getCommercialMetrics=(days=30)=>api.get("/commercial/metrics",{params:{days}}).then(r=>r.data)
