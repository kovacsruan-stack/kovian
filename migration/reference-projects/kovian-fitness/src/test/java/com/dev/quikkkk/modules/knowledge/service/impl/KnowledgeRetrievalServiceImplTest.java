package com.dev.quikkkk.modules.knowledge.service.impl;

import com.dev.quikkkk.modules.knowledge.dto.KnowledgeRetrievalDtos.RetrievalRequest;
import com.dev.quikkkk.modules.knowledge.dto.KnowledgeRetrievalDtos.RetrievalResponse;
import com.dev.quikkkk.modules.knowledge.entity.KnowledgeChunk;
import com.dev.quikkkk.modules.knowledge.entity.KnowledgeDocument;
import com.dev.quikkkk.modules.knowledge.entity.KnowledgeSource;
import com.dev.quikkkk.modules.knowledge.repository.IKnowledgeRetrievalRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KnowledgeRetrievalServiceImplTest {

    @Mock
    private IKnowledgeRetrievalRepository repository;

    @InjectMocks
    private KnowledgeRetrievalServiceImpl service;

    @Test
    void retrievesApprovedEvidenceWithProvenance() {
        KnowledgeSource source = source("Guideline source", "GUIDELINE");
        KnowledgeDocument document = document(source, "APPROVED");
        KnowledgeChunk chunk = chunk(document, "progressive overload improves strength outcomes", "HIGH");

        when(repository.findApprovedCandidates(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of(chunk));

        RetrievalResponse response = service.retrieve(new RetrievalRequest(
                "strength progressive overload",
                null,
                null,
                null,
                "adult strength training",
                10
        ));

        assertThat(response.results()).hasSize(1);
        assertThat(response.results().get(0).content()).contains("progressive overload");
        assertThat(response.results().get(0).provenance().sourceTitle()).isEqualTo("Guideline source");
        assertThat(response.results().get(0).provenance().documentStatus()).isEqualTo("APPROVED");
        assertThat(response.results().get(0).score()).isPositive();
    }

    @Test
    void rejectsNonApprovedEvidenceEvenIfRepositoryReturnsIt() {
        KnowledgeSource source = source("Draft source", "ARTICLE");
        KnowledgeDocument document = document(source, "DRAFT");
        KnowledgeChunk chunk = chunk(document, "progressive overload strength", "HIGH");

        when(repository.findApprovedCandidates(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of(chunk));

        RetrievalResponse response = service.retrieve(new RetrievalRequest(
                "progressive overload strength",
                null,
                null,
                null,
                null,
                10
        ));

        assertThat(response.results()).isEmpty();
    }

    private KnowledgeSource source(String title, String type) {
        KnowledgeSource source = new KnowledgeSource();
        source.setTitle(title);
        source.setSourceType(type);
        source.setActive(true);
        return source;
    }

    private KnowledgeDocument document(KnowledgeSource source, String status) {
        KnowledgeDocument document = new KnowledgeDocument();
        document.setSource(source);
        document.setTitle("Evidence document");
        document.setStatus(status);
        document.setActive(true);
        return document;
    }

    private KnowledgeChunk chunk(KnowledgeDocument document, String content, String evidenceLevel) {
        KnowledgeChunk chunk = new KnowledgeChunk();
        chunk.setDocument(document);
        chunk.setChunkIndex(0);
        chunk.setContent(content);
        chunk.setEvidenceLevel(evidenceLevel);
        chunk.setApplicability("adult resistance training");
        chunk.setLimitations("context dependent");
        chunk.setCitationText("Example citation");
        chunk.setActive(true);
        return chunk;
    }
}
