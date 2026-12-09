package com.dev.quikkkk.core.ratelimit.impl;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.ratelimit.IRateLimitService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

import static com.dev.quikkkk.core.enums.ErrorCode.RESEND_TOO_FREQUENT;
import static com.dev.quikkkk.core.enums.ErrorCode.TOO_MANY_REQUESTS;

@Service
@RequiredArgsConstructor
public class RateLimitServiceImpl implements IRateLimitService {
    private static final String KEY_PREFIX = "rate_limit:email_codes:";
    private static final String LOGIN_ATTEMPT_PREFIX = "rate_limit:login_attempts:";
    private static final String LOGIN_EMAIL_PREFIX = "rate_limit:login_email:";

    private static final long TTL_MINUTES = 1;
    private static final int MAX_LOGIN_ATTEMPTS = 5;
    private static final int BLOCK_DURATION_MINUTES = 15;

    private final StringRedisTemplate redisTemplate;

    @Override
    public void checkResendVerificationLimit(String email) {
        checkSingleUseKey(KEY_PREFIX + normalize(email));
    }

    @Override
    public void checkForgotPasswordLimit(String email) {
        checkSingleUseKey(KEY_PREFIX + normalize(email));
    }

    private void checkSingleUseKey(String key) {
        Boolean created = redisTemplate.opsForValue().setIfAbsent(key, "1", Duration.ofMinutes(TTL_MINUTES));
        if (!Boolean.TRUE.equals(created)) throw new BusinessException(RESEND_TOO_FREQUENT);
    }

    @Override
    public void checkLoginAttempts(String ipAddress, String email) {
        checkLoginKey(LOGIN_ATTEMPT_PREFIX + normalize(ipAddress));
        checkLoginKey(LOGIN_EMAIL_PREFIX + normalize(email));
    }

    private void checkLoginKey(String key) {
        String attempts = redisTemplate.opsForValue().get(key);
        if (attempts != null && Integer.parseInt(attempts) >= MAX_LOGIN_ATTEMPTS) {
            throw new BusinessException(TOO_MANY_REQUESTS);
        }
    }

    @Override
    public void incrementLoginAttempts(String ipAddress, String email) {
        incrementLoginKey(LOGIN_ATTEMPT_PREFIX + normalize(ipAddress));
        incrementLoginKey(LOGIN_EMAIL_PREFIX + normalize(email));
    }

    private void incrementLoginKey(String key) {
        Long attempts = redisTemplate.opsForValue().increment(key);
        if (attempts != null && attempts == 1) {
            redisTemplate.expire(key, Duration.ofMinutes(BLOCK_DURATION_MINUTES));
        }
    }

    @Override
    public void resetLoginAttempts(String ipAddress, String email) {
        redisTemplate.delete(java.util.List.of(
                LOGIN_ATTEMPT_PREFIX + normalize(ipAddress),
                LOGIN_EMAIL_PREFIX + normalize(email)
        ));
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase();
    }
}
