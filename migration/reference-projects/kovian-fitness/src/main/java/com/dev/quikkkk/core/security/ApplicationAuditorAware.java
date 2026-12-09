package com.dev.quikkkk.core.security;

import org.springframework.data.domain.AuditorAware;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

public class ApplicationAuditorAware implements AuditorAware<String> {
    private static final String SYSTEM_ACCOUNT = "SYSTEM";
    @Override
    public Optional<String> getCurrentAuditor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || authentication instanceof AnonymousAuthenticationToken) return Optional.of(SYSTEM_ACCOUNT);
        Object principal = authentication.getPrincipal();
        if (principal instanceof SecurityUser securityUser) return Optional.ofNullable(securityUser.getPrincipal().id());
        return Optional.empty();
    }
}
