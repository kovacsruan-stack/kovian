import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const projectRoot = path.resolve(__dirname, "..");

test("KOVIAN Daily Operations — MyDayPanel component contract", () => {
  const panelPath = path.join(projectRoot, "src", "components", "MyDayPanel.tsx");
  assert.ok(fs.existsSync(panelPath), "MyDayPanel.tsx must exist");

  const content = fs.readFileSync(panelPath, "utf-8");
  assert.ok(content.includes("export const MyDayPanel"), "Must export MyDayPanel");
  assert.ok(/meu dia de trabalho/i.test(content), "Must render title Meu dia de trabalho");
  assert.ok(/atendimentos de hoje/i.test(content), "Must show today's bookings section");
  assert.ok(content.includes("LEMBRETE_TREINO"), "Must provide workout reminder template");
  assert.ok(content.includes("TURMA_INFANTIL"), "Must provide kids functional class template");
  assert.ok(content.includes("ALUNO_AUSENTE"), "Must provide absent student follow-up template");
  assert.ok(content.includes("COBRANCA_CORDIAL"), "Must provide friendly billing template");
  assert.ok(content.includes("askKoviAssistant"), "Must integrate with Kovi AI Assistant");
  assert.ok(content.includes("receivables-overview"), "Must show a real receivables overview on the dashboard");
  assert.ok(content.includes("overdueTotals"), "Must calculate overdue balances by currency without mixing currencies");
  assert.ok(content.includes("listCustomerGuardians"), "Collection messages should prefer a registered guardian contact for kids");
  assert.ok(content.includes("whatsappWindow.location.href"), "WhatsApp message must be prepared in the user-initiated window");
});

test("KOVIAN Daily Operations — AuthGate mounts MyDayPanel on overview", () => {
  const authGatePath = path.join(projectRoot, "src", "AuthGate.tsx");
  const content = fs.readFileSync(authGatePath, "utf-8");
  assert.ok(content.includes("MyDayPanel"), "AuthGate.tsx must import MyDayPanel");
  assert.ok(content.includes("<MyDayPanel"), "AuthGate.tsx must mount MyDayPanel");
});

test("KOVIAN Daily Operations — Internal Business Tools Backend Service", () => {
  const servicePath = path.join(
    projectRoot,
    "apps", "api", "src", "main", "java", "com", "kovian", "api", "ai", "InternalBusinessToolsService.java"
  );
  assert.ok(fs.existsSync(servicePath), "InternalBusinessToolsService.java must exist");

  const content = fs.readFileSync(servicePath, "utf-8");
  assert.ok(content.includes("agenda.get_today"), "Must implement agenda.get_today");
  assert.ok(content.includes("agenda.get_free_slots"), "Must implement agenda.get_free_slots");
  assert.ok(content.includes("agenda.mark_attendance"), "Must implement agenda.mark_attendance");
  assert.ok(content.includes("students.search"), "Must implement students.search");
  assert.ok(content.includes("students.get_pending_followup"), "Must implement students.get_pending_followup");
  assert.ok(content.includes("finance.get_monthly_summary"), "Must implement finance.get_monthly_summary");
  assert.ok(content.includes("finance.get_overdue_receivables"), "Must implement finance.get_overdue_receivables");
  assert.ok(content.includes("communication.generate_message"), "Must implement communication.generate_message");
});

test("KOVIAN Auto Update — Tauri v2 manifest and release generator contract", () => {
  const tauriConfPath = path.join(projectRoot, "src-tauri", "tauri.conf.json");
  const tauriConf = JSON.parse(fs.readFileSync(tauriConfPath, "utf-8"));

  assert.ok(tauriConf.plugins?.updater, "Must define updater configuration block");
  assert.ok(Array.isArray(tauriConf.plugins?.updater?.endpoints), "Must declare updater endpoints array");
  assert.equal(typeof tauriConf.plugins?.updater?.pubkey, "string", "Must declare pubkey property");
  assert.equal(tauriConf.bundle?.createUpdaterArtifacts, false, "Must disable updater artifacts for private first install");

  const generatorPath = path.join(projectRoot, "scripts", "generate-update-manifest.mjs");
  assert.ok(fs.existsSync(generatorPath), "generate-update-manifest.mjs must exist");
});

test("MyDayPanel invalidates stale async responses after tenant changes or unmount", () => {
  const component = fs.readFileSync(path.join(projectRoot, "src", "components", "MyDayPanel.tsx"), "utf-8");
  assert.match(component, /useRef, useState/);
  assert.match(component, /const loadGenerationRef = useRef\(0\)/);
  assert.match(component, /const generation = \+\+loadGenerationRef\.current/);
  assert.match(component, /generation !== loadGenerationRef\.current/);
  assert.match(component, /generation === loadGenerationRef\.current/);
  assert.match(component, /return \(\) => \{\s*\/\/ Invalidates pending responses[\s\S]*?loadGenerationRef\.current \+= 1/);
});

