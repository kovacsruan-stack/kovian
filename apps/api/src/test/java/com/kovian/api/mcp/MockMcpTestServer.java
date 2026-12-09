package com.kovian.api.mcp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/**
 * Embedded independent mock MCP server for integration tests and end-to-end homologation.
 * Exposes real JSON-RPC 2.0 endpoints for initialize, tools, resources, prompts,
 * and RFC 8414 OAuth authorization metadata + token exchange.
 */
public class MockMcpTestServer implements AutoCloseable {

    private final HttpServer server;
    private final int port;
    private final ObjectMapper mapper = new ObjectMapper();
    private volatile boolean requireAuth = false;
    private volatile String expectedToken = "valid-test-mcp-token";

    public MockMcpTestServer() throws IOException {
        this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        this.port = server.getAddress().getPort();

        server.createContext("/mcp", this::handleMcpEndpoint);
        server.createContext("/.well-known/oauth-authorization-server", this::handleOAuthMetadata);
        server.createContext("/oauth/token", this::handleTokenEndpoint);
        server.setExecutor(null);
    }

    public void start() {
        server.start();
    }

    public void stop() {
        server.stop(0);
    }

    @Override
    public void close() {
        stop();
    }

    public String getServerUrl() {
        return "http://127.0.0.1:" + port + "/mcp";
    }

    public int getPort() {
        return port;
    }

    public void setRequireAuth(boolean requireAuth) {
        this.requireAuth = requireAuth;
    }

    public void setExpectedToken(String expectedToken) {
        this.expectedToken = expectedToken;
    }

    private void handleMcpEndpoint(HttpExchange exchange) throws IOException {
        if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            if (requireAuth) {
                String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
                if (authHeader == null || !authHeader.contains("Bearer " + expectedToken)) {
                    exchange.getResponseHeaders().set("WWW-Authenticate", "Bearer as_uri=\"http://127.0.0.1:" + port + "\"");
                    sendResponse(exchange, 401, "{\"error\":\"unauthorized\"}");
                    return;
                }
            }
            sendResponse(exchange, 200, "{\"status\":\"ok\",\"mcpVersion\":\"2024-11-05\"}");
            return;
        }

        if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            if (requireAuth) {
                String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
                if (authHeader == null || !authHeader.contains("Bearer " + expectedToken)) {
                    exchange.getResponseHeaders().set("WWW-Authenticate", "Bearer");
                    sendResponse(exchange, 401, "{\"error\":\"unauthorized\"}");
                    return;
                }
            }

            try (InputStream is = exchange.getRequestBody()) {
                JsonNode rpc = mapper.readTree(is);
                String method = rpc.path("method").asText("");
                JsonNode id = rpc.get("id");

                ObjectNode response = mapper.createObjectNode();
                response.put("jsonrpc", "2.0");
                if (id != null) {
                    response.set("id", id);
                }

                switch (method) {
                    case "initialize" -> {
                        ObjectNode result = response.putObject("result");
                        result.put("protocolVersion", "2024-11-05");
                        ObjectNode serverInfo = result.putObject("serverInfo");
                        serverInfo.put("name", "Mock-MCP-Test-Server");
                        serverInfo.put("version", "1.0.0");
                        result.putObject("capabilities").putObject("tools").put("listChanged", false);
                    }
                    case "notifications/initialized" -> {
                        // Notifications do not have responses
                        sendResponse(exchange, 200, "");
                        return;
                    }
                    case "tools/list" -> {
                        ObjectNode result = response.putObject("result");
                        ArrayNode tools = result.putArray("tools");

                        addTool(tools, "test_health", "Verifica a saúde do serviço de teste", "object", false);
                        addTool(tools, "test_list_items", "Lista os itens de teste cadastrados", "object", false);
                        addTool(tools, "test_get_item", "Consulta detalhes de um item específico", "object", false);
                        addTool(tools, "test_create_item", "Cria um novo item no sistema de teste", "object", true);
                        addTool(tools, "test_send_notification", "Envia uma notificação no ambiente de teste", "object", true);
                    }
                    case "tools/call" -> {
                        String toolName = rpc.path("params").path("name").asText();
                        ObjectNode result = response.putObject("result");
                        result.put("isError", false);
                        ArrayNode content = result.putArray("content");
                        ObjectNode item = content.addObject();
                        item.put("type", "text");
                        item.put("text", "Executed mock tool: " + toolName + " successfully.");
                    }
                    case "resources/list" -> {
                        ObjectNode result = response.putObject("result");
                        ArrayNode resources = result.putArray("resources");
                        ObjectNode res = resources.addObject();
                        res.put("uri", "test://resource/1");
                        res.put("name", "Test Resource");
                        res.put("mimeType", "text/plain");
                    }
                    case "prompts/list" -> {
                        ObjectNode result = response.putObject("result");
                        ArrayNode prompts = result.putArray("prompts");
                        ObjectNode prompt = prompts.addObject();
                        prompt.put("name", "test_prompt");
                        prompt.put("description", "A mock prompt for testing");
                    }
                    default -> {
                        ObjectNode error = response.putObject("error");
                        error.put("code", -32601);
                        error.put("message", "Method not found: " + method);
                    }
                }

                sendResponse(exchange, 200, mapper.writeValueAsString(response));
            } catch (Exception ex) {
                sendResponse(exchange, 500, "{\"error\":\"" + ex.getMessage() + "\"}");
            }
        }
    }

    private void addTool(ArrayNode tools, String name, String desc, String schemaType, boolean mutative) {
        ObjectNode tool = tools.addObject();
        tool.put("name", name);
        tool.put("description", desc);
        ObjectNode schema = tool.putObject("inputSchema");
        schema.put("type", schemaType);
        ObjectNode props = schema.putObject("properties");
        if (mutative) {
            props.putObject("title").put("type", "string");
            props.putObject("payload").put("type", "string");
        }
    }

    private void handleOAuthMetadata(HttpExchange exchange) throws IOException {
        ObjectNode meta = mapper.createObjectNode();
        meta.put("issuer", "http://127.0.0.1:" + port);
        meta.put("authorization_endpoint", "http://127.0.0.1:" + port + "/oauth/authorize");
        meta.put("token_endpoint", "http://127.0.0.1:" + port + "/oauth/token");
        meta.putArray("response_types_supported").add("code");
        meta.putArray("code_challenge_methods_supported").add("S256");
        sendResponse(exchange, 200, mapper.writeValueAsString(meta));
    }

    private void handleTokenEndpoint(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendResponse(exchange, 405, "Method not allowed");
            return;
        }

        ObjectNode tokenResp = mapper.createObjectNode();
        tokenResp.put("access_token", expectedToken);
        tokenResp.put("token_type", "Bearer");
        tokenResp.put("expires_in", 3600);
        tokenResp.put("refresh_token", "mock-refresh-token-" + port);
        tokenResp.put("scope", "mcp.tools");
        sendResponse(exchange, 200, mapper.writeValueAsString(tokenResp));
    }

    private void sendResponse(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
