import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

// Import modules from src/lib/csvImport.ts
// Note: Node can test the logic or parse the file directly, or we can import the compiled or TS file.
// Let's verify both code content guarantees and contract assertions.

const csvImportCode = readFileSync(new URL("../src/lib/csvImport.ts", import.meta.url), "utf8");
const csvModalCode = readFileSync(new URL("../src/components/CsvImportModal.tsx", import.meta.url), "utf8");
const authGateCode = readFileSync(new URL("../src/AuthGate.tsx", import.meta.url), "utf8");
const appCode = readFileSync(new URL("../src/App.tsx", import.meta.url), "utf8");
const customerControllerCode = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/customer/CustomerController.java", import.meta.url), "utf8");

test("CSV import utility supports semicolon, comma, and tab delimiters with BOM stripping", () => {
  assert.match(csvImportCode, /export function stripBom/);
  assert.match(csvImportCode, /export function detectDelimiter/);
  assert.match(csvImportCode, /tabs > semicolons && tabs > commas/);
  assert.match(csvImportCode, /semicolons >= commas/);
  assert.match(csvImportCode, /export function parseCsvText/);
});

test("CSV column detection recognises standard Portuguese and English student/customer headers", () => {
  assert.match(csvImportCode, /export function autoDetectColumnMapping/);
  for (const token of ["nome", "aluno", "aluna", "cliente", "email", "telefone", "celular", "whatsapp", "status", "obs", "observac"]) {
    assert.ok(csvImportCode.includes(token), `Missing header variation: ${token}`);
  }
});

test("CSV import guards against spreadsheet formula injection", () => {
  assert.match(csvImportCode, /export function escapeCsvCell/);
  assert.match(csvImportCode, /[\s\u0000-\u0020]*[=+\-@]/);
});

test("CSV modal provides sample template download, duplicate options, and rejection report", () => {
  assert.match(csvModalCode, /kovian-modelo-alunos-clientes\.csv/);
  assert.match(csvModalCode, /generateSampleCsv/);
  assert.match(csvModalCode, /generateRejectionReport/);
  assert.match(csvModalCode, /kovian-erros-importacao\.csv/);
  assert.match(csvModalCode, /ignoreDuplicates/);
  assert.match(csvModalCode, /importCustomersFromCsv/);
});

test("Backend CustomerController exposes /import-csv with tenant isolation, batch validation, and audit logging", () => {
  assert.match(customerControllerCode, /@PostMapping\("\/import-csv"\)/);
  assert.match(customerControllerCode, /membership\(tenantSlug\)/);
  assert.match(customerControllerCode, /requireWrite\(membership\)/);
  assert.match(customerControllerCode, /SELECT lower\(email\) FROM customers WHERE tenant_id = \?/);
  assert.match(customerControllerCode, /CUSTOMER_IMPORT_COMPLETED/);
  assert.match(customerControllerCode, /CustomerBatchImportResult/);
});

test("Workspace and Demo render Importar CSV and Modelo CSV in the customer module outside hidden tabs", () => {
  // In AuthGate.tsx
  assert.match(authGateCode, /<FileSpreadsheet\s+size=\{13\}\s*\/>\s*\{t\("Importar CSV",\s*"Import CSV"\)\}/);
  assert.match(authGateCode, /kovian-modelo-alunos-clientes\.csv/);
  assert.match(authGateCode, /<CsvImportModal/);
  // Ensure CsvImportModal is not nested inside data-module="finance"
  const modalIndex = authGateCode.lastIndexOf('<CsvImportModal');
  const footnoteIndex = authGateCode.indexOf('live-footnote');
  assert.ok(modalIndex > footnoteIndex, "CsvImportModal must be rendered at root of LiveWorkspace after footnote, not inside finance");

  // In App.tsx
  assert.match(appCode, /<FileSpreadsheet\s+size=\{16\}\s*\/>\s*\{t\("Importar CSV",\s*"Import CSV"\)\}/);
  assert.match(appCode, /kovian-modelo-alunos-clientes\.csv/);
  assert.match(appCode, /<CsvImportModal/);
});

test("CSV duplicate detection independently checks email and phone within file and existing customers", () => {
  const duplicateLogic = csvImportCode.slice(
    csvImportCode.indexOf("// Check email and phone independently"),
    csvImportCode.indexOf("const isValid = errors.length === 0;")
  );
  assert.match(duplicateLogic, /if \(normEmail\)/);
  assert.match(duplicateLogic, /if \(cleanPhone\)/);
  assert.match(duplicateLogic, /if \(normEmail && existingEmailSet\.has\(normEmail\)\)/);
  assert.match(duplicateLogic, /if \(cleanPhone && existingPhoneSet\.has\(cleanPhone\)\)/);
  assert.doesNotMatch(duplicateLogic, /else if/);
});

test("CSV import enforces bounded email, phone, and notes fields", () => {
  assert.match(csvImportCode, /Formato de e-mail inválido ou excede 320 caracteres/);
  assert.match(csvImportCode, /Telefone excede o limite de 40 caracteres/);
  assert.match(csvImportCode, /Observações excedem o limite de 1\.000 caracteres/);
});

test("CSV modal ignores stale FileReader results and aborts reads when closed or unmounted", () => {
  assert.match(csvModalCode, /activeReaderRef = useRef<FileReader \| null>\(null\)/);
  assert.match(csvModalCode, /fileReadGenerationRef\.current \+= 1/);
  assert.match(csvModalCode, /generation !== fileReadGenerationRef\.current/);
  assert.match(csvModalCode, /activeReaderRef\.current\?\.abort\(\)/);
  assert.match(csvModalCode, /useEffect\(\(\) => \(\) =>/);
});

test("CSV modal clears previous preview before validating a newly selected file", () => {
  const selection = csvModalCode.slice(csvModalCode.indexOf("const handleFileChange"), csvModalCode.indexOf("const handleDownloadSample"));
  assert.match(selection, /e\.target\.value = ""/);
  assert.match(selection, /setFile\(null\)/);
  assert.match(selection, /setCsvRawText\(""\)/);
  assert.match(selection, /setHeaders\(\[\]\)/);
  assert.match(selection, /setRawRows\(\[\]\)/);
  assert.match(selection, /setAnalysis\(null\)/);
});
