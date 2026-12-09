# Local browser QA

Run the KOVI runtime first, then:

```powershell
cd frontend
npm run qa:chromium
```

The suite starts/reuses the Vite frontend and requires `GET /health` on the local runtime unless `KOVI_QA_SKIP_HEALTH=true`.

Coverage includes:
- shell and deep-route rendering;
- chat composer;
- command palette and Escape handling;
- PT-BR/EN switching;
- uncaught browser errors;
- untranslated-key regressions;
- mobile horizontal overflow.

Run the complete ecosystem gate from the repository root:

```powershell
npm run kovian:validate
```
