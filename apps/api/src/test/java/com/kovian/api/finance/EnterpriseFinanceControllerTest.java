package com.kovian.api.finance;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class EnterpriseFinanceControllerTest {
    @Mock JdbcTemplate jdbc;
    @Mock TenantAccessService tenantAccess;
    private EnterpriseFinanceController controller;
    private final UUID tenantId = UUID.fromString("00000000-0000-0000-0000-000000000811");
    private final UUID membershipId = UUID.fromString("00000000-0000-0000-0000-000000000822");
    private final UUID account1 = UUID.fromString("00000000-0000-0000-0000-000000000831");
    private final UUID account2 = UUID.fromString("00000000-0000-0000-0000-000000000832");

    @BeforeEach void setUp() { controller = new EnterpriseFinanceController(jdbc, tenantAccess); }

    @Test void staffCannotCreateFinanceAccount() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "STAFF", membershipId));
        var request = new EnterpriseFinanceController.CreateFinanceAccountRequest("1000", "Caixa", "ASSET", "BRL");
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.createAccount(null, "atelier-demo", request));
        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test void unbalancedJournalIsRejectedBeforeAnyDatabaseWrite() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "OWNER", membershipId));
        var request = new EnterpriseFinanceController.PostJournalRequest("key-1", "Venda", "BRL",
            OffsetDateTime.parse("2026-10-14T09:00:00-03:00"), List.of(
                new EnterpriseFinanceController.JournalLineInput(account1, "DEBIT", new BigDecimal("100.00"), null),
                new EnterpriseFinanceController.JournalLineInput(account2, "CREDIT", new BigDecimal("90.00"), null)));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.postJournal(null, "atelier-demo", request));
        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test void invalidLineAmountIsRejectedBeforeDatabaseWrite() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "ADMIN", membershipId));
        var request = new EnterpriseFinanceController.PostJournalRequest("key-2", "Venda", "BRL",
            OffsetDateTime.parse("2026-10-14T09:00:00-03:00"), List.of(
                new EnterpriseFinanceController.JournalLineInput(account1, "DEBIT", new BigDecimal("-1"), null),
                new EnterpriseFinanceController.JournalLineInput(account2, "CREDIT", new BigDecimal("-1"), null)));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.postJournal(null, "atelier-demo", request));
        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test void invalidDirectionIsRejectedBeforeDatabaseWrite() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "MANAGER", membershipId));
        var request = new EnterpriseFinanceController.PostJournalRequest("key-3", "Venda", "BRL",
            OffsetDateTime.parse("2026-10-14T09:00:00-03:00"), List.of(
                new EnterpriseFinanceController.JournalLineInput(account1, "SIDEWAYS", new BigDecimal("10"), null),
                new EnterpriseFinanceController.JournalLineInput(account2, "CREDIT", new BigDecimal("10"), null)));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.postJournal(null, "atelier-demo", request));
        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test void staffCannotCorrectFinanceJournal() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "STAFF", membershipId));
        var request = new EnterpriseFinanceController.ReverseJournalRequest("reverse-key",
            OffsetDateTime.parse("2026-10-14T09:00:00-03:00"), "Test correction");
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.reverseJournal(null, "atelier-demo", account1, request));
        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test void managerialSummaryComputesAccrualVsCashMarginAndAverageTicketDeterministically() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "OWNER", membershipId));

        when(jdbc.queryForObject(argThat(sql -> sql != null && sql.contains("a.account_type = 'REVENUE'") && sql.contains("a.currency = 'BRL'") && sql.contains("j.status IN ('POSTED', 'REVERSED')")), eq(BigDecimal.class), eq(tenantId)))
            .thenReturn(new BigDecimal("12500.00"));
        when(jdbc.queryForObject(argThat(sql -> sql != null && sql.contains("a.account_type = 'EXPENSE'") && sql.contains("a.currency = 'BRL'") && sql.contains("j.status IN ('POSTED', 'REVERSED')")), eq(BigDecimal.class), eq(tenantId)))
            .thenReturn(new BigDecimal("3125.00"));
        when(jdbc.queryForObject(argThat(sql -> sql != null && sql.contains("d.kind = 'RECEIVABLE'") && sql.contains("d.currency = 'BRL'") && sql.contains("LEFT JOIN LATERAL") && sql.contains("d.status IN ('OPEN', 'PARTIALLY_SETTLED')") && !sql.contains("CURRENT_DATE")), eq(BigDecimal.class), eq(tenantId)))
            .thenReturn(new BigDecimal("2400.00"));
        when(jdbc.queryForObject(argThat(sql -> sql != null && sql.contains("d.kind = 'RECEIVABLE'") && sql.contains("d.currency = 'BRL'") && sql.contains("LEFT JOIN LATERAL") && sql.contains("d.due_date < CURRENT_DATE")), eq(BigDecimal.class), eq(tenantId)))
            .thenReturn(new BigDecimal("600.00"));
        when(jdbc.queryForObject(argThat(sql -> sql != null && sql.contains("d.kind = 'PAYABLE'") && sql.contains("d.currency = 'BRL'") && sql.contains("LEFT JOIN LATERAL") && sql.contains("d.status IN ('OPEN', 'PARTIALLY_SETTLED')")), eq(BigDecimal.class), eq(tenantId)))
            .thenReturn(new BigDecimal("850.00"));
        when(jdbc.queryForObject(argThat(sql -> sql != null && sql.contains("SELECT COALESCE(SUM(s.amount), 0)") && sql.contains("FROM finance_document_settlements s") && sql.contains("d.kind = 'RECEIVABLE'") && sql.contains("d.currency = 'BRL'")), eq(BigDecimal.class), eq(tenantId)))
            .thenReturn(new BigDecimal("10100.00"));
        when(jdbc.queryForObject(eq("SELECT count(*) FROM customers WHERE tenant_id = ? AND status = 'ACTIVE'"), eq(Integer.class), eq(tenantId)))
            .thenReturn(25);

        var summary = controller.managerialSummary(null, "atelier-demo");

        assertEquals("BRL", summary.currency());
        assertEquals("12500.00", summary.accrualRevenue());
        assertEquals("10100.00", summary.cashCollected());
        assertEquals("3125.00", summary.accrualExpenses());
        assertEquals("9375.00", summary.netProfit());
        assertEquals("75.00", summary.netMarginPct());
        assertEquals("2400.00", summary.openReceivables());
        assertEquals("600.00", summary.overdueReceivables());
        assertEquals("850.00", summary.openPayables());
        assertEquals(25, summary.activeCustomersCount());
        assertEquals("500.00", summary.averageTicket());
    }

    @Test void managerialSummaryHandlesEmptyPeriodAndZeroCustomersWithoutDivisionByZero() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "OWNER", membershipId));

        when(jdbc.queryForObject(anyString(), eq(BigDecimal.class), eq(tenantId)))
            .thenReturn(BigDecimal.ZERO);
        when(jdbc.queryForObject(eq("SELECT count(*) FROM customers WHERE tenant_id = ? AND status = 'ACTIVE'"), eq(Integer.class), eq(tenantId)))
            .thenReturn(0);

        var summary = controller.managerialSummary(null, "atelier-demo");

        assertEquals("0.00", summary.accrualRevenue());
        assertEquals("0.00", summary.cashCollected());
        assertEquals("0.00", summary.accrualExpenses());
        assertEquals("0.00", summary.netProfit());
        assertEquals("0.00", summary.netMarginPct());
        assertEquals("0.00", summary.openReceivables());
        assertEquals("0.00", summary.overdueReceivables());
        assertEquals("0.00", summary.openPayables());
        assertEquals(0, summary.activeCustomersCount());
        assertEquals("0.00", summary.averageTicket());
    }
}
