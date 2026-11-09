/**
 * Typed Kovian API client.
 *
 * Authentication is intentionally injected by the caller. This module never
 * reads tokens from localStorage, never fabricates a tenant identity, and
 * never falls back to demo data after an authorization or network failure.
 */
export type WorkspaceMembership = {
  tenantId: string;
  tenantSlug: string;
  displayName: string;
  role: "OWNER" | "ADMIN" | "MANAGER" | "STAFF" | "VIEWER";
  membershipId: string;
};

export type Customer = {
  id: string;
  fullName: string;
  email: string | null;
  phone: string | null;
  status: "LEAD" | "ACTIVE" | "INACTIVE" | "ARCHIVED";
  notes: string | null;
};

export type CreateCustomer = {
  fullName: string;
  email?: string | null;
  phone?: string | null;
  notes?: string | null;
};

export type UpdateCustomer = CreateCustomer & {
  status: Customer["status"];
};

export type Service = {
  id: string;
  name: string;
  description: string | null;
  durationMinutes: number;
  price: number;
  currency: string;
  active: boolean;
};

export type CreateService = {
  name: string;
  description?: string | null;
  durationMinutes: number;
  price: number;
  currency: string;
};

export type UpdateService = CreateService & { active: boolean };

export type TeamMember = {
  membershipId: string;
  userId: string;
  displayName: string;
  email: string;
  role: WorkspaceMembership["role"];
  membershipStatus: "ACTIVE" | "INVITED";
  userStatus: "ACTIVE" | "INVITED";
  createdAt: string;
};

export type TeamMemberQuery = {
  q?: string;
  role?: WorkspaceMembership["role"];
  status?: TeamMember["membershipStatus"];
  limit?: number;
  offset?: number;
};

export function listTeamMembers(
  tenantSlug: string,
  options: ApiClientOptions,
  query: TeamMemberQuery = {},
): Promise<TeamMember[]> {
  const limit = query.limit ?? 100;
  const offset = query.offset ?? 0;
  if (!Number.isInteger(limit) || limit < 1 || limit > 100) {
    throw new Error("Team member limit must be an integer between 1 and 100.");
  }
  if (!Number.isInteger(offset) || offset < 0 || offset > 10_000) {
    throw new Error("Team member offset must be an integer between 0 and 10000.");
  }
  if (query.q !== undefined && query.q.length > 160) {
    throw new Error("Team member search must not exceed 160 characters.");
  }
  const params = new URLSearchParams({ limit: String(limit), offset: String(offset) });
  if (query.q?.trim()) params.set("q", query.q.trim());
  if (query.role) params.set("role", query.role);
  if (query.status) params.set("status", query.status);
  return requestJson(tenantPath(tenantSlug, "/team?" + params.toString()), options);
}

export type TeamInvitation = {
  id: string;
  email: string;
  role: "MANAGER" | "STAFF" | "VIEWER";
  status: "PENDING" | "EXPIRED";
  expiresAt: string;
  createdAt: string;
};

export type CreatedTeamInvitation = {
  id: string;
  email: string;
  role: "MANAGER" | "STAFF" | "VIEWER";
  expiresAt: string;
  invitationToken: string;
};

export function listTeamInvitations(
  tenantSlug: string,
  options: ApiClientOptions,
): Promise<TeamInvitation[]> {
  return requestJson(tenantPath(tenantSlug, "/team/invitations"), options);
}

export function createTeamInvitation(
  tenantSlug: string,
  input: { email: string; role: CreatedTeamInvitation["role"] },
  options: ApiClientOptions,
): Promise<CreatedTeamInvitation> {
  const email = input.email.trim().toLowerCase();
  if (!email || email.length > 320) throw new Error("Enter a valid email address.");
  if (!["MANAGER", "STAFF", "VIEWER"].includes(input.role)) {
    throw new Error("Only MANAGER, STAFF and VIEWER can be invited.");
  }
  return requestJson(tenantPath(tenantSlug, "/team/invitations"), {
    ...options, method: "POST", body: { email, role: input.role },
  });
}

export async function revokeTeamInvitation(
  tenantSlug: string,
  invitationId: string,
  options: ApiClientOptions,
): Promise<void> {
  await requestJson<void>(tenantPath(tenantSlug, `/team/invitations/${encodeURIComponent(invitationId)}`), {
    ...options, method: "DELETE",
  });
}

export type RedeemedTeamInvitation = {
  tenantId: string;
  membershipId: string;
  role: "MANAGER" | "STAFF" | "VIEWER";
  status: "ACTIVE";
};

export function redeemTeamInvitation(
  invitationToken: string,
  options: ApiClientOptions,
): Promise<RedeemedTeamInvitation> {
  const token = invitationToken.trim();
  if (token.length < 32 || token.length > 128) throw new Error("The invitation token is invalid.");
  return requestJson("/api/team/invitations/redeem", {
    ...options, method: "POST", body: { invitationToken: token },
  });
}

export type TenantAuditEvent = {
  id: string;
  actorMembershipId: string | null;
  action: string;
  resourceType: string;
  resourceId: string | null;
  metadata: string;
  occurredAt: string;
};

export type AuditEventQuery = {
  limit?: number;
  offset?: number;
  action?: string;
  q?: string;
  from?: string;
  to?: string;
};

export function listAuditEvents(
  tenantSlug: string,
  options: ApiClientOptions,
  limitOrQuery: number | AuditEventQuery = 50,
): Promise<TenantAuditEvent[]> {
  const query = typeof limitOrQuery === "number" ? { limit: limitOrQuery } : limitOrQuery;
  const limit = query.limit ?? 50;
  const offset = query.offset ?? 0;
  if (!Number.isInteger(limit) || limit < 1 || limit > 100) {
    throw new Error("Audit event limit must be an integer between 1 and 100.");
  }
  if (!Number.isInteger(offset) || offset < 0 || offset > 10_000) {
    throw new Error("Audit event offset must be an integer between 0 and 10000.");
  }
  if (query.action !== undefined && (!query.action.trim() || query.action.length > 100)) {
    throw new Error("Audit event action must contain between 1 and 100 characters.");
  }
  if (query.q !== undefined && query.q.length > 160) {
    throw new Error("Audit event search must not exceed 160 characters.");
  }
  const params = new URLSearchParams({ limit: String(limit), offset: String(offset) });
  if (query.action?.trim()) params.set("action", query.action.trim());
  if (query.q?.trim()) params.set("q", query.q.trim());
  if (query.from) params.set("from", query.from);
  if (query.to) params.set("to", query.to);
  return requestJson(tenantPath(tenantSlug, `/audit-events?${params.toString()}`), options);
}

export type KoviToolDefinition = {
  key: string; name: string; risk: string; effect: string; description: string; arguments: string[];
};
export type KoviToolRun = {
  id: string; toolKey: string; status: "PENDING_APPROVAL" | "SUCCEEDED" | "REJECTED" | "FAILED";
  requestedByMembershipId: string; approvedByMembershipId: string | null;
  arguments: string; result: string | null; createdAt: string; approvedAt: string | null; completedAt: string | null;
};
export type KoviCreateCustomerArguments = { fullName: string; email?: string | null; phone?: string | null; notes?: string | null };

export function listKoviTools(tenantSlug: string, options: ApiClientOptions): Promise<KoviToolDefinition[]> {
  return requestJson(tenantPath(tenantSlug, "/kovi/tools"), options);
}
export function listKoviToolRuns(tenantSlug: string, options: ApiClientOptions): Promise<KoviToolRun[]> {
  return requestJson(tenantPath(tenantSlug, "/kovi/tool-runs"), options);
}
export function requestKoviCustomerCreate(tenantSlug: string, options: ApiClientOptions,
  idempotencyKey: string, arguments_: KoviCreateCustomerArguments): Promise<KoviToolRun> {
  if (!idempotencyKey.trim() || idempotencyKey.length > 120) throw new Error("A chave de idempotência é obrigatória.");
  if (!arguments_.fullName.trim() || arguments_.fullName.length > 180) throw new Error("Informe um nome válido de até 180 caracteres.");
  return requestJson(tenantPath(tenantSlug, "/kovi/tools/customer.create/runs"), {
    ...options, method: "POST", body: { idempotencyKey, arguments: arguments_ },
  });
}
export function approveKoviToolRun(tenantSlug: string, options: ApiClientOptions, runId: string): Promise<KoviToolRun> {
  return requestJson(tenantPath(tenantSlug, `/kovi/tool-runs/${encodeURIComponent(runId)}/approve`), { ...options, method: "POST", body: {} });
}
export function rejectKoviToolRun(tenantSlug: string, options: ApiClientOptions, runId: string): Promise<KoviToolRun> {
  return requestJson(tenantPath(tenantSlug, `/kovi/tool-runs/${encodeURIComponent(runId)}/reject`), { ...options, method: "POST", body: {} });
}

export type KoviAiStatus = {
  configured: boolean;
  model: string;
  providerDescription: string;
};

export type KoviExtractedCustomerDraft = {
  fullName: string;
  email: string | null;
  phone: string | null;
  notes: string | null;
};

export type KoviExtractCustomerResponse = {
  status: "SUCCESS" | "UNCONFIGURED" | "FAILED" | "RATE_LIMITED";
  customerDraft: KoviExtractedCustomerDraft | null;
  message: string | null;
};

export function getKoviAiStatus(tenantSlug: string, options: ApiClientOptions): Promise<KoviAiStatus> {
  return requestJson(tenantPath(tenantSlug, "/kovi/assistant/status"), options);
}

export function extractKoviCustomerIntent(
  tenantSlug: string,
  options: ApiClientOptions,
  prompt: string,
): Promise<KoviExtractCustomerResponse> {
  if (!prompt.trim() || prompt.length > 2000) {
    throw new Error("O comando para o assistente deve conter entre 1 e 2000 caracteres.");
  }
  return requestJson(tenantPath(tenantSlug, "/kovi/assistant/extract-customer"), {
    ...options,
    method: "POST",
    body: { prompt },
  });
}

export type SaasPlan = { id: string; code: string; version: number; displayName: string; description: string; priceAmount: number; currency: string; billingInterval: string; entitlements: string };
export type SaasSubscription = { id: string; tenantId: string; planId: string; planCode: string; planName: string; priceAmount: number; currency: string; billingInterval: string; status: string; billingProvider: string | null; currentPeriodStart: string | null; currentPeriodEnd: string | null; cancelledAt: string | null; createdAt: string };
export function listSaasPlans(tenantSlug: string, options: ApiClientOptions): Promise<SaasPlan[]> {
  return requestJson(tenantPath(tenantSlug, "/saas-billing/plans"), options);
}
export function listSaasSubscription(tenantSlug: string, options: ApiClientOptions): Promise<SaasSubscription[]> {
  return requestJson(tenantPath(tenantSlug, "/saas-billing/subscription"), options);
}
export function startSaasSubscription(tenantSlug: string, options: ApiClientOptions, planCode: string, idempotencyKey: string): Promise<SaasSubscription> {
  return requestJson(tenantPath(tenantSlug, "/saas-billing/subscription"), { ...options, method: "POST", body: { planCode, idempotencyKey } });
}
export type SaasCheckout = { subscriptionId: string; planCode: string; checkoutUrl: string; status: string };
export function createSaasCheckout(tenantSlug: string, options: ApiClientOptions, planCode: string, idempotencyKey: string): Promise<SaasCheckout> {
  if (!/^[A-Za-z0-9_-]{1,60}$/.test(planCode)) throw new Error("Código de plano inválido.");
  if (!idempotencyKey.trim() || idempotencyKey.length > 120) throw new Error("A chave de idempotência é obrigatória.");
  return requestJson(tenantPath(tenantSlug, "/saas-billing/checkout"), { ...options, method: "POST", body: { planCode, idempotencyKey } });
}
export function cancelSaasSubscription(tenantSlug: string, options: ApiClientOptions): Promise<SaasSubscription> {
  return requestJson(tenantPath(tenantSlug, "/saas-billing/subscription"), { ...options, method: "DELETE" });
}

export type TenantBranding = {
  tenantSlug: string;
  businessName: string;
  shortName: string;
  accentColor: string;
  customized: boolean;
  logoUploaded: boolean;
};

export type UpdateTenantBranding = Pick<
  TenantBranding,
  "businessName" | "shortName" | "accentColor"
>;

export type ApiFieldError = { field: string; message: string };

export type ApiErrorPayload = {
  status?: number;
  code?: string;
  message?: string;
  requestId?: string | null;
  fieldErrors?: ApiFieldError[];
};

export class KovianApiError extends Error {
  readonly status: number;
  readonly requestId: string | null;
  readonly code: string | null;
  readonly fieldErrors: ApiFieldError[];

  constructor(
    message: string,
    status: number,
    requestId: string | null = null,
    code: string | null = null,
    fieldErrors: ApiFieldError[] = [],
  ) {
    super(message);
    this.name = "KovianApiError";
    this.status = status;
    this.requestId = requestId;
    this.code = code;
    this.fieldErrors = fieldErrors;
  }
}

function isApiErrorPayload(value: unknown): value is ApiErrorPayload {
  if (!value || typeof value !== "object") return false;
  const payload = value as Record<string, unknown>;
  return (payload.code === undefined || typeof payload.code === "string") &&
    (payload.message === undefined || typeof payload.message === "string") &&
    (payload.requestId === undefined || payload.requestId === null || typeof payload.requestId === "string") &&
    (payload.fieldErrors === undefined || (Array.isArray(payload.fieldErrors) && payload.fieldErrors.every(
      (field) => !!field && typeof field === "object" &&
        typeof (field as Record<string, unknown>).field === "string" &&
        typeof (field as Record<string, unknown>).message === "string",
    )));
}

