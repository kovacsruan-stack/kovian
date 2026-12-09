package com.dev.quikkkk.modules.workout.mapper;

import com.dev.quikkkk.modules.user.dto.response.TrainerShortResponse;
import com.dev.quikkkk.modules.user.entity.TrainerProfile;
import com.dev.quikkkk.modules.workout.dto.request.CreateTrainingSessionRequest;
import com.dev.quikkkk.modules.workout.dto.request.UpdateTrainingSessionRequest;
import com.dev.quikkkk.modules.workout.dto.response.TrainingSessionResponse;
import com.dev.quikkkk.modules.workout.entity.TrainingSession;
import com.dev.quikkkk.modules.workout.enums.TrainingStatus;
import org.springframework.stereotype.Service;

@Service
public class TrainingSessionMapper {
    public TrainingSession toEntity(CreateTrainingSessionRequest request, TrainerProfile trainer) {
        return TrainingSession.builder()
                .type(request.getType())
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .maxParticipants(request.getMaxParticipants())
                .status(TrainingStatus.SCHEDULED)
                .trainer(trainer)
                .createdBy(trainer.getId())
                .build();
    }

    public TrainingSessionResponse toResponse(TrainingSession session) {
        return TrainingSessionResponse.builder()
                .id(session.getId())
                .type(session.getType())
                .status(session.getStatus())
                .startTime(session.getStartTime())
                .endTime(session.getEndTime())
                .maxParticipants(session.getMaxParticipants())
                .currentParticipants(session.getClients() == null ? 0 : session.getClients().size())
                .classId(session.getTrainingClass() == null ? null : session.getTrainingClass().getId())
                .className(session.getTrainingClass() == null ? null : session.getTrainingClass().getName())
                .trainer(TrainerShortResponse.builder()
                        .trainerId(session.getTrainer().getId())
                        .firstname(session.getTrainer().getFirstname())
                        .lastname(session.getTrainer().getLastname())
                        .build())
                .build();
    }

    public void updateSession(TrainingSession session, UpdateTrainingSessionRequest request) {
        if (request.getStartTime() != null) session.setStartTime(request.getStartTime());
        if (request.getEndTime() != null) session.setEndTime(request.getEndTime());
        if (request.getMaxParticipants() != null) session.setMaxParticipants(request.getMaxParticipants());
        session.setLastModifiedBy(session.getTrainer().getId());
    }
}
