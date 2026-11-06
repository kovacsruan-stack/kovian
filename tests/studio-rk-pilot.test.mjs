import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import test from "node:test";

const app = await readFile(new URL("../src/App.tsx", import.meta.url), "utf8");
const entry = await readFile(new URL("../src/main.tsx", import.meta.url), "utf8");

test("Studio RK pilot uses RK identity and does not preload fake operational records", () => {
  assert.match(app, /businessName: "Studio RK", shortName: "RK", accentColor: "#16845B"/);
  assert.match(app, /const seedCustomers: Customer\[\] = \[\]/);
  assert.match(app, /const seedBookings: Booking\[\] = \[\]/);
  assert.match(app, /const seedEntries: Entry\[\] = \[\]/);
  assert.match(app, /const seedGroupSessions: GroupSession\[\] = \[\]/);
  assert.match(app, /const seedMemberships: Membership\[\] = \[\]/);
  assert.match(app, /name: "Funcional"/);
  assert.match(app, /name: "Funcional Kids"/);
  assert.match(app, /name: "Personal Trainer"/);
});

test("local persistence failures are surfaced to the operator", () => {
  assert.match(app, /kovian-demo-storage-error/);
  assert.match(app, /Não foi possível salvar/);
  assert.match(app, /window\.removeEventListener\("kovian-demo-storage-error", onStorageError\)/);
});

test("private pilot keeps its explicit local-only safety notice", () => {
  assert.match(entry, /Ambiente privado de avaliação/);
  assert.match(entry, /localStorage/);
  assert.match(entry, /Não cadastre dados reais de alunos/);
});

test("workspace backup preserves payment configuration and attendance states", () => {
  assert.match(app, /format: "kovian-demo-backup", version: 2/);
  assert.match(app, /groupSessions, demoPaymentProvider/);
  assert.match(app, /\["Confirmado", "Aguardando", "Concluído", "Cancelado", "Ausente"\]/);
  assert.match(app, /setDemoPaymentProvider\(\(data\.demoPaymentProvider as typeof demoPaymentProvider \| undefined\) \?\? "NONE"\)/);
  assert.match(app, /\[1, 2\]\.includes\(Number\(data\.version\)\)/);
});

