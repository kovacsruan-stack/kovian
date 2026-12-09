import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync, existsSync } from "node:fs";

test("Etapa E: StudioRkSidebar consolidates navigation into 8 primary areas with contextual subareas", () => {
  const sidebarPath = new URL("../src/components/StudioRkSidebar.tsx", import.meta.url);
  assert.ok(existsSync(sidebarPath), "StudioRkSidebar.tsx must exist");

  const src = readFileSync(sidebarPath, "utf8");
  // 8 canonical areas
  assert.match(src, /label: "Início"/);
  assert.match(src, /label: "Alunos"/);
  assert.match(src, /label: "Agenda & Presença"/);
  assert.match(src, /label: "Acompanhamento"/);
  assert.match(src, /label: "Financeiro"/);
  assert.match(src, /label: "Comunicação"/);
  assert.match(src, /label: "Relatórios"/);
  assert.match(src, /label: "Administração"/);

  // Tracking subareas live only inside TrackingHubPanel, avoiding duplicate routes in the sidebar.
  assert.doesNotMatch(src, /trackingSubItems|studio-subnav-list/);
  const trackingSrc = readFileSync(new URL("../src/components/TrackingHubPanel.tsx", import.meta.url), "utf8");
  for (const tab of ["Treinos", "Avaliações Físicas", "Nutrição", "KOVIAN IA & Decisões", "Evolução Quinzenal"]) {
    assert.ok(trackingSrc.includes(`label: "${tab}"`), `missing contextual tracking tab: ${tab}`);
  }
});

test("Etapa E: TrackingHubPanel unifies workouts, physical assessments, nutrition, IA, and evolution", () => {
  const hubPath = new URL("../src/components/TrackingHubPanel.tsx", import.meta.url);
  assert.ok(existsSync(hubPath), "TrackingHubPanel.tsx must exist");

  const src = readFileSync(hubPath, "utf8");
  assert.match(src, /export const TrackingHubPanel/);
  assert.match(src, /TrainerModulePanel/);
  assert.match(src, /PhysicalAssessmentsPanel/);
  assert.match(src, /NutritionModulePanel/);
  assert.match(src, /KovianAiEvolutionPanel/);
  assert.match(src, /FortnightlyCheckinsPanel/);

  // Contextual student selector in header
  assert.match(src, /selectedCustomerId/);
  assert.match(src, /Ver Aluno 360°/);
});

