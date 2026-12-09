package com.dev.quikkkk.modules.dashboard.dto;

import java.math.BigDecimal;
import java.util.List;

public class DashboardAnalyticsResponse {
    private Integer activeClients;
    private Integer activeMemberships;
    private BigDecimal revenue;
    private Integer todayCheckIns;
    private List<PopularSessionResponse> popularSessions;

    public DashboardAnalyticsResponse() {}
    public DashboardAnalyticsResponse(Integer activeClients, Integer activeMemberships, BigDecimal revenue, Integer todayCheckIns, List<PopularSessionResponse> popularSessions) {
        this.activeClients = activeClients; this.activeMemberships = activeMemberships; this.revenue = revenue; this.todayCheckIns = todayCheckIns; this.popularSessions = popularSessions;
    }
    public Integer getActiveClients() { return activeClients; }
    public void setActiveClients(Integer value) { activeClients = value; }
    public Integer getActiveMemberships() { return activeMemberships; }
    public void setActiveMemberships(Integer value) { activeMemberships = value; }
    public BigDecimal getRevenue() { return revenue; }
    public void setRevenue(BigDecimal value) { revenue = value; }
    public Integer getTodayCheckIns() { return todayCheckIns; }
    public void setTodayCheckIns(Integer value) { todayCheckIns = value; }
    public List<PopularSessionResponse> getPopularSessions() { return popularSessions; }
    public void setPopularSessions(List<PopularSessionResponse> value) { popularSessions = value; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private Integer activeClients; private Integer activeMemberships; private BigDecimal revenue; private Integer todayCheckIns; private List<PopularSessionResponse> popularSessions;
        public Builder activeClients(Integer v) { activeClients = v; return this; }
        public Builder activeMemberships(Integer v) { activeMemberships = v; return this; }
        public Builder revenue(BigDecimal v) { revenue = v; return this; }
        public Builder todayCheckIns(Integer v) { todayCheckIns = v; return this; }
        public Builder popularSessions(List<PopularSessionResponse> v) { popularSessions = v; return this; }
        public DashboardAnalyticsResponse build() { return new DashboardAnalyticsResponse(activeClients, activeMemberships, revenue, todayCheckIns, popularSessions); }
    }
}
