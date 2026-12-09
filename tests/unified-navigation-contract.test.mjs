import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const gate = readFileSync(new URL("../src/AuthGate.tsx", import.meta.url), "utf8");
const myDay = readFileSync(new URL("../src/components/MyDayPanel.tsx", import.meta.url), "utf8");
const demoApp = readFileSync(new URL("../src/App.tsx", import.meta.url), "utf8");
const styles = readFileSync(new URL("../src/styles.css", import.meta.url), "utf8");

test("authenticated KOVIAN exposes only four daily areas", () => {
  assert.match(gate, /live-module-nav/);
  assert.match(gate, /data-active-area=\{activeArea\}/);
  const primaryNav = gate.match(/<nav className="live-module-nav"[\s\S]*?<\/nav>/)?.[0] ?? "";
  for (const area of ["overview", "customers", "agenda", "finance"]) {
    assert.ok(primaryNav.includes('setActiveArea("' + area + '")'), "missing daily area: " + area);
  }
  assert.doesNotMatch(primaryNav, /setActiveArea\("(?:trainer|mcp|services|plans|management)"\)/);
  assert.match(gate, /aria-pressed=\{activeArea === "management"\}/);
  assert.ok(!primaryNav.includes('setActiveArea("management")'));
  assert.match(gate, /data-module="services"/);
  assert.match(gate, /data-module="plans"/);
  assert.match(gate, /data-module="management"/);
});

test("Kovi AI has no standalone navigation item or floating menu", () => {
  assert.doesNotMatch(gate, /koviOpen|kovi-launcher|kovi-assistant-panel/);
  assert.doesNotMatch(demoApp, /className="ai-card"|Conheça o Kovi|Explorar Kovi/);
  assert.doesNotMatch(styles, /kovi-launcher|kovi-assistant/);
  const plan = readFileSync(new URL("../docs/KOVIAN_CONTROLLED_INTEGRATION_PLAN.md", import.meta.url), "utf8");
  assert.match(plan, /sem menu próprio|sem item de menu/i);
  assert.match(plan, /camada de inteligência transversal/i);
});

test("white-label architecture supports service-business verticals", () => {
  const plan = readFileSync(new URL("../docs/KOVIAN_CONTROLLED_INTEGRATION_PLAN.md", import.meta.url), "utf8").toLowerCase();
  for (const item of ["clínicas", "spas", "salões", "centros de treinamento", "domínio verificado", "saas billing"]) {
    assert.ok(plan.includes(item), "missing product capability: " + item);
  }
});
test("finance reads the tenant ledger, creates authorized accounts and never fabricates balances", () => {
  assert.match(gate, /data-module="finance"/);
  assert.match(gate, /listFinanceAccounts/);
  assert.match(gate, /listFinanceJournals/);
  assert.match(gate, /createFinanceAccount/);
  assert.match(gate, /financeUnavailable/);
  assert.match(gate, /Nenhum saldo fictício foi exibido/);
  assert.match(gate, /Conciliação bancária, provedores para cobrar os clientes e tributos ainda não estão integrados/);
  assert.match(gate, /listFinanceDocuments/);
  assert.match(gate, /settleFinanceDocument/);
});

test("removes duplicate demo actions and collapses advanced scheduling settings", () => {
  assert.match(demoApp, /const newButton = active === "Servi[^\"]*" \? t\("Novo servi[^\"]*"/);
  assert.doesNotMatch(demoApp, /notification-button|aria-label="Ajuda"|nav-caption tools-caption[^\n]*Relat/);
  assert.match(gate, /live-advanced-settings/);
  assert.match(gate, /live-collapsible-panel/);
  assert.doesNotMatch(gate, /id="edit-customer-title">Editar cliente<\/h2><button[^>]*>Fechar/);
  assert.match(styles, /live-advanced-settings>summary/);
  assert.doesNotMatch(gate, /workspace-select-row[^\n]*<button className="secondary-button" onClick=\{\(\) => void refresh\(\)\} disabled=\{loading\}><RefreshCw size=\{14\}/);
});


test("primary navigation uses everyday language without a More menu", () => {
  assert.match(gate, /t\("Início", "Home"\)/);
  assert.match(gate, /t\("Alunos", "Students"\)/);
  assert.match(gate, /t\("Agenda", "Schedule"\)/);
  assert.match(gate, /t\("Dinheiro", "Money"\)/);
  assert.doesNotMatch(gate, /showMoreModules|more-modules-toggle|t\("Mais", "More"\)/);
  assert.match(gate, /!selected && <details className="live-workspace-switcher">/);
  assert.match(myDay, /Meu dia de trabalho/);
  assert.match(gate, /activeArea !== "overview"/);
});

test("mobile navigation respects safe areas and remains reachable above page content", () => {
  assert.match(styles, /position:fixed;left:0;right:0;bottom:0;z-index:1000/);
  assert.match(styles, /env\(safe-area-inset-bottom\)/);
  assert.match(styles, /grid-template-columns:repeat\(4,minmax\(0,1fr\)\)/);
  assert.match(styles, /padding:22px 0 calc\(104px \+ env\(safe-area-inset-bottom\)\)/);
});

test("demo app exposes only the four everyday modules", () => {
  assert.match(demoApp, /displayLabel: "Início"/);
  assert.match(demoApp, /displayLabel: "Alunos"/);
  assert.match(demoApp, /displayLabel: "Dinheiro"/);
  assert.doesNotMatch(demoApp, /secondaryNavigation|tools-caption|Página institucional/);

  assert.doesNotMatch(demoApp, /showMoreModules|more-modules-toggle|t\("Mais", "More"\)|Portal do Cliente|Área do Cliente/);
  assert.doesNotMatch(demoApp, /secondary-navigation/);
});
