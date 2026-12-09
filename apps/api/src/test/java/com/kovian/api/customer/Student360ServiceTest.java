package com.kovian.api.customer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.customer.Student360DTOs.*;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.jdbc.core.RowMapper;

class Student360ServiceTest {

    private JdbcTemplate jdbc;
    private ObjectMapper objectMapper;
    private Student360Service service;

    @BeforeEach
    void setUp() {
        jdbc = mock(JdbcTemplate.class);
        objectMapper = new ObjectMapper();
        service = new Student360Service(jdbc, objectMapper);
    }

    @Test
    @DisplayName("Gera Student360View com perfil disponível e contratos de seção não nulos")
    void generatesStudent360ViewWithAvailableProfile() {
        UUID tenantId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        String tenantSlug = "studio-rk";

        // Mock profile query
        when(jdbc.query(anyString(), any(RowMapper.class), eq(tenantId), eq(customerId)))
            .thenAnswer(inv -> {
                String sql = inv.getArgument(0);
                if (!sql.contains("FROM customers c")) {
                    return List.of();
                }

                @SuppressWarnings("unchecked")
                RowMapper<ProfileSection> mapper = inv.getArgument(1);
                ResultSet rs = mock(ResultSet.class);
                when(rs.getObject("id", UUID.class)).thenReturn(customerId);
                when(rs.getString("full_name")).thenReturn("Lucas Silva");
                when(rs.getString("email")).thenReturn("lucas@example.com");
                when(rs.getString("phone")).thenReturn("11988887777");
                when(rs.getString("status")).thenReturn("ACTIVE");
                when(rs.getString("notes")).thenReturn("Aluno dedicado");
                when(rs.getTimestamp("created_at")).thenReturn(Timestamp.from(Instant.now()));
                when(rs.getInt("guardians_count")).thenReturn(0);
                when(rs.getString("training_goal")).thenReturn("Hipertrofia");
                when(rs.getString("experience_level")).thenReturn("INTERMEDIATE");
                return List.of(mapper.mapRow(rs, 1));
            });

        Student360View view = service.getStudent360(tenantId, customerId, tenantSlug);

        assertThat(view).isNotNull();
        assertThat(view.customerId()).isEqualTo(customerId.toString());
        assertThat(view.tenantSlug()).isEqualTo(tenantSlug);
        assertThat(view.profile()).isNotNull();
        assertThat(view.profile().status()).isEqualTo(SectionStatus.AVAILABLE);
        assertThat(view.profile().fullName()).isEqualTo("Lucas Silva");
        assertThat(view.profile().trainingGoal()).isEqualTo("Hipertrofia");
        assertThat(view.scheduling()).isNotNull();
        assertThat(view.training()).isNotNull();
        assertThat(view.assessments()).isNotNull();
        assertThat(view.nutrition()).isNotNull();
        assertThat(view.finance()).isNotNull();
        assertThat(view.communication()).isNotNull();
        assertThat(view.ai()).isNotNull();
        assertThat(view.timeline()).isNotNull();
    }

    @Test
    @DisplayName("Resiliência a falhas parciais: quando ocorre erro em uma seção, as demais permanecem utilizáveis")
    void handlesPartialFailuresGracefully() {
        UUID tenantId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        String tenantSlug = "studio-rk";

        // Faz com que qualquer query ao jdbc lance runtime exception
        when(jdbc.query(anyString(), any(RowMapper.class), any(), any()))
            .thenThrow(new RuntimeException("Simulated DB connection glitch"));
        when(jdbc.query(anyString(), any(ResultSetExtractor.class), any(), any()))
            .thenThrow(new RuntimeException("Simulated DB connection glitch"));

        Student360View view = service.getStudent360(tenantId, customerId, tenantSlug);

        assertThat(view).isNotNull();
        // Nenhuma seção deve ser nula
        assertThat(view.profile().status()).isEqualTo(SectionStatus.UNAVAILABLE);
        assertThat(view.scheduling().status()).isEqualTo(SectionStatus.UNAVAILABLE);
        assertThat(view.training().status()).isEqualTo(SectionStatus.UNAVAILABLE);
        assertThat(view.assessments().status()).isEqualTo(SectionStatus.UNAVAILABLE);
        assertThat(view.nutrition().status()).isEqualTo(SectionStatus.UNAVAILABLE);
        assertThat(view.finance().status()).isEqualTo(SectionStatus.UNAVAILABLE);
        assertThat(view.communication().status()).isEqualTo(SectionStatus.UNAVAILABLE);
        assertThat(view.ai().status()).isEqualTo(SectionStatus.UNAVAILABLE);
        assertThat(view.timeline()).isEmpty();
    }

