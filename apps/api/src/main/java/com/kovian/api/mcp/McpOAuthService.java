package com.kovian.api.mcp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.desktop.WindowsDpapiCredentialVault;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Handles official MCP OAuth 2.1 / PKCE Authorization flow with metadata discovery,
 * Windows Loopback Callback, genuine authorization code token exchange, and refresh token support.
 */
@Service
public class McpOAuthService {

    private static final Logger log = LoggerFactory.getLogger(McpOAuthService.class);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final WindowsDpapiCredentialVault credentialVault;
    private final McpSsrfProtectionValidator ssrfValidator;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    private final Map<String, OAuthSessionState> pendingSessions = new ConcurrentHashMap<>();

    public record OAuthSessionState(
        UUID connectionId,
        String tokenEndpoint,
        String clientId,
        String redirectUri,
        String stateToken,
        String codeVerifier,
        String codeChallenge,
        int callbackPort,
        Instant expiresAt,
        CompletableFuture<TokenExchangeResult> completionFuture
    ) {}

    public record TokenExchangeResult(
        boolean success,
        String accessToken,
        String refreshToken,
        Long expiresIn,
        String errorMessage
    ) {}

    public record OAuthInitiationResult(
        UUID connectionId,
        String authorizationUrl,
        String stateToken,
        int callbackPort,
        String redirectUri,
        String expiresAt
    ) {}

