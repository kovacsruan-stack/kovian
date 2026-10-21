package com.kovian.api.tenant;

import java.util.Map;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** Applies tenant context to every database operation made during marked controller requests. */
@Aspect
@Component
public class TenantTransactionAspect {
    private final TenantTransactionExecutor executor;

    public TenantTransactionAspect(TenantTransactionExecutor executor) {
        this.executor = executor;
    }

    @Around("@within(com.kovian.api.tenant.TenantScoped) || @annotation(com.kovian.api.tenant.TenantScoped)")
    public Object executeInTenantTransaction(ProceedingJoinPoint invocation) throws Throwable {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwt) || jwt.getToken() == null) {
            throw new AccessDeniedException("Validated bearer identity is required for tenant-scoped operations.");
        }

        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            throw new AccessDeniedException("Tenant-scoped operation requires an active HTTP request.");
        }
        Object variables = attributes.getRequest().getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        if (!(variables instanceof Map<?, ?> pathVariables)
                || !(pathVariables.get("tenantSlug") instanceof String tenantSlug)
                || tenantSlug.isBlank()) {
            throw new AccessDeniedException("Tenant-scoped route is missing a valid tenant identifier.");
        }

        try {
            return executor.executeForTenant(jwt, tenantSlug, membership -> {
                try {
                    return invocation.proceed();
                } catch (Throwable failure) {
                    throw new TenantInvocationFailure(failure);
                }
            });
        } catch (TenantInvocationFailure failure) {
            throw failure.getCause();
        }
    }

    private static final class TenantInvocationFailure extends RuntimeException {
        private TenantInvocationFailure(Throwable cause) {
            super(cause);
        }
    }
}