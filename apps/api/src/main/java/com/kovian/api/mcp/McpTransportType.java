package com.kovian.api.mcp;

public enum McpTransportType {
    AUTO_DETECT("Detectar automaticamente"),
    STREAMABLE_HTTP("Streamable HTTP (Padrão MCP)"),
    HTTP_SSE("HTTP + Server-Sent Events (Legado)");

    private final String label;

    McpTransportType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
