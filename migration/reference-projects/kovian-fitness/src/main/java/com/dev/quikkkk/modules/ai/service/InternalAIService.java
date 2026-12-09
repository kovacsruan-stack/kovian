package com.dev.quikkkk.modules.ai.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.user.service.TrainerClientAccessPolicy;
import com.dev.quikkkk.modules.ai.dto.AIInsightResponse;
import com.dev.quikkkk.modules.ai.dto.AIActionSuggestionResponse;
import com.dev.quikkkk.modules.ai.dto.AIMessageDraftRequest;
import com.dev.quikkkk.modules.ai.dto.AIWorkoutGenerationRequest;
import com.dev.quikkkk.modules.dashboard.dto.DashboardAnalyticsResponse;
import com.dev.quikkkk.modules.dashboard.service.IDashboardService;
import com.dev.quikkkk.modules.user.dto.response.ClientAnalyticsResponse;
import com.dev.quikkkk.modules.workout.repository.ITrainingSessionRepository;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static com.dev.quikkkk.core.enums.ErrorCode.FORBIDDEN_ACCESS;

@Service
public class InternalAIService {
    private final IDashboardService dashboardService;
    private final ITrainingSessionRepository trainingSessionRepository;
    private final TrainerClientAccessPolicy trainerClientAccessPolicy;
    private final AIProviderClient providerClient;
    private final NamedParameterJdbcTemplate jdbc;
    private final KnowledgeRetrievalService knowledge;
    private final KnowledgeSafetyService knowledgeSafety;
    private final AIRecommendationApprovalService recommendationApprovals;

    @Autowired(required = false)
    private MeterRegistry meterRegistry;

    @Value("${app.kovi.ai-enabled:${AI_ENABLED:false}}") private boolean enabled;
    
    @Value("${app.kovi.ai-model:kovi}") private String model;

    public InternalAIService(IDashboardService dashboardService, ITrainingSessionRepository trainingSessionRepository, AIProviderClient providerClient) {
        this(dashboardService, trainingSessionRepository, null, providerClient, null, null, null, null);
    }

    @Autowired
    public InternalAIService(IDashboardService dashboardService,
                             ITrainingSessionRepository trainingSessionRepository,
                             TrainerClientAccessPolicy trainerClientAccessPolicy,
                             AIProviderClient providerClient,
                             NamedParameterJdbcTemplate jdbc,
                             KnowledgeRetrievalService knowledge,
                             KnowledgeSafetyService knowledgeSafety,
                             AIRecommendationApprovalService recommendationApprovals) {
        this.dashboardService = dashboardService;
        this.trainingSessionRepository = trainingSessionRepository;
        this.trainerClientAccessPolicy = trainerClientAccessPolicy;
        this.providerClient = providerClient;
        this.jdbc = jdbc;
        this.knowledge = knowledge;
        this.knowledgeSafety = knowledgeSafety;
        this.recommendationApprovals = recommendationApprovals;
    }

    public List<AIActionSuggestionResponse> studentActions(String clientId) {
        assertClientAccess(clientId);
        ClientAnalyticsResponse analytics = dashboardService.clientAnalyticsById(clientId);
        List<AIActionSuggestionResponse> out = new ArrayList<>();
        if (analytics.getMissedSessions() > 0) out.add(AIActionSuggestionResponse.builder().code("FOLLOW_UP_ATTENDANCE").title("Acompanhar frequência").description("Revisar faltas recentes e fazer acompanhamento humano.").actionType("FOLLOW_UP").route("/management/follow-ups").requiresHumanReview(false).build());
        if (trainingSessionRepository.countFutureScheduledSessionsByClient(clientId) == 0) out.add(AIActionSuggestionResponse.builder().code("CHECK_NEXT_BOOKING").title("Verificar próximo agendamento").description("Não há próxima sessão agendada; revisar agenda.").actionType("SCHEDULE").route("/calendar").requiresHumanReview(false).build());
        out.add(AIActionSuggestionResponse.builder().code("DRAFT_FOLLOW_UP").title("Rascunhar acompanhamento").description("Gerar rascunho de mensagem para revisão humana.").actionType("MESSAGE_DRAFT").route("/ai/message-draft").requiresHumanReview(true).build());
        return out;
    }

