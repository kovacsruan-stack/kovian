# Online QA Standard

## Source of truth
GitHub main is the implementation source of truth. Published Railway/Vercel state is the runtime source of truth.

## Validation order
1. Inspect GitHub diff and current deployment state.
2. Check hosted healthchecks, HTTP responses and runtime/build logs.
3. Diagnose the exact failure before editing.
4. Publish only the affected service.
5. Re-check the affected online path.
6. Use Opera only for browser-specific behavior that HTTP/log/code checks cannot prove.

## Resource policy
- Vercel is a limited deployment resource; batch fixes and avoid blind redeploys.
- Opera is a limited browser-QA resource; reuse an existing session and batch multiple browser checks.
- Railway watch patterns should prevent unrelated repository changes from redeploying services.
- Local builds are auxiliary evidence and never replace online validation.

## Security
Never commit secrets or .env files. Never delete databases, volumes, services or persistent data during QA.
