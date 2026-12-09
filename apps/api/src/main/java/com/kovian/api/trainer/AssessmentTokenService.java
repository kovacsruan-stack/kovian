package com.kovian.api.trainer;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service managing cryptographically secure, single-use public assessment tokens.
 *
 * <p>Enables students to complete assessments and check-ins directly via WhatsApp link
 * without requiring login or a student portal.
 *
 * <p>Security guarantees:
 * - Only the SHA-256 hash is persisted in the database.
 * - Single-use token invalidated atomically upon submission.
 * - Expiration validation and anti-replay protection.
 * - Raw token is never written to logs or audit records.
 */
@Service
public class AssessmentTokenService {
    private static final Logger log = LoggerFactory.getLogger(AssessmentTokenService.class);
    private static final Duration DEFAULT_TOKEN_TTL = Duration.ofDays(7);

    private final JdbcTemplate jdbcTemplate;
    private final SecureRandom secureRandom = new SecureRandom();

    public AssessmentTokenService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public record TokenCreationResult(
        UUID tokenId,
        UUID customerId,
        String rawToken,
        String formType,
        Instant expiresAt
    ) {}

    public record TokenValidationResult(
        UUID tokenId,
        UUID tenantId,
        UUID customerId,
        String formType,
        String customerFirstName,
        boolean valid,
        String rejectionReason
    ) {}

    /**
     * Issues a cryptographically secure, single-use assessment link token.
     */
    @Transactional
    public TokenCreationResult issueToken(
        UUID tenantId,
        UUID customerId,
        String formType,
        Duration ttl
    ) {
        Objects.requireNonNull(tenantId, "tenantId is required");
        Objects.requireNonNull(customerId, "customerId is required");

        String safeFormType = formType != null ? formType.trim().toUpperCase(java.util.Locale.ROOT) : "CHECKIN";
        if (!Set.of("ANAMNESIS", "CHECKIN").contains(safeFormType)) {
            throw new IllegalArgumentException("Unsupported public assessment form type.");
        }

        Duration effectiveTtl = ttl != null ? ttl : DEFAULT_TOKEN_TTL;
        if (effectiveTtl.compareTo(Duration.ofMinutes(5)) < 0 || effectiveTtl.compareTo(Duration.ofDays(30)) > 0) {
            throw new IllegalArgumentException("Assessment token TTL must be between 5 minutes and 30 days.");
        }

        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        String rawToken = HexFormat.of().formatHex(randomBytes);
        String tokenHash = hashToken(rawToken);

        UUID tokenId = UUID.randomUUID();
        Instant expiresAt = Instant.now().plus(effectiveTtl);

        jdbcTemplate.update("""
            INSERT INTO public.trainer_assessment_tokens (
                id, tenant_id, customer_id, token_hash, form_type, single_use, expires_at, created_at
            ) VALUES (?, ?, ?, ?, ?, TRUE, ?, now())
            """,
            tokenId, tenantId, customerId, tokenHash, safeFormType, Timestamp.from(expiresAt)
        );

        log.info("Issued single-use assessment token for customer {} with formType {}", customerId, safeFormType);
        return new TokenCreationResult(tokenId, customerId, rawToken, safeFormType, expiresAt);
    }

    /**
     * Validates a raw public token against its stored hash without revealing sensitive information.
     */
    @Transactional(readOnly = true)
    public TokenValidationResult validateToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank() || rawToken.length() != 64) {
            return new TokenValidationResult(null, null, null, null, null, false, "Token inválido ou malformado.");
        }

        String tokenHash = hashToken(rawToken);

        List<TokenValidationResult> results = jdbcTemplate.query("""
            SELECT t.id, t.tenant_id, t.customer_id, t.form_type, t.used_at, t.expires_at,
                   c.full_name AS customer_full_name
              FROM public.trainer_assessment_tokens t
              JOIN public.customers c ON c.tenant_id = t.tenant_id AND c.id = t.customer_id
             WHERE t.token_hash = ?
            """,
            (rs, idx) -> {
                UUID id = rs.getObject("id", UUID.class);
                UUID tenantId = rs.getObject("tenant_id", UUID.class);
                UUID customerId = rs.getObject("customer_id", UUID.class);
                String formType = rs.getString("form_type");
                Timestamp usedAt = rs.getTimestamp("used_at");
                Timestamp expiresAt = rs.getTimestamp("expires_at");
                String fullName = rs.getString("customer_full_name");
                String firstName = (fullName != null && !fullName.isBlank()) ? fullName.split("\\s+")[0] : "Aluno";

                if (usedAt != null) {
                    return new TokenValidationResult(id, tenantId, customerId, formType, firstName, false, "Este formulário já foi respondido e não pode ser reutilizado.");
                }
                if (expiresAt != null && expiresAt.toInstant().isBefore(Instant.now())) {
                    return new TokenValidationResult(id, tenantId, customerId, formType, firstName, false, "O link deste formulário expirou. Solicite um novo link ao seu treinador.");
                }
                return new TokenValidationResult(id, tenantId, customerId, formType, firstName, true, null);
            },
            tokenHash
        );

        if (results.isEmpty()) {
            return new TokenValidationResult(null, null, null, null, null, false, "Token não encontrado ou inválido.");
        }

        return results.get(0);
    }

    /**
     * Atomically marks a token as consumed upon successful submission.
     */
    @Transactional
    public boolean consumeToken(UUID tokenId, String expectedFormType) {
        if (tokenId == null || expectedFormType == null || expectedFormType.isBlank()) {
            return false;
        }
        String normalizedType = expectedFormType.trim().toUpperCase(java.util.Locale.ROOT);
        if (!Set.of("ANAMNESIS", "CHECKIN").contains(normalizedType)) {
            return false;
        }

        // The conditional UPDATE is the concurrency boundary: only one request can
        // claim a valid, unexpired token of the expected form type.
        int updated = jdbcTemplate.update("""
            UPDATE public.trainer_assessment_tokens
               SET used_at = now()
             WHERE id = ?
               AND form_type = ?
               AND used_at IS NULL
               AND expires_at > now()
            """,
            tokenId, normalizedType
        );
        return updated == 1;
    }

    public static String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.trim().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }
}
