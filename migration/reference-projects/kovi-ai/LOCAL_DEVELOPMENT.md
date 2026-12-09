# KOVI AI local development

KOVI AI is the intelligence layer of the KOVIAN ecosystem. The workstation profile uses port 3003 and connects to Fitness on 8081 and Finance on 8082.

## Start

Copy `.env.example` to `.env.local`, configure Supabase and at least one AI provider, then run:

```powershell
docker compose -f docker-compose.local.yml up -d --build
```

The API is available at `http://localhost:3003`.

Local code execution is disabled by default. The compose stack mounts the workstation source tree read-only at `/workspace`.

## Stop

```powershell
docker compose -f docker-compose.local.yml down
```

Never commit `.env.local` or production credentials.


### Ecosystem smoke check

After starting KOVI AI, Fitness and Finance, run:

```bash
npm run verify:ecosystem
```

Optional overrides:

```bash
KOVI_URL=http://localhost:3003/health FITNESS_URL=http://localhost:8081/actuator/health FINANCE_URL=http://localhost:8082/actuator/health npm run verify:ecosystem
```

This checks reachability and HTTP status only; it does not claim authentication, database, federation or end-to-end correctness.


## KOVIAN Ecosystem — one command

For workstation testing of the three products together, keep the repositories as sibling folders:

```
KOVIAN/
  kovi-ai/
  kovian-fitness/
  kovian-finance/
```

From the `kovi-ai` folder, open PowerShell and run:

```powershell
Set-ExecutionPolicy -Scope Process Bypass
.\scripts\start-kovian-ecosystem.ps1
```

The launcher detects the PC IPv4, creates the local CORS configuration and starts:

| Service | URL |
| --- | --- |
| Fitness Web | `http://<IP-DO-PC>:5173` |
| Finance Web | `http://<IP-DO-PC>:5174` |
| Fitness API | `http://<IP-DO-PC>:8081` |
| Finance API | `http://<IP-DO-PC>:8082` |
| KOVI AI | `http://<IP-DO-PC>:3003` |

The same Compose project also starts the PostgreSQL, Redis and MailDev dependencies required by the local services.

To stop everything:

```powershell
.\scripts\stop-kovian-ecosystem.ps1
```

To verify reachability:

```powershell
.\scripts\verify-ecosystem.ps1
```

For mobile testing, connect the phone and PC to the same Wi-Fi and open the Fitness Web URL shown by the launcher. The generated `.env.ecosystem.local` is workstation-only and must not be committed.
