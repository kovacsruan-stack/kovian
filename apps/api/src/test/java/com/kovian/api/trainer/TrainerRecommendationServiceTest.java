package com.kovian.api.trainer;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TrainerRecommendationServiceTest {

    private JdbcTemplate jdbcTemplate;
    private TrainerRecommendationService service;

    @BeforeEach
    void setUp() {
        jdbcTemplate = mock(JdbcTemplate.class);
        service = new TrainerRecommendationService(jdbcTemplate);
    }

    private TrainerRecommendationService.RecommendationItem createMockItem(UUID id, UUID tenantId, String status) {
        return new TrainerRecommendationService.RecommendationItem(
            id, tenantId, UUID.randomUUID(), "Aluno Teste",
            null, null, "Treino 3x", "Dor lombar", "Check-in relatou dor",
            "Reduzir carga e trocar exercício", "Preservar coluna", "Alívio", "Nenhum",
            "HIGH", status, null, null, null, null, null, Instant.now()
        );
    }

    @Test
    @DisplayName("Transitions PENDING recommendation to APPROVED with audit membership ID")
    void approvesPendingRecommendation() {
        UUID tenantId = UUID.randomUUID();
        UUID recId = UUID.randomUUID();
        UUID membershipId = UUID.randomUUID();

        var pending = createMockItem(recId, tenantId, "PENDING");
        var approved = createMockItem(recId, tenantId, "APPROVED");

        when(jdbcTemplate.query(anyString(), any(RowMapper.class), eq(tenantId), eq(recId)))
            .thenReturn(List.of(pending), List.of(approved));

        when(jdbcTemplate.update(contains("status = 'APPROVED'"), eq(membershipId), eq(recId), eq(tenantId)))
            .thenReturn(1);

        var result = service.approve(tenantId, recId, membershipId);

        assertEquals("APPROVED", result.status());
        verify(jdbcTemplate).update(contains("status = 'APPROVED'"), eq(membershipId), eq(recId), eq(tenantId));
    }

    @Test
    @DisplayName("Transitions PENDING recommendation to EDITED_AND_APPROVED")
    void editsAndApprovesPendingRecommendation() {
        UUID tenantId = UUID.randomUUID();
        UUID recId = UUID.randomUUID();
        UUID membershipId = UUID.randomUUID();

        var pending = createMockItem(recId, tenantId, "PENDING");
        var edited = createMockItem(recId, tenantId, "EDITED_AND_APPROVED");

        when(jdbcTemplate.query(anyString(), any(RowMapper.class), eq(tenantId), eq(recId)))
            .thenReturn(List.of(pending), List.of(edited));

        when(jdbcTemplate.update(contains("status = 'EDITED_AND_APPROVED'"), eq("Substituir agachamento por leg press 45"), eq(membershipId), eq(recId), eq(tenantId)))
            .thenReturn(1);

        var result = service.editAndApprove(tenantId, recId, "Substituir agachamento por leg press 45", membershipId);

        assertEquals("EDITED_AND_APPROVED", result.status());
        verify(jdbcTemplate).update(contains("status = 'EDITED_AND_APPROVED'"), eq("Substituir agachamento por leg press 45"), eq(membershipId), eq(recId), eq(tenantId));
    }

    @Test
    @DisplayName("Throws exception when attempting to approve a non-PENDING recommendation")
    void rejectsTransitionWhenAlreadyApproved() {
        UUID tenantId = UUID.randomUUID();
        UUID recId = UUID.randomUUID();
        UUID membershipId = UUID.randomUUID();

        var alreadyApproved = createMockItem(recId, tenantId, "APPROVED");

        when(jdbcTemplate.query(anyString(), any(RowMapper.class), eq(tenantId), eq(recId)))
            .thenReturn(List.of(alreadyApproved));

        assertThrows(IllegalStateException.class, () -> service.approve(tenantId, recId, membershipId));
    }

    @Test
    @DisplayName("Throws exception on concurrent modification when recommendation is already updated by another thread")
    void rejectsConcurrentModificationWhenRowWasAlreadyDecided() {
        UUID tenantId = UUID.randomUUID();
        UUID recId = UUID.randomUUID();
        UUID membershipId = UUID.randomUUID();

        var pending = createMockItem(recId, tenantId, "PENDING");

        when(jdbcTemplate.query(anyString(), any(RowMapper.class), eq(tenantId), eq(recId)))
            .thenReturn(List.of(pending));

        // Concurrent update returns 0 rows updated
        when(jdbcTemplate.update(contains("status = 'APPROVED'"), eq(membershipId), eq(recId), eq(tenantId)))
            .thenReturn(0);

        var ex = assertThrows(IllegalStateException.class, () -> service.approve(tenantId, recId, membershipId));
        assertTrue(ex.getMessage().contains("concorrentemente"));
    }

    @Test
    @DisplayName("Marks an approved recommendation as applied using an atomic status transition")
    void marksApprovedRecommendationAsApplied() {
        UUID tenantId = UUID.randomUUID();
        UUID recId = UUID.randomUUID();

        var approved = createMockItem(recId, tenantId, "APPROVED");
        var applied = createMockItem(recId, tenantId, "APPLIED");

        when(jdbcTemplate.query(anyString(), any(RowMapper.class), eq(tenantId), eq(recId)))
            .thenReturn(List.of(approved), List.of(applied));
        when(jdbcTemplate.update(
            contains("status IN ('APPROVED', 'EDITED_AND_APPROVED')"),
            eq(recId),
            eq(tenantId)
        )).thenReturn(1);

        var result = service.markApplied(tenantId, recId);

        assertEquals("APPLIED", result.status());
        verify(jdbcTemplate).update(
            contains("status IN ('APPROVED', 'EDITED_AND_APPROVED')"),
            eq(recId),
            eq(tenantId)
        );
    }

    @Test
    @DisplayName("Rejects a concurrent apply when the conditional update affects no row")
    void rejectsConcurrentApplyWhenStatusChanged() {
        UUID tenantId = UUID.randomUUID();
        UUID recId = UUID.randomUUID();

        var approved = createMockItem(recId, tenantId, "APPROVED");
        when(jdbcTemplate.query(anyString(), any(RowMapper.class), eq(tenantId), eq(recId)))
            .thenReturn(List.of(approved));
        when(jdbcTemplate.update(
            contains("status IN ('APPROVED', 'EDITED_AND_APPROVED')"),
            eq(recId),
            eq(tenantId)
        )).thenReturn(0);

        var ex = assertThrows(IllegalStateException.class, () -> service.markApplied(tenantId, recId));

        assertTrue(ex.getMessage().contains("concorrentemente"));
        verify(jdbcTemplate, times(1)).query(
            anyString(),
            any(RowMapper.class),
            eq(tenantId),
            eq(recId)
        );
    }
}
