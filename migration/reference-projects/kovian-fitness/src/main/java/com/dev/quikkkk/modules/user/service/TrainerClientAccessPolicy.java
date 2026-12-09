package com.dev.quikkkk.modules.user.service;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.workout.repository.ITrainingSessionRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class TrainerClientAccessPolicy {

    private final ITrainingSessionRepository trainingSessionRepository;

    public TrainerClientAccessPolicy(ITrainingSessionRepository trainingSessionRepository) {
        this.trainingSessionRepository = trainingSessionRepository;
    }

    public boolean hasAccess(UserPrincipal principal, String clientId) {
        if (principal == null) return false;
        if (principal.roles().contains("ADMIN")) return true;
        if (!principal.roles().contains("TRAINER")) return false;
        return hasOperationalAccess(principal.id(), clientId);
    }

    @Transactional(readOnly = true)
    public boolean hasOperationalAccess(String trainerUserId, String clientId) {
        return trainerUserId != null && clientId != null
                && trainingSessionRepository.existsSessionWithTrainerUserAndClient(trainerUserId, clientId);
    }
}
