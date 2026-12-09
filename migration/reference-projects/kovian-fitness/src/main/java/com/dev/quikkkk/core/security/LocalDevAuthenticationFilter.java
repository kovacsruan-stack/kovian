package com.dev.quikkkk.core.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.Set;

@Component
public class LocalDevAuthenticationFilter extends OncePerRequestFilter {

    private static final String HEADER = "X-KOVIAN-LOCAL-AUTH";

    private final boolean enabled;
    private final String userId;
    private final String email;
    private final Environment environment;

    public LocalDevAuthenticationFilter(
            @Value("${app.security.local-dev-bypass:false}") boolean enabled,
            @Value("${app.security.local-dev-user-id:00000000-0000-0000-0000-000000000010}") String userId,
            @Value("${app.security.local-dev-email:local-admin@localhost}") String email,
            Environment environment) {
        this.enabled = enabled;
        this.userId = userId;
        this.email = email;
        this.environment = environment;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {

        boolean production = Arrays.asList(environment.getActiveProfiles()).contains("prod")
                || "production".equalsIgnoreCase(environment.getProperty("NODE_ENV"));
        if (enabled
                && !production
                && "true".equalsIgnoreCase(request.getHeader(HEADER))
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            var principal = new UserPrincipal(userId, email, Set.of("ADMIN"));
            var authentication = new UsernamePasswordAuthenticationToken(
                    principal,
                    null,
                    Set.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        }

        chain.doFilter(request, response);
    }
}
