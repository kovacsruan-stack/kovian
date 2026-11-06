import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import test from "node:test";

const source = await readFile(new URL("../src/main.tsx", import.meta.url), "utf8");

test("operational mode is the default and local demo requires a dedicated explicit opt-in", () => {
  assert.match(source, /VITE_KOVIAN_DEMO_MODE\s*===\s*"true"/);
  assert.match(source, /demoModeEnabled\s*\?\s*<PrivatePilotShell\s*\/>\s*:\s*<AuthGate\s*\/>/);
  assert.doesNotMatch(source, /VITE_KOVIAN_PRIVATE_PILOT/);
});

test("private demo mode warns that browser data are not server-backed", () => {
  assert.match(source, /Ambiente privado de avaliação/);
  assert.match(source, /localStorage/);
  assert.match(source, /não são enviados à API, ao Supabase ou sincronizados/);
  assert.match(source, /Não cadastre dados reais de alunos/);
});

test("the private demo dashboard is lazy-loaded and has an accessible loading state", () => {
  assert.match(source, /React\.lazy\(/);
  assert.match(source, /role="status"/);
  assert.match(source, /PrivatePilotDashboard/);
});
