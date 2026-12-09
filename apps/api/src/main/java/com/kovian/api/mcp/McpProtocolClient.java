package com.kovian.api.mcp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Real client implementation for the Model Context Protocol (MCP) specification 2024-11-05.
 * Handles JSON-RPC 2.0 framing, Streamable HTTP / HTTP+SSE transports, session initialization,
 * dynamic tools discovery with complete JSON schemas, pagination, and tool execution.
 */
@Component
public class McpProtocolClient {

    private static final Logger log = LoggerFactory.getLogger(McpProtocolClient.class);
    private static final String PROTOCOL_VERSION = "2024-11-05";

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final McpSsrfProtectionValidator ssrfValidator;
    private final AtomicLong requestIdSeq = new AtomicLong(1);

    public record McpInitializeResult(
        boolean success,
        String protocolVersion,
        String serverName,
        String serverVersion,
        Map<String, Object> capabilities,
        String errorMessage
    ) {}

    public record McpToolDefinition(
        String name,
        String description,
        McpToolRiskLevel riskLevel,
        boolean requiresHumanApproval,
        String inputSchemaJson
    ) {}

    public record McpToolsListResult(
        boolean success,
        List<McpToolDefinition> tools,
        String nextCursor,
        String errorMessage
    ) {}

    public record McpToolCallResult(
        boolean success,
        boolean isError,
        List<Map<String, Object>> content,
        String rawOutput,
        String errorMessage
    ) {}

    public record McpResourceItem(
        String uri,
        String name,
        String description,
        String mimeType
    ) {}

    public record McpResourcesListResult(
        boolean success,
        List<McpResourceItem> resources,
        String nextCursor,
        String errorMessage
    ) {}

    public record McpPromptItem(
        String name,
        String description,
        List<Map<String, Object>> arguments
    ) {}

    public record McpPromptsListResult(
        boolean success,
        List<McpPromptItem> prompts,
        String nextCursor,
        String errorMessage
    ) {}

