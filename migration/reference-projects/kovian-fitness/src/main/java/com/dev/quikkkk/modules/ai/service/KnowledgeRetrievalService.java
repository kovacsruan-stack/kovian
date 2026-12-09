package com.dev.quikkkk.modules.ai.service;

import com.dev.quikkkk.modules.knowledge.dto.KnowledgeRetrievalDtos;
import com.dev.quikkkk.modules.knowledge.dto.KnowledgeRetrievalDtos.RetrievalRequest;
import com.dev.quikkkk.modules.knowledge.dto.KnowledgeRetrievalDtos.RetrievalResult;
import com.dev.quikkkk.modules.knowledge.dto.KnowledgeRetrievalDtos.RetrievalResponse;
import com.dev.quikkkk.modules.knowledge.service.IKnowledgeRetrievalService;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class KnowledgeRetrievalService {
    private final IKnowledgeRetrievalService retrieval;

    public KnowledgeRetrievalService(IKnowledgeRetrievalService retrieval) {
        this.retrieval = retrieval;
    }

    public List<Map<String, Object>> retrieve(String query, String population, String goal, String sport, String condition, int limit) {
        return retrieve(query, population, null, goal, sport, condition, limit);
    }

    public List<Map<String, Object>> retrieve(String query, String population, Integer age, String goal, String sport, String condition, int limit) {
        String contextualQuery = buildQuery(query, population, goal, sport, condition);
        String context = buildContext(population, age, goal, sport, condition);
        int safeLimit = Math.max(1, Math.min(limit, 50));

        RetrievalResponse response = retrieval.retrieve(new RetrievalRequest(
                contextualQuery,
                null,
                null,
                null,
                context,
                safeLimit
        ));

        return response.results().stream().map(this::toMap).toList();
    }

    public String buildEvidenceContext(String query, String population, String goal, String sport, String condition) {
        List<Map<String, Object>> rows = retrieve(query, population, goal, sport, condition, 8);
        if (rows.isEmpty()) return "Nenhuma evidência aprovada foi recuperada. Não invente fontes.";

        StringBuilder out = new StringBuilder();
        for (Map<String, Object> row : rows) {
            out.append("\n[FONTE] ").append(row.get("sourceName"))
                    .append(" | ").append(row.get("citation"))
                    .append(" | tipo=").append(row.get("sourceType"))
                    .append(" | ano=").append(row.get("publicationYear"))
                    .append(" | nível=").append(row.get("evidenceLevel"))
                    .append("\n[CONCEITOS] ").append(row.get("concepts"))
                    .append("\n[APLICABILIDADE] ").append(row.get("applicability"))
                    .append("\n[CONTEÚDO] ").append(row.get("content"))
                    .append("\n[LIMITAÇÕES] ").append(row.get("limitations"))
                    .append("\n[PROVENIÊNCIA] documento=").append(row.get("documentId"))
                    .append("; versão=").append(row.get("documentVersion"))
                    .append("; status=").append(row.get("documentStatus"))
                    .append("\n");
        }
        return out.toString();
    }

    private Map<String, Object> toMap(RetrievalResult result) {
        KnowledgeRetrievalDtos.Provenance p = result.provenance();
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("chunkId", result.chunkId());
        row.put("title", p.documentTitle());
        row.put("content", result.content());
        row.put("evidenceLevel", result.evidenceLevel());
        row.put("population", null);
        row.put("context", result.applicability());
        row.put("applicability", result.applicability());
        row.put("limitations", result.limitations());
        row.put("citation", result.citationText());
        row.put("sourceName", p.sourceTitle());
        row.put("sourceType", p.sourceType());
        row.put("authors", p.authors());
        row.put("publicationYear", p.publicationYear());
        row.put("url", p.externalUrl());
        row.put("concepts", result.concept());
        row.put("relevance", result.score());
        row.put("matchedTerms", result.matchedTerms());
        row.put("documentId", p.documentId());
        row.put("documentVersion", p.documentVersion());
        row.put("documentStatus", p.documentStatus());
        return row;
    }

    private String buildQuery(String query, String population, String goal, String sport, String condition) {
        List<String> parts = new ArrayList<>();
        add(parts, query);
        add(parts, population);
        add(parts, goal);
        add(parts, sport);
        add(parts, condition);
        return String.join(" ", parts);
    }

    private String buildContext(String population, Integer age, String goal, String sport, String condition) {
        return "population=" + value(population)
                + "; age=" + (age == null ? "unknown" : age)
                + "; goal=" + value(goal)
                + "; sport=" + value(sport)
                + "; condition=" + value(condition);
    }

    private void add(List<String> parts, String value) {
        if (value != null && !value.isBlank()) parts.add(value.trim());
    }

    private String value(String value) {
        return value == null || value.isBlank() ? "unknown" : value.trim();
    }
}
