package com.dev.quikkkk.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.mapper.MessageMapper;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.user.entity.TrainerProfile;
import com.dev.quikkkk.modules.user.entity.User;
import com.dev.quikkkk.modules.user.repository.ITrainerProfileRepository;
import com.dev.quikkkk.modules.workout.dto.request.WorkoutTemplateNameRequest;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutPlanResponse;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlan;
import com.dev.quikkkk.modules.workout.mapper.WorkoutPlanMapper;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanRepository;
import com.dev.quikkkk.modules.workout.service.IWorkoutPlanService;
import com.dev.quikkkk.modules.workout.service.impl.WorkoutTemplateServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WorkoutTemplateServiceImplTest {

    @Mock private IWorkoutPlanRepository workoutPlanRepository;
    @Mock private ITrainerProfileRepository trainerProfileRepository;
    @Mock private IWorkoutPlanService workoutPlanService;
    @Mock private WorkoutPlanMapper workoutPlanMapper;

    @Test
    void getMyTemplates_UsesCurrentTrainerAndReturnsOnlyTemplates() {
        User trainerUser = User.builder().id("user-1").build();
        TrainerProfile trainer = TrainerProfile.builder().id("trainer-1").user(trainerUser).build();
        WorkoutPlan template = WorkoutPlan.builder().id("template-1").template(true).build();
        WorkoutPlanResponse response = WorkoutPlanResponse.builder().id("template-1").build();

        when(trainerProfileRepository.findTrainerProfileByUserId("user-1")).thenReturn(Optional.of(trainer));
        when(workoutPlanRepository.findByTrainerIdAndTemplateTrue(eq("trainer-1"), any()))
                .thenReturn(new PageImpl<>(List.of(template), PageRequest.of(0, 20), 1));
        when(workoutPlanMapper.toResponse(template)).thenReturn(response);

        WorkoutTemplateServiceImpl service = new WorkoutTemplateServiceImpl(
                workoutPlanRepository, trainerProfileRepository, workoutPlanService, workoutPlanMapper);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn("user-1");

            var result = service.getMyTemplates(0, 20);

            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getContent().getFirst().getId()).isEqualTo("template-1");
        }
    }

    @Test
    void saveAsTemplate_RejectsExistingTemplate() {
        User trainerUser = User.builder().id("user-1").build();
        TrainerProfile trainer = TrainerProfile.builder().id("trainer-1").user(trainerUser).build();
        WorkoutPlan source = WorkoutPlan.builder()
                .id("plan-1")
                .trainer(trainer)
                .template(true)
                .build();

        when(workoutPlanRepository.findById("plan-1")).thenReturn(Optional.of(source));

        WorkoutTemplateServiceImpl service = new WorkoutTemplateServiceImpl(
                workoutPlanRepository, trainerProfileRepository, workoutPlanService, workoutPlanMapper);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getCurrentUserId).thenReturn("user-1");

            org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                    service.saveAsTemplate("plan-1", new WorkoutTemplateNameRequest("Já é modelo")))
                    .isInstanceOf(BusinessException.class);

            verifyNoInteractions(workoutPlanService);
        }
    }
}
