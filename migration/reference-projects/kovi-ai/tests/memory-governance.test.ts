import {describe, expect, it} from "vitest";
import {MemoryGovernanceService} from "../src/application/memory/memory-governance-service.js";

describe("MemoryGovernanceService", () => {
  const service = new MemoryGovernanceService();

  it("rejects credential-like content", () => {
    expect(service.evaluate({type: "fact", key: "x", content: "my API key is secret", importance: 0.5}).allowed).toBe(false);
  });

  it("rejects sensitive financial account details", () => {
    expect(service.evaluate({type: "fact", key: "x", content: "my bank account is 123", importance: 0.5}).allowed).toBe(false);
  });

  it("assigns bounded retention to short-lived memory", () => {
    const result = service.evaluate({type: "short_term", key: "x", content: "temporary context", importance: 0.5});
    expect(result.allowed).toBe(true);
    expect(result.expiresAt).toBeTruthy();
  });

  it("requires consent for low-importance durable memory", () => {
    const result = service.evaluate({type: "fact", key: "x", content: "prefers concise answers", importance: 0.1});
    expect(result.allowed).toBe(true);
    expect(result.consentRequired).toBe(true);
  });

  it("allows ordinary durable facts", () => {
    expect(service.evaluate({type: "fact", key: "preference", content: "prefers concise answers", importance: 0.8}).allowed).toBe(true);
  });
});