export type ApiClientOptions = {
  baseUrl?: string;
  accessToken: string;
  signal?: AbortSignal;
  /** Request timeout in milliseconds. Defaults to 20 seconds. */
  timeoutMs?: number;
};

// In local development, use the same-origin Vite server, which proxies /api to the backend.
// Production builds must provide an explicit HTTPS API base URL.
const configuredBaseUrl = (import.meta.env.VITE_KOVIAN_API_BASE_URL ?? "").trim()
  || (import.meta.env.DEV && typeof window !== "undefined" ? window.location.origin : "");

function normalizedBaseUrl(baseUrl?: string): string {
  const value = (baseUrl ?? configuredBaseUrl).trim();
  if (!value) {
    throw new Error(
      "Kovian API is not configured. Set VITE_KOVIAN_API_BASE_URL before enabling live data.",
    );
  }

  let parsed: URL;
  try {
    parsed = new URL(value);
  } catch {
    throw new Error("VITE_KOVIAN_API_BASE_URL must be an absolute HTTP(S) URL.");
  }
  if (
    (parsed.protocol !== "http:" && parsed.protocol !== "https:") ||
    parsed.username ||
    parsed.password ||
    parsed.search ||
    parsed.hash
  ) {
    throw new Error(
      "Kovian API URL must use HTTP(S) and cannot contain credentials, query parameters or a fragment.",
    );
  }
  if (!import.meta.env.DEV && parsed.protocol !== "https:") {
    throw new Error("Production Kovian builds require an HTTPS API endpoint.");
  }
  if (
    typeof window !== "undefined" &&
    window.location.protocol === "https:" &&
    parsed.protocol !== "https:"
  ) {
    throw new Error("An HTTPS Kovian workspace cannot call an HTTP API endpoint.");
  }
  return parsed.toString().replace(/\/+$/, "");
}

function authorizationHeaders(accessToken: string, hasBody: boolean): Headers {
  if (!accessToken.trim()) {
    throw new Error("A valid OIDC access token must be provided by the authentication layer.");
  }
  const headers = new Headers({ Accept: "application/json" });
  headers.set("Authorization", `Bearer ${accessToken}`);
  if (hasBody) headers.set("Content-Type", "application/json");
  return headers;
}

async function requestJson<T>(
  path: string,
  options: ApiClientOptions & { method?: "GET" | "POST" | "PATCH" | "PUT" | "DELETE"; body?: unknown },
): Promise<T> {
  const baseUrl = normalizedBaseUrl(options.baseUrl);
  const hasBody = options.body !== undefined;
  // Validate configuration and credentials before the network error boundary so
  // programmer/configuration errors are not mislabeled as connectivity failures.
  const headers = authorizationHeaders(options.accessToken, hasBody);
  let response: Response;
  const timeoutMs = options.timeoutMs ?? 20_000;
  if (!Number.isFinite(timeoutMs) || timeoutMs < 1 || timeoutMs > 120_000) {
    throw new Error("Kovian API timeout must be between 1 and 120000 milliseconds.");
  }
  const timeoutSignal = AbortSignal.timeout(timeoutMs);
  const signal = options.signal ? AbortSignal.any([options.signal, timeoutSignal]) : timeoutSignal;
  try {
    response = await fetch(`${baseUrl}${path}`, {
      method: options.method ?? "GET",
      headers,
      body: hasBody ? JSON.stringify(options.body) : undefined,
      signal,
      credentials: "omit",
      redirect: "error",
    });
  } catch (error) {
    if (error instanceof DOMException && error.name === "AbortError" && options.signal?.aborted) throw error;
    if (error instanceof DOMException && error.name === "TimeoutError") {
      throw new KovianApiError("The Kovian API request timed out. Please retry.", 0);
    }
    throw new KovianApiError(
      "Unable to reach the Kovian API. No demo-data fallback was used.",
      0,
    );
  }

  if (!response.ok) {
    const contentType = response.headers.get("content-type")?.toLowerCase() ?? "";
    let payload: ApiErrorPayload | null = null;
    if (contentType.includes("application/json") || contentType.includes("+json")) {
      try {
        const candidate: unknown = await response.json();
        if (isApiErrorPayload(candidate)) payload = candidate;
      } catch {
        // Preserve the status-based fallback for non-JSON or malformed error bodies.
      }
    }
    const requestId = response.headers.get("x-request-id") ?? payload?.requestId ?? null;
    const message = response.status === 401
      ? "Authentication is missing or expired. Sign in again."
      : response.status === 403
        ? "You do not have permission to access this workspace or perform this action."
        : response.status === 404
          ? "The requested resource was not found in this workspace."
          : response.status === 409
            ? (payload?.message ?? "The requested change conflicts with the current state.")
            : response.status >= 500
              ? "The Kovian service is temporarily unavailable."
              : (payload?.message ?? `Kovian API request failed (HTTP ${response.status}).`);
    throw new KovianApiError(message, response.status, requestId, payload?.code ?? null, payload?.fieldErrors ?? []);
  }

  if (response.status === 204) return undefined as T;

  const contentType = response.headers.get("content-type")?.toLowerCase() ?? "";
  if (!contentType.includes("application/json") && !contentType.includes("+json")) {
    throw new KovianApiError(
      "The Kovian API returned an unexpected response format.",
      response.status,
      response.headers.get("x-request-id"),
    );
  }
  try {
    return (await response.json()) as T;
  } catch {
    throw new KovianApiError(
      "The Kovian API returned an invalid JSON response.",
      response.status,
      response.headers.get("x-request-id"),
    );
  }
}

function tenantPath(tenantSlug: string, suffix: string): string {
  const slug = tenantSlug.trim();
  if (!slug) throw new Error("A selected tenant slug is required.");
  return `/api/tenants/${encodeURIComponent(slug)}${suffix}`;
}

export function listWorkspaces(options: ApiClientOptions): Promise<WorkspaceMembership[]> {
  return requestJson("/api/me/workspaces", options);
}

export type CustomerListFilters = { q?: string; status?: Customer["status"]; limit?: number; offset?: number };
export type ServiceListFilters = { q?: string; limit?: number; offset?: number };
export type BookingListFilters = {
  q?: string; status?: Booking["status"]; from?: string; to?: string; limit?: number; offset?: number;
};

function withQuery(path: string, filters: Record<string, string | number | undefined>): string {
  const query = new URLSearchParams();
  for (const [key, value] of Object.entries(filters)) {
    if (value !== undefined && String(value).trim() !== "") query.set(key, String(value));
  }
  const suffix = query.toString();
  return suffix ? `${path}?${suffix}` : path;
}

export function listCustomers(
  tenantSlug: string,
  options: ApiClientOptions,
  filters: CustomerListFilters = {},
): Promise<Customer[]> {
  return requestJson(withQuery(tenantPath(tenantSlug, "/customers"), filters), options);
}

export function createCustomer(
  tenantSlug: string,
  input: CreateCustomer,
  options: ApiClientOptions,
): Promise<Customer> {
  return requestJson(tenantPath(tenantSlug, "/customers"), {
    ...options,
    method: "POST",
    body: input,
  });
}

export type CustomerImportItem = {
  fullName: string;
  email?: string | null;
  phone?: string | null;
  status?: string | null;
  notes?: string | null;
};

export type CustomerBatchImportResult = {
  importedCount: number;
  duplicateCount: number;
  rejectedCount: number;
  importedCustomers: Customer[];
  errors: Array<{ lineNumber: number; reason: string }>;
};

export function importCustomersFromCsv(
  tenantSlug: string,
  items: CustomerImportItem[],
  ignoreDuplicates: boolean,
  options: ApiClientOptions,
): Promise<CustomerBatchImportResult> {
  return requestJson(tenantPath(tenantSlug, "/customers/import-csv"), {
    ...options,
    method: "POST",
    body: { items, ignoreDuplicates },
  });
}

export function updateCustomer(
  tenantSlug: string,
  customerId: string,
  input: UpdateCustomer,
  options: ApiClientOptions,
): Promise<Customer> {
  return requestJson(
    tenantPath(tenantSlug, `/customers/${encodeURIComponent(customerId)}`),
    { ...options, method: "PATCH", body: input },
  );
}

export function listServices(
  tenantSlug: string,
  options: ApiClientOptions,
  filters: ServiceListFilters = {},
): Promise<Service[]> {
  return requestJson(withQuery(tenantPath(tenantSlug, "/services"), filters), options);
}

export function createService(
  tenantSlug: string,
  input: CreateService,
  options: ApiClientOptions,
): Promise<Service> {
  return requestJson(tenantPath(tenantSlug, "/services"), {
    ...options,
    method: "POST",
    body: input,
  });
}

export function updateService(
  tenantSlug: string,
  serviceId: string,
  input: UpdateService,
  options: ApiClientOptions,
): Promise<Service> {
  return requestJson(
    tenantPath(tenantSlug, `/services/${encodeURIComponent(serviceId)}`),
    { ...options, method: "PATCH", body: input },
  );
}

export function getTenantBranding(
  tenantSlug: string,
  options: ApiClientOptions,
): Promise<TenantBranding> {
  return requestJson(tenantPath(tenantSlug, "/branding"), options);
}

export function updateTenantBranding(
  tenantSlug: string,
  input: UpdateTenantBranding,
  options: ApiClientOptions,
): Promise<TenantBranding> {
  return requestJson(tenantPath(tenantSlug, "/branding"), {
    ...options,
    method: "PUT",
    body: input,
  });
}

export type Booking = {
  id: string;
  customerId: string;
  customerName: string;
  serviceId: string;
  serviceName: string;
  startsAt: string;
  endsAt: string;
  status: "PENDING" | "CONFIRMED" | "COMPLETED" | "CANCELLED" | "NO_SHOW";
  notes: string | null;
  idempotencyKey: string | null;
  createdAt: string;
};

export type UpdateBookingStatus = {

  status: Booking["status"];

};

export type CreateBooking = {
  customerId: string;
  serviceId: string;
  startsAt: string;
  notes?: string | null;
  idempotencyKey: string;
  resourceIds?: string[] | null;
};

export type MonthlyBookingSummary = {
  customerId: string;
  customerName: string;
  scheduledCount: number;
  completedCount: number;
  absentCount: number;
  cancelledCount: number;
  upcomingCount: number;
};

export function getMonthlyBookingSummary(
  tenantSlug: string,
  options: ApiClientOptions,
  from: string,
  to: string,
): Promise<MonthlyBookingSummary[]> {
  if (!from.trim() || !to.trim() || !Number.isFinite(Date.parse(from)) ||
      !Number.isFinite(Date.parse(to)) || Date.parse(to) <= Date.parse(from)) {
    throw new Error("A valid, increasing monthly summary date range is required.");
  }
  return requestJson(withQuery(tenantPath(tenantSlug, "/bookings/monthly-summary"), { from, to }), options);
}

export function listBookings(
  tenantSlug: string,
  options: ApiClientOptions,
  filters: BookingListFilters = {},
): Promise<Booking[]> {
  return requestJson(withQuery(tenantPath(tenantSlug, "/bookings"), filters), options);
}

export function createBooking(
  tenantSlug: string,
  input: CreateBooking,
  options: ApiClientOptions,
): Promise<Booking> {
  const resourceIds = input.resourceIds
    ? [...new Set(input.resourceIds.map(id => id.trim()).filter(Boolean))]
    : [];
  if (resourceIds.length > 20) {
    throw new Error("A booking cannot reserve more than 20 resources.");
  }
  const request = {
    customerId: input.customerId,
    serviceId: input.serviceId,
    startsAt: input.startsAt,
    notes: input.notes,
    idempotencyKey: input.idempotencyKey,
    resourceIds,
  };
  return requestJson(tenantPath(tenantSlug, "/bookings"), {
    ...options,
    method: "POST",
    body: request,
  });
}

export function updateBookingStatus(

  tenantSlug: string,

  bookingId: string,

  input: UpdateBookingStatus,

  options: ApiClientOptions,

): Promise<Booking> {

  if (!["PENDING", "CONFIRMED", "COMPLETED", "CANCELLED", "NO_SHOW"].includes(input.status)) {

    throw new Error("Invalid booking status.");

  }

  return requestJson(

    tenantPath(tenantSlug, `/bookings/${encodeURIComponent(bookingId)}/status`),

    { ...options, method: "PATCH", body: input },

  );

}

export function cancelBooking(
  tenantSlug: string,
  bookingId: string,
  options: ApiClientOptions,
): Promise<Booking> {
  return requestJson(
    tenantPath(tenantSlug, `/bookings/${encodeURIComponent(bookingId)}/cancel`),
    { ...options, method: "POST" },
  );
}

export type ScheduledSession = {
  id: string;
  serviceId: string;
  title: string;
  startsAt: string;
  endsAt: string;
  capacity: number;
  status: "SCHEDULED" | "CANCELLED" | "COMPLETED";
  enrolledCount: number;
  waitlistCount: number;
};

export type CreateScheduledSession = {
  serviceId: string;
  staffMembershipId?: string | null;
  title: string;
  startsAt: string;
  endsAt: string;
  capacity: number;
};

