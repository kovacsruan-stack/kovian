import { FormEvent, useCallback, useEffect, useMemo, useState } from "react";
import {
  assignPlatformAdminTenantPlan,
  changePlatformAdminPassword,
  createPlatformAdminUser,
  getPlatformAdminMe,
  getPlatformAdminOverview,
  getPlatformAdminSettings,
  KovianApiError,
  listPlatformAdminAuditEvents,
  listPlatformAdminPlans,
  listPlatformAdminSubscriptions,
  listPlatformAdminTenants,
  listPlatformAdminUsers,
  logoutPlatformAdmin,
  PlatformAdminAuditEventView,
  PlatformAdminOverview,
  PlatformAdminPlanView,
  PlatformAdminProfile,
  PlatformAdminSubscriptionView,
  PlatformAdminTenantSummary,
  PlatformAdminUserView,
  PlatformSettingsPayload,
  updatePlatformAdminPlanStatus,
  updatePlatformAdminSetting,
  updatePlatformAdminTenantStatus,
  updatePlatformAdminUserStatus,
} from "./lib/api";
import {
  clearPlatformAdminSession,
  loadPlatformAdminSession,
  savePlatformAdminSession,
} from "./lib/platformAdminSession";

type AdminSection = "overview" | "tenants" | "plans" | "admins" | "audit" | "settings";

type ParsedPlanEntitlements = {
  core: boolean;
  teamSeats: number | null;
  units: number | null;
  customerHistory: string;
  reports: string;
  publicBooking: boolean;
  waitlist: boolean;
  automations: string;
  permissions: string;
  aiMonthlyAllowance: number;
  finance: string;
  customBranding: string;
  apiIntegrations: string;
  prioritySupport: boolean;
  support: string;
  commercialStatus: string;
};

const BUSINESS_TYPE_LABELS: Record<string, string> = {
  GENERAL: "Serviços Gerais",
  HEALTH: "Saúde & Clínicas",
  BEAUTY: "Beleza & Estética",
  FITNESS: "Fitness & Bem-estar",
  EDUCATION: "Educação & Aulas",
  CONSULTING: "Consultoria & Jurídico",
  OTHER: "Outros Segmentos",
};

const AUDIT_ACTION_LABELS: Record<string, { label: string; tone: "ok" | "warn" | "danger" | "neutral" }> = {
  PLATFORM_ADMIN_BOOTSTRAPPED: { label: "Provisionamento Inicial", tone: "ok" },
  PLATFORM_ADMIN_LOGIN_SUCCEEDED: { label: "Login Administrativo", tone: "ok" },
  PLATFORM_ADMIN_LOGIN_FAILED: { label: "Falha de Login", tone: "danger" },
  PLATFORM_ADMIN_LOGOUT: { label: "Logout Administrativo", tone: "neutral" },
  PLATFORM_ADMIN_PASSWORD_CHANGED: { label: "Rotação de Senha", tone: "warn" },
  PLATFORM_ADMIN_USER_CREATED: { label: "Novo Admin Criado", tone: "ok" },
  PLATFORM_ADMIN_USER_STATUS_UPDATED: { label: "Status de Admin Alterado", tone: "warn" },
  PLATFORM_TENANT_STATUS_UPDATED: { label: "Status de Empresa Alterado", tone: "warn" },
  PLATFORM_TENANT_PLAN_ASSIGNED: { label: "Plano Atribuído à Empresa", tone: "ok" },
  PLATFORM_SAAS_PLAN_STATUS_UPDATED: { label: "Status de Plano Alterado", tone: "warn" },
  PLATFORM_SETTING_UPDATED: { label: "Configuração Global Salva", tone: "neutral" },
};

const KNOWN_PLATFORM_SETTINGS: Array<{
  key: string;
  title: string;
  category: string;
  description: string;
  sampleValue: string;
}> = [
  {
    key: "onboarding.self_service_enabled",
    title: "Cadastro Self-Service de Empresas",
    category: "Onboarding & Acesso",
    description: "Controla se novas empresas podem criar workspaces autonomamente.",
    sampleValue: "true",
  },
  {
    key: "billing.default_trial_days",
    title: "Dias de Trial Padrão",
    category: "Comercial & Billing",
    description: "Quantidade padrão de dias de avaliação para novas assinaturas comerciais.",
    sampleValue: "14",
  },
  {
    key: "support.contact_email",
    title: "Canal Oficial de Suporte",
    category: "Operação & Suporte",
    description: "E-mail institucional exibido para administradores de empresas.",
    sampleValue: "\"suporte@kovian.app\"",
  },
  {
    key: "maintenance.banner",
    title: "Comunicado Global de Manutenção",
    category: "Operação & Suporte",
    description: "Banner informativo para avisos operacionais programados no painel.",
    sampleValue: "{\"enabled\":false,\"message\":\"Manutenção programada domingo às 02:00 BRT\"}",
  },
];

function formatDateTime(value: string | null | undefined): string {
  if (!value) return "Nunca registrado";
  const parsed = new Date(value);
  if (Number.isNaN(parsed.getTime())) return value;
  return parsed.toLocaleString("pt-BR", {
    dateStyle: "short",
    timeStyle: "short",
  });
}

function formatDateOnly(value: string | null | undefined): string {
  if (!value) return "—";
  const parsed = new Date(value);
  if (Number.isNaN(parsed.getTime())) return value;
  return parsed.toLocaleDateString("pt-BR", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
  });
}

function formatMoney(amount: number, currency: string): string {
  const safeCurrency = currency && currency.trim().length === 3 ? currency.trim().toUpperCase() : "BRL";
  try {
    return new Intl.NumberFormat("pt-BR", {
      style: "currency",
      currency: safeCurrency,
    }).format(Number(amount ?? 0));
  } catch {
    return `${safeCurrency} ${Number(amount ?? 0).toFixed(2)}`;
  }
}

function formatBillingInterval(interval: string | null | undefined): string {
  const normalized = (interval ?? "").trim().toUpperCase();
  if (normalized === "MONTHLY" || normalized === "MONTH") return "Mensal";
  if (normalized === "YEARLY" || normalized === "YEAR") return "Anual";
  if (normalized === "ONE_TIME") return "Pagamento único";
  return interval || "Mensal";
}

function parsePlanEntitlements(rawJson: string): ParsedPlanEntitlements {
  let parsed: Record<string, unknown> = {};
  try {
    const candidate = JSON.parse(rawJson);
    if (candidate && typeof candidate === "object" && !Array.isArray(candidate)) {
      parsed = candidate as Record<string, unknown>;
    }
  } catch {
    parsed = {};
  }

  const reportMap: Record<string, string> = {
    basic: "Básicos (operacional)",
    managerial: "Gerenciais",
    advanced: "Avançados + Balancete",
  };
  const financeMap: Record<string, string> = {
    basic: "Básico (fluxo de caixa)",
    standard: "Padrão (contas a pagar/receber)",
    advanced: "Avançado (partidas dobradas)",
    planned: "Contábil & Operacional",
  };
  const automationMap: Record<string, string> = {
    none: "Não incluídas",
    basic: "Lembretes e confirmações",
    advanced: "Fluxos avançados e retenção",
  };
  const historyMap: Record<string, string> = {
    basic: "Histórico essencial",
    full: "CRM completo + retenção",
  };
  const brandingMap: Record<string, string> = {
    basic: "Identidade básica",
    advanced: "White-label completo",
  };

  const rawReports = typeof parsed.reports === "string" ? parsed.reports.toLowerCase() : "basic";
  const rawFinance = typeof parsed.finance === "string" ? parsed.finance.toLowerCase() : "basic";
  const rawAutomations = typeof parsed.automations === "string" ? parsed.automations.toLowerCase() : "none";
  const rawHistory = typeof parsed.customerHistory === "string" ? parsed.customerHistory.toLowerCase() : "basic";
  const rawBranding = typeof parsed.customBranding === "string" ? parsed.customBranding.toLowerCase() : "basic";

  return {
    core: parsed.core !== false,
    teamSeats: typeof parsed.teamSeats === "number" ? parsed.teamSeats : null,
    units: typeof parsed.units === "number" ? parsed.units : null,
    customerHistory: historyMap[rawHistory] ?? "CRM básico",
    reports: reportMap[rawReports] ?? rawReports,
    publicBooking: Boolean(parsed.publicBooking ?? true),
    waitlist: Boolean(parsed.waitlist ?? false),
    automations: automationMap[rawAutomations] ?? rawAutomations,
    permissions: parsed.permissions === "advanced" ? "RBAC multi-papel avançado" : "Controle por papel padrão",
    aiMonthlyAllowance: typeof parsed.aiMonthlyAllowance === "number" ? parsed.aiMonthlyAllowance : 0,
    finance: financeMap[rawFinance] ?? rawFinance,
    customBranding: brandingMap[rawBranding] ?? "Padrão KOVIAN",
    apiIntegrations: parsed.apiIntegrations === "planned" ? "Webhooks & API (planejado)" : "Padrão",
    prioritySupport: Boolean(parsed.prioritySupport ?? false),
    support: parsed.prioritySupport ? "Suporte prioritário" : "Suporte padrão",
    commercialStatus: typeof parsed.commercialStatus === "string" ? parsed.commercialStatus : "published",
  };
}

function summarizeAuditMetadata(metadataJson: string): string {
  if (!metadataJson || metadataJson === "{}") return "Sem metadados adicionais";
  try {
    const parsed = JSON.parse(metadataJson) as Record<string, unknown>;
    const entries = Object.entries(parsed);
    if (entries.length === 0) return "Sem metadados adicionais";
    return entries
      .map(([key, val]) => `${key}: ${typeof val === "object" ? JSON.stringify(val) : String(val)}`)
      .join(" · ");
  } catch {
    return metadataJson;
  }
}

function prettyJson(rawJson: string): string {
  try {
    return JSON.stringify(JSON.parse(rawJson), null, 2);
  } catch {
    return rawJson;
  }
}

