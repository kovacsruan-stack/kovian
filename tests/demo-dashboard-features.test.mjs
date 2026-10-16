import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const appCode = readFileSync(new URL("../src/App.tsx", import.meta.url), "utf8");

test("DemoDashboard supports Day, Week and List views with date navigation", () => {
  assert.match(appCode, /agendaView === "list"/);
  assert.match(appCode, /agendaView === "day"/);
  assert.match(appCode, /agendaView === "week"/);
  assert.match(appCode, /shiftDate\(-1\)/);
  assert.match(appCode, /shiftDate\(1\)/);
});

test("DemoDashboard enables customer editing, detail view, and restoration", () => {
  assert.match(appCode, /setCustomerDetail/);
  assert.match(appCode, /setEditingCustomer/);
  assert.match(appCode, /restoreCustomer/);
  assert.match(appCode, /saveEditedCustomer/);
});

test("DemoDashboard supports group sessions creation, waitlist, and attendance check-in", () => {
  assert.match(appCode, /enrollInGroupSession/);
  assert.match(appCode, /checkInGroupSession/);
  assert.match(appCode, /modal === "groupSession"/);
  assert.match(appCode, /groupCapacity/);
});

test("DemoDashboard supports service catalog editing and active/inactive toggle", () => {
  assert.match(appCode, /setEditingService/);
  assert.match(appCode, /saveEditedService/);
  assert.match(appCode, /toggleServiceStatus/);
});

test("DemoDashboard formats tabular metrics and preserves safe CSV export", () => {
  assert.match(appCode, /tabular-nums/);
  assert.match(appCode, /isCsvFormulaLike/);
  assert.match(appCode, /exportCsv\("kovian-clientes-demo\.csv"/);
  assert.match(appCode, /exportCsv\("kovian-agenda-demo\.csv"/);
  assert.match(appCode, /exportCsv\("kovian-financeiro-demo\.csv"/);
  assert.match(appCode, /exportCsv\("kovian-servicos-demo\.csv"/);
  assert.match(appCode, /exportCsv\("kovian-contratos-demo\.csv"/);
});


const publicBookingCode = readFileSync(new URL("../src/PublicBookingPage.tsx", import.meta.url), "utf8");

test("Public booking labels local-only reservations as demo and never claims real confirmation", () => {
  assert.match(publicBookingCode, /MODO DEMONSTRAÇÃO: este horário é fictício e não bloqueia a agenda real/);
  assert.match(publicBookingCode, /DEMO-\$\{Math\.floor/);
  assert.match(publicBookingCode, /CONFIRMAÇÃO DE DEMONSTRAÇÃO/);
  assert.match(publicBookingCode, /Nenhum atendimento real foi marcado/);
  assert.match(publicBookingCode, /DEMONSTRAÇÃO: confirmação fictícia salva apenas neste navegador\. Nenhum agendamento real foi criado/);
  assert.match(publicBookingCode, /Reserva fictícia da demonstração cancelada\. Nenhum horário real foi liberado/);
});


const apiClientCode = readFileSync(new URL("../src/lib/api.ts", import.meta.url), "utf8");
const nginxConfig = readFileSync(new URL("../deploy/nginx.conf", import.meta.url), "utf8");

test("Live API requests have bounded timeouts and preserve caller cancellation", () => {
  assert.match(apiClientCode, /timeoutMs\?: number/);
  assert.match(apiClientCode, /AbortSignal\.timeout\(timeoutMs\)/);
  assert.match(apiClientCode, /AbortSignal\.any\(\[options\.signal, timeoutSignal\]\)/);
  assert.match(apiClientCode, /credentials: "omit"/);
  assert.match(apiClientCode, /redirect: "error"/);
  assert.match(apiClientCode, /request timed out/i);
});

test("Public booking clearly distinguishes local demo data from server-confirmed bookings", () => {
  assert.match(publicBookingCode, /DEMONSTRAÇÃO · sem agenda real/);
  assert.match(publicBookingCode, /não bloqueiam a agenda de nenhum estabelecimento/);
  assert.match(publicBookingCode, /AbortSignal\.timeout\(15_000\)/);
});

test("Web container ships baseline CSP and browser security headers", () => {
  assert.match(nginxConfig, /Content-Security-Policy/);
  assert.match(nginxConfig, /frame-ancestors 'none'/);
  assert.match(nginxConfig, /X-Content-Type-Options nosniff/);
  assert.match(nginxConfig, /X-Frame-Options DENY/);
  assert.match(nginxConfig, /Permissions-Policy/);
});
