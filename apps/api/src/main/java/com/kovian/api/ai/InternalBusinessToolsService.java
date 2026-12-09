package com.kovian.api.ai;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Internal business tools service for KOVIAN AI and Treinador Ruan IA.
 *
 * <p>Provides governed, transactional, tenant-scoped access to domain operations
 * (Agenda, Alunos, Treinos, Avaliações, Financeiro, Comunicação) without requiring
 * external HTTP network hops.
 */
@Service
public class InternalBusinessToolsService {

    private static final Logger log = LoggerFactory.getLogger(InternalBusinessToolsService.class);

    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;

    @Autowired
    public InternalBusinessToolsService(JdbcTemplate jdbc, ObjectMapper mapper) {
        this.jdbc = jdbc;
        this.mapper = mapper != null ? mapper : new ObjectMapper();
    }

    public record ToolExecutionResult(
        boolean success,
        String toolName,
        Map<String, Object> data,
        String summary,
        String errorMessage
    ) {
        public static ToolExecutionResult ok(String tool, Map<String, Object> data, String summary) {
            return new ToolExecutionResult(true, tool, data, summary, null);
        }
        public static ToolExecutionResult error(String tool, String message) {
            return new ToolExecutionResult(false, tool, Collections.emptyMap(), null, message);
        }
    }

    public record InternalToolDefinition(
        String name,
        String description,
        String module,
        List<String> requiredParams
    ) {}

    public List<InternalToolDefinition> listAvailableTools() {
        return List.of(
            new InternalToolDefinition("agenda.get_today", "Consulta agendamentos e atendimentos de hoje", "Agenda", List.of()),
            new InternalToolDefinition("agenda.get_free_slots", "Consulta horários disponíveis no dia", "Agenda", List.of()),
            new InternalToolDefinition("agenda.mark_attendance", "Registra presença ou falta em agendamento", "Agenda", List.of("bookingId", "status")),
            new InternalToolDefinition("students.search", "Busca aluno por nome, telefone ou e-mail", "Alunos", List.of("query")),
            new InternalToolDefinition("students.get_pending_followup", "Identifica alunos com faltas recorrentes ou inativos", "Alunos", List.of()),
            new InternalToolDefinition("students.get_assessments", "Consulta histórico de avaliações físicas do aluno", "Avaliações", List.of("customerId")),
            new InternalToolDefinition("workouts.get_student_plan", "Consulta plano de treino do aluno", "Treinador", List.of("customerId")),
            new InternalToolDefinition("finance.get_monthly_summary", "Consulta contas a receber e valores liquidados/em aberto do mês", "Financeiro", List.of()),
            new InternalToolDefinition("finance.get_overdue_receivables", "Consulta mensalidades vencidas em aberto", "Financeiro", List.of()),
            new InternalToolDefinition("communication.generate_message", "Gera modelo de mensagem para WhatsApp/SMS", "Comunicação", List.of("type"))
        );
    }

    public ToolExecutionResult executeTool(UUID tenantId, String toolName, Map<String, Object> args) {
        if (tenantId == null) {
            return ToolExecutionResult.error(toolName, "tenantId é obrigatório para execução de ferramenta interna.");
        }
        if (toolName == null || toolName.isBlank()) {
            return ToolExecutionResult.error("unknown", "Nome da ferramenta é obrigatório.");
        }

        try {
            return switch (toolName.trim().toLowerCase(Locale.ROOT)) {
                case "agenda.get_today" -> agendaGetToday(tenantId);
                case "agenda.get_free_slots" -> agendaGetFreeSlots(tenantId);
                case "agenda.mark_attendance" -> agendaMarkAttendance(tenantId, args);
                case "students.search" -> studentsSearch(tenantId, args);
                case "students.get_pending_followup" -> studentsGetPendingFollowup(tenantId);
                case "students.get_assessments" -> studentsGetAssessments(tenantId, args);
                case "workouts.get_student_plan" -> workoutsGetStudentPlan(tenantId, args);
                case "finance.get_monthly_summary" -> financeGetMonthlySummary(tenantId);
                case "finance.get_overdue_receivables" -> financeGetOverdueReceivables(tenantId);
                case "communication.generate_message" -> communicationGenerateMessage(tenantId, args);
                default -> ToolExecutionResult.error(toolName, "Ferramenta interna '" + toolName + "' não reconhecida.");
            };
        } catch (Exception ex) {
            log.error("Internal tool execution failed for {}: {}", toolName, ex.getMessage(), ex);
            return ToolExecutionResult.error(toolName, "Erro ao executar ferramenta: " + ex.getMessage());
        }
    }

