package com.kovian.api.kovi;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Server-side decoupled integration with Google Generative Language API (Gemini).
 *
 * All credentials remain strictly on the backend. This service enforces input bounds,
 * sanitizes potential payment data, handles provider unavailability gracefully,
 * and yields structured drafts requiring human approval.
 */
@Service
public class GeminiService {
    private static final Logger log = LoggerFactory.getLogger(GeminiService.class);
    private static final String GEMINI_API_BASE = "https://generativelanguage.googleapis.com/v1beta/models/";
    private static final Pattern CARD_NUMBER_PATTERN = Pattern.compile("\\b(?:\\d[ -]*?){13,16}\\b");
    private static final int MAX_PROMPT_LENGTH = 2000;

    private final String apiKey;
    private final String model;
    private final boolean enabled;
    private final Duration timeout;
    private final ObjectMapper mapper;
    private final HttpClient httpClient;

    @org.springframework.beans.factory.annotation.Autowired
    public GeminiService(
            @Value("${kovian.gemini.api-key:}") String apiKey,
            @Value("${kovian.gemini.model:gemini-3.8-flash}") String model,
            @Value("${kovian.gemini.enabled:false}") boolean enabled,
            @Value("${kovian.gemini.timeout-ms:5000}") long timeoutMs,
            ObjectMapper mapper
    ) {
        this(apiKey, model, enabled, timeoutMs, mapper, HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(Math.max(1000, timeoutMs)))
                .build());
    }

    public GeminiService(
            String apiKey,
            String model,
            boolean enabled,
            long timeoutMs,
            ObjectMapper mapper,
            HttpClient httpClient
    ) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = (model == null || model.isBlank()) ? "gemini-3.8-flash" : model.trim();
        this.enabled = enabled;
        this.timeout = Duration.ofMillis(Math.max(1000, timeoutMs));
        this.mapper = mapper;
        this.httpClient = httpClient;
    }

    public boolean isConfigured() {
        return enabled && !apiKey.isBlank();
    }

    public String getModel() {
        return model;
    }

    /**
     * Extracts customer registration intent and parameters from natural language input.
     */
    public GeminiExtractionResult extractCustomerIntent(String rawPrompt) {
        if (!isConfigured()) {
            log.info("Gemini AI extraction skipped: provider is unconfigured or disabled.");
            return GeminiExtractionResult.unconfigured("Google AI Studio (Gemini) integration is not configured or disabled.");
        }

        if (rawPrompt == null || rawPrompt.isBlank()) {
            return GeminiExtractionResult.failed("Input prompt cannot be empty.");
        }

        String sanitizedPrompt = sanitizePrompt(rawPrompt);

        String systemInstruction = """
            Você é o assistente KOVI para negócios de serviços.
            Sua tarefa é analisar o texto do usuário e extrair os dados de cadastro de um cliente.
            Responda EXCLUSIVAMENTE em formato JSON com as chaves:
            - "fullName": string com o nome completo identificado (obrigatório, não nulo)
            - "email": string com o e-mail identificado ou null se não houver
            - "phone": string com o telefone identificado ou null se não houver
            - "notes": string com observações relevantes ou interesse do cliente, ou null se não houver
            Se o nome não puder ser identificado, preencha "fullName" com "Cliente sem nome identificado".
            """;

        String requestPayload;
        try {
            Map<String, Object> body = Map.of(
                    "contents", java.util.List.of(
                            Map.of("parts", java.util.List.of(
                                    Map.of("text", systemInstruction + "\n\nTexto do usuário: " + sanitizedPrompt)
                            ))
                    ),
                    "generationConfig", Map.of(
                            "temperature", 0.1,
                            "maxOutputTokens", 500,
                            "responseMimeType", "application/json"
                    )
            );
            requestPayload = mapper.writeValueAsString(body);
        } catch (Exception e) {
            log.error("Failed to serialize Gemini request payload", e);
            return GeminiExtractionResult.failed("Failed to prepare request for Gemini AI.");
        }

        URI requestUri = URI.create(GEMINI_API_BASE + model + ":generateContent");
        HttpRequest request = HttpRequest.newBuilder()
                .uri(requestUri)
                .timeout(timeout)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .header("x-goog-api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(requestPayload))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            int statusCode = response.statusCode();

            if (statusCode == 200) {
                return parseGeminiResponse(response.body());
            } else if (statusCode == 429) {
                log.warn("Gemini API rate limit exceeded (HTTP 429).");
                return GeminiExtractionResult.rateLimited("Limite de requisições do Gemini atingido. Tente novamente em instantes.");
            } else {
                log.warn("Gemini API returned unexpected status HTTP {}", statusCode);
                return GeminiExtractionResult.failed("Google Generative Language API retornou status " + statusCode + ".");
            }
        } catch (IOException e) {
            log.warn("Network error communicating with Gemini API: {}", e.getMessage());
            return GeminiExtractionResult.failed("Falha de rede ao contatar a API do Gemini. Verifique a conectividade.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return GeminiExtractionResult.failed("Operação interrompida durante consulta ao Gemini.");
        }
    }

    /**
     * Sanitizes input to avoid leaking payment details and bounds prompt size.
     */
    String sanitizePrompt(String input) {
        String bounded = input.length() > MAX_PROMPT_LENGTH ? input.substring(0, MAX_PROMPT_LENGTH) : input;
        return CARD_NUMBER_PATTERN.matcher(bounded).replaceAll("[DADO_SENSIVEL_REMOVIDO]");
    }

    private GeminiExtractionResult parseGeminiResponse(String responseBody) {
        try {
            JsonNode root = mapper.readTree(responseBody);
            JsonNode candidates = root.path("candidates");
            if (!candidates.isArray() || candidates.isEmpty()) {
                return GeminiExtractionResult.failed("Resposta do Gemini não contém candidatos válidos.");
            }

            JsonNode textNode = candidates.get(0).path("content").path("parts").get(0).path("text");
            if (textNode.isMissingNode() || textNode.asText().isBlank()) {
                return GeminiExtractionResult.failed("Resposta do Gemini vazia.");
            }

            String contentJson = textNode.asText().trim();
            JsonNode parsed = mapper.readTree(contentJson);

            String fullName = parsed.path("fullName").asText("").trim();
            if (fullName.isBlank()) {
                fullName = "Cliente identificado por IA";
            }
            String email = parsed.hasNonNull("email") ? parsed.path("email").asText().trim() : null;
            if (email != null && email.isBlank()) email = null;

            String phone = parsed.hasNonNull("phone") ? parsed.path("phone").asText().trim() : null;
            if (phone != null && phone.isBlank()) phone = null;

            String notes = parsed.hasNonNull("notes") ? parsed.path("notes").asText().trim() : null;
            if (notes != null && notes.isBlank()) notes = null;

            GeminiExtractionResult.CustomerDraft draft = new GeminiExtractionResult.CustomerDraft(
                    fullName, email, phone, notes
            );
            return GeminiExtractionResult.success(draft, contentJson);
        } catch (Exception e) {
            log.error("Failed to parse Gemini response JSON: {}", e.getMessage());
            return GeminiExtractionResult.failed("Não foi possível decodificar os dados retornados pelo Gemini.");
        }
    }
}
