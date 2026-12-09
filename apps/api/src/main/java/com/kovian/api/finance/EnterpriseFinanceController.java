package com.kovian.api.finance;

import com.kovian.api.tenant.TenantScoped;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/tenants/{tenantSlug}/finance")
@TenantScoped
public class EnterpriseFinanceController {
    private static final Set<String> WRITE_ROLES = Set.of("OWNER", "ADMIN", "MANAGER");
    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;

    public EnterpriseFinanceController(JdbcTemplate jdbc, TenantAccessService tenantAccess) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
    }

    @GetMapping("/accounts")
    public List<FinanceAccountView> listAccounts(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @RequestParam(defaultValue = "false") boolean includeInactive) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        if (includeInactive) requireWriteRole(tenant);
        return jdbc.query("""
            SELECT id, code, name, account_type, currency, active, created_at
              FROM finance_accounts WHERE tenant_id = ? AND (? = TRUE OR active = TRUE)
             ORDER BY code
            """, (rs, row) -> new FinanceAccountView(rs.getObject("id", UUID.class), rs.getString("code"),
                rs.getString("name"), rs.getString("account_type"), rs.getString("currency"),
                rs.getBoolean("active"), rs.getObject("created_at", OffsetDateTime.class)),
            tenant.tenantId(), includeInactive);
    }

    @PostMapping("/accounts")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public FinanceAccountView createAccount(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @Valid @RequestBody CreateFinanceAccountRequest request) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWriteRole(tenant);
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        String currency = request.currency().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("ASSET", "LIABILITY", "EQUITY", "REVENUE", "EXPENSE").contains(request.accountType().toUpperCase(Locale.ROOT))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported finance account type");
        }
        UUID id = UUID.randomUUID();
        try {
            jdbc.update("""
                INSERT INTO finance_accounts (id, tenant_id, code, name, account_type, currency)
                VALUES (?, ?, ?, ?, ?, ?)
                """, id, tenant.tenantId(), code, request.name().trim(),
                request.accountType().toUpperCase(Locale.ROOT), currency);
        } catch (org.springframework.dao.DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Finance account code already exists in this tenant");
        }
        audit(tenant, "FINANCE_ACCOUNT_CREATED", id);
        return jdbc.queryForObject("""
            SELECT id, code, name, account_type, currency, active, created_at
              FROM finance_accounts WHERE tenant_id = ? AND id = ?
            """, (rs, row) -> new FinanceAccountView(rs.getObject("id", UUID.class), rs.getString("code"),
                rs.getString("name"), rs.getString("account_type"), rs.getString("currency"),
                rs.getBoolean("active"), rs.getObject("created_at", OffsetDateTime.class)), tenant.tenantId(), id);
    }

    @GetMapping("/journals")
    public List<JournalView> listJournals(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @RequestParam(defaultValue = "100") int limit) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        if (limit < 1 || limit > 200) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be 1..200");
        return jdbc.query("""
            SELECT id, idempotency_key, description, currency, occurred_at, status, created_at
              FROM finance_journals WHERE tenant_id = ?
             ORDER BY occurred_at DESC, id DESC LIMIT ?
            """, (rs, row) -> new JournalView(rs.getObject("id", UUID.class), rs.getString("idempotency_key"),
                rs.getString("description"), rs.getString("currency"),
                rs.getObject("occurred_at", OffsetDateTime.class), rs.getString("status"),
                rs.getObject("created_at", OffsetDateTime.class)), tenant.tenantId(), limit);
    }

    @GetMapping("/journals/{journalId}")
    public JournalDetailView journalDetails(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @PathVariable UUID journalId) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        List<JournalView> journals = jdbc.query("""
            SELECT id, idempotency_key, description, currency, occurred_at, status, created_at
              FROM finance_journals WHERE tenant_id = ? AND id = ?
            """, (rs, row) -> new JournalView(rs.getObject("id", UUID.class), rs.getString("idempotency_key"),
                rs.getString("description"), rs.getString("currency"), rs.getObject("occurred_at", OffsetDateTime.class),
                rs.getString("status"), rs.getObject("created_at", OffsetDateTime.class)), tenant.tenantId(), journalId);
        if (journals.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Journal not found in this tenant");
        List<JournalLineDetailView> lines = jdbc.query("""
            SELECT l.account_id, a.code AS account_code, a.name AS account_name,
                   l.direction, l.amount, l.memo
              FROM finance_journal_lines l
              JOIN finance_accounts a ON a.tenant_id = l.tenant_id AND a.id = l.account_id
             WHERE l.tenant_id = ? AND l.journal_id = ?
             ORDER BY l.created_at, l.id
            """, (rs, row) -> new JournalLineDetailView(rs.getObject("account_id", UUID.class),
                rs.getString("account_code"), rs.getString("account_name"), rs.getString("direction"),
                rs.getBigDecimal("amount"), rs.getString("memo")), tenant.tenantId(), journalId);
        List<UUID> reverses = jdbc.query("""
            SELECT original_journal_id FROM finance_journal_reversals
             WHERE tenant_id = ? AND reversal_journal_id = ?
            """, (rs, row) -> rs.getObject(1, UUID.class), tenant.tenantId(), journalId);
        List<UUID> reversedBy = jdbc.query("""
            SELECT reversal_journal_id FROM finance_journal_reversals
             WHERE tenant_id = ? AND original_journal_id = ?
            """, (rs, row) -> rs.getObject(1, UUID.class), tenant.tenantId(), journalId);
        return new JournalDetailView(journals.get(0), lines,
            reverses.isEmpty() ? null : reverses.get(0), reversedBy.isEmpty() ? null : reversedBy.get(0));
    }

    @PostMapping("/journals")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public JournalView postJournal(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @Valid @RequestBody PostJournalRequest request) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWriteRole(tenant);
        String key = request.idempotencyKey().trim();
        String currency = request.currency().trim().toUpperCase(Locale.ROOT);
        List<JournalLineInput> lines = request.lines();
        if (lines.size() < 2 || lines.size() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A journal requires 2 to 100 lines");
        }
        BigDecimal debits = BigDecimal.ZERO;
        BigDecimal credits = BigDecimal.ZERO;
        for (JournalLineInput line : lines) {
            if (line.amount() == null || line.amount().signum() <= 0 || line.amount().scale() > 4
                    || line.amount().precision() > 19) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Line amounts must be positive with at most 4 decimal places");
            }
            if ("DEBIT".equals(line.direction())) debits = debits.add(line.amount());
            else if ("CREDIT".equals(line.direction())) credits = credits.add(line.amount());
            else throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Line direction must be DEBIT or CREDIT");
        }
        if (debits.compareTo(credits) != 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Journal is not balanced: debits must equal credits");
        }
        List<JournalView> prior = findJournalByKey(tenant.tenantId(), key);
        if (!prior.isEmpty()) return returnIfSame(prior.get(0), request, currency);
        List<UUID> accountIds = lines.stream().map(JournalLineInput::accountId).distinct().toList();
        if (accountIds.size() != lines.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Each account may appear only once per journal");
        }
        for (UUID accountId : accountIds) {
            Integer accountCount = jdbc.queryForObject("""
                SELECT COUNT(*) FROM finance_accounts
                 WHERE tenant_id = ? AND id = ? AND active = TRUE AND currency = ?
                """, Integer.class, tenant.tenantId(), accountId, currency);
            if (accountCount == null || accountCount != 1) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Every journal account must be active, belong to this tenant, and use the journal currency");
            }
        }
        UUID id = UUID.randomUUID();
        int inserted = jdbc.update("""
            INSERT INTO finance_journals
                (id, tenant_id, idempotency_key, description, currency, occurred_at, created_by_membership_id)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (tenant_id, idempotency_key) DO NOTHING
            """, id, tenant.tenantId(), key, request.description().trim(), currency,
            request.occurredAt(), tenant.membershipId());
        if (inserted == 0) {
            List<JournalView> raced = findJournalByKey(tenant.tenantId(), key);
            if (!raced.isEmpty()) return returnIfSame(raced.get(0), request, currency);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Idempotency key was already used");
        }
        for (JournalLineInput line : lines) {
            jdbc.update("""
                INSERT INTO finance_journal_lines (tenant_id, journal_id, account_id, direction, amount, memo)
                VALUES (?, ?, ?, ?, ?, ?)
                """, tenant.tenantId(), id, line.accountId(), line.direction(), line.amount(),
                line.memo() == null || line.memo().isBlank() ? null : line.memo().trim());
        }
        audit(tenant, "FINANCE_JOURNAL_POSTED", id);
        return findJournalByKey(tenant.tenantId(), key).get(0);
    }

    @PostMapping("/journals/{journalId}/reverse")
    @Transactional
    public JournalView reverseJournal(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @PathVariable UUID journalId,
            @Valid @RequestBody ReverseJournalRequest request) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWriteRole(tenant);
        List<JournalView> originals = jdbc.query("""
            SELECT id, idempotency_key, description, currency, occurred_at, status, created_at
              FROM finance_journals WHERE tenant_id = ? AND id = ? FOR UPDATE
            """, (rs, row) -> new JournalView(rs.getObject("id", UUID.class), rs.getString("idempotency_key"),
                rs.getString("description"), rs.getString("currency"), rs.getObject("occurred_at", OffsetDateTime.class),
                rs.getString("status"), rs.getObject("created_at", OffsetDateTime.class)), tenant.tenantId(), journalId);
        if (originals.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Journal not found in this tenant");
        JournalView original = originals.get(0);
        List<JournalView> prior = jdbc.query("""
            SELECT j.id, j.idempotency_key, j.description, j.currency, j.occurred_at, j.status, j.created_at
              FROM finance_journal_reversals r JOIN finance_journals j
                ON j.tenant_id = r.tenant_id AND j.id = r.reversal_journal_id
             WHERE r.tenant_id = ? AND r.original_journal_id = ?
            """, (rs, row) -> new JournalView(rs.getObject("id", UUID.class), rs.getString("idempotency_key"),
                rs.getString("description"), rs.getString("currency"), rs.getObject("occurred_at", OffsetDateTime.class),
                rs.getString("status"), rs.getObject("created_at", OffsetDateTime.class)), tenant.tenantId(), journalId);
        if (!prior.isEmpty()) {
            JournalView existing = prior.get(0);
            String priorReason = request.reason() == null || request.reason().isBlank() ? "Correction" : request.reason().trim();
            String expectedDescription = correctionDescription(journalId, priorReason);
            if (existing.idempotencyKey().equals(request.idempotencyKey().trim())
                    && existing.occurredAt().toInstant().equals(request.occurredAt().toInstant())
                    && existing.description().equals(expectedDescription)) return existing;
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Journal already has a different correcting entry");
        }
        if (!"POSTED".equals(original.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only a posted journal can be corrected");
        }
        List<JournalLineInput> lines = jdbc.query("""
            SELECT account_id, direction, amount, memo FROM finance_journal_lines
             WHERE tenant_id = ? AND journal_id = ? ORDER BY id
            """, (rs, row) -> new JournalLineInput(rs.getObject("account_id", UUID.class),
                "DEBIT".equals(rs.getString("direction")) ? "CREDIT" : "DEBIT",
                rs.getBigDecimal("amount"), rs.getString("memo")), tenant.tenantId(), journalId);
        if (lines.size() < 2) throw new ResponseStatusException(HttpStatus.CONFLICT, "Journal has no reversible ledger lines");
        String reason = request.reason() == null || request.reason().isBlank() ? "Correction" : request.reason().trim();
        PostJournalRequest correctionRequest = new PostJournalRequest(request.idempotencyKey().trim(),
            correctionDescription(journalId, reason), original.currency(), request.occurredAt(), lines);
        JournalView correction = postJournal(authentication, tenantSlug, correctionRequest);
        jdbc.update("""
            INSERT INTO finance_journal_reversals (tenant_id, original_journal_id, reversal_journal_id, created_by_membership_id)
            VALUES (?, ?, ?, ?)
            """, tenant.tenantId(), journalId, correction.id(), tenant.membershipId());
        jdbc.update("""
            UPDATE finance_journals SET status = 'REVERSED'
             WHERE tenant_id = ? AND id = ? AND status = 'POSTED'
            """, tenant.tenantId(), journalId);
        audit(tenant, "FINANCE_JOURNAL_REVERSED", journalId);
        return correction;
    }

    @GetMapping("/reports/trial-balance")
    public TrialBalanceReportView trialBalance(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        new com.kovian.api.billing.SaasPlanEntitlements(jdbc)
            .requireMinimumLevel(tenant.tenantId(), "reports", "advanced");
        List<TrialBalanceLineView> accounts = jdbc.query("""
            SELECT a.id, a.code, a.name, a.account_type, a.currency,
                   COALESCE(SUM(CASE WHEN j.status IN ('POSTED','REVERSED') AND l.direction = 'DEBIT' THEN l.amount ELSE 0 END), 0) AS total_debits,
                   COALESCE(SUM(CASE WHEN j.status IN ('POSTED','REVERSED') AND l.direction = 'CREDIT' THEN l.amount ELSE 0 END), 0) AS total_credits
              FROM finance_accounts a
              LEFT JOIN finance_journal_lines l ON l.tenant_id = a.tenant_id AND l.account_id = a.id
              LEFT JOIN finance_journals j ON j.tenant_id = l.tenant_id AND j.id = l.journal_id
             WHERE a.tenant_id = ?
             GROUP BY a.id, a.code, a.name, a.account_type, a.currency
             ORDER BY a.currency, a.code, a.name
            """, (rs, row) -> {
                BigDecimal debits = rs.getBigDecimal("total_debits");
                BigDecimal credits = rs.getBigDecimal("total_credits");
                return new TrialBalanceLineView(rs.getObject("id", UUID.class), rs.getString("code"),
                    rs.getString("name"), rs.getString("account_type"), rs.getString("currency"),
                    debits.toPlainString(), credits.toPlainString(), debits.subtract(credits).toPlainString());
            }, tenant.tenantId());
        Map<String, BigDecimal[]> totals = new TreeMap<>();
        for (TrialBalanceLineView account : accounts) {
            BigDecimal[] values = totals.computeIfAbsent(account.currency(), ignored ->
                new BigDecimal[] { BigDecimal.ZERO, BigDecimal.ZERO });
            values[0] = values[0].add(new BigDecimal(account.totalDebits()));
            values[1] = values[1].add(new BigDecimal(account.totalCredits()));
        }
        List<CurrencyTrialBalanceView> currencyTotals = totals.entrySet().stream()
            .map(entry -> new CurrencyTrialBalanceView(entry.getKey(), entry.getValue()[0].toPlainString(),
                entry.getValue()[1].toPlainString(),
                entry.getValue()[0].subtract(entry.getValue()[1]).toPlainString()))
            .toList();
        return new TrialBalanceReportView(OffsetDateTime.now(), accounts, currencyTotals);
    }

    @GetMapping("/reports/managerial-summary")
    public ManagerialFinanceSummaryView managerialSummary(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);

        BigDecimal ledgerRevenue = queryScalarDecimal("""
            SELECT COALESCE(SUM(CASE WHEN l.direction = 'CREDIT' THEN l.amount ELSE -l.amount END), 0)
              FROM finance_journal_lines l
              JOIN finance_journals j ON j.tenant_id = l.tenant_id AND j.id = l.journal_id
              JOIN finance_accounts a ON a.tenant_id = l.tenant_id AND a.id = l.account_id
             WHERE l.tenant_id = ? AND j.status IN ('POSTED', 'REVERSED')
               AND a.account_type = 'REVENUE' AND a.currency = 'BRL'
            """, tenant.tenantId());

        BigDecimal ledgerExpenses = queryScalarDecimal("""
            SELECT COALESCE(SUM(CASE WHEN l.direction = 'DEBIT' THEN l.amount ELSE -l.amount END), 0)
              FROM finance_journal_lines l
              JOIN finance_journals j ON j.tenant_id = l.tenant_id AND j.id = l.journal_id
              JOIN finance_accounts a ON a.tenant_id = l.tenant_id AND a.id = l.account_id
             WHERE l.tenant_id = ? AND j.status IN ('POSTED', 'REVERSED')
               AND a.account_type = 'EXPENSE' AND a.currency = 'BRL'
            """, tenant.tenantId());

        BigDecimal openReceivables = queryScalarDecimal("""
            SELECT COALESCE(SUM(d.total_amount - COALESCE(s.settled_total, 0)), 0)
              FROM finance_documents d
              LEFT JOIN LATERAL (
                   SELECT SUM(settlement.amount) AS settled_total
                     FROM finance_document_settlements settlement
                    WHERE settlement.tenant_id = d.tenant_id
                      AND settlement.document_id = d.id
               ) s ON TRUE
             WHERE d.tenant_id = ? AND d.kind = 'RECEIVABLE'
               AND d.currency = 'BRL' AND d.status IN ('OPEN', 'PARTIALLY_SETTLED')
            """, tenant.tenantId());

        BigDecimal overdueReceivables = queryScalarDecimal("""
            SELECT COALESCE(SUM(d.total_amount - COALESCE(s.settled_total, 0)), 0)
              FROM finance_documents d
              LEFT JOIN LATERAL (
                   SELECT SUM(settlement.amount) AS settled_total
                     FROM finance_document_settlements settlement
                    WHERE settlement.tenant_id = d.tenant_id
                      AND settlement.document_id = d.id
               ) s ON TRUE
             WHERE d.tenant_id = ? AND d.kind = 'RECEIVABLE'
               AND d.currency = 'BRL' AND d.status IN ('OPEN', 'PARTIALLY_SETTLED')
               AND d.due_date < CURRENT_DATE
            """, tenant.tenantId());

        BigDecimal openPayables = queryScalarDecimal("""
            SELECT COALESCE(SUM(d.total_amount - COALESCE(s.settled_total, 0)), 0)
              FROM finance_documents d
              LEFT JOIN LATERAL (
                   SELECT SUM(settlement.amount) AS settled_total
                     FROM finance_document_settlements settlement
                    WHERE settlement.tenant_id = d.tenant_id
                      AND settlement.document_id = d.id
               ) s ON TRUE
             WHERE d.tenant_id = ? AND d.kind = 'PAYABLE'
               AND d.currency = 'BRL' AND d.status IN ('OPEN', 'PARTIALLY_SETTLED')
            """, tenant.tenantId());

        BigDecimal settledCashReceivables = queryScalarDecimal("""
            SELECT COALESCE(SUM(s.amount), 0)
              FROM finance_document_settlements s
              JOIN finance_documents d ON d.tenant_id = s.tenant_id AND d.id = s.document_id
             WHERE s.tenant_id = ? AND d.kind = 'RECEIVABLE'
                AND d.currency = 'BRL' AND d.status <> 'VOID'
            """, tenant.tenantId());

        Integer activeCustomers = jdbc.queryForObject(
            "SELECT count(*) FROM customers WHERE tenant_id = ? AND status = 'ACTIVE'",
            Integer.class,
            tenant.tenantId()
        );
        int customerCount = activeCustomers == null ? 0 : activeCustomers;

        BigDecimal accrualRevenue = ledgerRevenue;
        BigDecimal cashCollected = settledCashReceivables;
        BigDecimal netIncome = accrualRevenue.subtract(ledgerExpenses);
        BigDecimal netMarginPct = accrualRevenue.compareTo(BigDecimal.ZERO) > 0
            ? netIncome.multiply(new BigDecimal("100")).divide(accrualRevenue, 2, java.math.RoundingMode.HALF_UP)
            : BigDecimal.ZERO.setScale(2, java.math.RoundingMode.HALF_UP);
        BigDecimal averageTicket = customerCount > 0
            ? accrualRevenue.divide(BigDecimal.valueOf(customerCount), 2, java.math.RoundingMode.HALF_UP)
            : BigDecimal.ZERO.setScale(2, java.math.RoundingMode.HALF_UP);

        return new ManagerialFinanceSummaryView(
            OffsetDateTime.now(),
            "BRL",
            accrualRevenue.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString(),
            cashCollected.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString(),
            ledgerExpenses.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString(),
            netIncome.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString(),
            netMarginPct.toPlainString(),
            openReceivables.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString(),
            overdueReceivables.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString(),
            openPayables.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString(),
            customerCount,
            averageTicket.toPlainString()
        );
    }

    private BigDecimal queryScalarDecimal(String sql, Object... args) {
        BigDecimal val = jdbc.queryForObject(sql, BigDecimal.class, args);
        return val == null ? BigDecimal.ZERO : val;
    }

    @GetMapping("/accounts/{accountId}/balance")
    public AccountBalanceView balance(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug, @PathVariable UUID accountId) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        List<AccountBalanceView> result = jdbc.query("""
            SELECT a.id, a.code, a.name, a.currency,
                   COALESCE(SUM(CASE WHEN j.status IN ('POSTED','REVERSED') AND l.direction = 'DEBIT' THEN l.amount WHEN j.status IN ('POSTED','REVERSED') THEN -l.amount ELSE 0 END), 0) AS net_debit
              FROM finance_accounts a
              LEFT JOIN finance_journal_lines l ON l.tenant_id = a.tenant_id AND l.account_id = a.id
              LEFT JOIN finance_journals j ON j.tenant_id = l.tenant_id AND j.id = l.journal_id AND j.status IN ('POSTED','REVERSED')
             WHERE a.tenant_id = ? AND a.id = ?
             GROUP BY a.id, a.code, a.name, a.currency
            """, (rs, row) -> new AccountBalanceView(rs.getObject("id", UUID.class), rs.getString("code"),
                rs.getString("name"), rs.getString("currency"), rs.getBigDecimal("net_debit").toPlainString()), tenant.tenantId(), accountId);
        if (result.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Finance account not found in this tenant");
        return result.get(0);
    }

    private List<JournalView> findJournalByKey(UUID tenantId, String key) {
        return jdbc.query("""
            SELECT id, idempotency_key, description, currency, occurred_at, status, created_at
              FROM finance_journals WHERE tenant_id = ? AND idempotency_key = ?
            """, (rs, row) -> new JournalView(rs.getObject("id", UUID.class), rs.getString("idempotency_key"),
                rs.getString("description"), rs.getString("currency"), rs.getObject("occurred_at", OffsetDateTime.class),
                rs.getString("status"), rs.getObject("created_at", OffsetDateTime.class)), tenantId, key);
    }

    private JournalView returnIfSame(JournalView prior, PostJournalRequest request, String currency) {
        BigDecimal debit = request.lines().stream().filter(l -> "DEBIT".equals(l.direction()))
            .map(JournalLineInput::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal credit = request.lines().stream().filter(l -> "CREDIT".equals(l.direction()))
            .map(JournalLineInput::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<JournalLineView> existing = jdbc.query("""
            SELECT account_id, direction, amount, memo FROM finance_journal_lines
             WHERE tenant_id = (SELECT tenant_id FROM finance_journals WHERE id = ?)
               AND journal_id = ? ORDER BY account_id
            """, (rs, row) -> new JournalLineView(rs.getObject("account_id", UUID.class),
                rs.getString("direction"), rs.getBigDecimal("amount"), rs.getString("memo")), prior.id(), prior.id());
        List<JournalLineInput> requested = request.lines().stream()
            .sorted(java.util.Comparator.comparing(line -> line.accountId().toString())).toList();
        boolean sameLines = existing.size() == requested.size();
        for (int i = 0; sameLines && i < existing.size(); i++) {
            JournalLineView oldLine = existing.get(i);
            JournalLineInput newLine = requested.get(i);
            sameLines = oldLine.accountId().equals(newLine.accountId())
                && oldLine.direction().equals(newLine.direction())
                && oldLine.amount().compareTo(newLine.amount()) == 0
                && java.util.Objects.equals(oldLine.memo(), newLine.memo() == null || newLine.memo().isBlank() ? null : newLine.memo().trim());
        }
        if (!prior.description().equals(request.description().trim()) || !prior.currency().equals(currency)
                || !prior.occurredAt().toInstant().equals(request.occurredAt().toInstant())
                || debit.compareTo(credit) != 0 || !sameLines) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Idempotency key was already used for a different journal");
        }
        return prior;
    }

    private String correctionDescription(UUID originalJournalId, String reason) {
        String description = "Correction of journal " + originalJournalId + ": " + reason;
        return description.length() <= 500 ? description : description.substring(0, 500);
    }

    private void audit(TenantMembership tenant, String action, UUID resourceId) {
        jdbc.update("""
            INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, ?, 'FINANCE', ?, '{}'::jsonb)
            """, tenant.tenantId(), tenant.membershipId(), action, resourceId);
    }

    private static void requireWriteRole(TenantMembership tenant) {
        if (!WRITE_ROLES.contains(tenant.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Manager, admin or owner role is required");
        }
    }

    public record CreateFinanceAccountRequest(@NotBlank @Size(max = 40) @Pattern(regexp = "^[A-Za-z0-9._-]+$") String code,
        @NotBlank @Size(max = 160) String name, @NotBlank String accountType,
        @NotBlank @Pattern(regexp = "(?i)^[A-Z]{3}$") String currency) {}
    public record FinanceAccountView(UUID id, String code, String name, String accountType, String currency,
        boolean active, OffsetDateTime createdAt) {}
    public record JournalLineInput(@NotNull UUID accountId, @NotBlank String direction,
        @NotNull BigDecimal amount, @Size(max = 240) String memo) {}
    public record PostJournalRequest(@NotBlank @Size(max = 160) String idempotencyKey,
        @NotBlank @Size(max = 500) String description, @NotBlank @Pattern(regexp = "(?i)^[A-Z]{3}$") String currency,
        @NotNull OffsetDateTime occurredAt, @NotNull @Size(min = 2, max = 100) List<@Valid JournalLineInput> lines) {}
    public record ReverseJournalRequest(@NotBlank @Size(max = 160) String idempotencyKey,
        @NotNull OffsetDateTime occurredAt, @Size(max = 500) String reason) {}
    public record JournalLineView(UUID accountId, String direction, BigDecimal amount, String memo) {}
    public record JournalLineDetailView(UUID accountId, String accountCode, String accountName,
        String direction, BigDecimal amount, String memo) {}
    public record JournalDetailView(JournalView journal, List<JournalLineDetailView> lines,
        UUID reversesJournalId, UUID reversedByJournalId) {}
    public record JournalView(UUID id, String idempotencyKey, String description, String currency,
        OffsetDateTime occurredAt, String status, OffsetDateTime createdAt) {}
    public record AccountBalanceView(UUID accountId, String code, String name, String currency, String netDebit) {}
    public record TrialBalanceLineView(UUID accountId, String code, String name, String accountType,
        String currency, String totalDebits, String totalCredits, String netDebit) {}
    public record CurrencyTrialBalanceView(String currency, String totalDebits, String totalCredits,
        String difference) {}
    public record TrialBalanceReportView(OffsetDateTime generatedAt, List<TrialBalanceLineView> accounts,
        List<CurrencyTrialBalanceView> currencyTotals) {}
    public record ManagerialFinanceSummaryView(
        OffsetDateTime generatedAt,
        String currency,
        String accrualRevenue,
        String cashCollected,
        String accrualExpenses,
        String netProfit,
        String netMarginPct,
        String openReceivables,
        String overdueReceivables,
        String openPayables,
        int activeCustomersCount,
        String averageTicket
    ) {}
}
