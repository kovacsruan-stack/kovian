package com.dev.quikkkk.modules.ai;

import java.time.OffsetDateTime;

public final class FitnessNotificationPolicy {
    public boolean allows(String tenantId, String title, String body, boolean critical, OffsetDateTime now) {
        if (tenantId == null || tenantId.isBlank() || title == null || title.isBlank() || body == null || body.isBlank()) return false;
        if (title.length() > 200 || body.length() > 4000) return false;
        if (critical) return true;
        int hour = now.getHour();
        return hour >= 7 && hour < 21;
    }
}
