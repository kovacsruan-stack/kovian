package com.dev.quikkkk.core.security;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.modules.auth.enums.JwtTokenType;
import com.dev.quikkkk.modules.auth.service.IJwtService;
import com.dev.quikkkk.modules.auth.service.ITokenBlacklistService;
import com.dev.quikkkk.modules.user.repository.IUserRepository;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

@Component
public class JwtFilter extends OncePerRequestFilter {
    private static final String BEARER_PREFIX = "Bearer ";
    private static final Logger log = LoggerFactory.getLogger(JwtFilter.class);

    private final IJwtService jwtService;
    private final ITokenBlacklistService tokenBlacklistService;
    private final IUserRepository userRepository;

    public JwtFilter(IJwtService jwtService, ITokenBlacklistService tokenBlacklistService, IUserRepository userRepository) {
        this.jwtService = jwtService;
        this.tokenBlacklistService = tokenBlacklistService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        // Preserve authentication established by an earlier trusted filter, such as the local-development bypass.
        // This prevents a synthetic local token from being parsed as JWT and clearing the existing context.
        if (SecurityContextHolder.getContext().getAuthentication() != null) {
            filterChain.doFilter(request, response);
            return;
        }

        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX) || authHeader.length() == BEARER_PREFIX.length()) {
            filterChain.doFilter(request, response);
            return;
        }

        String jwt = authHeader.substring(BEARER_PREFIX.length()).trim();
        try {
            if (!JwtTokenType.ACCESS.name().equals(jwtService.extractTokenType(jwt))) {
                filterChain.doFilter(request, response);
                return;
            }
            if (tokenBlacklistService.isTokenBlacklisted(jwt)) {
                SecurityContextHolder.clearContext();
                filterChain.doFilter(request, response);
                return;
            }
            if (SecurityContextHolder.getContext().getAuthentication() != null) {
                filterChain.doFilter(request, response);
                return;
            }
            if (jwtService.isTokenExpired(jwt)) {
                filterChain.doFilter(request, response);
                return;
            }

            String email = jwtService.extractEmail(jwt);
            String userId = jwtService.extractUserId(jwt);
            long tokenVersion = jwtService.extractCredentialVersion(jwt);
            var securityState = userRepository.findSecurityStateById(userId).orElse(null);

            if (securityState == null
                    || !(Boolean) securityState[0]
                    || ((Number) securityState[1]).longValue() != tokenVersion) {
                SecurityContextHolder.clearContext();
                filterChain.doFilter(request, response);
                return;
            }

            var roles = jwtService.extractRoles(jwt);
            var authorities = roles.stream().map(r -> new SimpleGrantedAuthority("ROLE_" + r)).toList();
            var principal = new UserPrincipal(userId, email, Set.copyOf(roles));
            var authToken = new UsernamePasswordAuthenticationToken(principal, null, authorities);
            authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authToken);
        } catch (JwtException | BusinessException e) {
            log.debug("Invalid JWT token for request {}: {}", request.getRequestURI(), e.getMessage());
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }
}
