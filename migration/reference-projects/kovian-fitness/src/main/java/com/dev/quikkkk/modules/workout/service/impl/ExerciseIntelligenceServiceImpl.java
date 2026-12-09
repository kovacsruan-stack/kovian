package com.dev.quikkkk.modules.workout.service.impl;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.workout.dto.request.CreateExerciseRelationshipRequest;
import com.dev.quikkkk.modules.workout.dto.response.ExerciseRelationshipResponse;
import com.dev.quikkkk.modules.workout.entity.Exercise;
import com.dev.quikkkk.modules.workout.entity.ExerciseRelationship;
import com.dev.quikkkk.modules.workout.repository.IExerciseRelationshipRepository;
import com.dev.quikkkk.modules.workout.service.IExerciseIntelligenceService;
import com.dev.quikkkk.modules.workout.service.IExerciseService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import static com.dev.quikkkk.core.enums.ErrorCode.DUPLICATE_RESOURCE;
import static com.dev.quikkkk.core.enums.ErrorCode.EXERCISE_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.FORBIDDEN_ACCESS;

@Service
@RequiredArgsConstructor
public class ExerciseIntelligenceServiceImpl implements IExerciseIntelligenceService {
    private final IExerciseRelationshipRepository repository;
    private final IExerciseService exerciseService;

    @Override @Transactional(readOnly=true)
    public List<ExerciseRelationshipResponse> listRelationships(String exerciseId) {
        exerciseService.findExerciseById(exerciseId);
        return repository.findBySourceExerciseIdOrderByRelationshipTypeAscCompatibilityScoreDesc(exerciseId).stream().map(this::response).toList();
    }

    @Override @Transactional(readOnly=true)
    public List<ExerciseRelationshipResponse> listSubstitutions(String exerciseId) {
        exerciseService.findExerciseById(exerciseId);
        return repository.findBySourceExerciseIdAndRelationshipTypeAndTargetExerciseActiveTrueOrderByCompatibilityScoreDesc(exerciseId, com.dev.quikkkk.modules.workout.enums.ExerciseRelationshipType.SUBSTITUTE).stream().map(this::response).toList();
    }

    @Override @Transactional
    public ExerciseRelationshipResponse createRelationship(String exerciseId, CreateExerciseRelationshipRequest request) {
        Exercise source=exerciseService.getActiveExerciseEntity(exerciseId);
        Exercise target=exerciseService.getActiveExerciseEntity(request.getTargetExerciseId());
        if(source.getId().equals(target.getId())) throw new BusinessException(DUPLICATE_RESOURCE);
        if(!SecurityUtils.isAdmin() && (!SecurityUtils.isTrainer() || !source.getCreatedBy().equals(SecurityUtils.getCurrentUserId()))) throw new BusinessException(FORBIDDEN_ACCESS);
        if(repository.findBySourceExerciseIdAndTargetExerciseIdAndRelationshipType(source.getId(),target.getId(),request.getRelationshipType()).isPresent()) throw new BusinessException(DUPLICATE_RESOURCE);
        ExerciseRelationship r=new ExerciseRelationship();
        r.setSourceExercise(source);r.setTargetExercise(target);r.setRelationshipType(request.getRelationshipType());r.setCompatibilityScore(request.getCompatibilityScore());r.setReason(request.getReason());r.setCreatedBy(SecurityUtils.getCurrentUserId());
        return response(repository.save(r));
    }

    @Override @Transactional
    public void deleteRelationship(String exerciseId,String relationshipId) {
        ExerciseRelationship r=repository.findById(relationshipId).orElseThrow(()->new BusinessException(EXERCISE_NOT_FOUND));
        if(!r.getSourceExercise().getId().equals(exerciseId)) throw new BusinessException(FORBIDDEN_ACCESS);
        if(!SecurityUtils.isAdmin() && (!SecurityUtils.isTrainer() || !r.getSourceExercise().getCreatedBy().equals(SecurityUtils.getCurrentUserId()))) throw new BusinessException(FORBIDDEN_ACCESS);
        repository.delete(r);
    }

    private ExerciseRelationshipResponse response(ExerciseRelationship r){
        return ExerciseRelationshipResponse.builder().id(r.getId()).targetExerciseId(r.getTargetExercise().getId()).targetExerciseName(r.getTargetExercise().getName()).relationshipType(r.getRelationshipType()).compatibilityScore(r.getCompatibilityScore()).reason(r.getReason()).build();
    }
}