export type SessionEnrollment = {
  id: string;
  sessionId: string;
  customerId: string;
  status: "BOOKED" | "WAITLISTED" | "CANCELLED" | "ATTENDED" | "NO_SHOW";
  checkedInAt: string | null;
};

export type EnrollmentRosterEntry = SessionEnrollment & {
  customerName: string;
  createdAt: string;
};

export function listEnrollments(
  tenantSlug: string,
  sessionId: string,
  options: ApiClientOptions,
): Promise<EnrollmentRosterEntry[]> {
  return requestJson(
    tenantPath(tenantSlug, `/sessions/${encodeURIComponent(sessionId)}/enrollments`),
    options,
  );
}

export type SessionListFilters = {
  q?: string;
  status?: ScheduledSession["status"];
  from?: string;
  to?: string;
  limit?: number;
  offset?: number;
};

export function listSessions(
  tenantSlug: string,
  options: ApiClientOptions,
  filters: SessionListFilters = {},
): Promise<ScheduledSession[]> {
  return requestJson(withQuery(tenantPath(tenantSlug, "/sessions"), filters), options);
}

export function createSession(
  tenantSlug: string,
  input: CreateScheduledSession,
  options: ApiClientOptions,
): Promise<ScheduledSession> {
  return requestJson(tenantPath(tenantSlug, "/sessions"), {
    ...options,
    method: "POST",
    body: input,
  });
}

export function enrollCustomer(
  tenantSlug: string,
  sessionId: string,
  customerId: string,
  options: ApiClientOptions,
): Promise<SessionEnrollment> {
  return requestJson(
    tenantPath(tenantSlug, `/sessions/${encodeURIComponent(sessionId)}/enrollments`),
    { ...options, method: "POST", body: { customerId } },
  );
}

export function cancelEnrollment(
  tenantSlug: string,
  sessionId: string,
  enrollmentId: string,
  options: ApiClientOptions,
): Promise<void> {
  return requestJson(
    tenantPath(
      tenantSlug,
      `/sessions/${encodeURIComponent(sessionId)}/enrollments/${encodeURIComponent(enrollmentId)}`,
    ),
    { ...options, method: "DELETE" },
  );
}

export function checkInEnrollment(
  tenantSlug: string,
  sessionId: string,
  enrollmentId: string,
  options: ApiClientOptions,
): Promise<SessionEnrollment> {
  return requestJson(
    tenantPath(
      tenantSlug,
      `/sessions/${encodeURIComponent(sessionId)}/enrollments/${encodeURIComponent(enrollmentId)}/check-in`,
    ),
    { ...options, method: "POST" },
  );
}

export type MembershipContractStatus = "ACTIVE" | "FROZEN" | "CANCELLED" | "EXPIRED";
export type MembershipBillingInterval = "ONE_TIME" | "WEEKLY" | "MONTHLY" | "QUARTERLY" | "YEARLY";

export type MembershipContract = {
  id: string;
  customerId: string;
  customerName: string;
  planName: string;
  status: MembershipContractStatus;
  billingInterval: MembershipBillingInterval;
  agreedPrice: number;
  currency: string;
  startsOn: string;
  endsOn: string | null;
};

export type CreateMembershipContract = {
  customerId: string;
  planName: string;
  billingInterval: MembershipBillingInterval;
  agreedPrice: number;
  currency: string;
  startsOn: string;
  endsOn?: string | null;
};

export type UpdateMembershipContractStatus = {
  // CANCELLED and EXPIRED are terminal server-side; they cannot be reactivated.
  status: "ACTIVE" | "FROZEN" | "CANCELLED";
};

export function listMembershipContracts(
  tenantSlug: string,
  options: ApiClientOptions,
): Promise<MembershipContract[]> {
  return requestJson(tenantPath(tenantSlug, "/memberships"), options);
}

function isIsoCalendarDate(value: string): boolean {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) return false;
  const parsed = new Date(`${value}T00:00:00.000Z`);
  return Number.isFinite(parsed.getTime()) && parsed.toISOString().slice(0, 10) === value;
}

export function createMembershipContract(
  tenantSlug: string,
  input: CreateMembershipContract,
  options: ApiClientOptions,
): Promise<MembershipContract> {
  if (!input.customerId.trim()) {
    throw new Error("A customer is required to create a contract.");
  }
  if (!input.planName.trim()) {
    throw new Error("A plan name is required to create a contract.");
  }
  if (input.agreedPrice < 0 || !Number.isFinite(input.agreedPrice)) {
    throw new Error("Contract price must be a finite, non-negative amount.");
  }
  if (!/^[A-Za-z]{3}$/.test(input.currency)) {
    throw new Error("Contract currency must be a three-letter currency code.");
  }
  if (!isIsoCalendarDate(input.startsOn)) {
    throw new Error("Contract start date must be a valid YYYY-MM-DD date.");
  }
  if (input.endsOn && !isIsoCalendarDate(input.endsOn)) {
    throw new Error("Contract end date must be a valid YYYY-MM-DD date.");
  }
  if (input.endsOn && input.endsOn < input.startsOn) {
    throw new Error("Contract end date cannot be before its start date.");
  }
  return requestJson(tenantPath(tenantSlug, "/memberships"), {
    ...options,
    method: "POST",
    body: { ...input, planName: input.planName.trim(), currency: input.currency.toUpperCase() },
  });
}

export function updateMembershipContractStatus(
  tenantSlug: string,
  membershipId: string,
  input: UpdateMembershipContractStatus,
  options: ApiClientOptions,
): Promise<MembershipContract> {
  return requestJson(
    tenantPath(
      tenantSlug,
      `/memberships/${encodeURIComponent(membershipId)}/status`,
    ),
    { ...options, method: "PATCH", body: input },
  );
}

export type SchedulableResourceType = "PROFESSIONAL" | "ROOM" | "CHAIR" | "EQUIPMENT" | "VEHICLE" | "COURT" | "CUSTOM";
export type SchedulableResource = {
  id: string; name: string; type: SchedulableResourceType; unitName: string | null;
  active: boolean; createdAt: string; updatedAt: string;
};
export type CreateSchedulableResource = { name: string; type: SchedulableResourceType; unitName?: string | null };
export type RetentionCandidate = {
  customerId: string; customerName: string; lastCompletedAt: string | null; nextBookingAt: string | null; completedVisits: number;
  noShowsInLookback: number; signal: "NO_COMPLETED_VISIT_RECORDED" | "NO_RECENT_COMPLETED_VISIT";
  inactiveDays: number; lookbackDays: number;
};
export type RetentionOverview = {
  activeCustomers: number; recentlyReturned: number; atRisk: number; neverCompleted: number;
  noShowsInLookback: number; inactiveDays: number; lookbackDays: number; methodology: string;
  candidates: RetentionCandidate[];
};

export function listSchedulableResources(
  tenantSlug: string, options: ApiClientOptions,
): Promise<SchedulableResource[]> {
  return requestJson(tenantPath(tenantSlug, "/resources"), options);
}

export function createSchedulableResource(
  tenantSlug: string, input: CreateSchedulableResource, options: ApiClientOptions,
): Promise<SchedulableResource> {
  const name = input.name.trim();
  if (!name || name.length > 160) throw new Error("Resource name is required and must be at most 160 characters.");
  if (!["PROFESSIONAL", "ROOM", "CHAIR", "EQUIPMENT", "VEHICLE", "COURT", "CUSTOM"].includes(input.type)) {
    throw new Error("Choose a supported resource type.");
  }
  const unitName = input.unitName?.trim() || null;
  if (unitName && unitName.length > 120) throw new Error("Unit name must be at most 120 characters.");
  return requestJson(tenantPath(tenantSlug, "/resources"), {
    ...options, method: "POST", body: { name, type: input.type, unitName },
  });
}

export function getRetentionInsights(
  tenantSlug: string, options: ApiClientOptions,
  filters: { inactiveDays?: number; lookbackDays?: number; limit?: number } = {},
): Promise<RetentionOverview> {
  const inactiveDays = filters.inactiveDays ?? 60;
  const lookbackDays = filters.lookbackDays ?? 90;
  const limit = filters.limit ?? 20;
  if (!Number.isInteger(inactiveDays) || inactiveDays < 14 || inactiveDays > 365
      || !Number.isInteger(lookbackDays) || lookbackDays < 30 || lookbackDays > 730
      || !Number.isInteger(limit) || limit < 1 || limit > 100) {
    throw new Error("Retention filters are outside supported limits.");
  }
  return requestJson(withQuery(tenantPath(tenantSlug, "/crm/retention"), { inactiveDays, lookbackDays, limit }), options);
}
export function assignSchedulableResourcesToBooking(
  tenantSlug: string, bookingId: string, resourceIds: string[], options: ApiClientOptions,
): Promise<SchedulableResource[]> {
  if (!bookingId.trim()) throw new Error("A booking is required to assign resources.");
  if (resourceIds.length < 1 || resourceIds.length > 20 || new Set(resourceIds).size !== resourceIds.length
      || resourceIds.some(id => !id.trim())) {
    throw new Error("Choose between 1 and 20 unique resources.");
  }
  return requestJson(tenantPath(tenantSlug, `/resources/bookings/${encodeURIComponent(bookingId)}/assignments`), {
    ...options, method: "POST", body: { resourceIds },
  });
}

export function listBookingResourceAssignments(
  tenantSlug: string, bookingId: string, options: ApiClientOptions,
): Promise<SchedulableResource[]> {
  if (!bookingId.trim()) throw new Error("A booking is required to list resource assignments.");
  return requestJson(tenantPath(tenantSlug, `/resources/bookings/${encodeURIComponent(bookingId)}/assignments`), options);
}

export function clearBookingResourceAssignments(
  tenantSlug: string, bookingId: string, options: ApiClientOptions,
): Promise<void> {
  if (!bookingId.trim()) throw new Error("A booking is required to clear resource assignments.");
  return requestJson(tenantPath(tenantSlug, "/resources/bookings/" + encodeURIComponent(bookingId) + "/assignments"), {
    ...options, method: "DELETE",
  });
}

export type TenantTimezone = { timezoneId: string };

export function getTenantTimezone(tenantSlug: string, options: ApiClientOptions): Promise<TenantTimezone> {
  return requestJson(tenantPath(tenantSlug, "/availability/timezone"), options);
}

export function setTenantTimezone(
  tenantSlug: string, timezoneId: string, options: ApiClientOptions,
): Promise<TenantTimezone> {
  const valid = timezoneId.trim();
  if (!valid || valid.length > 80) throw new Error("Informe um fuso horário IANA válido.");
  return requestJson(tenantPath(tenantSlug, "/availability/timezone"), {
    ...options, method: "PUT", body: { timezoneId: valid },
  });
}

export type BusinessHours = {
  weekday: number; isOpen: boolean; opensAt: string | null; closesAt: string | null;
  slotIntervalMinutes: number; bufferMinutes: number;
};
export type BusinessHoursInput = Omit<BusinessHours, "opensAt" | "closesAt"> & {
  opensAt?: string | null; closesAt?: string | null;
};
export type CalendarException = {
  id: string; date: string; isClosed: boolean; opensAt: string | null;
  closesAt: string | null; reason: string | null;
};
export type CalendarExceptionInput = {
  date: string; isClosed: boolean; opensAt?: string | null; closesAt?: string | null; reason?: string | null;
};

export type PublicBookingSettings = { enabled: boolean; maxDaysAhead: number; minimumNoticeMinutes: number; holdMinutes: number };

export function getPublicBookingSettings(tenantSlug: string, options: ApiClientOptions): Promise<PublicBookingSettings> {
  return requestJson(tenantPath(tenantSlug, "/public-booking/settings"), options);
}

export function updatePublicBookingSettings(
  tenantSlug: string, input: PublicBookingSettings, options: ApiClientOptions,
): Promise<PublicBookingSettings> {
  if (input.enabled) {
    throw new Error("O agendamento público anônimo foi descontinuado e não pode ser reativado. Utilize o portal do cliente.");
  }
  if (!Number.isInteger(input.maxDaysAhead) || input.maxDaysAhead < 1 || input.maxDaysAhead > 366
      || !Number.isInteger(input.minimumNoticeMinutes) || input.minimumNoticeMinutes < 0 || input.minimumNoticeMinutes > 10080
      || !Number.isInteger(input.holdMinutes) || input.holdMinutes < 2 || input.holdMinutes > 15) {
    throw new Error("Confira janela de dias, antecedência e duração da reserva temporária.");
  }
  return requestJson(tenantPath(tenantSlug, "/public-booking/settings"), { ...options, method: "PUT", body: { ...input, enabled: false } });
}
export type AvailableSlot = { startsAt: string; endsAt: string; resourceId: string | null };

function isValidCalendarDate(value: string): boolean {
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(value);
  if (!match) return false;
  const year = Number(match[1]);
  const month = Number(match[2]);
  const day = Number(match[3]);
  const date = new Date(0);
  date.setUTCHours(0, 0, 0, 0);
  date.setUTCFullYear(year, month - 1, day);
  return date.getUTCFullYear() === year
    && date.getUTCMonth() === month - 1
    && date.getUTCDate() === day;
}

