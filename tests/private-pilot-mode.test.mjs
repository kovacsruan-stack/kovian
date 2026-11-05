import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import test from "node:test";

const source = await readFile(new URL("../src/main.tsx", import.meta.url), "utf8");

test("private pilot mode requires an explicit build-time opt-in", () => {
  assert.match(source, /VITE_KOVIAN_PRIVATE_PILOT\s*===\s*"true"/);
  assert.match(source, /privatePilotEnabled\s*\?\s*<PrivatePilotShell\s*\/>\s*:\s*<AuthGate\s*\/>/);
});

test("private pilot mode warns that browser demo data are not server-backed", () => {
  assert.match(source, /Ambiente privado de avaliação/);
  assert.match(source, /localStorage/);
  assert.match(source, /não são enviados à API, ao Supabase ou sincronizados/);
  assert.match(source, /Não cadastre dados reais de alunos/);
});

test("the private pilot dashboard is lazy-loaded and has an accessible loading state", () => {
  assert.match(source, /React\.lazy\(/);
  assert.match(source, /role="status"/);
  assert.match(source, /PrivatePilotDashboard/);
});
