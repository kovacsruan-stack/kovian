export interface StructuredOutputModel{generateStructured<T>(input:{system:string;messages:string[];schema:Record<string,unknown>}):Promise<T>}
