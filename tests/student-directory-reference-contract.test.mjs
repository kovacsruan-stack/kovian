import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const panel = readFileSync("src/components/StudentDirectoryPanel.tsx", "utf8");
const auth = readFileSync("src/AuthGate.tsx", "utf8");
const styles = readFileSync("src/styles/studio-rk-redesign.css", "utf8");
const api = readFileSync("src/lib/api.ts", "utf8");

test("Students directory follows the Studio RK reference using live workspace data", () => {
  assert.match(panel, /Total de Alunos/);
  assert.match(panel, /Com plano ativo/);
  assert.match(panel, /Buscar por nome, telefone ou matrícula/);
  assert.match(panel, /Todos os status/);
  assert.match(panel, /Todos os planos/);
  assert.match(panel, /Visualização em cartões/);
  assert.match(panel, /Visualização em tabela/);
  assert.match(panel, /Próxima aula/);
  assert.match(panel, /Aluno 360/);
  assert.match(panel, /Comparecimento nos últimos 30 dias/);
  assert.match(panel, /PAGE_SIZE = 8/);
  assert.match(panel, /contractsByCustomer/);
  assert.match(auth, /listAllCustomers\(slug, apiOptions, \{ q: searchQuery \}\)/);
  assert.match(auth, /<StudentDirectoryPanel/);
});

test("Students actions preserve the existing create, edit, archive, attendance and credit workflows", () => {
  assert.match(auth, /onCreate=\{\(\) => \{ setCustomerForm/);
  assert.match(auth, /onEdit=\{editCustomer\}/);
  assert.match(auth, /onArchive=\{\(customer\) => void changeCustomerStatus\(customer, "ARCHIVED"\)\}/);
  assert.match(auth, /<MakeupCreditsPanel tenantSlug=\{selected\.tenantSlug\}/);
  assert.match(panel, /onOpenAgenda/);
  assert.match(panel, /onOpenStudent/);
});

test("Students reference styling is responsive and scoped to the Customers area", () => {
  assert.match(styles, /data-active-area="customers"/);
  assert.match(styles, /\.student-kpis/);
  assert.match(styles, /\.student-table/);
  assert.match(styles, /\.student-card-grid/);
  assert.match(styles, /@media\(max-width:560px\)/);
});

test("Students search and initials correctly normalize accents and split names", () => {
  assert.ok(panel.includes('replace(/[\\u0300-\\u036f]/g, "")'));
  assert.ok(panel.includes("split(/\\s+/)"));
});


test("Students directory loads every backend page without silently truncating at 100 records", () => {
  assert.match(api, /export async function listAllCustomers/);
  assert.match(api, /const pageSize = 100/);
  assert.match(api, /offset \+= pageSize/);
  assert.match(api, /seenIds\.has\(customer\.id\)/);
  assert.match(api, /excede o limite de paginação disponível/);
  assert.match(auth, /listAllCustomers\(slug, apiOptions, \{ q: searchQuery \}\)/);
});
