package com.dev.quikkkk.service;

import com.dev.quikkkk.modules.calendar.service.CalendarTokenCrypto;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CalendarTokenCryptoTest {

    @Test
    void encryptAndDecryptRoundTrip() {
        CalendarTokenCrypto crypto = new CalendarTokenCrypto("local-test-secret-with-at-least-32-characters", "test");

        String encrypted = crypto.encrypt("access-token-123");

        assertThat(encrypted).startsWith("v1:");
        assertThat(encrypted).doesNotContain("access-token-123");
        assertThat(crypto.decrypt(encrypted)).isEqualTo("access-token-123");
    }

    @Test
    void encryptionUsesDifferentCiphertextForSameValue() {
        CalendarTokenCrypto crypto = new CalendarTokenCrypto("local-test-secret-with-at-least-32-characters", "test");

        String first = crypto.encrypt("refresh-token");
        String second = crypto.encrypt("refresh-token");

        assertThat(first).isNotEqualTo(second);
        assertThat(crypto.decrypt(first)).isEqualTo("refresh-token");
        assertThat(crypto.decrypt(second)).isEqualTo("refresh-token");
    }

    @Test
    void tamperedCiphertextIsRejected() {
        CalendarTokenCrypto crypto = new CalendarTokenCrypto("local-test-secret-with-at-least-32-characters", "test");
        String encrypted = crypto.encrypt("secret-token");
        String encodedPayload = encrypted.substring("v1:".length());
        byte[] payload = java.util.Base64.getUrlDecoder().decode(encodedPayload);
        payload[payload.length - 1] ^= 0x01;
        String tampered = "v1:" + java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(payload);

        assertThatThrownBy(() -> crypto.decrypt(tampered))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void productionRequiresEncryptionSecret() {
        assertThatThrownBy(() -> new CalendarTokenCrypto("", "prod"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("required in production");
    }

    @Test
    void rejectsShortEncryptionSecret() {
        assertThatThrownBy(() -> new CalendarTokenCrypto("too-short", "test"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("at least 32 characters");
    }
}
