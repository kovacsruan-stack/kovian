package com.dev.quikkkk.modules.ai.dto;

import java.util.List;

public record Student360IntelligenceResponse(
        String clientId,
        Summary summary,
        List<Signal> signals,
        List<String> dataSources
) {
    public record Summary(
            String operationalStatus,
            int signalCount,
            int criticalSignals,
            int highSignals,
            double adherencePercent,
            boolean activePlan,
            int currentStreakDays,
            boolean humanReviewRequired
    ) {}

    public record Signal(
            String code,
            String priority,
            String title,
            String reason,
            String recommendedAction,
            String source
    ) {}
}
