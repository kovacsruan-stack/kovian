import type{KoviEnv}from"./env.js";
export type ProviderName="openrouter"|"gemini"|"groq"|"local"|"openai";
const allowed=new Set<ProviderName>(["openrouter","gemini","groq","local","openai"]);
export function parseProviderOrder(value:string):ProviderName[]{const names=value.split(",").map(v=>v.trim()).filter(Boolean) as ProviderName[];const unique=[...new Set(names)];for(const name of unique)if(!allowed.has(name))throw new Error("Unknown provider in KOVI_PROVIDER_ORDER: "+name);return unique}
export function selectProviderNames(env:KoviEnv):ProviderName[]{if(env.KOVI_PROVIDER==="mock")return [];if(env.KOVI_PROVIDER!=="auto")return env.KOVI_FREE_ONLY&&env.KOVI_PROVIDER==="openai"?[]:[env.KOVI_PROVIDER];return parseProviderOrder(env.KOVI_PROVIDER_ORDER).filter(name=>!(env.KOVI_FREE_ONLY&&name==="openai"))}
