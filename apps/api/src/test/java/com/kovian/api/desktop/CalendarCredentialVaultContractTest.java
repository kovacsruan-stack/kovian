package com.kovian.api.desktop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CalendarCredentialVaultContractTest {
    @TempDir Path temporaryDirectory;

    @Test
    void acceptsDedicatedCalendarCredentialSlotsWithoutExposingSecretsInStatus() {
        WindowsDpapiCredentialVault vault = new WindowsDpapiCredentialVault(
            temporaryDirectory.resolve("vault").toString(), new ObjectMapper());

        var google = vault.storeSecret("GOOGLE_CALENDAR_REFRESH_TOKEN", "google-refresh-token-123");
        var outlook = vault.storeSecret("OUTLOOK_CALENDAR_ACCESS_TOKEN", "outlook-access-token-123");
        var icloud = vault.storeSecret("ICLOUD_CALENDAR_APP_PASSWORD", "icloud-app-password-123");

        assertThat(google.configured()).isTrue();
        assertThat(outlook.configured()).isTrue();
        assertThat(icloud.configured()).isTrue();
        assertThat(google.toString()).doesNotContain("google-refresh-token-123");
        assertThat(vault.resolveSecret("GOOGLE_CALENDAR_REFRESH_TOKEN"))
            .contains("google-refresh-token-123");
        assertThat(vault.deleteSecret("GOOGLE_CALENDAR_REFRESH_TOKEN")).isTrue();
        assertThat(vault.resolveSecret("GOOGLE_CALENDAR_REFRESH_TOKEN")).isEmpty();
    }

    @Test
    void rejectsUnknownCalendarCredentialSlots() {
        WindowsDpapiCredentialVault vault = new WindowsDpapiCredentialVault(
            temporaryDirectory.resolve("vault").toString(), new ObjectMapper());
        assertThatIllegalArgumentException().isThrownBy(
            () -> vault.storeSecret("GOOGLE_CALENDAR_CLIENT_SECRET", "client-secret-123"));
    }
}
