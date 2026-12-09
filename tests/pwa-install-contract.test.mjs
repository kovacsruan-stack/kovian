import test from "node:test";
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";

const component = await readFile(new URL("../src/components/PwaInstallPrompt.tsx", import.meta.url), "utf8");
const entrypoint = await readFile(new URL("../src/main.tsx", import.meta.url), "utf8");
const manifest = await readFile(new URL("../public/manifest.webmanifest", import.meta.url), "utf8");
const serviceWorker = await readFile(new URL("../public/sw.js", import.meta.url), "utf8");

test("PWA install prompt uses the browser install event and handles appinstalled", () => {
  assert.match(component, /beforeinstallprompt/);
  assert.match(component, /appinstalled/);
  assert.match(component, /event\.preventDefault\(\)/);
  assert.match(component, /await installEvent\.prompt\(\)/);
  assert.match(component, /installEvent\.userChoice/);
});

test("PWA install prompt provides iOS Add to Home Screen guidance", () => {
  assert.match(component, /isAppleMobileDevice/);
  assert.match(component, /Adicionar à Tela de Início/);
});

test("PWA install prompt avoids persistent token or user-data storage", () => {
  assert.doesNotMatch(component, /localStorage|sessionStorage|indexedDB/);
});

test("KOVIAN entrypoint renders install prompt and keeps service-worker registration", () => {
  assert.match(entrypoint, /PwaInstallPrompt/);
  assert.match(entrypoint, /navigator\.serviceWorker\s*\.register\("\/sw\.js", \{ updateViaCache: "none" \}\)/);
});

test("PWA manifest is installable in standalone mode", () => {
  const parsed = JSON.parse(manifest.replace(/^\uFEFF/, ""));
  assert.equal(parsed.display, "standalone");
  assert.equal(parsed.start_url, "/?source=installed-app");
  assert.ok(Array.isArray(parsed.icons) && parsed.icons.length > 0);
});

test("service worker versions its shell cache to invalidate stale desktop assets", () => {
  assert.match(serviceWorker, /kovian-shell-v2/);
  assert.match(serviceWorker, /key !== CACHE_NAME/);
  assert.match(serviceWorker, /caches\.delete\(key\)/);
});

test("service worker fetches current assets before falling back to cache", () => {
  const assetHandler = serviceWorker.slice(serviceWorker.indexOf('if (url.pathname.startsWith("/assets/"))'));
  assert.match(assetHandler, /fetch\(request\)/);
  assert.match(assetHandler, /\.catch\(async \(\) =>/);
  assert.doesNotMatch(assetHandler, /cache\.match\(request\)\.then\(\(cached\) => cached \?\? fetch/);
});

test("service worker never intercepts API or authentication requests", () => {
  assert.match(serviceWorker, /url\.pathname\.startsWith\("\/api\/"\)/);
  assert.match(serviceWorker, /url\.pathname\.includes\("\/auth"\)/);
});
