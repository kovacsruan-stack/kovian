import type { PlatformAdminSessionResponse } from "./api";

export const PLATFORM_ADMIN_SESSION_STORAGE_KEY = "kovian:platform-admin-session";
export const PRIMARY_PLATFORM_ADMIN_EMAIL = "kovacsruan@gmail.com";
export const AUTHORIZED_PLATFORM_ADMIN_EMAILS = [PRIMARY_PLATFORM_ADMIN_EMAIL] as const;

export function isAuthorizedPlatformAdminEmail(email: string | null | undefined): boolean {
  if (!email) return false;
  const normalized = email.trim().toLowerCase();
  return (AUTHORIZED_PLATFORM_ADMIN_EMAILS as readonly string[]).includes(normalized);
}

export function readStoredPlatformAdminSession(): PlatformAdminSessionResponse | null {
  try {
    const raw = window.sessionStorage.getItem(PLATFORM_ADMIN_SESSION_STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as Partial<PlatformAdminSessionResponse>;
    if (
      typeof parsed?.token !== "string" ||
      !parsed.token.trim() ||
      typeof parsed?.expiresAt !== "string" ||
      !parsed?.admin ||
      parsed.admin.role !== "PLATFORM_ADMIN"
    ) {
      window.sessionStorage.removeItem(PLATFORM_ADMIN_SESSION_STORAGE_KEY);
      return null;
    }
    if (Number.isFinite(Date.parse(parsed.expiresAt)) && Date.parse(parsed.expiresAt) <= Date.now()) {
      window.sessionStorage.removeItem(PLATFORM_ADMIN_SESSION_STORAGE_KEY);
      return null;
    }
    return parsed as PlatformAdminSessionResponse;
  } catch {
    return null;
  }
}

export const loadPlatformAdminSession = readStoredPlatformAdminSession;

export function savePlatformAdminSession(session: PlatformAdminSessionResponse): void {
  try {
    window.sessionStorage.setItem(PLATFORM_ADMIN_SESSION_STORAGE_KEY, JSON.stringify(session));
  } catch {
    // Session storage may be blocked in restricted contexts.
  }
}

export function clearPlatformAdminSession(): void {
  try {
    window.sessionStorage.removeItem(PLATFORM_ADMIN_SESSION_STORAGE_KEY);
  } catch {
    // Ignore storage cleanup errors.
  }
}
