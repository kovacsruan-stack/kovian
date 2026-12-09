package com.dev.quikkkk.service;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.mapper.MessageMapper;
import com.dev.quikkkk.core.dto.MessageResponse;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.workout.dto.request.CreateWorkoutPlanRequest;
import com.dev.quikkkk.modules.workout.dto.request.UpdateWorkoutPlanRequest;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutPlanResponse;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlan;
import com.dev.quikkkk.modules.workout.enums.DifficultyLevel;
import com.dev.quikkkk.modules.workout.enums.WorkoutPlanNodeType;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlanNode;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlanExercise;
import com.dev.quikkkk.modules.workout.entity.Exercise;
import com.dev.quikkkk.modules.workout.mapper.WorkoutPlanMapper;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanRepository;
import com.dev.quikkkk.modules.workout.repository.IClientWorkoutPlanRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanExerciseRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanNodeRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutProgressionRuleRepository;
import com.dev.quikkkk.modules.workout.service.impl.WorkoutPlanServiceImpl;
import com.dev.quikkkk.modules.ai.service.AIProgramGovernanceService;
import com.dev.quikkkk.modules.user.entity.TrainerProfile;
import com.dev.quikkkk.modules.user.entity.User;
import com.dev.quikkkk.modules.user.repository.ITrainerProfileRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_PLAN_ALREADY_ACTIVATED;
import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_PLAN_ALREADY_DEACTIVATED;
import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_PLAN_DEACTIVATED;
import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_PLAN_FORBIDDEN;
import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_PLAN_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.TRAINER_PROFILE_NOT_FOUND;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("WorkoutPlanService Tests")
class WorkoutPlanServiceImplTest {

    @Mock
    private IWorkoutPlanRepository workoutPlanRepository;
    @Mock
    private ITrainerProfileRepository trainerProfileRepository;
    @Mock
    private IClientWorkoutPlanRepository clientWorkoutPlanRepository;
    @Mock
    private IWorkoutPlanExerciseRepository workoutPlanExerciseRepository;
    @Mock
    private IWorkoutPlanNodeRepository workoutPlanNodeRepository;
    @Mock
    private IWorkoutProgressionRuleRepository workoutProgressionRuleRepository;
    @Mock
    private WorkoutPlanMapper workoutPlanMapper;
    @Mock
    private MessageMapper messageMapper;
    @Mock
    private AIProgramGovernanceService aiProgramGovernanceService;

    @InjectMocks
    private WorkoutPlanServiceImpl workoutPlanService;

    @Test
    @DisplayName("Should create workout plan successfully")
    void createWorkoutPlan_WithValidRequest_ReturnsResponse() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn("trainer-user-id");

            TrainerProfile trainer = TrainerProfile.builder().id(UUID.randomUUID().toString()).active(true).build();
            CreateWorkoutPlanRequest request = CreateWorkoutPlanRequest.builder()
                    .name("Push Day")
                    .description("Push day workout")
                    .difficultyLevel(DifficultyLevel.BEGINNER)
                    .build();
            WorkoutPlan plan = WorkoutPlan.builder().id(UUID.randomUUID().toString()).name("Push Day").trainer(trainer).active(true).build();
            WorkoutPlanResponse expected = WorkoutPlanResponse.builder().id(plan.getId()).name("Push Day").build();

            when(trainerProfileRepository.findTrainerProfileByUserId("trainer-user-id")).thenReturn(Optional.of(trainer));
            when(workoutPlanMapper.toEntity(request, trainer)).thenReturn(plan);
            when(workoutPlanMapper.toResponse(plan)).thenReturn(expected);

            WorkoutPlanResponse response = workoutPlanService.createWorkoutPlan(request);