    // =========================================================================
    // AGENDA TOOLS
    // =========================================================================

    private ToolExecutionResult agendaGetToday(UUID tenantId) {
        List<Map<String, Object>> bookings = jdbc.queryForList("""
            SELECT b.id, b.starts_at, b.ends_at, b.status, b.notes,
                   c.full_name AS customer_name, c.phone AS customer_phone,
                   s.name AS service_name, s.duration_minutes
              FROM bookings b
              JOIN customers c ON c.tenant_id = b.tenant_id AND c.id = b.customer_id
              JOIN services s ON s.tenant_id = b.tenant_id AND s.id = b.service_id
             WHERE b.tenant_id = ?
               AND b.starts_at >= CURRENT_DATE
               AND b.starts_at < CURRENT_DATE + INTERVAL '1 day'
             ORDER BY b.starts_at ASC
            """,
            tenantId
        );

        int total = bookings.size();
        long confirmed = bookings.stream().filter(b -> "CONFIRMED".equalsIgnoreCase((String) b.get("status"))).count();
        long completed = bookings.stream().filter(b -> "COMPLETED".equalsIgnoreCase((String) b.get("status"))).count();

        String summary = total == 0
            ? "Nenhum atendimento agendado para hoje no Studio RK."
            : String.format("Hoje há %d atendimento(s) agendado(s): %d confirmado(s), %d concluído(s).", total, confirmed, completed);

        return ToolExecutionResult.ok("agenda.get_today", Map.of(
            "total", total,
            "confirmed", confirmed,
            "completed", completed,
            "bookings", bookings
        ), summary);
    }

    private ToolExecutionResult agendaGetFreeSlots(UUID tenantId) {
        // Standard Studio RK working hours: 07:00 to 20:00 (hourly)
        List<String> candidateHours = List.of(
            "07:00", "08:00", "09:00", "10:00", "11:00",
            "14:00", "15:00", "16:00", "17:00", "18:00", "19:00"
        );

        List<Map<String, Object>> occupied = jdbc.queryForList("""
            SELECT TO_CHAR(starts_at AT TIME ZONE 'America/Sao_Paulo', 'HH24:MI') as start_hour
              FROM bookings
             WHERE tenant_id = ?
               AND starts_at >= CURRENT_DATE
               AND starts_at < CURRENT_DATE + INTERVAL '1 day'
               AND status NOT IN ('CANCELLED')
            """,
            tenantId
        );

        List<String> occupiedHours = occupied.stream()
            .map(m -> (String) m.get("start_hour"))
            .filter(h -> h != null)
            .toList();

        List<String> freeSlots = candidateHours.stream()
            .filter(h -> !occupiedHours.contains(h))
            .toList();

        String summary = String.format("Existem %d horário(s) livre(s) hoje para agendamento no Studio RK: %s.",
            freeSlots.size(), String.join(", ", freeSlots));

        return ToolExecutionResult.ok("agenda.get_free_slots", Map.of(
            "freeSlots", freeSlots,
            "occupiedSlots", occupiedHours
        ), summary);
    }

