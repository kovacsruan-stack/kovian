package com.dev.quikkkk.modules.ai.service;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.ai.dto.AIActionSuggestionResponse;
import com.dev.quikkkk.modules.ai.dto.AIInsightResponse;
import com.dev.quikkkk.modules.ai.dto.AIMessageDraftRequest;
import com.dev.quikkkk.modules.dashboard.service.IDashboardService;
import com.dev.quikkkk.modules.user.dto.response.ClientAnalyticsResponse;
import com.dev.quikkkk.modules.user.service.TrainerClientAccessPolicy;
import com.dev.quikkkk.modules.workout.repository.ITrainingSessionRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class InternalAIServiceTest {
    private IDashboardService dashboardService;
    private ITrainingSessionRepository sessionRepository;
    private TrainerClientAccessPolicy trainerClientAccessPolicy;
    private AIProviderClient providerClient;
    private SimpleMeterRegistry meterRegistry;
    private InternalAIService service;

    @BeforeEach
    void setUp() {
        dashboardService = mock(IDashboardService.class);
        sessionRepository = mock(ITrainingSessionRepository.class);
        trainerClientAccessPolicy = mock(TrainerClientAccessPolicy.class);
        providerClient = mock(AIProviderClient.class);
        meterRegistry = new SimpleMeterRegistry();
        service = new InternalAIService(
                dashboardService,
                sessionRepository,
                trainerClientAccessPolicy,
                providerClient,
                null,
                null,
                null,
                null);
        ReflectionTestUtils.setField(service, "meterRegistry", meterRegistry);
        ReflectionTestUtils.setField(service, "enabled", true);
        ReflectionTestUtils.setField(service, "model", "test-model");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        meterRegistry.close();
    }

    @Test
    void trainerCanGenerateInsightForLinkedStudent() {
        authenticate("trainer-1", "TRAINER");
        when(trainerClientAccessPolicy.hasOperationalAccess("trainer-1", "client-1")).thenReturn(true);
        when(sessionRepository.existsSessionWithTrainerUserAndClient("trainer-1", "client-1")).thenReturn(true);
        when(sessionRepository.countCompletedSessionsByClient("client-1")).thenReturn(8L);
        when(sessionRepository.countFutureScheduledSessionsByClient("client-1")).thenReturn(2L);
        when(sessionRepository.findNextScheduledSessionByClient("client-1")).thenReturn(null);
        when(dashboardService.clientAnalyticsById("client-1")).thenReturn(ClientAnalyticsResponse.builder()
                .clientId("client-1").fullName("Aluno Teste").totalVisits(10).missedSessions(1).build());
        when(providerClient.generate(anyString(), eq("test-model"), anyString())).thenReturn("Insight operacional");

        AIInsightResponse response = service.studentInsight("client-1");

        assertThat(response.isGeneratedByAI()).isTrue();
        assertThat(response.getContent()).isEqualTo("Insight operacional");
        verify(providerClient).generate(contains("sessões concluídas: 8"), eq("test-model"), anyString());
        assertThat(meterRegistry.counter("fithub.ai.generations", "type", "student_insight", "result", "success").count()).isEqualTo(1);
    }

    @Test
    void trainerCannotGenerateInsightForUnlinkedStudent() {
        authenticate("trainer-1", "TRAINER");
        when(sessionRepository.existsSessionWithTrainerUserAndClient("trainer-1", "client-2")).thenReturn(false);

        assertThatThrownBy(() -> service.studentInsight("client-2"))
                .isInstanceOf(RuntimeException.class);

        verifyNoInteractions(dashboardService, providerClient);
    }

    @Test
    void trainerGetsOnlyRelevantAssistedActions() {
        authenticate("trainer-1", "TRAINER");
        when(trainerClientAccessPolicy.hasOperationalAccess("trainer-1", "client-1")).thenReturn(true);
        when(sessionRepository.existsSessionWithTrainerUserAndClient("trainer-1", "client-1")).thenReturn(true);
        when(dashboardService.clientAnalyticsById("client-1")).thenReturn(ClientAnalyticsResponse.builder()
                .clientId("client-1").fullName("Aluno Teste").totalVisits(10).missedSessions(2).build());
        when(sessionRepository.countFutureScheduledSessionsByClient("client-1")).thenReturn(0L);
        when(sessionRepository.findNextScheduledSessionByClient("client-1")).thenReturn(null);

        List<AIActionSuggestionResponse> actions = service.studentActions("client-1");

        assertThat(actions).extracting(AIActionSuggestionResponse::getCode)
                .containsExactly("FOLLOW_UP_ATTENDANCE", "CHECK_NEXT_BOOKING", "DRAFT_FOLLOW_UP");
        assertThat(actions.get(0).isRequiresHumanReview()).isFalse();
        assertThat(actions.get(1).isRequiresHumanReview()).isFalse();
        assertThat(actions.get(2).isRequiresHumanReview()).isTrue();
        verifyNoInteractions(providerClient);
    }

    @Test
    void trainerCannotGetAssistedActionsForUnlinkedStudent() {
        authenticate("trainer-1", "TRAINER");
        when(sessionRepository.existsSessionWithTrainerUserAndClient("trainer-1", "client-2")).thenReturn(false);

        assertThatThrownBy(() -> service.studentActions("client-2"))
                .isInstanceOf(RuntimeException.class);
        verifyNoInteractions(dashboardService, providerClient);
    }

    @Test
    void adminCanGenerateMessageDraft() {
        authenticate("admin-1", "ADMIN");
        when(sessionRepository.countCompletedSessionsByClient("client-1")).thenReturn(12L);
        when(sessionRepository.countFutureScheduledSessionsByClient("client-1")).thenReturn(1L);
        when(sessionRepository.findNextScheduledSessionByClient("client-1")).thenReturn(null);
        when(dashboardService.clientAnalyticsById("client-1")).thenReturn(ClientAnalyticsResponse.builder()
                .clientId("client-1").fullName("Aluno Teste").totalVisits(15).missedSessions(2).build());
        when(providerClient.generate(anyString(), eq("test-model"), anyString())).thenReturn("Oi! Vamos manter o ritmo esta semana?");

        AIMessageDraftRequest request = new AIMessageDraftRequest("acompanhar frequência", "amigável");
        AIInsightResponse response = service.messageDraft("client-1", request);

        assertThat(response.isGeneratedByAI()).isTrue();
        assertThat(response.getContent()).contains("Vamos manter");
        verify(providerClient).generate(contains("sessões futuras agendadas: 1"), eq("test-model"), anyString());
    }

    @Test
    void disabledAIDoesNotCallProviderAndRecordsMetric() {
        authenticate("admin-1", "ADMIN");
        ReflectionTestUtils.setField(service, "enabled", false);
        when(dashboardService.clientAnalyticsById("client-1")).thenReturn(ClientAnalyticsResponse.builder()
                .clientId("client-1").fullName("Aluno Teste").totalVisits(1).missedSessions(0).build());
        when(sessionRepository.countCompletedSessionsByClient("client-1")).thenReturn(1L);
        when(sessionRepository.countFutureScheduledSessionsByClient("client-1")).thenReturn(0L);

        AIInsightResponse response = service.studentInsight("client-1");

        assertThat(response.isGeneratedByAI()).isFalse();
        verifyNoInteractions(providerClient);
        assertThat(meterRegistry.counter("fithub.ai.generations", "type", "student_insight", "result", "disabled").count()).isEqualTo(1);
    }

    private void authenticate(String userId, String role) {
        UserPrincipal principal = new UserPrincipal(userId, userId + "@example.com", Set.of(role));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, Set.of()));
    }
}
