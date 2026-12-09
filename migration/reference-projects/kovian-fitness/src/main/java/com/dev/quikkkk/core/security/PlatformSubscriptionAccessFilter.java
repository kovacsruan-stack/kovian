package com.dev.quikkkk.core.security;

import com.dev.quikkkk.modules.membership.service.IPlatformSubscriptionService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Map;

@Component
@ConditionalOnBean(IPlatformSubscriptionService.class)
public class PlatformSubscriptionAccessFilter extends OncePerRequestFilter {
    private static final String SUBSCRIPTION_BASE_PATH = "/api/v1/platform-subscriptions";
    private static final String PLATFORM_PAYMENT_BASE_PATH = "/api/v1/platform-payments";
    private static final String[] PUBLIC_PATH_PREFIXES = {
            "/api/v1/auth/",
            "/api/v1/account-action/",
            "/api/v1/telegram/webhook",
            "/v3/api-docs/",
            "/swagger-ui/",
            "/swagger-resources/",
            "/webjars/",
            "/actuator/health",
            "/actuator/prometheus"
    };
    private final IPlatformSubscriptionService subscriptionService;
    private final ObjectMapper objectMapper;

    public PlatformSubscriptionAccessFilter(
            IPlatformSubscriptionService subscriptionService,
            ObjectMapper objectMapper) {
        this.subscriptionService = subscriptionService;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            filterChain.doFilter(request, response);
            return;
        }

        if (request.getRequestURI().startsWith(SUBSCRIPTION_BASE_PATH)
                || request.getRequestURI().startsWith(PLATFORM_PAYMENT_BASE_PATH)) {
            filterChain.doFilter(request, response);
            return;
        }

        if (!(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            filterChain.doFilter(request, response);
            return;
        }

        if (principal.roles().contains("ADMIN")) {
            filterChain.doFilter(request, response);
            return;
        }

        boolean requiresPlatformSubscription = principal.roles().stream()
                .anyMatch(role -> role.equals("CLIENT") || role.equals("TRAINER"));

        if (!requiresPlatformSubscription
                || subscriptionService.hasActiveSubscription(principal.id())) {
            filterChain.doFilter(request, response);
            return;
        }

        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), Map.of(
                "status", HttpServletResponse.SC_FORBIDDEN,
                "error", "PLATFORM_SUBSCRIPTION_REQUIRED",
                "message", "A assinatura da plataforma está pendente, expirada ou inexistente.",
                "timestamp", LocalDateTime.now().toString()
        ));
    }
}
