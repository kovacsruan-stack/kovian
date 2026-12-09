package com.dev.quikkkk.modules.management.service;

import com.dev.quikkkk.modules.management.entity.*;
import com.dev.quikkkk.modules.management.repository.*;
import org.junit.jupiter.api.Test;

import java.util.*;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AiKnowledgeBaseServiceTest {
    @Test
    void ingestIsIdempotentByContentHash() {
        var sources = mock(IAiKnowledgeSourceRepository.class);
        var documents = mock(IAiKnowledgeDocumentRepository.class);
        var chunks = mock(IAiKnowledgeChunkRepository.class);
        var audits = mock(IAiKnowledgeRetrievalAuditRepository.class);

        var source = new AiKnowledgeSource();
        source.setId("s1");
        source.setLanguage("pt-BR");
        var existing = new AiKnowledgeDocument();
        existing.setId("d1");

        when(sources.findById("s1")).thenReturn(Optional.of(source));
        when(documents.findByContentHash(anyString())).thenReturn(Optional.of(existing));

        var service = new AiKnowledgeBaseService(sources, documents, chunks, audits);
        var input = new AiKnowledgeDocument();
        input.setTitle("Livro");
        input.setContent("Conteúdo científico");

        assertThat(service.ingestDocument("s1", input)).isSameAs(existing);
        verify(documents, never()).save(any());
        verify(chunks, never()).save(any());
    }

    @Test
    void searchUsesCorrelationAndAudit() {
        var sources = mock(IAiKnowledgeSourceRepository.class);
        var documents = mock(IAiKnowledgeDocumentRepository.class);
        var chunks = mock(IAiKnowledgeChunkRepository.class);
        var audits = mock(IAiKnowledgeRetrievalAuditRepository.class);

        var chunk = new AiKnowledgeChunk();
        chunk.setId("c1");
        when(chunks.searchText(eq("força"), any())).thenReturn(List.of(chunk));
        when(audits.save(any())).thenAnswer(i -> i.getArgument(0));

        var service = new AiKnowledgeBaseService(sources, documents, chunks, audits);
        var result = service.search("força", 5, "corr-1", "client-1", "actor-1");

        assertThat(result).containsExactly(chunk);
        var captor = ArgumentCaptor.forClass(AiKnowledgeRetrievalAudit.class);
        verify(audits).save(captor.capture());
        assertThat(captor.getValue().getCorrelationId()).isEqualTo("corr-1");
        assertThat(captor.getValue().getRetrievalMethod()).isEqualTo("TEXT");
    }
}
