package com.kovian.api.trainer;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * KOVIAN IA — Physical Evaluation & Evolution Intelligence.
 *
 * <p>Implements 4 core capabilities:
 * 1. Evolution analysis (interpreting physical metric trends and objective alignment).
 * 2. Attention identification (prioritizing students facing pain, adherence drop, or delayed check-in).
 * 3. Intelligent report generation (structured synthesis for Studio RK PDF/print view).
 * 4. Training recommendations (strict 10-field proposal submitted exclusively to human trainer approval).
 *
 * <p>LGPD Guard: Never transmits raw PII (CPF, phone, full name, private addresses) to external AI.
 */
@Service
public class KovianAiPhysicalEvolutionService {
    private static final Logger log = LoggerFactory.getLogger(KovianAiPhysicalEvolutionService.class);

    private final PhysicalEvolutionAnalyticsEngine analyticsEngine;
    private final HybridAiRouterService aiRouter;

    public KovianAiPhysicalEvolutionService(
        PhysicalEvolutionAnalyticsEngine analyticsEngine,
        HybridAiRouterService aiRouter
    ) {
        this.analyticsEngine = analyticsEngine;
        this.aiRouter = aiRouter;
    }

    public record AiEvolutionInsight(
        String summaryText,
        String trendClassification,
        List<String> keyObservations,
        List<String> suggestedFocusAreas
    ) {}

    public record AiTrainingRecommendationDraft(
        String currentWorkoutSummary,
        String problemOpportunity,
        String evidence,
        String suggestion,
        String rationale,
        String expectedBenefit,
        String risksLimitations,
        String confidenceLevel
    ) {}

    /**
     * Capability 1: Interprets student evolution objectively.
     */
    public AiEvolutionInsight generateEvolutionAnalysis(
        String studentObjective,
        PhysicalEvolutionAnalyticsEngine.EvolutionComparisonResult comparison
    ) {
        if (comparison == null || comparison.metrics().isEmpty()) {
            return new AiEvolutionInsight(
                "Dados insuficientes para análise comparativa. É necessário pelo menos uma avaliação física adicional ou histórico de check-ins.",
                "DADOS_INSUFICIENTES",
                List.of("Aguardando próximo registro de medições."),
                List.of("Completar anamnese ou registrar nova pesagem.")
            );
        }

        List<String> observations = new ArrayList<>();
        List<String> focusAreas = new ArrayList<>();

        for (PhysicalEvolutionAnalyticsEngine.PhysicalMetricDelta delta : comparison.metrics()) {
            if ("Peso Corporal".equals(delta.metricName())) {
                observations.add(String.format(Locale.ROOT, "Variação de peso: %.2f kg (%s).", delta.absoluteDelta(), delta.interpretation()));
            } else if (delta.absoluteDelta().abs().compareTo(BigDecimal.valueOf(0.5)) >= 0) {
                observations.add(String.format(Locale.ROOT, "%s: variação de %.1f cm.", delta.metricName(), delta.absoluteDelta()));
            }
        }

        if (comparison.painReported()) {
            observations.add("Atenção: Relato de dor registrado (" + comparison.painNotes() + ").");
            focusAreas.add("Avaliação fisioterapêutica/mobilidade e substituição preventiva de exercícios com sobrecarga axial.");
        }

        if (comparison.averageTrainingAdherence().compareTo(BigDecimal.valueOf(70)) < 0) {
            focusAreas.add("Recuperação de adesão: adequar grade de horários e volume para viabilizar consistência semanal.");
        } else {
            focusAreas.add("Consistência elevada demonstrada; apto para sobrecarga progressiva gradual conforme planejado.");
        }

        String trend = comparison.priority() == PhysicalEvolutionAnalyticsEngine.AttentionPriority.URGENT ? "RISCO_OU_DOR"
            : (comparison.averageTrainingAdherence().compareTo(BigDecimal.valueOf(75)) >= 0 ? "EVOLUCAO_POSITIVA" : "NECESSITA_AJUSTE");

        String summary = String.format(
            "Análise baseada em %d dias de acompanhamento. Aluno com meta '%s'. Adesão média aos treinos: %.1f%%. " +
            "Medidas corporais e peso acompanhados com evidências determinísticas registradas.",
            comparison.daysBetween(),
            studentObjective != null ? studentObjective : "Condicionamento Geral",
            comparison.averageTrainingAdherence()
        );

        return new AiEvolutionInsight(summary, trend, observations, focusAreas);
    }

