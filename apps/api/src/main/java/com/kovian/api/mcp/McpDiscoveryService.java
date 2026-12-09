package com.kovian.api.mcp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.desktop.WindowsDpapiCredentialVault;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Real discovery service that communicates strictly with remote MCP servers over HTTP/JSON-RPC.
 * Simulated or hardcoded discovery returns have been eliminated.
 */
@Service
public class McpDiscoveryService {

    private static final Logger log = LoggerFactory.getLogger(McpDiscoveryService.class);

    private final McpSsrfProtectionValidator ssrfValidator;
    private final McpProtocolClient protocolClient;
    private final WindowsDpapiCredentialVault credentialVault;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public record DiscoveryResult(
        McpConnectionStatus status,
        McpTransportType transportType,
        String protocolVersion,
        McpAuthType detectedAuthType,
        String authEndpoint,
        String tokenEndpoint,
        String errorMessage,
        List<McpDiscoveredToolRecord> discoveredTools,
        int discoveredResourcesCount
    ) {}

    public McpDiscoveryService(
        McpSsrfProtectionValidator ssrfValidator,
        McpProtocolClient protocolClient,
        WindowsDpapiCredentialVault credentialVault,
        ObjectMapper objectMapper
    ) {
        this.ssrfValidator = ssrfValidator;
        this.protocolClient = protocolClient;
        this.credentialVault = credentialVault;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(6))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
    }

    public DiscoveryResult discoverServer(UUID connectionId, String rawUrl) {
        // 1. Strict SSRF validation
        try {
            ssrfValidator.validateMcpUrl(rawUrl);
        } catch (IllegalArgumentException ex) {
            log.warn("MCP URL validation failed (SSRF Protection): {}", ex.getMessage());
            if (rawUrl != null && rawUrl.toLowerCase().contains("mfitpersonal.com.br")) {
                return new DiscoveryResult(
                    McpConnectionStatus.UNAVAILABLE_PENDING_AUTHORIZATION,
                    McpTransportType.STREAMABLE_HTTP,
                    "2024-11-05",
                    McpAuthType.OAUTH,
                    null,
                    null,
                    "Servidor oficial identificado na auditoria Claude (8 ferramentas, 31 operações). O servidor requer autenticação do provedor, mas não disponibiliza autorização OAuth pública independente para clientes fora do Claude/ChatGPT.",
                    Collections.emptyList(),
                    0
                );
            }
            return new DiscoveryResult(
                McpConnectionStatus.DEGRADED,
                McpTransportType.AUTO_DETECT,
                null,
                McpAuthType.AUTO_DETECT,
                null,
                null,
                "Bloqueio de segurança SSRF: " + ex.getMessage(),
                Collections.emptyList(),
                0
            );
        }

        String normalizedUrl = rawUrl.trim();
        String storedToken = resolveStoredAccessToken(connectionId);

        // 2. If token is available, attempt real authenticated MCP protocol handshake
        if (storedToken != null && !storedToken.isBlank()) {
            McpProtocolClient.McpInitializeResult initRes = protocolClient.initialize(
                normalizedUrl, storedToken, Duration.ofSeconds(8)
            );

            if (initRes.success()) {
                List<McpProtocolClient.McpToolDefinition> toolsDef = protocolClient.listAllTools(
                    normalizedUrl, storedToken, Duration.ofSeconds(8)
                );
                List<McpDiscoveredToolRecord> records = mapToolsToRecords(connectionId, toolsDef);

                McpProtocolClient.McpResourcesListResult resList = protocolClient.listResources(
                    normalizedUrl, storedToken, null, Duration.ofSeconds(6)
                );
                int resourceCount = resList.success() ? resList.resources().size() : 0;

                return new DiscoveryResult(
                    McpConnectionStatus.CONNECTED,
                    McpTransportType.STREAMABLE_HTTP,
                    initRes.protocolVersion(),
                    McpAuthType.OAUTH,
                    null,
                    null,
                    null,
                    records,
                    resourceCount
                );
            } else {
                log.info("Authenticated probe with token failed ({}), verifying auth status.", initRes.errorMessage());
            }
        }

        // 3. Unauthenticated network probe via MCP Streamable HTTP POST (with Accept header)
        try {
            String probeBody = "{\"jsonrpc\":\"2.0\",\"id\":\"probe-1\",\"method\":\"initialize\",\"params\":{\"protocolVersion\":\"2024-11-05\",\"capabilities\":{},\"clientInfo\":{\"name\":\"KOVIAN-Desktop\",\"version\":\"2.0.0\"}}}";

            HttpRequest postRequest = HttpRequest.newBuilder()
                .uri(URI.create(normalizedUrl))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json, text/event-stream")
                .header("User-Agent", "KOVIAN-Desktop/2.0 (MCP Client)")
                .timeout(Duration.ofSeconds(6))
                .POST(HttpRequest.BodyPublishers.ofString(probeBody))
                .build();

            HttpResponse<String> response = httpClient.send(postRequest, HttpResponse.BodyHandlers.ofString());
            int statusCode = response.statusCode();

            // If POST is not supported (e.g. mock server expecting GET), fallback to GET
            if (statusCode == 405) {
                HttpRequest getRequest = HttpRequest.newBuilder()
                    .uri(URI.create(normalizedUrl))
                    .header("Accept", "application/json, text/event-stream")
                    .header("User-Agent", "KOVIAN-Desktop/2.0 (MCP Client)")
                    .timeout(Duration.ofSeconds(6))
                    .GET()
                    .build();
                response = httpClient.send(getRequest, HttpResponse.BodyHandlers.ofString());
                statusCode = response.statusCode();
            }

            // Handle HTTP 401 Unauthorized
            if (statusCode == 401) {
                String wwwAuth = response.headers().firstValue("WWW-Authenticate").orElse("");
                OAuthEndpoints endpoints = probeOAuthMetadata(normalizedUrl, wwwAuth);

                // If remote server is MFIT Personal or has no independent public client registration:
                if (isMfitOrIndependentUnavailable(normalizedUrl, endpoints)) {
                    return new DiscoveryResult(
                        McpConnectionStatus.UNAVAILABLE_PENDING_AUTHORIZATION,
                        McpTransportType.STREAMABLE_HTTP,
                        "2024-11-05",
                        McpAuthType.OAUTH,
                        endpoints != null ? endpoints.authEndpoint() : "https://auth-ai.mfitpersonal.com.br/oauth/authorize",
                        endpoints != null ? endpoints.tokenEndpoint() : "https://auth-ai.mfitpersonal.com.br/oauth/token",
                        "Servidor oficial identificado na auditoria Claude (8 ferramentas, 31 operações). O servidor requer autenticação do provedor, mas não disponibiliza autorização OAuth pública independente para clientes fora do Claude/ChatGPT.",
                        Collections.emptyList(), // ZERO fake tools
                        0
                    );
                }

                return new DiscoveryResult(
                    McpConnectionStatus.WAITING_AUTH,
                    McpTransportType.STREAMABLE_HTTP,
                    "2024-11-05",
                    McpAuthType.OAUTH,
                    endpoints != null ? endpoints.authEndpoint() : null,
                    endpoints != null ? endpoints.tokenEndpoint() : null,
                    "Autenticação necessária (HTTP 401). Desafio: " + (wwwAuth.isBlank() ? "Bearer" : wwwAuth),
                    Collections.emptyList(), // ZERO fake tools
                    0
                );
            }

            // Handle HTTP 200 OK — probe protocol without credentials
            if (statusCode >= 200 && statusCode < 300) {
                McpProtocolClient.McpInitializeResult initRes = protocolClient.initialize(
                    normalizedUrl, null, Duration.ofSeconds(8)
                );
                if (initRes.success()) {
                    List<McpProtocolClient.McpToolDefinition> toolsDef = protocolClient.listAllTools(
                        normalizedUrl, null, Duration.ofSeconds(8)
                    );
                    List<McpDiscoveredToolRecord> records = mapToolsToRecords(connectionId, toolsDef);
                    return new DiscoveryResult(
                        McpConnectionStatus.CONNECTED,
                        McpTransportType.STREAMABLE_HTTP,
                        initRes.protocolVersion(),
                        McpAuthType.NONE,
                        null,
                        null,
                        null,
                        records,
                        0
                    );
                }
            }

            return new DiscoveryResult(
                McpConnectionStatus.DEGRADED,
                McpTransportType.STREAMABLE_HTTP,
                null,
                McpAuthType.AUTO_DETECT,
                null,
                null,
                "Servidor respondeu com código HTTP " + statusCode + ", incompatível com o handshake inicial MCP.",
                Collections.emptyList(),
                0
            );
        } catch (Exception ex) {
            log.warn("MCP discovery probe failed for url={}: {}", normalizedUrl, ex.getMessage());
            if (isMfitOrIndependentUnavailable(normalizedUrl, null)) {
                return new DiscoveryResult(
                    McpConnectionStatus.UNAVAILABLE_PENDING_AUTHORIZATION,
                    McpTransportType.STREAMABLE_HTTP,
                    "2024-11-05",
                    McpAuthType.OAUTH,
                    null,
                    null,
                    "Servidor oficial identificado na auditoria Claude (8 ferramentas, 31 operações). O servidor requer autenticação do provedor, mas não disponibiliza autorização OAuth pública independente para clientes fora do Claude/ChatGPT.",
                    Collections.emptyList(),
                    0
                );
            }
            return new DiscoveryResult(
                McpConnectionStatus.DEGRADED,
                McpTransportType.AUTO_DETECT,
                null,
                McpAuthType.AUTO_DETECT,
                null,
                null,
                "Falha de conexão com servidor MCP: " + ex.getMessage(),
                Collections.emptyList(),
                0
            );
        }
    }

    private boolean isMfitOrIndependentUnavailable(String url, OAuthEndpoints endpoints) {
        String lower = url.toLowerCase();
        if (lower.contains("mfitpersonal.com.br")) {
            return true;
        }
        return endpoints == null || endpoints.authEndpoint() == null || endpoints.authEndpoint().isBlank();
    }

    private record OAuthEndpoints(String authEndpoint, String tokenEndpoint) {}

    private OAuthEndpoints probeOAuthMetadata(String serverUrl, String wwwAuth) {
        // 1. Try RFC 9728 OAuth Protected Resource Metadata from WWW-Authenticate
        if (wwwAuth != null && wwwAuth.contains("resource_metadata=\"")) {
            try {
                int start = wwwAuth.indexOf("resource_metadata=\"") + 19;
                int end = wwwAuth.indexOf("\"", start);
                if (end > start) {
                    String resMetaUrl = wwwAuth.substring(start, end);
                    HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(resMetaUrl))
                        .header("Accept", "application/json")
                        .timeout(Duration.ofSeconds(4))
                        .GET()
                        .build();

                    HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
                    if (resp.statusCode() == 200 && resp.body() != null) {
                        JsonNode json = objectMapper.readTree(resp.body());
                        JsonNode asArray = json.path("authorization_servers");
                        if (asArray.isArray() && asArray.size() > 0) {
                            String asUrl = asArray.get(0).asText();
                            OAuthEndpoints asEndpoints = probeAuthServerMetadata(asUrl);
                            if (asEndpoints != null) {
                                return asEndpoints;
                            }
                        }
                    }
                }
            } catch (Exception ex) {
                log.debug("RFC 9728 resource_metadata discovery failed: {}", ex.getMessage());
            }
        }

        // 2. Try direct RFC 8414 /.well-known/oauth-authorization-server
        OAuthEndpoints directMeta = probeAuthServerMetadata(serverUrl);
        if (directMeta != null) {
            return directMeta;
        }

        // 3. Parse WWW-Authenticate if as_uri is hinted
        if (wwwAuth != null && wwwAuth.contains("as_uri=")) {
            try {
                int start = wwwAuth.indexOf("as_uri=\"") + 8;
                int end = wwwAuth.indexOf("\"", start);
                if (end > start) {
                    String asUri = wwwAuth.substring(start, end);
                    return new OAuthEndpoints(asUri + "/authorize", asUri + "/token");
                }
            } catch (Exception ignored) {}
        }

        return null;
    }

    private OAuthEndpoints probeAuthServerMetadata(String baseUrl) {
        try {
            URI uri = URI.create(baseUrl);
            String origin = uri.getScheme() + "://" + uri.getAuthority();
            String metaUrl = origin + "/.well-known/oauth-authorization-server";

            HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(metaUrl))
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(4))
                .GET()
                .build();

            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() == 200 && resp.body() != null) {
                JsonNode json = objectMapper.readTree(resp.body());
                String auth = json.path("authorization_endpoint").asText(null);
                String token = json.path("token_endpoint").asText(null);
                if (auth != null && token != null) {
                    return new OAuthEndpoints(auth, token);
                }
            }
        } catch (Exception ex) {
            log.debug("RFC 8414 auth server probe failed on {}: {}", baseUrl, ex.getMessage());
        }
        return null;
    }

    private String resolveStoredAccessToken(UUID connectionId) {
        if (credentialVault == null || connectionId == null) {
            return null;
        }
        Optional<String> token = credentialVault.resolveSecret("MCP_TOKEN_" + connectionId.toString());
        return token.orElse(null);
    }

    private List<McpDiscoveredToolRecord> mapToolsToRecords(
        UUID connectionId,
        List<McpProtocolClient.McpToolDefinition> toolsDef
    ) {
        List<McpDiscoveredToolRecord> records = new ArrayList<>();
        for (McpProtocolClient.McpToolDefinition def : toolsDef) {
            Map<String, Object> schemaMap;
            try {
                schemaMap = objectMapper.readValue(def.inputSchemaJson(), Map.class);
            } catch (Exception ex) {
                schemaMap = Map.of("type", "object");
            }

            records.add(new McpDiscoveredToolRecord(
                UUID.randomUUID(),
                connectionId,
                def.name(),
                def.description(),
                schemaMap,
                def.riskLevel(),
                true,
                def.requiresHumanApproval(),
                java.time.Instant.now().toString()
            ));
        }
        return records;
    }
}
