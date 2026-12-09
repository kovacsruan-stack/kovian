# Repository Root File Catalog

| File | Purpose |
|---|---|
| `.dockerignore` | Docker build-context exclusions. |
| `.env.example` | Environment-variable template with fictitious placeholders. |
| `.gitignore` | Local and temporary files ignored by Git. |
| `AGENTS.md` | Instructions for contributors and agents. |
| `Dockerfile` | Builds the application image defined at the repository root. |
| `ECOSYSTEM_TARGET_ARCHITECTURE.md` | Target ecosystem architecture and boundaries. |
| `PROJECT_EVOLUTION.md` | Narrative history; verify dates and evidence before reusing status claims. |
| `README.md` | Main introduction and entry point. |
| `README.pt-BR.md` | Brazilian Portuguese introduction. |
| `README.en.md` | English introduction. |
| `SECURITY.md` | Security reporting policy and guidance. |
| `TEAM_RK_REFERENCE_MATRIX.md` | Team RK project reference matrix. |
| `cloudrun-service.yaml` | Declarative Cloud Run service configuration. |
| `index.html` | Vite frontend HTML entry document. |
| `metadata.json` | Auxiliary project metadata. |
| `package.json` | npm scripts, dependencies, and metadata. |
| `package-lock.json` | Resolved npm dependency tree. |
| `render.yaml` | Render service/infrastructure blueprint. |
| `tsconfig.json` | TypeScript compiler configuration. |
| `vercel.json` | Vercel build/routing configuration. |
| `vite.config.ts` | Vite server and build configuration. |

Keep real values out of `.env.example`; never commit tokens, certificates, dumps, or backups; do not hand-edit lockfiles to bypass installation failures; review variables, ports, build context, and destination before deployment changes.
