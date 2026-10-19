export const CUSTOMER_PORTAL_SESSION_KEY = "kovian:customer-portal-session";

export type StoredCustomerSession = {
  token: string;
  expiresAt: string;
  customer: {
    id: string;
    email: string;
    fullName: string;
  };
  linkedTenants: Array<{
    tenantId: string;
    tenantSlug: string;
    tenantName: string;
    customerId: string;
    fullName: string;
  }>;
};

export function readStoredCustomerSession(): StoredCustomerSession | null {
  try {
    const raw = window.sessionStorage.getItem(CUSTOMER_PORTAL_SESSION_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as Partial<StoredCustomerSession>;
    if (!parsed?.token || !parsed?.customer?.id || !Array.isArray(parsed?.linkedTenants)) {
      window.sessionStorage.removeItem(CUSTOMER_PORTAL_SESSION_KEY);
      return null;
    }
    return parsed as StoredCustomerSession;
  } catch {
    return null;
  }
}

export function saveCustomerSession(session: StoredCustomerSession): void {
  try {
    window.sessionStorage.setItem(CUSTOMER_PORTAL_SESSION_KEY, JSON.stringify(session));
  } catch {
    // Session storage may be restricted in some browser contexts.
  }
}

export function clearCustomerSession(): void {
  try {
    window.sessionStorage.removeItem(CUSTOMER_PORTAL_SESSION_KEY);
  } catch {
    // Storage cleanup
  }
}
