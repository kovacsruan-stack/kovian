package com.dev.quikkkk.modules.calendar.dto;

import com.dev.quikkkk.modules.calendar.enums.CalendarProvider;

import java.time.LocalDateTime;

public final class CalendarIntegrationResponse {
    private final String id;
    private final CalendarProvider provider;
    private final boolean enabled;
    private final String accountEmail;
    private final LocalDateTime lastSyncedAt;

    private CalendarIntegrationResponse(Builder builder) {
        this.id = builder.id;
        this.provider = builder.provider;
        this.enabled = builder.enabled;
        this.accountEmail = builder.accountEmail;
        this.lastSyncedAt = builder.lastSyncedAt;
    }

    public String getId() { return id; }
    public CalendarProvider getProvider() { return provider; }
    public boolean isEnabled() { return enabled; }
    public String getAccountEmail() { return accountEmail; }
    public LocalDateTime getLastSyncedAt() { return lastSyncedAt; }

    public static Builder builder() { return new Builder(); }
    public static final class Builder {
        private String id;
        private CalendarProvider provider;
        private boolean enabled;
        private String accountEmail;
        private LocalDateTime lastSyncedAt;
        public Builder id(String value) { this.id = value; return this; }
        public Builder provider(CalendarProvider value) { this.provider = value; return this; }
        public Builder enabled(boolean value) { this.enabled = value; return this; }
        public Builder accountEmail(String value) { this.accountEmail = value; return this; }
        public Builder lastSyncedAt(LocalDateTime value) { this.lastSyncedAt = value; return this; }
        public CalendarIntegrationResponse build() { return new CalendarIntegrationResponse(this); }
    }
}
