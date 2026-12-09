package com.dev.quikkkk.modules.dashboard.dto;

import java.time.LocalDateTime;
import java.util.List;

public record TrainerPortfolioAnalyticsResponse(
        String trainerId,
        int clientCount,
        int clientsWithActivePlan,
        int clientsAtRisk,
        double averageAdherencePercent,
        long completedSessions,
        long totalVisits,
        List<ClientOperationalMetric> clients
) {
    public record ClientOperationalMetric(
            String clientId,
            String fullName,
            boolean activePlan,
            String activePlanName,
            double adherencePercent,
            int currentStreakDays,
            int bestStreakDays,
            long totalVisits,
            long missedSessions,
            LocalDateTime lastVisit,
            String operationalStatus
    ) {}
}
