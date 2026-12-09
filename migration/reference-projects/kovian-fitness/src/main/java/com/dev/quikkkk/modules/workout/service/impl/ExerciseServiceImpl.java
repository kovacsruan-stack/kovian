package com.dev.quikkkk.modules.workout.service.impl;

import com.dev.quikkkk.modules.workout.dto.request.CreateExerciseRequest;
import com.dev.quikkkk.modules.workout.dto.request.UpdateExerciseRequest;
import com.dev.quikkkk.modules.workout.dto.response.ExerciseResponse;
import com.dev.quikkkk.core.dto.MessageResponse;
import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.modules.workout.entity.Exercise;
import com.dev.quikkkk.modules.workout.enums.ExerciseCategory;
import com.dev.quikkkk.modules.workout.enums.MuscleGroup;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.modules.workout.mapper.ExerciseMapper;
import com.dev.quikkkk.core.mapper.MessageMapper;
import com.dev.quikkkk.modules.workout.repository.IExerciseRepository;
import com.dev.quikkkk.modules.workout.service.IExerciseService;
import com.dev.quikkkk.core.utils.PaginationUtils;
import com.dev.quikkkk.core.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.dev.quikkkk.core.enums.ErrorCode.EXERCISE_ALREADY_ACTIVATED;
import static com.dev.quikkkk.core.enums.ErrorCode.EXERCISE_ALREADY_DEACTIVATED;
import static com.dev.quikkkk.core.enums.ErrorCode.EXERCISE_DEACTIVATED;
import static com.dev.quikkkk.core.enums.ErrorCode.EXERCISE_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.FORBIDDEN_ACCESS;

@Service
@RequiredArgsConstructor
@Slf4j
public class ExerciseServiceImpl implements IExerciseService {
    private final IExerciseRepository exerciseRepository;
    private final ExerciseMapper exerciseMapper;
    private final MessageMapper messageMapper;