            assertThat(response).isNotNull();
            verify(workoutPlanRepository).save(plan);
        }
    }

    @Test
    @DisplayName("Should throw exception when trainer profile not found")
    void createWorkoutPlan_WhenTrainerNotFound_ThrowsBusinessException() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn("unknown-user-id");

            when(trainerProfileRepository.findTrainerProfileByUserId("unknown-user-id")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> workoutPlanService.createWorkoutPlan(
                    CreateWorkoutPlanRequest.builder().build()))
                    .isInstanceOf(BusinessException.class)
                    .hasFieldOrPropertyWithValue("errorCode", TRAINER_PROFILE_NOT_FOUND);
        }
    }

    @Test
    @DisplayName("Should get workout plan by id")
    void getWorkoutPlanById_WithValidId_ReturnsResponse() {
        String planId = UUID.randomUUID().toString();
        WorkoutPlan plan = WorkoutPlan.builder().id(planId).name("Leg Day").active(true).build();
        WorkoutPlanResponse expected = WorkoutPlanResponse.builder().id(planId).name("Leg Day").build();

        when(workoutPlanRepository.findById(planId)).thenReturn(Optional.of(plan));
        when(workoutPlanMapper.toResponse(plan)).thenReturn(expected);
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::isAdmin).thenReturn(true);

            WorkoutPlanResponse response = workoutPlanService.getWorkoutPlanById(planId);

            assertThat(response).isNotNull();
            assertThat(response.getId()).isEqualTo(planId);
        }


    }

    @Test
    @DisplayName("Should throw exception when workout plan not found")
    void getWorkoutPlanById_WithNonExistingId_ThrowsBusinessException() {
        String planId = UUID.randomUUID().toString();
        when(workoutPlanRepository.findById(planId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workoutPlanService.getWorkoutPlanById(planId))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", WORKOUT_PLAN_NOT_FOUND);
    }

    @Test
    @DisplayName("Should activate workout plan")
    void activateWorkoutPlan_WithInactivePlan_ActivatesIt() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn("trainer-id");

            String planId = UUID.randomUUID().toString();
            TrainerProfile trainer = TrainerProfile.builder().id(UUID.randomUUID().toString()).build();
            WorkoutPlan plan = WorkoutPlan.builder().id(planId).name("Push").difficultyLevel(DifficultyLevel.BEGINNER)
                    .durationWeeks(1).sessionsPerWeek(1).active(false).trainer(trainer).build();
            WorkoutPlanNode mesocycle = new WorkoutPlanNode();
            mesocycle.setId("meso-1"); mesocycle.setWorkoutPlan(plan); mesocycle.setNodeType(WorkoutPlanNodeType.MESOCYCLE); mesocycle.setName("Meso"); mesocycle.setOrderIndex(0);
            WorkoutPlanNode week = new WorkoutPlanNode();
            week.setId("week-1"); week.setWorkoutPlan(plan); week.setNodeType(WorkoutPlanNodeType.WEEK); week.setName("Semana 1"); week.setOrderIndex(0); week.setWeekNumber(1); week.setParent(mesocycle);
            WorkoutPlanNode session = new WorkoutPlanNode();
            session.setId("session-1"); session.setWorkoutPlan(plan); session.setNodeType(WorkoutPlanNodeType.SESSION); session.setName("Sessão 1"); session.setOrderIndex(0); session.setWeekNumber(1); session.setSessionNumber(1); session.setParent(week);
            Exercise exercise = Exercise.builder().id("exercise-1").name("Agachamento").build();
            WorkoutPlanExercise planExercise = WorkoutPlanExercise.builder().id("wpe-1").workoutPlan(plan).exercise(exercise).structureNode(session).dayNumber(1).orderIndex(0).sets(3).reps(10).build();

            when(trainerProfileRepository.findTrainerProfileByUserId("trainer-id")).thenReturn(Optional.of(trainer));
            when(workoutPlanRepository.findById(planId)).thenReturn(Optional.of(plan));
            when(workoutPlanNodeRepository.findByWorkoutPlanIdOrderByOrderIndexAsc(planId)).thenReturn(java.util.List.of(mesocycle, week, session));
            when(workoutPlanExerciseRepository.findByWorkoutPlanIdOrderByDayNumberAscOrderIndexAsc(planId)).thenReturn(java.util.List.of(planExercise));
            when(aiProgramGovernanceService.isAIProgramPublication(planId)).thenReturn(false);
            when(messageMapper.message("Workout Plan Activated"))
                    .thenReturn(MessageResponse.builder().message("Workout Plan Activated").build());

            MessageResponse response = workoutPlanService.activateWorkoutPlan(planId);

            assertThat(response).isNotNull();
            assertThat(plan.isActive()).isTrue();
            verify(workoutPlanRepository).save(plan);
        }
    }

    @Test
    @DisplayName("Should throw exception when activating already active plan")
    void activateWorkoutPlan_WhenAlreadyActive_ThrowsBusinessException() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn("trainer-id");

            String planId = UUID.randomUUID().toString();
            TrainerProfile trainer = TrainerProfile.builder().id(UUID.randomUUID().toString()).build();
            WorkoutPlan plan = WorkoutPlan.builder().id(planId).active(true).trainer(trainer).build();

            when(trainerProfileRepository.findTrainerProfileByUserId("trainer-id")).thenReturn(Optional.of(trainer));
            when(workoutPlanRepository.findById(planId)).thenReturn(Optional.of(plan));

            assertThatThrownBy(() -> workoutPlanService.activateWorkoutPlan(planId))
                    .isInstanceOf(BusinessException.class)
                    .hasFieldOrPropertyWithValue("errorCode", WORKOUT_PLAN_ALREADY_ACTIVATED);
        }
    }

    @Test
    @DisplayName("Should deactivate workout plan")
    void deactivateWorkoutPlan_WithActivePlan_DeactivatesIt() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn("trainer-id");

            String planId = UUID.randomUUID().toString();
            TrainerProfile trainer = TrainerProfile.builder().id(UUID.randomUUID().toString()).build();
            WorkoutPlan plan = WorkoutPlan.builder().id(planId).active(true).trainer(trainer).build();

            when(trainerProfileRepository.findTrainerProfileByUserId("trainer-id")).thenReturn(Optional.of(trainer));
            when(workoutPlanRepository.findById(planId)).thenReturn(Optional.of(plan));
            when(messageMapper.message("Workout Plan Deactivated"))
                    .thenReturn(MessageResponse.builder().message("Workout Plan Deactivated").build());

            MessageResponse response = workoutPlanService.deactivateWorkoutPlan(planId);

            assertThat(response).isNotNull();
            assertThat(plan.isActive()).isFalse();
            verify(workoutPlanRepository).save(plan);
        }
    }

    @Test
    @DisplayName("Should throw exception when updating deactivated plan")
    void updateWorkoutById_WithDeactivatedPlan_ThrowsBusinessException() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn("trainer-id");

            String planId = UUID.randomUUID().toString();
            TrainerProfile trainer = TrainerProfile.builder().id(UUID.randomUUID().toString()).build();
            WorkoutPlan plan = WorkoutPlan.builder().id(planId).active(false).trainer(trainer).build();

            when(trainerProfileRepository.findTrainerProfileByUserId("trainer-id")).thenReturn(Optional.of(trainer));
            when(workoutPlanRepository.findById(planId)).thenReturn(Optional.of(plan));

            assertThatThrownBy(() -> workoutPlanService.updateWorkoutById(planId,
                    UpdateWorkoutPlanRequest.builder().build()))
                    .isInstanceOf(BusinessException.class)
                    .hasFieldOrPropertyWithValue("errorCode", WORKOUT_PLAN_DEACTIVATED);
        }
    }

    @Test
    @DisplayName("Should throw exception when trainer tries to update another trainer's plan")
    void updateWorkoutById_WithDifferentTrainer_ThrowsBusinessException() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn("trainer-a-id");

            String planId = UUID.randomUUID().toString();
            TrainerProfile currentTrainer = TrainerProfile.builder().id("trainer-a-id").build();
            TrainerProfile otherTrainer = TrainerProfile.builder().id("trainer-b-id").build();
            WorkoutPlan plan = WorkoutPlan.builder().id(planId).active(true).trainer(otherTrainer).build();

            when(trainerProfileRepository.findTrainerProfileByUserId("trainer-a-id")).thenReturn(Optional.of(currentTrainer));
            when(workoutPlanRepository.findById(planId)).thenReturn(Optional.of(plan));

            assertThatThrownBy(() -> workoutPlanService.updateWorkoutById(planId,
                    UpdateWorkoutPlanRequest.builder().build()))
                    .isInstanceOf(BusinessException.class)
                    .hasFieldOrPropertyWithValue("errorCode", WORKOUT_PLAN_FORBIDDEN);
        }
    }

    @Test
    @DisplayName("Should reject lifecycle mutation for another trainer's plan")
    void activateWorkoutPlan_WithDifferentTrainer_ThrowsBusinessException() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn("trainer-a-id");

            TrainerProfile currentTrainer = TrainerProfile.builder().id("trainer-a-id").build();
            TrainerProfile otherTrainer = TrainerProfile.builder().id("trainer-b-id").build();
            WorkoutPlan plan = WorkoutPlan.builder()
                    .id(UUID.randomUUID().toString())
                    .active(false)
                    .trainer(otherTrainer)
                    .build();

            when(trainerProfileRepository.findTrainerProfileByUserId("trainer-a-id")).thenReturn(Optional.of(currentTrainer));
            when(workoutPlanRepository.findById(plan.getId())).thenReturn(Optional.of(plan));

            assertThatThrownBy(() -> workoutPlanService.activateWorkoutPlan(plan.getId()))
                    .isInstanceOf(BusinessException.class)
                    .hasFieldOrPropertyWithValue("errorCode", WORKOUT_PLAN_FORBIDDEN);

            verify(workoutPlanRepository, never()).save(any(WorkoutPlan.class));
        }
    }

    @Test
    @DisplayName("Should reject publication when prescription is structurally incomplete")
    void validateForPublication_WhenSessionHasNoExercises_ReturnsErrors() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn("trainer-id");
            TrainerProfile trainer = TrainerProfile.builder().id("trainer-id").build();
            WorkoutPlan plan = WorkoutPlan.builder().id("plan-validation").name("Plano")
                    .difficultyLevel(DifficultyLevel.BEGINNER).durationWeeks(1).sessionsPerWeek(1)
                    .active(false).trainer(trainer).build();
            WorkoutPlanNode meso = new WorkoutPlanNode();
            meso.setId("m"); meso.setWorkoutPlan(plan); meso.setNodeType(WorkoutPlanNodeType.MESOCYCLE);
            meso.setName("Meso"); meso.setOrderIndex(0);
            WorkoutPlanNode week = new WorkoutPlanNode();
            week.setId("w"); week.setWorkoutPlan(plan); week.setNodeType(WorkoutPlanNodeType.WEEK);
            week.setName("Semana 1"); week.setOrderIndex(0); week.setWeekNumber(1); week.setParent(meso);
            WorkoutPlanNode session = new WorkoutPlanNode();
            session.setId("s"); session.setWorkoutPlan(plan); session.setNodeType(WorkoutPlanNodeType.SESSION);
            session.setName("Sessão 1"); session.setOrderIndex(0); session.setWeekNumber(1); session.setSessionNumber(1); session.setParent(week);

            when(workoutPlanRepository.findById("plan-validation")).thenReturn(Optional.of(plan));
            when(trainerProfileRepository.findTrainerProfileByUserId("trainer-id")).thenReturn(Optional.of(trainer));
            when(workoutPlanNodeRepository.findByWorkoutPlanIdOrderByOrderIndexAsc("plan-validation"))
                    .thenReturn(java.util.List.of(meso, week, session));
            when(workoutPlanExerciseRepository.findByWorkoutPlanIdOrderByDayNumberAscOrderIndexAsc("plan-validation"))
                    .thenReturn(java.util.List.of());

            var validation = workoutPlanService.validateForPublication("plan-validation");

            assertThat(validation.isValid()).isFalse();
            assertThat(validation.getErrors()).anyMatch(error -> error.toLowerCase().contains("exerc"));
        }
    }


}
