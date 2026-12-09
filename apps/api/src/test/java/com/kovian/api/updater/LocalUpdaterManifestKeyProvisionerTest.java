package com.kovian.api.updater;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.kovian.api.desktop.WindowsDpapiCredentialVault;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.util.Base64;
import java.util.Optional;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

class LocalUpdaterManifestKeyProvisionerTest {

    @Test
    void provisionsDedicatedManifestKeypairOnlyWithExplicitOptIn() throws Exception {
        Assumptions.assumeTrue("true".equalsIgnoreCase(System.getenv("KOVIAN_PROVISION_LOCAL_UPDATER_KEY")));
        Assumptions.assumeTrue(System.getProperty("os.name", "").toLowerCase().contains("win"));

        WindowsDpapiCredentialVault vault = new WindowsDpapiCredentialVault();
        Optional<String> existingPrivate = vault.resolveSecret("UPDATER_MANIFEST_PRIVATE_KEY");
        Optional<String> existingPublic = vault.resolveSecret("UPDATER_MANIFEST_PUBLIC_KEY");

        if (existingPrivate.isPresent() != existingPublic.isPresent()) {
            throw new IllegalStateException("Manifest signing key vault is partially provisioned; refusing to rotate or overwrite it.");
        }

        String privatePem;
        String publicPem;
        if (existingPrivate.isPresent()) {
            privatePem = existingPrivate.get();
            publicPem = existingPublic.orElseThrow();
        } else {
            KeyPair keyPair = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
            privatePem = pem("PRIVATE KEY", keyPair.getPrivate().getEncoded());
            publicPem = pem("PUBLIC KEY", keyPair.getPublic().getEncoded());
            vault.storeSecret("UPDATER_MANIFEST_PRIVATE_KEY", privatePem);
            vault.storeSecret("UPDATER_MANIFEST_PUBLIC_KEY", publicPem);
        }

        byte[] privateBytes = Base64.getDecoder().decode(privatePem
            .replace("-----BEGIN PRIVATE KEY-----", "")
            .replace("-----END PRIVATE KEY-----", "")
            .replaceAll("\\s+", ""));
        byte[] publicBytes = Base64.getDecoder().decode(publicPem
            .replace("-----BEGIN PUBLIC KEY-----", "")
            .replace("-----END PUBLIC KEY-----", "")
            .replaceAll("\\s+", ""));

        var privateKey = java.security.KeyFactory.getInstance("Ed25519")
            .generatePrivate(new java.security.spec.PKCS8EncodedKeySpec(privateBytes));
        var publicKey = java.security.KeyFactory.getInstance("Ed25519")
            .generatePublic(new java.security.spec.X509EncodedKeySpec(publicBytes));
        Signature signer = Signature.getInstance("Ed25519");
        signer.initSign(privateKey);
        signer.update("KOVIAN-LOCAL-MANIFEST-KEY-CHECK".getBytes(StandardCharsets.UTF_8));
        byte[] signature = signer.sign();

        Signature verifier = Signature.getInstance("Ed25519");
        verifier.initVerify(publicKey);
        verifier.update("KOVIAN-LOCAL-MANIFEST-KEY-CHECK".getBytes(StandardCharsets.UTF_8));
        assertTrue(verifier.verify(signature));
        assertNotNull(vault.resolveSecret("UPDATER_MANIFEST_PRIVATE_KEY").orElse(null));
        assertNotNull(vault.resolveSecret("UPDATER_MANIFEST_PUBLIC_KEY").orElse(null));
        System.out.println("KOVIAN local manifest signing keypair is provisioned in the DPAPI-backed vault.");
    }

    private static String pem(String label, byte[] encoded) {
        return "-----BEGIN " + label + "-----\n"
            + Base64.getMimeEncoder(64, new byte[] {'\n'}).encodeToString(encoded)
            + "\n-----END " + label + "-----";
    }
}