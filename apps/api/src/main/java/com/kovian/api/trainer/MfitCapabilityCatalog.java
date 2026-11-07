package com.kovian.api.trainer;

import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Describes only MFIT operations evidenced by the connector audit.
 *
 * This catalog is intentionally not an executable adapter. KOVIAN must not
 * infer request DTOs or claim connectivity until the official MCP schemas and
 * a server-side authorization flow have been validated.
 */
@Component
public final class MfitCapabilityCatalog {
    private static final List<MfitCapability> CAPABILITIES = List.of(
        capability("clients.search", "Alunos", "Buscar um aluno específico", true, false, false),
        capability("clients.profile.read", "Alunos", "Consultar o perfil de um aluno selecionado", true, false, false),
        capability("clients.coaching-overview.read", "Alunos", "Consultar a visão de acompanhamento limitada a 28 dias", true, false, false),
        capability("clients.profile.change.preview", "Alunos", "Preparar uma alteração suportada no cadastro de um aluno selecionado", false, true, true),
        capability("groups.search-read", "Turmas", "Buscar e consultar uma turma selecionada", true, false, false),
        capability("groups.mutation.preview", "Turmas", "Preparar criação, edição ou renomeação de grupo e alteração de até 20 membros", false, true, true),
        capability("exercises.catalog.read", "Exercícios", "Consultar categorias, pesquisar, resolver nomes e ler exercícios", true, false, false),
        capability("exercises.custom.preview", "Exercícios", "Preparar criação ou atualização de exercício personalizado", false, true, true),
        capability("workouts.list-read", "Treinos", "Listar e consultar treinos de um aluno selecionado", true, false, false),
        capability("workouts.metadata.preview", "Treinos", "Preparar alteração de metadados de rotina ou sessão", false, true, true),
        capability("workouts.exercise-replacement.preview", "Treinos", "Preparar substituição de uma ocorrência de exercício", false, true, true),
        capability("workouts.structure.preview", "Treinos", "Preparar criação ou edição estrutural após leitura completa", false, true, true),
        capability("workouts.presets.read-preview", "Treinos", "Pesquisar, consultar e preparar aplicação de presets", false, true, true),
        capability("evaluations.list-read-compare", "Avaliações", "Listar, consultar e comparar avaliações compatíveis do mesmo aluno", true, false, false),
        capability("evaluations.send.preview", "Avaliações", "Preparar envio de avaliação online para destinatário selecionado", false, true, true),
        capability("notifications.preview-status", "Comunicação", "Preparar notificação push e consultar o estado da operação", false, true, true),
        capability("operations.confirm", "Operações", "Confirmar exclusivamente uma operação previamente apresentada", false, true, true),
        capability("operations.cancel-send", "Operações", "Cancelar envio enfileirado antes do processamento", false, true, true)
    );

    public List<MfitCapability> list() {
        return CAPABILITIES;
    }

    private static MfitCapability capability(
        String key,
        String area,
        String description,
        boolean readOnly,
        boolean requiresPreview,
        boolean requiresHumanApproval
    ) {
        return new MfitCapability(
            key,
            area,
            description,
            readOnly,
            requiresPreview,
            requiresHumanApproval,
            !readOnly,
            true,
            !readOnly,
            readOnly ? "BOUNDED_READ_RETRY" : "RECONCILE_BEFORE_RETRY",
            "DOCUMENTED_NOT_CONNECTED",
            "UNVERIFIED"
        );
    }

    public record MfitCapability(
        String key,
        String area,
        String description,
        boolean readOnly,
        boolean requiresPreview,
        boolean requiresHumanApproval,
        boolean requiresIdempotency,
        boolean requiresAudit,
        boolean requiresReconciliation,
        String retryPolicy,
        String availabilityStatus,
        String schemaStatus
    ) {}
}
