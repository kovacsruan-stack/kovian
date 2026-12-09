package com.dev.quikkkk.modules.workout.service.impl;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.workout.dto.request.CreateWorkoutLogSetRequest;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutLogSetResponse;
import com.dev.quikkkk.modules.workout.entity.WorkoutLog;
import com.dev.quikkkk.modules.workout.entity.WorkoutLogSet;
import com.dev.quikkkk.modules.workout.repository.IWorkoutLogRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutLogSetRepository;
import com.dev.quikkkk.modules.workout.service.IWorkoutLogSetService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.dev.quikkkk.core.enums.ErrorCode.DUPLICATE_RESOURCE;
import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_LOG_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_PLAN_FORBIDDEN;

@Service
@RequiredArgsConstructor
public class WorkoutLogSetServiceImpl implements IWorkoutLogSetService {
    private final IWorkoutLogRepository workoutLogRepository;
    private final IWorkoutLogSetRepository setRepository;

    @Override
    @Transactional
    public WorkoutLogSetResponse create(String workoutLogId, CreateWorkoutLogSetRequest request) {
        WorkoutLog log = findAccessibleLog(workoutLogId);
        ensureNumberAvailable(workoutLogId, request.getSetNumber(), null);

        WorkoutLogSet set = new WorkoutLogSet();
        set.setWorkoutLog(log);
        set.setSetNumber(request.getSetNumber());
        set.setRepsCompleted(request.getRepsCompleted());
        set.setWeightUsed(request.getWeightUsed());
        set.setDurationSeconds(request.getDurationSeconds());
        set.setRpe(request.getRpe());
        set.setRir(request.getRir());
        set.setNotes(request.getNotes());
        set.setCreatedBy(SecurityUtils.getCurrentUserId());
        return toResponse(setRepository.save(set));
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkoutLogSetResponse> list(String workoutLogId) {
        findAccessibleLog(workoutLogId);
        return setRepository.findByWorkoutLogIdOrderBySetNumberAsc(workoutLogId).stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public WorkoutLogSetResponse update(String workoutLogId, String setId, CreateWorkoutLogSetRequest request) {
        findAccessibleLog(workoutLogId);
        WorkoutLogSet set = findSet(workoutLogId, setId);
        ensureNumberAvailable(workoutLogId, request.getSetNumber(), setId);
        set.setSetNumber(request.getSetNumber());
        set.setRepsCompleted(request.getRepsCompleted());
        set.setWeightUsed(request.getWeightUsed());
        set.setDurationSeconds(request.getDurationSeconds());
        set.setRpe(request.getRpe());
        set.setRir(request.getRir());
        set.setNotes(request.getNotes());
        set.setLastModifiedBy(SecurityUtils.getCurrentUserId());
        return toResponse(setRepository.save(set));
    }

    @Override
    @Transactional
    public void delete(String workoutLogId, String setId) {
        findAccessibleLog(workoutLogId);
        setRepository.delete(findSet(workoutLogId, setId));
    }

    private WorkoutLog findAccessibleLog(String workoutLogId) {
        WorkoutLog log = workoutLogRepository.findById(workoutLogId)
                .orElseThrow(() -> new BusinessException(WORKOUT_LOG_NOT_FOUND));
        String currentUserId = SecurityUtils.getCurrentUserId();
        if (SecurityUtils.isAdmin()) return log;
        if (SecurityUtils.isClient() && currentUserId.equals(log.getCreatedBy())) return log;
        if (log.getClientWorkoutPlan() != null && log.getClientWorkoutPlan().getWorkoutPlan() != null
                && log.getClientWorkoutPlan().getWorkoutPlan().getTrainer() != null
                && log.getClientWorkoutPlan().getWorkoutPlan().getTrainer().getUser() != null
                && currentUserId.equals(log.getClientWorkoutPlan().getWorkoutPlan().getTrainer().getUser().getId())) {
            return log;
        }
        throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
    }

    private WorkoutLogSet findSet(String workoutLogId, String setId) {
        return setRepository.findById(setId)
                .filter(set -> set.getWorkoutLog().getId().equals(workoutLogId))
                .orElseThrow(() -> new BusinessException(WORKOUT_LOG_NOT_FOUND));
    }

    private void ensureNumberAvailable(String workoutLogId, Integer setNumber, String currentSetId) {
        boolean exists = currentSetId == null
                ? setRepository.existsByWorkoutLogIdAndSetNumber(workoutLogId, setNumber)
                : setRepository.existsByWorkoutLogIdAndSetNumberAndIdNot(workoutLogId, setNumber, currentSetId);
        if (exists) throw new BusinessException(DUPLICATE_RESOURCE);
    }

    private WorkoutLogSetResponse toResponse(WorkoutLogSet set) {
        return WorkoutLogSetResponse.builder()
                .id(set.getId())
                .workoutLogId(set.getWorkoutLog().getId())
                .setNumber(set.getSetNumber())
                .repsCompleted(set.getRepsCompleted())
                .weightUsed(set.getWeightUsed())
                .durationSeconds(set.getDurationSeconds())
                .rpe(set.getRpe())
                .rir(set.getRir())
                .notes(set.getNotes())
                .build();
    }
}
