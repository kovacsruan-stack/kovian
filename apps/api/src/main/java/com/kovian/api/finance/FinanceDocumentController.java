package com.kovian.api.finance;

import com.kovian.api.tenant.TenantScoped;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.DateTimeException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/tenants/{tenantSlug}/finance/documents")
@TenantScoped
public class FinanceDocumentController {
    private static final Set<String> WRITE_ROLES = Set.of("OWNER", "ADMIN", "MANAGER");
    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;
    private final EnterpriseFinanceController ledger;

    public FinanceDocumentController(JdbcTemplate jdbc, TenantAccessService tenantAccess,
            EnterpriseFinanceController ledger) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
        this.ledger = ledger;
    }

    @GetMapping("/revenue-summary")
    public List<FinanceRevenueSummaryView> revenueSummary(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @RequestParam LocalDate monthStart,
            @RequestParam LocalDate rollingStart,
            @RequestParam LocalDate endDate,
            @RequestParam(defaultValue = "America/Sao_Paulo") String timeZone) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        if (monthStart.isAfter(endDate) || rollingStart.isAfter(endDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Revenue summary date range is invalid");
        }
        final String zone;
        try {
            zone = ZoneId.of(timeZone).getId();
        } catch (DateTimeException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown business timezone", exception);
        }
        return jdbc.query("""
            SELECT d.currency,
                   COALESCE(SUM(CASE WHEN DATE(s.occurred_at AT TIME ZONE ?) >= ? THEN s.amount ELSE 0 END), 0) AS month_amount,
                   COALESCE(SUM(CASE WHEN DATE(s.occurred_at AT TIME ZONE ?) >= ? THEN s.amount ELSE 0 END), 0) AS rolling_amount,
                   COUNT(*) AS settlement_count
              FROM finance_document_settlements s
              JOIN finance_documents d ON d.tenant_id = s.tenant_id AND d.id = s.document_id
             WHERE s.tenant_id = ? AND d.kind = 'RECEIVABLE'
               AND s.occurred_at >= (CAST(? AS date)::timestamp AT TIME ZONE ?)
               AND s.occurred_at < ((CAST(? AS date) + INTERVAL '1 day')::timestamp AT TIME ZONE ?)
             GROUP BY d.currency
             ORDER BY d.currency
            """, (rs, row) -> new FinanceRevenueSummaryView(
                rs.getString("currency"), rs.getBigDecimal("month_amount"),
                rs.getBigDecimal("rolling_amount"), rs.getLong("settlement_count")),
            zone, monthStart, zone, rollingStart, tenant.tenantId(),
            rollingStart.isBefore(monthStart) ? rollingStart : monthStart, zone, endDate, zone);
    }

    @GetMapping
    public List<FinanceDocumentView> list(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @RequestParam(defaultValue = "100") int limit,
            @RequestParam(required = false) String status) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        if (limit < 1 || limit > 200) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Limit must be 1..200");
        String normalizedStatus = status == null || status.isBlank() ? "" : status.trim().toUpperCase(Locale.ROOT);
        if (!normalizedStatus.isEmpty() && !Set.of("OPEN", "PARTIALLY_SETTLED", "SETTLED", "VOID").contains(normalizedStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown finance document status");
        }
        return jdbc.query("""
            SELECT d.id, d.kind, d.idempotency_key, d.reference, d.counterparty_name, d.customer_id,
                   d.description, d.currency, d.total_amount, d.due_date, d.status, d.control_account_id,
                   d.offset_account_id, d.accrual_journal_id, d.occurred_at, d.created_at,
                   COALESCE(SUM(s.amount), 0) AS settled_amount
              FROM finance_documents d
              LEFT JOIN finance_document_settlements s ON s.tenant_id = d.tenant_id AND s.document_id = d.id
             WHERE d.tenant_id = ? AND (? = '' OR d.status = ?)
             GROUP BY d.id
             ORDER BY d.due_date, d.created_at DESC
             LIMIT ?
            """, (rs, row) -> mapDocument(rs), tenant.tenantId(), normalizedStatus, normalizedStatus, limit);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public FinanceDocumentView create(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @Valid @RequestBody CreateFinanceDocumentRequest request) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWriteRole(tenant);
        String kind = request.kind().trim().toUpperCase(Locale.ROOT);
        String key = request.idempotencyKey().trim();
        String currency = request.currency().trim().toUpperCase(Locale.ROOT);
        String counterparty = request.counterpartyName().trim();
        String description = request.description().trim();
        String reference = request.reference() == null || request.reference().isBlank() ? null : request.reference().trim();
        if (!Set.of("RECEIVABLE", "PAYABLE").contains(kind)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Kind must be RECEIVABLE or PAYABLE");
        }
        if (request.amount() == null || request.amount().signum() <= 0
                || request.amount().scale() > 4 || request.amount().precision() > 19) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Amount must be positive with at most 4 decimal places");
        }
        List<FinanceDocumentView> prior = findByKey(tenant.tenantId(), key);
        if (!prior.isEmpty()) return returnIfSame(prior.get(0), request, kind, currency, reference, counterparty, description);

        String controlType = "RECEIVABLE".equals(kind) ? "ASSET" : "LIABILITY";
        String offsetType = "RECEIVABLE".equals(kind) ? "REVENUE" : "EXPENSE";
        requireAccount(tenant.tenantId(), request.controlAccountId(), currency, controlType);
        requireAccount(tenant.tenantId(), request.offsetAccountId(), currency, offsetType);
        if (request.customerId() != null && !"RECEIVABLE".equals(kind)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A customer can only be linked to a receivable");
        }
        if (request.customerId() != null) {
            Integer customerCount = jdbc.queryForObject("""
                SELECT COUNT(*) FROM customers WHERE tenant_id = ? AND id = ? AND status = 'ACTIVE'
                """, Integer.class, tenant.tenantId(), request.customerId());
            if (customerCount == null || customerCount != 1) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Customer must be active and belong to this tenant");
            }
        }

        UUID id = UUID.randomUUID();
        int inserted = jdbc.update("""
            INSERT INTO finance_documents
                (id, tenant_id, kind, idempotency_key, reference, counterparty_name, customer_id,
                 description, currency, total_amount, due_date, occurred_at, status, control_account_id,
                 offset_account_id, created_by_membership_id)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'OPEN', ?, ?, ?)
            ON CONFLICT (tenant_id, idempotency_key) DO NOTHING
            """, id, tenant.tenantId(), kind, key, reference, counterparty, request.customerId(),
            description, currency, request.amount(), request.dueDate(), request.occurredAt(), request.controlAccountId(),
            request.offsetAccountId(), tenant.membershipId());
        if (inserted == 0) {
            List<FinanceDocumentView> raced = findByKey(tenant.tenantId(), key);
            if (!raced.isEmpty()) return returnIfSame(raced.get(0), request, kind, currency, reference, counterparty, description);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Document idempotency key was already used");
        }

        List<EnterpriseFinanceController.JournalLineInput> lines = "RECEIVABLE".equals(kind)
            ? List.of(
                new EnterpriseFinanceController.JournalLineInput(request.controlAccountId(), "DEBIT", request.amount(), "Accounts receivable"),
                new EnterpriseFinanceController.JournalLineInput(request.offsetAccountId(), "CREDIT", request.amount(), "Revenue recognition"))
            : List.of(
                new EnterpriseFinanceController.JournalLineInput(request.offsetAccountId(), "DEBIT", request.amount(), "Expense recognition"),
                new EnterpriseFinanceController.JournalLineInput(request.controlAccountId(), "CREDIT", request.amount(), "Accounts payable"));
        var accrual = ledger.postJournal(authentication, tenantSlug,
            new EnterpriseFinanceController.PostJournalRequest("document-accrual:" + id,
                description, currency, request.occurredAt(), lines));
        jdbc.update("UPDATE finance_documents SET accrual_journal_id = ?, updated_at = now() WHERE tenant_id = ? AND id = ?",
            accrual.id(), tenant.tenantId(), id);
        audit(tenant, "FINANCE_DOCUMENT_CREATED", id);
        return findById(tenant.tenantId(), id);
    }

    @PostMapping("/{documentId}/settlements")
    @Transactional
    public FinanceSettlementView settle(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @PathVariable UUID documentId,
            @Valid @RequestBody SettleFinanceDocumentRequest request) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWriteRole(tenant);
        List<UUID> lockedDocuments = jdbc.query("""
            SELECT id FROM finance_documents WHERE tenant_id = ? AND id = ? FOR UPDATE
            """, (rs, row) -> rs.getObject("id", UUID.class), tenant.tenantId(), documentId);
        if (lockedDocuments.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Finance document not found in this tenant");
        FinanceDocumentView document = findById(tenant.tenantId(), documentId);
        String key = request.idempotencyKey().trim();
        if (request.amount() == null || request.amount().signum() <= 0
                || request.amount().scale() > 4 || request.amount().precision() > 19) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Settlement amount must be positive with at most 4 decimal places");
        }
        List<FinanceSettlementView> prior = findSettlementByKey(tenant.tenantId(), key);
        if (!prior.isEmpty()) {
            FinanceSettlementView existing = prior.get(0);
            boolean same = existing.documentId().equals(documentId)
                && existing.amount().compareTo(request.amount()) == 0
                && existing.occurredAt().toInstant().equals(request.occurredAt().toInstant())
                && existing.cashAccountId().equals(request.cashAccountId());
            if (same) return existing;
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Settlement idempotency key was already used for a different request");
        }
        if ("VOID".equals(document.status()) || "SETTLED".equals(document.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only open or partially settled documents can receive a settlement");
        }
        BigDecimal settled = new BigDecimal(document.settledAmount());
        BigDecimal outstanding = new BigDecimal(document.totalAmount()).subtract(settled);
        if (request.amount().compareTo(outstanding) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Settlement exceeds the outstanding document amount");
        }
        requireAccount(tenant.tenantId(), request.cashAccountId(), document.currency(), "ASSET");
        if (request.cashAccountId().equals(document.controlAccountId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cash and control accounts must be different");
        }
        UUID settlementId = UUID.randomUUID();
        int insertedSettlement = jdbc.update("""
            INSERT INTO finance_document_settlements
                (id, tenant_id, document_id, idempotency_key, amount, occurred_at, cash_account_id, created_by_membership_id)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (tenant_id, idempotency_key) DO NOTHING
            """, settlementId, tenant.tenantId(), documentId, key, request.amount(),
            request.occurredAt(), request.cashAccountId(), tenant.membershipId());
        if (insertedSettlement == 0) {
            List<FinanceSettlementView> raced = findSettlementByKey(tenant.tenantId(), key);
            if (!raced.isEmpty()) {
                FinanceSettlementView existing = raced.get(0);
                boolean same = existing.documentId().equals(documentId)
                    && existing.amount().compareTo(request.amount()) == 0
                    && existing.occurredAt().toInstant().equals(request.occurredAt().toInstant())
                    && existing.cashAccountId().equals(request.cashAccountId());
                if (same) return existing;
            }
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Settlement idempotency key was already used for a different request");
        }
        List<EnterpriseFinanceController.JournalLineInput> lines = "RECEIVABLE".equals(document.kind())
            ? List.of(
                new EnterpriseFinanceController.JournalLineInput(request.cashAccountId(), "DEBIT", request.amount(), "Receivable settlement"),
                new EnterpriseFinanceController.JournalLineInput(document.controlAccountId(), "CREDIT", request.amount(), "Reduce accounts receivable"))
            : List.of(
                new EnterpriseFinanceController.JournalLineInput(document.controlAccountId(), "DEBIT", request.amount(), "Reduce accounts payable"),
                new EnterpriseFinanceController.JournalLineInput(request.cashAccountId(), "CREDIT", request.amount(), "Payable settlement"));
        var journal = ledger.postJournal(authentication, tenantSlug,
            new EnterpriseFinanceController.PostJournalRequest("document-settlement:" + settlementId,
                "Settlement of document " + documentId, document.currency(), request.occurredAt(), lines));
        jdbc.update("UPDATE finance_document_settlements SET journal_id = ? WHERE tenant_id = ? AND id = ?",
            journal.id(), tenant.tenantId(), settlementId);
        BigDecimal settledAfter = settled.add(request.amount());
        String nextStatus = settledAfter.compareTo(new BigDecimal(document.totalAmount())) == 0
            ? "SETTLED" : "PARTIALLY_SETTLED";
        jdbc.update("UPDATE finance_documents SET status = ?, updated_at = now() WHERE tenant_id = ? AND id = ?",
            nextStatus, tenant.tenantId(), documentId);
        audit(tenant, "FINANCE_DOCUMENT_SETTLED", documentId);
        return findSettlementByKey(tenant.tenantId(), key).get(0);
    }

    @PostMapping("/{documentId}/void")
    @Transactional
    public FinanceDocumentView voidDocument(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @PathVariable UUID documentId,
            @Valid @RequestBody VoidFinanceDocumentRequest request) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWriteRole(tenant);
        List<UUID> locked = jdbc.query("""
            SELECT id FROM finance_documents WHERE tenant_id = ? AND id = ? FOR UPDATE
            """, (rs, row) -> rs.getObject("id", UUID.class), tenant.tenantId(), documentId);
        if (locked.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Finance document not found in this tenant");
        FinanceDocumentView document = findById(tenant.tenantId(), documentId);
        if ("VOID".equals(document.status())) return document;
        if ("SETTLED".equals(document.status()) || new BigDecimal(document.settledAmount()).signum() > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "A document with settlements cannot be voided; use an audited adjustment workflow");
        }
        if (!"OPEN".equals(document.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only an open document can be voided");
        }
        if (document.accrualJournalId() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Document has no accrual journal to reverse");
        }
        String reason = request.reason() == null || request.reason().isBlank()
            ? "Void finance document " + documentId : request.reason().trim();
        ledger.reverseJournal(authentication, tenantSlug, document.accrualJournalId(),
            new EnterpriseFinanceController.ReverseJournalRequest(
                "document-void:" + documentId, request.occurredAt(), reason));
        jdbc.update("""
            UPDATE finance_documents SET status = 'VOID', updated_at = now()
             WHERE tenant_id = ? AND id = ? AND status = 'OPEN'
            """, tenant.tenantId(), documentId);
        audit(tenant, "FINANCE_DOCUMENT_VOIDED", documentId);
        return findById(tenant.tenantId(), documentId);
    }

    private List<FinanceDocumentView> findByKey(UUID tenantId, String key) {
        return jdbc.query("""
            SELECT d.id, d.kind, d.idempotency_key, d.reference, d.counterparty_name, d.customer_id,
                   d.description, d.currency, d.total_amount, d.due_date, d.status, d.control_account_id,
                   d.offset_account_id, d.accrual_journal_id, d.occurred_at, d.created_at,
                   COALESCE(SUM(s.amount), 0) AS settled_amount
              FROM finance_documents d
              LEFT JOIN finance_document_settlements s ON s.tenant_id = d.tenant_id AND s.document_id = d.id
             WHERE d.tenant_id = ? AND d.idempotency_key = ?
             GROUP BY d.id
            """, (rs, row) -> mapDocument(rs), tenantId, key);
    }

    private FinanceDocumentView findById(UUID tenantId, UUID id) {
        List<FinanceDocumentView> rows = jdbc.query("""
            SELECT d.id, d.kind, d.idempotency_key, d.reference, d.counterparty_name, d.customer_id,
                   d.description, d.currency, d.total_amount, d.due_date, d.status, d.control_account_id,
                   d.offset_account_id, d.accrual_journal_id, d.occurred_at, d.created_at,
                   COALESCE(SUM(s.amount), 0) AS settled_amount
              FROM finance_documents d
              LEFT JOIN finance_document_settlements s ON s.tenant_id = d.tenant_id AND s.document_id = d.id
             WHERE d.tenant_id = ? AND d.id = ?
             GROUP BY d.id
            """, (rs, row) -> mapDocument(rs), tenantId, id);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Finance document not found");
        return rows.get(0);
    }

    private List<FinanceSettlementView> findSettlementByKey(UUID tenantId, String key) {
        return jdbc.query("""
            SELECT id, document_id, idempotency_key, amount, occurred_at, cash_account_id, journal_id, created_at
              FROM finance_document_settlements WHERE tenant_id = ? AND idempotency_key = ?
            """, (rs, row) -> new FinanceSettlementView(rs.getObject("id", UUID.class),
                rs.getObject("document_id", UUID.class), rs.getString("idempotency_key"),
                rs.getBigDecimal("amount"), rs.getObject("occurred_at", OffsetDateTime.class),
                rs.getObject("cash_account_id", UUID.class), rs.getObject("journal_id", UUID.class),
                rs.getObject("created_at", OffsetDateTime.class)), tenantId, key);
    }

    private FinanceDocumentView returnIfSame(FinanceDocumentView prior, CreateFinanceDocumentRequest request,
            String kind, String currency, String reference, String counterparty, String description) {
        boolean same = prior.kind().equals(kind) && java.util.Objects.equals(prior.reference(), reference)
            && prior.counterpartyName().equals(counterparty) && java.util.Objects.equals(prior.customerId(), request.customerId())
            && prior.description().equals(description) && prior.currency().equals(currency)
            && new BigDecimal(prior.totalAmount()).compareTo(request.amount()) == 0
            && prior.dueDate().equals(request.dueDate())
            && prior.occurredAt().toInstant().equals(request.occurredAt().toInstant())
            && prior.controlAccountId().equals(request.controlAccountId())
            && prior.offsetAccountId().equals(request.offsetAccountId());
        if (!same) throw new ResponseStatusException(HttpStatus.CONFLICT, "Document idempotency key was already used for a different request");
        return prior;
    }

    private void requireAccount(UUID tenantId, UUID accountId, String currency, String expectedType) {
        List<String> types = jdbc.query("""
            SELECT account_type FROM finance_accounts
             WHERE tenant_id = ? AND id = ? AND active = TRUE AND currency = ?
            """, (rs, row) -> rs.getString("account_type"), tenantId, accountId, currency);
        if (types.isEmpty() || !expectedType.equals(types.get(0))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Every finance document account must be active, in this tenant, use its currency and have the required account type");
        }
    }

    private FinanceDocumentView mapDocument(java.sql.ResultSet rs) throws java.sql.SQLException {
        BigDecimal total = rs.getBigDecimal("total_amount");
        BigDecimal settled = rs.getBigDecimal("settled_amount");
        BigDecimal outstanding = total.subtract(settled);
        return new FinanceDocumentView(rs.getObject("id", UUID.class), rs.getString("kind"),
            rs.getString("idempotency_key"), rs.getString("reference"), rs.getString("counterparty_name"),
            rs.getObject("customer_id", UUID.class), rs.getString("description"), rs.getString("currency"),
            total.toPlainString(), rs.getObject("due_date", LocalDate.class), rs.getString("status"),
            rs.getObject("control_account_id", UUID.class), rs.getObject("offset_account_id", UUID.class),
            rs.getObject("accrual_journal_id", UUID.class), rs.getObject("occurred_at", OffsetDateTime.class),
            settled.toPlainString(), outstanding.toPlainString(),
            rs.getObject("created_at", OffsetDateTime.class));
    }

    private void audit(TenantMembership tenant, String action, UUID documentId) {
        jdbc.update("""
            INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, ?, 'FINANCE_DOCUMENT', ?, '{}'::jsonb)
            """, tenant.tenantId(), tenant.membershipId(), action, documentId);
    }

    private static void requireWriteRole(TenantMembership tenant) {
        if (!WRITE_ROLES.contains(tenant.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Manager, admin or owner role is required");
        }
    }

    public record CreateFinanceDocumentRequest(@NotBlank @Size(max = 16) String kind,
        @NotBlank @Size(max = 120) String idempotencyKey, @Size(max = 80) String reference,
        @NotBlank @Size(max = 160) String counterpartyName, UUID customerId,
        @NotBlank @Size(max = 500) String description, @NotBlank @Pattern(regexp = "(?i)^[A-Z]{3}$") String currency,
        @NotNull @DecimalMin(value = "0.0001") BigDecimal amount, @NotNull LocalDate dueDate,
        @NotNull OffsetDateTime occurredAt, @NotNull UUID controlAccountId, @NotNull UUID offsetAccountId) {}
    public record VoidFinanceDocumentRequest(@NotNull OffsetDateTime occurredAt, @Size(max = 500) String reason) {}
    public record SettleFinanceDocumentRequest(@NotBlank @Size(max = 120) String idempotencyKey,
        @NotNull @DecimalMin(value = "0.0001") BigDecimal amount, @NotNull OffsetDateTime occurredAt,
        @NotNull UUID cashAccountId) {}
    public record FinanceDocumentView(UUID id, String kind, String idempotencyKey, String reference,
        String counterpartyName, UUID customerId, String description, String currency, String totalAmount,
        LocalDate dueDate, String status, UUID controlAccountId, UUID offsetAccountId, UUID accrualJournalId,
        OffsetDateTime occurredAt, String settledAmount, String outstandingAmount, OffsetDateTime createdAt) {}
    public record FinanceSettlementView(UUID id, UUID documentId, String idempotencyKey, BigDecimal amount,
        OffsetDateTime occurredAt, UUID cashAccountId, UUID journalId, OffsetDateTime createdAt) {}
    public record FinanceRevenueSummaryView(String currency, BigDecimal monthAmount,
        BigDecimal rollingAmount, long settlementCount) {}
}
