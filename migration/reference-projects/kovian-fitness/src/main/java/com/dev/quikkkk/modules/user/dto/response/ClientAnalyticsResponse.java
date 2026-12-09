package com.dev.quikkkk.modules.user.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public class ClientAnalyticsResponse {
    private String clientId;
    private String fullName;
    private long totalVisits;
    private long missedSessions;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastVisit;

    public ClientAnalyticsResponse() {}

    public ClientAnalyticsResponse(String clientId, String fullName, long totalVisits, long missedSessions, LocalDateTime lastVisit) {
        this.clientId = clientId;
        this.fullName = fullName;
        this.totalVisits = totalVisits;
        this.missedSessions = missedSessions;
        this.lastVisit = lastVisit;
    }

    public String getClientId() { return clientId; }
    public String getFullName() { return fullName; }
    public long getTotalVisits() { return totalVisits; }
    public long getMissedSessions() { return missedSessions; }
    public LocalDateTime getLastVisit() { return lastVisit; }
    public void setClientId(String clientId) { this.clientId = clientId; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public void setTotalVisits(long totalVisits) { this.totalVisits = totalVisits; }
    public void setMissedSessions(long missedSessions) { this.missedSessions = missedSessions; }
    public void setLastVisit(LocalDateTime lastVisit) { this.lastVisit = lastVisit; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private String clientId;
        private String fullName;
        private long totalVisits;
        private long missedSessions;
        private LocalDateTime lastVisit;
        public Builder clientId(String v) { clientId = v; return this; }
        public Builder fullName(String v) { fullName = v; return this; }
        public Builder totalVisits(long v) { totalVisits = v; return this; }
        public Builder missedSessions(long v) { missedSessions = v; return this; }
        public Builder lastVisit(LocalDateTime v) { lastVisit = v; return this; }
        public ClientAnalyticsResponse build() { return new ClientAnalyticsResponse(clientId, fullName, totalVisits, missedSessions, lastVisit); }
    }
}
