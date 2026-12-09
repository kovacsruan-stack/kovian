package com.kovian.api.admin;

import com.kovian.api.admin.PlatformAdminAuthService.AuthenticatedPlatformAdmin;
import com.kovian.api.admin.PlatformAdminAuthService.PlatformAdminAuthenticationToken;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Resolves global platform administrator sessions from X-Kovian-Admin-Token
 * (or Authorization: Admin <token>) for /api/admin/** and /api/platform/releases/** routes.
 * Tenant OIDC Bearer tokens are never accepted as platform admin sessions.
 */
public class PlatformAdminAuthenticationFilter extends OncePerRequestFilter {
    private final PlatformAdminAuthService authService;

    public PlatformAdminAuthenticationFilter(PlatformAdminAuthService authService) {
        this.authService = authService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path == null || !(path.equals("/api/admin") || path.startsWith("/api/admin/")

            || path.equals("/api/platform/releases") || path.startsWith("/api/platform/releases/"));
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String rawToken = extractAdminToken(request);
        if (StringUtils.hasText(rawToken)) {
            Optional<AuthenticatedPlatformAdmin> authenticated = authService.authenticateSessionToken(rawToken);
            if (authenticated.isPresent()) {
                PlatformAdminAuthenticationToken authentication =
                    new PlatformAdminAuthenticationToken(authenticated.get(), rawToken.trim());
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        }
        filterChain.doFilter(request, response);
    }

    public static String extractAdminToken(HttpServletRequest request) {
        String headerToken = request.getHeader(PlatformAdminAuthService.ADMIN_TOKEN_HEADER);
        if (StringUtils.hasText(headerToken)) {
            return headerToken.trim();
        }
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (StringUtils.hasText(authorization) && authorization.regionMatches(true, 0, "Admin ", 0, 6)) {
            return authorization.substring(6).trim();
        }
        return null;
    }
}
