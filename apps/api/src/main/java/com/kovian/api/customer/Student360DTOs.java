package com.kovian.api.customer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public final class Student360DTOs {

    private Student360DTOs() {}

    public enum SectionStatus {
        AVAILABLE,
        UNAVAILABLE,
        EMPTY
    }

    public record Student360View(
        String customerId,
        String tenantSlug,
        OffsetDateTime generatedAt,
        ProfileSection profile,
        SchedulingSection scheduling,
        TrainingSection training,
        AssessmentsSection assessments,
        NutritionSection nutrition,
        FinanceSection finance,
        CommunicationSection communication,
        AiSection ai,
        List<TimelineItem> timeline
    ) {}

    public record ProfileSection(
        SectionStatus status,
        String id,
        String fullName,
        String email,
        String phone,
        String statusLabel,
        String notes,
        OffsetDateTime enrolledAt,
        int guardiansCount,
        String trainingGoal,
        String experienceLevel
    ) {
        public static ProfileSection empty(String customerId) {
            return new ProfileSection(SectionStatus.EMPTY, customerId, "", null, null, "INACTIVE", null, null, 0, null, null);
        }
        public static ProfileSection unavailable(String customerId) {
            return new ProfileSection(SectionStatus.UNAVAILABLE, customerId, "", null, null, "UNAVAILABLE", null, null, 0, null, null);
        }
    }

    public record SchedulingSection(
        SectionStatus status,
        int monthlyClassTarget,
        int attendedThisMonth,
        int missedThisMonth,
        int makeupCreditsAvailable,
        List<UpcomingSessionItem> upcomingSessions,
        List<RecentAttendanceItem> recentAttendance
    ) {
        public static SchedulingSection empty() {
            return new SchedulingSection(SectionStatus.EMPTY, 0, 0, 0, 0, List.of(), List.of());
        }
        public static SchedulingSection unavailable() {
            return new SchedulingSection(SectionStatus.UNAVAILABLE, 0, 0, 0, 0, List.of(), List.of());
        }
    }

    public record UpcomingSessionItem(
        String sessionId,
        String title,
        OffsetDateTime startsAt,
        OffsetDateTime endsAt,
        String status
    ) {}

    public record RecentAttendanceItem(
        String enrollmentId,
        String sessionTitle,
        OffsetDateTime startsAt,
        String status,
        OffsetDateTime checkedInAt
    ) {}

    public record TrainingSection(
        SectionStatus status,
        String activePlanId,
        String planTitle,
        String splitCode,
        String mesocyclePhase,
        boolean humanConfirmed,
        OffsetDateTime confirmedAt,
        String coachInstructions,
        int totalSessionsCompleted,
        Double averageRpe,
        Double totalVolumeAccumulatedKg,
        OffsetDateTime lastSessionAt
    ) {
        public static TrainingSection empty() {
            return new TrainingSection(SectionStatus.EMPTY, null, null, null, null, false, null, null, 0, 0.0, 0.0, null);
        }
        public static TrainingSection unavailable() {
            return new TrainingSection(SectionStatus.UNAVAILABLE, null, null, null, null, false, null, null, 0, 0.0, 0.0, null);
        }
    }

    public record AssessmentsSection(
        SectionStatus status,
        boolean hasAnamnesis,
        String primaryObjective,
        String injuryHistory,
        String healthConditions,
        LocalDate lastAssessmentDate,
        BigDecimal currentWeightKg,
        BigDecimal heightCm,
        BigDecimal bmi,
        BigDecimal weightDeltaKg,
        BigDecimal abdomenCm,
        BigDecimal waistCm,
        BigDecimal hipCm,
        int totalAssessmentsCount,
        int totalCheckinsCount,
        LocalDate lastCheckinDate,
        Integer lastEnergyLevel,
        Boolean painReportedInLastCheckin,
        String lastReportedPainNotes
    ) {
        public static AssessmentsSection empty() {
            return new AssessmentsSection(SectionStatus.EMPTY, false, null, null, null, null, null, null, null, null, null, null, null, 0, 0, null, null, false, null);
        }
        public static AssessmentsSection unavailable() {
            return new AssessmentsSection(SectionStatus.UNAVAILABLE, false, null, null, null, null, null, null, null, null, null, null, null, 0, 0, null, null, false, null);
        }
    }

    public record NutritionSection(
        SectionStatus status,
        boolean hasProfile,
        String nutritionalObjective,
        String mealRoutine,
        List<String> foodPreferences,
        List<String> avoidedFoods,
        List<String> allergies,
        List<String> intolerances,
        List<String> restrictions,
        String activePlanId,
        String activePlanTitle,
        String planStatus,
        boolean nutritionistValidated,
        String nutritionistName,
        String nutritionistCrn,
        OffsetDateTime validatedAt
    ) {
        public static NutritionSection empty() {
            return new NutritionSection(SectionStatus.EMPTY, false, null, null, List.of(), List.of(), List.of(), List.of(), List.of(), null, null, null, false, null, null, null);
        }
        public static NutritionSection unavailable() {
            return new NutritionSection(SectionStatus.UNAVAILABLE, false, null, null, List.of(), List.of(), List.of(), List.of(), List.of(), null, null, null, false, null, null, null);
        }
    }

    public record FinanceSection(
        SectionStatus status,
        String financialStanding,
        String activeContractId,
        String contractStatus,
        BigDecimal priceAmount,
        String currency,
        String billingInterval,
        LocalDate contractStartsAt,
        LocalDate contractEndsAt,
        int openDocumentsCount,
        BigDecimal totalOutstandingAmount,
        LocalDate nextDueDate
    ) {
        public static FinanceSection empty() {
            return new FinanceSection(SectionStatus.EMPTY, "NO_CONTRACT", null, "NONE", BigDecimal.ZERO, "BRL", "MONTHLY", null, null, 0, BigDecimal.ZERO, null);
        }
        public static FinanceSection unavailable() {
            return new FinanceSection(SectionStatus.UNAVAILABLE, "UNAVAILABLE", null, "UNAVAILABLE", BigDecimal.ZERO, "BRL", "MONTHLY", null, null, 0, BigDecimal.ZERO, null);
        }
    }

    public record CommunicationSection(
        SectionStatus status,
        boolean whatsappConfigured,
        String conversationId,
        String contactPhone,
        int unreadCount,
        String lastMessageText,
        OffsetDateTime lastMessageAt,
        int pendingOutboxCount
    ) {
        public static CommunicationSection empty() {
            return new CommunicationSection(SectionStatus.EMPTY, false, null, null, 0, null, null, 0);
        }
        public static CommunicationSection unavailable() {
            return new CommunicationSection(SectionStatus.UNAVAILABLE, false, null, null, 0, null, null, 0);
        }
    }

    public record AiSection(
        SectionStatus status,
        String triagePriority,
        List<String> triageTags,
        int pendingRecommendationsCount,
        String latestRecommendationId,
        String problemOpportunity,
        String suggestion,
        String rationale,
        String expectedBenefit,
        String confidenceLevel,
        OffsetDateTime recommendationCreatedAt
    ) {
        public static AiSection empty() {
            return new AiSection(SectionStatus.EMPTY, "NORMAL", List.of(), 0, null, null, null, null, null, "MEDIUM", null);
        }
        public static AiSection unavailable() {
            return new AiSection(SectionStatus.UNAVAILABLE, "NORMAL", List.of(), 0, null, null, null, null, null, "MEDIUM", null);
        }
    }

    public record TimelineItem(
        String id,
        String category,
        String title,
        String description,
        OffsetDateTime occurredAt,
        String badgeVariant,
        String metadataJson
    ) {}
}