    public McpOAuthService(
        WindowsDpapiCredentialVault credentialVault,
        McpSsrfProtectionValidator ssrfValidator,
        ObjectMapper objectMapper
    ) {
        this.credentialVault = credentialVault;
        this.ssrfValidator = ssrfValidator;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(6))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
    }

    public String generateCodeVerifier() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public String computeCodeChallenge(String verifier) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(verifier.getBytes(StandardCharsets.US_ASCII));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to calculate SHA-256 PKCE code challenge.", ex);
        }
    }

    public String generateStateToken() {
        byte[] bytes = new byte[24];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public OAuthInitiationResult initiateOAuthFlow(
        UUID connectionId,
        String serverUrl,
        String explicitAuthEndpoint,
        String explicitTokenEndpoint,
        String clientId,
        String scope
    ) throws Exception {
        ssrfValidator.validateMcpUrl(serverUrl);

        // 1. Resolve Authorization & Token endpoints via RFC 8414 if not provided
        String authEndpoint = explicitAuthEndpoint;
        String tokenEndpoint = explicitTokenEndpoint;

        if (authEndpoint == null || authEndpoint.isBlank() || tokenEndpoint == null || tokenEndpoint.isBlank()) {
            OAuthMetadata meta = discoverMetadata(serverUrl);
            if (authEndpoint == null || authEndpoint.isBlank()) {
                authEndpoint = meta.authorizationEndpoint();
            }
            if (tokenEndpoint == null || tokenEndpoint.isBlank()) {
                tokenEndpoint = meta.tokenEndpoint();
            }
        }

        if (authEndpoint == null || authEndpoint.isBlank()) {
            throw new IllegalArgumentException("Não foi possível identificar o endpoint de autorização OAuth do servidor.");
        }

        String actualClientId = (clientId != null && !clientId.isBlank()) ? clientId.trim() : "kovian-desktop";
        String actualScope = (scope != null && !scope.isBlank()) ? scope.trim() : "mcp.tools";

        String verifier = generateCodeVerifier();
        String challenge = computeCodeChallenge(verifier);
        String state = generateStateToken();

        // 2. Setup ephemeral loopback HTTP listener on 127.0.0.1:0
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        int port = server.getAddress().getPort();
        String redirectUri = "http://127.0.0.1:" + port + "/callback";

        CompletableFuture<TokenExchangeResult> future = new CompletableFuture<>();
        Instant expiresAt = Instant.now().plusSeconds(120);

        OAuthSessionState session = new OAuthSessionState(
            connectionId, tokenEndpoint, actualClientId, redirectUri, state, verifier, challenge, port, expiresAt, future
        );
        pendingSessions.put(state, session);

        server.createContext("/callback", exchange -> handleLoopbackCallback(exchange, server, session));
        server.setExecutor(null);
        server.start();

        // Auto-stop after 120s timeout
        CompletableFuture.delayedExecutor(120, TimeUnit.SECONDS).execute(() -> {
            OAuthSessionState expired = pendingSessions.remove(state);
            if (expired != null) {
                server.stop(0);
                expired.completionFuture().completeExceptionally(new IllegalStateException("OAuth authorization session timed out."));
            }
        });

        // 3. Assemble authorization URL
        StringBuilder authUrl = new StringBuilder(authEndpoint);
        authUrl.append(authEndpoint.contains("?") ? "&" : "?")
            .append("response_type=code")
            .append("&client_id=").append(URLEncoder.encode(actualClientId, StandardCharsets.UTF_8))
            .append("&redirect_uri=").append(URLEncoder.encode(redirectUri, StandardCharsets.UTF_8))
            .append("&state=").append(URLEncoder.encode(state, StandardCharsets.UTF_8))
            .append("&code_challenge=").append(URLEncoder.encode(challenge, StandardCharsets.UTF_8))
            .append("&code_challenge_method=S256")
            .append("&scope=").append(URLEncoder.encode(actualScope, StandardCharsets.UTF_8));

        log.info("Initiated OAuth 2.1 PKCE authorization on loopback port={}", port);

        return new OAuthInitiationResult(
            connectionId,
            authUrl.toString(),
            state,
            port,
            redirectUri,
            expiresAt.toString()
        );
    }

    public CompletableFuture<TokenExchangeResult> getSessionFuture(String state) {
        OAuthSessionState session = pendingSessions.get(state);
        return session != null ? session.completionFuture() : CompletableFuture.completedFuture(
            new TokenExchangeResult(false, null, null, null, "Sessão não encontrada ou expirada.")
        );
    }

    private void handleLoopbackCallback(
        HttpExchange exchange,
        HttpServer server,
        OAuthSessionState session
    ) throws IOException {
        try {
            URI requestUri = exchange.getRequestURI();
            Map<String, String> queryParams = parseQueryParams(requestUri.getQuery());

            String receivedState = queryParams.get("state");
            String code = queryParams.get("code");
            String error = queryParams.get("error");

            if (error != null) {
                sendHtmlResponse(exchange, 400, "<h3>Erro na autorização</h3><p>O provedor retornou: " + escapeHtml(error) + "</p>");
                session.completionFuture().complete(new TokenExchangeResult(false, null, null, null, "OAuth error: " + error));
                return;
            }

            if (receivedState == null || !receivedState.equals(session.stateToken())) {
                sendHtmlResponse(exchange, 400, "<h3>Falha de segurança OAuth</h3><p>Parâmetro state inválido ou divergente.</p>");
                session.completionFuture().complete(new TokenExchangeResult(false, null, null, null, "Invalid state"));
                return;
            }

            if (code == null || code.isBlank()) {
                sendHtmlResponse(exchange, 400, "<h3>Código ausente</h3><p>Nenhum authorization code foi entregue pelo provedor.</p>");
                session.completionFuture().complete(new TokenExchangeResult(false, null, null, null, "Missing code"));
                return;
            }

            // 4. Genuine authorization code exchange for tokens
            TokenExchangeResult exchangeResult = executeTokenExchange(
                session.tokenEndpoint(),
                session.clientId(),
                session.redirectUri(),
                code.trim(),
                session.codeVerifier()
            );

            if (exchangeResult.success()) {
                storeConnectionTokens(session.connectionId(), exchangeResult.accessToken(), exchangeResult.refreshToken());
                sendHtmlResponse(exchange, 200, "<h3>KOVIAN — Conexão Autorizada com Sucesso!</h3><p>As credenciais foram armazenadas com segurança no Windows DPAPI. Você já pode fechar esta aba e retornar ao aplicativo.</p>");
                session.completionFuture().complete(exchangeResult);
            } else {
                sendHtmlResponse(exchange, 400, "<h3>Falha na troca de credenciais</h3><p>" + escapeHtml(exchangeResult.errorMessage()) + "</p>");
                session.completionFuture().complete(exchangeResult);
            }

        } catch (Exception ex) {
            log.error("Error processing loopback callback: {}", ex.getMessage(), ex);
            sendHtmlResponse(exchange, 500, "<h3>Erro interno</h3><p>Falha no processamento do callback.</p>");
            session.completionFuture().complete(new TokenExchangeResult(false, null, null, null, ex.getMessage()));
        } finally {
            exchange.close();
            CompletableFuture.delayedExecutor(1, TimeUnit.SECONDS).execute(() -> server.stop(0));
            pendingSessions.remove(session.stateToken());
        }
    }

    public TokenExchangeResult executeTokenExchange(
        String tokenEndpoint,
        String clientId,
        String redirectUri,
        String code,
        String codeVerifier
    ) {
        if (tokenEndpoint == null || tokenEndpoint.isBlank()) {
            return new TokenExchangeResult(false, null, null, null, "Token endpoint não configurado no servidor.");
        }

        try {
            ssrfValidator.validateMcpUrl(tokenEndpoint);

            StringBuilder form = new StringBuilder();
            form.append("grant_type=authorization_code")
                .append("&code=").append(URLEncoder.encode(code, StandardCharsets.UTF_8))
                .append("&redirect_uri=").append(URLEncoder.encode(redirectUri, StandardCharsets.UTF_8))
                .append("&client_id=").append(URLEncoder.encode(clientId, StandardCharsets.UTF_8))
                .append("&code_verifier=").append(URLEncoder.encode(codeVerifier, StandardCharsets.UTF_8));

            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(tokenEndpoint))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(10))
                .POST(HttpRequest.BodyPublishers.ofString(form.toString()))
                .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                JsonNode root = objectMapper.readTree(response.body());
                String access = root.path("access_token").asText(null);
                String refresh = root.path("refresh_token").asText(null);
                Long exp = root.has("expires_in") ? root.get("expires_in").asLong() : null;

                if (access != null && !access.isBlank()) {
                    return new TokenExchangeResult(true, access, refresh, exp, null);
                } else {
                    return new TokenExchangeResult(false, null, null, null, "Resposta do token endpoint não continha access_token válido.");
                }
            } else {
                return new TokenExchangeResult(false, null, null, null, "Servidor retornou HTTP " + response.statusCode() + ": " + response.body());
            }
        } catch (Exception ex) {
            log.error("Token exchange failed: {}", ex.getMessage());
            return new TokenExchangeResult(false, null, null, null, "Falha de rede na troca do token: " + ex.getMessage());
        }
    }

    public TokenExchangeResult refreshToken(UUID connectionId, String tokenEndpoint, String clientId) {
        if (credentialVault == null || connectionId == null) {
            return new TokenExchangeResult(false, null, null, null, "Cofre de credenciais indisponível.");
        }
        Optional<String> refreshOpt = credentialVault.resolveSecret("MCP_REFRESH_" + connectionId.toString());
        if (refreshOpt.isEmpty() || refreshOpt.get().isBlank()) {
            return new TokenExchangeResult(false, null, null, null, "Nenhum refresh token disponível para renovação.");
        }

        try {
            ssrfValidator.validateMcpUrl(tokenEndpoint);

            StringBuilder form = new StringBuilder();
            form.append("grant_type=refresh_token")
                .append("&refresh_token=").append(URLEncoder.encode(refreshOpt.get(), StandardCharsets.UTF_8))
                .append("&client_id=").append(URLEncoder.encode(clientId != null ? clientId : "kovian-desktop", StandardCharsets.UTF_8));

            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(tokenEndpoint))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(10))
                .POST(HttpRequest.BodyPublishers.ofString(form.toString()))
                .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                JsonNode root = objectMapper.readTree(response.body());
                String access = root.path("access_token").asText(null);
                String newRefresh = root.path("refresh_token").asText(refreshOpt.get());
                Long exp = root.has("expires_in") ? root.get("expires_in").asLong() : null;

                if (access != null && !access.isBlank()) {
                    storeConnectionTokens(connectionId, access, newRefresh);
                    return new TokenExchangeResult(true, access, newRefresh, exp, null);
                }
            }
            return new TokenExchangeResult(false, null, null, null, "Renovação de token rejeitada pelo provedor (HTTP " + response.statusCode() + ")");
        } catch (Exception ex) {
            return new TokenExchangeResult(false, null, null, null, "Falha ao renovar token: " + ex.getMessage());
        }
    }

    public void storeConnectionTokens(UUID connectionId, String accessToken, String refreshToken) {
        if (credentialVault != null && accessToken != null && !accessToken.isBlank()) {
            credentialVault.storeSecret("MCP_TOKEN_" + connectionId.toString(), accessToken.trim());
            if (refreshToken != null && !refreshToken.isBlank()) {
                credentialVault.storeSecret("MCP_REFRESH_" + connectionId.toString(), refreshToken.trim());
            }
        }
    }

    public void purgeConnectionTokens(UUID connectionId) {
        if (credentialVault != null && connectionId != null) {
            credentialVault.deleteSecret("MCP_TOKEN_" + connectionId.toString());
            credentialVault.deleteSecret("MCP_REFRESH_" + connectionId.toString());
        }
    }

    public boolean hasValidToken(UUID connectionId) {
        return credentialVault != null && connectionId != null
            && credentialVault.resolveSecret("MCP_TOKEN_" + connectionId.toString()).isPresent();
    }

    private record OAuthMetadata(String authorizationEndpoint, String tokenEndpoint) {}

    private OAuthMetadata discoverMetadata(String serverUrl) {
        try {
            URI uri = URI.create(serverUrl);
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
                    return new OAuthMetadata(auth, token);
                }
            }
        } catch (Exception ex) {
            log.debug("RFC 8414 metadata discovery failed: {}", ex.getMessage());
        }

        // Standard default relative path
        String base = serverUrl.replaceAll("/mcp/?$", "");
        return new OAuthMetadata(base + "/oauth/authorize", base + "/oauth/token");
    }

    private void sendHtmlResponse(HttpExchange exchange, int statusCode, String bodyHtml) throws IOException {
        String html = "<!DOCTYPE html><html><head><meta charset='utf-8'><title>KOVIAN MCP Auth</title>"
            + "<style>body{font-family:system-ui,sans-serif;background:#0f172a;color:#f8fafc;display:flex;align-items:center;justify-content:center;height:100vh;margin:0;} .card{background:#1e293b;padding:2rem;border-radius:0.75rem;box-shadow:0 10px 15px -3px rgba(0,0,0,0.5);max-width:440px;text-align:center;line-height:1.5;}</style></head>"
            + "<body><div class='card'>" + bodyHtml + "</div></body></html>";
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#x27;");
    }

    private Map<String, String> parseQueryParams(String query) {
        Map<String, String> map = new HashMap<>();
        if (query == null || query.isBlank()) {
            return map;
        }
        for (String param : query.split("&")) {
            String[] pair = param.split("=", 2);
            if (pair.length == 2) {
                map.put(
                    URLDecoder.decode(pair[0], StandardCharsets.UTF_8),
                    URLDecoder.decode(pair[1], StandardCharsets.UTF_8)
                );
            }
        }
        return map;
    }
}
