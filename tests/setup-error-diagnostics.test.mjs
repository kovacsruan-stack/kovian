import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import test from "node:test";

const source = await readFile(new URL("../src/AuthGate.tsx", import.meta.url), "utf8");

test("live setup screen identifies only missing public OIDC/API configuration keys", () => {
  assert.match(source, /!config\.authority \? "VITE_KOVIAN_OIDC_AUTHORITY"/);
  assert.match(source, /!config\.clientId \? "VITE_KOVIAN_OIDC_CLIENT_ID"/);
  assert.match(source, /!config\.apiBaseUrl \? "VITE_KOVIAN_API_BASE_URL"/);
  assert.match(source, /missingConfiguration\.map\(key => <li key=\{key\}><code>\{key\}<\/code><\/li>\)/);
  assert.match(source, /Never add secret keys to frontend variables|Never add secret keys to frontend variables/);
});

test("setup diagnostics do not expose secret values or enable demo fallback", () => {
  assert.doesNotMatch(source, /SUPABASE_SERVICE_ROLE_KEY|OIDC_CLIENT_SECRET|STRIPE_SECRET_KEY/);
  assert.match(source, /if \(!liveConfigComplete\) return <SetupError/);
  assert.doesNotMatch(source, /VITE_KOVIAN_DEMO_MODE/);
});