export function getAvailableSlots(
  tenantSlug: string,
  date: string,
  serviceId: string,
  options: ApiClientOptions,
  resourceId?: string,
): Promise<AvailableSlot[]> {
  if (!isValidCalendarDate(date)) {
    throw new Error("Availability date must be a real calendar date in YYYY-MM-DD format.");
  }
  if (!serviceId.trim() || serviceId.length > 200) {
    throw new Error("A valid service ID is required to check availability.");
  }
  if (resourceId !== undefined && (!resourceId.trim() || resourceId.length > 200)) {
    throw new Error("A valid resource ID is required when filtering availability.");
  }
  const query = new URLSearchParams({ date, serviceId: serviceId.trim() });
  if (resourceId) query.set("resourceId", resourceId.trim());
  return requestJson(tenantPath(tenantSlug, "/availability/slots?" + query.toString()), {
    ...options, method: "GET",
  });
}

export function listBusinessHours(tenantSlug: string, options: ApiClientOptions): Promise<BusinessHours[]> {
  return requestJson(tenantPath(tenantSlug, "/availability/hours"), options);
}

export function replaceBusinessHours(
  tenantSlug: string, hours: BusinessHoursInput[], options: ApiClientOptions,
): Promise<BusinessHours[]> {
  if (hours.length < 1 || hours.length > 7
      || new Set(hours.map(h => h.weekday)).size !== hours.length
      || hours.some(h => !Number.isInteger(h.weekday) || h.weekday < 1 || h.weekday > 7
        || !Number.isInteger(h.slotIntervalMinutes) || h.slotIntervalMinutes < 5 || h.slotIntervalMinutes > 480
        || !Number.isInteger(h.bufferMinutes) || h.bufferMinutes < 0 || h.bufferMinutes > 240
        || (h.isOpen && (!h.opensAt || !h.closesAt || h.closesAt <= h.opensAt))
        || (!h.isOpen && (h.opensAt || h.closesAt)))) {
    throw new Error("Business hours contain duplicate weekdays or invalid time/slot/buffer values.");
  }
  return requestJson(tenantPath(tenantSlug, "/availability/hours"), {
    ...options, method: "PUT", body: { hours },
  });
}

export function listCalendarExceptions(
  tenantSlug: string, options: ApiClientOptions,
): Promise<CalendarException[]> {
  return requestJson(tenantPath(tenantSlug, "/availability/exceptions"), options);
}

export function upsertCalendarException(
  tenantSlug: string, input: CalendarExceptionInput, options: ApiClientOptions,
): Promise<CalendarException> {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(input.date)
      || (input.isClosed && (input.opensAt || input.closesAt))
      || (!input.isClosed && (!input.opensAt || !input.closesAt || input.closesAt <= input.opensAt))
      || (input.reason?.length ?? 0) > 240) {
    throw new Error("Calendar exception has an invalid date, interval, or reason.");
  }
  return requestJson(tenantPath(tenantSlug, "/availability/exceptions"), {
    ...options, method: "PUT", body: input,
  });
}

export type FinanceAccountType = "ASSET" | "LIABILITY" | "EQUITY" | "REVENUE" | "EXPENSE";
export type FinanceAccount = {
  id: string; code: string; name: string; accountType: FinanceAccountType;
  currency: string; active: boolean; createdAt: string;
};
export type CreateFinanceAccount = {
  code: string; name: string; accountType: FinanceAccountType; currency: string;
};
export type FinanceJournalLine = { accountId: string; direction: "DEBIT" | "CREDIT"; amount: string; memo?: string | null };
export type FinanceJournal = {
  id: string; idempotencyKey: string; description: string; currency: string;
  occurredAt: string; status: "POSTED" | "REVERSED"; createdAt: string;
};
export type FinanceJournalLineDetail = {
  accountId: string; accountCode: string; accountName: string;
  direction: "DEBIT" | "CREDIT"; amount: string; memo?: string | null;
};
export type FinanceJournalDetail = {
  journal: FinanceJournal; lines: FinanceJournalLineDetail[];
  reversesJournalId?: string | null; reversedByJournalId?: string | null;
};
export type PostFinanceJournal = {
  idempotencyKey: string; description: string; currency: string; occurredAt: string; lines: FinanceJournalLine[];
};
export type FinanceAccountBalance = {
  accountId: string; code: string; name: string; currency: string; netDebit: string;
};
export type FinanceTrialBalanceLine = {
  accountId: string; code: string; name: string; accountType: FinanceAccountType;
  currency: string; totalDebits: string; totalCredits: string; netDebit: string;
};
export type FinanceCurrencyTrialBalance = {
  currency: string; totalDebits: string; totalCredits: string; difference: string;
};
export type FinanceTrialBalanceReport = {
  generatedAt: string; accounts: FinanceTrialBalanceLine[]; currencyTotals: FinanceCurrencyTrialBalance[];
};

export function getFinanceTrialBalance(
  tenantSlug: string, options: ApiClientOptions,
): Promise<FinanceTrialBalanceReport> {
  return requestJson(tenantPath(tenantSlug, "/finance/reports/trial-balance"), options);
}

export type FinanceDocumentKind = "RECEIVABLE" | "PAYABLE";
export type FinanceDocumentStatus = "OPEN" | "PARTIALLY_SETTLED" | "SETTLED" | "VOID";
export type FinanceDocument = {
  id: string; kind: FinanceDocumentKind; idempotencyKey: string; reference: string | null;
  counterpartyName: string; customerId: string | null; description: string; currency: string;
  totalAmount: string; dueDate: string; status: FinanceDocumentStatus; controlAccountId: string;
  offsetAccountId: string; accrualJournalId: string | null; occurredAt: string;
  settledAmount: string; outstandingAmount: string; createdAt: string;
};
export type CreateFinanceDocument = {
  kind: FinanceDocumentKind; idempotencyKey: string; reference?: string | null;
  counterpartyName: string; customerId?: string | null; description: string; currency: string;
  amount: string; dueDate: string; occurredAt: string; controlAccountId: string; offsetAccountId: string;
};
export type FinanceDocumentSettlement = {
  id: string; documentId: string; idempotencyKey: string; amount: string; occurredAt: string;
  cashAccountId: string; journalId: string | null; createdAt: string;
};
export type SettleFinanceDocument = {
  idempotencyKey: string; amount: string; occurredAt: string; cashAccountId: string;
};

export function listFinanceDocuments(
  tenantSlug: string, options: ApiClientOptions, limit = 100, status?: FinanceDocumentStatus,
): Promise<FinanceDocument[]> {
  if (!Number.isInteger(limit) || limit < 1 || limit > 200) throw new Error("Finance document limit must be 1..200.");
  return requestJson(withQuery(tenantPath(tenantSlug, "/finance/documents"), { limit, status }), options);
}

export function createFinanceDocument(
  tenantSlug: string, input: CreateFinanceDocument, options: ApiClientOptions,
): Promise<FinanceDocument> {
  const amount = input.amount.trim().replace(",", ".");
  if (!input.idempotencyKey.trim() || input.idempotencyKey.length > 120
      || !input.counterpartyName.trim() || input.counterpartyName.length > 160
      || !input.description.trim() || input.description.length > 500
      || !/^[A-Z]{3}$/.test(input.currency.trim().toUpperCase())
      || !/^(?:0|[1-9]\d{0,14})(?:\.\d{1,4})?$/.test(amount) || Number(amount) <= 0
      || !/^\d{4}-\d{2}-\d{2}$/.test(input.dueDate)
      || !Number.isFinite(Date.parse(input.occurredAt))
      || !input.controlAccountId || !input.offsetAccountId || input.controlAccountId === input.offsetAccountId) {
    throw new Error("Confira os dados, o valor positivo, a data e as contas contábeis do documento.");
  }
  return requestJson(tenantPath(tenantSlug, "/finance/documents"), {
    ...options, method: "POST", body: { ...input, idempotencyKey: input.idempotencyKey.trim(),
      reference: input.reference?.trim() || null, counterpartyName: input.counterpartyName.trim(),
      description: input.description.trim(), currency: input.currency.trim().toUpperCase(), amount },
  });
}

export function voidFinanceDocument(
  tenantSlug: string, documentId: string, input: { occurredAt: string; reason?: string | null }, options: ApiClientOptions,
): Promise<FinanceDocument> {
  if (!documentId.trim() || !Number.isFinite(Date.parse(input.occurredAt)) || (input.reason?.length ?? 0) > 500) {
    throw new Error("Informe um documento e uma data válidos para estornar a competência.");
  }
  return requestJson(tenantPath(tenantSlug, "/finance/documents/" + encodeURIComponent(documentId) + "/void"), {
    ...options, method: "POST", body: input,
  });
}

export function settleFinanceDocument(
  tenantSlug: string, documentId: string, input: SettleFinanceDocument, options: ApiClientOptions,
): Promise<FinanceDocumentSettlement> {
  const amount = input.amount.trim().replace(",", ".");
  if (!input.idempotencyKey.trim() || input.idempotencyKey.length > 120
      || !/^(?:0|[1-9]\d{0,14})(?:\.\d{1,4})?$/.test(amount) || Number(amount) <= 0
      || !Number.isFinite(Date.parse(input.occurredAt)) || !input.cashAccountId) {
    throw new Error("Informe valor positivo, data, conta de caixa e chave de idempotência válidos.");
  }
  return requestJson(tenantPath(tenantSlug, "/finance/documents/" + encodeURIComponent(documentId) + "/settlements"), {
    ...options, method: "POST", body: { ...input, idempotencyKey: input.idempotencyKey.trim(), amount },
  });
}

export function listFinanceAccounts(
  tenantSlug: string, options: ApiClientOptions, includeInactive = false,
): Promise<FinanceAccount[]> {
  return requestJson(withQuery(tenantPath(tenantSlug, "/finance/accounts"), { includeInactive: includeInactive ? "true" : undefined }), options);
}

export function createFinanceAccount(
  tenantSlug: string, input: CreateFinanceAccount, options: ApiClientOptions,
): Promise<FinanceAccount> {
  const code = input.code.trim();
  const name = input.name.trim();
  const currency = input.currency.trim().toUpperCase();
  if (!/^[A-Za-z0-9._-]{1,40}$/.test(code) || !name || name.length > 160 || !/^[A-Z]{3}$/.test(currency)) {
    throw new Error("Finance account code, name, or currency is invalid.");
  }
  return requestJson(tenantPath(tenantSlug, "/finance/accounts"), {
    ...options, method: "POST", body: { ...input, code, name, currency },
  });
}

export function listFinanceJournals(
  tenantSlug: string, options: ApiClientOptions, limit = 100,
): Promise<FinanceJournal[]> {
  if (!Number.isInteger(limit) || limit < 1 || limit > 200) throw new Error("Finance journal limit must be 1..200.");
  return requestJson(withQuery(tenantPath(tenantSlug, "/finance/journals"), { limit }), options);
}

export function getFinanceJournalDetails(
  tenantSlug: string, journalId: string, options: ApiClientOptions,
): Promise<FinanceJournalDetail> {
  if (!journalId.trim()) throw new Error("A finance journal is required.");
  return requestJson(tenantPath(tenantSlug, "/finance/journals/" + encodeURIComponent(journalId)), options);
}

export type ReverseFinanceJournal = { idempotencyKey: string; occurredAt: string; reason?: string | null };

export function reverseFinanceJournal(
  tenantSlug: string, journalId: string, input: ReverseFinanceJournal, options: ApiClientOptions,
): Promise<FinanceJournal> {
  if (!input.idempotencyKey.trim() || !input.occurredAt || (input.reason?.length ?? 0) > 500) {
    throw new Error("Informe uma chave de idempotência, data e motivo válido para a correção.");
  }
  return requestJson(tenantPath(tenantSlug, "/finance/journals/" + encodeURIComponent(journalId) + "/reverse"), {
    ...options, method: "POST", body: input,
  });
}

export function postFinanceJournal(
  tenantSlug: string, input: PostFinanceJournal, options: ApiClientOptions,
): Promise<FinanceJournal> {
  const currency = input.currency.trim().toUpperCase();
  if (!input.idempotencyKey.trim() || input.idempotencyKey.length > 160
      || !input.description.trim() || input.description.length > 500
      || !/^[A-Z]{3}$/.test(currency) || !Number.isFinite(Date.parse(input.occurredAt))
      || input.lines.length < 2 || input.lines.length > 100) {
    throw new Error("Finance journal header or line count is invalid.");
  }
  const accounts = new Set<string>();
  let debit = 0n;
  let credit = 0n;
  const toMinorUnits = (value: string): bigint => {
    const [whole, fraction = ""] = value.split(".");
    return BigInt(whole) * 10000n + BigInt((fraction + "0000").slice(0, 4));
  };
  for (const line of input.lines) {
    if (!line.accountId.trim() || accounts.has(line.accountId) || !/^(DEBIT|CREDIT)$/.test(line.direction)
        || !/^(?:0|[1-9]\d*)(?:\.\d{1,4})?$/.test(line.amount) || /^0(?:\.0{1,4})?$/.test(line.amount)
        || (line.memo?.length ?? 0) > 240) throw new Error("Finance journal contains an invalid or repeated line.");
    accounts.add(line.accountId);
    if (line.direction === "DEBIT") debit += toMinorUnits(line.amount); else credit += toMinorUnits(line.amount);
  }
  if (debit !== credit) throw new Error("Finance journal must balance debits and credits.");
  return requestJson(tenantPath(tenantSlug, "/finance/journals"), {
    ...options, method: "POST", body: { ...input, currency, description: input.description.trim() },
  });
}

export function getFinanceAccountBalance(
  tenantSlug: string, accountId: string, options: ApiClientOptions,
): Promise<FinanceAccountBalance> {
  if (!accountId.trim()) throw new Error("A finance account is required.");
  return requestJson(tenantPath(tenantSlug, "/finance/accounts/" + encodeURIComponent(accountId) + "/balance"), options);
}

