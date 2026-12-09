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
