package com.kovian.api.mcp;

/**
 * Standard operational states for an MCP server connection in KOVIAN.
 */
public enum McpConnectionStatus {
    UNCONFIGURED("Não configurado"),
    DISCOVERING("Descobrindo servidor e protocolos"),
    WAITING_AUTH("Aguardando autenticação"),
    WAITING_USER_APPROVAL("Aguardando autorização do usuário"),
    CONNECTING("Conectando"),
    CONNECTED("Conectado"),
    DEGRADED("Conexão degradada"),
    AUTH_EXPIRED("Autenticação expirada"),
    UNAVAILABLE_PENDING_AUTHORIZATION("Autenticação independente não suportada ou não comprovada pelo servidor"),
    DISCONNECTED("Desconectado");

    private final String displayLabel;

    McpConnectionStatus(String displayLabel) {
        this.displayLabel = displayLabel;
    }

    public String displayLabel() {
        return displayLabel;
    }
}