test("customer CSV import preserves notes and allocates collision-free sequential IDs", () => {
  assert.match(app, /const nextId = prev\.reduce\(\(maxId, customer\) => Math\.max\(maxId, customer\.id\), 0\) \+ 1/);
  assert.match(app, /notes: item\.notes\?\.trim\(\) \|\| ""/);
  assert.match(app, /type Customer = \{[^\n]*notes\?: string/);
});

test("customer edit validates email, phone, duplicates, and exposes notes field", () => {
  assert.match(app, /Informe um e-mail válido ou deixe o campo vazio/);
  assert.match(app, /Informe um telefone válido com pelo menos 8 dígitos/);
  assert.match(app, /Já existe outro cliente ativo com esse e-mail ou telefone/);
  assert.match(app, /value=\{editingCustomer\.notes \?\? ""\}/);
  assert.match(app, /maxLength=\{1000\}/);
});

test("CSV sample template is tailored to Studio RK services and avoids sensitive sample notes", async () => {
  const csv = await readFile(new URL("../src/lib/csvImport.ts", import.meta.url), "utf8");
  assert.match(csv, /Turma Funcional - manhã/);
  assert.match(csv, /Turma Funcional - noite/);
  assert.match(csv, /Interesse no Funcional Kids/);
  assert.doesNotMatch(csv, /Atestado médico entregue/);
});

test("customer registration validates contact data, prevents duplicates, and assigns stable IDs", () => {
  assert.match(app, /isValidEmailAddress\(email\)/);
  assert.match(app, /phoneDigits\.length < 8/);
  assert.match(app, /const id = old\.reduce\(\(maxId, customer\) => Math\.max\(maxId, customer\.id\), 0\) \+ 1/);
  assert.match(app, /notes: form\.notes\.trim\(\)/);
  assert.match(app, /value=\{form\.notes\}/);
  assert.match(app, /notes: "", countryCode: "BR"/);
});

test("group sessions reject invalid dates, oversized titles, and enrollment after closure", () => {
  assert.match(app, /title\.length > 120/);
  assert.match(app, /isValidFutureBookingTime\(form\.groupDate, form\.groupTime, today\(\)\)/);
  assert.match(app, /Inscrições disponíveis somente para sessões agendadas/);
  assert.match(app, /const id = old\.reduce\(\(maxId, session\) => Math\.max\(maxId, session\.id\), 0\) \+ 1/);
});

test("backup import validates customer email, phone, and optional notes before restoring", () => {
  assert.match(app, /isValidEmailAddress\(c\.email\)/);
  assert.match(app, /normalizePhoneDigits\(c\.phone\)\.length >= 8/);
  assert.match(app, /c\.notes === undefined \|\| typeof c\.notes === "string" && c\.notes\.length <= 1000/);
});

test("backup validation rejects duplicate active contacts and inconsistent group rosters", () => {
  assert.match(app, /const uniqueActiveContacts = uniqueStrings\(activeNames\) && uniqueStrings\(activeEmails\) && uniqueStrings\(activePhones\)/);
  assert.match(app, /!uniqueActiveContacts/);
  assert.match(app, /g\.enrolledCustomers\.length <= g\.capacity/);
  assert.match(app, /g\.attendedCustomers\.every\(name => \(g\.enrolledCustomers as string\[\]\)\.includes\(name\)\)/);
  assert.match(app, /!g\.waitlistCustomers\.some\(name => \(g\.enrolledCustomers as string\[\]\)\.includes\(name\)\)/);
});

test("operational records use collision-free sequential IDs rather than millisecond timestamps", () => {
  assert.doesNotMatch(app, /id: Date\.now\(\)/);
  assert.match(app, /const id = old\.reduce\(\(maxId, booking\) => Math\.max\(maxId, booking\.id\), 0\) \+ 1/);
  assert.match(app, /const id = old\.reduce\(\(maxId, entry\) => Math\.max\(maxId, entry\.id\), 0\) \+ 1/);
  assert.match(app, /const id = old\.reduce\(\(maxId, service\) => Math\.max\(maxId, service\.id\), 0\) \+ 1/);
  assert.match(app, /const id = old\.reduce\(\(maxId, membership\) => Math\.max\(maxId, membership\.id\), 0\) \+ 1/);
});

test("customer restoration cannot reintroduce duplicate active contact details", () => {
  assert.match(app, /Não foi possível restaurar: outro cliente ativo já utiliza esse nome, e-mail ou telefone/);
  assert.match(app, /item\.countryCode === customer\.countryCode && normalizePhoneDigits\(item\.phone\) === phoneDigits/);
});

test("editing appointments revalidates customer, service, future time, and conflicts", () => {
  const editBooking = app.slice(app.indexOf("const saveEditedBooking"), app.indexOf("const updateBookingStatus"));
  assert.match(editBooking, /customer\.status !== "Arquivado"/);
  assert.match(editBooking, /service\.active !== false/);
  assert.match(editBooking, /isValidFutureBookingTime\(editingBooking\.date, editingBooking\.time, today\(\)\)/);
  assert.match(editBooking, /hasBookingConflict/);
});

test("finance entry validation covers description, amount, and date", () => {
  const saveForm = app.slice(app.indexOf("const saveForm"), app.indexOf("const removeCustomer"));
  assert.ok(saveForm.includes("description.length > 140"));
  assert.ok(saveForm.includes("amount <= 0"));
  assert.ok(saveForm.includes("parseCalendarDate(form.date) === null"));
});

test("service editing enforces unique names and catalog bounds", () => {
  const editService = app.slice(app.indexOf("const saveEditedService"), app.indexOf("const saveEditedBooking"));
  assert.ok(editService.includes("service.id !== editingService.id"));
  assert.ok(editService.includes("editingService.duration > 1440"));
  assert.ok(editService.includes("editingService.category.trim().length > 80"));
  assert.ok(editService.includes("editingService.price < 0"));
});

test("membership creation validates interval and calendar dates", () => {
  const saveForm = app.slice(app.indexOf("const saveForm"), app.indexOf("const removeCustomer"));
  assert.ok(saveForm.includes('["Semanal", "Mensal", "Trimestral", "Anual"].includes(form.billingInterval)'));
  assert.ok(saveForm.includes("parseCalendarDate(form.date) === null"));
  assert.ok(saveForm.includes("parseCalendarDate(form.endsOn) === null"));
});

test("renaming a customer keeps booking, membership, and group-session references consistent", () => {
  assert.match(app, /const previousName = currentCustomer\.name/);
  assert.match(app, /setBookings\(old => old\.map\(item => item\.customer === previousName/);
  assert.match(app, /setMemberships\(old => old\.map\(item => item\.customer === previousName/);
  assert.match(app, /enrolledCustomers: item\.enrolledCustomers\.map\(value => value === previousName/);
  assert.match(app, /waitlistCustomers: item\.waitlistCustomers\.map\(value => value === previousName/);
  assert.match(app, /attendedCustomers: item\.attendedCustomers\.map\(value => value === previousName/);
  assert.match(app, /Já existe outro cliente ativo com esse nome/);
});

test("customer names remain unique across active records and backup restore", () => {
  assert.ok(app.includes("Já existe outro cliente ativo com esse nome"));
  assert.ok(app.includes("uniqueStrings(activeNames)"));
  assert.ok(app.includes("activeNames = activeCustomers.map"));
});
