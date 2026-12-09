package com.dev.quikkkk.modules.ai.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component
public class OpenAIProviderClient implements AIProviderClient {
    private final RestClient restClient;
    private final String baseUrl;
    private final String apiKey;

    public OpenAIProviderClient(
            @Value("${OPENAI_BASE_URL:https://api.openai.com/v1}") String baseUrl,
            @Value("${OPENAI_API_KEY:}") String apiKey) {
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.restClient = RestClient.builder().build();
    }

    @Override
    @SuppressWarnings("rawtypes")
    public String generate(String prompt, String model) {
        Map response = restClient.post()
                .uri(baseUrl + "/responses")
                .header("Authorization", "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "model", model,
                        "input", List.of(Map.of("role", "user", "content", prompt)),
                        "max_output_tokens", 700
                ))
                .retrieve()
                .body(Map.class);
        return extractOutputText(response);
    }

    @SuppressWarnings("rawtypes")
    private String extractOutputText(Map response) {
        if (response == null) return null;
        Object outputText = response.get("output_text");
        if (outputText instanceof String text) return text;
        Object output = response.get("output");
        if (!(output instanceof List<?> items)) return null;
        StringBuilder result = new StringBuilder();
        for (Object item : items) {
            if (!(item instanceof Map<?, ?> map)) continue;
            Object content = map.get("content");
            if (!(content instanceof List<?> parts)) continue;
            for (Object part : parts) {
                if (part instanceof Map<?, ?> partMap) {
                    Object text = partMap.get("text");
                    if (text != null) result.append(text).append('\n');
                }
            }
        }
        return result.toString();
    }
}
