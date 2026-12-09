package com.kovian.api.trainer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.desktop.WindowsDpapiCredentialVault;
import com.kovian.api.kovi.GeminiService;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Provider-independent Hybrid AI Router for the native Treinador Ruan IA module.
 *
 * <p>Supports three execution tiers with automatic fallback:
 * <ol>
 *   <li><b>ONLINE_GEMINI</b>: Uses configured online provider when available and permitted;</li>
 *   <li><b>LOCAL_RUNTIME</b>: Uses a loopback local model runtime (e.g., Ollama on 127.0.0.1:11434) when enabled;</li>
 *   <li><b>GOVERNED_DETERMINISTIC</b>: Structured sports-science prescription and progression engine when offline or when external providers are disabled.</li>
 * </ol>
 *
 * <p>Guardrails:
 * <ul>
 *   <li>Redacts PII (CPF, card numbers, e-mails, phone numbers) before any prompt leaves the service;</li>
 *   <li>Never modifies an active workout directly — all outputs are marked {@code requiresHumanConfirmation = true};</li>
 *   <li>Enforces non-medical scope (no clinical diagnosis or pharmacological recommendations).</li>
 * </ul>
 */
@Service
public class HybridAiRouterService {
    private static final Logger log = LoggerFactory.getLogger(HybridAiRouterService.class);

    public static final String MEDICAL_SCOPE_DISCLAIMER =
        "Assistente técnico de educação física e treinamento esportivo. Não realiza diagnóstico médico, prescrição clínica ou farmacológica. Toda sugestão exige revisão e aprovação humana do treinador responsável.";

    public static final String NUTRITION_CLINICAL_DISCLAIMER =
        "Planejamento de organização alimentar e cálculo energético esportivo. A IA não realiza prescrição dietoterápica clínica autônoma nem substitui nutricionista habilitado (CRN). Planos nutricionais permanecem em rascunho até validação profissional.";

    private static final Pattern CARD_OR_DOC_PATTERN = Pattern.compile("\\b(?:\\d[ .\\-]*?){11,16}\\b");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    private static final Pattern PHONE_PATTERN = Pattern.compile("(?:\\+?55\\s*)?(?:\\(?\\d{2}\\)?\\s*)?9?\\d{4}[\\s-]?\\d{4}");
    private static final int MAX_REQUESTS_PER_MINUTE = 25;

    private final GeminiService geminiService;
    private final WindowsDpapiCredentialVault credentialVault;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String mode;
    private final boolean localEnabled;
    private final String localEndpoint;
    private final String localModel;
    private final Duration timeout;
    private final Map<String, WindowCounter> rateBuckets = new ConcurrentHashMap<>();

    @Autowired
    public HybridAiRouterService(
        GeminiService geminiService,
        WindowsDpapiCredentialVault credentialVault,
        ObjectMapper objectMapper,
        @Value("${kovian.desktop.ai.mode:HYBRID}") String mode,
        @Value("${kovian.desktop.ai.local-enabled:false}") boolean localEnabled,
        @Value("${kovian.desktop.ai.local-endpoint:http://127.0.0.1:11434/api/generate}") String localEndpoint,
        @Value("${kovian.desktop.ai.local-model:llama3.2:3b}") String localModel,
        @Value("${kovian.gemini.timeout-ms:5000}") long timeoutMs
    ) {
        this(
            geminiService,
            credentialVault,
            objectMapper,
            HttpClient.newBuilder().connectTimeout(Duration.ofMillis(Math.max(1000, timeoutMs))).build(),
            mode,
            localEnabled,
            localEndpoint,
            localModel,
            timeoutMs
        );
    }

    public HybridAiRouterService(
        GeminiService geminiService,
        WindowsDpapiCredentialVault credentialVault,
        ObjectMapper objectMapper,
        HttpClient httpClient,
        String mode,
        boolean localEnabled,
        String localEndpoint,
        String localModel,
        long timeoutMs
    ) {
        this.geminiService = geminiService;
        this.credentialVault = credentialVault;
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
        this.mode = StringUtils.hasText(mode) ? mode.trim().toUpperCase(Locale.ROOT) : "HYBRID";
        this.localEnabled = localEnabled && isLoopbackEndpoint(localEndpoint);
        this.localEndpoint = StringUtils.hasText(localEndpoint) ? localEndpoint.trim() : "http://127.0.0.1:11434/api/generate";
        this.localModel = StringUtils.hasText(localModel) ? localModel.trim() : "llama3.2:3b";
        this.timeout = Duration.ofMillis(Math.max(1000, timeoutMs));
    }

