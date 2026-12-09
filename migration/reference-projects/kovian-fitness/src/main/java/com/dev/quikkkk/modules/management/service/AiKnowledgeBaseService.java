package com.dev.quikkkk.modules.management.service;

import com.dev.quikkkk.modules.management.entity.*;
import com.dev.quikkkk.modules.management.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AiKnowledgeBaseService {
    private static final int CHUNK_SIZE = 1600;
    private static final int OVERLAP = 240;
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private final IAiKnowledgeSourceRepository sourceRepository;
    private final IAiKnowledgeDocumentRepository documentRepository;
    private final IAiKnowledgeChunkRepository chunkRepository;
    private final IAiKnowledgeRetrievalAuditRepository auditRepository;

    @Transactional
    public AiKnowledgeSource createSource(AiKnowledgeSource source) {
        if (source.getName() == null || source.getName().isBlank()) throw new IllegalArgumentException("Nome da fonte é obrigatório");
        if (source.getSourceType() == null || source.getSourceType().isBlank()) throw new IllegalArgumentException("Tipo da fonte é obrigatório");
        return sourceRepository.save(source);
    }

    @Transactional
    public AiKnowledgeDocument ingestDocument(String sourceId, AiKnowledgeDocument input) {
        var source = sourceRepository.findById(sourceId).orElseThrow(() -> new NoSuchElementException("Fonte não encontrada"));
        if (input.getContent() == null || input.getContent().isBlank()) throw new IllegalArgumentException("Conteúdo do documento é obrigatório");
        var hash = sha256(normalize(input.getContent()));
        var existing = documentRepository.findByContentHash(hash);
        if (existing.isPresent()) return existing.get();

        input.setSource(source);
        input.setContentHash(hash);
        if (input.getLanguage() == null || input.getLanguage().isBlank()) input.setLanguage(source.getLanguage());
        var document = documentRepository.save(input);
        createChunks(document);
        return document;
    }

    @Transactional
    public List<AiKnowledgeChunk> rebuildChunks(String documentId) {
        var document = documentRepository.findById(documentId).orElseThrow(() -> new NoSuchElementException("Documento não encontrado"));
        chunkRepository.deleteAll(chunkRepository.findByDocumentIdOrderByChunkIndexAsc(documentId));
        return createChunks(document);
    }

    @Transactional
    public List<AiKnowledgeChunk> search(String query, int limit, String correlationId, String clientId, String actorId) {
        if (query == null || query.isBlank()) return List.of();
        int safeLimit = Math.max(1, Math.min(limit, 20));
        var candidates = new LinkedHashMap<String, AiKnowledgeChunk>();
        var normalized = normalize(query);
        for (var candidate : chunkRepository.searchText(normalized, PageRequest.of(0, safeLimit))) {
            candidates.put(candidate.getId(), candidate);
        }
        if (candidates.size() < safeLimit) {
            for (String token : tokenize(normalized)) {
                if (token.length() < 3) continue;
                for (var candidate : chunkRepository.searchText(token, PageRequest.of(0, safeLimit))) {
                    candidates.putIfAbsent(candidate.getId(), candidate);
                    if (candidates.size() >= safeLimit) break;
                }
                if (candidates.size() >= safeLimit) break;
            }
        }
        var result = new ArrayList<>(candidates.values());
        for (int i=0;i<result.size();i++) {
            var chunk = result.get(i);
            var audit = new AiKnowledgeRetrievalAudit();
            audit.setQueryText(query.length() > 2000 ? query.substring(0,2000) : query);
            audit.setClientId(clientId);
            audit.setActorId(actorId);
            audit.setCorrelationId(correlationId == null || correlationId.isBlank() ? UUID.randomUUID().toString() : correlationId);
            audit.setChunk(chunk);
            audit.setRankPosition(i + 1);
            audit.setRetrievalMethod("TEXT");
            audit.setScore((double)(result.size() - i) / result.size());
            audit.setUsedInResponse(false);
            auditRepository.save(audit);
        }
        return result;
    }

    @Transactional
    public void markUsed(String correlationId) {
        if (correlationId == null || correlationId.isBlank()) return;
        for (var audit : auditRepository.findByCorrelationIdOrderByRankPositionAsc(correlationId)) {
            audit.setUsedInResponse(true);
            auditRepository.save(audit);
        }
    }

    @Transactional(readOnly = true)
    public List<AiKnowledgeSource> listSources() {
        return sourceRepository.findByStatusOrderByNameAsc("ACTIVE");
    }

    @Transactional(readOnly = true)
    public List<AiKnowledgeChunk> listChunks(String documentId) {
        return chunkRepository.findByDocumentIdOrderByChunkIndexAsc(documentId);
    }

    @Transactional(readOnly = true)
    public List<AiKnowledgeRetrievalAudit> audit(String correlationId) {
        return auditRepository.findByCorrelationIdOrderByRankPositionAsc(correlationId);
    }

    private List<AiKnowledgeChunk> createChunks(AiKnowledgeDocument document) {
        String content = normalize(document.getContent());
        List<AiKnowledgeChunk> chunks = new ArrayList<>();
        int start = 0;
        int index = 0;
        while (start < content.length()) {
            int end = Math.min(content.length(), start + CHUNK_SIZE);
            if (end < content.length()) {
                int boundary = content.lastIndexOf(' ', end);
                if (boundary > start + 500) end = boundary;
            }
            String chunkText = content.substring(start, end).trim();
            if (!chunkText.isBlank()) {
                var chunk = new AiKnowledgeChunk();
                chunk.setDocument(document);
                chunk.setChunkIndex(index++);
                chunk.setContent(chunkText);
                chunk.setContentHash(sha256(chunkText));
                chunk.setPageNumber(document.getPageStart());
                chunk.setSection(document.getSection());
                chunk.setTokenCount(tokenize(chunkText).size());
                chunk.setStatus("ACTIVE");
                chunks.add(chunkRepository.save(chunk));
            }
            if (end >= content.length()) break;
            start = Math.max(start + 1, end - OVERLAP);
        }
        return chunks;
    }

    private static String normalize(String value) {
        return WHITESPACE.matcher(value.trim()).replaceAll(" ");
    }

    private static List<String> tokenize(String value) {
        return Arrays.stream(value.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+"))
                .filter(s -> !s.isBlank()).distinct().collect(Collectors.toList());
    }

    private static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException("Não foi possível gerar hash do conhecimento", e);
        }
    }
}
