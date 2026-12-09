package com.dev.quikkkk.modules.expansion.service;

import com.dev.quikkkk.core.security.UserPrincipal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Component
public class OpenFgaAuthorizationClient {
    private final RestClient client;
    private final boolean enabled;
    private final String storeId;
    private final String modelId;
    private final String token;

    public OpenFgaAuthorizationClient(
            @Value("${app.authorization.provider:database}") String provider,
            @Value("${app.authorization.openfga.base-url:}") String baseUrl,
            @Value("${app.authorization.openfga.store-id:}") String storeId,
            @Value("${app.authorization.openfga.model-id:}") String modelId,
            @Value("${app.authorization.openfga.api-token:}") String token) {
        this.enabled = "openfga".equalsIgnoreCase(provider);
        if (enabled && (baseUrl.isBlank() || storeId.isBlank() || modelId.isBlank() || token.isBlank())) {
            throw new IllegalStateException("OpenFGA is selected but base URL, store, model and API token are not configured.");
        }
        this.storeId = storeId;
        this.modelId = modelId;
        this.token = token;
        this.client = RestClient.builder().baseUrl(baseUrl.replaceAll("/+$", "")).build();
    }

    public boolean enabled() {
        return enabled;
    }

    public Optional<Boolean> checkBusinessUnitAccess(UserPrincipal principal, String businessUnitId) {
        if (!enabled) return Optional.empty();

        Map<String, Object> tuple = Map.of(
                "user", "user:" + principal.id(),
                "relation", "member",
                "object", "business_unit:" + businessUnitId);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("authorization_model_id", modelId);
        body.put("tuple_key", tuple);

        Map<?, ?> response = client.post()
                .uri("/stores/{storeId}/check", storeId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);

        if (response == null || !(response.get("allowed") instanceof Boolean allowed)) {
            throw new IllegalStateException("OpenFGA returned an invalid authorization response.");
        }
        return Optional.of(allowed);
    }
}
