package com.kovian.api.trainer.domain;

import static com.kovian.api.trainer.domain.DataFact.requireText;

import java.util.Objects;

/** External student reference. The MFIT remains the source of truth for its own record. */
public record StudentReference(String displayName, Status status, Provider provider) {
    public StudentReference {
        displayName = requireText(displayName, "displayName");
        if (displayName.length() > 200) {
            throw new IllegalArgumentException("displayName must not exceed 200 characters.");
        }
        Objects.requireNonNull(status, "status is required");
        Objects.requireNonNull(provider, "provider is required");
    }

    public enum Status { ACTIVE, INACTIVE, UNKNOWN }
    public enum Provider { MFIT }
}