    public AIInsightResponse studentInsight(String clientId) {
        assertClientAccess(clientId);
        ClientAnalyticsResponse analytics = dashboardService.clientAnalyticsById(clientId);
        String context = studentContext(analytics, clientId);
        String prompt = "Analise estes dados operacionais de um aluno de uma plataforma de treinamento. "
                + "Retorne um resumo curto, objetivo e acionável para treinador/administrador. "
                + "Priorize frequência, continuidade, situação operacional e próximos compromissos. "
                + "Não faça diagnóstico médico, não prescreva tratamento e não invente dados. Contexto: " + context;
        return generate("student_insight", "Insight do aluno", prompt, clientId);
    }

    public AIInsightResponse messageDraft(String clientId, AIMessageDraftRequest request) {
        assertClientAccess(clientId);
        ClientAnalyticsResponse analytics = dashboardService.clientAnalyticsById(clientId);
        String purpose = safe(request == null ? null : request.getPurpose());
        String tone = safe(request == null ? null : request.getTone());
        String context = studentContext(analytics, clientId);
        String prompt = "Crie um rascunho de mensagem para um treinador enviar a um aluno. A mensagem deve ser humana, curta, clara e adequada para WhatsApp/chat. "
                + "Use somente os dados fornecidos. Não invente resultados, diagnósticos ou compromissos. Não envie a mensagem e não inclua observações sobre IA. "
                + "Contexto do aluno: " + context + "; objetivo da mensagem: " + purpose + "; tom: " + tone;
        return generate("student_message_draft", "Rascunho de mensagem", prompt, clientId);
    }

    public AIInsightResponse generateWorkout(AIWorkoutGenerationRequest request) {
        if (!SecurityUtils.isTrainer() && !SecurityUtils.isAdmin()) throw new BusinessException(FORBIDDEN_ACCESS);
        String studentContext = "";
        if (request.clientId() != null && !request.clientId().isBlank()) {
            assertClientAccess(request.clientId());
            ClientAnalyticsResponse analytics = dashboardService.clientAnalyticsById(request.clientId());
            studentContext = "; contexto autorizado do aluno=" + studentContext(analytics, request.clientId());
        }
        var safetyDecision = knowledgeSafety.decideForWorkoutGeneration(request.constraints(), null, null);
        knowledgeSafety.auditDecision(
                request.clientId(),
                SecurityUtils.getCurrentUserId(),
                "AI_WORKOUT_GENERATION",
                request.constraints(),
                null,
                null,
                safetyDecision
        );
        if (safetyDecision.blockGeneration()) {
            persistGeneration("workout_generation", request.clientId(), safetyDecision.auditContext(), "AI_SAFETY_BLOCKED", false);
            recordMetric("workout_generation", "safety_blocked", null);
            return AIInsightResponse.builder()
                    .type("workout_generation")
                    .title("Sugestão de programa")
                    .content(safetyDecision.message())
                    .model(model)
                    .generatedByAI(false)
                    .build();
        }
        String evidence = knowledge.buildEvidenceContext(safe(request.goal()), null, safe(request.goal()), null, null);
        String prompt = "Gere uma sugestão estruturada de programa de treinamento para revisão humana. "
                + "Responda em JSON válido, sem markdown, com durationWeeks, sessionsPerWeek e sessions. "
                + "Cada sessão deve conter name e exercises; cada exercício deve conter name, sets, minReps, maxReps, restSeconds, targetLoadKg, targetRpe, targetRir, progressionStrategy, technique e notes. "
                + "Use somente as informações fornecidas, não faça diagnóstico médico e não prescreva tratamento. "
                + "Objetivo=" + safe(request.goal()) + "; nível=" + safe(request.level()) + "; sessões/semana=" + request.sessionsPerWeek()
                + "; semanas=" + request.durationWeeks() + "; equipamentos=" + safe(request.equipment())
                + "; restrições=" + safe(request.constraints()) + "; preferências=" + safe(request.preferences())
                + studentContext + "\nBase científica/evidências recuperadas: " + evidence;
        AIInsightResponse result = generate("workout_generation", "Sugestão de programa", prompt, request.clientId());
        if (result.isGeneratedByAI() && request.clientId() != null && !request.clientId().isBlank()) {
            var review = recommendationApprovals.create(
                    null,
                    request.clientId(),
                    "AI_WORKOUT_PROGRAM",
                    result.getTitle(),
                    result.getContent(),
                    "Objetivo=" + safe(request.goal()) + "; nível=" + safe(request.level()) + "; sessões/semana=" + request.sessionsPerWeek() + "; semanas=" + request.durationWeeks(),
                    null);
            result.setReviewId(String.valueOf(review.get("id")));
            result.setReviewStatus("PENDING");
        }
        return result;
    }

