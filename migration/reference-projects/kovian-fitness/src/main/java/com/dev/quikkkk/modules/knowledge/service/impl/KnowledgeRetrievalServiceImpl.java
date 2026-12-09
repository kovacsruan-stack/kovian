package com.dev.quikkkk.modules.knowledge.service.impl;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.modules.knowledge.dto.KnowledgeRetrievalDtos.*;
import com.dev.quikkkk.modules.knowledge.entity.KnowledgeChunk;
import com.dev.quikkkk.modules.knowledge.repository.IKnowledgeRetrievalRepository;
import com.dev.quikkkk.modules.knowledge.service.IKnowledgeRetrievalService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.*;
import java.util.stream.Collectors;

import static com.dev.quikkkk.core.enums.ErrorCode.VALIDATION_ERROR;

@Service
@RequiredArgsConstructor
public class KnowledgeRetrievalServiceImpl implements IKnowledgeRetrievalService {

    private static final int MAX_RESULTS = 50;
    private static final int MAX_CANDIDATES = 200;
    private static final int MIN_TERM_LENGTH = 3;

    private final IKnowledgeRetrievalRepository retrievalRepository;

    @Override
    @Transactional(readOnly = true)
    public RetrievalResponse retrieve(RetrievalRequest request) {
        String query = normalize(request.query());
        if (query.isBlank()) {
            throw new BusinessException(VALIDATION_ERROR);
        }

        int limit = Math.min(MAX_RESULTS, Math.max(1, request.maxResults() == null ? 10 : request.maxResults()));
        List<String> queryTerms = terms(query);
        if (queryTerms.isEmpty()) {
            throw new BusinessException(VALIDATION_ERROR);
        }

        List<KnowledgeChunk> candidates = retrievalRepository.findApprovedCandidates(
                query,
                PageRequest.of(0, MAX_CANDIDATES)
        );

        List<RetrievalResult> ranked = candidates.stream()
                .filter(chunk -> matchesFilters(chunk, request))
                .map(chunk -> score(chunk, queryTerms, request.context()))
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(RetrievalResult::score).reversed()
                        .thenComparing(r -> r.provenance().publicationYear() == null ? 0 : r.provenance().publicationYear(),
                                Comparator.reverseOrder()))
                .limit(limit)
                .toList();

        return new RetrievalResponse(query, limit, candidates.size(), ranked);
    }

    private RetrievalResult score(KnowledgeChunk chunk, List<String> queryTerms, String context) {
        String searchable = normalize(String.join(" ",
                nullToEmpty(chunk.getContent()),
                nullToEmpty(chunk.getConcept()),
                nullToEmpty(chunk.getApplicability()),
                nullToEmpty(chunk.getCitationText())
        ));

        List<String> matched = queryTerms.stream()
                .filter(searchable::contains)
                .distinct()
                .toList();

        if (matched.isEmpty()) {
            return null;
        }

        double lexical = (double) matched.size() / queryTerms.size();
        double conceptBoost = containsAny(normalize(chunk.getConcept()), queryTerms) ? 0.15 : 0.0;
        double applicabilityBoost = containsAny(normalize(chunk.getApplicability()), queryTerms) ? 0.10 : 0.0;
        double contextBoost = contextMatch(chunk, context);
        double evidenceWeight = evidenceWeight(chunk.getEvidenceLevel());

        double finalScore = Math.min(1.0,
                (lexical * 0.55)
                        + (evidenceWeight * 0.25)
                        + conceptBoost
                        + applicabilityBoost
                        + contextBoost);

        return new RetrievalResult(
                chunk.getId(),
                chunk.getContent(),
                chunk.getChunkIndex(),
                chunk.getPageStart(),
                chunk.getPageEnd(),
                chunk.getConcept(),
                chunk.getEvidenceLevel(),
                chunk.getApplicability(),
                chunk.getLimitations(),
                chunk.getCitationText(),
                BigDecimal.valueOf(finalScore).setScale(6, RoundingMode.HALF_UP),
                matched,
                provenance(chunk)
        );
    }

    private boolean matchesFilters(KnowledgeChunk chunk, RetrievalRequest request) {
        String concept = normalize(chunk.getConcept());
        String evidence = normalize(chunk.getEvidenceLevel());
        String sourceType = normalize(chunk.getDocument().getSource().getSourceType());

        if (request.concepts() != null && !request.concepts().isEmpty()
                && request.concepts().stream().map(this::normalize).noneMatch(concept::contains)) {
            return false;
        }

        if (request.evidenceLevels() != null && !request.evidenceLevels().isEmpty()
                && request.evidenceLevels().stream().map(this::normalize).noneMatch(evidence::equals)) {
            return false;
        }

        if (request.sourceTypes() != null && !request.sourceTypes().isEmpty()
                && request.sourceTypes().stream().map(this::normalize).noneMatch(sourceType::equals)) {
            return false;
        }

        return "APPROVED".equals(chunk.getDocument().getStatus()) && chunk.getDocument().isActive() && chunk.isActive();
    }

    private double contextMatch(KnowledgeChunk chunk, String context) {
        if (context == null || context.isBlank()) return 0.0;
        List<String> contextTerms = terms(context);
        if (contextTerms.isEmpty()) return 0.0;

        String searchable = normalize(String.join(" ",
                nullToEmpty(chunk.getContent()),
                nullToEmpty(chunk.getConcept()),
                nullToEmpty(chunk.getApplicability())
        ));

        long matched = contextTerms.stream().filter(searchable::contains).distinct().count();
        return Math.min(0.10, ((double) matched / contextTerms.size()) * 0.10);
    }

    private double evidenceWeight(String value) {
        String level = normalize(value);
        if (level.isBlank()) return 0.35;
        if (Set.of("META ANALYSIS", "META-ANALYSIS", "SYSTEMATIC REVIEW", "GUIDELINE", "CONSENSUS", "POSITION STAND").contains(level)) return 1.0;
        if (Set.of("HIGH", "STRONG").contains(level)) return 0.95;
        if (Set.of("RCT", "RANDOMIZED CONTROLLED TRIAL").contains(level)) return 0.90;
        if (Set.of("MODERATE", "MODERATE EVIDENCE").contains(level)) return 0.75;
        if (Set.of("LOW", "LIMITED").contains(level)) return 0.50;
        return 0.60;
    }

    private Provenance provenance(KnowledgeChunk chunk) {
        var document = chunk.getDocument();
        var source = document.getSource();
        return new Provenance(
                source.getId(),
                source.getTitle(),
                source.getSourceType(),
                source.getAuthors(),
                source.getPublicationYear(),
                source.getPublisher(),
                source.getExternalUrl(),
                source.getLicense(),
                document.getId(),
                document.getTitle(),
                document.getDocumentType(),
                document.getVersion(),
                document.getStatus()
        );
    }

    private List<String> terms(String value) {
        return Arrays.stream(normalize(value).split("\\s+"))
                .map(String::trim)
                .filter(t -> t.length() >= MIN_TERM_LENGTH)
                .filter(t -> !STOP_WORDS.contains(t))
                .distinct()
                .toList();
    }

    private boolean containsAny(String value, List<String> terms) {
        if (value.isBlank()) return false;
        return terms.stream().anyMatch(value::contains);
    }

    private String normalize(String value) {
        if (value == null) return "";
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", " ")
                .trim();
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private static final Set<String> STOP_WORDS = Set.of(
            "the", "and", "for", "with", "from", "that", "this", "uma", "para", "com", "dos", "das",
            "que", "por", "nos", "nas", "sobre", "entre", "como", "sem", "mais", "less", "than"
    );
}
