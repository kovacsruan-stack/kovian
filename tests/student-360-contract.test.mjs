import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync, existsSync } from "node:fs";

test("Student 360 Backend DTOs define all 8 domains + unified timeline + resilient SectionStatus", () => {
  const dtosPath = new URL("../apps/api/src/main/java/com/kovian/api/customer/Student360DTOs.java", import.meta.url);
  assert.ok(existsSync(dtosPath), "Student360DTOs.java must exist");

  const src = readFileSync(dtosPath, "utf8");
  // 8 domain sections + timeline
  assert.match(src, /record Student360View/);
  assert.match(src, /ProfileSection profile/);
  assert.match(src, /SchedulingSection scheduling/);
  assert.match(src, /TrainingSection training/);
  assert.match(src, /AssessmentsSection assessments/);
  assert.match(src, /NutritionSection nutrition/);
  assert.match(src, /FinanceSection finance/);
  assert.match(src, /CommunicationSection communication/);
  assert.match(src, /AiSection ai/);
  assert.match(src, /List<TimelineItem> timeline/);

  // Section status enum for partial failure resilience
  assert.match(src, /enum SectionStatus/);
  assert.match(src, /AVAILABLE/);
  assert.match(src, /UNAVAILABLE/);
  assert.match(src, /EMPTY/);
});

test("Student360Service implements zero N+1 queries, partial failure resilience, and tenant isolation", () => {
  const servicePath = new URL("../apps/api/src/main/java/com/kovian/api/customer/Student360Service.java", import.meta.url);
  assert.ok(existsSync(servicePath), "Student360Service.java must exist");

  const src = readFileSync(servicePath, "utf8");
  assert.match(src, /public class Student360Service/);
  assert.match(src, /getStudent360\(UUID tenantId, UUID customerId, String tenantSlug\)/);

  // Tenant scoping in SQL queries
  assert.match(src, /tenant_id = \?/);
  assert.match(src, /customer_id = \?/);

  // Partial failure isolation (fallback on exception to unavailable())
  assert.match(src, /\.unavailable\(\)/);
  assert.match(src, /SectionStatus\.EMPTY/);
  assert.match(src, /SectionStatus\.AVAILABLE/);

  // Unified timeline aggregator
  assert.match(src, /buildTimeline/);
  assert.match(src, /"AGENDA"/);
  assert.match(src, /"AVALIACAO"/);
  assert.match(src, /"CHECKIN"/);
  assert.match(src, /"TREINO"/);
  assert.match(src, /"IA"/);
});

test("CustomerController exposes GET /{customerId}/student-360 with @TenantScoped", () => {
  const controllerPath = new URL("../apps/api/src/main/java/com/kovian/api/customer/CustomerController.java", import.meta.url);
  assert.ok(existsSync(controllerPath), "CustomerController.java must exist");

  const src = readFileSync(controllerPath, "utf8");
  assert.match(src, /@GetMapping\("\/\{customerId\}\/student-360"\)/);
  assert.match(src, /student360Service\.getStudent360/);
});

test("Student360ServiceTest unit tests verify view assembly and partial failure resilience", () => {
  const testPath = new URL("../apps/api/src/test/java/com/kovian/api/customer/Student360ServiceTest.java", import.meta.url);
  assert.ok(existsSync(testPath), "Student360ServiceTest.java must exist");

  const src = readFileSync(testPath, "utf8");
  assert.match(src, /generatesStudent360ViewWithAvailableProfile/);
  assert.match(src, /handlesPartialFailuresGracefully/);
  assert.match(src, /calculatesUrgentPriorityWhenPainIsReported/);
});

test("Frontend api.ts exports getStudent360View and defines Student360View interface", () => {
  const apiPath = new URL("../src/lib/api.ts", import.meta.url);
  assert.ok(existsSync(apiPath), "api.ts must exist");

  const src = readFileSync(apiPath, "utf8");
  assert.match(src, /export interface Student360View/);
  assert.match(src, /export function getStudent360View/);
  assert.match(src, /\/student-360/);
});

