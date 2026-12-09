package com.kovian.api.whatsapp;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/** Disabled-by-default transport adapter for Evolution API v2. */
@Service
public class EvolutionApiClient {
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(15);
    private static final Set<String> VALID_BRAZILIAN_AREA_CODES = Set.of(
        "11", "12", "13", "14", "15", "16", "17", "18", "19",
        "21", "22", "24", "27", "28",
        "31", "32", "33", "34", "35", "37", "38",
        "41", "42", "43", "44", "45", "46", "47", "48", "49",
        "51", "53", "54", "55",
        "61", "62", "63", "64", "65", "66", "67", "68", "69",
        "71", "73", "74", "75", "77", "79",
        "81", "82", "83", "84", "85", "86", "87", "88", "89",
        "91", "92", "93", "94", "95", "96", "97", "98", "99"
    );

    private final RestClient client;
    private final String baseUrl, apiKey, instance;
    private final boolean enabled;

    public EvolutionApiClient(RestClient.Builder builder,
            @Value("${kovian.whatsapp.evolution.base-url:}") String baseUrl,
            @Value("${kovian.whatsapp.evolution.api-key:}") String apiKey,
            @Value("${kovian.whatsapp.evolution.instance:}") String instance,
            @Value("${kovian.whatsapp.evolution.enabled:false}") boolean enabled) {
        this.baseUrl = baseUrl == null ? "" : baseUrl.trim().replaceAll("/+$", "");
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.instance = instance == null ? "" : instance.trim();
        this.enabled = enabled;
        validateConfiguration();

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(READ_TIMEOUT);

        this.client = builder.requestFactory(requestFactory)
                .baseUrl(this.baseUrl.isBlank() ? "http://localhost" : this.baseUrl)
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .build();
    }
    public boolean isConfigured() { return enabled && !baseUrl.isBlank() && !apiKey.isBlank() && !instance.isBlank(); }
    public SendResult sendText(String phone, String message) {
        if (!isConfigured()) throw new IllegalStateException("Evolution API is disabled or not fully configured.");
        String number = normalizeBrazilianPhone(phone);
        if (message == null || message.isBlank() || message.length() > 4096) throw new IllegalArgumentException("Message must contain 1 to 4096 characters.");
        try {
            Map<?, ?> response = client.post().uri("/message/sendText/{instance}", instance).header("apikey", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("number", number, "text", message))
                    .retrieve()
                    .onStatus(HttpStatusCode::is3xxRedirection, (request, providerResponse) -> {
                        throw new EvolutionDeliveryException("Evolution API redirect was rejected.", null);
                    })
                    .body(Map.class);
            return new SendResult(true, response == null ? Map.of() : response);
        } catch (RestClientResponseException ex) {
            throw new EvolutionDeliveryException("Evolution API rejected the message (HTTP " + ex.getStatusCode().value() + ").", ex);
        } catch (RestClientException ex) { throw new EvolutionDeliveryException("Evolution API could not be reached.", ex); }
    }
    private void validateConfiguration() {
        if (!enabled) return;
        if (baseUrl.isBlank() || apiKey.isBlank() || instance.isBlank()) {
            throw new IllegalStateException("Evolution API enabled but base-url, api-key, or instance is missing.");
        }
        if (apiKey.length() > 512 || apiKey.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalStateException("Evolution API key must be a bounded single-line value.");
        }
        if (!instance.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,63}")) {
            throw new IllegalStateException("Evolution API instance must contain only 1 to 64 safe identifier characters.");
        }
        URI uri;
        try { uri = URI.create(baseUrl); } catch (IllegalArgumentException ex) { throw new IllegalStateException("Evolution API base-url is invalid.", ex); }
        boolean localHttp = "http".equalsIgnoreCase(uri.getScheme()) && ("localhost".equalsIgnoreCase(uri.getHost()) || "127.0.0.1".equals(uri.getHost()));
        if (!"https".equalsIgnoreCase(uri.getScheme()) && !localHttp) throw new IllegalStateException("Evolution API must use HTTPS except for localhost development.");
        if (uri.getHost() == null || uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null) throw new IllegalStateException("Evolution API base-url must not contain credentials, query, or fragment.");
    }
    static String normalizeBrazilianPhone(String input) {
        if (input == null) {
            throw new IllegalArgumentException("WhatsApp phone number is required.");
        }

        String digits = input.replaceAll("[^0-9]", "");
        if (digits.startsWith("00")) {
            digits = digits.substring(2);
        }
        if (digits.length() == 10 || digits.length() == 11) {
            digits = "55" + digits;
        }

        if (!digits.startsWith("55") || digits.length() != 13) {
            throw new IllegalArgumentException("WhatsApp requires a Brazilian mobile number in E.164 format.");
        }

        String areaCode = digits.substring(2, 4);
        String subscriber = digits.substring(4);
        if (!VALID_BRAZILIAN_AREA_CODES.contains(areaCode) || !subscriber.matches("9[0-9]{8}")) {
            throw new IllegalArgumentException("WhatsApp phone must contain a valid Brazilian DDD and a 9-digit mobile subscriber number.");
        }
        return digits;
    }
    public record SendResult(boolean acceptedByProvider, Map<?, ?> providerResponse) {}
    public static final class EvolutionDeliveryException extends RuntimeException {
        public EvolutionDeliveryException(String message, Throwable cause) { super(message, cause); }
    }
}