import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const styles = readFileSync(new URL("../src/styles.css", import.meta.url), "utf8");

test("KOVIAN 2.0 authenticated workspace uses the approved Dark Premium spacious design tokens", () => {
  for (const token of [
    "--kovian-bg: #0b1020",
    "--kovian-surface: #111a2d",
    "--kovian-border: #293750",
    "--kovian-text: #edf3ff",
    "--kovian-accent: #49d8b2",
    "color-scheme: dark",
  ]) {
    assert.ok(styles.includes(token), `Missing Dark Premium design token: ${token}`);
  }
  assert.match(styles, /\.studio-app-shell \.live-content \{[^}]*padding: 42px 0 76px/s);
  assert.match(styles, /\.studio-app-shell \.live-data-grid \{[^}]*gap: 24px/s);
  assert.match(styles, /\.studio-app-shell \.live-panel,[\s\S]*?border-radius: 18px/);
});

test("Dark Premium theme is scoped to the authenticated workspace and preserves public marketing styling", () => {
  assert.match(styles, /\.studio-app-shell \{[\s\S]*?--kovian-bg/);
  assert.match(styles, /\.marketing-shell\{--mk-ink:/);
  assert.doesNotMatch(styles, /:root\s*\{[^}]*color-scheme:\s*dark/s);
});

test("Dark Premium workspace keeps responsive layouts and visible keyboard focus", () => {
  assert.match(styles, /\.studio-app-shell input:focus-visible,[\s\S]*?outline: 2px solid var\(--kovian-accent\)/);
  assert.match(styles, /@media \(max-width: 600px\)[\s\S]*?\.studio-app-shell \.live-module-nav/);
  assert.match(styles, /@media \(prefers-reduced-motion: no-preference\)/);
});


const studioReferenceStyles = readFileSync(new URL("../src/styles/studio-rk-redesign.css", import.meta.url), "utf8");

test("Studio RK reference alignment keeps the authenticated workspace violet and the home dashboard on-reference", () => {
  for (const token of [
    "--kovian-bg: #0b0d18",
    "--kovian-accent: #8b5cf6",
    "--kovian-accent-soft: rgba(139, 92, 246, .15)",
    ".studio-app-shell .studio-nav-link.is-active",
    "linear-gradient(115deg, #673bed, #4b32d8)",
    ".live-content[data-active-area=\"overview\"] .fitness-kpi-grid",
    ".live-content[data-active-area=\"overview\"] .fitness-motivational-card",
    ".fitness-dashboard-root > .fitness-assistant-banner",
    ".live-panel[data-module=\"finance\"]",
  ]) {
    assert.ok(studioReferenceStyles.includes(token), "Missing Studio RK reference styling: " + token);
  }
  assert.match(
    studioReferenceStyles,
    /\.live-content\[data-active-area="overview"\] \.fitness-dashboard-root > \.fitness-kpi-grid\s*\{[^}]*order: 2/s,
  );
  assert.match(
    studioReferenceStyles,
    /\.live-content\[data-active-area="overview"\] \.fitness-dashboard-root > \.fitness-assistant-banner\s*\{[^}]*order: 5/s,
  );
});

