package com.kovian.api.mail;

import java.time.Instant;

/**
 * Result of an email dispatch attempt.
 *
 * Status values:
 * - SENT: Successfully accepted by the transactional provider (e.g., Resend).
 * - UNCONFIGURED: Missing API key or from address; skipped gracefully without failure.
 * - FAILED: Provider rejected the message or network timed out.
 */
public record EmailDispatchResult(
    String status,
    String providerMessageId,
    String detail,
    Instant timestamp
) {
    public static EmailDispatchResult sent(String providerMessageId) {
        return new EmailDispatchResult("SENT", providerMessageId, "E-mail despachado com sucesso.", Instant.now());
    }

    public static EmailDispatchResult unconfigured(String reason) {
        return new EmailDispatchResult("UNCONFIGURED", null, reason, Instant.now());
    }

    public static EmailDispatchResult failed(String errorMessage) {
        return new EmailDispatchResult("FAILED", null, errorMessage, Instant.now());
    }

    public boolean isSuccessfulOrExpected() {
        return "SENT".equals(status) || "UNCONFIGURED".equals(status);
    }
}
