package com.dev.quikkkk.service;

import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.mapper.MessageMapper;
import com.dev.quikkkk.core.dto.MessageResponse;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.workout.dto.request.LogWorkoutRequest;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutLogResponse;
import com.dev.quikkkk.modules.workout.entity.ClientWorkoutPlan;
import com.dev.quikkkk.modules.workout.entity.Exercise;
import com.dev.quikkkk.modules.workout.entity.WorkoutLog;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlan;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlanExercise;
import com.dev.quikkkk.modules.workout.mapper.WorkoutLogMapper;
import com.dev.quikkkk.modules.workout.repository.IClientWorkoutPlanRepository;
import com.dev.quikkkk.modules.workout.repository.IExerciseRepository;
import com.dev.quikkkk.modules.workout.repository.IExerciseRelationshipRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutExecutionSessionRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutLogRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanExerciseRepository;
import com.dev.quikkkk.modules.workout.service.impl.WorkoutLogServiceImpl;
import com.dev.quikkkk.modules.expansion.service.GamificationAwardService;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.entity.User;
import com.dev.quikkkk.modules.user.repository.ITrainerProfileRepository;
import com.dev.quikkkk.modules.user.utils.ClientProfileUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static com.dev.quikkkk.core.enums.ErrorCode.CLIENT_ASSIGNMENT_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.EXERCISE_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_LOG_NOT_FOUND;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("WorkoutLogService Tests")
class WorkoutLogServiceImplTest {

    @Mock
    private IWorkoutLogRepository workoutLogRepository;
    @Mock
    private IWorkoutPlanExerciseRepository workoutPlanExerciseRepository;
    @Mock
    private IExerciseRepository exerciseRepository;
    @Mock
    private IExerciseRelationshipRepository exerciseRelationshipRepository;
    @Mock
    private IWorkoutExecutionSessionRepository workoutExecutionSessionRepository;
    @Mock
    private IClientWorkoutPlanRepository clientWorkoutPlanRepository;
    @Mock
    private ITrainerProfileRepository trainerProfileRepository;
    @Mock
    private WorkoutLogMapper workoutLogMapper;
    @Mock
    private ClientProfileUtils clientProfileUtils;
    @Mock
    private GamificationAwardService gamificationAwardService;

    @InjectMocks
    private WorkoutLogServiceImpl workoutLogService;

    @Test
    @DisplayName("Should create workout log successfully")
    void createWorkoutLog_WithValidRequest_ReturnsResponse() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn("user-id");

            ClientProfile client = createClient();
            Exercise exercise = Exercise.builder().id(UUID.randomUUID().toString()).active(true).build();
            LogWorkoutRequest request = LogWorkoutRequest.builder()
                    .exerciseId(exercise.getId())
                    .setsCompleted(3)
                    .repsCompleted(10)
                    .weightUsed(60.0)
                    .build();
            WorkoutLog workoutLog = WorkoutLog.builder().id(UUID.randomUUID().toString()).build();
            WorkoutLogResponse expected = WorkoutLogResponse.builder().id(workoutLog.getId()).build();

            when(exerciseRepository.findById(exercise.getId())).thenReturn(Optional.of(exercise));
            when(clientProfileUtils.getCurrentClientProfile()).thenReturn(client);
            when(workoutLogMapper.toEntity(request, exercise, null, null, "user-id")).thenReturn(workoutLog);
            when(workoutLogMapper.toResponse(workoutLog)).thenReturn(expected);

            WorkoutLogResponse response = workoutLogService.createWorkoutLog(request);

