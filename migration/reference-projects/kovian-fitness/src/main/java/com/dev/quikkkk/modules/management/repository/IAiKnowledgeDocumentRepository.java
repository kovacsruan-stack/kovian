package com.dev.quikkkk.modules.management.repository;

import com.dev.quikkkk.modules.management.entity.AiKnowledgeDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface IAiKnowledgeDocumentRepository extends JpaRepository<AiKnowledgeDocument,String> {
    Optional<AiKnowledgeDocument> findByContentHash(String contentHash);
}
