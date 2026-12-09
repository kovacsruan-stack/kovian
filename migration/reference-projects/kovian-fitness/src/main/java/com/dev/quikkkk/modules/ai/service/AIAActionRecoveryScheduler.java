package com.dev.quikkkk.modules.ai.service;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AIAActionRecoveryScheduler {
    private static final long EXECUTION_TIMEOUT_MINUTES = 15L;

    private final AIAActionFailureService failureService;
    private final MeterRegistry meters;

    public AIAActionRecoveryScheduler(
        AIAActionFailureService failureService,
        MeterRegistry meters
    ) {
        this.failureService = failureService;
        this.meters = meters;
    }

    @Scheduled(fixedDelayString = "${kovi.ai.action-recovery-interval-ms:300000}")
    public void recoverStaleExecutions() {
        int recovered = failureService.recoverStaleExecutingActions(EXECUTION_TIMEOUT_MINUTES);
        if (recovered > 0) {
            meters.counter(
                "teamrk.ai.action.recovery",
                "result", "recovered"
            ).increment(recovered);
        }
    }
}