    private ToolExecutionResult agendaMarkAttendance(UUID tenantId, Map<String, Object> args) {
        String bookingIdStr = (String) args.get("bookingId");
        String status = (String) args.get("status"); // COMPLETED or NO_SHOW

        if (bookingIdStr == null || status == null) {
            return ToolExecutionResult.error("agenda.mark_attendance", "bookingId e status são obrigatórios.");
        }

        UUID bookingId = UUID.fromString(bookingIdStr);
        String targetStatus = "NO_SHOW".equalsIgnoreCase(status) ? "NO_SHOW" : "COMPLETED";

        int rows = jdbc.update("""
            UPDATE bookings
               SET status = ?, updated_at = NOW()
             WHERE tenant_id = ? AND id = ?
            """,
            targetStatus,
            tenantId,
            bookingId
        );

        if (rows == 0) {
            return ToolExecutionResult.error("agenda.mark_attendance", "Agendamento não encontrado.");
        }

        String label = "COMPLETED".equals(targetStatus) ? "Presença confirmada" : "Falta registrada";
        return ToolExecutionResult.ok("agenda.mark_attendance", Map.of(
            "bookingId", bookingId.toString(),
            "status", targetStatus
        ), label + " com sucesso.");
    }

    // =========================================================================
    // STUDENTS TOOLS
    // =========================================================================

    private ToolExecutionResult studentsSearch(UUID tenantId, Map<String, Object> args) {
        String query = args != null && args.get("query") != null ? ((String) args.get("query")).trim() : "";
        String pattern = "%" + query.toLowerCase(Locale.ROOT) + "%";

        List<Map<String, Object>> customers = jdbc.queryForList("""
            SELECT c.id, c.full_name, c.email, c.phone, c.status, c.notes,
                   tp.objective, tp.age, tp.modality
              FROM customers c
              LEFT JOIN trainer_student_profiles tp ON tp.tenant_id = c.tenant_id AND tp.customer_id = c.id
             WHERE c.tenant_id = ?
               AND (LOWER(c.full_name) LIKE ? OR LOWER(COALESCE(c.email, '')) LIKE ? OR COALESCE(c.phone, '') LIKE ?)
             ORDER BY c.full_name ASC
             LIMIT 20
            """,
            tenantId,
            pattern, pattern, pattern
        );

        String summary = String.format("Encontrado(s) %d aluno(s) correspondente(s) à busca '%s'.", customers.size(), query);
        return ToolExecutionResult.ok("students.search", Map.of(
            "students", customers,
            "count", customers.size()
        ), summary);
    }

    private ToolExecutionResult studentsGetPendingFollowup(UUID tenantId) {
        // Students with NO_SHOW in recent bookings or inactive for > 14 days
        List<Map<String, Object>> absentStudents = jdbc.queryForList("""
            SELECT DISTINCT c.id, c.full_name, c.phone, c.email,
                   MAX(b.starts_at) AS last_booking_date,
                   COUNT(CASE WHEN b.status = 'NO_SHOW' THEN 1 END) AS total_no_shows
              FROM customers c
              JOIN bookings b ON b.tenant_id = c.tenant_id AND b.customer_id = c.id
             WHERE c.tenant_id = ?
               AND c.status = 'ACTIVE'
               AND b.starts_at >= NOW() - INTERVAL '30 days'
             GROUP BY c.id, c.full_name, c.phone, c.email
            HAVING COUNT(CASE WHEN b.status = 'NO_SHOW' THEN 1 END) >= 1
             ORDER BY total_no_shows DESC, last_booking_date DESC
             LIMIT 15
            """,
            tenantId
        );

        String summary = String.format("Existem %d aluno(s) que precisam de acompanhamento por falta recente ou ausência.", absentStudents.size());
        return ToolExecutionResult.ok("students.get_pending_followup", Map.of(
            "students", absentStudents,
            "count", absentStudents.size()
        ), summary);
    }

    private ToolExecutionResult studentsGetAssessments(UUID tenantId, Map<String, Object> args) {
        String customerIdStr = args != null ? (String) args.get("customerId") : null;
        if (customerIdStr == null) {
            return ToolExecutionResult.error("students.get_assessments", "customerId é obrigatório.");
        }

        UUID customerId = UUID.fromString(customerIdStr);
        List<Map<String, Object>> assessments = jdbc.queryForList("""
            SELECT id, assessment_date, protocol_name, weight_kg, body_fat_pct,
                   muscle_mass_kg, notes
              FROM trainer_physical_assessments
             WHERE tenant_id = ? AND customer_id = ?
             ORDER BY assessment_date DESC
            """,
            tenantId,
            customerId
        );

        String summary = String.format("Histórico de %d avaliação(ões) física(s) localizada(s).", assessments.size());
        return ToolExecutionResult.ok("students.get_assessments", Map.of(
            "assessments", assessments,
            "count", assessments.size()
        ), summary);
    }

