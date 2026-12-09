# Online QA Standard

GitHub main is the code source of truth and the hosted Railway deployment is the runtime source of truth.

## Order
1. Inspect code and deployment state.
2. Check Railway health, HTTP and logs.
3. Fix the smallest safe root cause.
4. Let the affected service redeploy.
5. Re-check the published endpoint.
6. Use Opera only when browser behavior requires it, and batch checks.

## Resource controls
Vercel and Opera are treated as limited resources. Avoid blind deployments, repeated reloads and redundant browser sessions. Railway watch patterns should prevent documentation/frontend-only changes from redeploying the backend.

## Current infrastructure prerequisite
The backend requires its production PostgreSQL and Redis configuration. A successful container build is not evidence of application readiness when those dependencies are unavailable.

## Security
Do not commit secrets, .env files, credentials or destructive infrastructure changes.
