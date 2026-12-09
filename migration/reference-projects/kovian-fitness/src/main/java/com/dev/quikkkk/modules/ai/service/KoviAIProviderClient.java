package com.dev.quikkkk.modules.ai.service;

import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.ai.security.KoviDomainIdentitySigner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
@Primary
public class KoviAIProviderClient implements AIProviderClient {
    private final RestClient restClient;
    private final String baseUrl;
    private final String internalApiKey;
    private final String workspaceId;
    private final boolean enabled;
    private final KoviDomainIdentitySigner identitySigner;

    public KoviAIProviderClient(
            @Value("${app.kovi.ai-base-url:http://localhost:3000}") String baseUrl,
            @Value("${app.kovi.ai-internal-api-key:}") String internalApiKey,
            @Value("${app.kovi.ai-workspace-id:}") String workspaceId,
            @Value("${app.kovi.ai-enabled:${AI_ENABLED:false}}") boolean enabled,
            @Value("${app.kovi.domain-federation-secret:}") String federationSecret,
            @Value("${app.kovi.domain-identity-ttl-seconds:60}") long identityTtlSeconds) {
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.internalApiKey = internalApiKey;
        this.workspaceId = workspaceId;
        this.enabled = enabled;
        if (enabled && federationSecret.isBlank()) throw new IllegalStateException("KOVI domain federation secret is mandatory when KOVI AI is enabled.");
        if (enabled && federationSecret.length() < 32) throw new IllegalStateException("KOVI domain federation secret must contain at least 32 characters.");
        if (enabled && internalApiKey.isBlank()) throw new IllegalStateException("KOVI internal API key is mandatory when KOVI AI is enabled.");
        this.identitySigner = federationSecret.isBlank() ? null : new KoviDomainIdentitySigner(federationSecret,identityTtlSeconds);
        this.restClient = RestClient.builder().build();
    }

    @Override
    public String generate(String prompt, String model) {
        return generate(prompt, model, "generic_generation");
    }

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public String generate(String prompt, String model, String capability) {
        if (!enabled) throw new IllegalStateException("KOVI AI is disabled.");
        if (internalApiKey.isBlank() || workspaceId.isBlank()) throw new IllegalStateException("KOVI AI gateway is not configured.");
        String userId = SecurityUtils.getCurrentUserId();
        String conversationId = UUID.randomUUID().toString();
        Map<String,Object> request = new java.util.LinkedHashMap<>();
        request.put("workspaceId", workspaceId); request.put("conversationId", conversationId); request.put("userId", userId);
        request.put("messages", List.of(Map.of("role", "user", "content", prompt)));
        request.put("context", Map.of("domain", "fitness", "capability", capability,"data", Map.of("requestedModel", model)));
        if (identitySigner != null) request.put("domainIdentity", identitySigner.issue(workspaceId,userId));
        Map response = restClient.post().uri(baseUrl + "/v1/gateway/invoke").header("X-KOVI-INTERNAL-KEY", internalApiKey)
                .contentType(MediaType.APPLICATION_JSON).body(request).retrieve().body(Map.class);
        if (response == null || !(response.get("data") instanceof Map<?, ?> data)) throw new IllegalStateException("KOVI gateway returned an invalid response.");
        Object content = data.get("content");
        if (!(content instanceof String text) || text.isBlank()) throw new IllegalStateException("KOVI gateway returned an empty response.");
        return text.trim();
    }
}