export type CreateWorkspaceRequest = {
  businessName: string;
  idempotencyKey: string;
  businessType: "GENERAL" | "FITNESS" | "BEAUTY" | "HEALTH" | "EDUCATION" | "CONSULTING" | "OTHER";
  timezone: string;
  phone?: string;
  website?: string;
};
export type ProvisionedWorkspace = {
  tenantId: string;
  tenantSlug: string;
  displayName: string;
  role: "OWNER" | "ADMIN" | "MANAGER" | "STAFF" | "VIEWER";
  membershipId: string;
  replayed: boolean;
};
export function provisionWorkspace(options: ApiClientOptions, request: CreateWorkspaceRequest): Promise<ProvisionedWorkspace> {
  return requestJson("/api/onboarding/workspaces", { ...options, method: "POST", body: request });
}

export type TenantBusinessProfile = {
  businessType: CreateWorkspaceRequest["businessType"];
  phone: string | null;
  website: string | null;
  timezone: string;
};
export type UpdateTenantBusinessProfile = TenantBusinessProfile;
export function getTenantBusinessProfile(tenantSlug: string, options: ApiClientOptions): Promise<TenantBusinessProfile> {
  return requestJson(tenantPath(tenantSlug, "/business-profile"), options);
}
export function updateTenantBusinessProfile(tenantSlug: string, profile: UpdateTenantBusinessProfile, options: ApiClientOptions): Promise<TenantBusinessProfile> {
  return requestJson(tenantPath(tenantSlug, "/business-profile"), { ...options, method: "PUT", body: profile });
}

export type TenantOnboardingPreferences = {
  dismissed: boolean;
  guideOpen: boolean;
  guideStep: number;
  initialized?: boolean;
};
export function getTenantOnboardingPreferences(tenantSlug: string, options: ApiClientOptions): Promise<TenantOnboardingPreferences> {
  return requestJson(tenantPath(tenantSlug, "/onboarding-preferences"), options);
}
export function updateTenantOnboardingPreferences(tenantSlug: string, preferences: TenantOnboardingPreferences, options: ApiClientOptions): Promise<TenantOnboardingPreferences> {
  return requestJson(tenantPath(tenantSlug, "/onboarding-preferences"), { ...options, method: "PUT", body: preferences });
}

export type TenantLogoUpload = { uploaded: boolean; mimeType: "image/png" | "image/jpeg"; sizeBytes: number; sha256: string };
async function tenantLogoRequest(
  tenantSlug: string,
  options: ApiClientOptions,
  method: "GET" | "PUT" | "DELETE",
  file?: File,
): Promise<TenantLogoUpload | Blob | void> {
  const baseUrl = normalizedBaseUrl(options.baseUrl);
  if (!options.accessToken.trim()) throw new Error("A valid OIDC access token must be provided by the authentication layer.");
  const headers = new Headers({ Accept: method === "GET" ? "image/png, image/jpeg" : "application/json", Authorization: `Bearer ${options.accessToken}` });
  let body: FormData | undefined;
  if (method === "PUT") {
    if (!file) throw new Error("Choose a PNG or JPEG logo.");
    if (file.size < 1 || file.size > 524288) throw new Error("The logo must be between 1 byte and 512 KiB.");
    body = new FormData();
    body.append("file", file);
  }
  let response: Response;
  const timeoutMs = options.timeoutMs ?? 20_000;
  if (!Number.isFinite(timeoutMs) || timeoutMs < 1 || timeoutMs > 120_000) {
    throw new Error("Kovian API timeout must be between 1 and 120000 milliseconds.");
  }
  const timeoutSignal = AbortSignal.timeout(timeoutMs);
  const signal = options.signal ? AbortSignal.any([options.signal, timeoutSignal]) : timeoutSignal;
  try {
    response = await fetch(`${baseUrl}${tenantPath(tenantSlug, "/branding/logo")}`, {
      method, headers, body, signal, credentials: "omit", redirect: "error",
    });
  } catch (cause) {
    if (cause instanceof DOMException && cause.name === "AbortError" && options.signal?.aborted) throw cause;
    if (cause instanceof DOMException && cause.name === "TimeoutError") {
      throw new KovianApiError("The Kovian API request timed out. Please retry.", 0);
    }
    throw new KovianApiError("Unable to reach the Kovian API. No demo-data fallback was used.", 0);
  }
  if (!response.ok) {
    let payload: ApiErrorPayload | null = null;
    try { payload = await response.json() as ApiErrorPayload; } catch { /* Non-JSON upload errors are status-only. */ }
    const message = response.status === 413 ? "The logo exceeds the upload size limit."
      : response.status === 401 ? "Authentication is missing or expired. Sign in again."
      : response.status === 403 ? "Only a workspace owner or admin can change the logo."
      : response.status === 404 ? "The workspace or logo was not found."
      : response.status >= 500 ? "The Kovian service is temporarily unavailable."
      : payload?.message ?? `Logo request failed (HTTP ${response.status}).`;
    throw new KovianApiError(message, response.status, response.headers.get("x-request-id") ?? payload?.requestId ?? null, payload?.code ?? null, payload?.fieldErrors ?? []);
  }
  if (method === "GET") return response.blob();
  if (method === "DELETE" || response.status === 204) return;
  return await response.json() as TenantLogoUpload;
}
export async function uploadTenantLogo(tenantSlug: string, file: File, options: ApiClientOptions): Promise<TenantLogoUpload> {
  return await tenantLogoRequest(tenantSlug, options, "PUT", file) as TenantLogoUpload;
}
export async function fetchTenantLogo(tenantSlug: string, options: ApiClientOptions): Promise<Blob> {
  return await tenantLogoRequest(tenantSlug, options, "GET") as Blob;
}
export async function deleteTenantLogo(tenantSlug: string, options: ApiClientOptions): Promise<void> {
  await tenantLogoRequest(tenantSlug, options, "DELETE");
}

/** Tenant-scoped appointment API. All authorization is enforced by the server. */
export type KovianBookingStatus = "PENDING" | "CONFIRMED" | "COMPLETED" | "CANCELLED" | "NO_SHOW";
export type KovianBooking = {
  id: string;
  customerId: string;
  customerName: string;
  serviceId: string;
  serviceName: string;
  startsAt: string;
  endsAt: string;
  status: KovianBookingStatus;
  notes: string | null;
  createdAt: string;
  updatedAt: string;
};
export type CreateKovianBooking = {
  customerId: string;
  serviceId: string;
  startsAt: string;
  idempotencyKey: string;
  notes?: string | null;
};
export type KovianBookingQuery = {
  from?: string;
  to?: string;
  status?: KovianBookingStatus;
  customerId?: string;
  limit?: number;
  offset?: number;
};

export function listKovianBookings(
  tenantSlug: string,
  options: ApiClientOptions,
  query: KovianBookingQuery = {},
): Promise<KovianBooking[]> {
  const limit = query.limit ?? 100;
  const offset = query.offset ?? 0;
  if (!Number.isInteger(limit) || limit < 1 || limit > 100
      || !Number.isInteger(offset) || offset < 0 || offset > 10_000) {
    throw new Error("Booking pagination is invalid.");
  }
  for (const value of [query.from, query.to]) {
    if (value !== undefined && (!Number.isFinite(Date.parse(value)) || !value.includes("T"))) {
      throw new Error("Booking date filters must be ISO-8601 instants.");
    }
  }
  if (query.from && query.to && Date.parse(query.to) <= Date.parse(query.from)) {
    throw new Error("Booking end filter must be after its start.");
  }
  if (query.customerId !== undefined && (!query.customerId.trim() || query.customerId.length > 200)) {
    throw new Error("Booking customer ID is invalid.");
  }
  return requestJson(withQuery(tenantPath(tenantSlug, "/bookings"), {
    from: query.from, to: query.to, status: query.status, customerId: query.customerId,
    limit, offset,
  }), options);
}

export function createKovianBooking(
  tenantSlug: string,
  input: CreateKovianBooking,
  options: ApiClientOptions,
): Promise<KovianBooking> {
  if (!input.customerId.trim() || input.customerId.length > 200
      || !input.serviceId.trim() || input.serviceId.length > 200
      || !Number.isFinite(Date.parse(input.startsAt)) || !input.startsAt.includes("T")
      || !input.idempotencyKey.trim() || input.idempotencyKey.length > 160
      || (input.notes?.length ?? 0) > 10_000) {
    throw new Error("Booking details or idempotency key are invalid.");
  }
  return requestJson(tenantPath(tenantSlug, "/bookings"), {
    ...options, method: "POST", body: {
      ...input, customerId: input.customerId.trim(), serviceId: input.serviceId.trim(),
      idempotencyKey: input.idempotencyKey.trim(), notes: input.notes?.trim() || null,
    },
  });
}

export function updateKovianBookingStatus(
  tenantSlug: string,
  bookingId: string,
  status: Exclude<KovianBookingStatus, "PENDING">,
  options: ApiClientOptions,
): Promise<KovianBooking> {
  if (!bookingId.trim() || bookingId.length > 200
      || !["CONFIRMED", "COMPLETED", "CANCELLED", "NO_SHOW"].includes(status)) {
    throw new Error("Booking ID or status is invalid.");
  }
  return requestJson(tenantPath(tenantSlug, `/bookings/${encodeURIComponent(bookingId)}/status`), {
    ...options, method: "PATCH", body: { status },
  });
}

export type KovianMonthlyBookingSummary = {
  customerId: string;
  customerName: string;
  scheduledCount: number;
  completedCount: number;
  absentCount: number;
  cancelledCount: number;
  upcomingCount: number;
};

export function getKovianMonthlyBookingSummary(
  tenantSlug: string,
  from: string,
  to: string,
  options: ApiClientOptions,
): Promise<KovianMonthlyBookingSummary[]> {
  if (!Number.isFinite(Date.parse(from)) || !from.includes("T")
      || !Number.isFinite(Date.parse(to)) || !to.includes("T")
      || Date.parse(to) <= Date.parse(from)
      || Date.parse(to) - Date.parse(from) > 32 * 24 * 60 * 60 * 1000) {
    throw new Error("Monthly summary requires a valid ISO-8601 range of at most 32 days.");
  }
  return requestJson(withQuery(tenantPath(tenantSlug, "/bookings/monthly-summary"), { from, to }), options);
}

export type CreateStripeCheckout = {
  plan: "STARTER" | "PRO" | "BUSINESS";
  currency: "BRL" | "EUR" | "USD" | "CAD";
  interval: "month" | "year";
  email?: string;
  idempotencyKey: string;
};
export type StripeCheckoutSession = { url: string };
export type StripeBillingStatus = {
  plan: string | null;
  currency: string | null;
  interval: string | null;
  status: string;
  invoiceStatus: string | null;
  currentPeriodEnd: string | null;
  cancelAtPeriodEnd: boolean;
};

function sanitizeStripeCheckoutInput(input: CreateStripeCheckout): CreateStripeCheckout {
  const key = input.idempotencyKey.trim();
  if (key.length < 16 || key.length > 255 || !/^[A-Za-z0-9_-]+$/.test(key)) {
    throw new Error("A chave de idempotência deve ter entre 16 e 255 caracteres válidos.");
  }
  if (!["STARTER", "PRO", "BUSINESS"].includes(input.plan)) {
    throw new Error("Plano de assinatura inválido.");
  }
  if (!["BRL", "EUR", "USD", "CAD"].includes(input.currency)) {
    throw new Error("Moeda de assinatura inválida.");
  }
  if (!["month", "year"].includes(input.interval)) {
    throw new Error("Periodicidade de cobrança inválida.");
  }
  return {
    plan: input.plan,
    currency: input.currency,
    interval: input.interval,
    email: input.email?.trim() || undefined,
    idempotencyKey: key,
  };
}

/** Creates a tenant-scoped Stripe checkout session via /billing/checkout-session; the backend resolves price by lookup key. */
export function createStripeCheckoutSession(
  tenantSlug: string,
  options: ApiClientOptions,
  input: CreateStripeCheckout,
): Promise<StripeCheckoutSession> {
  const payload = sanitizeStripeCheckoutInput(input);
  return requestJson(tenantPath(tenantSlug, "/billing/checkout-session"), {
    ...options,
    method: "POST",
    body: payload,
  });
}

/** Creates a tenant-scoped Stripe checkout session; the backend applies provider idempotency. */
export function createStripeCheckout(
  tenantSlug: string,
  options: ApiClientOptions,
  input: CreateStripeCheckout,
): Promise<StripeCheckoutSession> {
  const payload = sanitizeStripeCheckoutInput(input);
  return requestJson(tenantPath(tenantSlug, "/billing/checkout"), {
    ...options,
    method: "POST",
    body: payload,
  });
}

export function getStripeBillingStatus(
  tenantSlug: string,
  options: ApiClientOptions,
): Promise<StripeBillingStatus> {
  return requestJson(tenantPath(tenantSlug, "/billing"), options);
}

export function createStripeBillingPortal(
  tenantSlug: string,
  options: ApiClientOptions,
): Promise<StripeCheckoutSession> {
  return requestJson(tenantPath(tenantSlug, "/billing/portal"), {
    ...options,
    method: "POST",
    body: {},
  });
}

