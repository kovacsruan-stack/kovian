package com.kovian.api.mcp;

public enum McpAuthType {
    AUTO_DETECT("Detectar automaticamente"),
    OAUTH("OAuth 2.1 / PKCE"),
    MANUAL("Credenciais manuais (API Token)"),
    NONE("Sem autenticação");

    private final String label;

    McpAuthType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
