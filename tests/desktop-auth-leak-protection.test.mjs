import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const read = (path) => readFileSync(new URL(path, import.meta.url), "utf8");
const apiClient = read("../src/lib/api.ts");
const authGate = read("../src/AuthGate.tsx");
const wizard = read("../src/components/FirstAccessWizard.tsx");
const securityConfig = read("../apps/api/src/main/java/com/kovian/api/security/SecurityConfig.java");

test("API client defines typed discriminated union for authentication", () => {
  assert.match(apiClient, /export type ApiAuthOptions =\s*\|\s*\{\s*mode:\s*"oidc";\s*accessToken:\s*string\s*\}/);
  assert.match(apiClient, /\|\s*\{\s*mode:\s*"desktop-local";\s*sessionToken:\s*string;\s*loopbackPort:\s*number\s*\}/);
  assert.match(apiClient, /\|\s*\{\s*mode:\s*"hybrid-cloud";\s*accessToken:\s*string;\s*remoteApiUrl\?: string\s*\}/);
  assert.match(apiClient, /\|\s*\{\s*mode:\s*"anonymous"\s*\}/);
  assert.match(apiClient, /export type ApiClientOptions = \{\s*baseUrl\?: string;\s*auth\?: ApiAuthOptions;/);
  assert.match(apiClient, /export function resolveApiAuth\(options: ApiClientOptions\): ApiAuthOptions/);
});

test("authorizationHeaders isolates OIDC and DesktopLocal credentials completely", () => {
  assert.match(apiClient, /function authorizationHeaders\(auth: ApiAuthOptions, hasBody: boolean\): Headers/);

  // OIDC mode: emits Authorization Bearer, strictly no desktop headers
  assert.match(apiClient, /case "oidc":/);
  assert.match(apiClient, /headers\.set\("Authorization", "Bearer " \+ auth\.accessToken\.trim\(\)\);/);

  // DesktopLocal mode: emits X-Kovian-Desktop-*, strictly no Bearer
  assert.match(apiClient, /case "desktop-local":/);
  assert.match(apiClient, /headers\.set\("X-Kovian-Desktop-Token", auth\.sessionToken\.trim\(\)\);/);
  assert.match(apiClient, /headers\.set\("X-Kovian-Desktop-Client", "tauri-v2"\);/);
  assert.match(apiClient, /headers\.set\("X-Kovian-Desktop-Timestamp", epochSeconds\);/);
  assert.match(apiClient, /headers\.set\("X-Kovian-Desktop-Nonce", nonce\);/);

  // Validate session token length
  assert.match(apiClient, /auth\.sessionToken\.trim\(\)\.length < 32/);
});

test("normalizedBaseUrl enforces strict loopback and credential leak prevention", () => {
  // Desktop-local mode loopback enforcement
  assert.match(apiClient, /if \(auth\?\.mode === "desktop-local"\)/);
  assert.match(apiClient, /parsed\.protocol !== "http:"/);
  assert.match(apiClient, /parsed\.hostname !== "127\.0\.0\.1"/);
  assert.match(apiClient, /!isTauriDesktopRuntime\(\)/);
  assert.match(apiClient, /auth\.loopbackPort > 0/);
  assert.match(apiClient, /parsedPort !== auth\.loopbackPort/);

  // URL sanity (credentials, query, fragment rejection)
  assert.match(apiClient, /parsed\.username\s*\|\|\s*parsed\.password\s*\|\|\s*parsed\.search\s*\|\|\s*parsed\.hash/);

  // Pre-fetch guard in executeRequest
  assert.match(apiClient, /const fullUrl = new URL\(path, baseUrl\);/);
  assert.match(apiClient, /fullUrl\.hostname !== "127\.0\.0\.1" \|\| fullUrl\.protocol !== "http:"/);
  assert.match(apiClient, /CRITICAL SECURITY VIOLATION: Refusing to send desktop credentials to non-loopback destination/);
});

test("FirstAccessWizard binds authenticated owner identity without spoofable form inputs", () => {
  // Form must not allow user to enter an arbitrary owner email or name
  assert.doesNotMatch(wizard, /setOwnerEmail/);
  assert.doesNotMatch(wizard, /setOwnerName/);

  // Dummy phone number must be removed from default state
  assert.doesNotMatch(wizard, /"\(38\) 99999-9999"/);

  // Preserves required Studio RK defaults
  assert.match(wizard, /"Studio RK"/);
  assert.match(wizard, /"FITNESS"/);
  assert.match(wizard, /"America\/Sao_Paulo"/);
});

test("SecurityConfig whitelists least-privilege endpoints for DESKTOP_LOCAL_OWNER", () => {
  assert.match(securityConfig, /DESKTOP_LOCAL_OWNER/);
  assert.match(securityConfig, /\/api\/onboarding\/workspaces/);
  assert.match(securityConfig, /\/api\/workspaces/);
  assert.match(securityConfig, /\/api\/me/);
  assert.match(securityConfig, /\/api\/desktop\/\*\*/);
  assert.match(securityConfig, /\/api\/platform\/releases/);
});

test("FirstAccessWizard exposes a clear accessible submit action and announces failures", () => {
  assert.match(wizard, /Criar Espaço Operacional e Iniciar/);
  assert.match(wizard, /type="submit"/);
  assert.match(wizard, /disabled=\{saving\}/);
  assert.match(wizard, /aria-busy=\{saving\}/);
  assert.match(wizard, /role="alert" aria-live="assertive"/);
  assert.match(wizard, /onSuccess\(result\)/);
});