package com.kovian.api.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

class AuthSessionControllerTest {
    @Test
    void returnsOnlyMinimalIdentityClaimsFromVerifiedJwt() {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        Jwt jwt = new Jwt(
            "test-token",
            now,
            now.plusSeconds(300),
            Map.of("alg", "RS256"),
            Map.of(
                "sub", "user-123",
                "iss", "https://example.supabase.co/auth/v1",
                "email", "person@example.com",
                "email_verified", true,
                "role", "authenticated",
                "app_metadata", Map.of("secret", "must-not-leak")
            )
        );

        Map<String, Object> response = new AuthSessionController().me(jwt);

        assertThat(response).containsEntry("authenticated", true);
        assertThat(response).containsEntry("subject", "user-123");
        assertThat(response).containsEntry("email", "person@example.com");
        assertThat(response).containsEntry("emailVerified", true);
        assertThat(response).containsEntry("tokenRole", "authenticated");
        assertThat(response).containsOnlyKeys("authenticated", "subject", "issuer", "email", "emailVerified", "tokenRole");
        assertThat(response).doesNotContainKey("app_metadata");
        assertThat(response).doesNotContainKey("access_token");
    }

    @Test
    void missingOptionalClaimsBecomeEmptyStrings() {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        Jwt jwt = new Jwt(
            "test-token",
            now,
            now.plusSeconds(300),
            Map.of("alg", "RS256"),
            Map.of("sub", "user-123", "iss", "https://example.supabase.co/auth/v1")
        );

        Map<String, Object> response = new AuthSessionController().me(jwt);

        assertThat(response).containsEntry("email", "");
        assertThat(response).containsEntry("tokenRole", "");
        assertThat(response).containsEntry("emailVerified", false);
    }

    @Test
    void missingSubjectIsRejectedAsUnauthenticatedIdentity() {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        Jwt jwt = new Jwt(
            "test-token",
            now,
            now.plusSeconds(300),
            Map.of("alg", "RS256"),
            Map.of("iss", "https://example.supabase.co/auth/v1")
        );

        assertThatThrownBy(() -> new AuthSessionController().me(jwt))
            .isInstanceOf(ResponseStatusException.class)
            .hasMessageContaining("Authenticated token is missing subject");

        assertThatThrownBy(() -> new AuthSessionController().me(null))
            .isInstanceOf(ResponseStatusException.class)
            .hasMessageContaining("Authenticated token is missing subject");
    }

    @Test
    void doesNotCoerceUntrustedEmailVerificationClaimTypes() {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        Jwt jwt = new Jwt(
            "test-token",
            now,
            now.plusSeconds(300),
            Map.of("alg", "RS256"),
            Map.of(
                "sub", "user-123",
                "iss", "https://example.supabase.co/auth/v1",
                "email_verified", "true"
            )
        );

        Map<String, Object> response = new AuthSessionController().me(jwt);

        assertThat(response).containsEntry("emailVerified", false);
    }

}
