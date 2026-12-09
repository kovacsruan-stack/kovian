package com.dev.quikkkk.core.ratelimit;

public interface IRateLimitService {
    void checkResendVerificationLimit(String email);

    void checkForgotPasswordLimit(String email);

    void checkLoginAttempts(String ipAddress, String email);

    void incrementLoginAttempts(String ipAddress, String email);

    void resetLoginAttempts(String ipAddress, String email);

    default void checkLoginAttempts(String email) { checkLoginAttempts("", email); }
    default void incrementLoginAttempts(String email) { incrementLoginAttempts("", email); }
    default void resetLoginAttempts(String email) { resetLoginAttempts("", email); }
}
