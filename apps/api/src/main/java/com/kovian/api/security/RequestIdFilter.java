package com.kovian.api.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Adds a safe correlation identifier to every HTTP response.
 *
 * Only canonical UUID values are accepted from callers; arbitrary values are
 * replaced so the response header cannot be used for header injection or log
 * pollution. This filter deliberately does not log request contents or tokens.
 */
@Component
public class RequestIdFilter extends OncePerRequestFilter {
    private static final String HEADER = "X-Request-Id";
    private static final Pattern UUID_PATTERN = Pattern.compile(
        "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[1-5][0-9a-fA-F]{3}-[89abAB][0-9a-fA-F]{3}-[0-9a-fA-F]{12}$"
    );

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String supplied = request.getHeader(HEADER);
        String requestId = supplied != null && UUID_PATTERN.matcher(supplied).matches()
            ? supplied.toLowerCase(java.util.Locale.ROOT)
            : UUID.randomUUID().toString();
        response.setHeader(HEADER, requestId);
        filterChain.doFilter(request, response);
    }
}