    @Override
    @Transactional
    @CacheEvict(value = "lists", allEntries = true)
    public ExerciseResponse createExercise(CreateExerciseRequest request) {
        String userId = SecurityUtils.getCurrentUserId();
        Exercise exercise = exerciseMapper.toEntity(request, userId);
        exerciseRepository.save(exercise);
        return exerciseMapper.toResponse(exercise);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "exercises", key = "'byId:' + #exerciseId")
    public ExerciseResponse findExerciseById(String exerciseId) {
        return exerciseRepository.findByIdWithSecondaryMuscles(exerciseId)
                .map(exerciseMapper::toResponse)
                .orElseThrow(() -> new BusinessException(EXERCISE_NOT_FOUND));
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "lists", key = "'exercises:' + #page + ':' + #size + ':' + (#search != null ? #search : 'all')")
    public PageResponse<ExerciseResponse> findAllExercises(int page, int size, String search) {
        Pageable pageable = PaginationUtils.createPageRequest(page, size);
        return PaginationUtils.toPageResponse(exerciseRepository.findActiveWithOptionalSearch(search, pageable), exerciseMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ExerciseResponse> findAllExercisesWithFilters(int page, int size, String search, ExerciseCategory category, MuscleGroup muscle, String equipment, String difficulty, String source, Boolean hasVideo, Boolean hasImage) {
        Pageable pageable = PaginationUtils.createPageRequest(page, size, "createdDate");
        String normalizedSearch = search == null || search.isBlank() ? null : search.trim();
        String normalizedEquipment = equipment == null || equipment.isBlank() ? null : equipment.trim();
        String normalizedDifficulty = difficulty == null || difficulty.isBlank() ? null : difficulty.trim();
        String normalizedSource = source == null || source.isBlank() ? null : source.trim();
        return PaginationUtils.toPageResponse(
                exerciseRepository.findActiveWithFilters(normalizedSearch, category, muscle, normalizedEquipment, normalizedDifficulty, normalizedSource, hasVideo, hasImage, pageable),
                exerciseMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "lists", key = "'exercises:active:' + #page + ':' + #size")
    public PageResponse<ExerciseResponse> findAllActiveExercises(int page, int size) {
        Pageable pageable = PaginationUtils.createPageRequest(page, size, "createdDate");
        return PaginationUtils.toPageResponse(exerciseRepository.findAllExercisesByActiveTrue(pageable), exerciseMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "lists", key = "'exercises:category:' + #category + ':' + #page + ':' + #size")
    public PageResponse<ExerciseResponse> findAllExercisesByCategory(ExerciseCategory category, int page, int size) {
        Pageable pageable = PaginationUtils.createPageRequest(page, size, "createdDate");
        return PaginationUtils.toPageResponse(exerciseRepository.findAllExercisesByActiveTrueAndCategory(category, pageable), exerciseMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "lists", key = "'exercises:muscle:' + #muscleGroup + ':' + #page + ':' + #size")
    public PageResponse<ExerciseResponse> findAllExercisesByMuscleGroup(MuscleGroup muscleGroup, int page, int size) {
        Pageable pageable = PaginationUtils.createPageRequest(page, size);
        return PaginationUtils.toPageResponse(exerciseRepository.findAllExercisesByActiveTrueAndMuscleGroup(muscleGroup, pageable), exerciseMapper::toResponse);
    }

    /**
     * Returns the authenticated trainer's complete personal library.
     * It is deliberately not cached because the result is user-scoped.
     */
    @Override
    @Transactional(readOnly = true)
    public PageResponse<ExerciseResponse> findMyExercises(int page, int size, String search) {
        String userId = SecurityUtils.getCurrentUserId();
        Pageable pageable = PaginationUtils.createPageRequest(page, size, "createdDate");
        String normalizedSearch = search == null || search.isBlank() ? null : search.trim();
        Page<Exercise> result = normalizedSearch == null
                ? exerciseRepository.findAllByCreatedBy(userId, pageable)
                : exerciseRepository.findAllByCreatedByAndSearch(userId, normalizedSearch, pageable);
        return PaginationUtils.toPageResponse(result, exerciseMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Exercise getActiveExerciseEntity(String exerciseId) {
        return findActiveExerciseOrThrow(exerciseId);
    }

    @Override
    @Transactional
    @Caching(evict = {@CacheEvict(value = "exercises", key = "'byId:' + #exerciseId"), @CacheEvict(value = "lists", allEntries = true)})
    public ExerciseResponse updateExercise(String exerciseId, UpdateExerciseRequest request) {
        Exercise exercise = findExerciseOrThrow(exerciseId);
        ensureCanManage(exercise);
        if (!exercise.isActive()) throw new BusinessException(EXERCISE_DEACTIVATED);
        String userId = SecurityUtils.getCurrentUserId();
        exerciseMapper.update(exercise, request, userId);
        return exerciseMapper.toResponse(exercise);
    }

    @Override
    @Transactional
    @Caching(evict = {@CacheEvict(value = "exercises", key = "'byId:' + #exerciseId"), @CacheEvict(value = "lists", allEntries = true)})
    public MessageResponse activateExercise(String exerciseId) {
        String userId = SecurityUtils.getCurrentUserId();
        Exercise exercise = findExerciseOrThrow(exerciseId);
        ensureCanManage(exercise);
        if (exercise.isActive()) throw new BusinessException(EXERCISE_ALREADY_ACTIVATED);
        exercise.setActive(true);
        exercise.setLastModifiedBy(userId);
        exerciseRepository.save(exercise);
        return messageMapper.message("Exercise successfully activated");
    }

    @Override
    @Transactional
    @Caching(evict = {@CacheEvict(value = "exercises", key = "'byId:' + #exerciseId"), @CacheEvict(value = "lists", allEntries = true)})
    public MessageResponse deactivateExercise(String exerciseId) {
        String userId = SecurityUtils.getCurrentUserId();
        Exercise exercise = findExerciseOrThrow(exerciseId);
        ensureCanManage(exercise);
        if (!exercise.isActive()) throw new BusinessException(EXERCISE_ALREADY_DEACTIVATED);
        exercise.setActive(false);
        exercise.setLastModifiedBy(userId);
        exerciseRepository.save(exercise);
        return messageMapper.message("Exercise successfully deactivated");
    }

    private void ensureCanManage(Exercise exercise) {
        if (SecurityUtils.isAdmin()) return;
        if (!SecurityUtils.isTrainer() || !SecurityUtils.getCurrentUserId().equals(exercise.getCreatedBy())) {
            throw new BusinessException(FORBIDDEN_ACCESS);
        }
    }

    private Exercise findExerciseOrThrow(String exerciseId) {
        return exerciseRepository.findById(exerciseId).orElseThrow(() -> new BusinessException(EXERCISE_NOT_FOUND));
    }

    private Exercise findActiveExerciseOrThrow(String exerciseId) {
        Exercise exercise = findExerciseOrThrow(exerciseId);
        if (!exercise.isActive()) throw new BusinessException(EXERCISE_DEACTIVATED);
        return exercise;
    }
}
