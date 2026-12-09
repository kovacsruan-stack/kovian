package com.kovian.api.mcp;

public enum McpToolRiskLevel {
    READ("Leitura", false),
    WRITE("Escrita", true),
    SEND("Envio externo / Mensagem", true),
    DELETE("Exclusão", true),
    ADMIN("Administração do sistema", true),
    UNKNOWN("Desconhecido", true);

    private final String description;
    private final boolean defaultRequireApproval;

    McpToolRiskLevel(String description, boolean defaultRequireApproval) {
        this.description = description;
        this.defaultRequireApproval = defaultRequireApproval;
    }

    public String description() {
        return description;
    }

    public boolean defaultRequireApproval() {
        return defaultRequireApproval;
    }
}
