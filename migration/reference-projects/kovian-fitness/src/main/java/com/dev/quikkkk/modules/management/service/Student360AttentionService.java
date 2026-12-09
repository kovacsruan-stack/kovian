package com.dev.quikkkk.modules.management.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

import static com.dev.quikkkk.core.enums.ErrorCode.CLIENT_PROFILE_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class Student360AttentionService {
    private final IClientProfileRepository clientRepository;
    private final Student360AdherenceService adherenceService;
    private final Student360EvolutionService evolutionService;

    @Transactional(readOnly = true)
    public AttentionSummary getSummary(String clientId) {
        clientRepository.findWithUserById(clientId)
                .orElseThrow(() -> new BusinessException(CLIENT_PROFILE_NOT_FOUND));

        var adherence = adherenceService.getSummary(clientId, 90);
        var evolution = evolutionService.getSummary(clientId, 180);

        Map<String, AttentionItem> unique = new LinkedHashMap<>();
        adherence.attention().forEach(item ->
                unique.put(item.code(), new AttentionItem(item.code(), item.title(), item.description(),
                        item.severity(), actionFor(item.code()))));

        evolution.goals().stream()
                .filter(Student360EvolutionService.GoalEvolution::atRisk)
                .forEach(goal -> unique.putIfAbsent(
                        "GOAL_AT_RISK:" + goal.id(),
                        new AttentionItem("GOAL_AT_RISK", "Meta prÃ³xima do prazo",
                                "A meta " + goal.title() + " estǭ pr��xima do prazo e abaixo de 75% de progresso.",
                                "MEDIUM", "Revisar a meta e alinhar a prÃ³xima intervenÃ§Ã£o com o aluno.")));

        if (evolution.assessments() == 0) {
            unique.putIfAbsent("NO_ASSESSMENT", new AttentionItem(
                    "NO_ASSESSMENT", "Sem avaliaÃ§Ã£o no perÃ­odo", "NÃ£o hÃ¡ avaliaÃ§Ã£o corporal registrada nos Ãºltimos 180 dias.",
                    "LOW", "Verificar se uma nova avaliaÃ§Ã£o faz sentido para o acompanhamento do aluno."));
        }

        List<AttentionItem> items = unique.values().stream()
                .sorted(Comparator.comparingInt((AttentionItem i) -> priority(i.severity())).reversed()
                        .thenComparing(AttentionItem::code))
                .toList();

        return new AttentionSummary(clientId, items.size(), items);
    }

    private int priority(String severity) {
        return switch (severity) {
            case "HIGH" -> 3;
            case "MEDIUM" -> 2;
            default -> 1;
        };
    }

    private String actionFor(String code) {
        return switch (code) {
            case "LONG_INACTIVITY", "NO_EXECUTION", "ZERO_ADHERENCE" ->
                    "Fazer contato com o aluno e revisar o motivo da ausÃªncia antes de alterar a prescriÃ§Ã£o.";
            case "ACTIVITY_DROP" ->
                    "Revisar a frequÃªncia recente e confirmar se houve mudanÃ§a de rotina.";
            case "LOW_ADHERENCE" ->
                    "Comparar frequÃªncia planejada com a rotina atual e ajustar o acompanhamento se necessÃ¡rio.";
            default -> "Revisar o contexto do aluno antes de tomar qualquer aÃ§Ã£o.";
        };
    }

    public record AttentionSummary(String clientId, int total, List<AttentionItem> items) {}

    public record AttentionItem(String code, String title, String description,
                                String severity, String suggestedAction) {}
}
