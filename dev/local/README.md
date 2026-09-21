# KOVIAN local workspace

Expected GitHub Desktop layout:

```text
D:\GitHub\
  kovian\
  kovi-ai\
  kovian-fitness\
  kovian-finance\
```

The KOVIAN repository is the control plane. The runnable local products are Fitness, Finance and KOVI AI.

## Start

```powershell
cd D:\GitHub\kovian
dev\local\start-local.ps1
```

## Stop

```powershell
dev\local\stop-local.ps1
```

## Status

```powershell
dev\local\status-local.ps1
```

## Ports

Fitness frontend: 5173
Fitness API: 8081
Finance frontend: 5174
Finance API: 8082
KOVI AI: 3003
Fitness PostgreSQL: 55433
Fitness Redis: 56380
Finance PostgreSQL: 55434
Finance Redis: 56381
MailDev UI: 1081

KOVI AI requires `dev/local/.env.kovi`, copied from `.env.kovi.example`, with valid Supabase credentials. It defaults to the mock provider so the local stack does not require an external model just to boot.
