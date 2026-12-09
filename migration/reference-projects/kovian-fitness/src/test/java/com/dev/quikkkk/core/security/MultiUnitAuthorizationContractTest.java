package com.dev.quikkkk.core.security;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.modules.expansion.service.BusinessUnitAccessPolicy;
import com.dev.quikkkk.modules.expansion.service.OperationalPermissionService;
import com.dev.quikkkk.modules.expansion.service.TeamPermissionPolicy;
import com.dev.quikkkk.modules.expansion.service.TeamScaleOperationsService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MultiUnitAuthorizationContractTest {

    private static final UserPrincipal TRAINER = new UserPrincipal("user-a", "trainer-a@test", Set.of("TRAINER"));
    private static final UserPrincipal ADMIN = new UserPrincipal("admin", "admin@test", Set.of("ADMIN"));

    @Mock NamedParameterJdbcTemplate jdbc;
    @Mock TeamScaleOperationsService scaleOperations;

    @Test
    void businessUnitHeaderMustNotSilentlyFallbackWhenRequestedUnitIsInaccessible() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Business-Unit-Id", "unit-b");

        BusinessUnitAccessPolicy policy = new BusinessUnitAccessPolicy(jdbc, request);

        doReturn(false).when(jdbc).queryForObject(
                contains("business_units"),
                any(MapSqlParameterSource.class),
                eq(Boolean.class)
        );

        assertThatThrownBy(() -> policy.resolve(TRAINER))
                .isInstanceOf(BusinessException.class);

    }

    @Test
    void teamPermissionMustRemainScopedToResolvedBusinessUnit() {
        BusinessUnitAccessPolicy units = mock(BusinessUnitAccessPolicy.class);
        TeamPermissionPolicy policy = new TeamPermissionPolicy(jdbc, units, scaleOperations);

        when(units.resolve(TRAINER)).thenReturn("unit-a");
        when(scaleOperations.hasDelegatedPermission(TRAINER, "MANAGE_QUEUE")).thenReturn(false);
        doReturn(false).when(jdbc).queryForObject(anyString(), any(MapSqlParameterSource.class), eq(Boolean.class));

        assertThat(policy.has(TRAINER, "MANAGE_QUEUE")).isFalse();

        verify(scaleOperations).hasDelegatedPermission(TRAINER, "MANAGE_QUEUE");
    }

    @Test
    void trainerWithoutUnitPermissionCannotUseGlobalTrainerRoleAsBypass() {
        BusinessUnitAccessPolicy units = mock(BusinessUnitAccessPolicy.class);
        TeamPermissionPolicy policy = new TeamPermissionPolicy(jdbc, units, scaleOperations);

        when(units.resolve(TRAINER)).thenReturn("unit-a");
        when(scaleOperations.hasDelegatedPermission(TRAINER, "FINANCE_WRITE")).thenReturn(false);
        doReturn(false).when(jdbc).queryForObject(anyString(), any(MapSqlParameterSource.class), eq(Boolean.class));

        assertThat(policy.has(TRAINER, "FINANCE_WRITE")).isFalse();
    }

    @Test
    void operationalPermissionUsesUnitScopedMembershipAndDelegation() {
        BusinessUnitAccessPolicy units = mock(BusinessUnitAccessPolicy.class);
        OperationalPermissionService service = new OperationalPermissionService(jdbc, scaleOperations, units);

        when(units.resolve(TRAINER)).thenReturn("unit-a");
        when(scaleOperations.hasDelegatedPermission(TRAINER, "QUEUE_WRITE")).thenReturn(false);
        when(jdbc.queryForObject(anyString(), any(MapSqlParameterSource.class), eq(Boolean.class)))
                .thenReturn(false);

        assertThat(service.hasPermission(TRAINER, "QUEUE_WRITE")).isFalse();

        verify(scaleOperations).hasDelegatedPermission(TRAINER, "QUEUE_WRITE");
    }

    @Test
    void adminRemainsGloballyAuthorizedForOperationalPermission() {
        BusinessUnitAccessPolicy units = mock(BusinessUnitAccessPolicy.class);
        OperationalPermissionService service = new OperationalPermissionService(jdbc, scaleOperations, units);

        assertThat(service.hasPermission(ADMIN, "ANY_PERMISSION")).isTrue();

        verifyNoInteractions(units, scaleOperations, jdbc);
    }
}