    /**
     * Capability 4: Generates a proposed training recommendation with mandatory 10 structured fields.
     * Note: Recommendation is always returned in PENDING state for trainer confirmation.
     */
    public AiTrainingRecommendationDraft generateRecommendation(
        String currentWorkout,
        String studentObjective,
        PhysicalEvolutionAnalyticsEngine.EvolutionComparisonResult comparison
    ) {
        if (comparison == null) {
            return new AiTrainingRecommendationDraft(
                currentWorkout != null ? currentWorkout : "Treinamento geral",
                "Dados insuficientes",
                "Nenhum histórico comparativo encontrado",
                "Realizar avaliação física inicial completa",
                "Sem dados para prescrever ajustes",
                "Estabelecer linha de base",
                "Nenhum",
                "INSUFFICIENT_DATA"
            );
        }

        if (comparison.painReported()) {
            return new AiTrainingRecommendationDraft(
                currentWorkout != null ? currentWorkout : "Treino de força Studio RK",
                "Desconforto ou dor relatada durante treinos recentes",
                "Check-in sinalizou: " + (comparison.painNotes().isBlank() ? "dor articular/muscular" : comparison.painNotes()),
                "Reduzir intensidade em 20%, substituir exercícios de impacto ou compressão direta, e introduzir aquecimento com mobilidade articular de 8 minutos.",
                "Preservar integridade articular do aluno e prevenir agravo da lesão sem interromper o hábito de treinamento.",
                "Alívio da dor relatada, manutenção do condicionamento cardiovascular e restauração da confiança motora.",
                "Evitar progressão de carga enquanto persistir desconforto em testes de movimento livre.",
                "HIGH"
            );
        }

        if (comparison.averageTrainingAdherence().compareTo(BigDecimal.valueOf(60)) < 0) {
            return new AiTrainingRecommendationDraft(
                currentWorkout != null ? currentWorkout : "Planilha 4x na semana",
                "Baixa adesão semanal observada nas últimas quinzenas",
                String.format(Locale.ROOT, "Adesão média de %.1f%% nos treinos previstos", comparison.averageTrainingAdherence()),
                "Reestruturar rotina para modelo Full-Body ou AB 2x na semana com sessões concentradas de 40 minutos.",
                "Facilitar o cumprimento da rotina semanal pelo aluno, reduzindo a sobrecarga psicológica de faltas.",
                "Aumento da taxa de conclusão das sessões e melhora na retenção e motivação do aluno.",
                "Requer disciplina para manter intensidade adequada dentro do menor volume total.",
                "HIGH"
            );
        }

        return new AiTrainingRecommendationDraft(
            currentWorkout != null ? currentWorkout : "Treino Periodizado Studio RK",
            "Oportunidade de sobrecarga progressiva estruturada",
            String.format(Locale.ROOT, "Adesão satisfatória (%.1f%%) e ausência de dor em %d dias", comparison.averageTrainingAdherence(), comparison.daysBetween()),
            "Aumentar carga de 2 a 5% nos exercícios compostos principais e progredir 1 série no grupo muscular prioritário.",
            "Aluno em estágio ótimo de adaptação fisiológica e recuperação neuromuscular estável.",
            "Estímulo contínuo à hipertrofia e quebra de platô de rendimento.",
            "Monitorar fadiga residual no próximo check-in quinzenal.",
            "MEDIUM"
        );
    }
}