export type TenantPaymentProvider = "NONE" | "STRIPE_CONNECT" | "MERCADO_PAGO" | "ASAAS" | "PAGARME" | "MANUAL";
export type TenantPaymentSettings = {
  provider: TenantPaymentProvider;
  countryCode: "BR" | "PT" | "US" | "CA";
  currency: "BRL" | "EUR" | "USD" | "CAD";
  connectionStatus: "NOT_CONNECTED" | "PENDING_ONBOARDING" | "CONNECTED" | "RESTRICTED" | "DISCONNECTED";
  providerAccountId: string | null;
  chargesEnabled: boolean;
  recurringEnabled: boolean;
  pixEnabled: boolean;
  boletoEnabled: boolean;
  updatedAt: string | null;
};
export type UpdateTenantPaymentSettings = {
  provider: TenantPaymentProvider;
  countryCode: TenantPaymentSettings["countryCode"];
  currency: TenantPaymentSettings["currency"];
};

/** Reads the workspace's provider preference; does not expose provider secrets. */
export function getTenantPaymentSettings(
  tenantSlug: string,
  options: ApiClientOptions,
): Promise<TenantPaymentSettings> {
  return requestJson(tenantPath(tenantSlug, "/payment-settings"), options);
}

/**
 * Saves provider preference and region. Online providers remain pending until verified onboarding;
 * MANUAL enables only staff-recorded offline charge/receipt entries.
 */
export function updateTenantPaymentSettings(
  tenantSlug: string,
  options: ApiClientOptions,
  input: UpdateTenantPaymentSettings,
): Promise<TenantPaymentSettings> {
  if (!["NONE", "STRIPE_CONNECT", "MERCADO_PAGO", "ASAAS", "PAGARME", "MANUAL"].includes(input.provider)) {
    throw new Error("Provedor de pagamento inválido.");
  }
  if (!["BR", "PT", "US", "CA"].includes(input.countryCode)) {
    throw new Error("País não habilitado para configuração de pagamentos.");
  }
  if (!["BRL", "EUR", "USD", "CAD"].includes(input.currency)) {
    throw new Error("Moeda de cobrança inválida.");
  }
  return requestJson(tenantPath(tenantSlug, "/payment-settings"), {
    ...options, method: "PUT", body: input,
  });
}

export type MakeupCreditEntry = {
  id: string;
  customerId: string;
  bookingId: string | null;
  entryType: "GRANT" | "REDEMPTION" | "RESTORE" | "ADJUSTMENT" | "EXPIRY";
  direction: -1 | 1;
  quantity: number;
  reason: string;
  idempotencyKey: string;
  actorMembershipId: string;
  createdAt: string;
};

export type MakeupCreditLedger = {
  balance: number;
  entries: MakeupCreditEntry[];
  limit: number;
  offset: number;
};

export function listMakeupCredits(
  tenantSlug: string, customerId: string, options: ApiClientOptions, limit = 100, offset = 0,
): Promise<MakeupCreditLedger> {
  if (!/^[0-9a-f-]{36}$/i.test(customerId)) throw new Error("Customer ID must be a UUID.");
  if (!Number.isInteger(limit) || limit < 1 || limit > 200 || !Number.isInteger(offset) || offset < 0 || offset > 10000) {
    throw new Error("Invalid make-up credit pagination.");
  }
  return requestJson(withQuery(
    tenantPath(tenantSlug, "/customers/" + encodeURIComponent(customerId) + "/makeup-credits"),
    { limit, offset },
  ), options);
}

export function grantMakeupCredits(
  tenantSlug: string, customerId: string, input: { quantity: number; reason: string; idempotencyKey: string },
  options: ApiClientOptions,
): Promise<MakeupCreditEntry> {
  const reason = input.reason.trim();
  if (!Number.isInteger(input.quantity) || input.quantity < 1 || input.quantity > 1000
      || reason.length < 2 || reason.length > 240
      || !/^[A-Za-z0-9._:-]{16,160}$/.test(input.idempotencyKey)) {
    throw new Error("Invalid make-up credit grant.");
  }
  if (!/^[0-9a-f-]{36}$/i.test(customerId)) throw new Error("Customer ID must be a UUID.");
  return requestJson(tenantPath(tenantSlug,
    "/customers/" + encodeURIComponent(customerId) + "/makeup-credits/grants"), {
    ...options, method: "POST", body: { ...input, reason },
  });
}

export function redeemMakeupCredit(
  tenantSlug: string, customerId: string,
  input: { bookingId: string; idempotencyKey: string }, options: ApiClientOptions,
): Promise<MakeupCreditEntry> {
  if (!/^[0-9a-f-]{36}$/i.test(customerId) || !/^[0-9a-f-]{36}$/i.test(input.bookingId)
      || !/^[A-Za-z0-9._:-]{16,160}$/.test(input.idempotencyKey)) {
    throw new Error("Invalid make-up credit redemption.");
  }
  return requestJson(tenantPath(tenantSlug,
    "/customers/" + encodeURIComponent(customerId) + "/makeup-credits/redemptions"), {
    ...options, method: "POST", body: input,
  });
}

export function restoreMakeupCredit(
  tenantSlug: string, customerId: string,
  input: { bookingId: string; reason: string; idempotencyKey: string }, options: ApiClientOptions,
): Promise<MakeupCreditEntry> {
  const reason = input.reason.trim();
  if (!/^[0-9a-f-]{36}$/i.test(customerId) || !/^[0-9a-f-]{36}$/i.test(input.bookingId)
      || reason.length < 2 || reason.length > 240
      || !/^[A-Za-z0-9._:-]{16,160}$/.test(input.idempotencyKey)) {
    throw new Error("Invalid make-up credit restoration.");
  }
  return requestJson(tenantPath(tenantSlug,
    "/customers/" + encodeURIComponent(customerId) + "/makeup-credits/restores"), {
    ...options, method: "POST", body: { ...input, reason },
  });
}

export type CustomerPortalProfile = {
  tenantId: string;
  tenantSlug: string;
  customerId: string;
  fullName: string;
  email: string;
};
export type CustomerPortalBooking = {
  id: string;
  serviceName: string;
  startsAt: string;
  endsAt: string;
  status: string;
};
export type CustomerPortalCreditEntry = {
  id: string;
  type: string;
  direction: number;
  quantity: number;
  reason: string | null;
  createdAt: string;
};
export type CustomerPortalCreditLedger = {
  balance: number;
  entries: CustomerPortalCreditEntry[];
};
export type CustomerPortalLink = {
  tenantId: string;
  customerId: string;
  email: string;
};

function customerPortalPath(tenantSlug: string, resource: "me" | "bookings" | "makeup-credits" | "payments"): string {
  if (!/^[a-z0-9](?:[a-z0-9-]{0,78}[a-z0-9])?$/i.test(tenantSlug)) {
    throw new Error("Workspace do portal inválido.");
  }
  return `/api/portal/${encodeURIComponent(tenantSlug)}/${resource}`;
}

export function getCustomerPortalMe(tenantSlug: string, options: ApiClientOptions): Promise<CustomerPortalProfile> {
  return requestJson(customerPortalPath(tenantSlug, "me"), options);
}

export function listCustomerPortalBookings(tenantSlug: string, options: ApiClientOptions): Promise<CustomerPortalBooking[]> {
  return requestJson(customerPortalPath(tenantSlug, "bookings"), options);
}

export function listCustomerPortalCredits(tenantSlug: string, options: ApiClientOptions): Promise<CustomerPortalCreditLedger> {
  return requestJson(customerPortalPath(tenantSlug, "makeup-credits"), options);
}

export type CustomerPortalPayment = {
  id: string;
  providerCode: string;
  amountMinor: number;
  currency: string;
  status: string;
  description: string;
  dueAt: string | null;
  paidAt: string | null;
  createdAt: string;
};

export function listCustomerPortalPayments(
  tenantSlug: string, options: ApiClientOptions,
): Promise<CustomerPortalPayment[]> {
  return requestJson(customerPortalPath(tenantSlug, "payments"), options);
}

export function linkCustomerPortalIdentity(invitationToken: string, options: ApiClientOptions): Promise<CustomerPortalLink> {
  const token = invitationToken.trim();
  if (!/^[A-Za-z0-9_-]{32,128}$/.test(token)) throw new Error("Código de convite inválido.");
  return requestJson("/api/portal/link", { ...options, method: "POST", body: { invitationToken: token } });
}

export type CustomerPortalInvitation = {
  invitationToken: string;
  email: string;
  expiresAt: string;
};

export function createCustomerPortalInvitation(
  tenantSlug: string,
  customerId: string,
  options: ApiClientOptions,
): Promise<CustomerPortalInvitation> {
  if (!/^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i.test(customerId)) {
    throw new Error("Identificador de cliente inválido.");
  }
  return requestJson(
    tenantPath(tenantSlug, `/customers/${encodeURIComponent(customerId)}/portal-invitations`),
    { ...options, method: "POST", body: {} },
  );
}

export function revokeCustomerPortalIdentity(
  tenantSlug: string,
  customerId: string,
  options: ApiClientOptions,
): Promise<void> {
  if (!/^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i.test(customerId)) {
    throw new Error("Identificador de cliente inválido.");
  }
  return requestJson(
    tenantPath(tenantSlug, `/customers/${encodeURIComponent(customerId)}/portal-identity`),
    { ...options, method: "DELETE" },
  );
}

export type CustomerPaymentChargeStatus =
  | "PENDING" | "REQUIRES_ACTION" | "AUTHORIZED" | "PAID" | "FAILED"
  | "CANCELLED" | "REFUNDED" | "PARTIALLY_REFUNDED" | "OVERDUE";
export type CustomerPaymentCharge = {
  id: string;
  customerId: string;
  providerCode: string;
  amountMinor: number;
  currency: string;
  status: CustomerPaymentChargeStatus;
  description: string;
  dueAt: string | null;
  paidAt: string | null;
  createdAt: string;
  updatedAt: string;
};

function customerPaymentsPath(tenantSlug: string): string {
  return tenantPath(tenantSlug, "/customer-payments/charges");
}

function validPaymentIdempotencyKey(value: string): boolean {
  return /^[A-Za-z0-9._:-]{16,160}$/.test(value);
}

export function listCustomerPaymentCharges(
  tenantSlug: string,
  options: ApiClientOptions,
  query: { customerId?: string; status?: CustomerPaymentChargeStatus; limit?: number; offset?: number } = {},
): Promise<CustomerPaymentCharge[]> {
  const limit = query.limit ?? 100;
  const offset = query.offset ?? 0;
  if (!Number.isInteger(limit) || limit < 1 || limit > 200
      || !Number.isInteger(offset) || offset < 0 || offset > 10_000) {
    throw new Error("Invalid customer payment pagination.");
  }
  if (query.customerId && !/^[0-9a-f-]{36}$/i.test(query.customerId)) {
    throw new Error("Customer ID must be a UUID.");
  }
  const params = new URLSearchParams({ limit: String(limit), offset: String(offset) });
  if (query.customerId) params.set("customerId", query.customerId);
  if (query.status) params.set("status", query.status);
  return requestJson(customerPaymentsPath(tenantSlug) + "?" + params.toString(), options);
}

export function createManualCustomerCharge(
  tenantSlug: string,
  input: { customerId: string; amountMinor: number; description: string; dueAt?: string | null; idempotencyKey: string },
  options: ApiClientOptions,
): Promise<CustomerPaymentCharge> {
  const description = input.description.trim();
  if (!/^[0-9a-f-]{36}$/i.test(input.customerId)
      || !Number.isSafeInteger(input.amountMinor) || input.amountMinor < 1 || input.amountMinor > 1_000_000_000
      || !description || description.length > 500
      || (input.dueAt !== undefined && input.dueAt !== null && !Number.isFinite(Date.parse(input.dueAt)))
      || !validPaymentIdempotencyKey(input.idempotencyKey)) {
    throw new Error("Confira cliente, valor, descrição, vencimento e chave da cobrança.");
  }
  return requestJson(customerPaymentsPath(tenantSlug), {
    ...options, method: "POST", body: { ...input, description, dueAt: input.dueAt || null },
  });
}

export function recordManualCustomerPayment(
  tenantSlug: string,
  chargeId: string,
  input: { idempotencyKey: string; reference?: string | null },
  options: ApiClientOptions,
): Promise<CustomerPaymentCharge> {
  if (!/^[0-9a-f-]{36}$/i.test(chargeId) || !validPaymentIdempotencyKey(input.idempotencyKey)
      || (input.reference?.length ?? 0) > 500) {
    throw new Error("Confira a cobrança, a referência e a chave do recebimento.");
  }
  return requestJson(tenantPath(tenantSlug,
    "/customer-payments/charges/" + encodeURIComponent(chargeId) + "/manual-payment"), {
    ...options, method: "POST", body: { ...input, reference: input.reference?.trim() || null },
  });
}

// ============================================================================
// Platform Administration (PLATFORM_ADMIN) Client
// ============================================================================

export type PlatformAdminClientOptions = {
  baseUrl?: string;
  adminToken?: string;
  signal?: AbortSignal;
  timeoutMs?: number;
};

export type PlatformAdminBootstrapStatus = {
  initialized: boolean;
  bootstrapAvailable: boolean;
  bootstrapTokenRequired?: boolean;
  authorizedBootstrapEmail?: string;
  authorizedBootstrapDisplayName?: string;
};

export type PlatformAdminProfile = {
  id: string;
  email: string;
  displayName: string;
  role: "PLATFORM_ADMIN";
  status: "ACTIVE" | "SUSPENDED" | "REVOKED";
  lastLoginAt: string | null;
};

