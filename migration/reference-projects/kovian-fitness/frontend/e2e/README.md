# Local browser QA

Run the Fitness frontend/API locally, then:

```powershell
cd frontend
npm run qa:chromium
```

The suite can start/reuse the Vite frontend automatically.

Coverage includes:
- public landing and authentication routes;
- protected student-route redirect to login;
- PT-BR/EN switching;
- uncaught browser errors;
- untranslated-key regressions;
- mobile horizontal overflow.
