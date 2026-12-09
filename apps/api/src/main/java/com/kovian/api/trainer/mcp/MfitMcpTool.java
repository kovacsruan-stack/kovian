package com.kovian.api.trainer.mcp;

/**
 * The 8 tools discovered and verified during the independent MCP audit of MFIT Personal.
 */
public enum MfitMcpTool {
    MFIT_CLIENTS("mfit_clients", "Alunos e Visão de Acompanhamento (Coaching Overview)"),
    MFIT_GROUPS("mfit_groups", "Turmas e Grupos de Alunos"),
    MFIT_EXERCISES("mfit_exercises", "Catálogo, Categorias e Resolução de Exercícios"),
    MFIT_WORKOUTS("mfit_workouts", "Fichas, Sessões, Exercícios e Presets de Treino"),
    MFIT_EVALUATIONS("mfit_evaluations", "Avaliações Físicas, Comparações e Envios Online"),
    MFIT_NOTIFICATIONS("mfit_notifications", "Notificações Push para Alunos e Grupos"),
    MFIT_CONFIRM_CHANGE("mfit_confirm_change", "Protocolo de Confirmação de Alterações Autorizadas"),
    MFIT_CANCEL_SEND("mfit_cancel_send", "Cancelamento de Envio Enfileirado");

    private final String toolName;
    private final String description;

    MfitMcpTool(String toolName, String description) {
        this.toolName = toolName;
        this.description = description;
    }

    public String toolName() {
        return toolName;
    }

    public String description() {
        return description;
    }

    public static MfitMcpTool fromToolName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Tool name cannot be null or empty.");
        }
        for (MfitMcpTool tool : values()) {
            if (tool.toolName.equalsIgnoreCase(name.trim())) {
                return tool;
            }
        }
        throw new IllegalArgumentException("Unknown or unverified MFIT MCP tool: " + name);
    }
}