export type PlatformAdminSessionResponse = {
  token: string;
  expiresAt: string;
  admin: PlatformAdminProfile;
};

export type PlatformAdminCurrencySummary = {
  currency: string;
  paidInvoices: number;
  paidAmount: number;
  openInvoices: number;
  openAmount: number;
};

export type PlatformAdminOverview = {
  totalTenants: number;
  activeTenants: number;
  suspendedTenants: number;
  closedTenants: number;
  totalUsers: number;
  activeUsers: number;
  activeSubscriptions: number;
  trialingSubscriptions: number;
  pastDueSubscriptions: number;
  stripeConnectedTenants: number;
  totalPlans: number;
  activePlans: number;
  totalCustomers: number;
  totalBookings: number;
  activePlatformAdmins: number;
  invoiceTotals: PlatformAdminCurrencySummary[];
};

export type PlatformAdminTenantSummary = {
  id: string;
  slug: string;
  displayName: string;
  status: "ACTIVE" | "SUSPENDED" | "CLOSED";
  businessType: string;
  timezoneId: string;
  activeMembers: number;
  totalCustomers: number;
  totalBookings: number;
  planCode: string;
  subscriptionStatus: string;
  billingProvider: string;
  billingCurrency: string;
  billingInterval: string;
  createdAt: string;
  updatedAt: string;
};

export type PlatformAdminPlanView = {
  id: string;
  code: string;
  version: number;
  displayName: string;
  description: string;
  priceAmount: number;
  currency: string;
  billingInterval: string;
  entitlementsJson: string;
  active: boolean;
  activeSubscribers: number;
  createdAt: string;
};

export type PlatformAdminSubscriptionView = {
  id: string;
  tenantId: string;
  tenantSlug: string;
  tenantName: string;
  planCode: string;
  planName: string;
  currency: string;
  billingInterval: string;
  status: string;
  billingProvider: string;
  currentPeriodEnd: string | null;
  cancelAtPeriodEnd: boolean;
  updatedAt: string;
};

export type PlatformAdminUserView = {
  id: string;
  email: string;
  displayName: string;
  role: "PLATFORM_ADMIN";
  status: "ACTIVE" | "SUSPENDED" | "REVOKED";
  lastLoginAt: string | null;
  createdAt: string;
  updatedAt: string;
};

export type PlatformAdminAuditEventView = {
  id: string;
  actorAdminId: string | null;
  actorEmail: string | null;
  action: string;
  resourceType: string;
  resourceId: string | null;
  metadataJson: string;
  occurredAt: string;
};

export type PlatformSettingItem = {
  key: string;
  valueJson: string;
  description: string;
  updatedByAdminId: string | null;
  updatedAt: string;
};

export type PlatformRuntimeStatus = {
  oidcConfigured: boolean;
  corsConfigured: boolean;
  stripeConfigured: boolean;
  apiDocsEnabled: boolean;
  trustProxyHeaders: boolean;
  supportedCheckoutCurrencies: string[];
};

export type PlatformSettingsPayload = {
  settings: PlatformSettingItem[];
  runtime: PlatformRuntimeStatus;
};

async function requestPlatformAdminJson<T>(
  path: string,
  options: PlatformAdminClientOptions & {
    method?: "GET" | "POST" | "PATCH" | "PUT" | "DELETE";
    body?: unknown;
    requireToken?: boolean;
  },
): Promise<T> {
  const baseUrl = normalizedBaseUrl(options.baseUrl);
  const hasBody = options.body !== undefined;
  const requireToken = options.requireToken ?? true;
  const token = options.adminToken?.trim() ?? "";
  if (requireToken && !token) {
    throw new KovianApiError("Sessão administrativa ausente ou expirada. Faça login novamente.", 401);
  }
  const headers = new Headers({ Accept: "application/json" });
  if (token) {
    headers.set("X-Kovian-Admin-Token", token);
  }
  if (hasBody) {
    headers.set("Content-Type", "application/json");
  }
  const timeoutMs = options.timeoutMs ?? 20_000;
  const timeoutSignal = AbortSignal.timeout(timeoutMs);
  const signal = options.signal ? AbortSignal.any([options.signal, timeoutSignal]) : timeoutSignal;

  let response: Response;
  try {
    response = await fetch(`${baseUrl}${path}`, {
      method: options.method ?? "GET",
      headers,
      body: hasBody ? JSON.stringify(options.body) : undefined,
      signal,
      credentials: "omit",
      redirect: "error",
    });
  } catch (error) {
    if (error instanceof DOMException && error.name === "AbortError" && options.signal?.aborted) throw error;
    throw new KovianApiError("Não foi possível conectar à API administrativa do Kovian.", 0);
  }

  if (!response.ok) {
    let payload: ApiErrorPayload | null = null;
    let rawText = "";
    const contentType = response.headers.get("content-type")?.toLowerCase() ?? "";
    if (contentType.includes("application/json") || contentType.includes("+json")) {
      try {
        const candidate: unknown = await response.json();
        if (isApiErrorPayload(candidate)) payload = candidate;
      } catch {
        // Keep status fallback
      }
    } else {
      try {
        rawText = (await response.text()).trim();
      } catch {
        rawText = "";
      }
    }
    const requestId = response.headers.get("x-request-id") ?? payload?.requestId ?? null;
    const isCorsRejection = response.status === 403 && /invalid cors request/i.test(rawText);
    const message = payload?.message ?? (
      isCorsRejection
        ? "Origem do navegador bloqueada por CORS na API administrativa. Verifique KOVIAN_CORS_ALLOWED_ORIGINS."
        : response.status === 401
          ? "Credenciais administrativas inválidas ou sessão expirada."
          : response.status === 403
            ? "Acesso negado: permissão exclusiva para PLATFORM_ADMIN."
            : response.status === 429
              ? "Muitas tentativas de autenticação administrativa. Aguarde antes de tentar novamente."
              : response.status === 502 || response.status === 503 || response.status === 504 || (response.status === 500 && !requestId)
                ? "Serviço administrativo ou banco PostgreSQL indisponível no momento. Verifique se a API (porta 8080) e o PostgreSQL estão ativos."
                : `Falha na requisição administrativa (HTTP ${response.status}).`
    );
    throw new KovianApiError(message, response.status, requestId, payload?.code ?? null, payload?.fieldErrors ?? []);
  }

  if (response.status === 204) return undefined as T;
  return (await response.json()) as T;
}

export function getPlatformAdminBootstrapStatus(
  options: PlatformAdminClientOptions = {},
): Promise<PlatformAdminBootstrapStatus> {
  return requestPlatformAdminJson("/api/admin/auth/status", { ...options, requireToken: false });
}

export function bootstrapPlatformAdmin(
  input: { bootstrapToken?: string; email: string; displayName: string; password: string },
  options: PlatformAdminClientOptions = {},
): Promise<PlatformAdminSessionResponse> {
  return requestPlatformAdminJson("/api/admin/auth/bootstrap", {
    ...options,
    method: "POST",
    body: {
      bootstrapToken: input.bootstrapToken ?? "",
      email: input.email,
      displayName: input.displayName,
      password: input.password,
    },
    requireToken: false,
  });
}

export function loginPlatformAdmin(
  input: { email: string; password: string },
  options: PlatformAdminClientOptions = {},
): Promise<PlatformAdminSessionResponse> {
  return requestPlatformAdminJson("/api/admin/auth/login", {
    ...options,
    method: "POST",
    body: input,
    requireToken: false,
  });
}

export function logoutPlatformAdmin(options: PlatformAdminClientOptions): Promise<void> {
  return requestPlatformAdminJson("/api/admin/auth/logout", {
    ...options,
    method: "POST",
    requireToken: false,
  });
}

export function getPlatformAdminMe(
  options: PlatformAdminClientOptions,
): Promise<{ admin: PlatformAdminProfile; expiresAt: string | null }> {
  return requestPlatformAdminJson("/api/admin/auth/me", options);
}

export function changePlatformAdminPassword(
  input: { currentPassword: string; newPassword: string },
  options: PlatformAdminClientOptions,
): Promise<void> {
  return requestPlatformAdminJson("/api/admin/auth/change-password", {
    ...options,
    method: "POST",
    body: input,
  });
}

export function getPlatformAdminOverview(
  options: PlatformAdminClientOptions,
): Promise<PlatformAdminOverview> {
  return requestPlatformAdminJson("/api/admin/overview", options);
}

export function listPlatformAdminTenants(
  options: PlatformAdminClientOptions,
  filters: { search?: string; status?: string; limit?: number; offset?: number } = {},
): Promise<PlatformAdminTenantSummary[]> {
  return requestPlatformAdminJson(withQuery("/api/admin/tenants", filters), options);
}

export function updatePlatformAdminTenantStatus(
  tenantId: string,
  input: { status: "ACTIVE" | "SUSPENDED" | "CLOSED"; reason: string },
  options: PlatformAdminClientOptions,
): Promise<{ tenantId: string; slug: string; previousStatus: string; newStatus: string; updatedAt: string }> {
  return requestPlatformAdminJson(`/api/admin/tenants/${encodeURIComponent(tenantId)}/status`, {
    ...options,
    method: "PATCH",
    body: input,
  });
}

export function assignPlatformAdminTenantPlan(
  tenantId: string,
  input: { planCode: "FREE" | "STARTER" | "PRO" | "BUSINESS"; reason: string },
  options: PlatformAdminClientOptions,
): Promise<{ tenantId: string; slug: string; planCode: string; subscriptionStatus: string; billingProvider: string; updatedAt: string }> {
  return requestPlatformAdminJson(`/api/admin/tenants/${encodeURIComponent(tenantId)}/plan`, {
    ...options,
    method: "POST",
    body: input,
  });
}

export function listPlatformAdminPlans(
  options: PlatformAdminClientOptions,
): Promise<PlatformAdminPlanView[]> {
  return requestPlatformAdminJson("/api/admin/plans", options);
}

export function updatePlatformAdminPlanStatus(
  planId: string,
  active: boolean,
  options: PlatformAdminClientOptions,
): Promise<PlatformAdminPlanView> {
  return requestPlatformAdminJson(`/api/admin/plans/${encodeURIComponent(planId)}/status`, {
    ...options,
    method: "PATCH",
    body: { active },
  });
}

export function listPlatformAdminSubscriptions(
  options: PlatformAdminClientOptions,
  filters: { search?: string; status?: string; provider?: string; limit?: number; offset?: number } = {},
): Promise<PlatformAdminSubscriptionView[]> {
  return requestPlatformAdminJson(withQuery("/api/admin/subscriptions", filters), options);
}

export function listPlatformAdminUsers(
  options: PlatformAdminClientOptions,
): Promise<PlatformAdminUserView[]> {
  return requestPlatformAdminJson("/api/admin/users", options);
}

export function createPlatformAdminUser(
  input: { email: string; displayName: string; password: string },
  options: PlatformAdminClientOptions,
): Promise<PlatformAdminUserView> {
  return requestPlatformAdminJson("/api/admin/users", {
    ...options,
    method: "POST",
    body: input,
  });
}

export function updatePlatformAdminUserStatus(
  adminId: string,
  status: "ACTIVE" | "SUSPENDED" | "REVOKED",
  options: PlatformAdminClientOptions,
): Promise<PlatformAdminUserView> {
  return requestPlatformAdminJson(`/api/admin/users/${encodeURIComponent(adminId)}/status`, {
    ...options,
    method: "PATCH",
    body: { status },
  });
}

export function listPlatformAdminAuditEvents(
  options: PlatformAdminClientOptions,
  filters: {
    action?: string;
    actor?: string;
    resourceType?: string;
    from?: string;
    to?: string;
    limit?: number;
    offset?: number;
  } = {},
): Promise<PlatformAdminAuditEventView[]> {
  return requestPlatformAdminJson(withQuery("/api/admin/audit-events", filters), options);
}

export function getPlatformAdminSettings(
  options: PlatformAdminClientOptions,
): Promise<PlatformSettingsPayload> {
  return requestPlatformAdminJson("/api/admin/settings", options);
}

export function updatePlatformAdminSetting(
  settingKey: string,
  input: { value: unknown; description?: string },
  options: PlatformAdminClientOptions,
): Promise<PlatformSettingItem> {
  return requestPlatformAdminJson(`/api/admin/settings/${encodeURIComponent(settingKey)}`, {
    ...options,
    method: "PUT",
    body: input,
  });
}

export type CustomerPortalClientOptions = {
  baseUrl?: string;
  customerToken?: string;
  signal?: AbortSignal;
  timeoutMs?: number;
  requireToken?: boolean;
};

export type CustomerPortalInvitationStatus = {
  hasInvitation: boolean;
  deliveryStatus: "PENDING" | "SENT" | "FAILED" | "ACTIVATED" | string;
  deliveryError: string | null;
  deliveryAttemptedAt: string | null;
  expiresAt: string | null;
  revokedAt: string | null;
  consumedAt: string | null;
  status: "NOT_INVITED" | "ACTIVE_PENDING" | "ACTIVE_SENT" | "ACTIVE_FAILED" | "ACTIVATED" | "EXPIRED" | "REVOKED" | string;
};

export type ValidatedCustomerInvitation = {
  email: string;
  expiresAt: string;
  tenantSlug: string;
  tenantName: string;
  customerName: string;
};

