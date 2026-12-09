import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const sidebarSrc = readFileSync(new URL("../src/components/StudioRkSidebar.tsx", import.meta.url), "utf8");
const topbarSrc = readFileSync(new URL("../src/components/StudioRkTopBar.tsx", import.meta.url), "utf8");
const myDaySrc = readFileSync(new URL("../src/components/MyDayPanel.tsx", import.meta.url), "utf8");
const nutritionSrc = readFileSync(new URL("../src/components/NutritionModulePanel.tsx", import.meta.url), "utf8");
const reportsSrc = readFileSync(new URL("../src/components/ReportsModulePanel.tsx", import.meta.url), "utf8");
const messagesSrc = readFileSync(new URL("../src/components/MessagesModulePanel.tsx", import.meta.url), "utf8");
const assessmentsSrc = readFileSync(new URL("../src/components/PhysicalAssessmentsPanel.tsx", import.meta.url), "utf8");
const authGateSrc = readFileSync(new URL("../src/AuthGate.tsx", import.meta.url), "utf8");
const stylesSrc = readFileSync(new URL("../src/styles.css", import.meta.url), "utf8");

test("Studio RK Navigation Sidebar contains 10 required operational areas", () => {
  const requiredAreas = [
    "overview",
    "customers",
    "agenda",
    "trainer",
    "assessments",
    "nutrition",
    "finance",
    "reports",
    "messages",
    "management",
  ];

  for (const area of requiredAreas) {
    assert.ok(
      sidebarSrc.includes(`area: "${area}"`),
      `Sidebar must contain navigation item for area: ${area}`
    );
  }

  // Profile footer and signout
  assert.match(sidebarSrc, /studio-user-card/);
  assert.match(sidebarSrc, /studio-logout-button/);
  assert.match(sidebarSrc, /userName/);
});

test("Studio RK Top Bar provides global search, notifications, status pill and quick action dropdown", () => {
  // Global search
  assert.match(topbarSrc, /studio-search-input/);
  assert.match(topbarSrc, /Buscar aluno, treino ou funcionalidade/);

  // Notifications
  assert.match(topbarSrc, /studio-notifications-wrap/);
  assert.match(topbarSrc, /studio-notification-badge/);

  // Online status
  assert.match(topbarSrc, /studio-status-pill/);
  assert.match(topbarSrc, /Online/);

  // Quick action dropdown
  assert.match(topbarSrc, /Novo Atendimento/);
  assert.match(topbarSrc, /presencial/);
  assert.match(topbarSrc, /online/);
  assert.match(topbarSrc, /funcional_adulto/);
  assert.match(topbarSrc, /funcional_kids/);
  assert.match(topbarSrc, /avaliacao/);
  assert.match(topbarSrc, /retorno/);
});

test("MyDayPanel matches Fitness Dashboard reference design with 4 KPI cards, agenda, motivational card and IA banner", () => {
  // Greeting card
  assert.match(myDaySrc, /fitness-welcome-banner/);
  assert.match(myDaySrc, /Vamos fazer a diferen/);

  // 4 Top KPI Cards
  assert.match(myDaySrc, /kpi-purple/);
  assert.match(myDaySrc, /Alunos Ativos/);
  assert.match(myDaySrc, /kpi-green/);
  assert.match(myDaySrc, /Hoje/);
  assert.match(myDaySrc, /kpi-amber/);
  assert.match(myDaySrc, /Financeiro do Mês/);
  assert.match(myDaySrc, /kpi-blue/);
  assert.match(myDaySrc, /Meta do Mês/);

  // Middle section: Agenda & Motivation
  assert.match(myDaySrc, /fitness-middle-grid/);
  assert.match(myDaySrc, /fitness-agenda-card/);
  assert.match(myDaySrc, /Sua Agenda de Hoje/);
  assert.match(myDaySrc, /apt-checkin-btn/);
  assert.match(myDaySrc, /apt-noshow-btn/);
  assert.match(myDaySrc, /fitness-motivational-card/);
  assert.match(myDaySrc, /motivational-trophy-badge/);

  // Lower 3 cards
  assert.match(myDaySrc, /fitness-lower-grid/);
  assert.match(myDaySrc, /Desempenho dos Alunos/);
  assert.match(myDaySrc, /Financeiro/);
  assert.match(myDaySrc, /Próximas Ações/);

  // Bottom IA Banner
  assert.match(myDaySrc, /fitness-assistant-banner/);
  assert.match(myDaySrc, /Treinador Ruan IA/);
  assert.match(myDaySrc, /Conversar agora/);
});

test("Operational Modules (Nutrition, Reports, Messages, Assessments) are mounted in AuthGate and styled", () => {
  // AuthGate mounting
  assert.match(authGateSrc, /<PhysicalAssessmentsPanel/);
  assert.match(authGateSrc, /<NutritionModulePanel/);
  assert.match(authGateSrc, /<ReportsModulePanel/);
  assert.match(authGateSrc, /<MessagesModulePanel/);

  // Nutrition CRN compliance
  assert.match(nutritionSrc, /nutritionistApproved/);
  assert.match(nutritionSrc, /Validar CRN/);
  assert.match(nutritionSrc, /calculateTrainerNutritionTargets/);

  // Physical Assessments Pollock
  assert.match(assessmentsSrc, /Pollock 3 Dobras/);
  assert.match(assessmentsSrc, /Pollock 7 Dobras/);
  assert.match(assessmentsSrc, /Bioimpedância/);

  // Messages module with WhatsApp & AI
  assert.match(messagesSrc, /Copiar/);
  assert.match(messagesSrc, /askKoviAssistant/);

  // CSS Fitness theme
  assert.match(stylesSrc, /\.studio-app-shell/);
  assert.match(stylesSrc, /\.fitness-kpi-grid/);
  assert.match(stylesSrc, /\.fitness-agenda-card/);
  assert.match(stylesSrc, /\.fitness-assistant-banner/);
});
