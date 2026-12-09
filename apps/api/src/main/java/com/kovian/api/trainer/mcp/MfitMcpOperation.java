package com.kovian.api.trainer.mcp;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * The 31 exact operations discovered across the 8 tools in the independent MFIT Personal MCP audit.
 */
public enum MfitMcpOperation {
    // 1. mfit_clients (4 operations)
    CLIENTS_SEARCH(MfitMcpTool.MFIT_CLIENTS, "search", "Localizar alunos individualmente por nome/termo", true, false, true),
    CLIENTS_GET(MfitMcpTool.MFIT_CLIENTS, "get", "Consultar perfil completo de um aluno selecionado", true, false, true),
    CLIENTS_COACHING_OVERVIEW(MfitMcpTool.MFIT_CLIENTS, "coaching_overview", "Consultar visão de acompanhamento, frequência e sessões em janela de 28 dias", true, false, true),
    CLIENTS_PREVIEW_CHANGE(MfitMcpTool.MFIT_CLIENTS, "preview_change", "Preparar alterações cadastrais ou mudança de status de aluno", false, true, true),

    // 2. mfit_groups (3 operations)
    GROUPS_SEARCH(MfitMcpTool.MFIT_GROUPS, "search", "Pesquisar turmas e grupos existentes", true, false, true),
    GROUPS_GET(MfitMcpTool.MFIT_GROUPS, "get", "Consultar detalhes de uma turma selecionada", true, false, true),
    GROUPS_PREVIEW_CHANGE(MfitMcpTool.MFIT_GROUPS, "preview_change", "Preparar criação, edição ou associação/remoção de membros de turma", false, true, true),

    // 3. mfit_exercises (5 operations)
    EXERCISES_LIST_CATEGORIES(MfitMcpTool.MFIT_EXERCISES, "list_categories", "Consultar categorias e grupos musculares de exercícios", true, false, true),
    EXERCISES_SEARCH(MfitMcpTool.MFIT_EXERCISES, "search", "Pesquisar exercícios por termo ou categoria", true, false, true),
    EXERCISES_RESOLVE_NAMES(MfitMcpTool.MFIT_EXERCISES, "resolve_names", "Resolver nomes ambíguos de exercícios para identificadores canônicos", true, false, true),
    EXERCISES_GET(MfitMcpTool.MFIT_EXERCISES, "get", "Consultar exercício específico por identificador canônico", true, false, true),
    EXERCISES_PREVIEW_CHANGE(MfitMcpTool.MFIT_EXERCISES, "preview_change", "Preparar criação ou edição de exercício personalizado", false, true, true),

    // 4. mfit_workouts (10 operations)
    WORKOUTS_LIST(MfitMcpTool.MFIT_WORKOUTS, "list", "Consultar lista de fichas de treino de um aluno", true, false, true),
    WORKOUTS_GET(MfitMcpTool.MFIT_WORKOUTS, "get", "Consultar detalhes completos de uma ficha, sessões e exercícios", true, false, true),
    WORKOUTS_PREVIEW_CHANGE(MfitMcpTool.MFIT_WORKOUTS, "preview_change", "Preparar criação ou edição estrutural completa de ficha de treino", false, true, true),
    WORKOUTS_PREVIEW_METADATA(MfitMcpTool.MFIT_WORKOUTS, "preview_metadata", "Preparar alteração de metadados gerais da rotina de treino", false, true, true),
    WORKOUTS_PREVIEW_SESSION_METADATA(MfitMcpTool.MFIT_WORKOUTS, "preview_session_metadata", "Preparar alteração de metadados de uma sessão específica", false, true, true),
    WORKOUTS_PREVIEW_EXERCISE_REPLACEMENT(MfitMcpTool.MFIT_WORKOUTS, "preview_exercise_replacement", "Preparar substituição pontual de um exercício sem reconstruir a ficha", false, true, true),
    WORKOUTS_PRESET_SEARCH(MfitMcpTool.MFIT_WORKOUTS, "preset_search", "Pesquisar modelos predefinidos (presets) de treino", true, false, true),
    WORKOUTS_PRESET_GET(MfitMcpTool.MFIT_WORKOUTS, "preset_get", "Consultar detalhes de um preset de treino específico", true, false, true),
    WORKOUTS_PRESET_PREVIEW_CHANGE(MfitMcpTool.MFIT_WORKOUTS, "preset_preview_change", "Preparar criação, edição, duplicação ou exclusão de presets", false, true, true),
    WORKOUTS_PRESET_APPLY_PREVIEW(MfitMcpTool.MFIT_WORKOUTS, "preset_apply_preview", "Preparar aplicação de um preset de treino para um aluno", false, true, true),

