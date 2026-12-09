package com.dev.quikkkk.modules.ai;

import java.util.Objects;

/** Fail-closed policy for KOVI access to Fitness domain facts. */
public final class KoviIntelligencePolicy {
    private KoviIntelligencePolicy() {}
    public static boolean allowsRead(String permission, String tenantId, String requestedTenantId) {
        return "fitness.read".equals(permission) && validTenant(tenantId) && Objects.equals(tenantId, requestedTenantId);
    }
    public static boolean allowsMutation(String permission) { return false; }
    private static boolean validTenant(String tenantId) { return tenantId != null && !tenantId.isBlank() && tenantId.length() <= 128; }
}