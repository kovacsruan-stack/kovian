package com.dev.quikkkk.modules.ai;

import com.dev.quikkkk.modules.ai.security.KoviDomainIdentitySigner;
import com.dev.quikkkk.modules.ai.security.KoviDomainIdentityVerifier;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class KoviDomainIdentityTest {
    @Test
    void issuedIdentityVerifiesAndCannotBeReplayed() {
        String secret="12345678901234567890123456789012";
        KoviDomainIdentitySigner signer=new KoviDomainIdentitySigner(secret,60);
        KoviDomainIdentityVerifier verifier=new KoviDomainIdentityVerifier(secret);
        var identity=signer.issue("11111111-1111-4111-8111-111111111111","22222222-2222-4222-8222-222222222222");
        assertTrue(verifier.verify(identity));
        assertFalse(verifier.verify(identity));
    }

    @Test
    void invalidSignatureDoesNotConsumeNonce() {
        String secret="12345678901234567890123456789012";
        var identity=new KoviDomainIdentitySigner(secret,60).issue("11111111-1111-4111-8111-111111111111","22222222-2222-4222-8222-222222222222");
        var invalid=new KoviDomainIdentityVerifier.Identity(identity.service(),identity.domain(),identity.workspaceId(),identity.userId(),identity.permissions(),identity.allowedTools(),identity.issuedAt(),identity.expiresAt(),identity.nonce(),"invalid");
        var verifier=new KoviDomainIdentityVerifier(secret);
        assertFalse(verifier.verify(invalid));
        assertTrue(verifier.verify(identity));
    }

    @Test
    void expiredIdentityIsRejected() {
        String secret="12345678901234567890123456789012";
        var identity=new KoviDomainIdentityVerifier.Identity("kovian-fitness","fitness","11111111-1111-4111-8111-111111111111","22222222-2222-4222-8222-222222222222",java.util.List.of("fitness.read"),java.util.List.of("fitness.action_catalog"),"2020-01-01T00:00:00Z","2020-01-01T00:05:00Z","1234567890123456","invalid");
        assertFalse(new KoviDomainIdentityVerifier(secret).verify(identity));
    }

    @Test
    void wrongSecretIsRejected() {
        var identity=new KoviDomainIdentitySigner("12345678901234567890123456789012",60)
                .issue("11111111-1111-4111-8111-111111111111","22222222-2222-4222-8222-222222222222");
        assertFalse(new KoviDomainIdentityVerifier("abcdefghijklmnopqrstuvwxyz123456").verify(identity));
    }
}