            assertThat(response).isNotNull();
            verify(workoutLogRepository).save(workoutLog);
        }
    }

    @Test
    @DisplayName("Should throw exception when exercise not found")
    void createWorkoutLog_WhenExerciseNotFound_ThrowsBusinessException() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn("user-id");

            ClientProfile client = createClient();
            LogWorkoutRequest request = LogWorkoutRequest.builder()
                    .exerciseId("nonexistent-exercise")
                    .build();

            when(exerciseRepository.findById("nonexistent-exercise")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> workoutLogService.createWorkoutLog(request))
                    .isInstanceOf(BusinessException.class)
                    .hasFieldOrPropertyWithValue("errorCode", EXERCISE_NOT_FOUND);
        }
    }

    @Test
    @DisplayName("Should throw exception when assignment not found")
    void createWorkoutLog_WhenAssignmentNotFound_ThrowsBusinessException() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn("user-id");

            ClientProfile client = createClient();
            Exercise exercise = Exercise.builder().id(UUID.randomUUID().toString()).active(true).build();
            LogWorkoutRequest request = LogWorkoutRequest.builder()
                    .exerciseId(exercise.getId())
                    .clientWorkoutPlanId("nonexistent-assignment")
                    .build();

            when(exerciseRepository.findById(exercise.getId())).thenReturn(Optional.of(exercise));
            when(clientProfileUtils.getCurrentClientProfile()).thenReturn(client);
            when(clientWorkoutPlanRepository.findById("nonexistent-assignment")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> workoutLogService.createWorkoutLog(request))
                    .isInstanceOf(BusinessException.class)
                    .hasFieldOrPropertyWithValue("errorCode", CLIENT_ASSIGNMENT_NOT_FOUND);
        }
    }

    @Test
    @DisplayName("Should reject exercise that is not prescribed in the assignment plan")
    void createWorkoutLog_WhenExerciseNotInAssignedPlan_ThrowsAccessDenied() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn("user-id");

            ClientProfile client = createClient();
            Exercise exercise = Exercise.builder().id(UUID.randomUUID().toString()).active(true).build();
            WorkoutPlan plan = WorkoutPlan.builder().id(UUID.randomUUID().toString()).build();
            ClientWorkoutPlan assignment = ClientWorkoutPlan.builder()
                    .id(UUID.randomUUID().toString())
                    .client(client)
                    .workoutPlan(plan)
                    .build();

            LogWorkoutRequest request = LogWorkoutRequest.builder()
                    .exerciseId(exercise.getId())
                    .clientWorkoutPlanId(assignment.getId())
                    .build();

            when(exerciseRepository.findById(exercise.getId())).thenReturn(Optional.of(exercise));
            when(clientProfileUtils.getCurrentClientProfile()).thenReturn(client);
            when(clientWorkoutPlanRepository.findById(assignment.getId())).thenReturn(Optional.of(assignment));
            when(workoutPlanExerciseRepository.findByWorkoutPlanIdAndExerciseId(plan.getId(), exercise.getId()))
                    .thenReturn(java.util.List.of());

            assertThatThrownBy(() -> workoutLogService.createWorkoutLog(request))
                    .isInstanceOf(BusinessException.class)
                    .hasFieldOrPropertyWithValue("errorCode", ErrorCode.WORKOUT_LOG_ACCESS_DENIED);

            verify(workoutLogRepository, never()).save(any(WorkoutLog.class));
        }
    }

    @Test
    @DisplayName("Should accept a registered exercise substitution while keeping the prescribed exercise reference")
    void createWorkoutLog_WithRegisteredSubstitution_AllowsExecution() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn("user-id");

            ClientProfile client = createClient();
            Exercise original = Exercise.builder().id("original-exercise").active(true).build();
            Exercise substitute = Exercise.builder().id("substitute-exercise").active(true).build();
            WorkoutPlan plan = WorkoutPlan.builder().id("plan-1").build();
            ClientWorkoutPlan assignment = ClientWorkoutPlan.builder()
                    .id("assignment-1").client(client).workoutPlan(plan)
                    .status(com.dev.quikkkk.modules.workout.enums.ClientWorkoutStatus.IN_PROGRESS).build();
            WorkoutPlanExercise prescribed = WorkoutPlanExercise.builder()
                    .id("plan-exercise-1").workoutPlan(plan).exercise(original).dayNumber(1).orderIndex(0).build();

            LogWorkoutRequest request = LogWorkoutRequest.builder()
                    .exerciseId(substitute.getId())
                    .workoutPlanExerciseId(prescribed.getId())
                    .clientWorkoutPlanId(assignment.getId())
                    .setsCompleted(1).repsCompleted(10).weightUsed(20.0).build();

            WorkoutLog workoutLog = WorkoutLog.builder().id("log-1").build();
            WorkoutLogResponse response = WorkoutLogResponse.builder().id("log-1").build();

            when(exerciseRepository.findById(substitute.getId())).thenReturn(Optional.of(substitute));
            when(clientProfileUtils.getCurrentClientProfile()).thenReturn(client);
            when(clientWorkoutPlanRepository.findById(assignment.getId())).thenReturn(Optional.of(assignment));
            when(workoutPlanExerciseRepository.findById(prescribed.getId())).thenReturn(Optional.of(prescribed));
            when(exerciseRelationshipRepository.findBySourceExerciseIdAndTargetExerciseIdAndRelationshipType(
                    original.getId(), substitute.getId(),
                    com.dev.quikkkk.modules.workout.enums.ExerciseRelationshipType.SUBSTITUTE))
                    .thenReturn(Optional.of(new com.dev.quikkkk.modules.workout.entity.ExerciseRelationship()));
            when(workoutLogMapper.toEntity(request, substitute, assignment, prescribed, "user-id")).thenReturn(workoutLog);
            when(workoutLogMapper.toResponse(workoutLog)).thenReturn(response);

            assertThat(workoutLogService.createWorkoutLog(request)).isSameAs(response);
            verify(workoutLogRepository).save(workoutLog);
            verify(gamificationAwardService).awardWorkout(client.getId(), workoutLog.getId());
        }
    }

    @Test
    @DisplayName("Should reject an unregistered exercise substitution")
    void createWorkoutLog_WithUnregisteredSubstitution_ThrowsAccessDenied() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn("user-id");

            ClientProfile client = createClient();
            Exercise original = Exercise.builder().id("original-exercise").active(true).build();
            Exercise substitute = Exercise.builder().id("unapproved-exercise").active(true).build();
            WorkoutPlan plan = WorkoutPlan.builder().id("plan-1").build();
            ClientWorkoutPlan assignment = ClientWorkoutPlan.builder()
                    .id("assignment-1").client(client).workoutPlan(plan)
                    .status(com.dev.quikkkk.modules.workout.enums.ClientWorkoutStatus.IN_PROGRESS).build();
            WorkoutPlanExercise prescribed = WorkoutPlanExercise.builder()
                    .id("plan-exercise-1").workoutPlan(plan).exercise(original).dayNumber(1).orderIndex(0).build();

            LogWorkoutRequest request = LogWorkoutRequest.builder()
                    .exerciseId(substitute.getId())
                    .workoutPlanExerciseId(prescribed.getId())
                    .clientWorkoutPlanId(assignment.getId()).build();

            when(exerciseRepository.findById(substitute.getId())).thenReturn(Optional.of(substitute));
            when(clientProfileUtils.getCurrentClientProfile()).thenReturn(client);
            when(clientWorkoutPlanRepository.findById(assignment.getId())).thenReturn(Optional.of(assignment));
            when(workoutPlanExerciseRepository.findById(prescribed.getId())).thenReturn(Optional.of(prescribed));
            when(exerciseRelationshipRepository.findBySourceExerciseIdAndTargetExerciseIdAndRelationshipType(
                    original.getId(), substitute.getId(),
                    com.dev.quikkkk.modules.workout.enums.ExerciseRelationshipType.SUBSTITUTE))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> workoutLogService.createWorkoutLog(request))
                    .isInstanceOf(BusinessException.class)
                    .hasFieldOrPropertyWithValue("errorCode", ErrorCode.WORKOUT_LOG_ACCESS_DENIED);
            verify(workoutLogRepository, never()).save(any(WorkoutLog.class));
        }
    }

    @Test
    @DisplayName("Should reject logging against a closed assignment")
    void createWorkoutLog_WhenAssignmentIsCompleted_ThrowsInvalidAssignmentStatus() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn("user-id");

            ClientProfile client = createClient();
            Exercise exercise = Exercise.builder().id(UUID.randomUUID().toString()).active(true).build();
            ClientWorkoutPlan assignment = ClientWorkoutPlan.builder()
                    .id(UUID.randomUUID().toString())
                    .client(client)
                    .status(com.dev.quikkkk.modules.workout.enums.ClientWorkoutStatus.COMPLETED)
                    .build();

            LogWorkoutRequest request = LogWorkoutRequest.builder()
                    .exerciseId(exercise.getId())
                    .clientWorkoutPlanId(assignment.getId())
                    .build();

            when(exerciseRepository.findById(exercise.getId())).thenReturn(Optional.of(exercise));
            when(clientProfileUtils.getCurrentClientProfile()).thenReturn(client);
            when(clientWorkoutPlanRepository.findById(assignment.getId())).thenReturn(Optional.of(assignment));

            assertThatThrownBy(() -> workoutLogService.createWorkoutLog(request))
                    .isInstanceOf(BusinessException.class)
                    .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_ASSIGNMENT_STATUS);

            verify(workoutLogRepository, never()).save(any(WorkoutLog.class));
        }
    }

    @Test
    @DisplayName("Should get workout log by id")
    void getWorkoutLogById_WithValidId_ReturnsResponse() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::isTrainer).thenReturn(false);

            String logId = UUID.randomUUID().toString();
            WorkoutLog workoutLog = WorkoutLog.builder().id(logId).build();
            WorkoutLogResponse expected = WorkoutLogResponse.builder().id(logId).build();

            when(workoutLogRepository.findById(logId)).thenReturn(Optional.of(workoutLog));
            when(workoutLogMapper.toResponse(workoutLog)).thenReturn(expected);

            WorkoutLogResponse response = workoutLogService.getWorkoutLogById(logId);

            assertThat(response).isNotNull();
            assertThat(response.getId()).isEqualTo(logId);
        }
    }

    @Test
    @DisplayName("Should throw exception when workout log not found")
    void getWorkoutLogById_WithNonExistingId_ThrowsBusinessException() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::isTrainer).thenReturn(false);

            String logId = UUID.randomUUID().toString();
            when(workoutLogRepository.findById(logId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> workoutLogService.getWorkoutLogById(logId))
                    .isInstanceOf(BusinessException.class)
                    .hasFieldOrPropertyWithValue("errorCode", WORKOUT_LOG_NOT_FOUND);
        }
    }

    private ClientProfile createClient() {
        User user = User.builder().id(UUID.randomUUID().toString()).build();
        return ClientProfile.builder().id(UUID.randomUUID().toString()).user(user).build();
    }
}
