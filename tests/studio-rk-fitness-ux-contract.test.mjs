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

test("Studio RK Navigation Sidebar follows the consolidated reference areas", () => {
  const requiredAreas = [
    "overview",
    "customers",
    "agenda",
    "tracking",
    "finance",
    "messages",
    "reports",
    "management",
  ];

  for (const area of requiredAreas) {
    assert.ok(
      sidebarSrc.includes(`area: "${area}"`),
      `Sidebar must contain reference navigation area: ${area}`
    );
  }
  assert.match(sidebarSrc, /label: "Agenda & Presença"/);
  assert.match(sidebarSrc, /label: "Acompanhamento"/);
  assert.match(sidebarSrc, /label: "Comunicação"/);
  assert.match(sidebarSrc, /label: "Administração"/);
  assert.doesNotMatch(sidebarSrc, /trackingSubItems|label: "Treinos"|label: "Avaliações"|label: "Mensagens"|label: "Configurações"/);
  assert.match(sidebarSrc, /"assessments"/);
  assert.match(authGateSrc, /<TrackingHubPanel/);

  // Profile footer and signout
  assert.match(sidebarSrc, /studio-user-card/);
  assert.match(sidebarSrc, /studio-logout-button/);
  assert.match(sidebarSrc, /userName/);
});


