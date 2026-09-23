# KOVI Deployment Engine

## Target providers

- Vercel for supported frontend/web deployments
- Railway for supported backend/worker/database deployments

## Deployment lifecycle

```
commit
 -> build
 -> test
 -> preview
 -> smoke test
 -> promote
 -> production verification
```

## Safety

Production promotion requires successful quality gates and explicit deployment evidence.

Deployment failures must not trigger infinite retries.

Rollback metadata must be retained for every production promotion.
