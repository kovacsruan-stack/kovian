package com.kovian.api.finance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import java.util.List;
import org.springframework.jdbc.core.RowMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class FinanceDocumentControllerTest {
    @Mock JdbcTemplate jdbc;
    @Mock TenantAccessService tenantAccess;
    @Mock EnterpriseFinanceController ledger;
    private FinanceDocumentController controller;
    private final UUID tenantId = UUID.fromString("00000000-0000-0000-0000-000000000911");
    private final UUID membershipId = UUID.fromString("00000000-0000-0000-0000-000000000912");
    private final UUID accountId = UUID.fromString("00000000-0000-0000-0000-000000000913");

    @BeforeEach
    void setUp() {
        controller = new FinanceDocumentController(jdbc, tenantAccess, ledger);
    }

    @Test
    void revenueSummaryUsesTenantMembershipAndReturnsCurrencyAggregates() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "OWNER", membershipId));
        var expected = new FinanceDocumentController.FinanceRevenueSummaryView(
            "BRL", new BigDecimal("1250.00"), new BigDecimal("1875.00"), 12L);
        doReturn(List.of(expected)).when(jdbc).query(
            anyString(), any(RowMapper.class), any(Object[].class));

        var result = controller.revenueSummary(null, "atelier-demo",
            LocalDate.parse("2026-11-01"), LocalDate.parse("2026-10-13"),
            LocalDate.parse("2026-11-10"), "America/Sao_Paulo");

        assertEquals(List.of(expected), result);
        verify(tenantAccess).resolveActiveMembership(any(), eq("atelier-demo"));
    }

    @Test
    void revenueSummaryRejectsInvalidTimezoneAndDateRangeBeforeDatabaseAccess() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "OWNER", membershipId));

        var invalidTimezone = assertThrows(ResponseStatusException.class,
            () -> controller.revenueSummary(null, "atelier-demo",
                LocalDate.parse("2026-11-01"), LocalDate.parse("2026-10-13"),
                LocalDate.parse("2026-11-10"), "Not/A_Timezone"));
        assertEquals(400, invalidTimezone.getStatusCode().value());

        var invalidRange = assertThrows(ResponseStatusException.class,
            () -> controller.revenueSummary(null, "atelier-demo",
                LocalDate.parse("2026-11-11"), LocalDate.parse("2026-10-13"),
                LocalDate.parse("2026-11-10"), "America/Sao_Paulo"));
        assertEquals(400, invalidRange.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test
    void staffCannotCreateReceivableOrPayable() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "STAFF", membershipId));
        var request = new FinanceDocumentController.CreateFinanceDocumentRequest(
            "RECEIVABLE", "doc-key", null, "Customer", null, "Invoice", "BRL",
            new BigDecimal("10.00"), LocalDate.parse("2026-11-01"),
            OffsetDateTime.parse("2026-10-14T10:00:00Z"), accountId, UUID.randomUUID());
        var error = assertThrows(ResponseStatusException.class,
            () -> controller.create(null, "atelier-demo", request));
        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(jdbc, ledger);
    }

    @Test
    void staffCannotVoidFinanceDocument() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "STAFF", membershipId));
        var request = new FinanceDocumentController.VoidFinanceDocumentRequest(
            OffsetDateTime.parse("2026-10-14T10:00:00Z"), "Cancel");
        var error = assertThrows(ResponseStatusException.class,
            () -> controller.voidDocument(null, "atelier-demo", UUID.randomUUID(), request));
        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(jdbc, ledger);
    }

    @Test
    void nonPositiveAmountIsRejectedBeforeDatabaseWrites() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "OWNER", membershipId));
        var request = new FinanceDocumentController.CreateFinanceDocumentRequest(
            "RECEIVABLE", "doc-key", null, "Customer", null, "Invoice", "BRL",
            BigDecimal.ZERO, LocalDate.parse("2026-11-01"),
            OffsetDateTime.parse("2026-10-14T10:00:00Z"), accountId, UUID.randomUUID());
        var error = assertThrows(ResponseStatusException.class,
            () -> controller.create(null, "atelier-demo", request));
        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(jdbc, ledger);
    }

    @Test
    void staffCannotSettleFinanceDocument() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "STAFF", membershipId));
        var request = new FinanceDocumentController.SettleFinanceDocumentRequest(
            "settle-key", new BigDecimal("10.00"), OffsetDateTime.parse("2026-10-14T10:00:00Z"), accountId);
        var error = assertThrows(ResponseStatusException.class,
            () -> controller.settle(null, "atelier-demo", UUID.randomUUID(), request));
        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(jdbc, ledger);
    }
}
