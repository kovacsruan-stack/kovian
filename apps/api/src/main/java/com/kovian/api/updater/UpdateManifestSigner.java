package com.kovian.api.updater;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;
import com.kovian.api.desktop.WindowsDpapiCredentialVault;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Ed25519 signer shared by release manifests and canonical artifact payloads. */
@Service
public class UpdateManifestSigner {
    private final String privateKeyPem;

    public UpdateManifestSigner() {
        this(System.getenv().getOrDefault("KOVIAN_UPDATER_PRIVATE_KEY", ""));
    }

    @Autowired
    public UpdateManifestSigner(
        @Value("${KOVIAN_UPDATER_PRIVATE_KEY:}") String configuredPrivateKey,
        WindowsDpapiCredentialVault credentialVault
    ) {
        this(configuredPrivateKey != null && !configuredPrivateKey.isBlank()
            ? configuredPrivateKey
            : credentialVault.resolveSecret("UPDATER_MANIFEST_PRIVATE_KEY").orElse(""));
    }

    public UpdateManifestSigner(String privateKeyPem) {
        this.privateKeyPem = privateKeyPem == null ? "" : privateKeyPem.trim();
    }

    public String sign(String payload) {
        if (payload == null) throw new IllegalArgumentException("Signing payload is required.");
        if (privateKeyPem.isBlank()) {
            throw new IllegalStateException(
                "KOVIAN_UPDATER_PRIVATE_KEY is not configured; release publication is disabled (fail-closed)."
            );
        }
        try {
            String encoded = privateKeyPem
                .replace("\\n", "\n")
                .replace("\\r", "")
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s+", "");
            byte[] keyBytes = Base64.getDecoder().decode(encoded);
            PrivateKey privateKey = KeyFactory.getInstance("Ed25519")
                .generatePrivate(new PKCS8EncodedKeySpec(keyBytes));
            Signature signer = Signature.getInstance("Ed25519");
            signer.initSign(privateKey);
            signer.update(payload.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(signer.sign());
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("Unable to create Ed25519 release signature.", e);
        }
    }
}