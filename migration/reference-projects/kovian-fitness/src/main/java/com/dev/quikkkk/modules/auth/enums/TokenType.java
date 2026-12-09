package com.dev.quikkkk.modules.auth.enums;

public enum TokenType {
    EMAIL_VERIFICATION(1440),
    PASSWORD_RESET(30),
    CHANGE_EMAIL(30);

    private final long ttlMinutes;

    TokenType(long ttlMinutes) {
        this.ttlMinutes = ttlMinutes;
    }

    public long getTtlMinutes() {
        return ttlMinutes;
    }
}
