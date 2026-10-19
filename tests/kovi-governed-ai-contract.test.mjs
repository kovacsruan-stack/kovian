import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync, existsSync } from "node:fs";

const read = (path) => readFileSync(new URL(path, import.meta.url), "utf8");

const metadata = JSON.parse(read("../metadata.json"));
const applicationYml = read("../apps/api/src/main/resources/application.yml");
const geminiService = read("../apps/api/src/main/java/com/kovian/api/kovi/GeminiService.java");
const koviController = read("../apps/api/src/main/java/com/kovian/api/kovi/KoviAiAssistantController.java");
const apiClient = read("../src/lib/api.ts");

test("KOVI AI manifest declares server-side Gemini capability and metadata", () => {
  assert.equal(metadata.name, "Kovian");
  assert.ok(metadata.capabilities.includes("MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API"));
});

test("backend application.yml configures decoupled Gemini settings without secrets", () => {
  assert.match(applicationYml, /gemini:\s+api-key:\s+\$\{KOVIAN_GEMINI_API_KEY:\$\{GEMINI_API_KEY:\}\}/);
  assert.match(applicationYml, /model:\s+\$\{GEMINI_MODEL:gemini-3\.8-flash\}/);
  assert.match(applicationYml, /enabled:\s+\$\{KOVIAN_GEMINI_ENABLED:false\}/);
  assert.match(applicationYml, /stripe:\s+secret-key:\s+\$\{KOVIAN_STRIPE_SECRET_KEY:\$\{STRIPE_SECRET_KEY:\}\}/);
  assert.match(applicationYml, /webhook-secret:\s+\$\{KOVIAN_STRIPE_WEBHOOK_SECRET:\$\{STRIPE_WEBHOOK_SECRET:\}\}/);
  assert.match(applicationYml, /resend-api-key:\s+\$\{KOVIAN_EMAIL_API_KEY:\$\{RESEND_API_KEY:\}\}/);
});

test("GeminiService sanitizes payment cards, bounds prompt, and returns unconfigured gracefully", () => {
  assert.match(geminiService, /CARD_NUMBER_PATTERN = Pattern\.compile/);
  assert.match(geminiService, /MAX_PROMPT_LENGTH = 2000/);
  assert.match(geminiService, /GeminiExtractionResult\.unconfigured/);
  assert.match(geminiService, /generativelanguage\.googleapis\.com/);
  // Verify API key is never logged directly
  assert.doesNotMatch(geminiService, /log\.(info|warn|error)\(.*apiKey/);
});

test("KoviAiAssistantController requires active tenant membership and audits extractions", () => {
  assert.match(koviController, /@RequestMapping\("\/api\/tenants\/\{tenantSlug\}\/kovi\/assistant"\)/);
  assert.match(koviController, /resolveActiveMembership/);
  assert.match(koviController, /requireRole\(tenant, ALLOWED_ROLES/);
  assert.match(koviController, /INSERT INTO tenant_audit_events/);
  assert.match(koviController, /KOVI_AI_INTENT_EXTRACTED/);
});

test("typed api client exposes KOVI assistant methods with client-side length validation", () => {
  assert.match(apiClient, /export function getKoviAiStatus/);
  assert.match(apiClient, /export function extractKoviCustomerIntent/);
  assert.match(apiClient, /prompt\.length > 2000/);
  assert.match(apiClient, /\/kovi\/assistant\/extract-customer/);
});

test("frontend repository contains zero client-side Gemini API keys or generative tokens", () => {
  assert.doesNotMatch(apiClient, /AIza[0-9A-Za-z-_]{35}/);
  assert.doesNotMatch(apiClient, /generativelanguage\.googleapis\.com/);
});
