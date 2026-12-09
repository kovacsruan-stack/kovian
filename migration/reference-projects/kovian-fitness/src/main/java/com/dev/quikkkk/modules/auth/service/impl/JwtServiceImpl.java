package com.dev.quikkkk.modules.auth.service.impl;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.JwtKeyProvider;
import com.dev.quikkkk.modules.auth.enums.JwtTokenType;
import com.dev.quikkkk.modules.auth.service.IJwtService;
import com.dev.quikkkk.modules.user.entity.Role;
import com.dev.quikkkk.modules.user.entity.User;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static com.dev.quikkkk.core.enums.ErrorCode.TOKEN_INVALID;

@Service
@RequiredArgsConstructor
@Slf4j
public class JwtServiceImpl implements IJwtService {
    private static final String TOKEN_TYPE = "token_type";
    private static final String USER_ID = "user_id";
    private static final String ROLES = "roles";
    private static final String CREDENTIAL_VERSION = "credential_version";

    private final JwtKeyProvider provider;
    private final Cache<@NonNull String, Claims> claimsCache = Caffeine.newBuilder()
            .maximumSize(5_000)
            .expireAfterWrite(1, TimeUnit.MINUTES)
            .build();

    @Value("${app.security.jwt.access-token-expiration:3600000}")
    private long accessTokenExpiration;

    @Value("${app.security.jwt.refresh-token-expiration:86400000}")
    private long refreshTokenExpiration;

    @Override
    public String generateAccessToken(User user) {
        Map<String, Object> claims = Map.of(
                TOKEN_TYPE, JwtTokenType.ACCESS.name(),
                USER_ID, user.getId(),
                ROLES, user.getRoles().stream().map(Role::getName).toList(),
                CREDENTIAL_VERSION, user.getCredentialVersion()
        );

        return buildToken(user.getEmail(), claims, accessTokenExpiration);
    }

    @Override
    public String generateRefreshToken(User user) {
        Map<String, Object> claims = Map.of(
                TOKEN_TYPE, JwtTokenType.REFRESH.name(),
                USER_ID, user.getId(),
                CREDENTIAL_VERSION, user.getCredentialVersion()
        );

        return buildToken(user.getEmail(), claims, refreshTokenExpiration);
    }

    @Override
    public String extractEmail(String token) {
        return getCachedClaims(token).getSubject();
    }

    @Override
    public String extractUserId(String token) {
        String userId = getCachedClaims(token).get(USER_ID, String.class);
        if (userId == null || userId.isBlank()) {
            throw new BusinessException(TOKEN_INVALID);
        }
        return userId;
    }

    @Override
    public String extractTokenType(String token) {
        String type = getCachedClaims(token).get(TOKEN_TYPE, String.class);
        if (type == null) {
            throw new BusinessException(TOKEN_INVALID);
        }
        return type;
    }

    @Override
    public List<String> extractRoles(String token) {
        Object raw = getCachedClaims(token).get(ROLES);

        if (raw == null) {
            return List.of();
        }

        if (!(raw instanceof List<?> list)) {
            throw new BusinessException(TOKEN_INVALID);
        }

        return list.stream()
                .map(element -> {
                    if (!(element instanceof String role)) {
                        throw new BusinessException(TOKEN_INVALID);
                    }
                    return role;
                })
                .toList();
    }

    @Override
    public long extractCredentialVersion(String token) {
        Number value = getCachedClaims(token).get(CREDENTIAL_VERSION, Number.class);
        if (value == null || value.longValue() < 0) {
            throw new BusinessException(TOKEN_INVALID);
        }
        return value.longValue();
    }

    @Override
    public Date extractExpiration(String token) {
        return getCachedClaims(token).getExpiration();
    }

    private String buildToken(String subject, Map<String, Object> claims, long expiration) {
        return Jwts.builder()
                .claims(claims)
                .subject(subject)
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(provider.getPrivateKey())
                .compact();
    }

    @Override
    public boolean isTokenExpired(String token) {
        return getCachedClaims(token).getExpiration().before(new Date());
    }

    @Override
    public boolean isRefreshToken(String token) {
        return JwtTokenType.REFRESH.name().equals(extractTokenType(token));
    }

    private Claims getCachedClaims(String token) {
        return claimsCache.get(token, this::extractClaimsInternal);
    }

    private Claims extractClaimsInternal(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(provider.getPublicKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (ExpiredJwtException e) {
            log.debug("Parsing claims from expired JWT token");
            return e.getClaims();
        } catch (JwtException e) {
            throw new BusinessException(TOKEN_INVALID);
        }
    }
}
