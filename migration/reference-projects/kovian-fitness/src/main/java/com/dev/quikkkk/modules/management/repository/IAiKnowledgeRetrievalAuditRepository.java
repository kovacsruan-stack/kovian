package com.dev.quikkkk.modules.management.repository;

import com.dev.quikkkk.modules.management.entity.AiKnowledgeRetrievalAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface IAiKnowledgeRetrievalAuditRepository extends JpaRepository<AiKnowledgeRetrievalAudit,String> {
    List<AiKnowledgeRetrievalAudit> findByCorrelationIdOrderByRankPositionAsc(String correlationId);
}
