package com.kovian.api.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.HandlerMapping;

class TenantTransactionAspectTest {
    private final TenantTransactionExecutor executor = mock(TenantTransactionExecutor.class);
    private final TenantTransactionAspect aspect = new TenantTransactionAspect(executor);

    @AfterEach
    void clearRequestAndSecurityContext() {
        RequestContextHolder.resetRequestAttributes();
        SecurityContextHolder.clearContext();
    }

    @Test
    void rejectsRequestsWithoutValidatedJwtIdentity() {
        RequestContextHolder.setRequestAttributes(requestAttributes("acme"));
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken("user", "credentials"));
        assertThrows(AccessDeniedException.class, () -> aspect.executeInTenantTransaction(mock(ProceedingJoinPoint.class)));
    }

    @Test
    void rejectsMissingTenantRouteVariable() {
        JwtAuthenticationToken jwt = jwt();
        SecurityContextHolder.getContext().setAuthentication(jwt);
        RequestContextHolder.setRequestAttributes(requestAttributes(null));
        assertThrows(AccessDeniedException.class, () -> aspect.executeInTenantTransaction(mock(ProceedingJoinPoint.class)));
    }

    @Test
    void executesControllerInsideValidatedTenantTransaction() throws Throwable {
        JwtAuthenticationToken jwt = jwt();
        SecurityContextHolder.getContext().setAuthentication(jwt);
        RequestContextHolder.setRequestAttributes(requestAttributes("acme"));
        ProceedingJoinPoint invocation = mock(ProceedingJoinPoint.class);
        when(invocation.proceed()).thenReturn("ok");
        when(executor.executeForTenant(eq(jwt), eq("acme"), any())).thenAnswer(call -> {
            @SuppressWarnings("unchecked")
            Function<TenantAccessService.TenantMembership, Object> work = call.getArgument(2);
            return work.apply(new TenantAccessService.TenantMembership(
                java.util.UUID.randomUUID(), "acme", "OWNER", java.util.UUID.randomUUID()));
        });

        assertEquals("ok", aspect.executeInTenantTransaction(invocation));
        verify(executor).executeForTenant(eq(jwt), eq("acme"), any());
    }

    private static JwtAuthenticationToken jwt() {
        Jwt token = Jwt.withTokenValue("test-token")
            .header("alg", "RS256")
            .issuer("https://identity.example.test")
            .subject("user-123")
            .build();
        return new JwtAuthenticationToken(token, List.of(), "user-123");
    }

    private static ServletRequestAttributes requestAttributes(String tenantSlug) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (tenantSlug != null) {
            request.setAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE, Map.of("tenantSlug", tenantSlug));
        } else {
            request.setAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE, Map.of());
        }
        return new ServletRequestAttributes(request);
    }
}
