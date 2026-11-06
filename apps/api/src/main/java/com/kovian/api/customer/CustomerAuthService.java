package com.kovian.api.customer;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CustomerAuthService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final BCryptPasswordEncoder PASSWORD_ENCODER = new BCryptPasswordEncoder();
    public static final String ISSUER_KOVIAN_CUSTOMER = "kovian:customer-auth";

    private final JdbcTemplate jdbc;
    private final String emailProvider;
    private final String smtpHost;

    public CustomerAuthService(
            JdbcTemplate jdbc,
            @Value("${kovian.email.provider:}") String emailProvider,
            @Value("${spring.mail.host:}") String smtpHost
    ) {
        this.jdbc = jdbc;
        this.emailProvider = emailProvider == null ? "" : emailProvider.trim();
        this.smtpHost = smtpHost == null ? "" : smtpHost.trim();
    }

    public boolean isEmailProviderConfigured() {
        return !emailProvider.isBlank() || !smtpHost.isBlank();
    }

    /**
     * Inspects email delivery configuration and determines the real delivery status.
     * Never fabricates delivery confirmation when no real email provider is configured.
     */
    public DeliveryResult evaluateEmailDelivery(String recipientEmail, String subject, String messageContent) {
        // Configuration alone is not proof of delivery. The provider adapter must
        // perform a real dispatch before this status can ever become SENT.
        return new DeliveryResult(
            "PENDING",
            "Provedor de e-mail não configurado ou integração de envio ainda não implementada. A entrega não foi confirmada.",
            null
        );
    }

    @Transactional(readOnly = true)
    public ValidatedInvitation validateInvitation(String rawToken) {
        if (rawToken == null || rawToken.trim().length() < 32 || rawToken.trim().length() > 128) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Formato de token de convite inválido.");
        }
        byte[] digest = sha256(rawToken.trim());
        List<InvitationRow> rows = jdbc.query("""
            SELECT i.id, i.tenant_id, i.customer_id, i.email_snapshot, i.expires_at,
                   i.consumed_at, i.revoked_at, i.delivery_status, i.delivery_error,
                   t.slug AS tenant_slug, t.display_name AS tenant_name,
                   c.full_name AS customer_name
              FROM customer_portal_invitations i
              JOIN tenants t ON t.id = i.tenant_id
              JOIN customers c ON c.tenant_id = i.tenant_id AND c.id = i.customer_id
             WHERE i.token_digest = ?
            """, (rs, rowNum) -> new InvitationRow(
                rs.getObject("id", UUID.class),
                rs.getObject("tenant_id", UUID.class),
                rs.getObject("customer_id", UUID.class),
                rs.getString("email_snapshot"),
                rs.getTimestamp("expires_at").toInstant(),
                rs.getTimestamp("consumed_at") == null ? null : rs.getTimestamp("consumed_at").toInstant(),
                rs.getTimestamp("revoked_at") == null ? null : rs.getTimestamp("revoked_at").toInstant(),
                rs.getString("delivery_status"),
                rs.getString("delivery_error"),
                rs.getString("tenant_slug"),
                rs.getString("tenant_name"),
                rs.getString("customer_name")
            ), digest);

        if (rows.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Convite não encontrado ou inválido.");
        }
        InvitationRow row = rows.get(0);
        if (row.revokedAt != null) {
            throw new ResponseStatusException(HttpStatus.GONE, "Este convite foi revogado pela administração.");
        }
        if (row.consumedAt != null) {
            throw new ResponseStatusException(HttpStatus.GONE, "Este convite já foi utilizado para ativar o acesso.");
        }
        if (row.expiresAt.isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.GONE, "Este convite expirou. Solicite um novo envio ao estabelecimento.");
        }
        return new ValidatedInvitation(
            row.id,
            row.tenantId,
            row.tenantSlug,
            row.tenantName,
            row.customerId,
            row.customerName,
            row.emailSnapshot,
            row.expiresAt.toString()
        );
    }

    @Transactional
    public CustomerSessionResponse activateInvitation(String rawToken, String password, String displayName) {
        if (password == null || password.length() < 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A senha deve conter no mínimo 8 caracteres.");
        }
        ValidatedInvitation inv = validateInvitation(rawToken);
        byte[] digest = sha256(rawToken.trim());

        String normalizedEmail = inv.email().toLowerCase(Locale.ROOT);
        String name = displayName != null && !displayName.isBlank() ? displayName.trim() : inv.customerName();
        String passwordHash = PASSWORD_ENCODER.encode(password);

        // Find or create customer account
        UUID customerAccountId;
        List<UUID> existingAccounts = jdbc.query(
            "SELECT id FROM customer_accounts WHERE lower(email) = ?",
            (rs, i) -> rs.getObject("id", UUID.class),
            normalizedEmail
        );
        if (!existingAccounts.isEmpty()) {
            // An invitation for an existing email must never reset a shared account's
            // password. The authenticated account can link this tenant invitation below.
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Esta conta já existe. Entre com sua senha atual e vincule o convite à conta existente."
            );
        }

        customerAccountId = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO customer_accounts (id, email, full_name, password_hash, status)
            VALUES (?, ?, ?, ?, 'ACTIVE')
            """, customerAccountId, normalizedEmail, name, passwordHash);

        // Link customer account to tenant customer profile via customer_portal_identities
        try {
            jdbc.update("""
                INSERT INTO customer_portal_identities
                    (tenant_id, customer_id, identity_issuer, external_subject)
                VALUES (?, ?, ?, ?)
                ON CONFLICT (tenant_id, customer_id) WHERE revoked_at IS NULL
                DO UPDATE SET external_subject = EXCLUDED.external_subject, linked_at = now()
                """, inv.tenantId(), inv.customerId(), ISSUER_KOVIAN_CUSTOMER, customerAccountId.toString());
        } catch (DataIntegrityViolationException conflict) {
            // Already linked to this external subject or customer
        }

        // Consume invitation (single-use invariant)
        int consumed = jdbc.update("""
            UPDATE customer_portal_invitations
               SET consumed_at = now(),
                   delivery_status = 'ACTIVATED'
             WHERE token_digest = ? AND consumed_at IS NULL AND revoked_at IS NULL
            """, digest);
        if (consumed != 1) {
            throw new ResponseStatusException(HttpStatus.GONE, "O convite já foi utilizado ou revogado.");
        }

        // Issue new customer session
        return createSession(customerAccountId, normalizedEmail, name);
    }


    @Transactional
    public void linkInvitationToExistingAccount(String rawToken, UUID customerAccountId) {
        ValidatedInvitation invitation = validateInvitation(rawToken);
        List<String> emails = jdbc.query("""
            SELECT email
              FROM customer_accounts
             WHERE id = ? AND status = 'ACTIVE'
            """, (rs, row) -> rs.getString("email"), customerAccountId);
        if (emails.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Conta de cliente inválida ou inativa.");
        }

        String accountEmail = emails.get(0);
        if (accountEmail == null || !accountEmail.trim().equalsIgnoreCase(invitation.email())) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "O convite precisa corresponder ao e-mail da conta autenticada."
            );
        }

        String externalSubject = customerAccountId.toString();
        int linked = jdbc.update("""
            INSERT INTO customer_portal_identities
                (tenant_id, customer_id, identity_issuer, external_subject)
            VALUES (?, ?, ?, ?)
            ON CONFLICT (tenant_id, customer_id) WHERE revoked_at IS NULL
            DO NOTHING
            """, invitation.tenantId(), invitation.customerId(), ISSUER_KOVIAN_CUSTOMER, externalSubject);

        if (linked == 0) {
            List<String> existingSubjects = jdbc.query("""
                SELECT external_subject
                  FROM customer_portal_identities
                 WHERE tenant_id = ? AND customer_id = ? AND revoked_at IS NULL
                """, (rs, row) -> rs.getString("external_subject"),
                invitation.tenantId(), invitation.customerId());
            if (existingSubjects.isEmpty() || !externalSubject.equals(existingSubjects.get(0))) {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Este cadastro já está vinculado a outra conta do portal."
                );
            }
        }

        int consumed = jdbc.update("""
            UPDATE customer_portal_invitations
               SET consumed_at = now(), delivery_status = 'ACTIVATED'
             WHERE token_digest = ? AND consumed_at IS NULL
               AND revoked_at IS NULL AND expires_at > now()
            """, sha256(rawToken.trim()));
        if (consumed != 1) {
            throw new ResponseStatusException(HttpStatus.GONE, "O convite já foi utilizado, expirou ou foi revogado.");
        }
    }

    @Transactional
    public CustomerSessionResponse login(String email, String password, String clientIp, String userAgent) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "E-mail e senha são obrigatórios.");
        }
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        List<CustomerAccountRow> accounts = jdbc.query("""
            SELECT id, email, full_name, password_hash, status
              FROM customer_accounts
             WHERE lower(email) = ? AND status = 'ACTIVE'
            """, (rs, i) -> new CustomerAccountRow(
                rs.getObject("id", UUID.class),
                rs.getString("email"),
                rs.getString("full_name"),
                rs.getString("password_hash"),
                rs.getString("status")
            ), normalizedEmail);

        if (accounts.isEmpty() || !PASSWORD_ENCODER.matches(password, accounts.get(0).passwordHash)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "E-mail ou senha incorretos.");
        }
        CustomerAccountRow account = accounts.get(0);
        return createSession(account.id, account.email, account.fullName);
    }

    @Transactional
    public CustomerSessionResponse createSession(UUID customerAccountId, String email, String fullName) {
        byte[] tokenBytes = new byte[32];
        RANDOM.nextBytes(tokenBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
        byte[] digest = sha256(rawToken);
        Instant expiresAt = Instant.now().plus(Duration.ofDays(30));

        jdbc.update("""
            INSERT INTO customer_portal_sessions
                (customer_account_id, token_digest, expires_at)
            VALUES (?, ?, ?)
            """, customerAccountId, digest, Timestamp.from(expiresAt));

        List<LinkedTenantView> linkedTenants = listLinkedTenants(customerAccountId);
        return new CustomerSessionResponse(
            rawToken,
            expiresAt.toString(),
            new CustomerView(customerAccountId.toString(), email, fullName),
            linkedTenants
        );
    }

    @Transactional(readOnly = true)
    public CustomerAccountView authenticateSessionToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sessão de cliente ausente ou inválida.");
        }
        byte[] digest = sha256(rawToken.trim());
        List<CustomerAccountView> list = jdbc.query("""
            SELECT a.id, a.email, a.full_name, a.status, s.id AS session_id, s.expires_at
              FROM customer_portal_sessions s
              JOIN customer_accounts a ON a.id = s.customer_account_id
             WHERE s.token_digest = ? AND s.revoked_at IS NULL AND s.expires_at > now()
               AND a.status = 'ACTIVE'
            """, (rs, i) -> new CustomerAccountView(
                rs.getObject("id", UUID.class),
                rs.getString("email"),
                rs.getString("full_name"),
                rs.getString("status"),
                rs.getObject("session_id", UUID.class)
            ), digest);

        if (list.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sessão expirada ou revogada. Faça login novamente.");
        }
        CustomerAccountView account = list.get(0);
        // Bump last seen
        jdbc.update("UPDATE customer_portal_sessions SET last_seen_at = now() WHERE id = ?", account.sessionId());
        return account;
    }

    @Transactional
    public void logout(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) return;
        byte[] digest = sha256(rawToken.trim());
        jdbc.update("UPDATE customer_portal_sessions SET revoked_at = now() WHERE token_digest = ?", digest);
    }

    @Transactional(readOnly = true)
    public List<LinkedTenantView> listLinkedTenants(UUID customerAccountId) {
        return jdbc.query("""
            SELECT t.id AS tenant_id, t.slug AS tenant_slug, t.display_name AS tenant_name,
                   c.id AS customer_id, c.full_name, c.status AS customer_status
              FROM customer_portal_identities p
              JOIN tenants t ON t.id = p.tenant_id
              JOIN customers c ON c.tenant_id = p.tenant_id AND c.id = p.customer_id
             WHERE p.identity_issuer = ? AND p.external_subject = ?
               AND p.revoked_at IS NULL AND t.status = 'ACTIVE' AND c.status = 'ACTIVE'
             ORDER BY t.display_name ASC
            """, (rs, i) -> new LinkedTenantView(
                rs.getObject("tenant_id", UUID.class).toString(),
                rs.getString("tenant_slug"),
                rs.getString("tenant_name"),
                rs.getObject("customer_id", UUID.class).toString(),
                rs.getString("full_name")
            ), ISSUER_KOVIAN_CUSTOMER, customerAccountId.toString());
    }

    @Transactional
    public void changePassword(UUID customerAccountId, String currentPassword, String newPassword) {
        if (newPassword == null || newPassword.length() < 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A nova senha deve ter no mínimo 8 caracteres.");
        }
        String currentHash = jdbc.queryForObject(
            "SELECT password_hash FROM customer_accounts WHERE id = ?",
            String.class,
            customerAccountId
        );
        if (currentHash == null || !PASSWORD_ENCODER.matches(currentPassword, currentHash)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A senha atual informada está incorreta.");
        }
        jdbc.update(
            "UPDATE customer_accounts SET password_hash = ?, updated_at = now() WHERE id = ?",
            PASSWORD_ENCODER.encode(newPassword),
            customerAccountId
        );
    }

    @Transactional
    public ForgotPasswordResponse forgotPassword(String email) {
        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe o e-mail cadastrado.");
        }

        // Do not disclose account existence or return a password-reset bearer token
        // in an unauthenticated API response. A real delivery adapter is required
        // before issuing a reset token to the customer.
        return new ForgotPasswordResponse(
            true,
            "Se o e-mail estiver cadastrado, as instruções serão processadas quando o serviço de e-mail estiver disponível.",
            null
        );
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        if (newPassword == null || newPassword.length() < 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A nova senha deve ter no mínimo 8 caracteres.");
        }
        byte[] digest = sha256(rawToken.trim());
        List<ResetRow> rows = jdbc.query("""
            SELECT id, customer_account_id, expires_at, consumed_at
              FROM customer_password_resets
             WHERE token_digest = ?
            """, (rs, i) -> new ResetRow(
                rs.getObject("id", UUID.class),
                rs.getObject("customer_account_id", UUID.class),
                rs.getTimestamp("expires_at").toInstant(),
                rs.getTimestamp("consumed_at") == null ? null : rs.getTimestamp("consumed_at").toInstant()
            ), digest);

        if (rows.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Token de recuperação inválido.");
        }
        ResetRow row = rows.get(0);
        if (row.consumedAt != null) {
            throw new ResponseStatusException(HttpStatus.GONE, "Este link de recuperação já foi utilizado.");
        }
        if (row.expiresAt.isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.GONE, "O link de recuperação expirou.");
        }

        // Update password and consume token
        jdbc.update(
            "UPDATE customer_accounts SET password_hash = ?, updated_at = now() WHERE id = ?",
            PASSWORD_ENCODER.encode(newPassword),
            row.customerAccountId
        );
        jdbc.update("UPDATE customer_password_resets SET consumed_at = now() WHERE id = ?", row.id);
        // Invalidate all previous customer sessions
        jdbc.update("UPDATE customer_portal_sessions SET revoked_at = now() WHERE customer_account_id = ?", row.customerAccountId);
    }

    @Transactional(readOnly = true)
    public CustomerInvitationStatusView getInvitationStatus(UUID tenantId, UUID customerId) {
        List<InvitationStatusRow> list = jdbc.query("""
            SELECT id, email_snapshot, delivery_status, delivery_error, created_at, expires_at, consumed_at, revoked_at
              FROM customer_portal_invitations
             WHERE tenant_id = ? AND customer_id = ?
             ORDER BY created_at DESC
             LIMIT 1
            """, (rs, i) -> new InvitationStatusRow(
                rs.getObject("id", UUID.class),
                rs.getString("email_snapshot"),
                rs.getString("delivery_status"),
                rs.getString("delivery_error"),
                rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("expires_at").toInstant(),
                rs.getTimestamp("consumed_at") == null ? null : rs.getTimestamp("consumed_at").toInstant(),
                rs.getTimestamp("revoked_at") == null ? null : rs.getTimestamp("revoked_at").toInstant()
            ), tenantId, customerId);

        if (list.isEmpty()) {
            return new CustomerInvitationStatusView(false, "NONE", null, null, null, null, null, false, false);
        }
        InvitationStatusRow r = list.get(0);
        boolean isExpired = r.expiresAt.isBefore(Instant.now());
        boolean isActivated = r.consumedAt != null;
        String status = isActivated ? "ACTIVATED" : r.revokedAt != null ? "REVOKED" : isExpired ? "EXPIRED" : r.deliveryStatus;
        return new CustomerInvitationStatusView(
            true,
            status,
            r.deliveryError,
            r.emailSnapshot,
            r.createdAt.toString(),
            r.expiresAt.toString(),
            r.consumedAt == null ? null : r.consumedAt.toString(),
            isExpired,
            isActivated
        );
    }

    private static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    public record DeliveryResult(String status, String error, Instant attemptedAt) {}
    public record ValidatedInvitation(UUID id, UUID tenantId, String tenantSlug, String tenantName, UUID customerId, String customerName, String email, String expiresAt) {}
    public record CustomerSessionResponse(String token, String expiresAt, CustomerView customer, List<LinkedTenantView> linkedTenants) {}
    public record CustomerView(String id, String email, String fullName) {}
    public record CustomerAccountView(UUID id, String email, String fullName, String status, UUID sessionId) {}
    public record LinkedTenantView(String tenantId, String tenantSlug, String tenantName, String customerId, String fullName) {}
    public record ForgotPasswordResponse(boolean success, String message, String recoveryToken) {}
    public record CustomerInvitationStatusView(boolean hasInvitation, String status, String deliveryError, String email, String createdAt, String expiresAt, String consumedAt, boolean isExpired, boolean isActivated) {}

    private record InvitationRow(UUID id, UUID tenantId, UUID customerId, String emailSnapshot, Instant expiresAt, Instant consumedAt, Instant revokedAt, String deliveryStatus, String deliveryError, String tenantSlug, String tenantName, String customerName) {}
    private record CustomerAccountRow(UUID id, String email, String fullName, String passwordHash, String status) {}
    private record ResetRow(UUID id, UUID customerAccountId, Instant expiresAt, Instant consumedAt) {}
    private record InvitationStatusRow(UUID id, String emailSnapshot, String deliveryStatus, String deliveryError, Instant createdAt, Instant expiresAt, Instant consumedAt, Instant revokedAt) {}
}
