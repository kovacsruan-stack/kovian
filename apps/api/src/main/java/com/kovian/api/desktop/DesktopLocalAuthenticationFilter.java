package com.kovian.api.desktop;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Authenticates requests carrying {@code X-Kovian-Desktop-Token} when the desktop local
 * authentication service is enabled.
 */
public class DesktopLocalAuthenticationFilter extends OncePerRequestFilter {
    private final DesktopLocalAuthService desktopLocalAuthService;

    public DesktopLocalAuthenticationFilter(DesktopLocalAuthService desktopLocalAuthService) {
        this.desktopLocalAuthService = desktopLocalAuthService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!desktopLocalAuthService.isEnabled()) {
            return true;
        }
        String path = request.getRequestURI();
        boolean readOnlyUpdaterGet = "GET".equalsIgnoreCase(request.getMethod())
            && (path.startsWith("/api/updates/tauri/")
                || (path.startsWith("/api/updates/releases/") && path.contains("/download/")));
        if (readOnlyUpdaterGet && isLoopbackAddress(request.getRemoteAddr())) {
            return true;
        }
        return path == null || !path.startsWith("/api/") || path.startsWith("/api/admin/");
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        String rawToken = request.getHeader(DesktopLocalAuthService.HEADER_DESKTOP_TOKEN);
        if (!StringUtils.hasText(rawToken)) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            JwtAuthenticationToken authentication = desktopLocalAuthService.authenticate(request);
            if (authentication != null) {
                SecurityContext context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(authentication);
                SecurityContextHolder.setContext(context);
            }
            filterChain.doFilter(request, response);
        } catch (AccessDeniedException ex) {
            SecurityContextHolder.clearContext();
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write(
                "{\"code\":\"DESKTOP_AUTH_REJECTED\",\"message\":\"Sessão local do aplicativo desktop inválida ou expirada.\"}"
            );
        }
    }

    private static boolean isLoopbackAddress(String address) {
        try {
            return address != null && java.net.InetAddress.getByName(address).isLoopbackAddress();
        } catch (Exception ignored) {
            return false;
        }
    }
}
