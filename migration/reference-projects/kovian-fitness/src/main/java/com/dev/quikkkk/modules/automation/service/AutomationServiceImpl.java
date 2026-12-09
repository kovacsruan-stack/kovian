package com.dev.quikkkk.modules.automation.service;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.automation.dto.*;
import com.dev.quikkkk.modules.automation.entity.*;
import com.dev.quikkkk.modules.automation.repository.*;
import com.dev.quikkkk.modules.notification.event.NotificationEvent;
import com.dev.quikkkk.modules.notification.enums.*;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import com.dev.quikkkk.modules.user.repository.IUserRepository;
import com.dev.quikkkk.modules.membership.enums.MembershipStatus;
import com.dev.quikkkk.modules.membership.repository.IMembershipRepository;
import com.dev.quikkkk.modules.workout.repository.ITrainingSessionRepository;
import com.dev.quikkkk.modules.workout.repository.IClientWorkoutPlanRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;

@Service
@Transactional
public class AutomationServiceImpl implements AutomationService {
    private final IAutomationRuleRepository rules;
    private final IAutomationExecutionRepository executions;
    private final IClientProfileRepository clients;
    private final ITrainingSessionRepository sessions;
    private final IMembershipRepository memberships;
    private final IClientWorkoutPlanRepository workoutAssignments;
    private final IUserRepository users;
    private final ApplicationEventPublisher publisher;
    private final NamedParameterJdbcTemplate jdbc;

    public AutomationServiceImpl(
            IAutomationRuleRepository rules,
            IAutomationExecutionRepository executions,
            IClientProfileRepository clients,
            ITrainingSessionRepository sessions,
            IMembershipRepository memberships,
            IClientWorkoutPlanRepository workoutAssignments,
            IUserRepository users,
            ApplicationEventPublisher publisher,
            NamedParameterJdbcTemplate jdbc) {
        this.rules = rules;
        this.executions = executions;
        this.clients = clients;
        this.sessions = sessions;
        this.memberships = memberships;
        this.workoutAssignments = workoutAssignments;
        this.users = users;
        this.publisher = publisher;
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AutomationRuleResponse> list() {
        requireStaff();
        String userId = SecurityUtils.getCurrentUserId();
        return (SecurityUtils.isAdmin()
                ? rules.findAllByEnabledTrue()
                : rules.findAllByOwnerUserIdAndEnabledTrue(userId))
                .stream().map(this::to).toList();
    }

    @Override
    public AutomationRuleResponse create(AutomationRuleRequest r) {
        requireStaff();
        validateRequest(r);
        AutomationRule x = new AutomationRule();
        x.setOwnerUserId(SecurityUtils.getCurrentUserId());
        x.setTriggerType(r.triggerType().name());
        x.setName(r.name().trim());
        x.setMessageTemplate(r.messageTemplate().trim());
        x.setThresholdDays(r.thresholdDays());
        x.setEnabled(r.enabled());
        return to(rules.save(x));
    }

    @Override
    public AutomationRuleResponse update(String id, AutomationRuleRequest r) {
        requireStaff();
        validateRequest(r);
        AutomationRule x = rules.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.EXPANSION_RESOURCE_NOT_FOUND));
        if (!SecurityUtils.isAdmin() && !x.getOwnerUserId().equals(SecurityUtils.getCurrentUserId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
        }
        x.setTriggerType(r.triggerType().name());
        x.setName(r.name().trim());
        x.setMessageTemplate(r.messageTemplate().trim());
        x.setThresholdDays(r.thresholdDays());
        x.setEnabled(r.enabled());
        return to(rules.save(x));
    }

    @Override
    @Scheduled(cron = "0 10 7 * * *")
    public void runDueRules() {
        for (AutomationRule rule : rules.findAllByEnabledTrue()) {
            try {
                run(rule);
            } catch (RuntimeException ex) {
                // One broken client/rule must never abort the remaining automation cycle.
            }
        }
    }

    private void run(AutomationRule rule) {
        boolean adminOwner = users.findById(rule.getOwnerUserId())
                .map(u -> u.getRoles().stream().anyMatch(role -> "ADMIN".equals(role.getName())))
                .orElse(false);

        List<ClientProfile> all = adminOwner
                ? clients.findAllByActiveTrue()
                : clients.findAllById(clients.findActiveIdsByTrainerUserId(rule.getOwnerUserId()));

        LocalDate today = LocalDate.now();
        for (ClientProfile client : all) {
            if (!matches(rule, client, adminOwner)) continue;
            if (!claimExecution(rule.getId(), client.getId(), today)) continue;

            publisher.publishEvent(NotificationEvent.builder()
                    .recipientId(client.getUser().getId())
                    .type(notificationType(rule.getTriggerType()))
                    .priority(priority(rule.getTriggerType()))
                    .title(rule.getName())
                    .message(render(rule.getMessageTemplate(), client))
                    .actionUrl("/alunos/" + client.getId() + "/360")
                    .referenceId(client.getId())
                    .referenceType("AUTOMATION:" + rule.getTriggerType())
                    .build());
        }
    }

    private boolean claimExecution(String ruleId, String clientId, LocalDate date) {
        int inserted = jdbc.update("""
                INSERT INTO automation_executions(
                    id, created_date, created_by, rule_id, client_id, execution_date
                ) VALUES (
                    :id, CURRENT_TIMESTAMP, 'AUTOMATION', :rule, :client, :date
                )
                ON CONFLICT (rule_id, client_id, execution_date) DO NOTHING
                """,
                new MapSqlParameterSource()
                        .addValue("id", UUID.randomUUID().toString())
                        .addValue("rule", ruleId)
                        .addValue("client", clientId)
                        .addValue("date", date));
        return inserted == 1;
    }

