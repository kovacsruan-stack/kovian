package com.dev.quikkkk.modules.workout.scheduler;

import com.dev.quikkkk.modules.workout.service.IWorkoutExecutionSessionService;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class WorkoutExecutionRecoveryScheduler {
    private final IWorkoutExecutionSessionService service;
    private final MeterRegistry meters;

    @Value("${app.workout.execution-active-stale-minutes:180}")
    private long activeStaleMinutes;

    @Value("${app.workout.execution-paused-stale-minutes:1440}")
    private long pausedStaleMinutes;

    @Scheduled(fixedDelayString = "${app.workout.execution-recovery-ms:900000}")
    public void recoverStaleExecutions() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime activeCutoff = now.minusMinutes(activeStaleMinutes);
        LocalDateTime pausedCutoff = now.minusMinutes(pausedStaleMinutes);

        int recovered = service.recoverStaleExecutions(activeCutoff, pausedCutoff);
        if (recovered > 0) {
            meters.counter("teamrk.workout.execution", "operation", "recovered").increment(recovered);
            log.info("Stale workout executions recovered: {}", recovered);
        }
    }

}