    public AIInsightResponse performanceSummary(String clientId) {
        assertClientAccess(clientId);
        var params = java.util.Map.of("clientId", clientId);
        var rows = jdbc.queryForMap("""
            SELECT
              (SELECT COUNT(*) FROM client_checkins c WHERE c.client_id=:clientId AND c.checkin_date >= CURRENT_DATE - 30) AS checkins,
              (SELECT ROUND(AVG(energy),2) FROM client_checkins c WHERE c.client_id=:clientId AND c.checkin_date >= CURRENT_DATE - 30) AS avg_energy,
              (SELECT ROUND(AVG(sleep_quality),2) FROM client_checkins c WHERE c.client_id=:clientId AND c.checkin_date >= CURRENT_DATE - 30) AS avg_sleep,
              (SELECT ROUND(AVG(stress),2) FROM client_checkins c WHERE c.client_id=:clientId AND c.checkin_date >= CURRENT_DATE - 30) AS avg_stress,
              (SELECT COUNT(*) FROM running_sessions r WHERE r.client_id=:clientId AND r.completed=true AND r.scheduled_date >= CURRENT_DATE - 30) AS completed_runs,
              (SELECT COALESCE(SUM(distance_km),0) FROM running_sessions r WHERE r.client_id=:clientId AND r.completed=true AND r.scheduled_date >= CURRENT_DATE - 30) AS run_km,
              (SELECT COUNT(*) FROM wearable_metrics w WHERE w.user_id=(SELECT user_id FROM client_profiles WHERE id=:clientId) AND w.measured_at >= CURRENT_TIMESTAMP - INTERVAL '30 days') AS wearable_metrics
            """, params);
        String context = "check-ins 30d="+rows.get("checkins")
                +"; energia média="+safe(String.valueOf(rows.get("avg_energy")))
                +"; sono médio="+safe(String.valueOf(rows.get("avg_sleep")))
                +"; stress médio="+safe(String.valueOf(rows.get("avg_stress")))
                +"; corridas concluídas="+rows.get("completed_runs")
                +"; distância corrida km="+rows.get("run_km")
                +"; métricas wearable="+rows.get("wearable_metrics");
        return generate("performance_summary", "Resumo de performance", "Analise somente estes indicadores de performance dos últimos 30 dias. Aponte tendências operacionais e sugestões para revisão humana. Não diagnostique, não prescreva tratamento e não invente dados. Contexto: "+context, clientId);
    }

    public AIInsightResponse dailySummary() {
        final String context;
        if (SecurityUtils.isAdmin()) {
            DashboardAnalyticsResponse dashboard = dashboardService.getDashboardAnalytics();
            context = "escopo=admin; clientes ativos=" + dashboard.getActiveClients()
                    + "; matrículas ativas=" + dashboard.getActiveMemberships()
                    + "; receita=" + dashboard.getRevenue()
                    + "; check-ins hoje=" + dashboard.getTodayCheckIns()
                    + "; sessões populares=" + safe(String.valueOf(dashboard.getPopularSessions()));
        } else if (SecurityUtils.isTrainer()) {
            var trainer = dashboardService.trainerAnalytics();
            context = "escopo=treinador; treinador=" + safe(trainer.getTrainerName())
                    + "; sessões=" + trainer.getTotalSessions()
                    + "; clientes operacionais=" + trainer.getTotalClients()
                    + "; taxa de presença=" + trainer.getAttendanceRate();
        } else {
            throw new BusinessException(FORBIDDEN_ACCESS);
        }

        String prompt = "Gere um resumo operacional diário para treinador/administrador de uma plataforma de treinamento. "
                + "Destaque somente fatos presentes nos dados, pontos de atenção e próximos passos operacionais. "
                + "Não invente informações e não faça diagnósticos. Contexto: " + context;
        return generate("daily_summary", "Resumo diário", prompt);
    }

