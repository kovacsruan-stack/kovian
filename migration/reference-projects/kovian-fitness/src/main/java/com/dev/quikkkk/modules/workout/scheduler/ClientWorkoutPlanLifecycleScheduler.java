package com.dev.quikkkk.modules.workout.scheduler;

import com.dev.quikkkk.modules.workout.entity.ClientWorkoutPlan;
import com.dev.quikkkk.modules.workout.enums.ClientWorkoutStatus;
import com.dev.quikkkk.modules.workout.repository.IClientWorkoutPlanRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class ClientWorkoutPlanLifecycleScheduler {

    private final IClientWorkoutPlanRepository assignmentRepository;

    /**
     * Keeps the program queue operational without deleting or replacing history.
     *
     * ASSIGNED assignments become IN_PROGRESS when their scheduled start arrives.
     * Active assignments become COMPLETED when their explicit end date arrives,
     * or when the plan duration elapses and no explicit end date was stored.
     */
    @Scheduled(cron = "0 */15 * * * *")
    @Transactional
    public void reconcileAssignmentLifecycles() {
        LocalDateTime now = LocalDateTime.now();
        List<ClientWorkoutPlan> assignments = assignmentRepository.findByStatusIn(
                List.of(ClientWorkoutStatus.ASSIGNED, ClientWorkoutStatus.IN_PROGRESS));

        int started = 0;
        int expired = 0;

        for (ClientWorkoutPlan assignment : assignments) {
            LocalDateTime start = assignment.getStartDate();
            if (start == null || start.isAfter(now)) {
                continue;
            }

            LocalDateTime lifecycleEnd = resolveLifecycleEnd(assignment, start);
            if (lifecycleEnd != null && !lifecycleEnd.isAfter(now)) {
                assignment.expire(lifecycleEnd);
                expired++;
                continue;
            }

            if (assignment.getStatus() == ClientWorkoutStatus.ASSIGNED) {
                assignment.setStatus(ClientWorkoutStatus.IN_PROGRESS);
                started++;
            }
        }

        if (started > 0 || expired > 0) {
            log.info("Workout assignment lifecycle reconciled: started={}, expired={}", started, expired);
        }
    }

    private LocalDateTime resolveLifecycleEnd(ClientWorkoutPlan assignment, LocalDateTime start) {
        if (assignment.getEndDate() != null) {
            return assignment.getEndDate();
        }

        Integer durationWeeks = assignment.getWorkoutPlan().getDurationWeeks();
        if (durationWeeks == null || durationWeeks < 1) {
            return null;
        }

        return start.plusWeeks(durationWeeks);
    }
}