export function PlatformAdminDashboard({
  onNavigate,
  apiBaseUrl,
  onSignOutToLogin,
  onBackToHome,
}: {
  onNavigate?: (path: string) => void;
  apiBaseUrl?: string;
  onSignOutToLogin?: () => void;
  onBackToHome?: () => void;
}) {
  const navigate = onNavigate ?? ((path: string) => {
    window.history.pushState({}, "", path);
    window.dispatchEvent(new Event("popstate"));
  });
  const handleSignOut = onSignOutToLogin ?? (() => navigate("/admin/login"));
  const handleBackHome = onBackToHome ?? (() => navigate("/"));

  const initialSession = useMemo(() => loadPlatformAdminSession(), []);
  const [adminToken, setAdminToken] = useState<string>(initialSession?.token ?? "");
  const [currentAdmin, setCurrentAdmin] = useState<PlatformAdminProfile | null>(initialSession?.admin ?? null);
  const [sessionExpiresAt, setSessionExpiresAt] = useState<string | null>(initialSession?.expiresAt ?? null);
  const [section, setSection] = useState<AdminSection>("overview");

  const [overview, setOverview] = useState<PlatformAdminOverview | null>(null);
  const [tenants, setTenants] = useState<PlatformAdminTenantSummary[]>([]);
  const [plans, setPlans] = useState<PlatformAdminPlanView[]>([]);
  const [subscriptions, setSubscriptions] = useState<PlatformAdminSubscriptionView[]>([]);
  const [adminUsers, setAdminUsers] = useState<PlatformAdminUserView[]>([]);
  const [auditEvents, setAuditEvents] = useState<PlatformAdminAuditEventView[]>([]);
  const [settingsPayload, setSettingsPayload] = useState<PlatformSettingsPayload | null>(null);

  const [loading, setLoading] = useState(true);
  const [busyAction, setBusyAction] = useState<string | null>(null);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [feedbackMessage, setFeedbackMessage] = useState<string | null>(null);

  // Tenant filters & modals
  const [tenantSearch, setTenantSearch] = useState("");
  const [tenantStatusFilter, setTenantStatusFilter] = useState("");
  const [tenantPlanFilter, setTenantPlanFilter] = useState("");
  const [tenantPage, setTenantPage] = useState(0);
  const tenantPageSize = 15;

  const [inspectedTenant, setInspectedTenant] = useState<PlatformAdminTenantSummary | null>(null);
  const [selectedTenantForStatus, setSelectedTenantForStatus] = useState<PlatformAdminTenantSummary | null>(null);
  const [nextTenantStatus, setNextTenantStatus] = useState<"ACTIVE" | "SUSPENDED" | "CLOSED">("SUSPENDED");
  const [tenantStatusReason, setTenantStatusReason] = useState("");

  const [selectedTenantForPlan, setSelectedTenantForPlan] = useState<PlatformAdminTenantSummary | null>(null);
  const [targetTenantPlanCode, setTargetTenantPlanCode] = useState<"FREE" | "STARTER" | "PRO" | "BUSINESS">("BUSINESS");
  const [tenantPlanReason, setTenantPlanReason] = useState(
    "Liberação administrativa do plano KOVIAN Business para operação empresarial completa.",
  );

  // Plans & subscriptions state
  const [pendingPlanToggle, setPendingPlanToggle] = useState<PlatformAdminPlanView | null>(null);
  const [subscriptionSearch, setSubscriptionSearch] = useState("");
  const [subscriptionStatusFilter, setSubscriptionStatusFilter] = useState("");
  const [subscriptionProviderFilter, setSubscriptionProviderFilter] = useState("");
  const [subscriptionPage, setSubscriptionPage] = useState(0);
  const subscriptionPageSize = 15;

  // Admin user forms & confirmation
  const [newAdminEmail, setNewAdminEmail] = useState("");
  const [newAdminName, setNewAdminName] = useState("");
  const [newAdminPassword, setNewAdminPassword] = useState("");
  const [showNewAdminPassword, setShowNewAdminPassword] = useState(false);
  const [pendingAdminToggle, setPendingAdminToggle] = useState<PlatformAdminUserView | null>(null);

  // Password rotation
  const [currentPassword, setCurrentPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [showCurrentPassword, setShowCurrentPassword] = useState(false);
  const [showRotatedPassword, setShowRotatedPassword] = useState(false);

  // Audit filters
  const [auditActionFilter, setAuditActionFilter] = useState("");
  const [auditActorFilter, setAuditActorFilter] = useState("");
  const [auditResourceFilter, setAuditResourceFilter] = useState("");
  const [auditFromDate, setAuditFromDate] = useState("");
  const [auditToDate, setAuditToDate] = useState("");
  const [auditPage, setAuditPage] = useState(0);
  const auditPageSize = 20;

  // Platform settings editor
  const [settingKey, setSettingKey] = useState("maintenance.banner");
  const [settingValueText, setSettingValueText] = useState(
    '{"enabled":false,"message":"Manutenção programada domingo às 02:00 BRT"}',
  );
  const [settingDescription, setSettingDescription] = useState(
    "Banner informativo global para comunicados operacionais da plataforma",
  );
  const [confirmSaveSetting, setConfirmSaveSetting] = useState(false);

  const clientOptions = useMemo(() => ({ adminToken, baseUrl: apiBaseUrl }), [adminToken, apiBaseUrl]);

  const handleUnauthorized = useCallback(() => {
    clearPlatformAdminSession();
    setAdminToken("");
    setCurrentAdmin(null);
    handleSignOut();
  }, [handleSignOut]);

  const loadAll = useCallback(async () => {
    if (!adminToken) {
      handleUnauthorized();
      return;
    }
    setLoading(true);
    setErrorMessage(null);
    try {
      const [meRes, overviewRes, tenantsRes, plansRes, subscriptionsRes, usersRes, auditRes, settingsRes] =
        await Promise.all([
          getPlatformAdminMe(clientOptions),
          getPlatformAdminOverview(clientOptions),
          listPlatformAdminTenants(clientOptions, { limit: 100, offset: 0 }),
          listPlatformAdminPlans(clientOptions),
          listPlatformAdminSubscriptions(clientOptions, { limit: 100, offset: 0 }),
          listPlatformAdminUsers(clientOptions),
          listPlatformAdminAuditEvents(clientOptions, { limit: 100, offset: 0 }),
          getPlatformAdminSettings(clientOptions),
        ]);
      setCurrentAdmin(meRes.admin);
      setSessionExpiresAt(meRes.expiresAt);
      savePlatformAdminSession({
        token: adminToken,
        expiresAt: meRes.expiresAt ?? new Date(Date.now() + 8 * 3600_000).toISOString(),
        admin: meRes.admin,
      });
      setOverview(overviewRes);
      setTenants(tenantsRes);
      setPlans(plansRes);
      setSubscriptions(subscriptionsRes);
      setAdminUsers(usersRes);
      setAuditEvents(auditRes);
      setSettingsPayload(settingsRes);
    } catch (err) {
      if (err instanceof KovianApiError && (err.status === 401 || err.status === 403)) {
        handleUnauthorized();
        return;
      }
      setErrorMessage(
        err instanceof Error ? err.message : "Não foi possível carregar os dados administrativos da plataforma.",
      );
    } finally {
      setLoading(false);
    }
  }, [adminToken, clientOptions, handleUnauthorized]);

  useEffect(() => {
    void loadAll();
  }, [loadAll]);

  const refreshTenants = async (pageOverride?: number) => {
    setBusyAction("filter-tenants");
    setErrorMessage(null);
    try {
      const page = pageOverride ?? tenantPage;
      const result = await listPlatformAdminTenants(clientOptions, {
        search: tenantSearch.trim() || undefined,
        status: tenantStatusFilter || undefined,
        limit: 100,
        offset: page * tenantPageSize,
      });
      setTenants(result);
      if (pageOverride !== undefined) setTenantPage(pageOverride);
    } catch (err) {
      setErrorMessage(err instanceof Error ? err.message : "Falha ao filtrar empresas.");
    } finally {
      setBusyAction(null);
    }
  };

  const refreshSubscriptions = async (pageOverride?: number) => {
    setBusyAction("filter-subscriptions");
    setErrorMessage(null);
    try {
      const page = pageOverride ?? subscriptionPage;
      const result = await listPlatformAdminSubscriptions(clientOptions, {
        search: subscriptionSearch.trim() || undefined,
        status: subscriptionStatusFilter || undefined,
        provider: subscriptionProviderFilter || undefined,
        limit: subscriptionPageSize,
        offset: page * subscriptionPageSize,
      });
      setSubscriptions(result);
      if (pageOverride !== undefined) setSubscriptionPage(pageOverride);
    } catch (err) {
      setErrorMessage(err instanceof Error ? err.message : "Falha ao filtrar assinaturas.");
    } finally {
      setBusyAction(null);
    }
  };

  const refreshAuditEvents = async (pageOverride?: number) => {
    setBusyAction("filter-audit");
    setErrorMessage(null);
    try {
      const page = pageOverride ?? auditPage;
      const fromIso = auditFromDate ? new Date(`${auditFromDate}T00:00:00`).toISOString() : undefined;
      const toIso = auditToDate ? new Date(`${auditToDate}T23:59:59`).toISOString() : undefined;
      const events = await listPlatformAdminAuditEvents(clientOptions, {
        action: auditActionFilter.trim() || undefined,
        actor: auditActorFilter.trim() || undefined,
        resourceType: auditResourceFilter || undefined,
        from: fromIso,
        to: toIso,
        limit: auditPageSize,
        offset: page * auditPageSize,
      });
      setAuditEvents(events);
      if (pageOverride !== undefined) setAuditPage(pageOverride);
    } catch (err) {
      setErrorMessage(err instanceof Error ? err.message : "Falha ao carregar trilha de auditoria.");
    } finally {
      setBusyAction(null);
    }
  };

  const handleLogout = async () => {
    setBusyAction("logout");
    try {
      if (adminToken) {
        await logoutPlatformAdmin(clientOptions);
      }
    } catch {
      // Always clear local session even on network failure
    } finally {
      clearPlatformAdminSession();
      setBusyAction(null);
      handleSignOut();
    }
  };

  const handleUpdateTenantStatus = async (event: FormEvent) => {
    event.preventDefault();
    if (!selectedTenantForStatus) return;
    if (tenantStatusReason.trim().length < 3) {
      setErrorMessage("Informe uma justificativa administrativa (mínimo de 3 caracteres) para registro na auditoria.");
      return;
    }
    setBusyAction(`tenant-status-${selectedTenantForStatus.id}`);
    setErrorMessage(null);
    setFeedbackMessage(null);
    try {
      const updated = await updatePlatformAdminTenantStatus(
        selectedTenantForStatus.id,
        { status: nextTenantStatus, reason: tenantStatusReason.trim() },
        clientOptions,
      );
      setFeedbackMessage(
        `Status da empresa "${selectedTenantForStatus.displayName}" (${updated.slug}) alterado de ${updated.previousStatus} para ${updated.newStatus}.`,
      );
      setSelectedTenantForStatus(null);
      setTenantStatusReason("");
      await loadAll();
    } catch (err) {
      setErrorMessage(err instanceof Error ? err.message : "Falha ao atualizar status da empresa.");
    } finally {
      setBusyAction(null);
    }
  };

  const handleAssignTenantPlan = async (event: FormEvent) => {
    event.preventDefault();
    if (!selectedTenantForPlan) return;
    if (tenantPlanReason.trim().length < 3) {
      setErrorMessage("Informe o motivo administrativo para atribuição do plano.");
      return;
    }
    setBusyAction(`tenant-plan-${selectedTenantForPlan.id}`);
    setErrorMessage(null);
    setFeedbackMessage(null);
    try {
      const assigned = await assignPlatformAdminTenantPlan(
        selectedTenantForPlan.id,
        { planCode: targetTenantPlanCode, reason: tenantPlanReason.trim() },
        clientOptions,
      );
      setFeedbackMessage(
        `Plano ${assigned.planCode} atribuído com sucesso à empresa "${selectedTenantForPlan.displayName}" (${assigned.slug}).`,
      );
      setSelectedTenantForPlan(null);
      await loadAll();
    } catch (err) {
      setErrorMessage(err instanceof Error ? err.message : "Falha ao atribuir plano à empresa.");
    } finally {
      setBusyAction(null);
    }
  };

  const handleConfirmTogglePlanActive = async () => {
    if (!pendingPlanToggle) return;
    const plan = pendingPlanToggle;
    setBusyAction(`plan-${plan.id}`);
    setErrorMessage(null);
    setFeedbackMessage(null);
    try {
      const updated = await updatePlatformAdminPlanStatus(plan.id, !plan.active, clientOptions);
      setPlans((prev) => prev.map((item) => (item.id === updated.id ? updated : item)));
      setFeedbackMessage(
        `Plano ${updated.displayName} (${updated.code} v${updated.version}) ${updated.active ? "ativado para comercialização" : "movido para rascunho/inativo"}.`,
      );
      setPendingPlanToggle(null);
      const events = await listPlatformAdminAuditEvents(clientOptions, { limit: auditPageSize, offset: 0 });
      setAuditEvents(events);
    } catch (err) {
      setErrorMessage(err instanceof Error ? err.message : "Falha ao atualizar status do plano.");
    } finally {
      setBusyAction(null);
    }
  };

  const handleCreateAdminUser = async (event: FormEvent) => {
    event.preventDefault();
    setBusyAction("create-admin");
    setErrorMessage(null);
    setFeedbackMessage(null);
    try {
      const created = await createPlatformAdminUser(
        {
          email: newAdminEmail.trim(),
          displayName: newAdminName.trim(),
          password: newAdminPassword,
        },
        clientOptions,
      );
      setAdminUsers((prev) => [...prev, created]);
      setNewAdminEmail("");
      setNewAdminName("");
      setNewAdminPassword("");
      setFeedbackMessage(`Administrador global ${created.email} cadastrado com sucesso.`);
      await loadAll();
    } catch (err) {
      setErrorMessage(err instanceof Error ? err.message : "Falha ao cadastrar novo administrador.");
    } finally {
      setBusyAction(null);
    }
  };

  const handleConfirmToggleAdminUserStatus = async () => {
    if (!pendingAdminToggle) return;
    const target = pendingAdminToggle;
    const nextStatus = target.status === "ACTIVE" ? "SUSPENDED" : "ACTIVE";
    setBusyAction(`admin-user-${target.id}`);
    setErrorMessage(null);
    setFeedbackMessage(null);
    try {
      const updated = await updatePlatformAdminUserStatus(target.id, nextStatus, clientOptions);
      setAdminUsers((prev) => prev.map((item) => (item.id === updated.id ? updated : item)));
      setFeedbackMessage(
        `Conta administrativa ${updated.email} atualizada para ${updated.status === "ACTIVE" ? "Ativa" : "Suspensa"}.`,
      );
      setPendingAdminToggle(null);
      await loadAll();
    } catch (err) {
      setErrorMessage(err instanceof Error ? err.message : "Falha ao atualizar status do administrador.");
    } finally {
      setBusyAction(null);
    }
  };

  const handleChangePassword = async (event: FormEvent) => {
    event.preventDefault();
    setBusyAction("change-password");
    setErrorMessage(null);
    setFeedbackMessage(null);
    try {
      await changePlatformAdminPassword({ currentPassword, newPassword }, clientOptions);
      setCurrentPassword("");
      setNewPassword("");
      setFeedbackMessage("Senha administrativa atualizada com sucesso. Outras sessões ativas foram revogadas.");
    } catch (err) {
      setErrorMessage(err instanceof Error ? err.message : "Falha ao alterar a senha administrativa.");
    } finally {
      setBusyAction(null);
    }
  };

  const handleSavePlatformSetting = async (event: FormEvent) => {
    event.preventDefault();
    if (!confirmSaveSetting) {
      setConfirmSaveSetting(true);
      return;
    }
    setBusyAction("save-setting");
    setErrorMessage(null);
    setFeedbackMessage(null);
    try {
      let parsedValue: unknown = settingValueText.trim();
      try {
        parsedValue = JSON.parse(settingValueText);
      } catch {
        // Keep string literal if not JSON object/boolean/number
      }
      await updatePlatformAdminSetting(
        settingKey.trim(),
        { value: parsedValue, description: settingDescription.trim() },
        clientOptions,
      );
      setConfirmSaveSetting(false);
      setFeedbackMessage(`Configuração global "${settingKey.trim()}" salva e auditada com sucesso.`);
      const updatedSettings = await getPlatformAdminSettings(clientOptions);
      setSettingsPayload(updatedSettings);
      const events = await listPlatformAdminAuditEvents(clientOptions, { limit: auditPageSize, offset: 0 });
      setAuditEvents(events);
    } catch (err) {
      setErrorMessage(err instanceof Error ? err.message : "Falha ao salvar configuração da plataforma.");
    } finally {
      setBusyAction(null);
    }
  };

  const filteredTenants = useMemo(() => {
    if (!tenantPlanFilter) return tenants;
    return tenants.filter((t) => (t.planCode || "FREE").toUpperCase() === tenantPlanFilter.toUpperCase());
  }, [tenants, tenantPlanFilter]);

  const operationalAlerts = useMemo(() => {
    if (!overview) return [];
    const alerts: Array<{ id: string; tone: "warn" | "danger" | "info"; title: string; detail: string; target: AdminSection }> = [];
    if (overview.pastDueSubscriptions > 0) {
      alerts.push({
        id: "past-due",
        tone: "danger",
        title: `${overview.pastDueSubscriptions} assinatura(s) com pagamento em atraso (PAST_DUE)`,
        detail: "Verifique a conciliação de faturas e o status de cobrança dos tenants afetados.",
        target: "plans",
      });
    }
    if (overview.suspendedTenants > 0) {
      alerts.push({
        id: "suspended-tenants",
        tone: "warn",
        title: `${overview.suspendedTenants} empresa(s) atualmente suspensa(s)`,
        detail: "Empresas suspensas têm o acesso operacional bloqueado, mantendo histórico e dados preservados.",
        target: "tenants",
      });
    }
    const draftPlansCount = plans.filter((p) => !p.active).length;
    if (draftPlansCount > 0) {
      alerts.push({
        id: "draft-plans",
        tone: "info",
        title: `${draftPlansCount} plano(s) no catálogo em modo Rascunho Comercial`,
        detail: "Você pode ativar versões de planos (Starter, Pro, Business) no módulo Planos e Assinaturas ou atribuí-las manualmente a empresas.",
        target: "plans",
      });
    }
    if (settingsPayload && !settingsPayload.runtime.stripeConfigured) {
      alerts.push({
        id: "stripe-runtime",
        tone: "info",
        title: "Chave secreta Stripe em modo local/desconectado",
        detail: "Cobranças automáticas via Stripe requerem KOVIAN_STRIPE_SECRET_KEY no servidor. Concessões manuais de planos estão habilitadas.",
        target: "settings",
      });
    }
    return alerts;
  }, [overview, plans, settingsPayload]);

  const newPasswordChecks = useMemo(() => {
    const pwd = newAdminPassword;
    return {
      length: pwd.length >= 12,
      upper: /[A-Z]/.test(pwd),
      lower: /[a-z]/.test(pwd),
      digitOrSymbol: /[\d\W_]/.test(pwd),
    };
  }, [newAdminPassword]);

  return (
    <div className="platform-admin-console">
      {/* Top Executive Command Bar */}
      <header className="platform-admin-topbar">
        <div className="platform-admin-topbar-brand">
          <div className="platform-admin-logo-mark" aria-hidden="true">
            K
          </div>
          <div>
            <div className="platform-admin-badge-row">
              <span className="platform-admin-role-pill">PLATFORM_ADMIN</span>
              <span className="platform-admin-env-pill">Control Plane Global</span>
            </div>
            <h1>KOVIAN Cloud Governance</h1>
          </div>
        </div>

        <div className="platform-admin-topbar-actions">
          {currentAdmin && (
            <div className="platform-admin-identity-chip" title="Sessão administrativa autenticada">
              <span className="platform-admin-avatar">
                {(currentAdmin.displayName || currentAdmin.email || "A").slice(0, 1).toUpperCase()}
              </span>
              <div className="platform-admin-identity-text">
                <strong>{currentAdmin.displayName}</strong>
                <span>{currentAdmin.email}</span>
                {sessionExpiresAt && (
                  <small>Sessão até {formatDateTime(sessionExpiresAt)}</small>
                )}
              </div>
            </div>
          )}

          <div className="platform-admin-action-buttons">
            <button
              type="button"
              className="secondary-button"
              onClick={() => void loadAll()}
              disabled={loading || busyAction !== null}
            >
              {loading ? "Sincronizando..." : "Atualizar dados"}
            </button>
            <a href="/login" className="secondary-button">
              Portal das Empresas
            </a>
            <button type="button" className="secondary-button" onClick={handleBackHome}>
              Site Público
            </button>
            <button
              type="button"
              className="danger-button"
              onClick={() => void handleLogout()}
              disabled={busyAction === "logout"}
            >
              {busyAction === "logout" ? "Saindo..." : "Encerrar sessão"}
            </button>
          </div>
        </div>
      </header>

      <div className="platform-admin-workspace">
        {/* Grouped Sidebar Navigation */}
        <aside className="platform-admin-sidebar" aria-label="Navegação do Painel Administrativo Global">
          <div className="platform-admin-nav-group">
            <span className="platform-admin-nav-label">Operação &amp; Métricas</span>
            <button
              type="button"
              className={section === "overview" ? "platform-admin-nav-item active" : "platform-admin-nav-item"}
              onClick={() => setSection("overview")}
            >
              <span>Visão Geral</span>
              {operationalAlerts.length > 0 && (
                <span className="platform-admin-nav-count warn">{operationalAlerts.length}</span>
              )}
            </button>
            <button
              type="button"
              className={section === "tenants" ? "platform-admin-nav-item active" : "platform-admin-nav-item"}
              onClick={() => setSection("tenants")}
            >
              <span>Empresas &amp; Tenants</span>
              <span className="platform-admin-nav-count">{overview?.totalTenants ?? tenants.length}</span>
            </button>
            <button
              type="button"
              className={section === "plans" ? "platform-admin-nav-item active" : "platform-admin-nav-item"}
              onClick={() => setSection("plans")}
            >
              <span>Planos &amp; Assinaturas</span>
              <span className="platform-admin-nav-count">{plans.length}</span>
            </button>
          </div>

          <div className="platform-admin-nav-group">
            <span className="platform-admin-nav-label">Segurança &amp; Governança</span>
            <button
              type="button"
              className={section === "admins" ? "platform-admin-nav-item active" : "platform-admin-nav-item"}
              onClick={() => setSection("admins")}
            >
              <span>Usuários Administrativos</span>
              <span className="platform-admin-nav-count">{adminUsers.length}</span>
            </button>
            <button
              type="button"
              className={section === "audit" ? "platform-admin-nav-item active" : "platform-admin-nav-item"}
              onClick={() => setSection("audit")}
            >
              <span>Auditoria Imutável</span>
              <span className="platform-admin-nav-count">{auditEvents.length}</span>
            </button>
            <button
              type="button"
              className={section === "settings" ? "platform-admin-nav-item active" : "platform-admin-nav-item"}
              onClick={() => setSection("settings")}
            >
              <span>Configurações Globais</span>
            </button>
          </div>

          <div className="platform-admin-sidebar-card">
            <strong>Isolamento Multi-Tenant Ativo</strong>
            <p>
              Este console opera exclusivamente no plano de controle global (<code>/api/admin/*</code>). Ações sobre
              empresas e planos exigem justificativa e são gravadas em trilha imutável.
            </p>
            <a href="/demo" className="secondary-button platform-admin-sidebar-cta">
              Abrir Painel Operacional da Empresa
            </a>
          </div>
        </aside>

        {/* Main Content Area */}
        <main className="platform-admin-main">
          {errorMessage && (
            <div className="platform-admin-banner error" role="alert">
              <div>
                <strong>Atenção na operação administrativa</strong>
                <p>{errorMessage}</p>
              </div>
              <button type="button" className="secondary-button" onClick={() => setErrorMessage(null)}>
                Fechar
              </button>
            </div>
          )}

          {feedbackMessage && (
            <div className="platform-admin-banner success" role="status">
              <div>
                <strong>Operação concluída e auditada</strong>
                <p>{feedbackMessage}</p>
              </div>
              <button type="button" className="secondary-button" onClick={() => setFeedbackMessage(null)}>
                Fechar
              </button>
            </div>
          )}

          {/* MODULE 1: OVERVIEW */}
          {section === "overview" && (
            <div className="platform-admin-section-stack">
              <div className="platform-admin-section-header">
                <div>
                  <span className="eyebrow">Módulo 1 · Visão Executiva do SaaS</span>
                  <h2>Indicadores Globais da Plataforma KOVIAN</h2>
                  <p>
                    Monitoramento em tempo real de empresas cadastradas, assinaturas, saúde financeira multi-moeda e
                    governança operacional.
                  </p>
                </div>
              </div>

              {/* Actionable Operational Alerts */}
              {operationalAlerts.length > 0 && (
                <div className="platform-admin-alerts-grid">
                  {operationalAlerts.map((alert) => (
                    <div key={alert.id} className={`platform-admin-alert-card ${alert.tone}`}>
                      <div>
                        <strong>{alert.title}</strong>
                        <p>{alert.detail}</p>
                      </div>
                      <button
                        type="button"
                        className="secondary-button"
                        onClick={() => setSection(alert.target)}
                      >
                        Verificar
                      </button>
                    </div>
                  ))}
                </div>
              )}

              {/* Executive KPI Cards */}
              {overview && (
                <div className="platform-admin-kpi-grid">
                  <article className="platform-admin-kpi-card">
                    <div className="platform-admin-kpi-top">
                      <span>Empresas Cadastradas (Tenants)</span>
                      <span className="status-pill ok">{overview.activeTenants} ativas</span>
                    </div>
                    <strong className="platform-admin-kpi-value">{overview.totalTenants}</strong>
                    <div className="platform-admin-kpi-breakdown">
                      <span>{overview.suspendedTenants} suspensas</span>
                      <span>·</span>
                      <span>{overview.closedTenants} encerradas</span>
                    </div>
                  </article>

                  <article className="platform-admin-kpi-card">
                    <div className="platform-admin-kpi-top">
                      <span>Usuários de Estabelecimentos</span>
                      <span className="status-pill neutral">Contas OIDC/Membros</span>
                    </div>
                    <strong className="platform-admin-kpi-value">{overview.activeUsers}</strong>
                    <div className="platform-admin-kpi-breakdown">
                      <span>Ativos de {overview.totalUsers} usuários totais</span>
                    </div>
                  </article>

                  <article className="platform-admin-kpi-card">
                    <div className="platform-admin-kpi-top">
                      <span>Assinaturas SaaS Ativas</span>
                      <span className={overview.pastDueSubscriptions > 0 ? "status-pill danger" : "status-pill ok"}>
                        {overview.pastDueSubscriptions > 0
                          ? `${overview.pastDueSubscriptions} em atraso`
                          : "Adimplentes"}
                      </span>
                    </div>
                    <strong className="platform-admin-kpi-value">{overview.activeSubscriptions}</strong>
                    <div className="platform-admin-kpi-breakdown">
                      <span>{overview.trialingSubscriptions} em trial</span>
                      <span>·</span>
                      <span>{overview.stripeConnectedTenants} via Stripe</span>
                    </div>
                  </article>

                  <article className="platform-admin-kpi-card">
                    <div className="platform-admin-kpi-top">
                      <span>Catálogo de Planos SaaS</span>
                      <span className="status-pill ok">{overview.activePlans} publicados</span>
                    </div>
                    <strong className="platform-admin-kpi-value">{overview.totalPlans}</strong>
                    <div className="platform-admin-kpi-breakdown">
                      <span>{overview.totalPlans - overview.activePlans} em rascunho comercial</span>
                    </div>
                  </article>

                  <article className="platform-admin-kpi-card">
                    <div className="platform-admin-kpi-top">
                      <span>Volume Operacional Global</span>
                      <span className="status-pill neutral">Multi-tenant</span>
                    </div>
                    <strong className="platform-admin-kpi-value">{overview.totalBookings}</strong>
                    <div className="platform-admin-kpi-breakdown">
                      <span>Agendamentos</span>
                      <span>·</span>
                      <span>{overview.totalCustomers} clientes finais</span>
                    </div>
                  </article>

                  <article className="platform-admin-kpi-card">
                    <div className="platform-admin-kpi-top">
                      <span>Administradores Globais</span>
                      <span className="status-pill ok">PLATFORM_ADMIN</span>
                    </div>
                    <strong className="platform-admin-kpi-value">{overview.activePlatformAdmins}</strong>
                    <div className="platform-admin-kpi-breakdown">
                      <span>Credenciais com proteção de último admin</span>
                    </div>
                  </article>
                </div>
              )}

              <div className="platform-admin-two-col">
                {/* Financial Indicators by Currency */}
                <section className="platform-admin-panel">
                  <div className="platform-admin-panel-head">
                    <div>
                      <h3>Faturamento SaaS Separado por Moeda</h3>
                      <p>Receita consolidada de faturas de assinatura sem mistura cambial artificial.</p>
                    </div>
                  </div>
                  {overview && overview.invoiceTotals.length > 0 ? (
                    <div className="table-scroll">
                      <table className="data-table">
                        <thead>
                          <tr>
                            <th>Moeda</th>
                            <th>Faturas Pagas</th>
                            <th>Receita Liquidada</th>
                            <th>Faturas em Aberto</th>
                            <th>Valor em Aberto</th>
                          </tr>
                        </thead>
                        <tbody>
                          {overview.invoiceTotals.map((row) => (
                            <tr key={row.currency}>
                              <td>
                                <span className="status-pill neutral">{row.currency}</span>
                              </td>
                              <td>{row.paidInvoices}</td>
                              <td>
                                <strong>{formatMoney(Number(row.paidAmount ?? 0), row.currency)}</strong>
                              </td>
                              <td>{row.openInvoices}</td>
                              <td>{formatMoney(Number(row.openAmount ?? 0), row.currency)}</td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                  ) : (
                    <div className="platform-admin-empty-box">
                      <strong>Nenhuma fatura SaaS emitida até o momento</strong>
                      <p>
                        Quando faturas de assinatura forem liquidadas ou abertas em BRL, EUR ou USD, os totais
                        aparecerão aqui segregados por código ISO de moeda.
                      </p>
                    </div>
                  )}
                </section>

                {/* Plan Distribution */}
                <section className="platform-admin-panel">
                  <div className="platform-admin-panel-head">
                    <div>
                      <h3>Distribuição por Plano Comercial</h3>
                      <p>Quantidade de empresas vinculadas a cada versão do catálogo.</p>
                    </div>
                    <button type="button" className="secondary-button" onClick={() => setSection("plans")}>
                      Gerenciar Planos
                    </button>
                  </div>
                  <div className="platform-admin-plan-mini-list">
                    {plans.map((plan) => (
                      <div key={plan.id} className="platform-admin-plan-mini-row">
                        <div>
                          <strong>{plan.displayName}</strong>
                          <span>
                            {plan.code} · v{plan.version} ·{" "}
                            {Number(plan.priceAmount) === 0
                              ? "Gratuito"
                              : `${formatMoney(Number(plan.priceAmount), plan.currency)}/${formatBillingInterval(plan.billingInterval)}`}
                          </span>
                        </div>
                        <div className="platform-admin-plan-mini-badges">
                          <span className={plan.active ? "status-pill ok" : "status-pill warn"}>
                            {plan.active ? "Ativo" : "Rascunho"}
                          </span>
                          <span className="status-pill neutral">{plan.activeSubscribers} assinantes</span>
                        </div>
                      </div>
                    ))}
                  </div>
                </section>
              </div>

              {/* Recent Audit Activity */}
              <section className="platform-admin-panel">
                <div className="platform-admin-panel-head">
                  <div>
                    <h3>Eventos Administrativos Recentes</h3>
                    <p>Últimas ações registradas na trilha de auditoria global.</p>
                  </div>
                  <button type="button" className="secondary-button" onClick={() => setSection("audit")}>
                    Ver Auditoria Completa
                  </button>
                </div>
                <div className="table-scroll">
                  <table className="data-table">
                    <thead>
                      <tr>
                        <th>Data / Hora</th>
                        <th>Administrador</th>
                        <th>Ação</th>
                        <th>Recurso</th>
                        <th>Resumo</th>
                      </tr>
                    </thead>
                    <tbody>
                      {auditEvents.slice(0, 6).map((evt) => {
                        const badge = AUDIT_ACTION_LABELS[evt.action] ?? {
                          label: evt.action,
                          tone: "neutral" as const,
                        };
                        return (
                          <tr key={evt.id}>
                            <td>{formatDateTime(evt.occurredAt)}</td>
                            <td>{evt.actorEmail ?? "Sistema"}</td>
                            <td>
                              <span className={`status-pill ${badge.tone}`}>{badge.label}</span>
                            </td>
                            <td>
                              <code>{evt.resourceType}</code>
                              {evt.resourceId ? ` · ${evt.resourceId.slice(0, 12)}` : ""}
                            </td>
                            <td className="platform-admin-metadata-summary">
                              {summarizeAuditMetadata(evt.metadataJson)}
                            </td>
                          </tr>
                        );
                      })}
                      {auditEvents.length === 0 && (
                        <tr>
                          <td colSpan={5}>Nenhum evento administrativo registrado.</td>
                        </tr>
                      )}
                    </tbody>
                  </table>
                </div>
              </section>
            </div>
          )}

          {/* MODULE 2: TENANTS & COMPANIES */}
          {section === "tenants" && (
            <div className="platform-admin-section-stack">
              <div className="platform-admin-section-header">
                <div>
                  <span className="eyebrow">Módulo 2 · Gestão de Empresas e Workspaces</span>
                  <h2>Empresas e Tenants ({filteredTenants.length})</h2>
                  <p>
                    Pesquise estabelecimentos, inspecione métricas operacionais, atribua planos SaaS completos ou
                    gerencie o status operacional com registro obrigatório de auditoria.
                  </p>
                </div>
              </div>

              <section className="platform-admin-panel">
                <div className="platform-admin-filter-toolbar">
                  <label className="platform-admin-filter-field">
                    <span>Buscar por nome ou slug</span>
                    <input
                      type="search"
                      placeholder="Ex.: aurora, barbearia, studio..."
                      value={tenantSearch}
                      onChange={(e) => setTenantSearch(e.target.value)}
                    />
                  </label>
                  <label className="platform-admin-filter-field">
                    <span>Status operacional</span>
                    <select
                      value={tenantStatusFilter}
                      onChange={(e) => setTenantStatusFilter(e.target.value)}
                    >
                      <option value="">Todos os status</option>
                      <option value="ACTIVE">Ativas (ACTIVE)</option>
                      <option value="SUSPENDED">Suspensas (SUSPENDED)</option>
                      <option value="CLOSED">Encerradas (CLOSED)</option>
                    </select>
                  </label>
                  <label className="platform-admin-filter-field">
                    <span>Plano vinculado</span>
                    <select
                      value={tenantPlanFilter}
                      onChange={(e) => setTenantPlanFilter(e.target.value)}
                    >
                      <option value="">Todos os planos</option>
                      <option value="FREE">FREE (Gratuito)</option>
                      <option value="STARTER">STARTER</option>
                      <option value="PRO">PRO</option>
                      <option value="BUSINESS">BUSINESS (Completo)</option>
                    </select>
                  </label>
                  <div className="platform-admin-filter-actions">
                    <button
                      type="button"
                      className="primary-button"
                      onClick={() => void refreshTenants(0)}
                      disabled={busyAction === "filter-tenants"}
                    >
                      {busyAction === "filter-tenants" ? "Filtrando..." : "Aplicar filtros"}
                    </button>
                    <button
                      type="button"
                      className="secondary-button"
                      onClick={() => {
                        setTenantSearch("");
                        setTenantStatusFilter("");
                        setTenantPlanFilter("");
                        void refreshTenants(0);
                      }}
                    >
                      Limpar
                    </button>
                  </div>
                </div>

                {/* Modal / Panel: Assign Plan to Tenant */}
                {selectedTenantForPlan && (
                  <form className="platform-admin-action-modal" onSubmit={handleAssignTenantPlan}>
                    <div className="platform-admin-action-modal-head">
                      <div>
                        <span className="eyebrow">Concessão / Alteração de Plano SaaS</span>
                        <h4>
                          Atribuir plano para {selectedTenantForPlan.displayName} (<code>{selectedTenantForPlan.slug}</code>)
                        </h4>
                      </div>
                      <button
                        type="button"
                        className="secondary-button"
                        onClick={() => setSelectedTenantForPlan(null)}
                      >
                        Cancelar
                      </button>
                    </div>
                    <p className="platform-admin-modal-note">
                      Atribuir o plano <strong>BUSINESS</strong> libera imediatamente até 15 membros de equipe, 5
                      unidades de negócio, relatórios avançados (incluindo balancete contábil) e automações para o
                      administrador da empresa.
                    </p>
                    <div className="platform-admin-modal-grid">
                      <label>
                        Plano SaaS de destino
                        <select
                          value={targetTenantPlanCode}
                          onChange={(e) =>
                            setTargetTenantPlanCode(
                              e.target.value as "FREE" | "STARTER" | "PRO" | "BUSINESS",
                            )
                          }
                        >
                          <option value="BUSINESS">KOVIAN Business — Completo (15 membros, 5 unidades, relatórios avançados)</option>
                          <option value="PRO">KOVIAN Pro — Intermediário (5 membros, 2 unidades, relatórios gerenciais)</option>
                          <option value="STARTER">KOVIAN Starter — Inicial (2 membros, 1 unidade)</option>
                          <option value="FREE">KOVIAN Gratuito — Básico (3 membros, 1 unidade)</option>
                        </select>
                      </label>
                      <label>
                        Motivo administrativo (gravado na auditoria)
                        <input
                          type="text"
                          required
                          minLength={3}
                          maxLength={240}
                          value={tenantPlanReason}
                          onChange={(e) => setTenantPlanReason(e.target.value)}
                          placeholder="Ex.: Liberação de plano empresarial completo para operação e validação"
                        />
                      </label>
                    </div>
                    <div className="platform-admin-modal-footer">
                      <button
                        type="submit"
                        className="primary-button"
                        disabled={busyAction === `tenant-plan-${selectedTenantForPlan.id}`}
                      >
                        {busyAction === `tenant-plan-${selectedTenantForPlan.id}`
                          ? "Aplicando plano..."
                          : `Confirmar plano ${targetTenantPlanCode}`}
                      </button>
                    </div>
                  </form>
                )}

                {/* Modal / Panel: Change Tenant Status */}
                {selectedTenantForStatus && (
                  <form className="platform-admin-action-modal warn" onSubmit={handleUpdateTenantStatus}>
                    <div className="platform-admin-action-modal-head">
                      <div>
                        <span className="eyebrow">Governança de Status Operacional</span>
                        <h4>
                          Alterar status de {selectedTenantForStatus.displayName} (<code>{selectedTenantForStatus.slug}</code>)
                        </h4>
                      </div>
                      <button
                        type="button"
                        className="secondary-button"
                        onClick={() => setSelectedTenantForStatus(null)}
                      >
                        Cancelar
                      </button>
                    </div>
                    <div className="platform-admin-consequence-box">
                      <strong>O que acontece ao alterar o status desta empresa:</strong>
                      <ul>
                        <li>
                          <strong>ACTIVE (Ativa):</strong> Restaura o acesso operacional completo para proprietários e
                          equipe da empresa.
                        </li>
                        <li>
                          <strong>SUSPENDED (Suspensa):</strong> Bloqueia novas operações autenticadas do tenant até
                          regularização. <em>Nenhum dado de clientes, agenda ou histórico financeiro é apagado.</em>
                        </li>
                        <li>
                          <strong>CLOSED (Encerrada):</strong> Encerra permanentemente a operação do estabelecimento,
                          preservando integralmente os registros contábeis e fiscais para conformidade.
                        </li>
                      </ul>
                    </div>
                    <div className="platform-admin-modal-grid">
                      <label>
                        Novo status operacional
                        <select
                          value={nextTenantStatus}
                          onChange={(e) =>
                            setNextTenantStatus(e.target.value as "ACTIVE" | "SUSPENDED" | "CLOSED")
                          }
                        >
                          <option value="ACTIVE">ACTIVE (Ativa)</option>
                          <option value="SUSPENDED">SUSPENDED (Suspensa)</option>
                          <option value="CLOSED">CLOSED (Encerrada)</option>
                        </select>
                      </label>
                      <label>
                        Justificativa obrigatória para auditoria (3 a 240 caracteres)
                        <input
                          type="text"
                          required
                          minLength={3}
                          maxLength={240}
                          value={tenantStatusReason}
                          onChange={(e) => setTenantStatusReason(e.target.value)}
                          placeholder="Ex.: Solicitação contratual ou regularização financeira"
                        />
                      </label>
                    </div>
                    <div className="platform-admin-modal-footer">
                      <button
                        type="submit"
                        className="danger-button"
                        disabled={busyAction === `tenant-status-${selectedTenantForStatus.id}`}
                      >
                        {busyAction === `tenant-status-${selectedTenantForStatus.id}`
                          ? "Salvando..."
                          : `Confirmar alteração para ${nextTenantStatus}`}
                      </button>
                    </div>
                  </form>
                )}

                {/* Drawer / Inspection Panel for Selected Tenant */}
                {inspectedTenant && (
                  <div className="platform-admin-action-modal">
                    <div className="platform-admin-action-modal-head">
                      <div>
                        <span className="eyebrow">Ficha Técnica da Empresa</span>
                        <h4>
                          {inspectedTenant.displayName} (<code>{inspectedTenant.slug}</code>)
                        </h4>
                      </div>
                      <button
                        type="button"
                        className="secondary-button"
                        onClick={() => setInspectedTenant(null)}
                      >
                        Fechar detalhes
                      </button>
                    </div>
                    <div className="platform-admin-detail-grid">
                      <div>
                        <span>ID do Tenant</span>
                        <strong>
                          <code>{inspectedTenant.id}</code>
                        </strong>
                      </div>
                      <div>
                        <span>Segmento</span>
                        <strong>{BUSINESS_TYPE_LABELS[inspectedTenant.businessType] ?? inspectedTenant.businessType}</strong>
                      </div>
                      <div>
                        <span>Fuso Horário (IANA)</span>
                        <strong>{inspectedTenant.timezoneId}</strong>
                      </div>
                      <div>
                        <span>Plano / Assinatura</span>
                        <strong>
                          {inspectedTenant.planCode} ({inspectedTenant.subscriptionStatus}) · {inspectedTenant.billingProvider}
                        </strong>
                      </div>
                      <div>
                        <span>Métricas de Uso</span>
                        <strong>
                          {inspectedTenant.activeMembers} membros · {inspectedTenant.totalCustomers} clientes ·{" "}
                          {inspectedTenant.totalBookings} agendamentos
                        </strong>
                      </div>
                      <div>
                        <span>Data de Cadastro</span>
                        <strong>{formatDateTime(inspectedTenant.createdAt)}</strong>
                      </div>
                    </div>
                    <div className="platform-admin-modal-footer">
                      <a
                        href={`/book/${encodeURIComponent(inspectedTenant.slug)}`}
                        className="secondary-button"
                      >
                        Ver Página Pública (/book/{inspectedTenant.slug})
                      </a>
                      <button
                        type="button"
                        className="primary-button"
                        onClick={() => {
                          setSelectedTenantForPlan(inspectedTenant);
                          setTargetTenantPlanCode("BUSINESS");
                          setInspectedTenant(null);
                        }}
                      >
                        Atribuir Plano SaaS
                      </button>
                    </div>
                  </div>
                )}

                <div className="table-scroll">
                  <table className="data-table">
                    <thead>
                      <tr>
                        <th>Empresa / Slug</th>
                        <th>Status</th>
                        <th>Segmento / Fuso</th>
                        <th>Plano &amp; Cobrança</th>
                        <th>Equipe / Clientes / Agenda</th>
                        <th>Cadastro</th>
                        <th>Ações</th>
                      </tr>
                    </thead>
                    <tbody>
                      {filteredTenants.map((tenant) => (
                        <tr key={tenant.id}>
                          <td>
                            <strong>{tenant.displayName}</strong>
                            <div className="platform-admin-cell-sub">
                              <code>{tenant.slug}</code>
                            </div>
                          </td>
                          <td>
                            <span
                              className={
                                tenant.status === "ACTIVE"
                                  ? "status-pill ok"
                                  : tenant.status === "SUSPENDED"
                                    ? "status-pill warn"
                                    : "status-pill danger"
                              }
                            >
                              {tenant.status === "ACTIVE"
                                ? "Ativa"
                                : tenant.status === "SUSPENDED"
                                  ? "Suspensa"
                                  : "Encerrada"}
                            </span>
                          </td>
                          <td>
                            <div>{BUSINESS_TYPE_LABELS[tenant.businessType] ?? tenant.businessType}</div>
                            <small className="platform-admin-cell-sub">{tenant.timezoneId}</small>
                          </td>
                          <td>
                            <span
                              className={
                                tenant.planCode === "BUSINESS"
                                  ? "status-pill ok"
                                  : tenant.planCode === "PRO"
                                    ? "status-pill neutral"
                                    : "status-pill neutral"
                              }
                            >
                              {tenant.planCode}
                            </span>
                            <div className="platform-admin-cell-sub">
                              {tenant.subscriptionStatus} · {tenant.billingProvider}
                            </div>
                          </td>
                          <td>
                            <strong>{tenant.activeMembers}</strong> eq · <strong>{tenant.totalCustomers}</strong> cli ·{" "}
                            <strong>{tenant.totalBookings}</strong> ag
                          </td>
                          <td>
                            <div>{formatDateOnly(tenant.createdAt)}</div>
                            <small className="platform-admin-cell-sub">
                              Atu: {formatDateOnly(tenant.updatedAt)}
                            </small>
                          </td>
                          <td>
                            <div className="platform-admin-row-actions">
                              <button
                                type="button"
                                className="secondary-button"
                                onClick={() => setInspectedTenant(tenant)}
                              >
                                Detalhes
                              </button>
                              <button
                                type="button"
                                className="secondary-button"
                                onClick={() => {
                                  setSelectedTenantForPlan(tenant);
                                  setTargetTenantPlanCode("BUSINESS");
                                }}
                              >
                                Plano
                              </button>
                              <button
                                type="button"
                                className="secondary-button"
                                onClick={() => {
                                  setSelectedTenantForStatus(tenant);
                                  setNextTenantStatus(tenant.status === "ACTIVE" ? "SUSPENDED" : "ACTIVE");
                                  setTenantStatusReason("");
                                }}
                              >
                                Status
                              </button>
                            </div>
                          </td>
                        </tr>
                      ))}
                      {filteredTenants.length === 0 && (
                        <tr>
                          <td colSpan={7}>
                            <div className="platform-admin-empty-box">
                              <strong>Nenhuma empresa encontrada para os filtros selecionados</strong>
                              <p>Ajuste a busca ou cadastre um novo estabelecimento pelo Portal das Empresas.</p>
                            </div>
                          </td>
                        </tr>
                      )}
                    </tbody>
                  </table>
                </div>

                <div className="platform-admin-pagination">
                  <span>Página {tenantPage + 1}</span>
                  <div>
                    <button
                      type="button"
                      className="secondary-button"
                      disabled={tenantPage === 0 || busyAction === "filter-tenants"}
                      onClick={() => void refreshTenants(Math.max(0, tenantPage - 1))}
                    >
                      Anterior
                    </button>
                    <button
                      type="button"
                      className="secondary-button"
                      disabled={tenants.length < tenantPageSize || busyAction === "filter-tenants"}
                      onClick={() => void refreshTenants(tenantPage + 1)}
                    >
                      Próxima
                    </button>
                  </div>
                </div>
              </section>
            </div>
          )}

          {/* MODULE 3: PLANS & SUBSCRIPTIONS */}
          {section === "plans" && (
            <div className="platform-admin-section-stack">
              <div className="platform-admin-section-header">
                <div>
                  <span className="eyebrow">Módulo 3 · Catálogo Comercial e Assinaturas</span>
                  <h2>Planos SaaS e Limites Operacionais</h2>
                  <p>
                    Apresentação comercial e técnica dos planos do KOVIAN, com recursos traduzidos em indicadores
                    humanos e controle de disponibilidade para novas assinaturas.
                  </p>
                </div>
              </div>

              {/* Confirmation Modal before Toggling Plan Status */}
              {pendingPlanToggle && (
                <div className="platform-admin-action-modal warn" role="dialog" aria-modal="true">
                  <div className="platform-admin-action-modal-head">
                    <div>
                      <span className="eyebrow">Confirmação de Catálogo Comercial</span>
                      <h4>
                        {pendingPlanToggle.active ? "Desativar" : "Ativar"} plano {pendingPlanToggle.displayName} (
                        <code>
                          {pendingPlanToggle.code} v{pendingPlanToggle.version}
                        </code>
                        )?
                      </h4>
                    </div>
                  </div>
                  <p className="platform-admin-modal-note">
                    {pendingPlanToggle.active
                      ? "Ao desativar esta versão do plano, ela deixa de ficar disponível para novas contratações self-service, mas assinaturas já ativas continuam funcionando normalmente."
                      : "Ao ativar esta versão do plano, ela passa a ficar publicada e elegível para contratação pelas empresas na plataforma."}
                  </p>
                  <div className="platform-admin-modal-footer">
                    <button
                      type="button"
                      className="secondary-button"
                      onClick={() => setPendingPlanToggle(null)}
                    >
                      Cancelar
                    </button>
                    <button
                      type="button"
                      className="primary-button"
                      disabled={busyAction === `plan-${pendingPlanToggle.id}`}
                      onClick={() => void handleConfirmTogglePlanActive()}
                    >
                      {busyAction === `plan-${pendingPlanToggle.id}`
                        ? "Atualizando..."
                        : pendingPlanToggle.active
                          ? "Confirmar Desativação"
                          : "Confirmar Ativação Comercial"}
                    </button>
                  </div>
                </div>
              )}

              {/* Redesigned Commercial & Administrative Plan Cards (Zero raw JSON on main card) */}
              <div className="platform-admin-plans-grid">
                {plans.map((plan) => {
                  const ent = parsePlanEntitlements(plan.entitlementsJson);
                  const isFree = Number(plan.priceAmount) === 0;
                  return (
                    <article
                      key={plan.id}
                      className={`platform-admin-plan-card ${plan.code === "BUSINESS" ? "featured" : ""}`}
                    >
                      <div className="platform-admin-plan-card-top">
                        <div>
                          <span className="platform-admin-plan-code">
                            {plan.code} · Versão {plan.version}
                          </span>
                          <h3>{plan.displayName}</h3>
                        </div>
                        <span className={plan.active ? "status-pill ok" : "status-pill warn"}>
                          {plan.active ? "Ativo no Catálogo" : "Rascunho Comercial"}
                        </span>
                      </div>

                      <div className="platform-admin-plan-pricing">
                        <strong>
                          {isFree ? "Gratuito" : formatMoney(Number(plan.priceAmount), plan.currency)}
                        </strong>
                        <span>{isFree ? "Plano base permanente" : `/ ${formatBillingInterval(plan.billingInterval)}`}</span>
                      </div>

                      <p className="platform-admin-plan-description">{plan.description}</p>

                      {/* Human-Readable Limits & Feature Badges */}
                      <div className="platform-admin-entitlements-grid">
                        <div className="platform-admin-entitlement-item">
                          <span>Unidades de Negócio</span>
                          <strong>{ent.units !== null ? `Até ${ent.units} unidade(s)` : "1 unidade"}</strong>
                        </div>
                        <div className="platform-admin-entitlement-item">
                          <span>Membros da Equipe</span>
                          <strong>{ent.teamSeats !== null ? `Até ${ent.teamSeats} membro(s)` : "Ilimitado"}</strong>
                        </div>
                        <div className="platform-admin-entitlement-item">
                          <span>Nível de Relatórios</span>
                          <strong>{ent.reports}</strong>
                        </div>
                        <div className="platform-admin-entitlement-item">
                          <span>Módulo Financeiro</span>
                          <strong>{ent.finance}</strong>
                        </div>
                        <div className="platform-admin-entitlement-item">
                          <span>Automações</span>
                          <strong>{ent.automations}</strong>
                        </div>
                        <div className="platform-admin-entitlement-item">
                          <span>CRM &amp; Histórico</span>
                          <strong>{ent.customerHistory}</strong>
                        </div>
                        <div className="platform-admin-entitlement-item">
                          <span>Franquia Kovi AI</span>
                          <strong>
                            {ent.aiMonthlyAllowance > 0 ? `${ent.aiMonthlyAllowance} créditos/mês` : "Não incluído"}
                          </strong>
                        </div>
                        <div className="platform-admin-entitlement-item">
                          <span>Branding &amp; Suporte</span>
                          <strong>
                            {ent.customBranding} · {ent.support}
                          </strong>
                        </div>
                      </div>

                      <div className="platform-admin-feature-tags">
                        {ent.publicBooking && <span className="platform-admin-tag">Agendamento Público</span>}
                        {ent.waitlist && <span className="platform-admin-tag">Lista de Espera &amp; Turmas</span>}
                        {ent.prioritySupport && <span className="platform-admin-tag">Suporte Prioritário</span>}
                      </div>

                      <div className="platform-admin-plan-footer">
                        <div className="platform-admin-subscriber-metric">
                          <strong>{plan.activeSubscribers}</strong>
                          <span>empresa(s) assinante(s)</span>
                        </div>
                        <button
                          type="button"
                          className={plan.active ? "secondary-button" : "primary-button"}
                          disabled={busyAction === `plan-${plan.id}`}
                          onClick={() => setPendingPlanToggle(plan)}
                        >
                          {plan.active ? "Mover para Rascunho" : "Ativar Plano"}
                        </button>
                      </div>

                      <details className="platform-admin-technical-details">
                        <summary>Especificação técnica de limites (JSON)</summary>
                        <pre>{prettyJson(plan.entitlementsJson)}</pre>
                      </details>
                    </article>
                  );
                })}
              </div>

              {/* Subscriptions Table with Filters */}
              <section className="platform-admin-panel">
                <div className="platform-admin-panel-head">
                  <div>
                    <h3>Assinaturas Vinculadas ({subscriptions.length})</h3>
                    <p>Contratos de assinatura de empresas e status de ciclo de cobrança.</p>
                  </div>
                </div>

                <div className="platform-admin-filter-toolbar">
                  <label className="platform-admin-filter-field">
                    <span>Buscar empresa ou plano</span>
                    <input
                      type="search"
                      placeholder="Slug, nome da empresa ou código do plano..."
                      value={subscriptionSearch}
                      onChange={(e) => setSubscriptionSearch(e.target.value)}
                    />
                  </label>
                  <label className="platform-admin-filter-field">
                    <span>Status da assinatura</span>
                    <select
                      value={subscriptionStatusFilter}
                      onChange={(e) => setSubscriptionStatusFilter(e.target.value)}
                    >
                      <option value="">Todos</option>
                      <option value="ACTIVE">ACTIVE (Ativa)</option>
                      <option value="TRIALING">TRIALING (Em avaliação)</option>
                      <option value="PAST_DUE">PAST_DUE (Em atraso)</option>
                      <option value="SUSPENDED">SUSPENDED (Suspensa)</option>
                      <option value="CANCELLED">CANCELLED (Cancelada)</option>
                    </select>
                  </label>
                  <label className="platform-admin-filter-field">
                    <span>Provedor</span>
                    <select
                      value={subscriptionProviderFilter}
                      onChange={(e) => setSubscriptionProviderFilter(e.target.value)}
                    >
                      <option value="">Todos</option>
                      <option value="MANUAL">MANUAL / Concessão Admin</option>
                      <option value="STRIPE">STRIPE</option>
                      <option value="MERCADO_PAGO">MERCADO_PAGO</option>
                    </select>
                  </label>
                  <div className="platform-admin-filter-actions">
                    <button
                      type="button"
                      className="primary-button"
                      onClick={() => void refreshSubscriptions(0)}
                      disabled={busyAction === "filter-subscriptions"}
                    >
                      Filtrar
                    </button>
                  </div>
                </div>

                <div className="table-scroll">
                  <table className="data-table">
                    <thead>
                      <tr>
                        <th>Empresa</th>
                        <th>Plano</th>
                        <th>Status</th>
                        <th>Provedor</th>
                        <th>Ciclo / Moeda</th>
                        <th>Fim do Período</th>
                        <th>Atualizado em</th>
                      </tr>
                    </thead>
                    <tbody>
                      {subscriptions.map((sub) => (
                        <tr key={sub.id}>
                          <td>
                            <strong>{sub.tenantName}</strong>
                            <div className="platform-admin-cell-sub">
                              <code>{sub.tenantSlug}</code>
                            </div>
                          </td>
                          <td>
                            <strong>{sub.planName}</strong> ({sub.planCode})
                          </td>
                          <td>
                            <span
                              className={
                                sub.status === "ACTIVE" || sub.status === "TRIALING"
                                  ? "status-pill ok"
                                  : sub.status === "PAST_DUE"
                                    ? "status-pill danger"
                                    : "status-pill warn"
                              }
                            >
                              {sub.status}
                            </span>
                          </td>
                          <td>{sub.billingProvider}</td>
                          <td>
                            {formatBillingInterval(sub.billingInterval)} · {sub.currency}
                          </td>
                          <td>{formatDateTime(sub.currentPeriodEnd)}</td>
                          <td>{formatDateTime(sub.updatedAt)}</td>
                        </tr>
                      ))}
                      {subscriptions.length === 0 && (
                        <tr>
                          <td colSpan={7}>Nenhuma assinatura encontrada para os filtros informados.</td>
                        </tr>
                      )}
                    </tbody>
                  </table>
                </div>
              </section>
            </div>
          )}

          {/* MODULE 4: PLATFORM ADMIN USERS */}
          {section === "admins" && (
            <div className="platform-admin-section-stack">
              <div className="platform-admin-section-header">
                <div>
                  <span className="eyebrow">Módulo 4 · Governança de Acesso Global</span>
                  <h2>Usuários Administrativos da Plataforma ({adminUsers.length})</h2>
                  <p>
                    Gerencie operadores com permissão <code>PLATFORM_ADMIN</code>. A plataforma impede a desativação do
                    último administrador ativo e o auto-bloqueio da sessão atual.
                  </p>
                </div>
              </div>

              {pendingAdminToggle && (
                <div className="platform-admin-action-modal warn" role="dialog" aria-modal="true">
                  <div className="platform-admin-action-modal-head">
                    <div>
                      <span className="eyebrow">Confirmação de Segurança</span>
                      <h4>
                        {pendingAdminToggle.status === "ACTIVE" ? "Suspender" : "Reativar"} administrador{" "}
                        {pendingAdminToggle.displayName} ({pendingAdminToggle.email})?
                      </h4>
                    </div>
                  </div>
                  <p className="platform-admin-modal-note">
                    {pendingAdminToggle.status === "ACTIVE"
                      ? "Ao suspender este administrador, todas as sessões ativas dele serão revogadas imediatamente."
                      : "Ao reativar este administrador, ele poderá autenticar novamente em /admin/login."}
                  </p>
                  <div className="platform-admin-modal-footer">
                    <button
                      type="button"
                      className="secondary-button"
                      onClick={() => setPendingAdminToggle(null)}
                    >
                      Cancelar
                    </button>
                    <button
                      type="button"
                      className="danger-button"
                      disabled={busyAction === `admin-user-${pendingAdminToggle.id}`}
                      onClick={() => void handleConfirmToggleAdminUserStatus()}
                    >
                      Confirmar
                    </button>
                  </div>
                </div>
              )}

              <section className="platform-admin-panel">
                <div className="table-scroll">
                  <table className="data-table">
                    <thead>
                      <tr>
                        <th>Nome</th>
                        <th>E-mail</th>
                        <th>Papel</th>
                        <th>Status</th>
                        <th>Último Login</th>
                        <th>Criado em</th>
                        <th>Ações</th>
                      </tr>
                    </thead>
                    <tbody>
                      {adminUsers.map((user) => {
                        const isSelf = currentAdmin?.id === user.id;
                        return (
                          <tr key={user.id}>
                            <td>
                              <strong>{user.displayName}</strong>
                              {isSelf && <span className="platform-admin-self-tag">Você</span>}
                            </td>
                            <td>{user.email}</td>
                            <td>
                              <code>{user.role}</code>
                            </td>
                            <td>
                              <span className={user.status === "ACTIVE" ? "status-pill ok" : "status-pill danger"}>
                                {user.status === "ACTIVE" ? "Ativo" : "Suspenso"}
                              </span>
                            </td>
                            <td>{formatDateTime(user.lastLoginAt)}</td>
                            <td>{formatDateTime(user.createdAt)}</td>
                            <td>
                              <button
                                type="button"
                                className="secondary-button"
                                disabled={isSelf || busyAction === `admin-user-${user.id}`}
                                title={
                                  isSelf
                                    ? "Você não pode suspender sua própria conta administrativa ativa"
                                    : undefined
                                }
                                onClick={() => setPendingAdminToggle(user)}
                              >
                                {isSelf
                                  ? "Sessão Atual"
                                  : user.status === "ACTIVE"
                                    ? "Suspender"
                                    : "Reativar"}
                              </button>
                            </td>
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                </div>
              </section>

              <div className="platform-admin-two-col">
                <form className="platform-admin-panel" onSubmit={handleCreateAdminUser}>
                  <div className="platform-admin-panel-head">
                    <div>
                      <h3>Cadastrar Novo Administrador Global</h3>
                      <p>Concede acesso ao console /admin com senha criptografada via BCrypt.</p>
                    </div>
                  </div>
                  <div className="platform-admin-form-stack">
                    <label>
                      Nome completo
                      <input
                        type="text"
                        required
                        minLength={2}
                        maxLength={180}
                        value={newAdminName}
                        onChange={(e) => setNewAdminName(e.target.value)}
                        placeholder="Ex.: Equipe de Segurança KOVIAN"
                      />
                    </label>
                    <label>
                      E-mail corporativo
                      <input
                        type="email"
                        required
                        value={newAdminEmail}
                        onChange={(e) => setNewAdminEmail(e.target.value)}
                        placeholder="secops@kovian.app"
                      />
                    </label>
                    <label>
                      Senha inicial forte
                      <div className="platform-admin-password-row">
                        <input
                          type={showNewAdminPassword ? "text" : "password"}
                          required
                          minLength={12}
                          maxLength={128}
                          value={newAdminPassword}
                          onChange={(e) => setNewAdminPassword(e.target.value)}
                          placeholder="Mínimo de 12 caracteres"
                        />
                        <button
                          type="button"
                          className="secondary-button"
                          onClick={() => setShowNewAdminPassword((v) => !v)}
                        >
                          {showNewAdminPassword ? "Ocultar" : "Mostrar"}
                        </button>
                      </div>
                    </label>
                    <div className="platform-admin-pwd-checklist">
                      <span className={newPasswordChecks.length ? "ok" : ""}>12+ caracteres</span>
                      <span className={newPasswordChecks.upper ? "ok" : ""}>Letra maiúscula</span>
                      <span className={newPasswordChecks.lower ? "ok" : ""}>Letra minúscula</span>
                      <span className={newPasswordChecks.digitOrSymbol ? "ok" : ""}>Número ou símbolo</span>
                    </div>
                    <button
                      type="submit"
                      className="primary-button"
                      disabled={busyAction === "create-admin"}
                    >
                      {busyAction === "create-admin" ? "Cadastrando..." : "Criar Administrador Global"}
                    </button>
                  </div>
                </form>

                <form className="platform-admin-panel" onSubmit={handleChangePassword}>
                  <div className="platform-admin-panel-head">
                    <div>
                      <h3>Rotacionar Minha Senha Administrativa</h3>
                      <p>Atualiza sua credencial e revoga outras sessões abertas em dispositivos secundários.</p>
                    </div>
                  </div>
                  <div className="platform-admin-form-stack">
                    <label>
                      Senha atual
                      <div className="platform-admin-password-row">
                        <input
                          type={showCurrentPassword ? "text" : "password"}
                          required
                          value={currentPassword}
                          onChange={(e) => setCurrentPassword(e.target.value)}
                        />
                        <button
                          type="button"
                          className="secondary-button"
                          onClick={() => setShowCurrentPassword((v) => !v)}
                        >
                          {showCurrentPassword ? "Ocultar" : "Mostrar"}
                        </button>
                      </div>
                    </label>
                    <label>
                      Nova senha forte (mínimo de 12 caracteres)
                      <div className="platform-admin-password-row">
                        <input
                          type={showRotatedPassword ? "text" : "password"}
                          required
                          minLength={12}
                          maxLength={128}
                          value={newPassword}
                          onChange={(e) => setNewPassword(e.target.value)}
                        />
                        <button
                          type="button"
                          className="secondary-button"
                          onClick={() => setShowRotatedPassword((v) => !v)}
                        >
                          {showRotatedPassword ? "Ocultar" : "Mostrar"}
                        </button>
                      </div>
                    </label>
                    <button
                      type="submit"
                      className="secondary-button"
                      disabled={busyAction === "change-password"}
                    >
                      {busyAction === "change-password" ? "Atualizando..." : "Atualizar Minha Senha"}
                    </button>
                  </div>
                </form>
              </div>
            </div>
          )}

          {/* MODULE 5: AUDIT TRAIL */}
          {section === "audit" && (
            <div className="platform-admin-section-stack">
              <div className="platform-admin-section-header">
                <div>
                  <span className="eyebrow">Módulo 5 · Conformidade e Rastreabilidade</span>
                  <h2>Trilha de Auditoria Global Imutável</h2>
                  <p>
                    Registro somente-leitura (<code>append-only</code>) protegido por triggers no PostgreSQL contra
                    edição ou exclusão.
                  </p>
                </div>
              </div>

              <section className="platform-admin-panel">
                <div className="platform-admin-filter-toolbar">
                  <label className="platform-admin-filter-field">
                    <span>Ação administrativa</span>
                    <input
                      type="search"
                      placeholder="Ex.: LOGIN, TENANT, PLAN..."
                      value={auditActionFilter}
                      onChange={(e) => setAuditActionFilter(e.target.value)}
                    />
                  </label>
                  <label className="platform-admin-filter-field">
                    <span>Ator (E-mail)</span>
                    <input
                      type="search"
                      placeholder="Ex.: kovacsruan@gmail.com"
                      value={auditActorFilter}
                      onChange={(e) => setAuditActorFilter(e.target.value)}
                    />
                  </label>
                  <label className="platform-admin-filter-field">
                    <span>Tipo de recurso</span>
                    <select
                      value={auditResourceFilter}
                      onChange={(e) => setAuditResourceFilter(e.target.value)}
                    >
                      <option value="">Todos os recursos</option>
                      <option value="PLATFORM_ADMIN">PLATFORM_ADMIN</option>
                      <option value="TENANT">TENANT</option>
                      <option value="SAAS_PLAN">SAAS_PLAN</option>
                      <option value="PLATFORM_SETTING">PLATFORM_SETTING</option>
                    </select>
                  </label>
                  <label className="platform-admin-filter-field">
                    <span>De (Data)</span>
                    <input
                      type="date"
                      value={auditFromDate}
                      onChange={(e) => setAuditFromDate(e.target.value)}
                    />
                  </label>
                  <label className="platform-admin-filter-field">
                    <span>Até (Data)</span>
                    <input
                      type="date"
                      value={auditToDate}
                      onChange={(e) => setAuditToDate(e.target.value)}
                    />
                  </label>
                  <div className="platform-admin-filter-actions">
                    <button
                      type="button"
                      className="primary-button"
                      onClick={() => void refreshAuditEvents(0)}
                      disabled={busyAction === "filter-audit"}
                    >
                      {busyAction === "filter-audit" ? "Filtrando..." : "Filtrar"}
                    </button>
                    <button
                      type="button"
                      className="secondary-button"
                      onClick={() => {
                        setAuditActionFilter("");
                        setAuditActorFilter("");
                        setAuditResourceFilter("");
                        setAuditFromDate("");
                        setAuditToDate("");
                        void refreshAuditEvents(0);
                      }}
                    >
                      Limpar
                    </button>
                  </div>
                </div>

                <div className="table-scroll">
                  <table className="data-table">
                    <thead>
                      <tr>
                        <th>Data / Hora</th>
                        <th>Ator</th>
                        <th>Ação</th>
                        <th>Recurso</th>
                        <th>Detalhes Auditados</th>
                      </tr>
                    </thead>
                    <tbody>
                      {auditEvents.map((evt) => {
                        const badge = AUDIT_ACTION_LABELS[evt.action] ?? {
                          label: evt.action,
                          tone: "neutral" as const,
                        };
                        return (
                          <tr key={evt.id}>
                            <td>{formatDateTime(evt.occurredAt)}</td>
                            <td>{evt.actorEmail ?? "Sistema"}</td>
                            <td>
                              <span className={`status-pill ${badge.tone}`}>{badge.label}</span>
                              <div className="platform-admin-cell-sub">
                                <code>{evt.action}</code>
                              </div>
                            </td>
                            <td>
                              <strong>{evt.resourceType}</strong>
                              <div className="platform-admin-cell-sub">
                                <code>{evt.resourceId ?? "-"}</code>
                              </div>
                            </td>
                            <td>
                              <div className="platform-admin-metadata-summary">
                                {summarizeAuditMetadata(evt.metadataJson)}
                              </div>
                              {evt.metadataJson && evt.metadataJson !== "{}" && (
                                <details className="platform-admin-inline-details">
                                  <summary>Ver JSON</summary>
                                  <pre>{prettyJson(evt.metadataJson)}</pre>
                                </details>
                              )}
                            </td>
                          </tr>
                        );
                      })}
                      {auditEvents.length === 0 && (
                        <tr>
                          <td colSpan={5}>Nenhum evento encontrado para os critérios selecionados.</td>
                        </tr>
                      )}
                    </tbody>
                  </table>
                </div>

                <div className="platform-admin-pagination">
                  <span>Página {auditPage + 1}</span>
                  <div>
                    <button
                      type="button"
                      className="secondary-button"
                      disabled={auditPage === 0 || busyAction === "filter-audit"}
                      onClick={() => void refreshAuditEvents(Math.max(0, auditPage - 1))}
                    >
                      Anterior
                    </button>
                    <button
                      type="button"
                      className="secondary-button"
                      disabled={auditEvents.length < auditPageSize || busyAction === "filter-audit"}
                      onClick={() => void refreshAuditEvents(auditPage + 1)}
                    >
                      Próxima
                    </button>
                  </div>
                </div>
              </section>
            </div>
          )}

          {/* MODULE 6: PLATFORM SETTINGS */}
          {section === "settings" && settingsPayload && (
            <div className="platform-admin-section-stack">
              <div className="platform-admin-section-header">
                <div>
                  <span className="eyebrow">Módulo 6 · Parâmetros Globais e Diagnóstico</span>
                  <h2>Configurações da Plataforma</h2>
                  <p>
                    Separação clara entre diagnósticos de infraestrutura do servidor (variáveis de ambiente) e
                    parâmetros operacionais editáveis em banco (<code>platform_settings</code>).
                  </p>
                </div>
              </div>

              {/* Read-Only Runtime Diagnostics */}
              <section className="platform-admin-panel">
                <div className="platform-admin-panel-head">
                  <div>
                    <h3>1. Diagnóstico de Ambiente e Integrações do Servidor (Somente Leitura)</h3>
                    <p>
                      Estes parâmetros refletem a configuração de inicialização do servidor Spring Boot
                      (<code>application.yml</code> / variáveis de ambiente). Para alterá-los, ajuste as variáveis no
                      ambiente do servidor e reinicie o serviço da API.
                    </p>
                  </div>
                  <span className="status-pill neutral">Variáveis de Ambiente</span>
                </div>

                <div className="platform-admin-runtime-grid">
                  <div className="platform-admin-runtime-card">
                    <div>
                      <span>Provedor OIDC / JWT Issuer</span>
                      <strong>
                        {settingsPayload.runtime.oidcConfigured ? "Configurado" : "Modo Local / Sem Issuer Externo"}
                      </strong>
                      
                    </div>
                    <span className={settingsPayload.runtime.oidcConfigured ? "status-pill ok" : "status-pill warn"}>
                      {settingsPayload.runtime.oidcConfigured ? "Ativo" : "Local"}
                    </span>
                  </div>

                  <div className="platform-admin-runtime-card">
                    <div>
                      <span>Política de Origens CORS</span>
                      <strong>
                        {settingsPayload.runtime.corsConfigured ? "Origens explícitas ativas" : "Padrão Localhost"}
                      </strong>
                      
                    </div>
                    <span className="status-pill ok">Protegido</span>
                  </div>

                  <div className="platform-admin-runtime-card">
                    <div>
                      <span>Integração Stripe Billing</span>
                      <strong>
                        {settingsPayload.runtime.stripeConfigured ? "Conectado" : "Configuração pendente"}
                      </strong>
                      
                    </div>
                    <span className={settingsPayload.runtime.stripeConfigured ? "status-pill ok" : "status-pill warn"}>
                      {settingsPayload.runtime.stripeConfigured ? "Conectado" : "Manual"}
                    </span>
                  </div>

                  <div className="platform-admin-runtime-card">
                    <div>
                      <span>Confiança em Cabeçalhos de Proxy (GeoIP)</span>
                      <strong>
                        {settingsPayload.runtime.trustProxyHeaders ? "Habilitado" : "Desativado (Conexão Direta)"}
                      </strong>
                      
                    </div>
                    <span className="status-pill neutral">
                      {settingsPayload.runtime.trustProxyHeaders ? "Proxy" : "Direto"}
                    </span>
                  </div>

                  <div className="platform-admin-runtime-card">
                    <div>
                      <span>Documentação OpenAPI / Swagger</span>
                      <strong>{settingsPayload.runtime.apiDocsEnabled ? "Exposta" : "Oculta por Segurança"}</strong>
                      
                    </div>
                    <span className="status-pill ok">
                      {settingsPayload.runtime.apiDocsEnabled ? "Pública" : "Restrita"}
                    </span>
                  </div>

                  <div className="platform-admin-runtime-card">
                    <div>
                      <span>Moedas Habilitadas no Checkout</span>
                      <strong>{settingsPayload.runtime.supportedCheckoutCurrencies.join(" · ")}</strong>
                      <p>Política cambial multi-região do KOVIAN</p>
                    </div>
                    <span className="status-pill ok">Multi-moeda</span>
                  </div>
                </div>
              </section>

              {/* Editable Persisted Platform Settings */}
              <div className="platform-admin-two-col">
                <section className="platform-admin-panel">
                  <div className="platform-admin-panel-head">
                    <div>
                      <h3>2. Catálogo de Parâmetros Operacionais</h3>
                      <p>Selecione um parâmetro abaixo para carregar no editor ou crie uma chave personalizada.</p>
                    </div>
                  </div>
                  <div className="platform-admin-presets-list">
                    {KNOWN_PLATFORM_SETTINGS.map((preset) => {
                      const persisted = settingsPayload.settings.find((s) => s.key === preset.key);
                      return (
                        <div key={preset.key} className="platform-admin-preset-item">
                          <div>
                            <span className="platform-admin-preset-cat">{preset.category}</span>
                            <strong>{preset.title}</strong>
                            <code>{preset.key}</code>
                            <p>{preset.description}</p>
                            {persisted && (
                              <small>
                                Valor atual: <code>{persisted.valueJson}</code> (atualizado em{" "}
                                {formatDateTime(persisted.updatedAt)})
                              </small>
                            )}
                          </div>
                          <button
                            type="button"
                            className="secondary-button"
                            onClick={() => {
                              setSettingKey(preset.key);
                              setSettingValueText(persisted ? persisted.valueJson : preset.sampleValue);
                              setSettingDescription(persisted?.description || preset.description);
                              setConfirmSaveSetting(false);
                            }}
                          >
                            Editar
                          </button>
                        </div>
                      );
                    })}
                  </div>
                </section>

                <form className="platform-admin-panel" onSubmit={handleSavePlatformSetting}>
                  <div className="platform-admin-panel-head">
                    <div>
                      <h3>Editor de Configuração Persistida</h3>
                      <p>Salva diretamente na tabela platform_settings e registra auditoria.</p>
                    </div>
                  </div>
                  <div className="platform-admin-form-stack">
                    <label>
                      Chave da configuração (a-z, números, pontos, hífens)
                      <input
                        type="text"
                        required
                        pattern="^[a-z0-9._-]{2,80}$"
                        value={settingKey}
                        onChange={(e) => {
                          setSettingKey(e.target.value);
                          setConfirmSaveSetting(false);
                        }}
                      />
                    </label>
                    <label>
                      Descrição operacional
                      <input
                        type="text"
                        maxLength={500}
                        value={settingDescription}
                        onChange={(e) => {
                          setSettingDescription(e.target.value);
                          setConfirmSaveSetting(false);
                        }}
                      />
                    </label>
                    <label>
                      Valor estruturado (JSON ou texto)
                      <textarea
                        rows={4}
                        required
                        value={settingValueText}
                        onChange={(e) => {
                          setSettingValueText(e.target.value);
                          setConfirmSaveSetting(false);
                        }}
                      />
                    </label>
                    {confirmSaveSetting && (
                      <div className="platform-admin-consequence-box">
                        <strong>Confirma a gravação da chave "{settingKey}"?</strong>
                        <p>Esta alteração será aplicada imediatamente e registrada em platform_audit_events.</p>
                      </div>
                    )}
                    <div className="platform-admin-row-actions">
                      <button
                        type="submit"
                        className="primary-button"
                        disabled={busyAction === "save-setting"}
                      >
                        {busyAction === "save-setting"
                          ? "Salvando..."
                          : confirmSaveSetting
                            ? "Confirmar e Salvar Agora"
                            : "Salvar Configuração"}
                      </button>
                      {confirmSaveSetting && (
                        <button
                          type="button"
                          className="secondary-button"
                          onClick={() => setConfirmSaveSetting(false)}
                        >
                          Cancelar
                        </button>
                      )}
                    </div>
                  </div>

                  {settingsPayload.settings.length > 0 && (
                    <div className="platform-admin-saved-settings-table">
                      <h4>Chaves Persistidas no Banco ({settingsPayload.settings.length})</h4>
                      <div className="table-scroll">
                        <table className="data-table">
                          <thead>
                            <tr>
                              <th>Chave</th>
                              <th>Valor Atual</th>
                              <th>Atualizado em</th>
                            </tr>
                          </thead>
                          <tbody>
                            {settingsPayload.settings.map((item) => (
                              <tr key={item.key}>
                                <td>
                                  <code>{item.key}</code>
                                  <div className="platform-admin-cell-sub">{item.description}</div>
                                </td>
                                <td>
                                  <code>{item.valueJson}</code>
                                </td>
                                <td>{formatDateTime(item.updatedAt)}</td>
                              </tr>
                            ))}
                          </tbody>
                        </table>
                      </div>
                    </div>
                  )}
                </form>
              </div>
            </div>
          )}
        </main>
      </div>
    </div>
  );
}
