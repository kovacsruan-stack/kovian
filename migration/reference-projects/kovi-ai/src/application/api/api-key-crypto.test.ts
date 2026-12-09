import { describe, expect, it } from "vitest";
import {
  generateKoviApiKey,
  getKoviApiKeyPrefix,
  hashKoviApiKey,
} from "./api-key-crypto.js";

describe("KOVI API key cryptography", () => {
  it("generates a live key with sufficient random material", () => {
    const key = generateKoviApiKey();
    expect(key).toMatch(/^kovi_live_[A-Za-z0-9_-]{43}$/);
    expect(key).not.toContain("=");
  });

  it("does not generate the same key twice", () => {
    expect(generateKoviApiKey()).not.toBe(generateKoviApiKey());
  });

  it("hashes keys deterministically without exposing the raw key", () => {
    const key = generateKoviApiKey();
    const hash = hashKoviApiKey(key);
    expect(hash).toHaveLength(64);
    expect(hash).toMatch(/^[a-f0-9]{64}$/);
    expect(hash).not.toContain(key);
  });

  it("keeps the operational prefix short and stable", () => {
    const key = generateKoviApiKey();
    expect(getKoviApiKeyPrefix(key)).toBe(key.slice(0, 16));
    expect(getKoviApiKeyPrefix(key)).toHaveLength(16);
  });
});