test("Etapa E: AuthGate wires all shortcuts across Dashboard, Agenda, Roster, and Student 360", () => {
  const authGatePath = new URL("../src/AuthGate.tsx", import.meta.url);
  const src = readFileSync(authGatePath, "utf8");

  // Mounts TrackingHubPanel
  assert.match(src, /const TrackingHubPanel = lazy\(/);
  assert.match(src, /<TrackingHubPanel/);

  // MyDay shortcuts
  assert.match(src, /onNavigateToCustomers/);
  assert.match(src, /onNavigateToMessages/);
  assert.match(src, /onNavigateToStudent360/);

  // SessionAttendancePanel opens Student 360 directly
  assert.match(src, /onOpenStudent360=\{handleOpenStudent360\}/);

  // Tracking child modules must remain visible inside the integrated hub.
  const stylesSrc = readFileSync(new URL("../src/styles.css", import.meta.url), "utf8");
  const trackingSrc = readFileSync(new URL("../src/components/TrackingHubPanel.tsx", import.meta.url), "utf8");
  assert.doesNotMatch(stylesSrc, /\.live-content\[data-active-area="tracking"\] \[data-module\]:not\(\[data-module="tracking"\]\)/);
  assert.match(trackingSrc, /data-submodule="workouts"/);
  assert.match(trackingSrc, /data-submodule="assessments"/);
  assert.match(trackingSrc, /data-submodule="nutrition"/);
});

test("Etapa E: SessionAttendancePanel supports direct 1-click navigation to Student 360", () => {
  const attendancePath = new URL("../src/components/SessionAttendancePanel.tsx", import.meta.url);
  const src = readFileSync(attendancePath, "utf8");

  assert.match(src, /onOpenStudent360\?: \(customerId: string\) => void/);
  assert.match(src, /onOpenStudent360\(enrollment\.customerId\)/);
});

test("Etapa E (Fase E4): Agenda & Presença organizes appointments, rosters, 1-click check-in, and makeup credits", () => {
  const authGateSrc = readFileSync(new URL("../src/AuthGate.tsx", import.meta.url), "utf8");
  const stylesSrc = readFileSync(new URL("../src/styles.css", import.meta.url), "utf8");

  // Subarea state and tabs
  assert.match(authGateSrc, /agendaSubArea/);
  assert.match(authGateSrc, /Calendário/);
  assert.match(authGateSrc, /Lista de atendimentos/);
  assert.match(authGateSrc, /Turmas/);
  assert.match(authGateSrc, /Reposições/);
  assert.match(authGateSrc, /Configurações/);
  assert.match(authGateSrc, /OperationalCalendar/);

  // Scoped CSS preserves makeup-credits visibility in agenda
  assert.ok(stylesSrc.includes('.live-content[data-active-area="agenda"] [data-module]:not([data-module="agenda"]):not([aria-labelledby="makeup-credits-title"])'));
});

test("Etapa E (Fase E6): Central de Comunicação provides delivery status filters, sandbox badge, and Student 360 link", () => {
  const messagesSrc = readFileSync(new URL("../src/components/MessagesModulePanel.tsx", import.meta.url), "utf8");
  const authGateSrc = readFileSync(new URL("../src/AuthGate.tsx", import.meta.url), "utf8");

  // Status filters
  assert.match(messagesSrc, /deliveryStatusFilter/);
  assert.match(messagesSrc, /Na fila/);
  assert.match(messagesSrc, /Enviadas/);
  assert.match(messagesSrc, /Entregues/);
  assert.match(messagesSrc, /Lidas/);
  assert.match(messagesSrc, /Falhas/);

  // Sandbox security notice
  assert.match(messagesSrc, /Sandbox Seguro: Disparos reais bloqueados em homologação/);

  // Cryptographic idempotency & area-code phone matching
  assert.match(messagesSrc, /crypto\?\.randomUUID/);
  assert.match(messagesSrc, /normCust\.slice\(-10\) === normConv\.slice\(-10\)/);

  // Student 360 link from active conversation contact
  assert.match(messagesSrc, /onOpenStudent360/);
  assert.match(messagesSrc, /Ver Aluno 360°/);
  assert.match(authGateSrc, /<MessagesModulePanel[\s\S]*?onOpenStudent360=\{handleOpenStudent360\}/);
});

test("Etapa E (Fase E7): Administração organizes settings into 6 operational subtabs without code duplication", () => {
  const authGateSrc = readFileSync(new URL("../src/AuthGate.tsx", import.meta.url), "utf8");

  // Subarea state and tabs
  assert.match(authGateSrc, /managementSubArea/);
  assert.match(authGateSrc, /Studio RK & Marca/);
  assert.match(authGateSrc, /Serviços & Planos/);
  assert.match(authGateSrc, /Equipe & Acessos/);
  assert.match(authGateSrc, /Desktop & Atualizações/);
  assert.match(authGateSrc, /Integrações & MCP/);
  assert.match(authGateSrc, /Auditoria & Segurança/);

  // Preserves existing modules
  assert.match(authGateSrc, /data-module="services"/);
  assert.match(authGateSrc, /data-module="plans"/);
  assert.match(authGateSrc, /data-module="management"/);
  assert.match(authGateSrc, /<AutoUpdateSettingsPanel/);
  assert.match(authGateSrc, /<McpConnectionManagerPanel/);
});

test("Etapa E (Fase E8): Relatórios & Indicadores consolidates 4 analytical tabs consuming live workspace data", () => {
  const reportsSrc = readFileSync(new URL("../src/components/ReportsModulePanel.tsx", import.meta.url), "utf8");

  assert.match(reportsSrc, /activeTab === "students"/);
  assert.match(reportsSrc, /activeTab === "training"/);
  assert.match(reportsSrc, /activeTab === "finance"/);
  assert.match(reportsSrc, /activeTab === "business"/);
  assert.match(reportsSrc, /retentionRate/);
  assert.match(reportsSrc, /attendanceRate/);
  assert.match(reportsSrc, /totalInvoiced/);
  assert.match(reportsSrc, /handleExportCsv/);
  assert.match(reportsSrc, /Exportar CSV/);
  assert.match(reportsSrc, /sanitizeCsvCell/);
  assert.match(reportsSrc, /\^\[\\u0000-\\u0020\]\*\[=\+\\-@\]/);
});

test("Etapa E.1: Backend Security Remediation — Student 360 Authorization, TOCTOU Defense, and Form Type Boundary", () => {
  const customerCtrlSrc = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/customer/CustomerController.java", import.meta.url), "utf8");
  assert.match(customerCtrlSrc, /requireStudent360Access\(membership\)/);
  assert.match(customerCtrlSrc, /requireStudent360Access[\s\S]*?!List\.of\("OWNER", "ADMIN", "MANAGER", "STAFF"\)\.contains\(membership\.role\(\)\)/);

  const recoServiceSrc = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/trainer/TrainerRecommendationService.java", import.meta.url), "utf8");
  assert.match(recoServiceSrc, /SET status = 'APPROVED'[\s\S]*?WHERE id = \? AND tenant_id = \? AND status = 'PENDING'/);
  assert.match(recoServiceSrc, /SET status = 'EDITED_AND_APPROVED'[\s\S]*?WHERE id = \? AND tenant_id = \? AND status = 'PENDING'/);
  assert.match(recoServiceSrc, /SET status = 'REJECTED'[\s\S]*?WHERE id = \? AND tenant_id = \? AND status = 'PENDING'/);
  assert.match(recoServiceSrc, /if \(rows != 1\) \{/);

  const tokenServiceSrc = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/trainer/AssessmentTokenService.java", import.meta.url), "utf8");
  assert.doesNotMatch(tokenServiceSrc, /public boolean consumeToken\(UUID tokenId\)\s*\{/);
  assert.match(tokenServiceSrc, /public boolean consumeToken\(UUID tokenId, String expectedFormType\)/);
});