    // =========================================================================
    // WORKOUTS TOOLS
    // =========================================================================

    private ToolExecutionResult workoutsGetStudentPlan(UUID tenantId, Map<String, Object> args) {
        String customerIdStr = args != null ? (String) args.get("customerId") : null;
        if (customerIdStr == null) {
            return ToolExecutionResult.error("workouts.get_student_plan", "customerId é obrigatório.");
        }

        UUID customerId = UUID.fromString(customerIdStr);
        List<Map<String, Object>> plans = jdbc.queryForList("""
            SELECT id, title, split, objective, status, prescription_json,
                   starts_at, ends_at, confirmed_by_trainer, created_at
              FROM trainer_workout_plans
             WHERE tenant_id = ? AND customer_id = ?
             ORDER BY created_at DESC
             LIMIT 5
            """,
            tenantId,
            customerId
        );

        String summary = plans.isEmpty()
            ? "Nenhum plano de treino cadastrado para este aluno."
            : String.format("Localizado(s) %d plano(s) de treino.", plans.size());

        return ToolExecutionResult.ok("workouts.get_student_plan", Map.of(
            "plans", plans,
            "count", plans.size()
        ), summary);
    }

    // =========================================================================
    // FINANCE TOOLS
    // =========================================================================

    private ToolExecutionResult financeGetMonthlySummary(UUID tenantId) {
        Map<String, Object> totals = jdbc.queryForMap("""
            SELECT COALESCE(SUM(d.total_amount), 0) AS total_receivables,
                   COALESCE(SUM(LEAST(COALESCE(s.settled_amount, 0), d.total_amount)), 0) AS settled_receivables,
                   COALESCE(SUM(GREATEST(d.total_amount - COALESCE(s.settled_amount, 0), 0)), 0) AS outstanding_receivables,
                   COUNT(*) AS document_count
              FROM finance_documents d
              LEFT JOIN LATERAL (
                  SELECT SUM(settlement.amount) AS settled_amount
                    FROM finance_document_settlements settlement
                   WHERE settlement.tenant_id = d.tenant_id
                     AND settlement.document_id = d.id
              ) s ON TRUE
             WHERE d.tenant_id = ?
               AND d.kind = 'RECEIVABLE'
               AND d.status <> 'VOID'
               AND d.due_date >= DATE_TRUNC('month', CURRENT_DATE)
               AND d.due_date < (DATE_TRUNC('month', CURRENT_DATE) + INTERVAL '1 month')
            """,
            tenantId
        );

        BigDecimal total = (BigDecimal) totals.get("total_receivables");
        BigDecimal settled = (BigDecimal) totals.get("settled_receivables");
        BigDecimal outstanding = (BigDecimal) totals.get("outstanding_receivables");

        String summary = String.format(Locale.forLanguageTag("pt-BR"),
            "Resumo Financeiro deste mês no Studio RK: R$ %.2f faturados, R$ %.2f recebidos, R$ %.2f a receber/em aberto.",
            total != null ? total : BigDecimal.ZERO,
            settled != null ? settled : BigDecimal.ZERO,
            outstanding != null ? outstanding : BigDecimal.ZERO
        );

        return ToolExecutionResult.ok("finance.get_monthly_summary", totals, summary);
    }