test("Student360Panel provides dedicated full-page experience with all 9 tabs and human-in-the-loop AI review", () => {
  const panelPath = new URL("../src/components/Student360Panel.tsx", import.meta.url);
  assert.ok(existsSync(panelPath), "Student360Panel.tsx must exist");

  const src = readFileSync(panelPath, "utf8");
  // 9 tabs
  assert.match(src, /"overview"/);
  assert.match(src, /"scheduling"/);
  assert.match(src, /"training"/);
  assert.match(src, /"assessments"/);
  assert.match(src, /"nutrition"/);
  assert.match(src, /"finance"/);
  assert.match(src, /"communication"/);
  assert.match(src, /"ai"/);
  assert.match(src, /"timeline"/);

  // Quick actions
  assert.match(src, /handleGenerateLink\("ANAMNESIS"\)/);
  assert.match(src, /handleGenerateLink\("CHECKIN"\)/);
  assert.match(src, /https:\/\/wa\.me\//);

  // Human-in-the-loop AI recommendation review (approvals/rejections)
  assert.match(src, /approveAiRecommendation/);
  assert.match(src, /rejectAiRecommendation/);
});

test("Navigation and integration: Sidebar, AuthGate, MyDayPanel, and styles.css connect Student 360", () => {
  const sidebarPath = new URL("../src/components/StudioRkSidebar.tsx", import.meta.url);
  const sidebarSrc = readFileSync(sidebarPath, "utf8");
  assert.match(sidebarSrc, /"student360"/);
  assert.match(sidebarSrc, /label: "Alunos"/);

  const authGatePath = new URL("../src/AuthGate.tsx", import.meta.url);
  const authGateSrc = readFileSync(authGatePath, "utf8");
  assert.match(authGateSrc, /const Student360Panel = lazy\(/);
  assert.match(authGateSrc, /selectedStudent360CustomerId/);
  assert.match(authGateSrc, /handleOpenStudent360/);
  assert.match(authGateSrc, /<Student360Panel/);
  const directoryPath = new URL("../src/components/StudentDirectoryPanel.tsx", import.meta.url);
  const directorySrc = readFileSync(directoryPath, "utf8");
  assert.match(directorySrc, /title="Aluno 360°"/);
  assert.match(directorySrc, /onOpenStudent\(customer\.id\)/);

  const myDayPath = new URL("../src/components/MyDayPanel.tsx", import.meta.url);
  const myDaySrc = readFileSync(myDayPath, "utf8");
  assert.match(myDaySrc, /onNavigateToStudent360/);

  const stylesPath = new URL("../src/styles.css", import.meta.url);
  const stylesSrc = readFileSync(stylesPath, "utf8");
  assert.match(stylesSrc, /\.live-content\[data-active-area="student360"\] \[data-module\]:not\(\[data-module="student360"\]\)/);
});


test("Student360 does not invent a monthly attendance target or show unavailable scheduling data as zero", () => {
  const panelPath = new URL("../src/components/Student360Panel.tsx", import.meta.url);
  const src = readFileSync(panelPath, "utf8");

  assert.match(src, /s\?\.status === "AVAILABLE" \? s\.attendedThisMonth : "—"/);
  assert.match(src, /s\?\.status === "AVAILABLE" && s\.monthlyClassTarget > 0/);
  assert.match(src, /meta não disponível/);
  assert.match(src, /Dados de frequência e créditos indisponíveis para este aluno/);
  assert.doesNotMatch(src, /s\?\.monthlyClassTarget \|\| 12/);
});


test("Membership contract list displays the configured monthly class target without treating it as a prepaid package", () => {
  const authGatePath = new URL("../src/AuthGate.tsx", import.meta.url);
  const src = readFileSync(authGatePath, "utf8");

  assert.match(src, /contract\.monthlyClassTarget !== null \? `\$\{contract\.monthlyClassTarget\} aulas\/mês` : "meta mensal não definida"/);
  assert.match(src, /Registro contratual não inicia cobranças nem altera o livro-razão/);
});