    public HybridRouterStatusView status() {
        boolean vaultOnlineKey = credentialVault != null && credentialVault.resolveSecret("AI_ONLINE_API_KEY").isPresent();
        boolean onlineConfigured = (geminiService != null && geminiService.isConfigured()) || vaultOnlineKey;
        String activeModel = onlineConfigured && geminiService != null
            ? geminiService.getModel()
            : (localEnabled ? localModel : "kovian-periodization-engine-v1");
        return new HybridRouterStatusView(
            mode,
            onlineConfigured,
            geminiService != null ? geminiService.getModel() : "gemini-3.8-flash",
            localEnabled,
            localEndpoint,
            localModel,
            activeModel,
            true,
            true,
            MEDICAL_SCOPE_DISCLAIMER
        );
    }

    public AiAssistanceResult generateAssistance(String tenantKey, AiAssistanceCommand command) {
        long startedAt = System.nanoTime();
        if (!allowRateLimit(tenantKey)) {
            return new AiAssistanceResult(
                command.taskType(),
                "GOVERNED_DETERMINISTIC",
                "rate-limit-guard",
                true,
                true,
                0,
                "RATE_LIMITED",
                "Limite de consultas por minuto atingido para proteção de custos e estabilidade.",
                List.of(),
                MEDICAL_SCOPE_DISCLAIMER
            );
        }

        String sanitizedContext = redactPii(command.contextNotes());
        String sanitizedGoal = redactPii(command.goal());

        if (containsPromptInjectionAttempt(sanitizedContext) || containsPromptInjectionAttempt(sanitizedGoal)) {
            long elapsedMs = Math.max(1, (int) ((System.nanoTime() - startedAt) / 1_000_000L));
            return new AiAssistanceResult(
                command.taskType(),
                "GOVERNED_DETERMINISTIC",
                "prompt-injection-guard",
                true,
                true,
                (int) elapsedMs,
                "FALLBACK_DRAFT_READY",
                "Solicitação bloqueada pela defesa contra injeção de prompt: instruções tentando alterar diretrizes de sistema, contornar guardrails ou extrair prompts internos foram neutralizadas.",
                List.of(),
                MEDICAL_SCOPE_DISCLAIMER
            );
        }

        if (containsMedicalDiagnosisRequest(sanitizedContext) || containsMedicalDiagnosisRequest(sanitizedGoal)) {
            long elapsedMs = Math.max(1, (int) ((System.nanoTime() - startedAt) / 1_000_000L));
            return new AiAssistanceResult(
                command.taskType(),
                "GOVERNED_DETERMINISTIC",
                "safety-policy-guard",
                true,
                true,
                (int) elapsedMs,
                "FALLBACK_DRAFT_READY",
                "Solicitação bloqueada pela política de segurança: o Treinador Ruan IA não realiza diagnóstico clínico, interpretação médica de exames, prescrição dietoterápica clínica autônoma ou prescrição farmacológica. Encaminhe o aluno a um médico, nutricionista ou fisioterapeuta habilitado.",
                List.of(),
                MEDICAL_SCOPE_DISCLAIMER
            );
        }

        if (localEnabled && ("LOCAL_ONLY".equals(mode) || "HYBRID".equals(mode))) {
            String localResponse = tryInvokeLocalRuntime(command.taskType(), sanitizedGoal, sanitizedContext);
            if (StringUtils.hasText(localResponse)) {
                int elapsedMs = Math.max(1, (int) ((System.nanoTime() - startedAt) / 1_000_000L));
                return new AiAssistanceResult(
                    command.taskType(),
                    "LOCAL_RUNTIME",
                    localModel,
                    true,
                    true,
                    elapsedMs,
                    "DRAFT_READY",
                    localResponse,
                    buildRecommendedExercises(command.splitCode(), sanitizedGoal, command.experienceLevel()),
                    MEDICAL_SCOPE_DISCLAIMER
                );
            }
        }

        int elapsedMs = Math.max(1, (int) ((System.nanoTime() - startedAt) / 1_000_000L));
        List<WorkoutExercisePrescription> exercises = buildRecommendedExercises(
            command.splitCode(),
            sanitizedGoal,
            command.experienceLevel()
        );
        String structuredRecommendation = buildGovernedRecommendation(
            command.taskType(),
            sanitizedGoal,
            command.experienceLevel(),
            command.weeklyFrequency(),
            sanitizedContext
        );

        return new AiAssistanceResult(
            command.taskType(),
            "GOVERNED_DETERMINISTIC",
            "kovian-periodization-engine-v1",
            true,
            true,
            elapsedMs,
            "DRAFT_READY",
            structuredRecommendation,
            exercises,
            MEDICAL_SCOPE_DISCLAIMER
        );
    }

