package com.dev.quikkkk.modules.auth.service.impl;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.functional.LockOperation;
import com.dev.quikkkk.modules.auth.service.ISessionLockService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static com.dev.quikkkk.core.enums.ErrorCode.SESSION_IS_FULL;

@Service
@RequiredArgsConstructor
@Slf4j
public class SessionLockServiceImpl implements ISessionLockService {
    private static final String LOCK_PREFIX = "session:lock:";
    private static final Duration LOCK_TIMEOUT = Duration.ofSeconds(10);
    private static final long RETRY_DELAY_MILLIS = 50L;

    private static final DefaultRedisScript<Long> RELEASE_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then " +
            "return redis.call('del', KEYS[1]) else return 0 end", Long.class);

    private final StringRedisTemplate redisTemplate;

    @Override
    public String acquireLock(String sessionId) {
        String key = LOCK_PREFIX + sessionId;
        String token = UUID.randomUUID().toString();
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();

        while (System.nanoTime() < deadline) {
            Boolean acquired = redisTemplate.opsForValue().setIfAbsent(key, token, LOCK_TIMEOUT);
            if (Boolean.TRUE.equals(acquired)) return token;

            try {
                Thread.sleep(RETRY_DELAY_MILLIS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return null;
            }
        }
        return null;
    }

    @Override
    public void releaseLock(String sessionId, String lockValue) {
        if (lockValue == null) return;
        try {
            redisTemplate.execute(RELEASE_SCRIPT, List.of(LOCK_PREFIX + sessionId), lockValue);
        } catch (RuntimeException e) {
            log.error("Failed to release distributed session lock for {}", sessionId, e);
        }
    }

    @Override
    public <T> T executeWithLock(String sessionId, LockOperation<T> operation) {
        String lockValue = acquireLock(sessionId);
        if (lockValue == null) throw new BusinessException(SESSION_IS_FULL);
        try {
            return operation.execute();
        } finally {
            releaseLock(sessionId, lockValue);
        }
    }
}
