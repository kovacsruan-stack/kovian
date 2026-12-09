package com.kovian.api.customer;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import java.sql.ResultSet;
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

class CustomerControllerTest {

    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final TenantAccessService tenantAccess = mock(TenantAccessService.class);
    private final Student360Service student360Service = mock(Student360Service.class);
    private final CustomerController controller = new CustomerController(jdbc, tenantAccess, student360Service);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private void authenticate() {
        Jwt jwt = Jwt.withTokenValue("token")
            .header("alg", "none")
            .claim("sub", "user-1")
            .claim("iss", "https://issuer.example.com")
            .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }

    @Test
    void unauthenticatedStudent360FailsClosed() {
        UUID customerId = UUID.randomUUID();
        assertThrows(AccessDeniedException.class, () -> controller.getStudent360("studio-rk", customerId));
        verifyNoInteractions(jdbc, tenantAccess, student360Service);
    }

    @Test
    void viewerRoleCannotAccessStudent360() {
        authenticate();
        UUID tenantId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();

        when(tenantAccess.resolveActiveMembership(any(), eq("studio-rk")))
            .thenReturn(new TenantMembership(tenantId, "studio-rk", "VIEWER"));

        assertThrows(AccessDeniedException.class, () -> controller.getStudent360("studio-rk", customerId));
        verifyNoInteractions(student360Service);
    }

    @Test
    void staffAndOwnerRolesCanAccessStudent360() {
        authenticate();
        UUID tenantId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();

        when(tenantAccess.resolveActiveMembership(any(), eq("studio-rk")))
            .thenReturn(new TenantMembership(tenantId, "studio-rk", "STAFF"));

        // Mock customer existence check in getOne
        when(jdbc.query(anyString(), any(RowMapper.class), eq(tenantId), eq(customerId)))
            .thenAnswer(inv -> {
                RowMapper<?> mapper = inv.getArgument(1);
                ResultSet rs = mock(ResultSet.class);
                when(rs.getObject("id", UUID.class)).thenReturn(customerId);
                when(rs.getString("full_name")).thenReturn("Aluno Teste");
                when(rs.getString("email")).thenReturn("aluno@teste.com");
                when(rs.getString("phone")).thenReturn("11999998888");
                when(rs.getString("status")).thenReturn("ACTIVE");
                when(rs.getString("notes")).thenReturn("");
                return List.of(mapper.mapRow(rs, 1));
            });

        when(student360Service.getStudent360(tenantId, customerId, "studio-rk"))
            .thenReturn(mock(Student360DTOs.Student360View.class));

        var view = controller.getStudent360("studio-rk", customerId);
        assertNotNull(view);
    }
}