    private String studentContext(ClientAnalyticsResponse analytics, String clientId) {
        long completedSessions = trainingSessionRepository.countCompletedSessionsByClient(clientId);
        long futureSessions = trainingSessionRepository.countFutureScheduledSessionsByClient(clientId);
        LocalDateTime nextSession = trainingSessionRepository.findNextScheduledSessionByClient(clientId);
        return "Aluno: " + safe(analytics.getFullName()) + "; visitas: " + analytics.getTotalVisits() + "; faltas: " + analytics.getMissedSessions() + "; sessões concluídas: " + completedSessions + "; sessões futuras agendadas: " + futureSessions + "; próxima sessão: " + safe(String.valueOf(nextSession)) + "; última presença: " + safe(String.valueOf(analytics.getLastVisit()));
    }

    private void assertClientAccess(String clientId) {
        if (SecurityUtils.isAdmin()) return;
        if (!SecurityUtils.isTrainer()) throw new BusinessException(FORBIDDEN_ACCESS);
        if (!trainerClientAccessPolicy.hasOperationalAccess(SecurityUtils.getCurrentUserId(), clientId)) throw new BusinessException(FORBIDDEN_ACCESS);
    }

    public AIInsightResponse generateForRecommendation(String type, String title, String prompt, String clientId) { return generate(type, title, prompt, clientId); }

    private AIInsightResponse generate(String type, String title, String prompt) { return generate(type, title, prompt, null); }

    private AIInsightResponse generate(String type, String title, String prompt, String clientId) {
        Timer.Sample sample = meterRegistry == null ? null : Timer.start(meterRegistry);
        if (!enabled) {
            persistGeneration(type, clientId, prompt, "IA_DISABLED", false);
            recordMetric(type, "disabled", sample);
            return AIInsightResponse.builder().type(type).title(title).content("IA não configurada. Configure KOVI_AI_BASE_URL, KOVI_AI_INTERNAL_API_KEY, KOVI_AI_WORKSPACE_ID e KOVI_AI_ENABLED=true para habilitar este recurso.").model(model).generatedByAI(false).build();
        }
        try {
            String output = providerClient.generate(prompt, model, type);
            if (output == null || output.isBlank()) throw new IllegalStateException("Empty AI response");
            persistGeneration(type, clientId, prompt, output.trim(), true);
            recordMetric(type, "success", sample);
            return AIInsightResponse.builder().type(type).title(title).content(output.trim()).model(model).generatedByAI(true).build();
        } catch (RuntimeException ex) {
            persistGeneration(type, clientId, prompt, "IA_GENERATION_FAILED", false);
            recordMetric(type, "failure", sample);
            return AIInsightResponse.builder().type(type).title(title).content("Não foi possível gerar o insight agora. Tente novamente mais tarde.").model(model).generatedByAI(false).build();
        }
    }


    private void persistGeneration(String type, String clientId, String input, String output, boolean generated) {
        try {
            String userId = SecurityUtils.getCurrentUserId();
            if (userId == null || userId.isBlank()) return;
            jdbc.update("INSERT INTO ai_generation_records(id,user_id,client_id,generation_type,model,input_context,output_content,generated_by_ai) VALUES(:id,:uid,:client,:type,:model,:input,:output,:generated)",
                    new org.springframework.jdbc.core.namedparam.MapSqlParameterSource()
                            .addValue("id", java.util.UUID.randomUUID().toString())
                            .addValue("uid", userId)
                            .addValue("client", clientId == null || clientId.isBlank() ? null : clientId)
                            .addValue("type", type)
                            .addValue("model", model)
                            .addValue("input", input == null ? "" : input)
                            .addValue("output", output == null ? "" : output)
                            .addValue("generated", generated));
        } catch (RuntimeException ignored) {
            // Audit persistence must never make a valid AI generation fail.
        }
    }

    private void recordMetric(String type, String result, Timer.Sample sample) {
        if (meterRegistry == null) return;
        meterRegistry.counter("fithub.ai.generations", "type", type, "result", result).increment();
        if (sample != null) sample.stop(meterRegistry.timer("fithub.ai.generation.duration", "type", type, "result", result));
    }

    private String safe(String value) { return value == null || value.isBlank() ? "não informado" : value; }
}
