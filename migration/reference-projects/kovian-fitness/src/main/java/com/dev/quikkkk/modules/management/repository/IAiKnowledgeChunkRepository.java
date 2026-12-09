package com.dev.quikkkk.modules.management.repository;

import com.dev.quikkkk.modules.management.entity.AiKnowledgeChunk;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface IAiKnowledgeChunkRepository extends JpaRepository<AiKnowledgeChunk,String> {
    Optional<AiKnowledgeChunk> findByContentHash(String contentHash);
    List<AiKnowledgeChunk> findByDocumentIdOrderByChunkIndexAsc(String documentId);
    @Query("select c from AiKnowledgeChunk c join fetch c.document d join fetch d.source s where c.status='ACTIVE' and d.status='ACTIVE' and s.status='ACTIVE' and lower(c.content) like lower(concat('%', :q, '%')) order by c.id")
    List<AiKnowledgeChunk> searchText(@Param("q") String query, Pageable pageable);
}
