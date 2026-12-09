package com.kovian.api.trainer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

class MfitIntegrationAdapterServiceTest {

    @Test
    void readOnlyCapabilityCannotCreateMutationPreviewOrTouchPersistence() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        MfitIntegrationAdapterService service = new MfitIntegrationAdapterService(
            new MfitCapabilityCatalog(),
            null,
            jdbc,
            new ObjectMapper()
        );

        ResponseStatusException error = assertThrows(
            ResponseStatusException.class,
            () -> service.createPreview(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "clients.profile.read",
                "Consultar perfil MFIT",
                Map.of("customerId", UUID.randomUUID().toString()),
                "readonly-capability-idempotency-001"
            )
        );

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        assertEquals("Read-only MFIT capabilities cannot create mutation previews.", error.getReason());
        verifyNoInteractions(jdbc);
    }
}
