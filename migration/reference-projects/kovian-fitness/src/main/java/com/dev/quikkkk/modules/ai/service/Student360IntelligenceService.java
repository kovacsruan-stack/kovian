package com.dev.quikkkk.modules.ai.service;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.ai.dto.Student360IntelligenceResponse;
import com.dev.quikkkk.modules.workout.service.AdherenceService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class Student360IntelligenceService {
    private final StudentContextService contextService;
    private final AdherenceService adherenceService;

    public Student360IntelligenceService(StudentContextService contextService, AdherenceService adherenceService) {
        this.contextService = contextService;
        this.adherenceService = adherenceService;
    }

    @Transactional(readOnly = true)
    public Student360IntelligenceResponse build(UserPrincipal principal, String clientId, int days) {
        int window = Math.min(Math.max(days, 7), 90);
        Map<String, Object> context = contextService.build(principal, clientId);
        AdherenceService.AdherenceResponse adherence = adherenceService.get(clientId, window);

        List<Student360IntelligenceResponse.Signal> signals = new ArrayList<>();
        List<Map<String, Object>> activeAssignments = listOfMaps(context.get("activeAssignments"));
        List<Map<String, Object>> safetySignals = listOfMaps(context.get("safetySignals"));
        List<Map<String, Object>> assessments = listOfMaps(context.get("assessmentHistory"));
        List<Map<String, Object>> executions = listOfMaps(context.get("executionHistory"));
        List<Map<String, Object>> checkins = listOfMaps(context.get("checkins"));

        boolean activePlan = !activeAssignments.isEmpty();

        if (!activePlan) {
            signals.add(signal("NO_ACTIVE_PLAN", "HIGH", "Sem plano ativo",
                    "Não existe uma atribuição de treino ativa no contexto atual.",
                    "Revisar a prescrição e verificar se o aluno deve receber um plano.", "workout"));
        }

        if (adherence.adherencePercent() < 50.0) {
            signals.add(signal("LOW_ADHERENCE", "HIGH", "Aderência baixa",
                    "A aderência calculada no período selecionado ficou abaixo de 50%.",
                    "Revisar frequência, barreiras relatadas e necessidade de contato profissional.", "attendance"));
        } else if (adherence.adherencePercent() < 75.0) {
            signals.add(signal("MODERATE_ADHERENCE", "MEDIUM", "Aderência em atenção",
                    "A aderência calculada ficou abaixo de 75%.",
                    "Acompanhar frequência e confirmar se o planejamento continua adequado.", "attendance"));
        }

        if (adherence.currentStreakDays() == 0 && adherence.completedSessions() > 0) {
            signals.add(signal("BROKEN_STREAK", "MEDIUM", "Sequência interrompida",
                    "O aluno possui sessões registradas, mas não mantém sequência atual de frequência.",
                    "Verificar o último contato e identificar barreiras de continuidade.", "attendance"));
        }

        Object latestAssessment = context.get("latestAssessment");
        LocalDate assessmentDate = latestAssessment instanceof Map<?, ?> m
                ? toLocalDate(m.get("assessment_date")) : null;
        if (assessmentDate == null) {
            signals.add(signal("NO_ASSESSMENT", "MEDIUM", "Sem avaliação recente",
                    "Não há avaliação física registrada no contexto.",
                    "Revisar se uma avaliação deve ser realizada antes da próxima revisão do programa.", "assessment"));
        } else if (ChronoUnit.DAYS.between(assessmentDate, LocalDate.now()) > 90) {
            signals.add(signal("STALE_ASSESSMENT", "MEDIUM", "Avaliação desatualizada",
                    "A avaliação mais recente tem mais de 90 dias.",
                    "Revisar a necessidade de uma nova avaliação antes de decisões relevantes.", "assessment"));
        }

        if (!executions.isEmpty()) {
            Map<String, Object> latest = executions.get(0);
            Number latestRpe = number(latest.get("average_rpe"));
            if (latestRpe != null && latestRpe.doubleValue() >= 9.0) {
                signals.add(signal("HIGH_EFFORT_SIGNAL", "MEDIUM", "Esforço elevado recente",
                        "A média de RPE registrada na execução mais recente ficou em 9 ou mais.",
                        "Revisar a execução e a resposta do aluno antes de aumentar a demanda.", "execution"));
            }
        }

        if (!checkins.isEmpty()) {
            Map<String, Object> latest = checkins.get(0);
            Number stress = number(latest.get("stress"));
            Number sleep = number(latest.get("sleep_quality"));
            if (stress != null && stress.doubleValue() >= 8.0) {
                signals.add(signal("HIGH_STRESS_SIGNAL", "MEDIUM", "Estresse autorrelatado elevado",
                        "O check-in mais recente registrou estresse elevado.",
                        "Revisar o check-in com o aluno antes de decisões de ajuste.", "checkin"));
            }
            if (sleep != null && sleep.doubleValue() <= 3.0) {
                signals.add(signal("LOW_SLEEP_SIGNAL", "MEDIUM", "Qualidade de sono baixa",
                        "O check-in mais recente registrou qualidade de sono baixa.",
                        "Revisar recuperação relatada antes de decisões de progressão.", "checkin"));
            }
        }

        for (Map<String, Object> safety : safetySignals) {
            String severity = Objects.toString(safety.get("severity"), "MEDIUM").toUpperCase(Locale.ROOT);
            String priority = "CRITICAL".equals(severity) ? "CRITICAL" : "HIGH".equals(severity) ? "HIGH" : "MEDIUM";
            signals.add(signal(
                    "SAFETY_" + Objects.toString(safety.get("alert_type"), "SIGNAL").toUpperCase(Locale.ROOT),
                    priority,
                    "Sinal de segurança pendente",
                    Objects.toString(safety.get("reason"), "Existe um sinal de segurança pendente no contexto do aluno."),
                    "Revisar o sinal e seguir o fluxo profissional aplicável antes de alterar a prescrição.",
                    "safety"));
        }

        signals.sort(Comparator.comparingInt(this::priorityOrder));

        int critical = (int) signals.stream().filter(s -> "CRITICAL".equals(s.priority())).count();
        int high = (int) signals.stream().filter(s -> "HIGH".equals(s.priority())).count();
        String status = critical > 0 ? "REVIEW_REQUIRED" : high > 0 ? "ATTENTION" : signals.isEmpty() ? "ON_TRACK" : "MONITOR";

        return new Student360IntelligenceResponse(
                clientId,
                new Student360IntelligenceResponse.Summary(
                        status, signals.size(), critical, high, adherence.adherencePercent(),
                        activePlan, adherence.currentStreakDays(), true),
                signals,
                List.of("client_profile", "attendance", "workout_plan", "assessment", "execution", "checkin", "safety")
        );
    }

    private Student360IntelligenceResponse.Signal signal(String code, String priority, String title,
                                                          String reason, String action, String source) {
        return new Student360IntelligenceResponse.Signal(code, priority, title, reason, action, source);
    }

    private int priorityOrder(Student360IntelligenceResponse.Signal signal) {
        return switch (signal.priority()) {
            case "CRITICAL" -> 0;
            case "HIGH" -> 1;
            case "MEDIUM" -> 2;
            default -> 3;
        };
    }

    private List<Map<String, Object>> listOfMaps(Object value) {
        if (!(value instanceof List<?> list)) return List.of();
        return list.stream().filter(Map.class::isInstance).map(v -> (Map<String, Object>) v).toList();
    }

    private Number number(Object value) {
        return value instanceof Number n ? n : null;
    }

    private LocalDate toLocalDate(Object value) {
        if (value instanceof LocalDate d) return d;
        if (value instanceof LocalDateTime dt) return dt.toLocalDate();
        if (value instanceof java.sql.Date d) return d.toLocalDate();
        if (value instanceof java.sql.Timestamp t) return t.toLocalDateTime().toLocalDate();
        if (value != null) {
            try { return LocalDate.parse(String.valueOf(value).substring(0, 10)); } catch (RuntimeException ignored) {}
        }
        return null;
    }
}