    private boolean matches(AutomationRule rule, ClientProfile client, boolean adminOwner) {
        String type = rule.getTriggerType();
        int days = rule.getThresholdDays() == null ? 7 : Math.min(Math.max(rule.getThresholdDays(), 1), 365);
        String clientId = client.getId();

        if ("INACTIVITY".equals(type)) {
            LocalDateTime last = sessions.findLastCompletedSessionByClient(clientId);
            return last == null || last.isBefore(LocalDateTime.now().minusDays(days));
        }

        if ("MEMBERSHIP_EXPIRY".equals(type)) {
            LocalDateTime now = LocalDateTime.now();
            return memberships.existsByClientIdAndStatusAndEndDateAfterAndEndDateBefore(
                    clientId, MembershipStatus.ACTIVE, now, now.plusDays(days));
        }

        if ("PROGRAM_EXPIRY".equals(type)) {
            LocalDateTime now = LocalDateTime.now();
            return adminOwner
                    ? workoutAssignments.existsActiveAssignmentExpiringBetween(clientId, now, now.plusDays(days))
                    : workoutAssignments.existsActiveAssignmentExpiringBetween(
                            clientId, rule.getOwnerUserId(), now, now.plusDays(days));
        }

        if ("CHECKIN_RISK".equals(type)) {
            return jdbc.queryForObject("""
                    SELECT EXISTS(
                        SELECT 1 FROM retention_alerts
                        WHERE client_id=:client AND resolved=false
                          AND alert_type='CHECKIN_RISK'
                          AND created_date >= CURRENT_TIMESTAMP - INTERVAL '7 days'
                    )
                    """, Map.of("client", clientId), Boolean.class);
        }

        if ("PERFORMANCE_DROP".equals(type)) {
            Map<String, Object> signal = jdbc.queryForMap("""
                    WITH recent AS (
                        SELECT AVG(COALESCE(wls.weight_used,0) * COALESCE(wls.reps_completed,0)) volume
                        FROM workout_logs wl
                        LEFT JOIN workout_log_sets wls ON wls.workout_log_id=wl.id
                        WHERE wl.created_by=:uid
                          AND wl.workout_date >= CURRENT_TIMESTAMP - INTERVAL '14 days'
                    ), previous AS (
                        SELECT AVG(COALESCE(wls.weight_used,0) * COALESCE(wls.reps_completed,0)) volume
                        FROM workout_logs wl
                        LEFT JOIN workout_log_sets wls ON wls.workout_log_id=wl.id
                        WHERE wl.created_by=:uid
                          AND wl.workout_date < CURRENT_TIMESTAMP - INTERVAL '14 days'
                          AND wl.workout_date >= CURRENT_TIMESTAMP - INTERVAL '28 days'
                    )
                    SELECT recent.volume recent, previous.volume previous
                    FROM recent, previous
                    """, Map.of("uid", client.getUser().getId()));

            Number recent = (Number) signal.get("recent");
            Number previous = (Number) signal.get("previous");
            if (recent == null || previous == null || previous.doubleValue() <= 0) return false;
            return recent.doubleValue() <= previous.doubleValue() * 0.85d;
        }

        return false;
    }

    private NotificationType notificationType(String trigger) {
        return switch (trigger) {
            case "MEMBERSHIP_EXPIRY" -> NotificationType.MEMBERSHIP_EXPIRING;
            case "PROGRAM_EXPIRY" -> NotificationType.PROFILE_UPDATE_REMINDER;
            case "CHECKIN_RISK" -> NotificationType.MEASUREMENT_REMINDER;
            case "PERFORMANCE_DROP" -> NotificationType.GENERAL_ANNOUNCEMENT;
            default -> NotificationType.GENERAL_ANNOUNCEMENT;
        };
    }

    private NotificationPriority priority(String trigger) {
        return switch (trigger) {
            case "CHECKIN_RISK", "PERFORMANCE_DROP" -> NotificationPriority.HIGH;
            case "MEMBERSHIP_EXPIRY", "PROGRAM_EXPIRY" -> NotificationPriority.MEDIUM;
            default -> NotificationPriority.NORMAL;
        };
    }

    private String render(String template, ClientProfile client) {
        String firstName = client.getFirstname() == null || client.getFirstname().isBlank()
                ? "aluno" : client.getFirstname().trim();
        return template
                .replace("{{nome}}", firstName)
                .replace("{{dias}}", String.valueOf(client.getId()));
    }

    private void validateRequest(AutomationRuleRequest r) {
        if (r == null || r.triggerType() == null || r.name() == null || r.name().isBlank()
                || r.messageTemplate() == null || r.messageTemplate().isBlank()) {
            throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
        }
    }

    private void requireStaff() {
        if (!SecurityUtils.isTrainer() && !SecurityUtils.isAdmin()) {
            throw new BusinessException(ErrorCode.FORBIDDEN_ACCESS);
        }
    }

    private AutomationRuleResponse to(AutomationRule x) {
        return new AutomationRuleResponse(
                x.getId(), x.getTriggerType(), x.getName(), x.getMessageTemplate(),
                x.getThresholdDays(), x.isEnabled());
    }
}
