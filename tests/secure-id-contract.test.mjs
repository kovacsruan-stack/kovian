import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const helper = readFileSync(new URL("../src/lib/secure-id.ts", import.meta.url), "utf8");
const authGate = readFileSync(new URL("../src/AuthGate.tsx", import.meta.url), "utf8");
const publicBooking = readFileSync(new URL("../src/PublicBookingPage.tsx", import.meta.url), "utf8");

test("shared idempotency generator prefers browser crypto.randomUUID", () => {
  assert.match(helper, /cryptoProvider && typeof cryptoProvider\.randomUUID/);
  assert.match(helper, /return cryptoProvider\.randomUUID\(\)/);
});

test("shared idempotency generator uses cryptographic bytes and RFC 4122 UUID bits as fallback", () => {
  assert.match(helper, /!cryptoProvider \|\| typeof cryptoProvider\.getRandomValues/);
  assert.match(helper, /getRandomValues\(new Uint8Array\(16\)\)/);
  assert.match(helper, /bytes\[6\].*0x40/);
  assert.match(helper, /bytes\[8\].*0x80/);
  assert.doesNotMatch(helper, /Math\.random/);
});

test("idempotency generation fails closed when cryptographic randomness is unavailable", () => {
  assert.match(helper, /throw new Error\("Este navegador não oferece geração segura de chaves/);
});

test("authenticated workflows and public booking share the same secure key generator", () => {
  assert.match(authGate, /import \{ createSecureIdempotencyKey \} from "\.\/lib\/secure-id"/);
  assert.match(authGate, /createSecureIdempotencyKey\(\)/);
  assert.doesNotMatch(authGate, /function createIdempotencyKey/);
  assert.match(publicBooking, /import \{ createSecureIdempotencyKey \} from "\.\/lib\/secure-id"/);
  assert.match(publicBooking, /createSecureIdempotencyKey\(\)/);
  assert.doesNotMatch(publicBooking, /function createPublicBookingIdempotencyKey/);
});
