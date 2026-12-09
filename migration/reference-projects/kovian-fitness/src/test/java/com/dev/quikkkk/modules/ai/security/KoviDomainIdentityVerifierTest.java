package com.dev.quikkkk.modules.ai.security;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class KoviDomainIdentityVerifierTest {
    @Test
    void verifiesIssuedIdentityAndRejectsReplay() {
        String secret = "12345678901234567890123456789012";
        var signer = new KoviDomainIdentitySigner(secret, 60);
        var verifier = new KoviDomainIdentityVerifier(secret);
        var identity = signer.issue("11111111-1111-4111-8111-111111111111", "22222222-2222-4222-8222-222222222222");
        assertTrue(verifier.verify(identity));
        assertFalse(verifier.verify(identity));
    }

    @Test
    void rejectsTamperedIdentity() {
        String secret = "12345678901234567890123456789012";
        var signer = new KoviDomainIdentitySigner(secret, 60);
        var verifier = new KoviDomainIdentityVerifier(secret);
        var identity = signer.issue("11111111-1111-4111-8111-111111111111", "22222222-2222-4222-8222-222222222222");
        var tampered = new KoviDomainIdentityVerifier.Identity(
            identity.service(), identity.domain(), identity.workspaceId(), identity.userId(),
            identity.permissions(), List.of("finance.get_balance"), identity.issuedAt(),
            identity.expiresAt(), identity.nonce(), identity.signature()
        );
        assertFalse(verifier.verify(tampered));
    }
}