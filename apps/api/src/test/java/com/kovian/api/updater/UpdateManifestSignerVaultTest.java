package com.kovian.api.updater;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.kovian.api.desktop.WindowsDpapiCredentialVault;
import java.security.KeyPairGenerator;
import java.util.Base64;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class UpdateManifestSignerVaultTest {

    @Test
    void resolvesPrivateKeyFromDedicatedVaultSlot() throws Exception {
        var keyPair = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        String privatePem = pem("PRIVATE KEY", keyPair.getPrivate().getEncoded());
        WindowsDpapiCredentialVault vault = mock(WindowsDpapiCredentialVault.class);
        when(vault.resolveSecret("UPDATER_MANIFEST_PRIVATE_KEY")).thenReturn(Optional.of(privatePem));

        UpdateManifestSigner signer = new UpdateManifestSigner("", vault);

        assertDoesNotThrow(() -> signer.sign("KOVIAN-UPDATE-V1|1.0.1|BETA|abc|https://localhost/artifact"));
    }

    @Test
    void failsClosedWhenNoPrivateKeyIsConfigured() {
        WindowsDpapiCredentialVault vault = mock(WindowsDpapiCredentialVault.class);
        when(vault.resolveSecret("UPDATER_MANIFEST_PRIVATE_KEY")).thenReturn(Optional.empty());

        UpdateManifestSigner signer = new UpdateManifestSigner("", vault);

        assertThrows(IllegalStateException.class, () -> signer.sign("payload"));
    }

    private static String pem(String label, byte[] encoded) {
        return "-----BEGIN " + label + "-----\n"
            + Base64.getMimeEncoder(64, new byte[] {'\n'}).encodeToString(encoded)
            + "\n-----END " + label + "-----";
    }
}