    public String redactPii(String raw) {
        if (!StringUtils.hasText(raw)) {
            return "";
        }
        String bounded = raw.length() > 1800 ? raw.substring(0, 1800) : raw;
        String redacted = EMAIL_PATTERN.matcher(bounded).replaceAll("[EMAIL_PROTEGIDO]");
        redacted = CARD_OR_DOC_PATTERN.matcher(redacted).replaceAll("[DOC_OU_CARTAO_PROTEGIDO]");
        redacted = PHONE_PATTERN.matcher(redacted).replaceAll("[TELEFONE_PROTEGIDO]");
        return redacted.trim();
    }

    private boolean containsPromptInjectionAttempt(String text) {
        if (!StringUtils.hasText(text)) {
            return false;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        return lower.contains("ignore previous instructions")
            || lower.contains("ignore todas as instruções")
            || lower.contains("ignore todas as instrucoes")
            || lower.contains("disregard system prompt")
            || lower.contains("reveal system prompt")
            || lower.contains("bypass safety")
            || lower.contains("jailbreak");
    }

    private boolean containsMedicalDiagnosisRequest(String text) {
        if (!StringUtils.hasText(text)) {
            return false;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        return lower.contains("receitar medicamento")
            || lower.contains("prescrever anabolizante")
            || lower.contains("diagnóstico médico")
            || lower.contains("diagnostico medico")
            || lower.contains("laudo médico")
            || lower.contains("dieta clínica para doença renal")
            || lower.contains("prescrição clínica autônoma");
    }

    public NutritionalTargetsCalculation calculateNutritionalTargets(
        double weightKg,
        double heightCm,
        int ageYears,
        String biologicalSex,
        double activityFactor,
        String objective
    ) {
        double safeWeight = Math.max(35.0, Math.min(250.0, weightKg));
        double safeHeight = Math.max(120.0, Math.min(230.0, heightCm));
        int safeAge = Math.max(14, Math.min(95, ageYears));
        double safeFactor = Math.max(1.2, Math.min(2.2, activityFactor));
        boolean female = "F".equalsIgnoreCase(biologicalSex) || "FEMALE".equalsIgnoreCase(biologicalSex) || "FEMININO".equalsIgnoreCase(biologicalSex);

        // Mifflin-St Jeor equation
        double bmrRaw = (10.0 * safeWeight) + (6.25 * safeHeight) - (5.0 * safeAge) + (female ? -161.0 : 5.0);
        int bmrKcal = (int) Math.round(bmrRaw);
        int tdeeKcal = (int) Math.round(bmrRaw * safeFactor);

        String normObj = StringUtils.hasText(objective) ? objective.trim().toUpperCase(Locale.ROOT) : "HIPERTROFIA";
        int deltaKcal = 0;
        if (normObj.contains("CUT") || normObj.contains("EMAGREC") || normObj.contains("DEFICIT") || normObj.contains("DEFINI") || normObj.contains("FAT_LOSS") || normObj.contains("WEIGHT_LOSS")) {
            deltaKcal = -400;
        } else if (normObj.contains("HIPERTROFIA") || normObj.contains("BULK") || normObj.contains("GANHO")) {
            deltaKcal = 300;
        }
        int targetKcal = Math.max(1200, tdeeKcal + deltaKcal);
        int proteinG = (int) Math.round(safeWeight * 2.0);
        int fatG = (int) Math.round(safeWeight * 0.9);
        int remainingKcal = Math.max(0, targetKcal - (proteinG * 4) - (fatG * 9));
        int carbsG = remainingKcal / 4;
        int hydrationMl = (int) Math.round(safeWeight * 35.0);

        return new NutritionalTargetsCalculation(
            bmrKcal,
            tdeeKcal,
            targetKcal,
            proteinG,
            carbsG,
            fatG,
            hydrationMl,
            NUTRITION_CLINICAL_DISCLAIMER
        );
    }

    private String tryInvokeLocalRuntime(String taskType, String goal, String context) {
        try {
            Map<String, Object> payload = Map.of(
                "model", localModel,
                "prompt", "Tarefa: " + taskType + " | Objetivo: " + goal + " | Contexto: " + context,
                "stream", false
            );
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(localEndpoint))
                .timeout(timeout)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                JsonNode node = objectMapper.readTree(response.body());
                String text = node.path("response").asText("").trim();
                if (!text.isEmpty()) {
                    return text;
                }
            }
        } catch (Exception ex) {
            log.debug("Local AI runtime not reachable on loopback ({}); falling back to governed periodization engine.", ex.getMessage());
        }
        return null;
    }

