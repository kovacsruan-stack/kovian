import{randomBytes,createHash}from"node:crypto";
export function generateKoviApiKey(){return`kovi_live_${randomBytes(32).toString("base64url")}`}
export function hashKoviApiKey(key:string){return createHash("sha256").update(key).digest("hex")}
export function getKoviApiKeyPrefix(key:string){return key.slice(0,16)}
