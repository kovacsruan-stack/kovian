# KOVI AI Local Runtime

Este é o ambiente local oficial de teste do KOVI AI antes de qualquer deploy externo.

## Pré-requisitos

- Node.js 24+
- Docker Desktop em execução
- `.env.local` configurado

## Primeiro uso

```powershell
Copy-Item .env.example .env.local
notepad .env.local
.scripts\start-local.ps1 -Build
```

Depois abra:

`http://localhost:3003/app/`

Health check:

`http://localhost:3003/health`

## Credenciais mínimas

`SUPABASE_URL` e `SUPABASE_SERVICE_ROLE_KEY` são necessários porque o runtime usa o Supabase como persistência principal.

Para conversar com um modelo, configure um dos provedores suportados. Para habilitar a evolução via GitHub, configure `KOVI_GITHUB_TOKEN` e mantenha `KOVI_GITHUB_ALLOWED_REPOSITORIES` restrito aos repositórios do ecossistema.

Não versionar `.env.local`.

## Ciclo local esperado

```text
Browser
  -> KOVI API local
  -> KOVI Assistant / KOVI DEV
  -> Supabase
  -> GitHub
  -> branch/worktree
  -> testes
  -> evidências
  -> aprovação
```

O modo local permite `KOVI_DEV_ALLOW_LOCAL_EXECUTION=true` para testes controlados. Isso não deve ser transportado para produção.