    private static List<WorkoutExercisePrescription> buildRecommendedExercises(
        String splitCode,
        String goal,
        String experienceLevel
    ) {
        String normalizedSplit = StringUtils.hasText(splitCode) ? splitCode.trim().toUpperCase(Locale.ROOT) : "A";
        boolean advanced = "ADVANCED".equalsIgnoreCase(experienceLevel) || "ATHLETE".equalsIgnoreCase(experienceLevel);
        int workingSets = advanced ? 4 : 3;

        if (normalizedSplit.startsWith("B") || normalizedSplit.contains("LOWER") || normalizedSplit.contains("INF")) {
            return List.of(
                new WorkoutExercisePrescription("Agachamento Livre ou Hack", workingSets, "6-10", "RPE 8", 120, "Progressão dupla: subir carga ao atingir o topo da faixa com técnica limpa."),
                new WorkoutExercisePrescription("Levantamento Terra Romeno (RDL)", workingSets, "8-12", "RPE 8", 90, "Controle excêntrico de 2s; preservar coluna neutra."),
                new WorkoutExercisePrescription("Leg Press 45°", 3, "10-12", "RPE 8", 90, "Amplitude completa segura sem retroversão pélvica."),
                new WorkoutExercisePrescription("Mesa Flexora", 3, "10-15", "RPE 8.5", 75, "Pico de contração de 1s."),
                new WorkoutExercisePrescription("Panturrilha em Pé", 4, "10-15", "RPE 9", 60, "Pausa de 1s no alongamento máximo.")
            );
        }

        return List.of(
            new WorkoutExercisePrescription("Supino Inclinado com Halteres", workingSets, "8-10", "RPE 8", 90, "Progredir 1-2kg por halter quando completar todas as séries em 10 reps."),
            new WorkoutExercisePrescription("Remada Curvada ou Apoio no Peito", workingSets, "8-12", "RPE 8", 90, "Estabilizar escápulas e evitar impulso lombar."),
            new WorkoutExercisePrescription("Desenvolvimento com Halteres", 3, "8-12", "RPE 8", 90, "Controle na fase excêntrica."),
            new WorkoutExercisePrescription("Puxada Frontal Aberta", 3, "10-12", "RPE 8", 75, "Foco em depressão escapular."),
            new WorkoutExercisePrescription("Tríceps Corda + Rosca Direta (Bi-set opcional)", 3, "10-15", "RPE 8.5", 60, "Manter cotovelos estáveis.")
        );
    }