test("Nutrition plans require real measurements and bind calculations to the same student", () => {
  assert.match(nutritionSrc, /const \[calcCustomerId, setCalcCustomerId\] = useState\(""\)/);
  assert.match(nutritionSrc, /const \[calcWeight, setCalcWeight\] = useState\(""\)/);
  assert.match(nutritionSrc, /const \[calcHeight, setCalcHeight\] = useState\(""\)/);
  assert.match(nutritionSrc, /const \[calcAge, setCalcAge\] = useState\(""\)/);
  assert.match(nutritionSrc, /calcCustomerId !== selectedCustomerId/);
  assert.match(nutritionSrc, /if \(!calcResult \|\| !calcGoal/);
  assert.match(nutritionSrc, /weightKg,/);
  assert.match(nutritionSrc, /heightCm,/);
  assert.match(nutritionSrc, /ageYears,/);
  assert.match(nutritionSrc, /calcResult\.targetKcal/);
  assert.match(nutritionSrc, /calcResult\.proteinG/);
  assert.match(nutritionSrc, /calcResult\.fatG/);
  assert.match(nutritionSrc, /calcResult\.carbsG/);
  assert.match(nutritionSrc, /proteinAndFatCalories > targetKcal/);
  assert.match(nutritionSrc, /dailyCaloriesKcal\.trim\(\)/);
  assert.doesNotMatch(nutritionSrc, /parseFloat\(calcWeight\) \|\| 75/);
  assert.doesNotMatch(nutritionSrc, /Math\.round\(10 \* weight \+ 6\.25 \* 170 - 5 \* 28 \+ 5\)/);
  assert.match(nutritionSrc, /setCalcResult\(null\)/);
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
  assert.match(nutritionSrc, /Registrar validação/);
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


test("Studio RK authenticated UI styles every component class used by its sidebar, topbar and dashboard", () => {
  const requiredSelectors = [
    ".studio-sidebar-header",
    ".studio-brand-mark",
    ".studio-nav-link",
    ".studio-nav-link.is-active",
    ".studio-nav-icon",
    ".studio-nav-label",
    ".studio-logout-button",
    ".studio-topbar-left",
    ".studio-topbar-right",
    ".studio-search-bar",
    ".studio-icon-button",
    ".studio-primary-action-btn",
    ".studio-notifications-dropdown",
    ".studio-action-dropdown",
    ".fitness-welcome-banner",
    ".fitness-welcome-text",
    ".fitness-refresh-btn",
    ".fitness-cta-button",
    ".fitness-kpi-grid",
    ".fitness-card",
    ".kpi-value",
    ".fitness-middle-grid",
    ".fitness-appointment-row",
    ".apt-checkin-btn",
    ".fitness-motivational-card",
    ".fitness-lower-grid",
    ".fitness-assistant-banner",
  ];

  for (const selector of requiredSelectors) {
    assert.ok(
      stylesSrc.includes(selector),
      `styles.css must define the rendered component selector ${selector}`,
    );
  }
});


test("Studio RK dashboard refinement includes date context, keyboard-accessible KPI navigation and responsive layouts", () => {
  assert.match(myDaySrc, /fitness-date-chip/);
  assert.match(myDaySrc, /todayLabel/);
  assert.match(myDaySrc, /function handleKeyboardActivation/);
  assert.equal((myDaySrc.match(/onKeyDown=\{\(event\) => handleKeyboardActivation/g) ?? []).length, 4);

  for (const selector of [
    ".studio-user-card",
    ".studio-user-avatar",
    ".fitness-date-chip",
    ".fitness-welcome-banner::before",
    ".studio-subnav-list::before",
  ]) {
    assert.ok(stylesSrc.includes(selector), `Missing visual refinement: ${selector}`);
  }

  assert.match(stylesSrc, /@media \(max-width: 680px\)/);
  assert.match(stylesSrc, /grid-template-columns: repeat\(2, minmax\(0, 1fr\)\)/);
  assert.match(stylesSrc, /prefers-reduced-motion: reduce/);
});


test("Unified module design system defines responsive, accessible and consistent operational controls", () => {
  const requiredSelectors = [
    ".studio-module-panel > .studio-panel-heading",
    ".studio-module-panel .live-panel",
    ".studio-module-panel .live-panel-title",
    ".studio-module-panel .live-empty-state",
    ".studio-module-panel .live-inline-form",
    ".studio-module-panel .live-row-actions",
    ".studio-module-panel :is(input, select, textarea):focus-visible",
    ".studio-module-panel :is(button, a[role=\"button\"]):focus-visible",
    ".studio-module-panel .live-modal",
  ];

  for (const selector of requiredSelectors) {
    assert.ok(stylesSrc.includes(selector), `Missing unified module UI selector: ${selector}`);
  }

  assert.match(stylesSrc, /@media \(max-width: 760px\)/);
  assert.match(stylesSrc, /overscroll-behavior-inline: contain/);
  assert.match(stylesSrc, /prefers-reduced-motion: reduce/);
  assert.match(stylesSrc, /@keyframes kovian-module-enter/);
});


test("Tracking Hub, Trainer and Student 360 share the Studio RK visual language", () => {
  const trackingSrc = readFileSync(new URL("../src/components/TrackingHubPanel.tsx", import.meta.url), "utf8");
  const student360Src = readFileSync(new URL("../src/components/Student360Panel.tsx", import.meta.url), "utf8");
  const trainerSrc = readFileSync(new URL("../src/components/TrainerModulePanel.tsx", import.meta.url), "utf8");

  assert.match(trackingSrc, /tracking-hub-shell/);
  assert.match(student360Src, /student-360-container/);
  assert.match(trainerSrc, /data-module="trainer"/);

  for (const selector of [
    ".tracking-hub-shell .tracking-hub-header",
    ".tracking-hub-shell .tracking-subtabs-nav button",
    ".student-360-container > :first-child",
    ".live-panel[data-module=\"trainer\"]",
  ]) {
    assert.ok(stylesSrc.includes(selector), `Missing cross-module refinement: ${selector}`);
  }
});


test("TopBar menus close on outside interaction and Escape, with accessible trigger relationships", () => {
  assert.match(topbarSrc, /notificationsRef/);
  assert.match(topbarSrc, /actionMenuRef/);
  assert.match(topbarSrc, /document\.addEventListener\("pointerdown"/);
  assert.match(topbarSrc, /event\.key !== "Escape"/);
  assert.match(topbarSrc, /aria-controls=\{notificationsId\}/);
  assert.match(topbarSrc, /aria-controls=\{actionMenuId\}/);
  assert.match(topbarSrc, /notificationsTriggerRef\.current\?\.focus\(\)/);
  assert.match(topbarSrc, /actionTriggerRef\.current\?\.focus\(\)/);
  assert.match(stylesSrc, /@media \(max-width: 560px\)/);
  assert.match(stylesSrc, /max-height: min\(70vh, 520px\)/);
});


test("Sidebar does not fabricate profile or unread-message data and supports Escape on mobile", () => {
  assert.match(sidebarSrc, /userName = "Studio RK"/);
  assert.match(sidebarSrc, /userRole = "Equipe"/);
  assert.match(sidebarSrc, /unreadMessagesCount = 0/);
  assert.match(sidebarSrc, /item\.badge > 99 \? "99\+" : item\.badge/);
  assert.match(sidebarSrc, /event\.key === "Escape"/);
  assert.match(sidebarSrc, /document\.addEventListener\("keydown", handleKeyDown\)/);
  assert.match(sidebarSrc, /aria-current=\{isActive \? "page" : undefined\}/);
});


test("Backend connection indicator never reports online before a successful health check", () => {
  assert.match(authGateSrc, /useState<"online" \| "offline" \| "checking">\("checking"\)/);
  assert.match(authGateSrc, /setConnectionStatus\("offline"\)/);
  assert.match(authGateSrc, /AbortController/);
  assert.match(authGateSrc, /cache: "no-store"/);
  assert.match(authGateSrc, /setTimeout\(\(\) => void checkHealth\(\), 30000\)/);
  assert.match(topbarSrc, /connectionStatus === "checking" \? "Verificando…"/);
  assert.match(topbarSrc, /role="status"/);
  assert.match(topbarSrc, /effectiveCount > 99 \? "99\+" : effectiveCount/);
  assert.match(topbarSrc, /aria-label=\{\`Notificações: \${effectiveCount} pendentes\`\}/);
  assert.match(stylesSrc, /\.studio-status-pill\.is-checking/);
  assert.match(stylesSrc, /\.studio-status-pill\.is-offline/);
});


const studioReferenceStylesSrc = readFileSync(new URL("../src/styles/studio-rk-redesign.css", import.meta.url), "utf8");
const studentDirectorySrc = readFileSync(new URL("../src/components/StudentDirectoryPanel.tsx", import.meta.url), "utf8");

test("Studio RK pages keep the consolidated navigation and reference page composition", () => {
  assert.match(sidebarSrc, /label: "Agenda & Presença"/);
  assert.match(sidebarSrc, /label: "Acompanhamento"/);
  assert.doesNotMatch(sidebarSrc, /label: "Treinos"|label: "Avaliações"/);
  assert.match(readFileSync(new URL("../src/components/TrackingHubPanel.tsx", import.meta.url), "utf8"), /label: "Treinos"/);
  assert.match(readFileSync(new URL("../src/components/TrackingHubPanel.tsx", import.meta.url), "utf8"), /label: "Avaliações Físicas"/);

  assert.ok(myDaySrc.includes('function getGreeting(_hour: number): string {'));
  assert.ok(myDaySrc.includes('return "Bem-vindo";'));
  assert.ok(myDaySrc.includes("motivational-athlete-image"));

  assert.ok(studentDirectorySrc.includes('visible.length === 0 && view === "TABLE"'));
  assert.ok(studentDirectorySrc.includes("<th>Frequência</th>"));
  assert.ok(studentDirectorySrc.includes("<th>Próxima aula</th>"));
  assert.ok(studentDirectorySrc.includes("<th>Ações</th>"));

  assert.ok(authGateSrc.includes('useState<OperationalCalendarView>("month")'));
  const agendaRoot = authGateSrc.indexOf('<section className="agenda-calendar-workspace"');
  const calendar = authGateSrc.indexOf("<OperationalCalendar", agendaRoot);
  const checkIn = authGateSrc.indexOf("<QuickCheckIn", agendaRoot);
  assert.ok(agendaRoot >= 0 && calendar > agendaRoot && checkIn > calendar, "The monthly calendar must render before quick check-in");

  assert.ok(authGateSrc.includes("getFinanceRevenueSummary("));
  assert.match(authGateSrc, /finance-reference-kpis/);
  assert.match(authGateSrc, /finance-reference-insights/);

  for (const token of [
    ".finance-reference-kpis",
    ".agenda-calendar-workspace > .operational-calendar",
    ".motivational-athlete-image",
    ".studio-nav-link.is-active",
  ]) {
    assert.ok(studioReferenceStylesSrc.includes(token), "Missing reference layout rule: " + token);
  }
});



test("Studio RK shell keeps the reference proportions and prevents horizontal clipping", () => {
  assert.ok(studioReferenceStylesSrc.includes(".studio-app-shell > .studio-sidebar"));
  assert.ok(studioReferenceStylesSrc.includes("flex: 0 0 216px"));
  assert.ok(studioReferenceStylesSrc.includes(".studio-app-shell > .studio-main-viewport"));
  assert.ok(studioReferenceStylesSrc.includes("flex: 1 1 0"));
  assert.ok(studioReferenceStylesSrc.includes("overflow-x: clip"));
  assert.ok(studioReferenceStylesSrc.includes(".studio-app-shell .studio-topbar .studio-command-trigger"));
  assert.ok(studioReferenceStylesSrc.includes(".studio-app-shell .studio-topbar .studio-action-wrap"));
  assert.ok(studioReferenceStylesSrc.includes(".studio-app-shell .studio-topbar-right"));
});
