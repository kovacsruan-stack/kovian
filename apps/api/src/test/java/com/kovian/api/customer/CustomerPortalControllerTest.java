package com.kovian.api.customer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class CustomerPortalControllerTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final TenantAccessService tenantAccess = mock(TenantAccessService.class);
    private final CustomerPortalRateLimiter rateLimiter = mock(CustomerPortalRateLimiter.class);
    private final CustomerPortalController controller = new CustomerPortalController(jdbc, tenantAccess, rateLimiter);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void unauthenticatedInvitationFailsBeforeDatabaseAccess() {
        assertThrows(AccessDeniedException.class,
            () -> controller.invite("tenant", UUID.randomUUID()));
        verifyNoInteractions(jdbc, tenantAccess);
    }

    @Test
    void viewerCannotCreatePortalInvitation() {
        authenticate(true);
        when(tenantAccess.resolveActiveMembership(any(), eq("tenant")))
            .thenReturn(new TenantMembership(UUID.randomUUID(), "tenant", "VIEWER"));

        assertThrows(AccessDeniedException.class,
            () -> controller.invite("tenant", UUID.randomUUID()));
        verifyNoInteractions(jdbc);
    }

    @Test
    void invitationRedemptionRequiresIssuerVerifiedEmailBeforeDatabaseAccess() {
        authenticate(false);

        assertThrows(AccessDeniedException.class,
            () -> controller.redeem(new CustomerPortalController.RedeemInvitationRequest("a".repeat(43))));
        verifyNoInteractions(jdbc, tenantAccess);
    }

    @Test
    void monthlyAttendanceAggregatesIndividualAndGroupRecordsWithinTenantScope() throws Exception {
        UUID tenantId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        authenticate(false);

        when(jdbc.query(anyString(), any(RowMapper.class), any(Object[].class))).thenAnswer(invocation -> {
            String sql = invocation.getArgument(0);
            RowMapper<?> mapper = invocation.getArgument(1);

            if (sql.contains("FROM customer_portal_identities")) {
                return List.of(new CustomerPortalController.PortalProfile(
                    tenantId.toString(), "studio-rk", customerId.toString(), "Student", "student@example.com"));
            }

            if (sql.contains("FROM membership_contracts")) {
                ResultSet resultSet = mock(ResultSet.class);
                when(resultSet.getString("plan_name")).thenReturn("Plano 8 aulas");
                when(resultSet.getObject("monthly_class_target", Integer.class)).thenReturn(8);
                return List.of(mapper.mapRow(resultSet, 0));
            }

            if (sql.contains("event_id")) {
                ResultSet resultSet = mock(ResultSet.class);
                when(resultSet.getObject("event_id", UUID.class)).thenReturn(UUID.randomUUID());
                when(resultSet.getString("class_name")).thenReturn("Funcional em grupo");
                when(resultSet.getTimestamp("starts_at"))
                    .thenReturn(Timestamp.from(Instant.parse("2026-11-05T12:00:00Z")));
                when(resultSet.getTimestamp("ends_at"))
                    .thenReturn(Timestamp.from(Instant.parse("2026-11-05T13:00:00Z")));
                when(resultSet.getString("event_type")).thenReturn("GROUP");
                when(resultSet.getString("attendance_status")).thenReturn("ATTENDED");
                return List.of(mapper.mapRow(resultSet, 0));
            }

            throw new AssertionError("Unexpected customer portal query: " + sql);
        });

        when(jdbc.queryForObject(anyString(), eq(String.class), any(Object[].class)))
            .thenReturn("America/Sao_Paulo");
        when(jdbc.queryForObject(anyString(), any(RowMapper.class), any(Object[].class)))
            .thenAnswer(invocation -> {
                RowMapper<?> mapper = invocation.getArgument(1);
                ResultSet resultSet = mock(ResultSet.class);
                when(resultSet.getInt("attended_count")).thenReturn(3);
                when(resultSet.getInt("missed_count")).thenReturn(2);
                return mapper.mapRow(resultSet, 0);
            });

        CustomerPortalController.PortalMonthlyAttendance summary =
            controller.monthlyAttendance("studio-rk", "2026-11", null);

        assertEquals("2026-11", summary.month());
        assertEquals("America/Sao_Paulo", summary.timezone());
        assertEquals("Plano 8 aulas", summary.planName());
        assertEquals(8, summary.monthlyClassTarget());
        assertEquals(3, summary.attendedCount());
        assertEquals(2, summary.missedCount());
        assertEquals(5, summary.remainingCount());
        assertFalse(summary.goalReached());
        assertEquals(1, summary.records().size());
        assertEquals("GROUP", summary.records().get(0).type());
        assertEquals("ATTENDED", summary.records().get(0).status());

        verify(jdbc).query(
            argThat(sql -> sql.contains("FROM bookings")
                && sql.contains("FROM session_enrollments")
                && sql.contains("UNION ALL")
                && sql.contains("b.tenant_id = ? AND b.customer_id = ?")
                && sql.contains("e.tenant_id = ? AND e.customer_id = ?")
                && sql.contains("b.status IN ('COMPLETED', 'NO_SHOW')")
                && sql.contains("e.status IN ('ATTENDED', 'NO_SHOW')")),
            any(RowMapper.class),
            any(Object[].class));
    }
    @Test
    void monthlyAttendanceKeepsLegacyContractsWithoutMonthlyTargetUnconfigured() throws Exception {
        UUID tenantId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        authenticate(false);

        when(jdbc.query(anyString(), any(RowMapper.class), any(Object[].class))).thenAnswer(invocation -> {
            String sql = invocation.getArgument(0);

            if (sql.contains("FROM customer_portal_identities")) {
                return List.of(new CustomerPortalController.PortalProfile(
                    tenantId.toString(), "studio-rk", customerId.toString(), "Legacy Student", "legacy@example.com"));
            }

            if (sql.contains("FROM membership_contracts")) {
                return List.of();
            }

            if (sql.contains("event_id")) {
                return List.of();
            }

            throw new AssertionError("Unexpected customer portal query: " + sql);
        });

        when(jdbc.queryForObject(anyString(), eq(String.class), any(Object[].class)))
            .thenReturn("America/Sao_Paulo");
        when(jdbc.queryForObject(anyString(), any(RowMapper.class), any(Object[].class)))
            .thenAnswer(invocation -> {
                RowMapper<?> mapper = invocation.getArgument(1);
                ResultSet resultSet = mock(ResultSet.class);
                when(resultSet.getInt("attended_count")).thenReturn(2);
                when(resultSet.getInt("missed_count")).thenReturn(1);
                return mapper.mapRow(resultSet, 0);
            });

        CustomerPortalController.PortalMonthlyAttendance summary =
            controller.monthlyAttendance("studio-rk", "2026-11", null);

        assertEquals(2, summary.attendedCount());
        assertEquals(1, summary.missedCount());
        assertNull(summary.monthlyClassTarget());
        assertNull(summary.remainingCount());
        assertFalse(summary.goalReached());
    }
    private static void authenticate(boolean emailVerified) {
        Jwt jwt = Jwt.withTokenValue("test-token")
            .header("alg", "RS256")
            .issuer("https://identity.example")
            .subject("customer-subject")
            .claim("email", "customer@example.com")
            .claim("email_verified", emailVerified)
            .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
    }
}
