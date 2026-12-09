package com.kovian.api.trainer;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AssessmentTokenServiceTest {

    private JdbcTemplate jdbcTemplate;
    private AssessmentTokenService tokenService;

    @BeforeEach
    void setUp() {
        jdbcTemplate = mock(JdbcTemplate.class);
        tokenService = new AssessmentTokenService(jdbcTemplate);
    }

    @Test
    @DisplayName("Issues token, generates 64-char hex string, and stores only SHA-256 hash")
    void issuesTokenAndStoresHash() {
        UUID tenantId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();

        when(jdbcTemplate.update(anyString(), any(), any(), any(), any(), any(), any()))
            .thenReturn(1);

        var result = tokenService.issueToken(tenantId, customerId, "CHECKIN", Duration.ofDays(7));

        assertNotNull(result);
        assertNotNull(result.rawToken());
        assertEquals(64, result.rawToken().length(), "Raw token must be 32 bytes hex = 64 characters");
        assertEquals("CHECKIN", result.formType());

        ArgumentCaptor<String> hashCaptor = ArgumentCaptor.forClass(String.class);
        verify(jdbcTemplate).update(
            anyString(),
            eq(result.tokenId()),
            eq(tenantId),
            eq(customerId),
            hashCaptor.capture(),
            eq("CHECKIN"),
            any(Timestamp.class)
        );

        String storedHash = hashCaptor.getValue();
        assertEquals(AssessmentTokenService.hashToken(result.rawToken()), storedHash);
        assertNotEquals(result.rawToken(), storedHash, "Raw token must never be stored in plain text");
    }

    @Test
    @DisplayName("Rejects validation when token is already used (single use)")
    void rejectsUsedToken() {
        String rawToken = "a".repeat(64);
        UUID tokenId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();

        var mockRow = new AssessmentTokenService.TokenValidationResult(
            tokenId, tenantId, customerId, "CHECKIN", "Carlos", false, "Este formulário já foi respondido e não pode ser reutilizado."
        );

        when(jdbcTemplate.query(anyString(), any(RowMapper.class), eq(AssessmentTokenService.hashToken(rawToken))))
            .thenReturn(List.of(mockRow));

        var val = tokenService.validateToken(rawToken);
        assertFalse(val.valid());
        assertTrue(val.rejectionReason().contains("já foi respondido"));
    }

    @Test
    @DisplayName("Consumes token atomically with single-use guard")
    void consumesTokenAtomically() {
        UUID tokenId = UUID.randomUUID();
        when(jdbcTemplate.update(contains("used_at = now()"), eq(tokenId), eq("CHECKIN"))).thenReturn(1);

        boolean consumed = tokenService.consumeToken(tokenId, "CHECKIN");
        assertTrue(consumed);
        verify(jdbcTemplate).update(
            argThat(sql -> sql.contains("form_type = ?") && sql.contains("expires_at > now()") && sql.contains("used_at IS NULL")),
            eq(tokenId),
            eq("CHECKIN")
        );
    }
    @Test
    @DisplayName("Rejects unsupported form types and token lifetimes outside policy")
    void rejectsInvalidIssuancePolicy() {
        UUID tenantId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();

        assertThrows(IllegalArgumentException.class,
            () -> tokenService.issueToken(tenantId, customerId, "ADMIN", Duration.ofDays(1)));
        assertThrows(IllegalArgumentException.class,
            () -> tokenService.issueToken(tenantId, customerId, "CHECKIN", Duration.ofSeconds(30)));
        verifyNoInteractions(jdbcTemplate);
    }

    @Test
    @DisplayName("Does not consume a token when the form type is invalid")
    void refusesInvalidExpectedFormType() {
        assertFalse(tokenService.consumeToken(UUID.randomUUID(), "ADMIN"));
        verifyNoInteractions(jdbcTemplate);
    }
}
