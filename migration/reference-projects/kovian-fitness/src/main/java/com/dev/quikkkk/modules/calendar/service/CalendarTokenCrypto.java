package com.dev.quikkkk.modules.calendar.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

@Component
public class CalendarTokenCrypto {
    private static final String PREFIX = "v1:";
    private static final String DEV_SECRET = "fithub-local-calendar-secret-change-me-2026";
    private final SecretKeySpec key;
    private final SecureRandom random = new SecureRandom();

    public CalendarTokenCrypto(@Value("${app.calendar.token-encryption-key:}") String secret,
                               @Value("${spring.profiles.active:dev}") String profile) {
        String effective = secret;
        if (effective == null || effective.isBlank()) {
            if (profile.contains("prod")) throw new IllegalStateException("CALENDAR_TOKEN_ENCRYPTION_KEY is required in production");
            effective = DEV_SECRET;
        }
        if (effective.length() < 32) throw new IllegalStateException("app.calendar.token-encryption-key must contain at least 32 characters");
        try { this.key = new SecretKeySpec(MessageDigest.getInstance("SHA-256").digest(effective.getBytes(StandardCharsets.UTF_8)), "AES"); }
        catch (Exception ex) { throw new IllegalStateException("Could not initialize calendar token encryption", ex); }
    }

    public String encrypt(String value) {
        try {
            byte[] iv = new byte[12]; random.nextBytes(iv); Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding"); cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, iv));
            byte[] encrypted = cipher.doFinal(value.getBytes(StandardCharsets.UTF_8)); byte[] payload = new byte[iv.length + encrypted.length]; System.arraycopy(iv, 0, payload, 0, iv.length); System.arraycopy(encrypted, 0, payload, iv.length, encrypted.length);
            return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(payload);
        } catch (Exception ex) { throw new IllegalStateException("Could not encrypt calendar token", ex); }
    }

    public String decrypt(String value) {
        try {
            if (value == null || !value.startsWith(PREFIX)) throw new IllegalArgumentException("Unsupported encrypted token format");
            byte[] payload = Base64.getUrlDecoder().decode(value.substring(PREFIX.length())); if (payload.length < 29) throw new IllegalArgumentException("Invalid encrypted token");
            byte[] iv = new byte[12]; byte[] encrypted = new byte[payload.length - 12]; System.arraycopy(payload, 0, iv, 0, 12); System.arraycopy(payload, 12, encrypted, 0, encrypted.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding"); cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, iv)); return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
        } catch (Exception ex) { throw new IllegalStateException("Could not decrypt calendar token", ex); }
    }
}
