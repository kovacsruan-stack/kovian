import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const gate = readFileSync(new URL("../src/AuthGate.tsx", import.meta.url), "utf8");
const myDay = readFileSync(new URL("../src/components/MyDayPanel.tsx", import.meta.url), "utf8");
const demoApp = readFileSync(new URL("../src/App.tsx", import.meta.url), "utf8");
const styles = readFileSync(new URL("../src/styles.css", import.meta.url), "utf8");
const redesignStyles = readFileSync(new URL("../src/styles/studio-rk-redesign.css", import.meta.url), "utf8");

test("authenticated KOVIAN uses the eight-area sidebar as its only primary navigation", () => {
  const sidebar = readFileSync(new URL("../src/components/StudioRkSidebar.tsx", import.meta.url), "utf8");
  assert.match(gate, /data-active-area=\{activeArea\}/);
  assert.doesNotMatch(gate, /live-module-nav/);
  for (const area of ["overview", "customers", "agenda", "tracking", "finance", "messages", "reports", "management"]) {
    assert.ok(sidebar.includes('area: "' + area + '"'), "missing primary area: " + area);
  }
  assert.match(sidebar, /navItems\.filter\(\(item\) => canManage \|\| item\.area !== "management"\)/);
  assert.match(gate, /canManage=\{\["OWNER", "ADMIN"\]\.includes\(selected\.role\)\}/);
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


test("primary navigation uses the Studio RK sidebar without a duplicate legacy menu", () => {
  const sidebar = readFileSync(new URL("../src/components/StudioRkSidebar.tsx", import.meta.url), "utf8");
  assert.match(sidebar, /label: "Início"/);
  assert.match(sidebar, /label: "Alunos"/);
  assert.match(sidebar, /label: "Agenda & Presença"/);
  assert.match(sidebar, /label: "Acompanhamento"/);
  assert.match(sidebar, /label: "Financeiro"/);
  assert.match(sidebar, /label: "Comunicação"/);
  assert.match(sidebar, /label: "Relatórios"/);
  assert.match(sidebar, /label: "Administração"/);
  assert.doesNotMatch(gate, /live-module-nav/);
  assert.doesNotMatch(gate, /showMoreModules|more-modules-toggle|t\("Mais", "More"\)/);
  assert.match(gate, /!selected && <details className="live-workspace-switcher">/);
  assert.match(myDay, /Meu dia de trabalho/);
  assert.match(gate, /activeArea !== "overview"/);
});

test("mobile sidebar opens as an accessible drawer and can be dismissed", () => {
  const sidebar = readFileSync(new URL("../src/components/StudioRkSidebar.tsx", import.meta.url), "utf8");
  const topBar = readFileSync(new URL("../src/components/StudioRkTopBar.tsx", import.meta.url), "utf8");
  assert.match(topBar, /aria-expanded=\{isMobileMenuOpen\}/);
  assert.match(topBar, /aria-controls="studio-rk-sidebar"/);
  assert.match(sidebar, /id="studio-rk-sidebar"/);
  assert.match(sidebar, /studio-sidebar-backdrop/);
  assert.match(sidebar, /event\.key === "Escape"/);
  assert.match(redesignStyles, /@media \(max-width: 900px\)/);
  assert.match(redesignStyles, /\.studio-sidebar\.is-mobile-open/);
  assert.match(redesignStyles, /\.studio-sidebar-backdrop/);
  assert.match(redesignStyles, /env\(safe-area-inset-bottom\)/);
});

test("demo app exposes only the four everyday modules", () => {
  assert.match(demoApp, /displayLabel: "Início"/);
  assert.match(demoApp, /displayLabel: "Alunos"/);
  assert.match(demoApp, /displayLabel: "Dinheiro"/);
  assert.doesNotMatch(demoApp, /secondaryNavigation|tools-caption|Página institucional/);

  assert.doesNotMatch(demoApp, /showMoreModules|more-modules-toggle|t\("Mais", "More"\)|Portal do Cliente|Área do Cliente/);
  assert.doesNotMatch(demoApp, /secondary-navigation/);
});

test("tracking navigation is consolidated inside the Acompanhamento workspace", () => {
  const sidebar = readFileSync(new URL("../src/components/StudioRkSidebar.tsx", import.meta.url), "utf8");
  const hub = readFileSync(new URL("../src/components/TrackingHubPanel.tsx", import.meta.url), "utf8");
  assert.match(sidebar, /label: "Acompanhamento"/);
  assert.doesNotMatch(sidebar, /trackingSubItems|studio-subnav-list|label: "Treinos"|label: "Avalia/);
  for (const tab of ["Treinos", "Avaliações Físicas", "Nutrição", "KOVIAN IA & Decisões", "Evolução Quinzenal"]) {
    assert.ok(hub.includes(`label: "${tab}"`), `missing tracking tab: ${tab}`);
  }
});

test("live modules stay inside their selected primary and contextual navigation areas", () => {
  assert.match(gate, /data-module="finance" style=\{\{ display: activeArea === "finance" \?/);
  assert.match(gate, /data-module="services" style=\{\{ display: activeArea === "management" && managementSubArea === "services" \?/);
  assert.match(gate, /data-module="plans" style=\{\{ display: activeArea === "management" && managementSubArea === "services" \?/);
  assert.match(gate, /managementSubArea === "studio" \?/);
  assert.match(gate, /activeArea === "management" && managementSubArea === "team" \?/);
  assert.match(gate, /activeArea === "management" && managementSubArea === "audit" \?/);
  assert.match(gate, /activeArea === "agenda" && agendaSubArea === "appointments" \?/);
  assert.match(gate, /activeArea === "agenda" && agendaSubArea === "list" \?/);
  assert.match(gate, /activeArea === "agenda" && agendaSubArea === "classes" \?/);
  assert.match(gate, /activeArea === "agenda" && agendaSubArea === "settings" \?/);
});

test("agenda subnavigation remains visible on the default calendar view", () => {
  assert.match(gate, /<div className="studio-subnav-tabs agenda-subnav-tabs" role="tablist" aria-label="Áreas da agenda">/);
  assert.doesNotMatch(gate, /agenda-subnav-tabs[^>]*style=\{\{/);
  for (const key of ["appointments", "list", "classes", "credits", "settings"]) {
    assert.match(gate, new RegExp('key: "' + key + '"'));
  }
});

test("restricted roles do not see administration in either navigation or command search", () => {
  const sidebar = readFileSync(new URL("../src/components/StudioRkSidebar.tsx", import.meta.url), "utf8");
  const topBar = readFileSync(new URL("../src/components/StudioRkTopBar.tsx", import.meta.url), "utf8");
  assert.match(sidebar, /canManage = false/);
  assert.match(sidebar, /canManage \|\| item\.area !== "management"/);
  assert.match(topBar, /canManage = false/);
  assert.match(topBar, /canManage \|\| item\.key !== "management"/);
  assert.match(gate, /canManage=\{\["OWNER", "ADMIN"\]\.includes\(selected\.role\)\}/);
  assert.match(gate, /selected\.role === "OWNER" \? t\("Proprietário"/);
});
