package com.dev.quikkkk.modules.ai.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class KoviDomainIdentitySignerTest {
    private static final String SECRET = "12345678901234567890123456789012";

    @Test
    void clampsTtlToSafeMinimum() {
        var signer = new KoviDomainIdentitySigner(SECRET, 1);
        var identity = signer.issue("11111111-1111-4111-8111-111111111111", "22222222-2222-4222-8222-222222222222");
        assertTrue(java.time.Instant.parse(identity.expiresAt())
                .isAfter(java.time.Instant.parse(identity.issuedAt()).plusSeconds(9)));
    }

    @Test
    void clampsTtlToSafeMaximum() {
        var signer = new KoviDomainIdentitySigner(SECRET, 3600);
        var identity = signer.issue("11111111-1111-4111-8111-111111111111", "22222222-2222-4222-8222-222222222222");
        assertTrue(java.time.Instant.parse(identity.expiresAt())
                .isBefore(java.time.Instant.parse(identity.issuedAt()).plusSeconds(301)));
    }

    @Test
    void rejectsInvalidSecret() {
        assertThrows(IllegalArgumentException.class, () -> new KoviDomainIdentitySigner("short", 60));
    }

    @Test
    void rejectsMissingIdentityOwner() {
        var signer = new KoviDomainIdentitySigner(SECRET, 60);
        assertThrows(IllegalArgumentException.class, () -> signer.issue("", "user"));
        assertThrows(IllegalArgumentException.class, () -> signer.issue("workspace", ""));
    }
}