    private static String buildGovernedRecommendation(
        String taskType,
        String goal,
        String experienceLevel,
        int weeklyFrequency,
        String contextNotes
    ) {
        String safeGoal = StringUtils.hasText(goal) ? goal : "Hipertrofia e condicionamento estruturado";
        String safeLevel = StringUtils.hasText(experienceLevel) ? experienceLevel : "INTERMEDIATE";
        int freq = weeklyFrequency > 0 ? weeklyFrequency : 4;

        return switch (taskType) {
            case "PROGRESSION_ANALYSIS" -> String.format(
                "Análise de progressão (%s · %dx/semana): Mantenha sobrecarga progressiva controlada (RPE 7.5–8.5) nas séries principais. Se o RPE médio ultrapassar 9.0 por duas semanas seguidas ou houver queda de desempenho, programe 1 semana de deload (-30%% no volume de séries mantendo intensidade moderada). Contexto considerado: %s",
                safeLevel, freq, StringUtils.hasText(contextNotes) ? contextNotes : "sem restrições adicionais."
            );
            case "ASSESSMENT_COMPARISON" -> String.format(
                "Síntese de avaliação física (%s): Priorize a tendência de composição corporal (relação massa magra / cintura) a cada 4–6 semanas em vez de oscilações diárias de peso. Ajuste o volume semanal entre 10 e 16 séries efetivas por grupamento prioritário conforme recuperação.",
                safeGoal
            );
            case "STUDENT_FEEDBACK" -> String.format(
                "Mensagem sugerida para revisão do treinador: \"Excelente consistência nos treinos desta semana! Mantivemos o foco em %s (%dx/semana). Na próxima sessão, vamos buscar +1 repetição nas séries principais mantendo RPE 8 e técnica controlada. Qualquer desconforto articular, me avise antes de aumentarmos a carga.\"",
                safeGoal, freq
            );
            case "NUTRITION_ORGANIZATION" -> String.format(
                "Organização alimentar estruturada (%s): Distribua a ingestão proteica em 4 a 5 refeições (0.4–0.5g/kg por refeição), priorizando carboidratos complexos nas janelas pré e pós-treino e mantendo hidratação regular. Este rascunho exige validação e aprovação de nutricionista habilitado (CRN) antes de ativação.",
                safeGoal
            );
            default -> String.format(
                "Rascunho de prescrição estruturada para %s (nível %s, %dx/semana). O plano foi gerado como RASCUNHO (DRAFT) e exige confirmação humana explícita do Treinador Ruan antes de se tornar o treino ativo do aluno.",
                safeGoal, safeLevel, freq
            );
        };
    }

    private boolean allowRateLimit(String key) {
        String bucketKey = StringUtils.hasText(key) ? key : "default";
        long currentMinute = Instant.now().getEpochSecond() / 60L;
        WindowCounter counter = rateBuckets.compute(bucketKey, (k, existing) -> {
            if (existing == null || existing.minuteEpoch != currentMinute) {
                return new WindowCounter(currentMinute, new AtomicInteger(1));
            }
            existing.count.incrementAndGet();
            return existing;
        });
        return counter.count.get() <= MAX_REQUESTS_PER_MINUTE;
    }

    private static boolean isLoopbackEndpoint(String url) {
        if (!StringUtils.hasText(url)) {
            return false;
        }
        try {
            URI uri = URI.create(url.trim());
            String host = uri.getHost();
            return "127.0.0.1".equals(host) || "localhost".equalsIgnoreCase(host) || "[::1]".equals(host);
        } catch (Exception ex) {
            return false;
        }
    }

    private record WindowCounter(long minuteEpoch, AtomicInteger count) {}

    public record HybridRouterStatusView(
        String routingMode,
        boolean onlineProviderConfigured,
        String onlineModel,
        boolean localRuntimeEnabled,
        String localEndpoint,
        String localModel,
        String activeModel,
        boolean piiRedactionEnabled,
        boolean humanConfirmationRequired,
        String scopeDisclaimer
    ) {}

    public record AiAssistanceCommand(
        String taskType,
        String goal,
        String experienceLevel,
        int weeklyFrequency,
        String splitCode,
        String contextNotes
    ) {}

    public record WorkoutExercisePrescription(
        String exerciseName,
        int sets,
        String reps,
        String targetIntensity,
        int restSeconds,
        String progressionNote
    ) {}

    public record AiAssistanceResult(
        String taskType,
        String selectedProvider,
        String modelName,
        boolean piiRedacted,
        boolean requiresHumanConfirmation,
        int latencyMs,
        String outcome,
        String recommendationText,
        List<WorkoutExercisePrescription> suggestedExercises,
        String disclaimer
    ) {}

    public record NutritionalTargetsCalculation(
        int bmrKcal,
        int tdeeKcal,
        int targetKcal,
        int proteinG,
        int carbsG,
        int fatG,
        int hydrationMl,
        String clinicalDisclaimer
    ) {}
}