export type CustomerPortalLinkedTenant = {
  tenantId: string;
  tenantSlug: string;
  businessName: string;
  customerId: string;
};

export type CustomerPortalAuthAccount = {
  id: string;
  email: string;
  fullName: string;
};

export type CustomerPortalAuthResponse = {
  sessionToken: string;
  account: CustomerPortalAuthAccount;
  linkedTenants: CustomerPortalLinkedTenant[];
};

export type CustomerPortalForgotPasswordResponse = {
  ok: boolean;
  deliveryStatus: string;
  deliveryError: string | null;
  message: string;
};

export async function requestCustomerPortalJson<T>(
  path: string,
  options: CustomerPortalClientOptions & { method?: "GET" | "POST" | "PATCH" | "PUT" | "DELETE"; body?: unknown } = {},
): Promise<T> {
  const baseUrl = normalizedBaseUrl(options.baseUrl);
  const hasBody = options.body !== undefined;
  const requireToken = options.requireToken ?? true;
  const token = options.customerToken?.trim() ?? "";
  if (requireToken && !token) {
    throw new KovianApiError("Sessão do portal do cliente ausente ou expirada. Faça login novamente.", 401);
  }
  const headers = new Headers({ Accept: "application/json" });
  if (token) {
    headers.set("X-Kovian-Customer-Token", token);
  }
  if (hasBody) {
    headers.set("Content-Type", "application/json");
  }
  const timeoutMs = options.timeoutMs ?? 20_000;
  const timeoutSignal = AbortSignal.timeout(timeoutMs);
  const signal = options.signal ? AbortSignal.any([options.signal, timeoutSignal]) : timeoutSignal;

  let response: Response;
  try {
    response = await fetch(`${baseUrl}${path}`, {
      method: options.method ?? "GET",
      headers,
      body: hasBody ? JSON.stringify(options.body) : undefined,
      signal,
      credentials: "omit",
      redirect: "error",
    });
  } catch (error) {
    if (error instanceof DOMException && error.name === "AbortError" && options.signal?.aborted) throw error;
    throw new KovianApiError("Não foi possível conectar à API do portal do cliente.", 0);
  }

  if (!response.ok) {
    let payload: ApiErrorPayload | null = null;
    const contentType = response.headers.get("content-type")?.toLowerCase() ?? "";
    if (contentType.includes("application/json") || contentType.includes("+json")) {
      try {
        const candidate: unknown = await response.json();
        if (isApiErrorPayload(candidate)) payload = candidate;
      } catch {
        // Keep status fallback
      }
    }
    const requestId = response.headers.get("x-request-id") ?? payload?.requestId ?? null;
    const message = payload?.message ?? (
      response.status === 401
        ? "Credenciais inválidas ou convite expirado."
        : response.status === 403
          ? "Acesso não autorizado ao portal do cliente."
          : response.status === 404
            ? "Convite ou recurso não encontrado."
            : response.status === 429
              ? "Muitas tentativas. Por favor, aguarde alguns minutos antes de tentar novamente."
              : `Falha na requisição ao portal (HTTP ${response.status}).`
    );
    throw new KovianApiError(message, response.status, requestId, payload?.code ?? null, payload?.fieldErrors ?? []);
  }

  if (response.status === 204) return undefined as T;
  return (await response.json()) as T;
}

export function getCustomerPortalInvitationStatus(
  tenantSlug: string,
  customerId: string,
  options: ApiClientOptions,
): Promise<CustomerPortalInvitationStatus> {
  if (!/^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i.test(customerId)) {
    throw new Error("Identificador de cliente inválido.");
  }
  return requestJson(tenantPath(tenantSlug, `/customers/${encodeURIComponent(customerId)}/portal-invitation-status`), options);
}

export function validateCustomerPortalInvitation(
  token: string,
  options: CustomerPortalClientOptions = {},
): Promise<ValidatedCustomerInvitation> {
  const clean = token.trim();
  if (!/^[A-Za-z0-9_-]{32,128}$/.test(clean)) throw new Error("Código de convite inválido.");
  return requestCustomerPortalJson(`/api/portal/invitations/validate?token=${encodeURIComponent(clean)}`, {
    ...options,
    requireToken: false,
  });
}

export function activateCustomerPortalInvitation(
  input: { token: string; fullName: string; password: string },
  options: CustomerPortalClientOptions = {},
): Promise<CustomerPortalAuthResponse> {
  const clean = input.token.trim();
  if (!/^[A-Za-z0-9_-]{32,128}$/.test(clean)) throw new Error("Código de convite inválido.");
  return requestCustomerPortalJson("/api/portal/invitations/activate", {
    ...options,
    method: "POST",
    body: {
      token: clean,
      fullName: input.fullName.trim(),
      password: input.password,
    },
    requireToken: false,
  });
}

export function loginCustomerPortal(
  input: { email: string; password: string },
  options: CustomerPortalClientOptions = {},
): Promise<CustomerPortalAuthResponse> {
  return requestCustomerPortalJson("/api/portal/auth/login", {
    ...options,
    method: "POST",
    body: {
      email: input.email.trim(),
      password: input.password,
    },
    requireToken: false,
  });
}

export function logoutCustomerPortal(options: CustomerPortalClientOptions): Promise<void> {
  return requestCustomerPortalJson("/api/portal/auth/logout", {
    ...options,
    method: "POST",
    requireToken: false,
  });
}

export function getCustomerPortalAuthMe(options: CustomerPortalClientOptions): Promise<CustomerPortalAuthResponse> {
  return requestCustomerPortalJson("/api/portal/auth/me", options);
}

export function changeCustomerPortalPassword(
  input: { currentPassword: string; newPassword: string },
  options: CustomerPortalClientOptions,
): Promise<void> {
  return requestCustomerPortalJson("/api/portal/auth/change-password", {
    ...options,
    method: "POST",
    body: input,
  });
}

export function forgotCustomerPortalPassword(
  input: { email: string },
  options: CustomerPortalClientOptions = {},
): Promise<CustomerPortalForgotPasswordResponse> {
  return requestCustomerPortalJson("/api/portal/auth/forgot-password", {
    ...options,
    method: "POST",
    body: { email: input.email.trim() },
    requireToken: false,
  });
}

export function resetCustomerPortalPassword(
  input: { token: string; newPassword: string },
  options: CustomerPortalClientOptions = {},
): Promise<void> {
  return requestCustomerPortalJson("/api/portal/auth/reset-password", {
    ...options,
    method: "POST",
    body: input,
    requireToken: false,
  });
}

export function getCustomerPortalMeBySession(
  tenantSlug: string,
  options: CustomerPortalClientOptions,
): Promise<CustomerPortalProfile> {
  return requestCustomerPortalJson(customerPortalPath(tenantSlug, "me"), options);
}

export function listCustomerPortalBookingsBySession(
  tenantSlug: string,
  options: CustomerPortalClientOptions,
): Promise<CustomerPortalBooking[]> {
  return requestCustomerPortalJson(customerPortalPath(tenantSlug, "bookings"), options);
}

export function listCustomerPortalCreditsBySession(
  tenantSlug: string,
  options: CustomerPortalClientOptions,
): Promise<CustomerPortalCreditLedger> {
  return requestCustomerPortalJson(customerPortalPath(tenantSlug, "makeup-credits"), options);
}

export function listCustomerPortalPaymentsBySession(
  tenantSlug: string,
  options: CustomerPortalClientOptions,
): Promise<CustomerPortalPayment[]> {
  return requestCustomerPortalJson(customerPortalPath(tenantSlug, "payments"), options);
}

export type CustomerPortalServiceItem = {
  id: string;
  name: string;
  description: string;
  durationMinutes: number;
  price: number;
  currency: string;
};

export function listCustomerPortalServices(
  tenantSlug: string,
  options: CustomerPortalClientOptions,
): Promise<CustomerPortalServiceItem[]> {
  return requestCustomerPortalJson(`/api/portal/${encodeURIComponent(tenantSlug)}/services`, options);
}

export function requestCustomerPortalBooking(
  tenantSlug: string,
  input: { serviceId: string; startsAt: string; notes?: string },
  options: CustomerPortalClientOptions,
): Promise<CustomerPortalBooking> {
  return requestCustomerPortalJson(`/api/portal/${encodeURIComponent(tenantSlug)}/bookings`, {
    ...options,
    method: "POST",
    body: input,
  });
}

export type MfitWorkoutPrescriptionDraft = {
  set_count: number;
  repetitions: string;
  rest_seconds?: number;
  notes?: string;
};

export type MfitWorkoutExerciseDraft = {
  exercise_name: string;
  prescriptions: MfitWorkoutPrescriptionDraft[];
  combination_key?: string;
  notes?: string;
};

export type MfitWorkoutSessionDraft = {
  name: string;
  day: number | string;
  circuit: boolean;
  exercises: MfitWorkoutExerciseDraft[];
};

export type MfitWorkoutPlanDraft = {
  name: string;
  goal: "hypertrophy" | "fat_reduction" | "fat_reduction_and_hypertrophy" | "definition" | "conditioning" | "quality_of_life";
  difficulty: "beginner" | "intermediate" | "advanced" | "adaptation";
  schedule_type: "weekday" | "numeric";
  start_date: string;
  duration_weeks?: number;
  end_date?: string;
  sessions: MfitWorkoutSessionDraft[];
  [key: string]: unknown;
};

export type MfitWorkoutDraft = {
  id: string;
  customerId: string;
  name: string;
  workflowState: "DRAFT" | "VALIDATED" | "PREVIEWED" | "AWAITING_APPROVAL" | "CONFIRMING" | "SUCCEEDED" | "NEEDS_CLARIFICATION" | "PREVIEW_EXPIRED" | "REJECTED" | "FAILED" | "RECONCILIATION_REQUIRED" | "CANCELLED";
  workoutPlan: MfitWorkoutPlanDraft;
  revision: number;
  contentSha256: string | null;
  createdAt: string;
  updatedAt: string;
};

export function listMfitWorkoutDrafts(
  tenantSlug: string,
  options: ApiClientOptions,
  limit = 50,
  offset = 0,
): Promise<MfitWorkoutDraft[]> {
  if (!Number.isInteger(limit) || limit < 1 || limit > 100) throw new Error("Draft limit must be between 1 and 100.");
  if (!Number.isInteger(offset) || offset < 0 || offset > 10_000) throw new Error("Draft offset must be between 0 and 10000.");
  return requestJson(tenantPath(tenantSlug, `/trainer/mfit/workouts/drafts?limit=${limit}&offset=${offset}`), options);
}

export function createMfitWorkoutDraft(
  tenantSlug: string,
  input: { customerId: string; name: string; workoutPlan: MfitWorkoutPlanDraft },
  options: ApiClientOptions,
): Promise<MfitWorkoutDraft> {
  return requestJson(tenantPath(tenantSlug, "/trainer/mfit/workouts/drafts"), {
    ...options, method: "POST", body: input,
  });
}

export function validateMfitWorkoutDraft(
  tenantSlug: string,
  draftId: string,
  expectedRevision: number,
  options: ApiClientOptions,
): Promise<MfitWorkoutDraft> {
  const query = new URLSearchParams({ expectedRevision: String(expectedRevision) });
  return requestJson(tenantPath(tenantSlug, `/trainer/mfit/workouts/drafts/${encodeURIComponent(draftId)}/validate?${query}`), {
    ...options, method: "POST",
  });
}

export type TrainerMfitCapability = {
  key: string;
  area: string;
  description: string;
  readOnly: boolean;
  requiresPreview: boolean;
  requiresHumanApproval: boolean;
  requiresIdempotency: boolean;
  requiresAudit: boolean;
  requiresReconciliation: boolean;
  retryPolicy: "BOUNDED_READ_RETRY" | "RECONCILE_BEFORE_RETRY";
  availabilityStatus: "DOCUMENTED_NOT_CONNECTED" | "AVAILABLE" | "UNAVAILABLE";
  schemaStatus: "UNVERIFIED" | "VALIDATED";
};

export type TrainerModuleOverview = {
  moduleKey: "trainer-ruan";
  moduleName: string;
  moduleStatus: "FOUNDATION_AVAILABLE";
  workspaceSlug: string;
  fitnessFederation: {
    status: "DOCUMENTED_IMPLEMENTED_RUNTIME_UNVERIFIED";
    tool: "fitness.get_student_context";
    accessMode: "READ_ONLY";
    studentScope: "EXPLICIT_STUDENT_UUID_REQUIRED";
    domainOwner: "kovian-fitness";
    message: string;
  };
  koviAi: {
    connectionStatus: "NOT_CONNECTED" | "CONNECTED" | "ERROR";
    agentCatalogStatus: "DRAFT_PR" | "AVAILABLE" | "UNAVAILABLE";
    agentCount: number;
    reviewUrl: string;
    message: string;
  };
  mfit: {
    connectionStatus: "NOT_CONNECTED" | "CONNECTED" | "ERROR";
    transport: "MCP_UNVERIFIED_TRANSPORT";
    endpointHost: string;
    adapterStatus: string;
    message: string;
  };
  capabilities: TrainerMfitCapability[];
};

/**
 * Returns the audited MFIT capability catalog for the authenticated workspace.
 * This endpoint is informational and does not invoke the external MFIT MCP.
 */
export function getTrainerModuleOverview(
  tenantSlug: string,
  options: ApiClientOptions,
): Promise<TrainerModuleOverview> {
  return requestJson(tenantPath(tenantSlug, "/trainer/overview"), options);
}
