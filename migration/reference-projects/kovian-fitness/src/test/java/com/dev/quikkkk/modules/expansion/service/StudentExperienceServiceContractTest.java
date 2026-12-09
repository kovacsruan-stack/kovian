package com.dev.quikkkk.modules.expansion.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.user.service.TrainerClientAccessPolicy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentExperienceServiceContractTest {
    @Mock NamedParameterJdbcTemplate jdbc;
    @Mock TrainerClientAccessPolicy access;
    @Mock com.dev.quikkkk.modules.workout.service.IClientWorkoutPlanService workoutPlans;

    @Test
    void studentHomeReturnsTodayWorkoutContractWithoutWritingOperationalState() {
        UserPrincipal client = new UserPrincipal("user-1", "client@test", Set.of("CLIENT"));
        when(jdbc.queryForObject(contains("client_profiles"), anyMap(), eq(String.class))).thenReturn("client-1");
        when(jdbc.queryForObject(contains("COUNT(DISTINCT"), anyMap(), eq(Integer.class))).thenReturn(0);
        when(jdbc.queryForObject(contains("COUNT(*)"), anyMap(), eq(Integer.class))).thenReturn(0);
        when(jdbc.queryForMap(anyString(), anyMap())).thenReturn(Map.of("id", "client-1", "first_name", "Aluno"));
        when(jdbc.queryForList(anyString(), anyMap())).thenReturn(List.of());
        when(workoutPlans.getMyActiveAssignments()).thenReturn(List.of());
        var service = new StudentExperienceService(jdbc, access, workoutPlans);
        Map<String,Object> home = service.home(client);
        assertThat(home.get("today")).isInstanceOf(Map.class);
        assertThat((Map<String,Object>) home.get("today")).containsEntry("checkin_done", false).containsEntry("workouts_completed", 0).containsEntry("feedback_submitted", false);
        assertThat((Map<String,Object>) home.get("todayWorkout")).containsEntry("available", false);
        verify(workoutPlans).getMyActiveAssignments();
        verifyNoMoreInteractions(workoutPlans);
    }

    @Test
    void trainerCannotReadAnotherStudentSnapshotWithoutOperationalAccess() {
        UserPrincipal trainer = new UserPrincipal("trainer-1", "trainer@test", Set.of("TRAINER"));
        when(access.hasOperationalAccess("trainer-1", "client-2")).thenReturn(false);
        var service = new StudentExperienceService(jdbc, access, workoutPlans);
        assertThatThrownBy(() -> service.client(trainer, "client-2")).isInstanceOf(BusinessException.class);
        verifyNoInteractions(jdbc, workoutPlans);
    }
}