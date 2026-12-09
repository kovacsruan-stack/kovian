package com.dev.quikkkk.modules.knowledge.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public final class KnowledgeRetrievalDtos {
    private KnowledgeRetrievalDtos() {}

    public record RetrievalRequest(
            @NotBlank @Size(max = 1000) String query,
            List<String> concepts,
            List<String> evidenceLevels,
            List<String> sourceTypes,
            @Size(max = 1000) String context,
            @Max(50) Integer maxResults
    ) {}

    public record Provenance(
            String sourceId,
            String sourceTitle,
            String sourceType,
            String authors,
            Integer publicationYear,
            String publisher,
            String externalUrl,
            String license,
            String documentId,
            String documentTitle,
            String documentType,
            String documentVersion,
            String documentStatus
    ) {}

    public record RetrievalResult(
            String chunkId,
            String content,
            Integer chunkIndex,
            Integer pageStart,
            Integer pageEnd,
            String concept,
            String evidenceLevel,
            String applicability,
            String limitations,
            String citationText,
            BigDecimal score,
            List<String> matchedTerms,
            Provenance provenance
    ) {}

    public record RetrievalResponse(
            String query,
            int limit,
            int candidateCount,
            List<RetrievalResult> results
    ) {}
}
