import { afterEach, describe, expect, it } from "vitest";
import { loadEnv } from "../src/config/env.js";

const originalEnv = { ...process.env };

afterEach(() => {
  for (const key of Object.keys(process.env)) delete process.env[key];
  Object.assign(process.env, originalEnv);
});

function validProductionEnv(overrides: Record<string, string> = {}) {
  Object.assign(process.env, {
    NODE_ENV: "production",
    SUPABASE_URL: "https://example.supabase.co",
    SUPABASE_SERVICE_ROLE_KEY: "test-service-role",
    KOVI_CORS_ALLOWED_ORIGINS: "https://app.example.com",
    KOVI_DOMAIN_FEDERATION_SECRET: "x".repeat(32),
    KOVI_INTERNAL_API_KEY: "x".repeat(32),
    KOVIAN_FINANCE_INTERNAL_API_KEY: "x".repeat(32),
    OPENROUTER_API_KEY: "test-key",
    KOVIAN_FITNESS_BASE_URL: "https://fitness.example.com",
    KOVIAN_FINANCE_BASE_URL: "https://finance.example.com",
    ...overrides,
  });
}

describe("production environment contract", () => {
  it("fails closed when the Finance internal key is shorter than 32 characters", () => {
    validProductionEnv({ KOVIAN_FINANCE_INTERNAL_API_KEY: "too-short" });
    expect(() => loadEnv()).toThrow(/KOVIAN_FINANCE_INTERNAL_API_KEY/);
  });

  it("requires an explicit HTTPS CORS origin in production", () => {
    validProductionEnv({ KOVI_CORS_ALLOWED_ORIGINS: "*" });
    expect(() => loadEnv()).toThrow(/KOVI_CORS_ALLOWED_ORIGINS/);
  });

  it("rejects malformed or path-bearing CORS origins in production", () => {
    validProductionEnv({ KOVI_CORS_ALLOWED_ORIGINS: "https://app.example.com/path" });
    expect(() => loadEnv()).toThrow(/KOVI_CORS_ALLOWED_ORIGINS/);
  });

  it("rejects credential-bearing CORS origins in production", () => {
    validProductionEnv({ KOVI_CORS_ALLOWED_ORIGINS: "https://user:pass@app.example.com" });
    expect(() => loadEnv()).toThrow(/KOVI_CORS_ALLOWED_ORIGINS/);
  });

  it("rejects query-bearing CORS origins in production", () => {
    validProductionEnv({ KOVI_CORS_ALLOWED_ORIGINS: "https://app.example.com?tenant=all" });
    expect(() => loadEnv()).toThrow(/KOVI_CORS_ALLOWED_ORIGINS/);
  });

  it("rejects non-HTTPS GitHub API URLs in production", () => {
    validProductionEnv({ KOVI_GITHUB_API_URL: "http://api.github.com" });
    expect(() => loadEnv()).toThrow(/KOVI_GITHUB_API_URL/);
  });

  it("rejects non-HTTPS downstream domain URLs in production", () => {
    validProductionEnv({ KOVIAN_FINANCE_BASE_URL: "http://finance.example.com" });
    expect(() => loadEnv()).toThrow(/KOVIAN_FINANCE_BASE_URL/);
  });

  it("requires the federation secret in production", () => {
    validProductionEnv({ KOVI_DOMAIN_FEDERATION_SECRET: "" });
    expect(() => loadEnv()).toThrow(/KOVI_DOMAIN_FEDERATION_SECRET/);
  });

  it("requires the KOVI internal API key in production", () => {
    validProductionEnv({ KOVI_INTERNAL_API_KEY: "" });
    expect(() => loadEnv()).toThrow(/KOVI_INTERNAL_API_KEY/);
  });

  it("requires a configured AI provider in production", () => {
    validProductionEnv({
      OPENROUTER_API_KEY: "",
      KOVI_PROVIDER: "auto",
    });
    expect(() => loadEnv()).toThrow(/AI provider credential/);
  });

  it("requires an integration key when n8n is configured in production", () => {
    validProductionEnv({
      KOVI_N8N_BASE_URL: "https://n8n.example.com",
      KOVI_N8N_API_KEY: "",
    });
    expect(() => loadEnv()).toThrow(/KOVI_N8N_API_KEY/);
  });

  it("requires a GitHub allowlist when a production GitHub token is configured", () => {
    validProductionEnv({
      KOVI_GITHUB_TOKEN: "test-token",
      KOVI_GITHUB_ALLOWED_REPOSITORIES: "",
    });
    expect(() => loadEnv()).toThrow(/KOVI_GITHUB_ALLOWED_REPOSITORIES/);
  });

  it("blocks local command execution in production", () => {
    validProductionEnv({ KOVI_DEV_ALLOW_LOCAL_EXECUTION: "true" });
    expect(() => loadEnv()).toThrow(/Local KOVI DEV execution/);
  });

  it("rejects paid OpenAI when free-only mode is enabled", () => {
    validProductionEnv({
      KOVI_PROVIDER: "openai",
      OPENROUTER_API_KEY: "",
      OPENAI_API_KEY: "test-openai-key",
    });
    expect(() => loadEnv()).toThrow(/KOVI_FREE_ONLY/);
  });

  it("requires bridge credentials when a bridge is enabled", () => {
    validProductionEnv({
      KOVI_TEMPORAL_BRIDGE_ENABLED: "true",
      KOVI_TEMPORAL_BRIDGE_URL: "https://temporal.example.com",
      KOVI_TEMPORAL_BRIDGE_API_KEY: "",
    });
    expect(() => loadEnv()).toThrow(/Temporal bridge/);
  });

  it("accepts a complete production configuration", () => {
    validProductionEnv();
    expect(loadEnv().NODE_ENV).toBe("production");
  });
});