    // 5. mfit_evaluations (5 operations)
    EVALUATIONS_LIST(MfitMcpTool.MFIT_EVALUATIONS, "list", "Consultar lista de avaliações de um aluno selecionado", true, false, true),
    EVALUATIONS_GET(MfitMcpTool.MFIT_EVALUATIONS, "get", "Consultar detalhes completos de uma avaliação individual", true, false, true),
    EVALUATIONS_COMPARE(MfitMcpTool.MFIT_EVALUATIONS, "compare", "Comparar 2 ou 3 avaliações compatíveis do mesmo aluno e tipo", true, false, false),
    EVALUATIONS_PREVIEW_SEND(MfitMcpTool.MFIT_EVALUATIONS, "preview_send", "Preparar envio de avaliação online para o aluno", false, true, true),
    EVALUATIONS_STATUS(MfitMcpTool.MFIT_EVALUATIONS, "status", "Consultar status de envio e preenchimento de avaliação online", true, false, true),

    // 6. mfit_notifications (2 operations)
    NOTIFICATIONS_PREVIEW_SEND(MfitMcpTool.MFIT_NOTIFICATIONS, "preview_send", "Preparar notificação push imediata para aluno ou grupo", false, true, true),
    NOTIFICATIONS_STATUS(MfitMcpTool.MFIT_NOTIFICATIONS, "status", "Consultar status de processamento da notificação push", true, false, true),

    // 7. mfit_confirm_change (1 operation)
    CONFIRM_CHANGE(MfitMcpTool.MFIT_CONFIRM_CHANGE, "confirm", "Confirmar execução de uma operação previamente preparada sob token válido", false, false, false),

    // 8. mfit_cancel_send (1 operation)
    CANCEL_SEND(MfitMcpTool.MFIT_CANCEL_SEND, "cancel", "Cancelar envio de notificação ainda retida na fila de processamento", false, false, false);

    private final MfitMcpTool tool;
    private final String operationName;
    private final String description;
    private final boolean readOnly;
    private final boolean requiresTwoPhasePreview;
    private final boolean executedInClaudeAudit;

    MfitMcpOperation(
        MfitMcpTool tool,
        String operationName,
        String description,
        boolean readOnly,
        boolean requiresTwoPhasePreview,
        boolean executedInClaudeAudit
    ) {
        this.tool = tool;
        this.operationName = operationName;
        this.description = description;
        this.readOnly = readOnly;
        this.requiresTwoPhasePreview = requiresTwoPhasePreview;
        this.executedInClaudeAudit = executedInClaudeAudit;
    }

    public MfitMcpTool tool() {
        return tool;
    }

    public String operationName() {
        return operationName;
    }

    public String fullKey() {
        return tool.toolName() + "." + operationName;
    }

    public String description() {
        return description;
    }

    public boolean isReadOnly() {
        return readOnly;
    }

    public boolean requiresTwoPhasePreview() {
        return requiresTwoPhasePreview;
    }

    public boolean wasExecutedInClaudeAudit() {
        return executedInClaudeAudit;
    }

    public static Optional<MfitMcpOperation> findByFullKey(String fullKey) {
        if (fullKey == null || fullKey.isBlank()) {
            return Optional.empty();
        }
        String normalized = fullKey.trim().toLowerCase();
        return Arrays.stream(values())
            .filter(op -> op.fullKey().equalsIgnoreCase(normalized))
            .findFirst();
    }

    public static List<MfitMcpOperation> listByTool(MfitMcpTool tool) {
        return Arrays.stream(values())
            .filter(op -> op.tool() == tool)
            .toList();
    }
}
