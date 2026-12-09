package com.dev.quikkkk.modules.workout.mapper;

import com.dev.quikkkk.modules.workout.dto.request.LogWorkoutRequest;
import com.dev.quikkkk.modules.workout.dto.request.UpdateLogWorkoutRequest;
import com.dev.quikkkk.modules.workout.dto.response.ExerciseShortResponse;
import com.dev.quikkkk.modules.workout.dto.response.MovementEvidenceResponse;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutLogResponse;
import com.dev.quikkkk.modules.workout.entity.ClientWorkoutPlan;
import com.dev.quikkkk.modules.workout.entity.Exercise;
import com.dev.quikkkk.modules.workout.entity.WorkoutLog;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlanExercise;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class WorkoutLogMapper {
    public WorkoutLog toEntity(LogWorkoutRequest request, Exercise exercise, ClientWorkoutPlan activeWorkoutPlan, WorkoutPlanExercise workoutPlanExercise, String userId) {
        return WorkoutLog.builder()
                .exercise(exercise)
                .clientWorkoutPlan(activeWorkoutPlan)
                .workoutPlanExercise(workoutPlanExercise)
                .setsCompleted(request.getSetsCompleted())
                .repsCompleted(request.getRepsCompleted())
                .weightUsed(request.getWeightUsed())
                .durationSeconds(request.getDurationSeconds())
                .difficultyRating(request.getDifficultRating())
                .notes(request.getNotes() != null ? request.getNotes() : null)
                .workoutDate(LocalDateTime.now())
                .createdBy(userId)
                .build();
    }

    public WorkoutLogResponse toResponse(WorkoutLog workoutLog) {
        return WorkoutLogResponse.builder()
.id(workoutLog.getId())
                .workoutPlanExerciseId(workoutLog.getWorkoutPlanExercise() == null ? null : workoutLog.getWorkoutPlanExercise().getId())
                .exercise(ExerciseShortResponse.builder()
                        .exerciseId(workoutLog.getExercise().getId())
                        .name(workoutLog.getExercise().getName())
                        .category(workoutLog.getExercise().getCategory())
                        .primaryMuscleGroup(workoutLog.getExercise().getPrimaryMuscleGroup())
                        .imageUrl(workoutLog.getExercise().getImageUrl())
                        .build())
                .workoutDate(workoutLog.getWorkoutDate())
                .setsCompleted(workoutLog.getSetsCompleted())
                .repsCompleted(workoutLog.getRepsCompleted())
                .weightUsed(workoutLog.getWeightUsed())
                .durationSeconds(workoutLog.getDurationSeconds())
                .difficultyRating(workoutLog.getDifficultyRating())
                .notes(workoutLog.getNotes())
                .movementEvidence(workoutLog.getMovementEvidence() == null ? null : MovementEvidenceResponse.builder()
                        .id(workoutLog.getMovementEvidence().getId())
                        .workoutLogId(workoutLog.getId())
                        .exerciseId(workoutLog.getMovementEvidence().getExercise().getId())
                        .schemaVersion(workoutLog.getMovementEvidence().getSchemaVersion())
                        .capturedAt(workoutLog.getMovementEvidence().getCapturedAt())
                        .repetitions(workoutLog.getMovementEvidence().getRepetitions())
                        .romDegrees(workoutLog.getMovementEvidence().getRomDegrees())
                        .averageRepDurationMs(workoutLog.getMovementEvidence().getAverageRepDurationMs())
                        .tempoConcentricMs(workoutLog.getMovementEvidence().getTempoConcentricMs())
                        .tempoEccentricMs(workoutLog.getMovementEvidence().getTempoEccentricMs())
                        .asymmetryPercent(workoutLog.getMovementEvidence().getAsymmetryPercent())
                        .confidence(workoutLog.getMovementEvidence().getConfidence())
                        .sampleCount(workoutLog.getMovementEvidence().getSampleCount())
                        .validSampleRatio(workoutLog.getMovementEvidence().getValidSampleRatio())
                        .quality(workoutLog.getMovementEvidence().getQuality())
                        .source(workoutLog.getMovementEvidence().getSource())
                        .rawVideoPersisted(workoutLog.getMovementEvidence().isRawVideoPersisted())
                        .rawFramesPersisted(workoutLog.getMovementEvidence().isRawFramesPersisted())
                        .weekNumber(workoutLog.getMovementEvidence().getWeekNumber())
                        .sessionNumber(workoutLog.getMovementEvidence().getSessionNumber())
                        .build())
                .build();
    }

    public void update(UpdateLogWorkoutRequest request, WorkoutLog workoutLog, String userId) {
        if (request.getSetsCompleted() != null) workoutLog.setSetsCompleted(request.getSetsCompleted());
        if (request.getRepsCompleted() != null) workoutLog.setRepsCompleted(request.getRepsCompleted());
        if (request.getWeightUsed() != null) workoutLog.setWeightUsed(request.getWeightUsed());
        if (request.getDurationSeconds() != null) workoutLog.setDurationSeconds(request.getDurationSeconds());
        if (request.getDifficultRating() != null) workoutLog.setDifficultyRating(request.getDifficultRating());
        if (request.getNotes() != null) workoutLog.setNotes(request.getNotes());
        workoutLog.setLastModifiedBy(userId);
    }
}
