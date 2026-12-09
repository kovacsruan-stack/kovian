package com.dev.quikkkk.modules.membership.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.dev.quikkkk.modules.membership.repository.IMembershipRepository;
import com.dev.quikkkk.modules.membership.repository.IPaymentRepository;
import com.dev.quikkkk.modules.membership.service.impl.PaymentGatewayServiceImpl;
import com.dev.quikkkk.modules.user.utils.ClientProfileUtils;
import com.dev.quikkkk.modules.workout.repository.ITrainingSessionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PaymentGatewayWebhookContractTest {

    @Test
    void invalidSignatureIsPersistedButNeverCallsProvider() {
        var jdbc = mock(NamedParameterJdbcTemplate.class);
        when(jdbc.update(anyString(), any(SqlParameterSource.class))).thenReturn(1);

        var service = service(jdbc);
        ReflectionTestUtils.setField(service, "webhookSecret", "test-secret");

        service.processMercadoPagoWebhook(
            "evt-1", "payment", "pay-1",
            "ts=1,v1=invalid", "request-1", "{}");

        verify(jdbc, times(1)).update(anyString(), any(SqlParameterSource.class));
    }

    @Test
    void duplicateWebhookStopsBeforeProviderLookup() {
        var jdbc = mock(NamedParameterJdbcTemplate.class);
        when(jdbc.update(anyString(), any(SqlParameterSource.class))).thenReturn(0);

        var service = service(jdbc);
        ReflectionTestUtils.setField(service, "webhookSecret", "");

        service.processMercadoPagoWebhook(
            "evt-duplicate", "payment", "pay-duplicate",
            null, null, "{}");

        verify(jdbc, times(1)).update(anyString(), any(SqlParameterSource.class));
        verifyNoMoreInteractions(jdbc);
    }

    @Test
    void oversizedWebhookPayloadIsRejectedBeforePersistence() {
        var jdbc = mock(NamedParameterJdbcTemplate.class);
        var service = service(jdbc);
        var payload = "x".repeat(1024 * 1024 + 1);

        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
            service.processMercadoPagoWebhook(
                "evt-large", "payment", "pay-large",
                null, null, payload))
            .isInstanceOf(RuntimeException.class);

        verifyNoInteractions(jdbc);
    }

    @Test
    void oversizedWebhookMetadataIsRejectedBeforePersistence() {
        var jdbc = mock(NamedParameterJdbcTemplate.class);
        var service = service(jdbc);

        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
            service.processMercadoPagoWebhook(
                "e".repeat(181), "payment", "pay-1",
                null, null, "{}"))
            .isInstanceOf(RuntimeException.class);

        verifyNoInteractions(jdbc);
    }

    private PaymentGatewayServiceImpl service(NamedParameterJdbcTemplate jdbc) {
        return new PaymentGatewayServiceImpl(
            mock(IMembershipRepository.class),
            mock(IPaymentRepository.class),
            mock(IMembershipService.class),
            mock(ClientProfileUtils.class),
            jdbc,
            new ObjectMapper(),
            mock(ITrainingSessionRepository.class));
    }
}