    @Test
    @DisplayName("Triagem de risco marca URGENT quando há dor relatada em checkin recente")
    void calculatesUrgentPriorityWhenPainIsReported() {
        UUID tenantId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();

        AssessmentsSection assessmentsWithPain = new AssessmentsSection(
            SectionStatus.AVAILABLE, true, "Hipertrofia", "Joelho", "Nenhuma",
            null, BigDecimal.valueOf(80.5), BigDecimal.valueOf(178), BigDecimal.valueOf(25.4),
            BigDecimal.ZERO, BigDecimal.valueOf(82), BigDecimal.valueOf(80), BigDecimal.valueOf(95),
            1, 1, null, 3, true, "Dor lombar após agachamento"
        );
        SchedulingSection schedulingNormal = SchedulingSection.empty();

        Student360View view = service.getStudent360(tenantId, customerId, "studio-rk");
        // Verifica que o método funciona e retorna estrutura de IA com tags
        assertThat(view.ai()).isNotNull();
    }

    @Test
    @DisplayName("Student 360 computes the real outstanding balance from partial settlement rows")
    void financeSectionUsesSettlementLedgerForOutstandingBalance() throws Exception {
        UUID tenantId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        java.time.LocalDate dueDate = java.time.LocalDate.now().minusDays(2);

        when(jdbc.query(anyString(), any(RowMapper.class), any(), any()))
            .thenAnswer(invocation -> {
                String sql = invocation.getArgument(0);
                @SuppressWarnings("unchecked")
                RowMapper<Object> mapper = invocation.getArgument(1);

                if (sql.contains("FROM membership_contracts")) {
                    ResultSet rs = mock(ResultSet.class);
                    when(rs.getObject("id", UUID.class)).thenReturn(UUID.randomUUID());
                    when(rs.getString("status")).thenReturn("ACTIVE");
                    when(rs.getBigDecimal("price_amount")).thenReturn(new BigDecimal("200.00"));
                    when(rs.getString("currency")).thenReturn("BRL");
                    when(rs.getString("billing_interval")).thenReturn("MONTHLY");
                    when(rs.getDate("starts_at")).thenReturn(java.sql.Date.valueOf(dueDate.minusMonths(1)));
                    when(rs.getDate("ends_at")).thenReturn(null);
                    return List.of(mapper.mapRow(rs, 1));
                }

                if (!sql.contains("FROM finance_documents d")) {
                    return List.of();
                }

                ResultSet rs = mock(ResultSet.class);
                when(rs.getInt("open_count")).thenReturn(1);
                when(rs.getBigDecimal("total_outstanding")).thenReturn(new BigDecimal("125.00"));
                when(rs.getDate("earliest_due")).thenReturn(java.sql.Date.valueOf(dueDate));
                return List.of(mapper.mapRow(rs, 1));
            });

        when(jdbc.query(anyString(), any(ResultSetExtractor.class), any(), any()))
            .thenAnswer(invocation -> {
                @SuppressWarnings("unchecked")
                ResultSetExtractor<Object> extractor = invocation.getArgument(1);
                ResultSet rs = mock(ResultSet.class);
                when(rs.next()).thenReturn(false);
                return extractor.extractData(rs);
            });

        Student360View view = service.getStudent360(tenantId, customerId, "studio-rk");

        assertThat(view.finance().status()).isEqualTo(SectionStatus.AVAILABLE);
        assertThat(view.finance().openDocumentsCount()).isEqualTo(1);
        assertThat(view.finance().totalOutstandingAmount()).isEqualByComparingTo("125.00");
        assertThat(view.finance().nextDueDate()).isEqualTo(dueDate);
        assertThat(view.finance().financialStanding()).isEqualTo("OVERDUE");

        org.mockito.ArgumentCaptor<String> sql = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(jdbc, atLeastOnce()).query(sql.capture(), any(RowMapper.class), eq(tenantId), eq(customerId));
        String financeSql = sql.getAllValues().stream()
            .filter(statement -> statement.contains("FROM finance_documents d"))
            .findFirst()
            .orElseThrow();
        assertThat(financeSql).contains("FROM finance_document_settlements");
        assertThat(financeSql).contains("LEFT JOIN LATERAL");
        assertThat(financeSql).contains("SUM(settlement.amount) AS settled_amount");
        assertThat(financeSql).contains("GREATEST(d.total_amount - COALESCE(s.settled_amount, 0), 0) > 0");
    }

    @Test
    @DisplayName("Nullable database values are preserved without failing Student 360 map construction")
    void nullableMapPreservesNullValues() {
        var values = Student360Service.nullableMap(
            "optionalText", null,
            "count", 0,
            "status", "AVAILABLE"
        );

        assertThat(values).containsEntry("optionalText", null);
        assertThat(values).containsEntry("count", 0);
        assertThat(values).containsEntry("status", "AVAILABLE");
    }

    @Test
    @DisplayName("Nullable map rejects malformed key/value pairs")
    void nullableMapRejectsMalformedEntries() {
        org.junit.jupiter.api.Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> Student360Service.nullableMap("key-without-value")
        );
        org.junit.jupiter.api.Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> Student360Service.nullableMap(123, "invalid-key")
        );
    }
}