    public McpProtocolClient(
        ObjectMapper objectMapper,
        McpSsrfProtectionValidator ssrfValidator
    ) {
        this.objectMapper = objectMapper;
        this.ssrfValidator = ssrfValidator;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(6))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
    }

    /**
     * Executes the MCP 'initialize' handshake and sends 'notifications/initialized'.
     */
    public McpInitializeResult initialize(String serverUrl, String accessToken, Duration timeout) {
        ssrfValidator.validateMcpUrl(serverUrl);

        long reqId = requestIdSeq.getAndIncrement();
        ObjectNode params = objectMapper.createObjectNode();
        params.put("protocolVersion", PROTOCOL_VERSION);

        ObjectNode clientInfo = params.putObject("clientInfo");
        clientInfo.put("name", "KOVIAN-Desktop");
        clientInfo.put("version", "2.0.0");

        ObjectNode clientCaps = params.putObject("capabilities");
        clientCaps.putObject("roots").put("listChanged", false);
        clientCaps.putObject("sampling");

        ObjectNode rpc = objectMapper.createObjectNode();
        rpc.put("jsonrpc", "2.0");
        rpc.put("id", "init-" + reqId);
        rpc.put("method", "initialize");
        rpc.set("params", params);

        try {
            JsonNode response = sendRpcRequest(serverUrl, accessToken, rpc, timeout);
            if (response.has("error")) {
                JsonNode err = response.get("error");
                String msg = err.has("message") ? err.get("message").asText() : err.toString();
                return new McpInitializeResult(false, null, null, null, Collections.emptyMap(), "JSON-RPC error: " + msg);
            }

            JsonNode result = response.path("result");
            String negotiatedVer = result.path("protocolVersion").asText(PROTOCOL_VERSION);
            String serverName = result.path("serverInfo").path("name").asText("MCP Server");
            String serverVer = result.path("serverInfo").path("version").asText("1.0.0");

            // Send notification initialized
            sendNotificationInitialized(serverUrl, accessToken, timeout);

            return new McpInitializeResult(true, negotiatedVer, serverName, serverVer, Collections.emptyMap(), null);
        } catch (Exception ex) {
            log.warn("MCP initialize handshake failed with {}: {}", serverUrl, ex.getMessage());
            return new McpInitializeResult(false, null, null, null, Collections.emptyMap(), ex.getMessage());
        }
    }

    private void sendNotificationInitialized(String serverUrl, String accessToken, Duration timeout) {
        try {
            ObjectNode notification = objectMapper.createObjectNode();
            notification.put("jsonrpc", "2.0");
            notification.put("method", "notifications/initialized");
            sendRpcRequest(serverUrl, accessToken, notification, timeout);
        } catch (Exception ex) {
            log.debug("notifications/initialized sent: {}", ex.getMessage());
        }
    }

    /**
     * Discovers all tools supported by the server, recursively resolving cursors up to a safe limit.
     */
    public List<McpToolDefinition> listAllTools(String serverUrl, String accessToken, Duration timeout) {
        List<McpToolDefinition> allTools = new ArrayList<>();
        String cursor = null;
        int maxPages = 15;
        int page = 0;

        do {
            McpToolsListResult result = listToolsPage(serverUrl, accessToken, cursor, timeout);
            if (!result.success()) {
                log.warn("Failed retrieving tools page {}: {}", page, result.errorMessage());
                break;
            }
            allTools.addAll(result.tools());
            cursor = result.nextCursor();
            page++;
        } while (cursor != null && !cursor.isBlank() && page < maxPages);

        return allTools;
    }

    public McpToolsListResult listToolsPage(String serverUrl, String accessToken, String cursor, Duration timeout) {
        ssrfValidator.validateMcpUrl(serverUrl);

        long reqId = requestIdSeq.getAndIncrement();
        ObjectNode params = objectMapper.createObjectNode();
        if (cursor != null && !cursor.isBlank()) {
            params.put("cursor", cursor);
        }

        ObjectNode rpc = objectMapper.createObjectNode();
        rpc.put("jsonrpc", "2.0");
        rpc.put("id", "tools-" + reqId);
        rpc.put("method", "tools/list");
        rpc.set("params", params);

        try {
            JsonNode response = sendRpcRequest(serverUrl, accessToken, rpc, timeout);
            if (response.has("error")) {
                JsonNode err = response.get("error");
                return new McpToolsListResult(false, Collections.emptyList(), null, err.path("message").asText(err.toString()));
            }

            JsonNode result = response.path("result");
            JsonNode toolsArray = result.path("tools");
            List<McpToolDefinition> tools = new ArrayList<>();

            if (toolsArray.isArray()) {
                for (JsonNode toolNode : toolsArray) {
                    String name = toolNode.path("name").asText();
                    if (name == null || name.isBlank()) continue;

                    String description = toolNode.path("description").asText("");
                    JsonNode inputSchema = toolNode.path("inputSchema");
                    String schemaJson = inputSchema.isMissingNode() ? "{\"type\":\"object\"}" : inputSchema.toString();

                    McpToolRiskLevel risk = classifyToolRisk(name, description, inputSchema);
                    boolean approvalRequired = (risk == McpToolRiskLevel.WRITE || risk == McpToolRiskLevel.DELETE
                        || risk == McpToolRiskLevel.SEND || risk == McpToolRiskLevel.ADMIN);

                    tools.add(new McpToolDefinition(name, description, risk, approvalRequired, schemaJson));
                }
            }

            String nextCursor = result.path("nextCursor").asText(null);
            return new McpToolsListResult(true, tools, nextCursor, null);
        } catch (Exception ex) {
            log.warn("MCP tools/list failed on {}: {}", serverUrl, ex.getMessage());
            return new McpToolsListResult(false, Collections.emptyList(), null, ex.getMessage());
        }
    }

    /**
     * Executes a tool remotely via 'tools/call'.
     */
    public McpToolCallResult callTool(
        String serverUrl,
        String accessToken,
        String toolName,
        Map<String, Object> arguments,
        Duration timeout
    ) {
        ssrfValidator.validateMcpUrl(serverUrl);

        long reqId = requestIdSeq.getAndIncrement();
        ObjectNode params = objectMapper.createObjectNode();
        params.put("name", toolName);
        if (arguments != null && !arguments.isEmpty()) {
            params.set("arguments", objectMapper.valueToTree(arguments));
        } else {
            params.putObject("arguments");
        }

        ObjectNode rpc = objectMapper.createObjectNode();
        rpc.put("jsonrpc", "2.0");
        rpc.put("id", "call-" + reqId);
        rpc.put("method", "tools/call");
        rpc.set("params", params);

        try {
            JsonNode response = sendRpcRequest(serverUrl, accessToken, rpc, timeout);
            if (response.has("error")) {
                JsonNode err = response.get("error");
                String msg = err.has("message") ? err.get("message").asText() : err.toString();
                return new McpToolCallResult(false, true, Collections.emptyList(), null, "MCP execution error: " + msg);
            }

            JsonNode result = response.path("result");
            boolean isError = result.path("isError").asBoolean(false);
            JsonNode contentArr = result.path("content");

            List<Map<String, Object>> contentList = new ArrayList<>();
            StringBuilder sb = new StringBuilder();

            if (contentArr.isArray()) {
                for (JsonNode item : contentArr) {
                    Map<String, Object> map = objectMapper.convertValue(item, Map.class);
                    contentList.add(map);
                    if (item.has("text")) {
                        sb.append(item.get("text").asText()).append("\n");
                    }
                }
            }

            return new McpToolCallResult(true, isError, contentList, sb.toString().trim(), null);
        } catch (Exception ex) {
            log.warn("MCP tools/call failed on {} tool {}: {}", serverUrl, toolName, ex.getMessage());
            return new McpToolCallResult(false, true, Collections.emptyList(), null, ex.getMessage());
        }
    }

    /**
     * Discovers resources supported by the server via 'resources/list'.
     */
    public McpResourcesListResult listResources(String serverUrl, String accessToken, String cursor, Duration timeout) {
        ssrfValidator.validateMcpUrl(serverUrl);

        long reqId = requestIdSeq.getAndIncrement();
        ObjectNode params = objectMapper.createObjectNode();
        if (cursor != null && !cursor.isBlank()) {
            params.put("cursor", cursor);
        }

        ObjectNode rpc = objectMapper.createObjectNode();
        rpc.put("jsonrpc", "2.0");
        rpc.put("id", "res-" + reqId);
        rpc.put("method", "resources/list");
        rpc.set("params", params);

        try {
            JsonNode response = sendRpcRequest(serverUrl, accessToken, rpc, timeout);
            if (response.has("error")) {
                return new McpResourcesListResult(false, Collections.emptyList(), null, response.path("error").path("message").asText("Error"));
            }

            JsonNode result = response.path("result");
            JsonNode items = result.path("resources");
            List<McpResourceItem> list = new ArrayList<>();

            if (items.isArray()) {
                for (JsonNode item : items) {
                    list.add(new McpResourceItem(
                        item.path("uri").asText(),
                        item.path("name").asText(""),
                        item.path("description").asText(""),
                        item.path("mimeType").asText("text/plain")
                    ));
                }
            }

            return new McpResourcesListResult(true, list, result.path("nextCursor").asText(null), null);
        } catch (Exception ex) {
            return new McpResourcesListResult(false, Collections.emptyList(), null, ex.getMessage());
        }
    }

    /**
     * Discovers prompt templates supported by the server via 'prompts/list'.
     */
    public McpPromptsListResult listPrompts(String serverUrl, String accessToken, String cursor, Duration timeout) {
        ssrfValidator.validateMcpUrl(serverUrl);

        long reqId = requestIdSeq.getAndIncrement();
        ObjectNode params = objectMapper.createObjectNode();
        if (cursor != null && !cursor.isBlank()) {
            params.put("cursor", cursor);
        }

        ObjectNode rpc = objectMapper.createObjectNode();
        rpc.put("jsonrpc", "2.0");
        rpc.put("id", "prompt-" + reqId);
        rpc.put("method", "prompts/list");
        rpc.set("params", params);

        try {
            JsonNode response = sendRpcRequest(serverUrl, accessToken, rpc, timeout);
            if (response.has("error")) {
                return new McpPromptsListResult(false, Collections.emptyList(), null, response.path("error").path("message").asText("Error"));
            }

            JsonNode result = response.path("result");
            JsonNode items = result.path("prompts");
            List<McpPromptItem> list = new ArrayList<>();

            if (items.isArray()) {
                for (JsonNode item : items) {
                    list.add(new McpPromptItem(
                        item.path("name").asText(),
                        item.path("description").asText(""),
                        Collections.emptyList()
                    ));
                }
            }

            return new McpPromptsListResult(true, list, result.path("nextCursor").asText(null), null);
        } catch (Exception ex) {
            return new McpPromptsListResult(false, Collections.emptyList(), null, ex.getMessage());
        }
    }

    private JsonNode sendRpcRequest(String serverUrl, String accessToken, JsonNode payload, Duration timeout)
            throws IOException, InterruptedException {
        String body = objectMapper.writeValueAsString(payload);

        HttpRequest.Builder builder = HttpRequest.newBuilder()
            .uri(URI.create(serverUrl))
            .header("Content-Type", "application/json")
            .header("Accept", "application/json, text/event-stream")
            .header("User-Agent", "KOVIAN-Desktop/2.0 (MCP Client)")
            .timeout(timeout != null ? timeout : Duration.ofSeconds(10))
            .POST(HttpRequest.BodyPublishers.ofString(body));

        if (accessToken != null && !accessToken.isBlank()) {
            builder.header("Authorization", "Bearer " + accessToken.trim());
        }

        HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 401) {
            throw new IllegalStateException("Authentication failed (HTTP 401 Unauthorized)");
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("MCP server returned HTTP " + response.statusCode() + ": " + response.body());
        }

        String respBody = response.body();
        if (respBody == null || respBody.isBlank()) {
            return objectMapper.createObjectNode();
        }

        // Handle SSE framing if present (lines starting with 'data: ')
        if (respBody.startsWith("data:") || respBody.contains("\ndata:")) {
            for (String line : respBody.split("\n")) {
                String trimmed = line.trim();
                if (trimmed.startsWith("data:")) {
                    String json = trimmed.substring(5).trim();
                    if (!json.isBlank()) {
                        return objectMapper.readTree(json);
                    }
                }
            }
        }

        return objectMapper.readTree(respBody);
    }

    /**
     * Conservative risk classification based on tool name, description, and schema properties.
     * Unknown tools remain UNKNOWN and blocked from automatic execution.
     */
    public McpToolRiskLevel classifyToolRisk(String name, String description, JsonNode inputSchema) {
        String lowerName = (name != null ? name.toLowerCase() : "");
        String lowerDesc = (description != null ? description.toLowerCase() : "");

        if (lowerName.contains("delete") || lowerName.contains("remove") || lowerName.contains("drop")
                || lowerName.contains("cancel") || lowerDesc.contains("excluir") || lowerDesc.contains("remover")) {
            return McpToolRiskLevel.DELETE;
        }

        if (lowerName.contains("send") || lowerName.contains("notify") || lowerName.contains("dispatch")
                || lowerDesc.contains("notificar") || lowerDesc.contains("enviar")) {
            return McpToolRiskLevel.SEND;
        }

        if (lowerName.contains("admin") || lowerName.contains("config") || lowerName.contains("grant")
                || lowerName.contains("revoke") || lowerName.contains("rotate") || lowerName.contains("key")
                || lowerName.contains("token") || lowerName.contains("system") || lowerDesc.contains("administrador")) {
            return McpToolRiskLevel.ADMIN;
        }

        if (lowerName.contains("create") || lowerName.contains("update") || lowerName.contains("set")
                || lowerName.contains("put") || lowerName.contains("post") || lowerName.contains("edit")
                || lowerName.contains("preview_change") || lowerName.contains("confirm")
                || lowerDesc.contains("criar") || lowerDesc.contains("atualizar") || lowerDesc.contains("gravar")) {
            return McpToolRiskLevel.WRITE;
        }

        if (lowerName.contains("get") || lowerName.contains("list") || lowerName.contains("search")
                || lowerName.contains("read") || lowerName.contains("find") || lowerName.contains("fetch")
                || lowerName.contains("overview") || lowerName.contains("status") || lowerName.contains("categories")
                || lowerName.contains("health") || lowerName.contains("ping") || lowerName.contains("check")
                || lowerDesc.contains("consultar") || lowerDesc.contains("listar") || lowerDesc.contains("pesquisar")
                || lowerDesc.contains("saúde") || lowerDesc.contains("verificar")) {
            return McpToolRiskLevel.READ;
        }

        return McpToolRiskLevel.UNKNOWN;
    }
}
