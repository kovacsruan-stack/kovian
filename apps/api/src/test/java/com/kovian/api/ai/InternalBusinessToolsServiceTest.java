package com.kovian.api.ai;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class InternalBusinessToolsServiceTest {

    private JdbcTemplate jdbc;
    private InternalBusinessToolsService service;
    private final UUID tenantId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        jdbc = mock(JdbcTemplate.class);
        service = new InternalBusinessToolsService(jdbc, null);
    }

    @Test
    @DisplayName("listAvailableTools exposes all 10 core Studio RK business tools")
    void testListAvailableTools() {
        List<InternalBusinessToolsService.InternalToolDefinition> tools = service.listAvailableTools();
        assertNotNull(tools);
        assertEquals(10, tools.size());

        assertTrue(tools.stream().anyMatch(t -> "agenda.get_today".equals(t.name())));
        assertTrue(tools.stream().anyMatch(t -> "agenda.get_free_slots".equals(t.name())));
        assertTrue(tools.stream().anyMatch(t -> "agenda.mark_attendance".equals(t.name())));
        assertTrue(tools.stream().anyMatch(t -> "students.search".equals(t.name())));
        assertTrue(tools.stream().anyMatch(t -> "students.get_pending_followup".equals(t.name())));
        assertTrue(tools.stream().anyMatch(t -> "students.get_assessments".equals(t.name())));
        assertTrue(tools.stream().anyMatch(t -> "workouts.get_student_plan".equals(t.name())));
        assertTrue(tools.stream().anyMatch(t -> "finance.get_monthly_summary".equals(t.name())));
        assertTrue(tools.stream().anyMatch(t -> "finance.get_overdue_receivables".equals(t.name())));
        assertTrue(tools.stream().anyMatch(t -> "communication.generate_message".equals(t.name())));
    }

    @Test
    @DisplayName("communication.generate_message generates tailored WhatsApp templates")
    void testGenerateMessages() {
        // Lembrete de Treino
        var r1 = service.executeTool(tenantId, "communication.generate_message", Map.of(
            "type", "LEMBRETE_TREINO", "studentName", "Carlos", "time", "18:00"
        ));
        assertTrue(r1.success());
        assertTrue(r1.data().get("text").toString().contains("Carlos"));
        assertTrue(r1.data().get("text").toString().contains("18:00"));

        // Turma Infantil
        var r2 = service.executeTool(tenantId, "communication.generate_message", Map.of(
            "type", "TURMA_INFANTIL", "time", "15:30"
        ));
        assertTrue(r2.success());
        assertTrue(r2.data().get("text").toString().contains("Kids"));

        // Cobrança Cordial
        var r3 = service.executeTool(tenantId, "communication.generate_message", Map.of(
            "type", "COBRANCA_CORDIAL", "studentName", "Mariana", "amount", "R$ 180,00", "dueDate", "05/11"
        ));
        assertTrue(r3.success());
        assertTrue(r3.data().get("text").toString().contains("PIX"));

        // Aluno Ausente
        var r4 = service.executeTool(tenantId, "communication.generate_message", Map.of(
            "type", "ALUNO_AUSENTE", "studentName", "Felipe"
        ));
        assertTrue(r4.success());
        assertTrue(r4.data().get("text").toString().contains("Felipe"));
    }

    @Test
    @DisplayName("finance.get_monthly_summary derives settled and outstanding amounts from immutable settlement rows")
    void financeMonthlySummaryUsesSettlementLedger() {
        when(jdbc.queryForMap(anyString(), eq(tenantId))).thenReturn(Map.of(
            "total_receivables", new java.math.BigDecimal("300.00"),
            "settled_receivables", new java.math.BigDecimal("125.00"),
            "outstanding_receivables", new java.math.BigDecimal("175.00"),
            "document_count", 2L
        ));

        var result = service.executeTool(tenantId, "finance.get_monthly_summary", Map.of());

        assertTrue(result.success(), result.errorMessage());
        assertTrue(result.summary().contains("R$ 300,00"));
        assertEquals(new java.math.BigDecimal("125.00"), result.data().get("settled_receivables"));

        org.mockito.ArgumentCaptor<String> sql = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(jdbc).queryForMap(sql.capture(), eq(tenantId));
        assertTrue(sql.getValue().contains("FROM finance_document_settlements"));
        assertTrue(sql.getValue().contains("LEFT JOIN LATERAL"));
        assertTrue(sql.getValue().contains("SUM(settlement.amount) AS settled_amount"));
        assertTrue(sql.getValue().contains("d.kind = 'RECEIVABLE'"));
        assertTrue(sql.getValue().contains("d.status <> 'VOID'"));
        assertFalse(sql.getValue().contains("SUM(settled_amount)"));
    }

    @Test
    @DisplayName("finance.get_overdue_receivables calculates open balance from settlement ledger")
    void financeOverdueReceivablesUsesSettlementLedger() {
        when(jdbc.queryForList(anyString(), eq(tenantId))).thenReturn(List.of(Map.of(
            "id", UUID.randomUUID(),
            "counterparty_name", "Aluno",
            "description", "Mensalidade",
            "due_date", java.time.LocalDate.now().minusDays(3),
            "total_amount", new java.math.BigDecimal("200.00"),
            "settled_amount", new java.math.BigDecimal("75.00"),
            "outstanding_amount", new java.math.BigDecimal("125.00"),
            "total_overdue_count", 25L,
            "total_overdue_amount", new java.math.BigDecimal("2500.00"),
            "status", "PARTIALLY_SETTLED"
        )));

        var result = service.executeTool(tenantId, "finance.get_overdue_receivables", Map.of());

        assertTrue(result.success(), result.errorMessage());
        assertEquals(25L, result.data().get("count"));
        assertEquals(1, result.data().get("returnedCount"));
        assertEquals(new java.math.BigDecimal("2500.00"), result.data().get("totalOverdueAmount"));
        assertTrue(result.summary().contains("25 mensalidade(s)"));
        assertTrue(result.summary().contains("R$ 2500,00"));
        org.mockito.ArgumentCaptor<String> sql = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(jdbc).queryForList(sql.capture(), eq(tenantId));
        assertTrue(sql.getValue().contains("FROM finance_document_settlements"));
        assertTrue(sql.getValue().contains("LEFT JOIN LATERAL"));
        assertTrue(sql.getValue().contains("d.kind = 'RECEIVABLE'"));
        assertTrue(sql.getValue().contains("d.status IN ('OPEN', 'PARTIALLY_SETTLED')"));
        assertTrue(sql.getValue().contains("AS outstanding_amount"));
        assertTrue(sql.getValue().contains("COUNT(*) OVER() AS total_overdue_count"));
        assertTrue(sql.getValue().contains("SUM(GREATEST(d.total_amount - COALESCE(s.settled_amount, 0), 0)) OVER() AS total_overdue_amount"));
        assertTrue(sql.getValue().contains("LIMIT 20"));
    }

    @Test
    @DisplayName("executeTool fails closed for unknown tool names or null tenant")
    void testUnknownToolAndNullTenant() {
        var r1 = service.executeTool(null, "agenda.get_today", Map.of());
        assertFalse(r1.success());
        assertTrue(r1.errorMessage().contains("tenantId é obrigatório"));

        var r2 = service.executeTool(tenantId, "unknown.magic_action", Map.of());
        assertFalse(r2.success());
        assertTrue(r2.errorMessage().contains("não reconhecida"));
    }
}
