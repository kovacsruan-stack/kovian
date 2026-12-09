package com.dev.quikkkk.modules.knowledge.repository;

import com.dev.quikkkk.modules.knowledge.entity.KnowledgeChunk;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface IKnowledgeRetrievalRepository extends JpaRepository<KnowledgeChunk, String> {

    @Query(value = """
        SELECT kc.*
        FROM knowledge_chunks kc
        JOIN knowledge_documents kd ON kd.id = kc.document_id
        WHERE kc.active = true
          AND kd.active = true
          AND kd.status = 'APPROVED'
          AND to_tsvector('simple',
                coalesce(kc.content, '') || ' ' ||
                coalesce(kc.concept, '') || ' ' ||
                coalesce(kc.applicability, '') || ' ' ||
                coalesce(kc.citation_text, '')
              ) @@ websearch_to_tsquery('simple', :query)
        ORDER BY ts_rank(
            to_tsvector('simple',
                coalesce(kc.content, '') || ' ' ||
                coalesce(kc.concept, '') || ' ' ||
                coalesce(kc.applicability, '') || ' ' ||
                coalesce(kc.citation_text, '')
            ),
            websearch_to_tsquery('simple', :query)
        ) DESC, kc.chunk_index ASC
        """, nativeQuery = true)
    List<KnowledgeChunk> findApprovedCandidates(@Param("query") String query, Pageable pageable);
}
