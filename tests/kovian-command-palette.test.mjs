import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const topBar = readFileSync(new URL("../src/components/StudioRkTopBar.tsx", import.meta.url), "utf8");
const authGate = readFileSync(new URL("../src/AuthGate.tsx", import.meta.url), "utf8");
const styles = readFileSync(new URL("../src/styles.css", import.meta.url), "utf8");

test("KOVIAN command palette exposes keyboard shortcut, searchable modules and accessible dialog semantics", () => {
  assert.match(topBar, /event\.ctrlKey \|\| event\.metaKey/);
  assert.match(topBar, /event\.key\.toLowerCase\(\) === "k"/);
  assert.match(topBar, /role="dialog" aria-modal="true"/);
  assert.match(topBar, /aria-label="Buscar comandos"/);
  for (const moduleKey of ["overview", "student360", "tracking", "customers", "agenda", "finance", "trainer", "messages", "assessments", "nutrition", "reports", "management"]) {
    assert.ok(topBar.includes(`key: "${moduleKey}"`), `Missing command destination: ${moduleKey}`);
    assert.ok(authGate.includes(`${moduleKey}: "${moduleKey}"`), `Missing navigation mapping: ${moduleKey}`);
  }
});

test("KOVIAN command palette has responsive premium styling and visible keyboard focus", () => {
  assert.match(styles, /\.kovian-command-backdrop/);
  assert.match(styles, /\.kovian-command-item:hover,[\s\S]*?\.kovian-command-item:focus-visible/);
  assert.match(styles, /@media \(max-width: 760px\)[\s\S]*?\.kovian-command-backdrop/);
});