    private ToolExecutionResult financeGetOverdueReceivables(UUID tenantId) {
        List<Map<String, Object>> overdue = jdbc.queryForList("""
            SELECT d.id, d.counterparty_name, d.description, d.due_date,
                   d.total_amount,
                   LEAST(COALESCE(s.settled_amount, 0), d.total_amount) AS settled_amount,
                   GREATEST(d.total_amount - COALESCE(s.settled_amount, 0), 0) AS outstanding_amount,
                   COUNT(*) OVER() AS total_overdue_count,
                   SUM(GREATEST(d.total_amount - COALESCE(s.settled_amount, 0), 0)) OVER() AS total_overdue_amount,
                   d.status
              FROM finance_documents d
              LEFT JOIN LATERAL (
                  SELECT SUM(settlement.amount) AS settled_amount
                    FROM finance_document_settlements settlement
                   WHERE settlement.tenant_id = d.tenant_id
                     AND settlement.document_id = d.id
              ) s ON TRUE
             WHERE d.tenant_id = ?
               AND d.kind = 'RECEIVABLE'
               AND d.status IN ('OPEN', 'PARTIALLY_SETTLED')
               AND d.due_date < CURRENT_DATE
             ORDER BY d.due_date ASC, d.id ASC
             LIMIT 20
            """,
            tenantId
        );

        long totalOverdueCount = overdue.isEmpty()
            ? 0L
            : ((Number) overdue.get(0).get("total_overdue_count")).longValue();
        BigDecimal totalOverdueAmount = overdue.isEmpty()
            ? BigDecimal.ZERO
            : (BigDecimal) overdue.get(0).get("total_overdue_amount");

        String summary = totalOverdueCount == 0
            ? "Nenhuma mensalidade em atraso encontrada neste workspace."
            : String.format(Locale.forLanguageTag("pt-BR"),
                "Existem %d mensalidade(s) vencida(s) totalizando R$ %.2f em aberto. Exibindo %d registro(s) mais antigo(s).",
                totalOverdueCount, totalOverdueAmount, overdue.size());

        return ToolExecutionResult.ok("finance.get_overdue_receivables", Map.of(
            "overdueDocuments", overdue,
            "totalOverdueAmount", totalOverdueAmount,
            "count", totalOverdueCount,
            "returnedCount", overdue.size()
        ), summary);
    }

    // =========================================================================
    // COMMUNICATION TOOLS
    // =========================================================================

    private ToolExecutionResult communicationGenerateMessage(UUID tenantId, Map<String, Object> args) {
        String type = args != null && args.get("type") != null ? (String) args.get("type") : "LEMBRETE_TREINO";
        String studentName = args != null && args.get("studentName") != null ? (String) args.get("studentName") : "Aluno";
        String time = args != null && args.get("time") != null ? (String) args.get("time") : "horário agendado";
        String amount = args != null && args.get("amount") != null ? (String) args.get("amount") : "mensalidade";
        String dueDate = args != null && args.get("dueDate") != null ? (String) args.get("dueDate") : "vencimento";

        String text = switch (type.toUpperCase(Locale.ROOT)) {
            case "LEMBRETE_TREINO" ->
                String.format("Olá %s! Passando para lembrar do seu treino hoje às %s no Studio RK. Te esperamos!", studentName, time);
            case "COBRANCA_CORDIAL" ->
                String.format("Olá %s, tudo bem? Constatamos que sua mensalidade de %s venceu em %s. Segue a chave PIX do Studio RK para regularização. Qualquer dúvida estamos à disposição!", studentName, amount, dueDate);
            case "TURMA_INFANTIL" ->
                String.format("Aviso aos pais e responsáveis: Hoje teremos aula especial de Treinamento Funcional Kids às %s no Studio RK! Tragam garrafinha de água e tênis confortável. Até logo!", time);
            case "ALUNO_AUSENTE" ->
                String.format("Olá %s! Sentimos sua falta nos treinos desta semana no Studio RK. Como você está? Vamos agendar seu retorno para manter o foco nos seus objetivos?", studentName);
            default ->
                String.format("Olá %s! Comunicado do Studio RK sobre suas atividades de treinamento.", studentName);
        };

        return ToolExecutionResult.ok("communication.generate_message", Map.of(
            "type", type,
            "text", text
        ), "Modelo de mensagem gerado pronto para cópia ou envio.");
    }
}
