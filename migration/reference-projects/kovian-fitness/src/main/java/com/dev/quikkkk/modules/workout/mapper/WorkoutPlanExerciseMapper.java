package com.dev.quikkkk.modules.workout.mapper;

import com.dev.quikkkk.modules.workout.dto.request.AddExerciseToPlanRequest;
import com.dev.quikkkk.modules.workout.dto.request.UpdatePlanExerciseRequest;
import com.dev.quikkkk.modules.workout.dto.response.ExerciseShortResponse;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutPlanExerciseResponse;
import com.dev.quikkkk.modules.workout.entity.Exercise;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlan;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlanExercise;
import com.dev.quikkkk.modules.workout.enums.TrainingTechnique;
import org.springframework.stereotype.Service;

@Service
public class WorkoutPlanExerciseMapper {
    public WorkoutPlanExercise toEntity(AddExerciseToPlanRequest request, Exercise exercise, WorkoutPlan plan) {
        return WorkoutPlanExercise.builder().exercise(exercise).structureNode(null).dayNumber(request.getDayNumber()).orderIndex(request.getOrderIndex()).sets(request.getSets()!=null?request.getSets():3).reps(request.getReps()).minReps(request.getMinReps()).maxReps(request.getMaxReps()).durationSeconds(request.getDurationSeconds()!=null?request.getDurationSeconds():0).restSeconds(request.getRestSeconds()!=null?request.getRestSeconds():60).targetLoadKg(request.getTargetLoadKg()).targetRpe(request.getTargetRpe()).targetRir(request.getTargetRir()).progressionValue(request.getProgressionValue()).progressionStrategy(request.getProgressionStrategy()!=null?request.getProgressionStrategy():com.dev.quikkkk.modules.workout.enums.ProgressionStrategy.NONE).tempo(request.getTempo()).technique(request.getTechnique()!=null?request.getTechnique():TrainingTechnique.NONE).notes(request.getNotes()).createdBy(plan.getTrainer().getId()).workoutPlan(plan).build();
    }
    public WorkoutPlanExerciseResponse toResponse(WorkoutPlanExercise e) {
        return WorkoutPlanExerciseResponse.builder().id(e.getId()).exercise(ExerciseShortResponse.builder().exerciseId(e.getExercise().getId()).name(e.getExercise().getName()).category(e.getExercise().getCategory()).primaryMuscleGroup(e.getExercise().getPrimaryMuscleGroup()).imageUrl(e.getExercise().getImageUrl()).build()).structureNodeId(e.getStructureNode()==null?null:e.getStructureNode().getId()).dayNumber(e.getDayNumber()).orderIndex(e.getOrderIndex()).sets(e.getSets()).reps(e.getReps()).minReps(e.getMinReps()).maxReps(e.getMaxReps()).durationSeconds(e.getDurationSeconds()).restSeconds(e.getRestSeconds()).targetLoadKg(e.getTargetLoadKg()).targetRpe(e.getTargetRpe()).targetRir(e.getTargetRir()).progressionValue(e.getProgressionValue()).progressionStrategy(e.getProgressionStrategy()).tempo(e.getTempo()).technique(e.getTechnique()).notes(e.getNotes()).build();
    }
    public void update(UpdatePlanExerciseRequest request, WorkoutPlanExercise e, String userId) {
        if(request.getSets()!=null)e.setSets(request.getSets()); if(request.getReps()!=null)e.setReps(request.getReps()); if(request.getMinReps()!=null)e.setMinReps(request.getMinReps()); if(request.getMaxReps()!=null)e.setMaxReps(request.getMaxReps()); if(request.getDurationSeconds()!=null)e.setDurationSeconds(request.getDurationSeconds()); if(request.getRestSeconds()!=null)e.setRestSeconds(request.getRestSeconds()); if(request.getTargetLoadKg()!=null)e.setTargetLoadKg(request.getTargetLoadKg()); if(request.getTargetRpe()!=null)e.setTargetRpe(request.getTargetRpe()); if(request.getTargetRir()!=null)e.setTargetRir(request.getTargetRir()); if(request.getProgressionValue()!=null)e.setProgressionValue(request.getProgressionValue()); if(request.getProgressionStrategy()!=null)e.setProgressionStrategy(request.getProgressionStrategy()); if(request.getTempo()!=null)e.setTempo(request.getTempo()); if(request.getTechnique()!=null)e.setTechnique(request.getTechnique()); if(request.getNotes()!=null)e.setNotes(request.getNotes()); e.setLastModifiedBy(userId);
    }
}
