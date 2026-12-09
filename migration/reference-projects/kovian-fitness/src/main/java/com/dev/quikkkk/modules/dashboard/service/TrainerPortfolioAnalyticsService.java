package com.dev.quikkkk.modules.dashboard.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.dashboard.dto.TrainerPortfolioAnalyticsResponse;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.entity.TrainerProfile;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import com.dev.quikkkk.modules.user.repository.ITrainerProfileRepository;
import com.dev.quikkkk.modules.workout.entity.ClientWorkoutPlan;
import com.dev.quikkkk.modules.workout.repository.IClientWorkoutPlanRepository;
import com.dev.quikkkk.modules.workout.repository.IAttendanceRepository;
import com.dev.quikkkk.modules.workout.repository.ITrainingSessionRepository;
import com.dev.quikkkk.modules.workout.service.AdherenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

import static com.dev.quikkkk.core.enums.ErrorCode.TRAINER_PROFILE_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class TrainerPortfolioAnalyticsService {
    private final ITrainerProfileRepository trainers;
    private final IClientProfileRepository clients;
    private final IClientWorkoutPlanRepository plans;
    private final IAttendanceRepository attendance;
    private final ITrainingSessionRepository sessions;
    private final AdherenceService adherence;

    @Transactional(readOnly = true)
    public TrainerPortfolioAnalyticsResponse get(int days) {
        TrainerProfile trainer = trainers.findTrainerProfileByUserId(SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new BusinessException(TRAINER_PROFILE_NOT_FOUND));

        int window = Math.min(Math.max(days, 7), 90);
        List<String> ids = clients.findActiveIdsByTrainerUserId(SecurityUtils.getCurrentUserId());

        List<TrainerPortfolioAnalyticsResponse.ClientOperationalMetric> metrics = ids.stream()
                .map(id -> buildMetric(id, window))
                .sorted(Comparator.comparing(
                        TrainerPortfolioAnalyticsResponse.ClientOperationalMetric::operationalStatus))
                .toList();

        double averageAdherence = metrics.stream()
                .mapToDouble(TrainerPortfolioAnalyticsResponse.ClientOperationalMetric::adherencePercent)
                .average()
                .orElse(0);

        long completedSessions = sessions.countCompletedSessionsByTrainer(trainer.getId());
        long totalVisits = metrics.stream()
                .mapToLong(TrainerPortfolioAnalyticsResponse.ClientOperationalMetric::totalVisits)
                .sum();

        return new TrainerPortfolioAnalyticsResponse(
                trainer.getId(),
                metrics.size(),
                (int) metrics.stream().filter(TrainerPortfolioAnalyticsResponse.ClientOperationalMetric::activePlan).count(),
                (int) metrics.stream().filter(m -> "AT_RISK".equals(m.operationalStatus())).count(),
                round(averageAdherence),
                completedSessions,
                totalVisits,
                metrics
        );
    }

    private TrainerPortfolioAnalyticsResponse.ClientOperationalMetric buildMetric(String clientId, int days) {
        ClientProfile client = clients.findWithUserById(clientId).orElse(null);
        if (client == null) {
            return new TrainerPortfolioAnalyticsResponse.ClientOperationalMetric(
                    clientId, "Aluno", false, null, 0, 0, 0, 0, 0, null, "AT_RISK");
        }

        AdherenceService.AdherenceResponse a = adherence.get(clientId, days);
        List<ClientWorkoutPlan> activePlans = plans.findByClientIdAndActiveTrue(clientId);
        ClientWorkoutPlan active = activePlans.stream().findFirst().orElse(null);

        long totalVisits = attendance.countTotalVisitsByClient(clientId);
        long planned = sessions.countPlannedSessionsByClient(clientId);
        long missed = Math.max(planned - attendance.countAttendedSessionsByClient(clientId), 0);

        String status = resolveStatus(a.adherencePercent(), a.currentStreakDays(), active != null);

        return new TrainerPortfolioAnalyticsResponse.ClientOperationalMetric(
                clientId,
                client.getFirstname() + " " + client.getLastname(),
                active != null,
                active == null || active.getWorkoutPlan() == null ? null : active.getWorkoutPlan().getName(),
                a.adherencePercent(),
                a.currentStreakDays(),
                a.bestStreakDays(),
                totalVisits,
                missed,
                attendance.findLastVisitByClient(clientId),
                status
        );
    }

    private String resolveStatus(double adherence, int streak, boolean activePlan) {
        if (!activePlan || adherence < 50 || streak == 0) return "AT_RISK";
        if (adherence < 75) return "ATTENTION";
        return "ON_TRACK";
    }

    private double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
