package com.dev.quikkkk.modules.ai;

import com.dev.quikkkk.modules.ai.dto.AIInsightResponse;
import com.dev.quikkkk.modules.ai.service.AIProviderClient;
import com.dev.quikkkk.modules.ai.service.InternalAIService;
import com.dev.quikkkk.modules.dashboard.dto.DashboardAnalyticsResponse;
import com.dev.quikkkk.modules.dashboard.service.IDashboardService;
import com.dev.quikkkk.modules.workout.repository.ITrainingSessionRepository;
import com.dev.quikkkk.core.security.UserPrincipal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Set;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InternalAIServiceTest {
    @Mock private IDashboardService dashboardService;
    @Mock private ITrainingSessionRepository trainingSessionRepository;
    @Mock private AIProviderClient providerClient;

    @BeforeEach
    void authenticateAsAdmin() {
        UserPrincipal principal = new UserPrincipal("test-admin", "admin@test.com", Set.of("ADMIN"));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private void stubAdminDashboard() {
        when(dashboardService.getDashboardAnalytics()).thenReturn(
                new DashboardAnalyticsResponse(1, 1, java.math.BigDecimal.ZERO, 0, java.util.List.of()));
    }

    private InternalAIService service(boolean enabled, String apiKey) {
        InternalAIService service = new InternalAIService(dashboardService, trainingSessionRepository, providerClient);
        ReflectionTestUtils.setField(service, "enabled", enabled);
        ReflectionTestUtils.setField(service, "model", "gpt-5.6-luna");
        return service;
    }

    @Test
    void shouldNotCallProviderWhenAiIsDisabled() {
        stubAdminDashboard();
        AIInsightResponse response = service(false, "").dailySummary();

        assertThat(response.isGeneratedByAI()).isFalse();
        assertThat(response.getContent()).contains("KOVI_AI_BASE_URL");
        verifyNoInteractions(providerClient);
    }

    @Test
    void shouldReturnGeneratedSummaryWhenProviderSucceeds() {
        stubAdminDashboard();
        when(providerClient.generate(anyString(), eq("gpt-5.6-luna"), anyString())).thenReturn("Resumo operacional gerado.");
        InternalAIService service = service(true, "test-key");

        AIInsightResponse response = service.dailySummary();

        assertThat(response.isGeneratedByAI()).isTrue();
        assertThat(response.getContent()).isEqualTo("Resumo operacional gerado.");
        verify(providerClient).generate(anyString(), eq("gpt-5.6-luna"), anyString());
    }

    @Test
    void shouldReturnSafeMessageWhenProviderFails() {
        stubAdminDashboard();
        when(providerClient.generate(anyString(), eq("gpt-5.6-luna"), anyString()))
                .thenThrow(new RuntimeException("provider down"));
        InternalAIService service = service(true, "test-key");

        AIInsightResponse response = service.dailySummary();

        assertThat(response.isGeneratedByAI()).isFalse();
        assertThat(response.getContent()).contains("Não foi possível gerar o insight agora");
    }
}
