package com.kovian.api.updater;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class UpdateManifestSignerTest {
    @Test
    void signsPayloadWithRealEd25519Signature() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("Ed25519");
        KeyPair pair = generator.generateKeyPair();
        String privatePem = "-----BEGIN PRIVATE KEY-----\n"
            + Base64.getMimeEncoder(64, new byte[] {'\n'}).encodeToString(pair.getPrivate().getEncoded())
            + "\n-----END PRIVATE KEY-----";

        UpdateManifestSigner signer = new UpdateManifestSigner(privatePem);
        String payload = "KOVIAN-UPDATE-V1|2.0.1|BETA|0123456789abcdef|https://example.invalid/update.zip";
        String signatureBase64 = signer.sign(payload);
        String escapedPem = privatePem.replace("\n", "\\n");
        assertTrue(new UpdateManifestSigner(escapedPem).sign(payload).length() > 0);

        Signature verifier = Signature.getInstance("Ed25519");
        verifier.initVerify(pair.getPublic());
        verifier.update(payload.getBytes(StandardCharsets.UTF_8));
        assertTrue(verifier.verify(Base64.getDecoder().decode(signatureBase64)));

        verifier.initVerify(pair.getPublic());
        verifier.update("tampered".getBytes(StandardCharsets.UTF_8));
        assertFalse(verifier.verify(Base64.getDecoder().decode(signatureBase64)));
    }

    @Test
    void refusesToSignWhenPrivateKeyIsNotConfigured() {
        UpdateManifestSigner signer = new UpdateManifestSigner("");
        assertThrows(IllegalStateException.class, () -> signer.sign("release-manifest"));
    }
}