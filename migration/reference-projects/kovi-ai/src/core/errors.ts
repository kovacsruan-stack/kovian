export class KoviError extends Error{constructor(public readonly code:string,public readonly statusCode:number,message:string){super(message);this.name="KoviError"}}
export class AuthenticationError extends KoviError{constructor(m="Authentication required."){super("AUTHENTICATION_ERROR",401,m)}}
export class AuthorizationError extends KoviError{constructor(m="Permission denied."){super("AUTHORIZATION_ERROR",403,m)}}
export class ValidationError extends KoviError{constructor(m="Invalid request."){super("VALIDATION_ERROR",400,m)}}
export class ConflictError extends KoviError{constructor(m="Request conflicts with an existing operation."){super("CONFLICT",409,m)}}
export class RateLimitError extends KoviError{constructor(public readonly resetAt:string,m="Rate limit exceeded."){super("RATE_LIMIT_EXCEEDED",429,m)}}
export class ConfirmationRequiredError extends KoviError{constructor(public readonly confirmationId:string,public readonly expiresAt:string){super("CONFIRMATION_REQUIRED",409,"Explicit confirmation is required.")}}
