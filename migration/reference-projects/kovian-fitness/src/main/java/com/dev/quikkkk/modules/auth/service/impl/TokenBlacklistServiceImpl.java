package com.dev.quikkkk.modules.auth.service.impl;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.modules.auth.service.IJwtService;
import com.dev.quikkkk.modules.auth.service.ITokenBlacklistService;
import org.apache.commons.codec.digest.DigestUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Date;

@Service
public class TokenBlacklistServiceImpl implements ITokenBlacklistService {
    private static final Logger log = LoggerFactory.getLogger(TokenBlacklistServiceImpl.class);
    private static final String BLACKLIST_KEY_PREFIX = "blacklist_token_";
    private static final Duration DEFAULT_BLACKLIST_TTL = Duration.ofHours(24);

    private final RedisTemplate<String, Object> redisTemplate;
    private final IJwtService jwtService;

    public TokenBlacklistServiceImpl(ObjectProvider<RedisTemplate<String, Object>> redisTemplateProvider, IJwtService jwtService) {
        this.redisTemplate = redisTemplateProvider == null ? null : redisTemplateProvider.getIfAvailable();
        this.jwtService = jwtService;
    }

    @Override
    public void blacklistToken(String token) {
        String key = buildKey(token);
        Duration ttl = resolveTokenTtl(token);
        if (ttl.isNegative() || ttl.isZero()) return;
        if (redisTemplate == null) throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.REDIS_SECURITY_UNAVAILABLE);
        try {
            redisTemplate.opsForValue().set(key, "1", ttl);
        } catch (Exception e) {
            log.error("Redis unavailable while blacklisting token; refusing revocation");
            throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.REDIS_SECURITY_UNAVAILABLE);
        }
    }

    @Override
    public boolean isTokenBlacklisted(String token) {
        String key = buildKey(token);
        if (redisTemplate == null) throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.REDIS_SECURITY_UNAVAILABLE);
        try {
            Boolean blacklisted = redisTemplate.hasKey(key);
            if (blacklisted == null) {
                log.error("Redis returned null while checking token blacklist; refusing authentication");
                throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.REDIS_SECURITY_UNAVAILABLE);
            }
            return blacklisted;
        } catch (Exception e) {
            log.error("Redis unavailable while checking token blacklist; refusing authentication");
            throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.REDIS_SECURITY_UNAVAILABLE);
        }
    }

    @Override
    @Scheduled(fixedRate = 60 * 60 * 1000)
    public void cleanupExpiredTokens() {
        // Redis owns expiry through the TTL assigned at blacklist time.
    }

    private Duration resolveTokenTtl(String token) {
        try {
            Date expiration = jwtService.extractExpiration(token);
            if (expiration == null) return DEFAULT_BLACKLIST_TTL;
            return Duration.ofMillis(expiration.getTime() - System.currentTimeMillis());
        } catch (Exception e) {
            return DEFAULT_BLACKLIST_TTL;
        }
    }

    private String buildKey(String token) {
        return BLACKLIST_KEY_PREFIX + DigestUtils.sha256Hex(token);
    }
}
