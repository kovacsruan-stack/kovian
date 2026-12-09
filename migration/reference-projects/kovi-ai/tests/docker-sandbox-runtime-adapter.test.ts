import { describe, expect, it } from "vitest";
import { normalizeDockerSandboxId } from "../src/infrastructure/sandbox/docker-sandbox-runtime-adapter.js";

describe("normalizeDockerSandboxId", () => {
  it("normalizes a session identifier to the provisioned container name", () => {
    expect(normalizeDockerSandboxId("session-123_ABC")).toBe("kovi-session123ABC");
  });

  it("keeps an already normalized container name stable", () => {
    expect(normalizeDockerSandboxId("kovi-session123")).toBe("kovi-session123");
  });

  it("bounds generated identifiers to the Docker adapter contract", () => {
    expect(normalizeDockerSandboxId("session-" + "x".repeat(100))).toHaveLength(45);
  });
});
